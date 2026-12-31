package com.tacticalarchetypes.math;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;
import com.tacticalarchetypes.state.PlayerArchetypeState;
import java.util.UUID;
import org.junit.jupiter.api.Test;

/**
 * Pure logic of Guardian (guardian): no stacking / no refresh, never overwriting an equal or stronger pool,
 * own-share accounting on expiry and the cooldown state. No game is started.
 */
class GuardianRulesTest {

    private static final double EPS = 1.0e-9;
    private static final UUID TARGET = UUID.fromString("00000000-0000-0000-0000-000000000001");
    private static final UUID OTHER = UUID.fromString("00000000-0000-0000-0000-000000000002");

    @Test
    void vanillaAbsorptionCapacityIsFourPerEffectLevel() {
        assertEquals(0.0, GuardianRules.vanillaAbsorptionCapacity(-1), EPS); // no effect
        assertEquals(4.0, GuardianRules.vanillaAbsorptionCapacity(0), EPS);  // Absorption I
        assertEquals(8.0, GuardianRules.vanillaAbsorptionCapacity(1), EPS);  // Absorption II
        assertEquals(12.0, GuardianRules.vanillaAbsorptionCapacity(2), EPS);
        assertEquals(24.0, GuardianRules.vanillaAbsorptionCapacity(5), EPS);
    }

    @Test
    void grantedShareIsTheDeficitToTheConfiguredAmountNotAnAddition() {
        assertEquals(4.0, GuardianRules.grantedFor(0.0f, 4.0), EPS);
        assertEquals(2.0, GuardianRules.grantedFor(2.0f, 4.0), EPS);   // vanilla 2 topped up to 4: our share is 2
        assertEquals(0.5, GuardianRules.grantedFor(3.5f, 4.0), EPS);
        assertEquals(0.0, GuardianRules.grantedFor(4.0f, 4.0), EPS);
        assertEquals(0.0, GuardianRules.grantedFor(5.0f, 4.0), EPS);  // already higher: nothing of ours
        assertEquals(4.0, GuardianRules.grantedFor(-1.0f, 4.0), EPS); // negative prior is treated as zero
        assertEquals(6.0, GuardianRules.grantedFor(0.0f, 6.0), EPS);
        assertEquals(2.0, GuardianRules.grantedFor(4.0f, 6.0), EPS);
        assertEquals(0.0, GuardianRules.grantedFor(0.0f, 0.0), EPS);
    }

    @Test
    void equalOrHigherCurrentAbsorptionIsNotOverwritten() {
        // Default configured absorption 4.0.
        assertEquals(GuardianRules.Decision.ABSORPTION_NOT_LOWER,
                GuardianRules.evaluate(false, 4.0f, 4.0, false, -1));
        assertEquals(GuardianRules.Decision.ABSORPTION_NOT_LOWER,
                GuardianRules.evaluate(false, 5.5f, 4.0, false, -1));
        assertEquals(GuardianRules.Decision.ABSORPTION_NOT_LOWER,
                GuardianRules.evaluate(false, 8.0f, 4.0, true, 1));
        assertEquals(GuardianRules.Decision.GRANT,
                GuardianRules.evaluate(false, 0.0f, 4.0, false, -1));
        assertEquals(GuardianRules.Decision.GRANT,
                GuardianRules.evaluate(false, 3.99f, 4.0, false, -1));
        // A zero, negative or NaN configured amount can never be granted.
        assertEquals(GuardianRules.Decision.NON_POSITIVE_AMOUNT,
                GuardianRules.evaluate(false, 0.0f, 0.0, false, -1));
        assertEquals(GuardianRules.Decision.NON_POSITIVE_AMOUNT,
                GuardianRules.evaluate(false, 0.0f, -1.0, false, -1));
        assertEquals(GuardianRules.Decision.NON_POSITIVE_AMOUNT,
                GuardianRules.evaluate(false, 0.0f, Double.NaN, false, -1));
    }

    @Test
    void strongerVanillaAbsorptionEffectIsNeverOverwritten() {
        // Absorption II (8) is strictly stronger than our default 4 -> skip.
        assertEquals(GuardianRules.Decision.VANILLA_SHIELD_STRONGER,
                GuardianRules.evaluate(false, 0.0f, 4.0, true, 1));
        assertEquals(GuardianRules.Decision.VANILLA_SHIELD_STRONGER,
                GuardianRules.evaluate(false, 0.0f, 4.0, true, 2));
        // A depleted pool of 4 with our default 4 is already "not lower" and is kept as well.
        assertEquals(GuardianRules.Decision.ABSORPTION_NOT_LOWER,
                GuardianRules.evaluate(false, 4.0f, 4.0, true, 2));
        // Absorption I (4) is not stronger than 4; with an empty pool our shield may be granted.
        assertEquals(GuardianRules.Decision.GRANT,
                GuardianRules.evaluate(false, 0.0f, 4.0, true, 0));
        // With a full Absorption I pool the plain "current >= configured" check skips it.
        assertEquals(GuardianRules.Decision.ABSORPTION_NOT_LOWER,
                GuardianRules.evaluate(false, 4.0f, 4.0, true, 0));
        // The flag hasVanillaAbsorption matters: a stale amplifier without the effect is ignored.
        assertEquals(GuardianRules.Decision.GRANT,
                GuardianRules.evaluate(false, 0.0f, 4.0, false, 2));
        // Configured amount larger than the potion pool: 8 is not stronger than 10 -> may top up.
        assertEquals(GuardianRules.Decision.GRANT,
                GuardianRules.evaluate(false, 8.0f, 10.0, true, 1));
        assertTrue(GuardianRules.isStrongerVanillaAbsorption(1, 4.0));
        assertFalse(GuardianRules.isStrongerVanillaAbsorption(0, 4.0));
        assertFalse(GuardianRules.isStrongerVanillaAbsorption(-1, 0.0));
    }

