package com.tacticalarchetypes.handler;

import com.tacticalarchetypes.Archetype;
import com.tacticalarchetypes.TaConfig;
import com.tacticalarchetypes.ally.TargetFilters;
import com.tacticalarchetypes.enchant.TaDamageTypes;
import com.tacticalarchetypes.enchant.TaEnchantments;
import com.tacticalarchetypes.fx.Fx;
import com.tacticalarchetypes.math.ArchetypeMath;
import com.tacticalarchetypes.math.ChainRules;
import com.tacticalarchetypes.network.VfxType;
import com.tacticalarchetypes.state.PlayerArchetypeState;
import com.tacticalarchetypes.state.TaAttachments;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.projectile.AbstractArrow;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/**
 * Chain Caster (internal id {@code chain}), bows and crossbows.
 *
 * <ul>
 *   <li>Ranged hook, order 100 ({@code MeleeHitDispatcher.registerRanged}). Only vanilla arrow hits with
 *       {@code actualDamage > 0} reach it; melee hits never do. The arrow's {@link AbstractArrow#getWeaponItem()}
 *       must be a non-empty stack carrying Chain Caster and both switches must be on. Mystic Caster's extra arrows carry
 *       no weapon stack ({@code getWeaponItem() == null}) and therefore never trigger a bounce.</li>
 *   <li>The per-player cooldown {@code chainCooldownTicks} is set to {@code round(cooldownSeconds * 20)}
 *       (default 0.5 s = 10 ticks) as soon as the trigger qualifies, even when there is no enemy to bounce to
 *       or the arrow killed its target. The main arrow is left completely untouched.</li>
 *   <li>Bounces: at most {@code chain.maxBounces} (default 2) extra targets. Starting from {@code from = victim},
 *       the nearest living enemy ({@link TargetFilters#isEnemy}) within {@code chain.searchRadius} (default 4)
 *       that is not yet part of this chain is chosen (distance tie: smaller entity id). It takes
 *       {@code previousActual * chain.hopRatio} (default 0.85) as {@code tactical_archetypes:chain_bounce}
 *       from the shooter. Only the health actually removed ({@code before - after}) becomes the base of the
 *       next hop. When {@code hurt} is rejected or no health was removed, the whole chain stops (no skipping
 *       to another candidate). Every successful hop applies Slow I for {@code chain.slowTicks} (default 10).</li>
 *   <li>Feedback: a chain-lightning line of violet/cyan dust with electric sparks from the previous link to the
 *       new target, plus a quiet impact/thunder sound at the landing point.</li>
 * </ul>
 */
public final class ChainHandler {

    private static final int LINE_DUST_POINTS = 14;
    private static final int LINE_SPARK_POINTS = 5;

    private ChainHandler() {
    }

