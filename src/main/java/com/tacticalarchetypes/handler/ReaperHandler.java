package com.tacticalarchetypes.handler;

import com.tacticalarchetypes.Archetype;
import com.tacticalarchetypes.TaConfig;
import com.tacticalarchetypes.ally.TargetFilters;
import com.tacticalarchetypes.combat.InternalHealing;
import com.tacticalarchetypes.enchant.TaDamageTypes;
import com.tacticalarchetypes.enchant.TaEnchantments;
import com.tacticalarchetypes.fx.Fx;
import com.tacticalarchetypes.math.ArchetypeMath;
import com.tacticalarchetypes.network.VfxType;
import java.util.List;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;

/**
 * Reaper (internal id {@code reaper}), chest armor.
 *
 * <ul>
 *   <li>Melee hook order 300. On a confirmed melee hit ({@code actualDamage > 0}) by a qualified wearer,
 *       every other living enemy ({@link TargetFilters#isEnemy}) whose bounding box intersects the struck
 *       victim's box inflated by {@code reaper.splashRadius} (default 2.5) takes
 *       {@code actualDamage * reaper.splashRatio} (default 50%) as {@code tactical_archetypes:reaper_splash}
 *       from the attacker. The damage type bypasses armor and invulnerability frames, so the nominal amount
 *       lands unless absorption or overkill eats it. The main target is excluded from the splash. There is
 *       no cap on how many enemies can be splashed.</li>
 *   <li>Healing: an enemy counts as damaged only when its health actually dropped
 *       ({@code before - after > 0}); the main target always counts 1 because actualDamage &gt; 0. The
 *       count is capped at {@code reaper.maxTargetsHealed} (default 3, including the main target) and
 *       each counted enemy restores {@code reaper.healPerEnemy} HP (default 1.0) through
 *       {@link InternalHealing}, which bypasses the external-healing block Reaper itself imposes.
 *       A hit that deals no actual damage never reaches this hook and heals nothing.</li>
 *   <li>Feedback: dark-red horizontal dust rings, crit/sweep particles and a low sweep sound at the
 *       victim; one heart particle per counted enemy when healing.</li>
 * </ul>
 */
public final class ReaperHandler {

    private ReaperHandler() {
    }

    /** Alive, not spectator, switches on, chest armor carries Reaper. */
    public static boolean isQualified(ServerPlayer player) {
        return player != null && player.isAlive() && !player.isSpectator()
                && TaEnchantments.hasActiveOnChest(player, Archetype.REAPER);
    }

    /** Melee-hit hook, order 300 (after Musha, before Phalanx). */
    public static void onMeleeHit(ServerLevel level, ServerPlayer attacker, LivingEntity victim, float actualDamage) {
        if (!(actualDamage > 0.0f) || attacker == null || victim == null || !attacker.isAlive()) {
            return;
        }
        if (!isQualified(attacker)) {
            return;
        }
        double radius = Math.max(0.0, TaConfig.REAPER_SPLASH_RADIUS.get());
        float splash = ArchetypeMath.reaperSplashDamage(actualDamage, TaConfig.REAPER_SPLASH_RATIO.get());
        Vec3 center = victim.getBoundingBox().getCenter();

        // The main target took actualDamage > 0 by definition of the dispatcher.
        int damagedEnemies = 1;
        if (splash > 0.0f) {
            List<LivingEntity> candidates = level.getEntitiesOfClass(LivingEntity.class,
                    victim.getBoundingBox().inflate(radius),
                    candidate -> candidate != victim && TargetFilters.isEnemy(attacker, candidate));
            if (!candidates.isEmpty()) {
                DamageSource source = TaDamageTypes.source(level, TaDamageTypes.REAPER_SPLASH, attacker);
                for (LivingEntity candidate : candidates) {
                    float before = candidate.getHealth();
                    candidate.hurt(source, splash);
                    float dealt = before - candidate.getHealth();
                    if (dealt > 0.0f) {
                        damagedEnemies++; // absorption or overkill that leaves health unchanged does not count
                        Fx.beam(level, VfxType.REAPER_DRAIN,
                                candidate.getBoundingBox().getCenter(),
                                attacker.getBoundingBox().getCenter(),
                                0.22f, Fx.CRIMSON, Fx.DARK_VIOLET, 12);
                    }
                }
            }
        }

        int maxTargetsHealed = Math.max(0, TaConfig.REAPER_MAX_TARGETS_HEALED.get());
        double healPerEnemy = TaConfig.REAPER_HEAL_PER_ENEMY.get();
        int healedCount = ArchetypeMath.reaperHealedCount(damagedEnemies, maxTargetsHealed);
        double amount = ArchetypeMath.reaperHeal(damagedEnemies, maxTargetsHealed, healPerEnemy);
        boolean healing = amount > 0.0;
        if (healing) {
            float healAmount = (float) amount;
            InternalHealing.run(() -> attacker.heal(healAmount));
        }
        reapFx(level, attacker, victim, center, radius, healedCount, healing);
    }

    private static void reapFx(ServerLevel level, ServerPlayer attacker, LivingEntity victim, Vec3 center,
                               double radius, int healedCount, boolean healing) {
        float sweepRadius = (float) Math.max(1.8, Math.min(radius, 8.0));
        Fx.vfx(level, VfxType.REAPER_SWEEP, center.x, center.y, center.z, sweepRadius, attacker.getYRot(),
                Fx.CRIMSON, Fx.DARK_VIOLET, 13);
        if (healing && healedCount > 0) {
            Fx.beam(level, VfxType.REAPER_DRAIN, center, attacker.getBoundingBox().getCenter(),
                    0.24f, Fx.CRIMSON, Fx.EMBER_RED, 12);
        }
        Fx.sound(level, null, center.x, center.y, center.z,
                SoundEvents.PLAYER_ATTACK_SWEEP, SoundSource.PLAYERS, 0.95f, 0.65f);
    }
}