    @Test
    void liveRecordBlocksStackingAndRefreshUntilItExpires() {
        GuardianShieldBook book = new GuardianShieldBook();
        long now = 1000L;
        assertEquals(GuardianRules.Decision.GRANT, book.evaluate(TARGET, now, 0.0f, 4.0, false, -1));
        GuardianShieldBook.Entry first = book.record(TARGET, now + 120L, GuardianRules.grantedFor(0.0f, 4.0));
        assertEquals(1120L, first.expiresAtGameTime());
        assertEquals(4.0, first.granted(), EPS);
        assertTrue(book.isTracked(TARGET));
        assertEquals(1, book.size());

        // A second block one tick later, even with the pool completely consumed, must neither stack nor refresh.
        assertFalse(book.isDue(TARGET, now + 1L));
        assertEquals(GuardianRules.Decision.ALREADY_SHIELDED, book.evaluate(TARGET, now + 1L, 0.0f, 4.0, false, -1));
        assertEquals(GuardianRules.Decision.ALREADY_SHIELDED, book.evaluate(TARGET, now + 1L, 0.0f, 10.0, false, -1));
        assertEquals(GuardianRules.Decision.ALREADY_SHIELDED, book.evaluate(TARGET, now + 119L, 2.0f, 4.0, false, -1));
        GuardianShieldBook.Entry unchanged = book.active(TARGET);
        assertEquals(1120L, unchanged.expiresAtGameTime(), "the expiry time was not refreshed");
        assertEquals(4.0, unchanged.granted(), EPS);
        assertEquals(1, book.size());

        // Another target is independent of TARGET's record.
        assertEquals(GuardianRules.Decision.GRANT, book.evaluate(OTHER, now + 1L, 0.0f, 4.0, false, -1));
        // At and after the expiry time the old record no longer blocks a new grant, and it is reported as due.
        assertFalse(book.isDue(TARGET, now + 119L));
        assertTrue(book.isDue(TARGET, now + 120L));
        assertTrue(book.isDue(TARGET, now + 500L));
        assertEquals(GuardianRules.Decision.GRANT, book.evaluate(TARGET, now + 120L, 0.0f, 4.0, false, -1));
        // Without a new record the target is simply absent.
        assertFalse(book.isDue(OTHER, now + 1L));
        assertEquals(GuardianRules.Decision.GRANT, book.evaluate(OTHER, now + 180L, 0.0f, 4.0, false, -1));
    }

    @Test
    void topUpWithLowerPriorAbsorptionRecordsOnlyTheDeficitAndLeavesItOnExpiry() {
        GuardianShieldBook book = new GuardianShieldBook();
        long now = 50L;
        float prior = 2.0f; // e.g. a partially consumed vanilla pool
        assertEquals(GuardianRules.Decision.GRANT, book.evaluate(TARGET, now, prior, 4.0, false, -1));
        double granted = GuardianRules.grantedFor(prior, 4.0);
        assertEquals(2.0, granted, EPS);
        // The manager adds the +4 modifier and sets the pool to the configured 4 (not 6).
        float poolAfterGrant = 4.0f;
        book.record(TARGET, now + 120L, granted);
        // Untouched until expiry: our 2 points come off, leaving the prior 2 to the target.
        assertEquals(2.0, GuardianRules.remainingOnExpiry(poolAfterGrant, book.active(TARGET).granted()), EPS);
        assertTrue(book.isDue(TARGET, now + 120L));
        GuardianShieldBook.Entry removed = book.remove(TARGET);
        assertNotNull(removed);
        assertEquals(2.0, removed.granted(), EPS);
        assertNull(book.active(TARGET));
        assertFalse(book.isTracked(TARGET));
    }