    /** Ranged-hit hook, order 100. */
    public static void onRangedHit(ServerLevel level, ServerPlayer shooter, AbstractArrow arrow, LivingEntity victim, float actualDamage) {
        if (level == null || shooter == null || arrow == null || victim == null) {
            return;
        }
        if (!(actualDamage > 0.0f)) {
            return;
        }
        if (!shooter.isAlive() || shooter.isRemoved()) {
            return;
        }
        if (!TaConfig.isEffectivelyEnabled(Archetype.CHAIN)) {
            return;
        }
        ItemStack weapon = arrow.getWeaponItem();
        if (weapon == null || weapon.isEmpty()) {
            return; // Mystic Caster extra arrows and other weaponless projectiles never bounce
        }
        if (!TaEnchantments.hasActive(weapon, Archetype.CHAIN, level.registryAccess())) {
            return;
        }
        PlayerArchetypeState state = shooter.getData(TaAttachments.PLAYER_STATE.get());
        if (state.getChainCooldownTicks() > 0) {
            return;
        }
        // Occupied immediately: no target nearby (or zero configured bounces) still consumes the cooldown.
        state.setChainCooldownTicks(ArchetypeMath.secondsToTicks(TaConfig.CHAIN_COOLDOWN_SECONDS.get()));

        int maxBounces = Math.max(0, TaConfig.CHAIN_MAX_BOUNCES.get());
        if (maxBounces == 0) {
            return;
        }
        double radius = Math.max(0.0, TaConfig.CHAIN_SEARCH_RADIUS.get());
        double hopRatio = TaConfig.CHAIN_HOP_RATIO.get();
        int slowTicks = TaConfig.CHAIN_SLOW_TICKS.get();

        Set<Integer> hitIds = new HashSet<>();
        hitIds.add(victim.getId());
        float previousActual = actualDamage;
        LivingEntity from = victim;

        for (int bounce = 0; bounce < maxBounces; bounce++) {
            float hopDamage = ChainRules.nextHopDamage(previousActual, hopRatio);
            if (!(hopDamage > 0.0f)) {
                break;
            }
            LivingEntity target = findNext(level, shooter, from, radius, hitIds);
            if (target == null) {
                break;
            }
            float before = target.getHealth();
            boolean accepted = target.hurt(TaDamageTypes.source(level, TaDamageTypes.CHAIN_BOUNCE, shooter), hopDamage);
            float dealt = before - target.getHealth();
            if (!accepted || !(dealt > 0.0f)) {
                // Rejected or fully absorbed/immune: the chain ends here instead of trying another target.
                break;
            }
            hitIds.add(target.getId());
            previousActual = dealt;
            if (slowTicks > 0) {
                target.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, slowTicks, 0), shooter);
                float markRadius = (float) Math.max(0.75, target.getBbWidth() * 0.75 + 0.35);
                Fx.aura(level, VfxType.CHAIN_SLOW_MARK, target, markRadius, Fx.VIOLET, Fx.CYAN,
                        Math.max(10, slowTicks), 1);
            }
            chainFx(level, from, target);
            from = target;
        }
    }

    /**
     * Nearest unhit enemy around {@code from}: candidates come from the inflated bounding box and must pass
     * {@link TargetFilters#isEnemy}; the final choice (radius, exclusion, distance tie) is {@link ChainRules}.
     */
    private static LivingEntity findNext(ServerLevel level, ServerPlayer shooter, LivingEntity from, double radius, Set<Integer> hitIds) {
        AABB searchBox = from.getBoundingBox().inflate(radius);
        Set<LivingEntity> found = new LinkedHashSet<>(level.getEntitiesOfClass(LivingEntity.class, searchBox,
                candidate -> candidate != from
                        && !hitIds.contains(candidate.getId())
                        && TargetFilters.isEnemy(shooter, candidate)));
        for (ServerPlayer player : level.players()) {
            if (player != from
                    && !hitIds.contains(player.getId())
                    && player.getBoundingBox().intersects(searchBox)
                    && TargetFilters.isEnemy(shooter, player)) {
                found.add(player);
            }
        }
        if (found.isEmpty()) {
            return null;
        }
        List<LivingEntity> nearby = new ArrayList<>(found);
        List<ChainRules.Candidate> scored = new ArrayList<>(nearby.size());
        for (LivingEntity candidate : nearby) {
            scored.add(new ChainRules.Candidate(candidate.getId(), candidate.distanceToSqr(from)));
        }
        int index = ChainRules.selectNext(scored, radius, hitIds);
        return index < 0 ? null : nearby.get(index);
    }

    private static void chainFx(ServerLevel level, LivingEntity from, LivingEntity target) {
        Vec3 start = from.getBoundingBox().getCenter();
        Vec3 end = target.getBoundingBox().getCenter();
        Fx.beam(level, VfxType.CHAIN_ARC, start, end, 0.36f, Fx.VIOLET, Fx.CYAN, 14);
        Fx.sound(level, null, end.x, end.y, end.z, SoundEvents.LIGHTNING_BOLT_IMPACT, SoundSource.PLAYERS, 0.45f, 1.45f);
        Fx.sound(level, null, end.x, end.y, end.z, SoundEvents.TRIDENT_THUNDER.value(), SoundSource.PLAYERS, 0.35f, 1.6f);
    }
}
