package com.tacticalarchetypes.math;

import java.util.List;
import java.util.Set;

/**
 * Pure decisions for Chain Caster (internal id {@code chain}). No Minecraft types are touched here, so the hop
 * arithmetic and the deterministic neighbour choice are unit-testable.
 */
public final class ChainRules {

    /** A potential bounce target: its entity id and squared distance to the previous link of the chain. */
    public record Candidate(int id, double distanceSqr) {
    }

    private ChainRules() {
    }

    /**
     * Damage of the next hop in float precision: {@code previousActual * hopRatio} (ratio clamped to [0, 1]);
     * zero when the previous hit dealt nothing.
     */
    public static float nextHopDamage(float previousActual, double hopRatio) {
        return (float) ArchetypeMath.hopDamage(previousActual, hopRatio);
    }

    /**
     * Index of the candidate that the next bounce should hit, or {@code -1} when none qualifies.
     *
     * <p>Rules (PLAN §8 E07): the candidate must not already be in {@code hitIds}, must be within
     * {@code radius} ({@code distanceSqr <= radius * radius}) and the nearest one wins. A distance tie is
     * broken by the smaller entity id, independent of list order.</p>
     */
    public static int selectNext(List<Candidate> candidates, double radius, Set<Integer> hitIds) {
        if (candidates == null || candidates.isEmpty()) {
            return -1;
        }
        if (!(radius >= 0.0)) {
            return -1; // negative or NaN search radius: nothing can qualify
        }
        double maxDistanceSqr = radius * radius;
        int best = -1;
        double bestDistance = 0.0;
        for (int i = 0; i < candidates.size(); i++) {
            Candidate candidate = candidates.get(i);
            if (candidate == null || (hitIds != null && hitIds.contains(candidate.id()))) {
                continue;
            }
            double distance = candidate.distanceSqr();
            if (!(distance >= 0.0) || distance > maxDistanceSqr) {
                continue; // excludes NaN, negatives and anything outside the search radius
            }
            if (best < 0) {
                best = i;
                bestDistance = distance;
                continue;
            }
            int comparison = Double.compare(distance, bestDistance);
            if (comparison < 0 || (comparison == 0 && candidate.id() < candidates.get(best).id())) {
                best = i;
                bestDistance = distance;
            }
        }
        return best;
    }
}
