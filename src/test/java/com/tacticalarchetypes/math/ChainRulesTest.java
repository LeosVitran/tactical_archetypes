package com.tacticalarchetypes.math;

import static org.junit.jupiter.api.Assertions.assertEquals;
import com.tacticalarchetypes.state.PlayerArchetypeState;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import org.junit.jupiter.api.Test;

/**
 * Pure logic of Chain Caster (chain): hop decay, target count, deterministic neighbour choice and the cooldown
 * state. No game is started.
 */
class ChainRulesTest {

    private static final float EPS = 1.0e-4f;

    private static List<Integer> bounce(List<ChainRules.Candidate> candidates, double radius, int maxBounces, int mainVictimId) {
        Set<Integer> hit = new HashSet<>();
        hit.add(mainVictimId);
        List<Integer> bounced = new ArrayList<>();
        for (int i = 0; i < maxBounces; i++) {
            int index = ChainRules.selectNext(candidates, radius, hit);
            if (index < 0) {
                break;
            }
            int id = candidates.get(index).id();
            hit.add(id);
            bounced.add(id);
        }
        return bounced;
    }

    @Test
    void hopDamageDecaysByConfiguredRatio() {
        // Defaults: hopRatio 0.85. 10 -> 8.5 -> 7.225 -> 6.14125 (0.85^2 = 0.7225 of the main hit).
        assertEquals(8.5f, ChainRules.nextHopDamage(10.0f, 0.85), EPS);
        assertEquals(7.225f, ChainRules.nextHopDamage(8.5f, 0.85), EPS);
        assertEquals(6.14125f, ChainRules.nextHopDamage(7.225f, 0.85), EPS);
        assertEquals(7.225f, ChainRules.nextHopDamage(10.0f, 0.85 * 0.85), EPS);
        // Configurable ratio.
        assertEquals(5.0f, ChainRules.nextHopDamage(10.0f, 0.5), EPS);
        assertEquals(2.5f, ChainRules.nextHopDamage(5.0f, 0.5), EPS);
        // Ratio is clamped to [0, 1]: never amplifies, never turns negative.
        assertEquals(10.0f, ChainRules.nextHopDamage(10.0f, 2.0), EPS);
        assertEquals(0.0f, ChainRules.nextHopDamage(10.0f, -0.5), EPS);
        assertEquals(0.0f, ChainRules.nextHopDamage(10.0f, 0.0), EPS);
    }

    @Test
    void nothingIsHitWhenPreviousActualDamageIsZeroOrNegative() {
        assertEquals(0.0f, ChainRules.nextHopDamage(0.0f, 0.85), EPS);
        assertEquals(0.0f, ChainRules.nextHopDamage(-3.0f, 0.85), EPS);
    }

    @Test
    void nextHopUsesDamageActuallyDealtNotTheNominalAmount() {
        // The first hop was asked for 8.5 but only 3.0 HP were removed (absorption / overkill).
        float nominal = ChainRules.nextHopDamage(10.0f, 0.85);
        assertEquals(8.5f, nominal, EPS);
        float actualDealt = 3.0f;
        assertEquals(2.55f, ChainRules.nextHopDamage(actualDealt, 0.85), EPS);
        assertEquals(2.1675f, ChainRules.nextHopDamage(2.55f, 0.85), EPS);
        // A hop that removed nothing cannot be continued.
        assertEquals(0.0f, ChainRules.nextHopDamage(0.0f, 0.85), EPS);
    }

    @Test
    void defaultTwoBouncesHitAtMostTwoExtraTargets() {
        List<ChainRules.Candidate> fiveEnemies = List.of(
                new ChainRules.Candidate(1, 1.0),
                new ChainRules.Candidate(2, 4.0),
                new ChainRules.Candidate(3, 9.0),
                new ChainRules.Candidate(4, 16.0),
                new ChainRules.Candidate(5, 6.0));
        // Main victim is entity 999: itself is in the hit set and can never be hit again.
        assertEquals(List.of(1, 2), bounce(fiveEnemies, 4.0, 2, 999));
        // No extra targets when maxBounces is 0.
        assertEquals(List.of(), bounce(fiveEnemies, 4.0, 0, 999));
        // A higher cap is still limited by the candidates: distances are 1, 2, 2.5, 3 and 4 -> order 1, 2, 5, 3, 4.
        assertEquals(List.of(1, 2, 5, 3, 4), bounce(fiveEnemies, 4.0, 6, 999));
        // Radius 2 (squared radius 4) keeps only candidates 1 (distance 1) and 2 (distance 2).
        assertEquals(List.of(1, 2), bounce(fiveEnemies, 2.0, 4, 999));
    }