    @Test
    void expiryNeverGoesNegativeAndNeverEatsMoreThanGranted() {
        assertEquals(0.0, GuardianRules.remainingOnExpiry(4.0f, 4.0), EPS);   // untouched default shield -> 0
        assertEquals(0.0, GuardianRules.remainingOnExpiry(2.5f, 4.0), EPS);   // partially consumed -> 0, not negative
        assertEquals(0.0, GuardianRules.remainingOnExpiry(0.0f, 4.0), EPS);   // fully consumed -> 0
        assertEquals(4.0, GuardianRules.remainingOnExpiry(6.0f, 2.0), EPS);   // 6 - our 2 = 4 left
        assertEquals(1.0, GuardianRules.remainingOnExpiry(3.0f, 2.0), EPS);
        assertEquals(2.0, GuardianRules.remainingOnExpiry(2.0f, 0.0), EPS);   // nothing of ours -> untouched
        assertEquals(0.0, GuardianRules.remainingOnExpiry(-1.0f, 0.0), EPS);
        assertEquals(2.0, GuardianRules.remainingOnExpiry(2.0f, -3.0), EPS);  // negative granted is clamped to 0
    }

    @Test
    void expiryBoundaryIsReachedAtGameTimeEqualsExpiresAt() {
        assertFalse(GuardianRules.isExpired(120L, 119L));
        assertTrue(GuardianRules.isExpired(120L, 120L));
        assertTrue(GuardianRules.isExpired(120L, 121L));
        assertTrue(GuardianRules.isExpired(0L, 0L));
    }

    @Test
    void bookRecordsQueriesRemovesAndClearsEntries() {
        GuardianShieldBook book = new GuardianShieldBook();
        assertNull(book.active(TARGET));
        assertFalse(book.isTracked(TARGET));
        assertFalse(book.isDue(TARGET, 10L));
        assertNull(book.remove(TARGET));
        assertEquals(0, book.size());

        GuardianShieldBook.Entry a = book.record(TARGET, 220L, 4.0);
        GuardianShieldBook.Entry b = book.record(OTHER, 320L, 3.0);
        assertEquals(TARGET, a.targetId());
        assertEquals(220L, a.expiresAtGameTime());
        assertEquals(4.0, a.granted(), EPS);
        assertEquals(b, book.active(OTHER));
        assertEquals(2, book.size());
        assertTrue(book.isTracked(TARGET));
        assertFalse(book.isTracked(null));
        assertNull(book.active(null));

        assertFalse(book.isDue(TARGET, 219L));
        assertTrue(book.isDue(TARGET, 220L));
        assertTrue(book.isDue(OTHER, 500L));
        assertFalse(book.isDue(TARGET, 100L));

        GuardianShieldBook.Entry removed = book.remove(TARGET);
        assertEquals(a, removed);
        assertNull(book.remove(TARGET));
        assertFalse(book.isTracked(TARGET));
        assertTrue(book.isTracked(OTHER));
        assertEquals(1, book.size());
        book.clear();
        assertEquals(0, book.size());
        assertFalse(book.isTracked(OTHER));
        assertNull(book.active(OTHER));
    }

    @Test
    void expiryPreservesUnspentPotionHeartsAndNewRefills() {
        assertEquals(2, GuardianRules.remainingOnExpiry(4, 2, 2), EPS);
        assertEquals(2, GuardianRules.remainingOnExpiry(3, 2, 2), EPS);
        assertEquals(1, GuardianRules.remainingOnExpiry(1, 2, 2), EPS);
        assertEquals(0, GuardianRules.remainingOnExpiry(0, 2, 2), EPS);
        assertEquals(4, GuardianRules.remainingOnExpiry(4, 2, 4), EPS);
        assertEquals(7, GuardianRules.remainingOnExpiry(7, 2, 8), EPS);
    }

    @Test
    void durationAndCooldownConvertSecondsToTicks() {
        // Defaults: duration 6.0 s -> 120 ticks; cooldown 10.0 s -> 200 ticks.
        assertEquals(120, GuardianRules.durationTicks(6.0));
        assertEquals(10, GuardianRules.durationTicks(0.5));
        assertEquals(1, GuardianRules.durationTicks(0.0), "a granted shield lasts at least one tick");
        assertEquals(1, GuardianRules.durationTicks(-3.0));
        assertEquals(2400, GuardianRules.durationTicks(120.0));
        assertEquals(200, GuardianRules.cooldownTicks(10.0));
        assertEquals(0, GuardianRules.cooldownTicks(0.0), "a zero cooldown allows every qualifying block to trigger");
        assertEquals(6000, GuardianRules.cooldownTicks(300.0));
    }

    @Test
    void guardianCooldownDrainsByOnePerTickAndNeverGoesNegative() {
        PlayerArchetypeState state = new PlayerArchetypeState();
        assertEquals(0, state.getGuardianCooldownTicks());
        state.setGuardianCooldownTicks(GuardianRules.cooldownTicks(10.0));
        assertEquals(200, state.getGuardianCooldownTicks());
        for (int tick = 1; tick <= 199; tick++) {
            state.tickCooldowns();
        }
        assertEquals(1, state.getGuardianCooldownTicks());
        state.tickCooldowns();
        assertEquals(0, state.getGuardianCooldownTicks());
        state.tickCooldowns();
        assertEquals(0, state.getGuardianCooldownTicks());
    }
}
