package com.tacticalarchetypes.handler;

import com.tacticalarchetypes.Archetype;
import com.tacticalarchetypes.TaConfig;
import com.tacticalarchetypes.enchant.TaEnchantments;
import com.tacticalarchetypes.fx.Fx;
import com.tacticalarchetypes.math.ArchetypeMath;
import com.tacticalarchetypes.network.VfxType;
import java.util.HashMap;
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
import net.minecraft.world.item.Items;
import net.minecraft.world.item.enchantment.EnchantmentHelper;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.event.entity.EntityJoinLevelEvent;
import net.neoforged.neoforge.event.entity.ProjectileImpactEvent;
import net.neoforged.neoforge.event.entity.living.LivingIncomingDamageEvent;
import net.neoforged.neoforge.event.entity.player.ArrowLooseEvent;

/**
 * Mystic Caster (internal id {@code mystic}), bows only.
 *
 * <ul>
 *   <li>Stacks are never stored. Every tick the charge is derived from the item the player is currently
 *       using: only a {@link BowItem} that carries the enchantment while both switches are on counts.
 *       {@code stacks = min(maxStacks, getTicksUsingItem() / ticksPerStack)} with
 *       {@code ticksPerStack = round(secondsPerStack * 20)} (default 1.0 s = 20 ticks, max 3 stacks).
 *       Full-draw hold keeps growing; crossbows, other items and an idle player derive zero. Stopping the
 *       draw or switching items therefore clears the charge with no state to clean up.</li>
 *   <li>While drawing, the action bar shows the enchantment name plus {@code ●} per stack and {@code ○} up
 *       to the cap. It is refreshed every 10 ticks and whenever a stack is gained; each gained stack emits
 *       cyan-blue rune dust above the head.</li>
 *   <li>On {@link ArrowLooseEvent} (LOWEST, after cancellations and charge modifications) with a real bow,
 *       the enchantment, ammo, charge power &gt;= 0.1 and at least one stack, exactly {@code stacks} extra
 *       {@link Arrow}s are spawned directly. They do not consume ammunition, carry no weapon stack
 *       ({@code firedFromWeapon == null}) so Power/Flame/Punch/Piercing/Infinity/Multishot are never
 *       applied to them and cannot be picked up. Each copies the main arrow's draw-critical flag and deals
 *       {@code mainBaseDamage * extraArrowDamageRatio} base damage, where {@code mainBaseDamage} is the
 *       bow's vanilla base damage after unconditional damage enchantments such as Power (default 2.0, so
 *       the extra arrows deal half of the main arrow's base damage). They fly with the draw power of the
 *       release and a small random yaw/pitch spread. The vanilla
 *       {@link BowItem} then fires the main arrow normally (normal ammo consumption, normal enchantments).</li>
 * </ul>
 */
public final class MysticHandler {

    /** Debug marker written to an extra arrow's persistent data; never read for game logic. */
    public static final String EXTRA_ARROW_TAG = "ta_mystic_extra";
    /** Cosmetic-only marker on the main arrow of a Mystic volley for matching 3D trail/impact VFX. */
    public static final String VOLLEY_MAIN_ARROW_TAG = "ta_mystic_volley_main";

    /** Tracks the game tick a player released a Mystic volley so its main arrow can also receive 3D VFX. */
    private static final Map<UUID, Long> RECENT_VOLLEY_TICK = new HashMap<>();

    private MysticHandler() {
    }

    public static void clearTracking() {
        RECENT_VOLLEY_TICK.clear();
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
        return TaEnchantments.hasActive(use, Archetype.MYSTIC, player.registryAccess());
    }

