package com.tacticalarchetypes.handler;

import com.tacticalarchetypes.Archetype;
import com.tacticalarchetypes.TaConfig;
import com.tacticalarchetypes.enchant.TaEnchantments;
import com.tacticalarchetypes.fx.Fx;
import com.tacticalarchetypes.math.ArchetypeMath;
import com.tacticalarchetypes.network.VfxType;
import java.util.HashMap;
import java.util.IdentityHashMap;
import java.util.Map;
import java.util.UUID;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.projectile.AbstractArrow;
import net.minecraft.world.entity.projectile.Arrow;
import net.minecraft.world.item.BowItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.enchantment.EnchantmentHelper;
import net.minecraft.world.item.enchantment.Enchantments;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.event.entity.EntityJoinLevelEvent;
import net.minecraftforge.event.entity.ProjectileImpactEvent;
import net.minecraftforge.event.entity.living.LivingAttackEvent;
import net.minecraftforge.event.entity.living.LivingDamageEvent;
import net.minecraftforge.event.entity.player.ArrowLooseEvent;

/**
 * Mystic Caster (internal id {@code mystic}), bows only (Forge 1.19.2).
 */
public final class MysticHandler {

    public static final String EXTRA_ARROW_TAG = "ta_mystic_extra";
    public static final String VOLLEY_MAIN_ARROW_TAG = "ta_mystic_volley_main";

    private static final Map<UUID, Long> RECENT_VOLLEY_TICK = new HashMap<>();
    private static final Map<LivingEntity, Integer> SAVED_INVULN = new IdentityHashMap<>();

    private MysticHandler() {
    }

    public static void clearTracking() {
        RECENT_VOLLEY_TICK.clear();
        SAVED_INVULN.clear();
    }

    /** True while the player is drawing a bow that carries Mystic Caster with both switches on. */
    public static boolean isChanneling(ServerPlayer player) {
        if (player == null || !player.isAlive() || player.isSpectator() || !player.isUsingItem()) {
            return false;
        }
        ItemStack use = player.getUseItem();
        if (!(use.getItem() instanceof BowItem)) {
            return false;
        }
        return TaEnchantments.hasActive(use, Archetype.MYSTIC);
    }

    /** Per-player tick hook. */
    public static void tick(ServerPlayer player) {
        if (!isChanneling(player)) {
            return;
        }
        int ticks = player.getTicksUsingItem();
        int per = ArchetypeMath.ticksPerStack(TaConfig.MYSTIC_SECONDS_PER_STACK.get());
        int max = Math.max(1, TaConfig.MYSTIC_MAX_STACKS.get());
        int stacks = ArchetypeMath.stacksFromUseTicks(ticks, per, max);

        boolean gained = ticks > 0 && ticks % per == 0 && ticks / per <= max;
        boolean refresh = ticks <= 1 || ticks % 10 == 0 || gained;
        if (refresh) {
            showActionBar(player, stacks, max);
        }
        if (gained) {
            stackGainedFx(player, stacks, max);
        } else if (stacks > 0 && ticks % 6 == 0) {
            orbitingOrbsFx(player, stacks);
        }
    }

    private static void orbitingOrbsFx(ServerPlayer player, int stacks) {
        Fx.aura(player.serverLevel(), VfxType.MYSTIC_ORBS, player, 0.78f, Fx.CYAN, Fx.BLUE, 14, stacks);
    }

    private static void showActionBar(ServerPlayer player, int stacks, int max) {
        Component name = Component.translatable("enchantment.tactical_archetypes.mystic").withStyle(ChatFormatting.AQUA);
        Component glyphs = Component.literal(ArchetypeMath.mysticChargeGlyphs(stacks, max)).withStyle(ChatFormatting.AQUA);
        player.displayClientMessage(
                Component.translatable("actionbar.tactical_archetypes.mystic.charge", name, glyphs), true);
    }

    private static void stackGainedFx(ServerPlayer player, int stacks, int max) {
        ServerLevel level = player.serverLevel();
        Fx.aura(level, VfxType.MYSTIC_ORBS, player, 0.78f, Fx.CYAN, Fx.BLUE, 16, stacks);
        Fx.sound(level, null, player.getX(), player.getY() + player.getBbHeight() + 0.45, player.getZ(),
                SoundEvents.AMETHYST_BLOCK_CHIME, SoundSource.PLAYERS, 0.7f, 1.1f + 0.2f * stacks);
    }

