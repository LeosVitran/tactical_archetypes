package com.tacticalarchetypes.math;

import java.util.List;

/**
 * Pure decisions for Incantation Medic (internal id {@code incantation}): how much is healed and which wounded
 * ally receives it. The caller ({@code AllyResolver.isHealableAlly}) already removed the caster, enemies,
 * full-health entities and fasting players; the selector below re-checks the arithmetic guards.
 */
public final class IncantationRules {

    /** Relative health ratios closer than this are considered tied (PLAN §8 E08). */
    public static final double RATIO_TIE_EPSILON = 1.0e-6;

    /**
     * A wounded ally: entity id, current health, maximum health and squared distance to the caster.
     */
    public record Candidate(int id, float health, float maxHealth, double distanceSqr) {
        public double healthRatio() {
            return (double) health / (double) maxHealth;
        }
    }

    private IncantationRules() {
    }

    /** Healing of one trigger: {@code min(healCap, actualDamage * healRatio)}; zero when any factor is non-positive. */
    public static double healAmount(float actualDamage, double healRatio, double healCap) {
        return ArchetypeMath.cappedHeal(healCap, actualDamage, healRatio);
    }

    /** Cooldown after a successful heal: {@code max(1, round(seconds * 20))} ticks. */
    public static int cooldownTicks(double cooldownSeconds) {
        return Math.max(1, ArchetypeMath.secondsToTicks(cooldownSeconds));
    }

    /**
     * Index of the ally to heal, or {@code -1} when no candidate qualifies.
     *
     * <p>Order: lowest {@code health / maxHealth}; ratios differing by less than {@link #RATIO_TIE_EPSILON}
     * are ties and go to the nearest candidate ({@code distanceSqr}); remaining ties go to the smaller
     * entity id. Candidates that are dead, have no maximum health or are not wounded are ignored.</p>
     */
    public static int selectHealTarget(List<Candidate> candidates) {
        if (candidates == null || candidates.isEmpty()) {
            return -1;
        }
        int best = -1;
        double bestRatio = 0.0;
        for (int i = 0; i < candidates.size(); i++) {
            Candidate candidate = candidates.get(i);
            if (candidate == null || !(candidate.maxHealth() > 0.0f) || !(candidate.health() > 0.0f)) {
                continue;
            }
            if (!(candidate.health() < candidate.maxHealth())) {
                continue; // full health (or inconsistent data) is never a heal target
            }
            double ratio = candidate.healthRatio();
            if (!(ratio >= 0.0) || Double.isNaN(ratio)) {
                continue;
            }
            if (best < 0) {
                best = i;
                bestRatio = ratio;
                continue;
            }
            if (ratio < bestRatio - RATIO_TIE_EPSILON) {
                best = i;
                bestRatio = ratio;
                continue;
            }
            if (Math.abs(ratio - bestRatio) < RATIO_TIE_EPSILON) {
                Candidate current = candidates.get(best);
                double distance = candidate.distanceSqr();
                double bestDistance = current.distanceSqr();
                boolean nearer = distance < bestDistance;
                boolean sameDistance = Double.compare(distance, bestDistance) == 0;
                if (nearer || (sameDistance && candidate.id() < current.id())) {
                    // The winner's ratio becomes the reference for the remaining pairwise comparisons.
                    best = i;
                    bestRatio = ratio;
                }
            }
        }
        return best;
    }
}
