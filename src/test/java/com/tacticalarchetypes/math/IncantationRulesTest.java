package com.tacticalarchetypes.math;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import com.tacticalarchetypes.ally.AllyPolicy;
import com.tacticalarchetypes.ally.AllyRules;
import com.tacticalarchetypes.state.PlayerArchetypeState;
import java.util.Arrays;
import java.util.List;
import org.junit.jupiter.api.Test;

/**
 * Pure logic of Incantation Medic (incantation): heal amount, lowest-health-ratio selection with its tie-breaks,
 * cooldown floor and the "never yourself" rule. No game is started.
 */
class IncantationRulesTest {

    private static final double EPS = 1.0e-9;

    @Test
    void healAmountIsRatioOfActualDamageCappedAtFour() {
        // Defaults: healRatio 0.15, healCap 4.0.
        assertEquals(1.5, IncantationRules.healAmount(10.0f, 0.15, 4.0), EPS);
        assertEquals(0.75, IncantationRules.healAmount(5.0f, 0.15, 4.0), EPS);
        assertEquals(3.0, IncantationRules.healAmount(20.0f, 0.15, 4.0), EPS);
        assertEquals(4.0, IncantationRules.healAmount(100.0f, 0.15, 4.0), EPS); // capped
        assertEquals(1.5, IncantationRules.healAmount(10.0f, 0.15, 4.0), EPS);
        // Configurable ratio / cap.
        assertEquals(3.0, IncantationRules.healAmount(6.0f, 0.5, 10.0), EPS);
        assertEquals(10.0, IncantationRules.healAmount(100.0f, 0.5, 10.0), EPS);
        // Nothing for a hit that dealt nothing, a zero ratio or a zero cap.
        assertEquals(0.0, IncantationRules.healAmount(0.0f, 0.15, 4.0), EPS);
        assertEquals(0.0, IncantationRules.healAmount(-5.0f, 0.15, 4.0), EPS);
        assertEquals(0.0, IncantationRules.healAmount(10.0f, 0.0, 4.0), EPS);
        assertEquals(0.0, IncantationRules.healAmount(10.0f, 0.15, 0.0), EPS);
    }

    @Test
    void lowestHealthRatioWinsNotLowestAbsoluteHealth() {
        // A: 8/40 = 0.20 (farther, more absolute HP); B: 5/20 = 0.25; C: 19/20 = 0.95.
        List<IncantationRules.Candidate> candidates = List.of(
                new IncantationRules.Candidate(1, 8.0f, 40.0f, 20.0),
                new IncantationRules.Candidate(2, 5.0f, 20.0f, 1.0),
                new IncantationRules.Candidate(3, 19.0f, 20.0f, 0.25));
        assertEquals(0, IncantationRules.selectHealTarget(candidates));
        // Same set in another order still picks candidate id 1.
        List<IncantationRules.Candidate> reordered = List.of(candidates.get(2), candidates.get(0), candidates.get(1));
        assertEquals(1, IncantationRules.selectHealTarget(reordered));
        assertEquals(1, reordered.get(IncantationRules.selectHealTarget(reordered)).id());
    }

    @Test
    void ratiosWithinEpsilonAreTiesAndGoToTheNearestAlly() {
        // Far: 10/20.00002 = 0.4999995 (slightly LOWER); near: 10/20 = 0.5. Difference 5e-7 < 1e-6 -> tie -> nearest.
        List<IncantationRules.Candidate> candidates = List.of(
                new IncantationRules.Candidate(1, 10.0f, 20.00002f, 81.0),
                new IncantationRules.Candidate(2, 10.0f, 20.0f, 1.0));
        assertEquals(1, IncantationRules.selectHealTarget(candidates));
        // The same candidates such that the nearer one has the slightly lower ratio: still the nearer one.
        List<IncantationRules.Candidate> flipped = List.of(
                new IncantationRules.Candidate(2, 10.0f, 20.0f, 1.0),
                new IncantationRules.Candidate(1, 10.0f, 20.00002f, 81.0));
        assertEquals(0, IncantationRules.selectHealTarget(flipped));
    }

    @Test
    void ratioDifferenceAboveEpsilonIsNotATieAndBeatsDistance() {
        // Far: 10/20.001 = 0.499975 (clearly lower); near: 0.5. The lower ratio wins regardless of distance.
        List<IncantationRules.Candidate> candidates = List.of(
                new IncantationRules.Candidate(1, 10.0f, 20.001f, 81.0),
                new IncantationRules.Candidate(2, 10.0f, 20.0f, 1.0));
        assertEquals(0, IncantationRules.selectHealTarget(candidates));
    }

    @Test
    void nearTiesAreComparedPairwiseAgainstTheCurrentBest() {
        // A: 10/20 = 0.5 (distance 10); B: 10/20.00002 = ~0.49999948 (distance 9);
        // C: 10/20.00004 = ~0.499999 (distance 4). Every consecutive difference is below 1e-6,
        // so each comparison is a tie resolved by distance: A vs B -> B, then B vs C -> C.
        List<IncantationRules.Candidate> candidates = List.of(
                new IncantationRules.Candidate(1, 10.0f, 20.0f, 100.0),
                new IncantationRules.Candidate(2, 10.0f, 20.00002f, 81.0),
                new IncantationRules.Candidate(3, 10.0f, 20.00004f, 16.0));
        assertEquals(2, IncantationRules.selectHealTarget(candidates));
        // Without the nearer C candidate, B simply beats the farther A.
        assertEquals(1, IncantationRules.selectHealTarget(candidates.subList(0, 2)));
    }