    /** Listener for {@code ArrowLooseEvent} (LOWEST priority). */
    public static void onArrowLoose(ArrowLooseEvent event) {
        if (event.isCanceled()) {
            return;
        }
        if (!(event.getEntity() instanceof ServerPlayer player)) {
            return;
        }
        ItemStack bow = event.getBow();
        if (bow == null || !(bow.getItem() instanceof BowItem)) {
            return;
        }
        if (!player.isAlive() || player.isSpectator()) {
            return;
        }
        if (!TaEnchantments.hasActive(bow, Archetype.MYSTIC)) {
            return;
        }
        if (!event.hasAmmo()) {
            return;
        }
        int charge = event.getCharge();
        if (charge <= 0) {
            return;
        }
        float power = BowItem.getPowerForTime(charge);
        if (power < 0.1f) {
            return;
        }
        int stacks = ArchetypeMath.mysticStacks(charge,
                TaConfig.MYSTIC_SECONDS_PER_STACK.get(), TaConfig.MYSTIC_MAX_STACKS.get());
        if (stacks <= 0) {
            return;
        }

        ServerLevel level = player.serverLevel();
        float velocity = power * 3.0f;
        // Exact vanilla 1.19.2 BowItem Power base damage formula: base 2.0 + (power > 0 ? power * 0.5 + 0.5 : 0).
        int powerLevel = EnchantmentHelper.getTagEnchantmentLevel(Enchantments.POWER_ARROWS, bow);
        double mainBaseDamage = powerLevel > 0 ? 2.0 + powerLevel * 0.5 + 0.5 : 2.0;
        double baseDamage = mainBaseDamage * Math.max(0.0, TaConfig.MYSTIC_EXTRA_ARROW_DAMAGE_RATIO.get());
        float spread = (float) Math.max(0.0, TaConfig.MYSTIC_EXTRA_ARROW_SPREAD_DEGREES.get());
        boolean critical = power >= 1.0F;
        int spawned = 0;
        for (int i = 0; i < stacks; i++) {
            Arrow extra = new Arrow(level, player);
            extra.pickup = AbstractArrow.Pickup.DISALLOWED;
            extra.setCritArrow(critical);
            extra.setBaseDamage(baseDamage);
            float yawJitter = (level.random.nextFloat() * 2.0f - 1.0f) * spread;
            float pitchJitter = (level.random.nextFloat() * 2.0f - 1.0f) * spread;
            extra.shootFromRotation(player, player.getXRot() + pitchJitter, player.getYRot() + yawJitter,
                    0.0f, velocity, 1.0f);
            extra.getPersistentData().putBoolean(EXTRA_ARROW_TAG, true);
            if (level.addFreshEntity(extra)) {
                spawned++;
                Fx.vfxEntity(level, VfxType.MYSTIC_ARROW_TRAIL, extra, extra.getDeltaMovement(),
                        0.24f, Fx.CYAN, Fx.BLUE, 100, 0);
            }
        }
        if (spawned > 0) {
            RECENT_VOLLEY_TICK.put(player.getUUID(), level.getGameTime());
            volleyFx(level, player, spawned);
        }
    }

    /** Attaches cosmetic 3D arcane trail & impact markers to the volley's main arrow spawned on the same tick. */
    public static void onEntityJoinLevel(EntityJoinLevelEvent event) {
        if (!(event.getLevel() instanceof ServerLevel level)) {
            return;
        }
        if (!(event.getEntity() instanceof AbstractArrow arrow)) {
            return;
        }
        if (arrow.getPersistentData().getBoolean(EXTRA_ARROW_TAG)) {
            return;
        }
        if (!(arrow.getOwner() instanceof ServerPlayer owner)) {
            return;
        }
        Long volleyTick = RECENT_VOLLEY_TICK.get(owner.getUUID());
        if (volleyTick == null || volleyTick != level.getGameTime()) {
            return;
        }
        RECENT_VOLLEY_TICK.remove(owner.getUUID());
        arrow.getPersistentData().putBoolean(VOLLEY_MAIN_ARROW_TAG, true);
        Fx.vfxEntity(level, VfxType.MYSTIC_ARROW_TRAIL, arrow, arrow.getDeltaMovement(),
                0.28f, Fx.CYAN, Fx.ICE_WHITE, 100, 1);
    }