    /** Per-player tick hook (registered through {@code PlayerStateTicker.registerTickHook}). */
    public static void tick(ServerPlayer player) {
        if (!isChanneling(player)) {
            return; // not drawing an eligible bow: the derived charge is zero, nothing is stored
        }
        int ticks = player.getTicksUsingItem();
        int per = ArchetypeMath.ticksPerStack(TaConfig.MYSTIC_SECONDS_PER_STACK.get());
        int max = Math.max(1, TaConfig.MYSTIC_MAX_STACKS.get());
        int stacks = ArchetypeMath.stacksFromUseTicks(ticks, per, max);

        // A stack is gained exactly on the multiple of ticksPerStack that still fits under the cap.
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

    /** Listener for {@code ArrowLooseEvent} (registered at LOWEST priority). */
    public static void onArrowLoose(ArrowLooseEvent event) {
        if (event.isCanceled()) {
            return; // another mod cancelled the release: no main arrow, no extra arrows
        }
        if (!(event.getEntity() instanceof ServerPlayer player)) {
            return; // client thread never spawns arrows
        }
        ItemStack bow = event.getBow();
        if (bow == null || !(bow.getItem() instanceof BowItem)) {
            return; // crossbows (charge == 1) and any non-bow item are excluded
        }
        if (!player.isAlive() || player.isSpectator()) {
            return;
        }
        if (!TaEnchantments.hasActive(bow, Archetype.MYSTIC, player.registryAccess())) {
            return; // no enchantment or either switch is off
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
            return; // same threshold as BowItem.releaseUsing: a too-light tap fires nothing at all
        }
        int stacks = ArchetypeMath.mysticStacks(charge,
                TaConfig.MYSTIC_SECONDS_PER_STACK.get(), TaConfig.MYSTIC_MAX_STACKS.get());
        if (stacks <= 0) {
            return;
        }

        ServerLevel level = player.serverLevel();
        float velocity = power * 3.0f;
        // Power (and any other unconditional bow damage enchantment) is part of the main arrow's base
        // damage. Probe with an arrow damage source (Power requires direct_attacker in #minecraft:arrows),
        // but do not attach the weapon stack to the extra arrow: Infinity, Flame, Punch, Piercing,
        // Multishot and the rest must never reach the free arrows.
        Arrow probe = new Arrow(level, player, new ItemStack(Items.ARROW), null);
        float mainBaseDamage = EnchantmentHelper.modifyDamage(level, bow, player,
                level.damageSources().arrow(probe, player), 2.0F);
        double baseDamage = Math.max(0.0, mainBaseDamage)
                * Math.max(0.0, TaConfig.MYSTIC_EXTRA_ARROW_DAMAGE_RATIO.get());
        float spread = (float) Math.max(0.0, TaConfig.MYSTIC_EXTRA_ARROW_SPREAD_DEGREES.get());
        boolean critical = power >= 1.0F;
        int spawned = 0;
        for (int i = 0; i < stacks; i++) {
            // Plain arrow with a fresh single-arrow pickup stack: the player's ammunition is never touched
            // (no shrink), and no weapon stack is passed, so no bow enchantment can attach to it.
            Arrow extra = new Arrow(level, player, new ItemStack(Items.ARROW), null);
            // The Arrow constructor calls setOwner(player), which flips DISALLOWED to ALLOWED: overwrite it.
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
            volleyFx(level, player, spawned, spread);
        }
    }

    /**
     * Attaches cosmetic 3D arcane trail & impact markers to the volley's main arrow spawned immediately
     * after {@link #onArrowLoose} on the same server tick. Does not alter arrow gameplay/damage/pickup.
     */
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
     * Listener for {@code LivingIncomingDamageEvent} (registered at LOWEST priority).
     *
     * <p>Mystic Caster's volley lands multiple arrows on the same target within vanilla invulnerability frames.
     * Without bypassing i-frames, the lower-damage extra arrows are rejected by {@code LivingEntity#hurt} and
     * deflect onto the ground, dealing zero extra damage (or an extra arrow hits first and eats the main arrow's
     * damage). Clearing {@code invulnerableTime} before the hit and restoring the previous value via
     * {@code setPostAttackInvulnerabilityTicks} ensures every extra arrow deals its full damage without
     * blocking the main arrow or subsequent extra arrows.</p>
     */
    public static void onIncomingDamage(LivingIncomingDamageEvent event) {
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
        int prevInvuln = victim.invulnerableTime;
        victim.invulnerableTime = 0;
        event.getContainer().setPostAttackInvulnerabilityTicks(prevInvuln);
    }

    /**
     * Listener for {@code ProjectileImpactEvent} (registered at LOWEST priority).
     *
     * <p>Emits 3D arcane impact bursts on both entity and block hits for Mystic volley arrows, and ensures
     * extra arrows never become pickupable and vanish cleanly on block impact.</p>
     */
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

    /** Vertical 3D arcane hexagram magic circle facing the archer's aim on release. */
    private static void volleyFx(ServerLevel level, ServerPlayer player, int arrows, float spreadDegrees) {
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
