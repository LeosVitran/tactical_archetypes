package com.tacticalarchetypes.handler;

import com.tacticalarchetypes.Archetype;
import com.tacticalarchetypes.TaConfig;
import com.tacticalarchetypes.ally.AllyResolver;
import com.tacticalarchetypes.fx.Fx;
import com.tacticalarchetypes.math.GuardianRules;
import com.tacticalarchetypes.math.GuardianShieldBook;
import com.tacticalarchetypes.network.VfxType;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.Iterator;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.AABB;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.entity.EntityTravelToDimensionEvent;
import net.minecraftforge.event.entity.living.LivingDeathEvent;
import net.minecraftforge.event.entity.living.MobEffectEvent;
import net.minecraftforge.event.entity.player.PlayerEvent;
import net.minecraftforge.event.server.ServerStoppingEvent;

/**
 * Server-thread side of Guardian for Forge 1.19.2: deferred grants, absorption tracking and cleanup.
 *
 * <p>In Minecraft 1.19.2 {@code LivingEntity.setAbsorptionAmount} is unclamped (no {@code MAX_ABSORPTION}
 * attribute exists yet), so the manager tops up absorption directly and removes its recorded share on expiry
 * or cleanup while leaving any vanilla Absorption potion pool untouched.</p>
 */
public final class GuardianShieldManager {

    private record PendingGrant(ServerLevel level, ServerPlayer caster) {
    }

    private static final class ActiveShield {
        final ServerLevel level;
        final LivingEntity target;

        float vanillaBalance;

        ActiveShield(ServerLevel level, LivingEntity target, float vanillaBalance) {
            this.vanillaBalance = vanillaBalance;
            this.level = level;
            this.target = target;
        }
    }

    private static final Map<UUID, PendingGrant> PENDING = new LinkedHashMap<>();
    private static final Map<UUID, ActiveShield> ACTIVE = new HashMap<>();
    private static final GuardianShieldBook BOOK = new GuardianShieldBook();

    private GuardianShieldManager() {
    }

    public static void scheduleGrant(ServerPlayer caster) {
        if (caster == null) {
            return;
        }
        if (!(caster.level instanceof ServerLevel level)) {
            return;
        }
        PENDING.put(caster.getUUID(), new PendingGrant(level, caster));
    }

    /** {@code TickEvent.ServerTickEvent} (Phase.END): grant queued shields, then sweep expired ones. */
    public static void onServerTick(TickEvent.ServerTickEvent event) {
        if (event.phase != TickEvent.Phase.END) {
            return;
        }
        if (PENDING.isEmpty() && ACTIVE.isEmpty()) {
            return;
        }
        processPending();
        expireDue();
    }

    private static void processPending() {
        if (PENDING.isEmpty()) {
            return;
        }
        List<PendingGrant> batch = new ArrayList<>(PENDING.values());
        PENDING.clear();
        for (PendingGrant pending : batch) {
            ServerPlayer caster = pending.caster();
            ServerLevel level = pending.level();
            if (caster == null || level == null) {
                continue;
            }
            if (caster.isRemoved() || caster.hasDisconnected() || !caster.isAlive() || caster.isDeadOrDying()
                    || caster.isSpectator() || caster.level != level) {
                continue;
            }
            if (!TaConfig.isEffectivelyEnabled(Archetype.GUARDIAN)) {
                continue;
            }
            grantToParty(caster, level);
        }
    }

    private static void grantToParty(ServerPlayer caster, ServerLevel level) {
        LinkedHashSet<LivingEntity> targets = new LinkedHashSet<>();
        if (AllyResolver.isShieldableAlly(caster, caster)) {
            targets.add(caster);
        }
        double radius = Math.max(0.0, TaConfig.ALLY_RADIUS.get());
        AABB searchBox = caster.getBoundingBox().inflate(radius);
        List<LivingEntity> nearby = level.getEntitiesOfClass(LivingEntity.class, searchBox,
                candidate -> candidate != caster && AllyResolver.isShieldableAlly(caster, candidate));
        targets.addAll(nearby);
        for (ServerPlayer player : level.players()) {
            if (player != caster
                    && player.getBoundingBox().intersects(searchBox)
                    && AllyResolver.isShieldableAlly(caster, player)) {
                targets.add(player);
            }
        }
        for (LivingEntity target : targets) {
            if (applyShield(caster, target, level)) {
                grantFx(level, target);
            }
        }
    }

    private static boolean applyShield(ServerPlayer caster, LivingEntity target, ServerLevel level) {
        if (caster == null || target == null || level == null) {
            return false;
        }
        if (target.level != level) {
            return false;
        }
        if (!AllyResolver.isShieldableAlly(caster, target)) {
            return false;
        }
        double absorption = TaConfig.GUARDIAN_ABSORPTION.get();
        if (!(absorption > 0.0)) {
            return false;
        }
        long now = level.getGameTime();
        purgeIfExpired(target.getUUID(), now);
        MobEffectInstance vanilla = target.getEffect(MobEffects.ABSORPTION);
        boolean hasVanilla = vanilla != null;
        int amplifier = hasVanilla ? vanilla.getAmplifier() : -1;
        GuardianRules.Decision decision = BOOK.evaluate(target.getUUID(), now, target.getAbsorptionAmount(),
                absorption, hasVanilla, amplifier);
        if (decision != GuardianRules.Decision.GRANT) {
            return false;
        }
        float prior = target.getAbsorptionAmount();
        double granted = GuardianRules.grantedFor(prior, absorption);
        target.setAbsorptionAmount((float) absorption);
        long expiresAt = now + GuardianRules.durationTicks(TaConfig.GUARDIAN_DURATION_SECONDS.get());
        BOOK.record(target.getUUID(), expiresAt, granted);
        ACTIVE.put(target.getUUID(), new ActiveShield(level, target, hasVanilla ? prior : 0));
        return true;
    }

