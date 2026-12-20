package com.tacticalarchetypes.handler;

import com.tacticalarchetypes.Archetype;
import com.tacticalarchetypes.TaConfig;
import com.tacticalarchetypes.TacticalArchetypes;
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
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.player.Player;
import net.neoforged.neoforge.event.entity.EntityTravelToDimensionEvent;
import net.neoforged.neoforge.event.entity.living.LivingDeathEvent;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.event.server.ServerStoppingEvent;
import net.neoforged.neoforge.event.tick.ServerTickEvent;

/**
 * Server-thread side of Guardian: deferred grants, the transient {@code MAX_ABSORPTION} modifier and all
 * cleanup paths. Every bookkeeping decision (stacking, vanilla shield comparison, expiry, own share) is
 * delegated to the pure {@link GuardianRules} / {@link GuardianShieldBook}; this class only holds the
 * Minecraft handles (level, entity, modifier) for the records of that book.
 *
 * <h2>Why a MAX_ABSORPTION modifier</h2>
 * <p>Vanilla stores absorption as a single float clamped to {@code Attributes.MAX_ABSORPTION} (base 0).
 * Adding a transient {@code ADD_VALUE} modifier of the configured amount lets us grant any configured value
 * and then {@code setAbsorptionAmount(absorption)}. The pool is topped up to the configured amount, never
 * added on top of it: with 2 vanilla absorption and {@code absorption = 4} the target ends with 4, and only
 * {@code 4 - 2 = 2} is recorded as our share.</p>
 *
 * <h2>Grant rules (PLAN §8 E09)</h2>
 * <ul>
 *   <li>A target that already has a live (unexpired) Guardian record is skipped: no stacking, no refresh.</li>
 *   <li>Current absorption {@code >=} configured absorption is skipped (equal or stronger pool kept).</li>
 *   <li>An active vanilla Absorption effect whose own pool ({@code 4 * (1 + amplifier)}) is strictly larger
 *       than the configured amount is skipped as well.</li>
 *   <li>Otherwise the target is topped up to the configured amount, the modifier is added and the record
 *       stores {@code granted = configured - prior} and {@code expiresAt = gameTime + durationTicks}.</li>
 * </ul>
 *
 * <h2>Expiry / cleanup</h2>
 * <ul>
 *   <li>Expiry (checked every {@code ServerTickEvent.Post} after pending grants): the modifier is removed;
 *       when the target is still present and has no vanilla Absorption effect, absorption is lowered to
 *       {@code max(0, current - granted)} (computed from the amount captured before the modifier removal,
 *       which already clamps the pool). With a vanilla Absorption effect only our modifier is removed, so
 *       the potion's own pool is never eaten.</li>
 *   <li>Death: the modifier and record are dropped without handing any absorption back.</li>
 *   <li>Logout / dimension change / dimension travel: the record is stripped like an expiry so neither the
 *       transient modifier nor our leftover absorption crosses a session or a dimension boundary.</li>
 *   <li>Player clone (death respawn or End return): the record and any pending grant of the abandoned
 *       player instance are dropped; transient modifiers are never copied to the new instance.</li>
 *   <li>Server stopping: everything is stripped and all queues/maps are cleared.</li>
 * </ul>
 *
 * <p>Guardian never heals: absorption is not health, {@code LivingHealEvent} is never involved and fasting
 * targets receive the shield normally. Main-thread only; no synchronisation is used.</p>
 */
public final class GuardianShieldManager {

    /** Id of our transient MAX_ABSORPTION modifier (and the key of our share in the single absorption pool). */
    public static final ResourceLocation SHIELD_MODIFIER_ID =
            ResourceLocation.fromNamespaceAndPath(TacticalArchetypes.MODID, "guardian_shield");

    private record PendingGrant(ServerLevel level, ServerPlayer caster) {
    }

    private static final class ActiveShield {
        final ServerLevel level;
        final LivingEntity target;
        final AttributeModifier modifier;

        ActiveShield(ServerLevel level, LivingEntity target, AttributeModifier modifier) {
            this.level = level;
            this.target = target;
            this.modifier = modifier;
        }
    }

    /** Grants scheduled by a shield block in the current tick; keyed by caster UUID so one caster queues once. */
    private static final Map<UUID, PendingGrant> PENDING = new LinkedHashMap<>();
    /** Live shields keyed by target UUID (same key set as {@link #BOOK}). */
    private static final Map<UUID, ActiveShield> ACTIVE = new HashMap<>();
    /** Pure record book: expiresAt + our granted share per target. */
    private static final GuardianShieldBook BOOK = new GuardianShieldBook();