    /**
     * Listener for {@code LivingAttackEvent} (LOWEST priority): bypasses i-frames for Mystic extra arrows
     * so multiple arrows from the same volley never deflect onto the ground or lose damage.
     */
    public static void onLivingAttack(LivingAttackEvent event) {
        if (event.isCanceled()) {
            return;
        }
        if (!(event.getSource().getDirectEntity() instanceof AbstractArrow arrow)) {
            return;
        }
        if (!arrow.getPersistentData().getBoolean(EXTRA_ARROW_TAG)) {
            return;
        }
        LivingEntity victim = event.getEntity();
        SAVED_INVULN.put(victim, victim.invulnerableTime);
        victim.invulnerableTime = 0;
    }

    /** Restores pre-hit invulnerability ticks after an extra arrow lands so it never blocks the main arrow. */
    public static void onLivingDamageRestoreInvuln(LivingDamageEvent event) {
        if (!(event.getSource().getDirectEntity() instanceof AbstractArrow arrow)) {
            return;
        }
        if (!arrow.getPersistentData().getBoolean(EXTRA_ARROW_TAG)) {
            return;
        }
        Integer prev = SAVED_INVULN.remove(event.getEntity());
        if (prev != null) {
            event.getEntity().invulnerableTime = prev;
        }
    }

    /** Listener for {@code ProjectileImpactEvent} (LOWEST priority). */
    public static void onProjectileImpact(ProjectileImpactEvent event) {
        if (event.isCanceled()) {
            return;
        }
        if (!(event.getProjectile() instanceof AbstractArrow arrow)) {
            return;
        }
        boolean isExtra = arrow.getPersistentData().getBoolean(EXTRA_ARROW_TAG);
        boolean isVolleyMain = !isExtra && arrow.getPersistentData().getBoolean(VOLLEY_MAIN_ARROW_TAG);
        if (!isExtra && !isVolleyMain) {
            return;
        }
        if (isExtra) {
            arrow.pickup = AbstractArrow.Pickup.DISALLOWED;
        }
        HitResult hit = event.getRayTraceResult();
        if (hit.getType() == HitResult.Type.ENTITY) {
            if (arrow.level() instanceof ServerLevel level) {
                Vec3 pos = hit.getLocation();
                Fx.vfx(level, VfxType.MYSTIC_IMPACT, pos.x, pos.y, pos.z, 1.15f, 0.0f, Fx.CYAN, Fx.BLUE, 14, 1);
                Fx.sound(level, null, pos.x, pos.y, pos.z,
                        SoundEvents.AMETHYST_CLUSTER_BREAK, SoundSource.PLAYERS, 0.45f, 1.55f);
            }
            return;
        }
        if (hit.getType() == HitResult.Type.BLOCK) {
            if (arrow.level() instanceof ServerLevel level) {
                Vec3 pos = hit.getLocation();
                Fx.vfx(level, VfxType.MYSTIC_IMPACT, pos.x, pos.y, pos.z, 0.72f, 0.0f, Fx.CYAN, Fx.BLUE, 10, 0);
            }
            if (isExtra) {
                arrow.discard();
                event.setCanceled(true);
            }
        }
    }

    private static void volleyFx(ServerLevel level, ServerPlayer player, int arrows) {
        Vec3 eye = player.getEyePosition();
        Vec3 look = player.getLookAngle().normalize();
        Vec3 circleCenter = eye.add(look.scale(1.35));
        float radius = 1.05f + 0.18f * Math.min(arrows, 4);
        Fx.vfxDirected(level, VfxType.MYSTIC_VOLLEY, circleCenter, look, radius, Fx.CYAN, Fx.BLUE, 16);
        Fx.sound(level, null, player.getX(), player.getY(), player.getZ(),
                SoundEvents.ARROW_SHOOT, SoundSource.PLAYERS, 1.0f, 1.4f);
        Fx.sound(level, null, player.getX(), player.getY(), player.getZ(),
                SoundEvents.ENCHANTMENT_TABLE_USE, SoundSource.PLAYERS, 0.65f, 1.25f);
    }
}