    private static void purgeIfExpired(UUID targetId, long now) {
        GuardianShieldBook.Entry entry = BOOK.active(targetId);
        if (entry == null || !GuardianRules.isExpired(entry.expiresAtGameTime(), now)) {
            return;
        }
        BOOK.remove(targetId);
        ActiveShield shield = ACTIVE.remove(targetId);
        if (shield != null) {
            strip(shield, entry.granted(), true);
        }
    }

    private static void expireDue() {
        if (ACTIVE.isEmpty()) {
            if (BOOK.size() > 0) {
                BOOK.clear();
            }
            return;
        }
        Iterator<Map.Entry<UUID, ActiveShield>> iterator = ACTIVE.entrySet().iterator();
        while (iterator.hasNext()) {
            Map.Entry<UUID, ActiveShield> mapEntry = iterator.next();
            UUID targetId = mapEntry.getKey();
            ActiveShield shield = mapEntry.getValue();
            if (!BOOK.isTracked(targetId)) {
                iterator.remove();
                continue;
            }
            long now = shield.level.getGameTime();
            if (!BOOK.isDue(targetId, now)) {
                continue;
            }
            GuardianShieldBook.Entry entry = BOOK.remove(targetId);
            iterator.remove();
            if (entry != null) {
                strip(shield, entry.granted(), true);
            }
        }
    }

    private static void strip(ActiveShield shield, double granted, boolean adjustAbsorption) {
        if (!adjustAbsorption) {
            return;
        }
        LivingEntity target = shield.target;
        float current = target.getAbsorptionAmount();
        boolean present = !target.isRemoved() && target.isAlive() && !target.isDeadOrDying() && !target.isSpectator();
        if (present) {
            float balance = target.hasEffect(MobEffects.ABSORPTION) ? shield.vanillaBalance : 0;
            target.setAbsorptionAmount((float) GuardianRules.remainingOnExpiry(current, granted, balance));
        }
    }

    private static void removeTarget(UUID targetId, boolean adjustAbsorption) {
        if (targetId == null) {
            return;
        }
        PENDING.remove(targetId);
        GuardianShieldBook.Entry entry = BOOK.remove(targetId);
        ActiveShield shield = ACTIVE.remove(targetId);
        if (shield != null) {
            strip(shield, entry != null ? entry.granted() : 0.0, adjustAbsorption);
        }
    }

    public static void onEffectAdded(MobEffectEvent.Added event) {
        LivingEntity target = event.getEntity();
        if (!(target.level instanceof ServerLevel) || event.getEffectInstance().getEffect() != MobEffects.ABSORPTION) {
            return;
        }
        ActiveShield shield = ACTIVE.get(target.getUUID());
        if (shield != null && shield.target == target) {
            float refill = (float) GuardianRules.vanillaAbsorptionCapacity(event.getEffectInstance().getAmplifier());
            shield.vanillaBalance = Math.max(shield.vanillaBalance, refill);
        }
    }

    public static void onLivingDeath(LivingDeathEvent event) {
        LivingEntity entity = event.getEntity();
        if (entity != null) {
            removeTarget(entity.getUUID(), false);
        }
    }

    public static void onPlayerLoggedOut(PlayerEvent.PlayerLoggedOutEvent event) {
        Player player = event.getEntity();
        if (player != null) {
            removeTarget(player.getUUID(), true);
        }
    }

    public static void onPlayerChangedDimension(PlayerEvent.PlayerChangedDimensionEvent event) {
        Player player = event.getEntity();
        if (player != null) {
            removeTarget(player.getUUID(), true);
        }
    }

    public static void onEntityTravelToDimension(EntityTravelToDimensionEvent event) {
        Entity entity = event.getEntity();
        if (entity != null) {
            removeTarget(entity.getUUID(), true);
        }
    }

    public static void onPlayerClone(PlayerEvent.Clone event) {
        Player original = event.getOriginal();
        if (original != null) {
            removeTarget(original.getUUID(), false);
        }
    }

    public static void onServerStopping(ServerStoppingEvent event) {
        clearAll();
    }

    public static void clearAll() {
        for (UUID id : new ArrayList<>(ACTIVE.keySet())) {
            removeTarget(id, true);
        }
        BOOK.clear();
        PENDING.clear();
    }

    public static int activeCount() {
        return BOOK.size();
    }

    public static int pendingCount() {
        return PENDING.size();
    }

    private static void grantFx(ServerLevel level, LivingEntity target) {
        float radius = (float) Math.max(1.05, target.getBbWidth() * 0.5 + 0.65);
        Fx.aura(level, VfxType.GUARDIAN_DOME, target, radius, Fx.GOLD, Fx.CYAN, 44, 1);
        double bodyY = target.getY() + target.getBbHeight() * 0.6;
        Fx.sound(level, null, target.getX(), bodyY, target.getZ(), SoundEvents.SHIELD_BLOCK, SoundSource.PLAYERS, 0.65f, 1.3f);
        Fx.sound(level, null, target.getX(), bodyY, target.getZ(), SoundEvents.AMETHYST_BLOCK_CHIME, SoundSource.PLAYERS, 0.6f, 1.5f);
    }
}