    private GuardianShieldManager() {
    }

    /**
     * Queues the actual grant for {@code caster}. Called from {@code LivingShieldBlockEvent} before the hit
     * is applied; the grant runs at the next {@code ServerTickEvent.Post}, after this tick's damage.
     */
    public static void scheduleGrant(ServerPlayer caster) {
        if (caster == null) {
            return;
        }
        if (!(caster.level() instanceof ServerLevel level)) {
            return;
        }
        PENDING.put(caster.getUUID(), new PendingGrant(level, caster));
    }

    /** {@code ServerTickEvent.Post}: first hand out queued shields, then sweep expired ones. */
    public static void onServerTick(ServerTickEvent.Post event) {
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
            // Logged out, dead, spectator or moved to another level between the block and this tick.
            if (caster.isRemoved() || caster.hasDisconnected() || !caster.isAlive() || caster.isDeadOrDying()
                    || caster.isSpectator() || caster.level() != level) {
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
        // The caster is always included when he is a valid target, independent of the ally policy
        // (AllyResolver.isShieldableAlly returns true for a valid self under every policy).
        if (AllyResolver.isShieldableAlly(caster, caster)) {
            targets.add(caster);
        }
        double radius = Math.max(0.0, TaConfig.ALLY_RADIUS.get());
        net.minecraft.world.phys.AABB searchBox = caster.getBoundingBox().inflate(radius);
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

    /**
     * Applies the absorption shield to one target if allowed (PLAN §8 E09). Returns true only when a new
     * shield was actually granted and recorded.
     */
    private static boolean applyShield(ServerPlayer caster, LivingEntity target, ServerLevel level) {
        if (caster == null || target == null || level == null) {
            return false;
        }
        if (target.level() != level) {
            return false; // only entities of the same ServerLevel as the caster
        }
        if (!AllyResolver.isShieldableAlly(caster, target)) {
            return false; // validity (alive, not dying/spectator/invulnerable/creative) and ally rules
        }
        double absorption = TaConfig.GUARDIAN_ABSORPTION.get();
        if (!(absorption > 0.0)) {
            return false;
        }
        long now = level.getGameTime();
        // A record that expired earlier in this tick (swept only after pending grants) is stripped first.
        purgeIfExpired(target.getUUID(), now);
        MobEffectInstance vanilla = target.getEffect(MobEffects.ABSORPTION);
        boolean hasVanilla = vanilla != null;
        int amplifier = hasVanilla ? vanilla.getAmplifier() : -1;
        GuardianRules.Decision decision = BOOK.evaluate(target.getUUID(), now, target.getAbsorptionAmount(),
                absorption, hasVanilla, amplifier);
        if (decision != GuardianRules.Decision.GRANT) {
            return false;
        }
        AttributeInstance maxAbsorption = target.getAttribute(Attributes.MAX_ABSORPTION);
        if (maxAbsorption == null) {
            return false;
        }
        if (maxAbsorption.hasModifier(SHIELD_MODIFIER_ID)) {
            // Defensive: an id with our name but no live record can only be a stale leftover.
            maxAbsorption.removeModifier(SHIELD_MODIFIER_ID);
        }
        float prior = target.getAbsorptionAmount();
        double granted = GuardianRules.grantedFor(prior, absorption);
        AttributeModifier modifier = new AttributeModifier(SHIELD_MODIFIER_ID, absorption, AttributeModifier.Operation.ADD_VALUE);
        // The modifier must exist before setAbsorptionAmount, otherwise the vanilla clamp to MAX_ABSORPTION drops it.
        maxAbsorption.addTransientModifier(modifier);
        target.setAbsorptionAmount((float) absorption);
        long expiresAt = now + GuardianRules.durationTicks(TaConfig.GUARDIAN_DURATION_SECONDS.get());
        BOOK.record(target.getUUID(), expiresAt, granted);
        ACTIVE.put(target.getUUID(), new ActiveShield(level, target, modifier));
        return true;
    }

    /** Strips an expired record of {@code targetId} that has not been swept yet, if any. */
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
            // Defensive: the book never has records without a runtime handle.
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

    /**
     * Removes our modifier from {@code shield.target}. If {@code adjustAbsorption} is true and the target is
     * still present without a vanilla Absorption effect, our recorded share is also taken off the pool. The
     * current amount is read before the removal because removing the modifier already clamps the pool to the
     * remaining maximum.
     */
    private static void strip(ActiveShield shield, double granted, boolean adjustAbsorption) {
        LivingEntity target = shield.target;
        float current = target.getAbsorptionAmount();
        AttributeInstance maxAbsorption = target.getAttribute(Attributes.MAX_ABSORPTION);
        if (maxAbsorption != null) {
            maxAbsorption.removeModifier(shield.modifier.id());
        }
        if (!adjustAbsorption) {
            return;
        }
        boolean present = !target.isRemoved() && target.isAlive() && !target.isDeadOrDying() && !target.isSpectator();
        if (present && !target.hasEffect(MobEffects.ABSORPTION)) {
            target.setAbsorptionAmount((float) GuardianRules.remainingOnExpiry(current, granted));
        }
        // With a vanilla Absorption effect only our modifier is removed: the potion owns what is left.
    }

    /** Drops the record of one entity; option to give leftover absorption back (expiry semantics). */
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

    /** {@code LivingDeathEvent}: remove the modifier/record; a dead target never gets absorption handed back. */
    public static void onLivingDeath(LivingDeathEvent event) {
        LivingEntity entity = event.getEntity();
        if (entity != null) {
            removeTarget(entity.getUUID(), false);
        }
    }

    /** {@code PlayerEvent.PlayerLoggedOutEvent}: strip like an expiry so nothing lingers in the saved player. */
    public static void onPlayerLoggedOut(PlayerEvent.PlayerLoggedOutEvent event) {
        Player player = event.getEntity();
        if (player != null) {
            removeTarget(player.getUUID(), true);
        }
    }

    /** {@code PlayerEvent.PlayerChangedDimensionEvent}: strip before the player continues in the new level. */
    public static void onPlayerChangedDimension(PlayerEvent.PlayerChangedDimensionEvent event) {
        Player player = event.getEntity();
        if (player != null) {
            removeTarget(player.getUUID(), true);
        }
    }

    /** {@code EntityTravelToDimensionEvent}: strip any recorded creature before it crosses dimensions. */
    public static void onEntityTravelToDimension(EntityTravelToDimensionEvent event) {
        Entity entity = event.getEntity();
        if (entity != null) {
            removeTarget(entity.getUUID(), true);
        }
    }

    /**
     * {@code PlayerEvent.Clone}: a death or an End return replaces the player object. Death already cleaned
     * the record; for the non-death clone this drops whatever the original still held so neither the
     * modifier nor a queued grant can survive on the abandoned instance. Transient modifiers are never
     * copied to the new instance by vanilla.
     */
    public static void onPlayerClone(PlayerEvent.Clone event) {
        Player original = event.getOriginal();
        if (original != null) {
            removeTarget(original.getUUID(), false);
        }
    }

    /** {@code ServerStoppingEvent}: strip every modifier and clear all queues/records. */
    public static void onServerStopping(ServerStoppingEvent event) {
        clearAll();
    }

    /** Removes every transient modifier this manager installed and forgets all pending and active shields. */
    public static void clearAll() {
        for (ActiveShield shield : new ArrayList<>(ACTIVE.values())) {
            GuardianShieldBook.Entry entry = BOOK.remove(shield.target.getUUID());
            strip(shield, entry != null ? entry.granted() : 0.0, false);
        }
        ACTIVE.clear();
        BOOK.clear();
        PENDING.clear();
    }

    /** Test/diagnostic helper: number of live shield records. */
    public static int activeCount() {
        return BOOK.size();
    }

    /** Test/diagnostic helper: number of queued grants. */
    public static int pendingCount() {
        return PENDING.size();
    }

    private static void grantFx(ServerLevel level, LivingEntity target) {
        float radius = (float) Math.max(1.05, target.getBbWidth() * 0.5 + 0.65);
        Fx.aura(level, VfxType.GUARDIAN_DOME, target, radius, Fx.GOLD, Fx.CYAN, 28, 1);
        double bodyY = target.getY() + target.getBbHeight() * 0.6;
        Fx.sound(level, null, target.getX(), bodyY, target.getZ(), SoundEvents.SHIELD_BLOCK, SoundSource.PLAYERS, 0.65f, 1.3f);
        Fx.sound(level, null, target.getX(), bodyY, target.getZ(), SoundEvents.AMETHYST_BLOCK_CHIME, SoundSource.PLAYERS, 0.6f, 1.5f);
    }
}