    @Test
    void nearestUnhitCandidateWins() {
        List<ChainRules.Candidate> candidates = List.of(
                new ChainRules.Candidate(10, 4.0),
                new ChainRules.Candidate(11, 1.0),
                new ChainRules.Candidate(12, 2.25));
        Set<Integer> hit = new HashSet<>();
        hit.add(999);
        assertEquals(1, ChainRules.selectNext(candidates, 4.0, hit)); // id 11 at distance 1
        hit.add(11);
        assertEquals(2, ChainRules.selectNext(candidates, 4.0, hit)); // id 12 at distance 1.5
        hit.add(12);
        assertEquals(0, ChainRules.selectNext(candidates, 4.0, hit)); // id 10 at distance 2
        hit.add(10);
        assertEquals(-1, ChainRules.selectNext(candidates, 4.0, hit)); // everybody was already hit
    }

    @Test
    void distanceTiesGoToTheSmallerEntityIdIndependentOfListOrder() {
        List<ChainRules.Candidate> orderA = List.of(
                new ChainRules.Candidate(7, 9.0),
                new ChainRules.Candidate(3, 9.0),
                new ChainRules.Candidate(5, 9.0));
        List<ChainRules.Candidate> orderB = List.of(
                new ChainRules.Candidate(5, 9.0),
                new ChainRules.Candidate(3, 9.0),
                new ChainRules.Candidate(7, 9.0));
        Set<Integer> empty = Set.of();
        assertEquals(3, orderA.get(ChainRules.selectNext(orderA, 4.0, empty)).id());
        assertEquals(3, orderB.get(ChainRules.selectNext(orderB, 4.0, empty)).id());
        // Once the smallest id is already part of the chain, the next smallest wins the tie.
        Set<Integer> hit = Set.of(3);
        assertEquals(5, orderB.get(ChainRules.selectNext(orderB, 4.0, hit)).id());
        // A nearer candidate always beats the id tie-break.
        List<ChainRules.Candidate> nearer = List.of(
                new ChainRules.Candidate(3, 9.0),
                new ChainRules.Candidate(8, 8.99));
        assertEquals(8, nearer.get(ChainRules.selectNext(nearer, 4.0, empty)).id());
    }

    @Test
    void candidatesMustBeWithinRadiusAndHaveAFiniteDistance() {
        List<ChainRules.Candidate> candidates = Arrays.asList(
                null,
                new ChainRules.Candidate(1, Double.NaN),
                new ChainRules.Candidate(2, -1.0),
                new ChainRules.Candidate(3, 16.0001), // just outside radius 4
                new ChainRules.Candidate(4, 16.0));   // exactly on the radius is inside
        assertEquals(4, candidates.get(ChainRules.selectNext(candidates, 4.0, Set.of())).id());
        // Default search radius 4: a target at distance 5 is out of reach, one at distance 4 is in reach.
        List<ChainRules.Candidate> oneAtFive = List.of(new ChainRules.Candidate(1, 25.0));
        assertEquals(-1, ChainRules.selectNext(oneAtFive, 4.0, Set.of()));
        List<ChainRules.Candidate> oneAtFour = List.of(new ChainRules.Candidate(1, 16.0));
        assertEquals(0, ChainRules.selectNext(oneAtFour, 4.0, Set.of()));
        // Radius 0 only accepts a coincident target; null/empty lists and negative radii are harmless.
        assertEquals(-1, ChainRules.selectNext(oneAtFour, 0.0, Set.of()));
        assertEquals(0, ChainRules.selectNext(List.of(new ChainRules.Candidate(1, 0.0)), 0.0, Set.of()));
        assertEquals(-1, ChainRules.selectNext(null, 4.0, Set.of()));
        assertEquals(-1, ChainRules.selectNext(List.of(), 4.0, Set.of()));
        assertEquals(-1, ChainRules.selectNext(List.of(new ChainRules.Candidate(1, 0.0)), -2.0, Set.of()));
    }

    @Test
    void chainCooldownIsTenTicksByDefaultAndDrainsEveryTick() {
        // Default chain.cooldownSeconds = 0.5 -> 10 ticks, occupied even without a bounce target.
        int cooldown = ArchetypeMath.secondsToTicks(0.5);
        assertEquals(10, cooldown);
        PlayerArchetypeState state = new PlayerArchetypeState();
        state.setChainCooldownTicks(cooldown);
        for (int tick = 1; tick <= 9; tick++) {
            state.tickCooldowns();
            assertEquals(10 - tick, state.getChainCooldownTicks(), "after " + tick + " ticks");
        }
        state.tickCooldowns();
        assertEquals(0, state.getChainCooldownTicks(), "after 10 ticks the next arrow may bounce again");
        state.tickCooldowns();
        assertEquals(0, state.getChainCooldownTicks(), "never goes negative");
        // A zero cooldown means every qualifying arrow may trigger.
        PlayerArchetypeState fresh = new PlayerArchetypeState();
        assertEquals(0, fresh.getChainCooldownTicks());
        assertEquals(0, ArchetypeMath.secondsToTicks(0.0));
        // Configurable values round to whole ticks.
        assertEquals(30, ArchetypeMath.secondsToTicks(1.5));
        assertEquals(1200, ArchetypeMath.secondsToTicks(60.0));
    }
}