    @Test
    void exactTiesPreferNearestThenSmallestEntityId() {
        // All at 50%: ids 1 (distance 3), 2 (distance 1), 3 (distance 1) -> nearest tie -> smaller id 2.
        List<IncantationRules.Candidate> candidates = List.of(
                new IncantationRules.Candidate(1, 10.0f, 20.0f, 9.0),
                new IncantationRules.Candidate(3, 5.0f, 10.0f, 1.0),
                new IncantationRules.Candidate(2, 10.0f, 20.0f, 1.0));
        assertEquals(2, candidates.get(IncantationRules.selectHealTarget(candidates)).id());
        // Same ratio, same distance, different ids -> smaller id regardless of list order.
        List<IncantationRules.Candidate> samePlace = List.of(
                new IncantationRules.Candidate(8, 10.0f, 20.0f, 4.0),
                new IncantationRules.Candidate(4, 10.0f, 20.0f, 4.0));
        assertEquals(4, samePlace.get(IncantationRules.selectHealTarget(samePlace)).id());
        List<IncantationRules.Candidate> reverse = List.of(samePlace.get(1), samePlace.get(0));
        assertEquals(4, reverse.get(IncantationRules.selectHealTarget(reverse)).id());
    }

    @Test
    void invalidOrFullHealthCandidatesAreIgnored() {
        List<IncantationRules.Candidate> invalid = Arrays.asList(
                null,
                new IncantationRules.Candidate(1, 20.0f, 20.0f, 0.0),   // full health
                new IncantationRules.Candidate(2, 0.0f, 20.0f, 0.0),    // dead
                new IncantationRules.Candidate(3, 10.0f, 0.0f, 0.0),    // no maximum health
                new IncantationRules.Candidate(4, -4.0f, 20.0f, 0.0),   // nonsense health
                new IncantationRules.Candidate(5, 10.0f, -20.0f, 0.0)); // nonsense maximum
        assertEquals(-1, IncantationRules.selectHealTarget(invalid));
        assertEquals(-1, IncantationRules.selectHealTarget(List.of()));
        assertEquals(-1, IncantationRules.selectHealTarget(null));
        // A valid wounded candidate among invalid ones is still chosen, even when listed last.
        IncantationRules.Candidate wounded = new IncantationRules.Candidate(9, 19.0f, 20.0f, 100.0);
        List<IncantationRules.Candidate> mixed = Arrays.asList(
                null, invalid.get(1), invalid.get(2), invalid.get(3), wounded);
        assertEquals(wounded.id(), mixed.get(IncantationRules.selectHealTarget(mixed)).id());
    }

    @Test
    void cooldownIsSixTicksByDefaultAndAtLeastOneTickAfterAHeal() {
        // Default incantation.cooldownSeconds = 0.3 -> 6 ticks.
        assertEquals(6, IncantationRules.cooldownTicks(0.3));
        assertEquals(1, IncantationRules.cooldownTicks(0.0), "a successful heal still costs at least one tick");
        assertEquals(1, IncantationRules.cooldownTicks(-2.0));
        assertEquals(1, IncantationRules.cooldownTicks(0.01));
        assertEquals(25, IncantationRules.cooldownTicks(1.25));
        assertEquals(1200, IncantationRules.cooldownTicks(60.0));
        // The state drains the incantation cooldown by one per online tick.
        PlayerArchetypeState state = new PlayerArchetypeState();
        assertEquals(0, state.getIncantationCooldownTicks());
        state.setIncantationCooldownTicks(IncantationRules.cooldownTicks(0.3));
        for (int tick = 1; tick <= 5; tick++) {
            state.tickCooldowns();
            assertEquals(6 - tick, state.getIncantationCooldownTicks());
        }
        state.tickCooldowns();
        assertEquals(0, state.getIncantationCooldownTicks());
    }

    @Test
    void selfIsNeverAHealTargetButMayShieldHimselfEvenUnderPetsOnly() {
        // AllyRules.isHealableTarget: self -> false even when every other condition is favourable.
        assertFalse(AllyRules.isHealableTarget(AllyPolicy.ALL_PLAYERS, true, true, true, false, false, false, false, false, true, true, false));
        assertFalse(AllyRules.isHealableTarget(AllyPolicy.SMART, true, true, true, false, false, false, false, false, true, true, false));
        // The caster is never a heal target; another wounded, non-fasting ally is.
        assertTrue(AllyRules.isHealableTarget(AllyPolicy.SMART, true, false, true, false, false, false, false, false, true, true, false));
        // Shield rule: a valid self is always included, also under PETS_ONLY.
        assertTrue(AllyRules.isShieldableTarget(AllyPolicy.PETS_ONLY, false, true, true, false, false, false, false, false, true));
        // ...but only when he is a valid target (creative / spectator / dead / invulnerable are excluded).
        assertFalse(AllyRules.isShieldableTarget(AllyPolicy.SMART, true, true, true, false, false, false, false, false, false));
    }
}
