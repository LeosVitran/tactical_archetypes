package com.tacticalarchetypes.state;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import com.tacticalarchetypes.math.ArchetypeMath;
import com.tacticalarchetypes.math.LiberatorClock;
import com.tacticalarchetypes.math.LiberatorClock.HitOutcome;
import org.junit.jupiter.api.Test;

class LiberatorClockTest {

    private static final int MAX = 20;
    private static final int PER_STACK = 20; // 1.0 s
    private static final double BONUS_PER_STACK = 0.10;
    private static final int LIBERATION = 600; // explicit long countdown parameter (30 s) for the generic path
    private static final double EPS = 1.0e-9;

    private static void advance(LiberatorClock clock, int ticks, int maxStacks, int ticksPerStack) {
        for (int i = 0; i < ticks; i++) {
            clock.tick(maxStacks, ticksPerStack);
        }
    }

    @Test
    void freshClockIsEmpty() {
        LiberatorClock clock = new LiberatorClock();
        assertEquals(0, clock.stacks());
        assertEquals(0, clock.chargeTicks());
        assertEquals(0, clock.remainingTicks());
        assertEquals(0.0, clock.bonus(), EPS);
        assertFalse(clock.isLiberated());
    }

    @Test
    void chargesOneStackPerTwentyTicksUpToTwenty() {
        LiberatorClock clock = new LiberatorClock();
        advance(clock, 19, MAX, PER_STACK);
        assertEquals(0, clock.stacks());
        assertEquals(19, clock.chargeTicks());
        clock.tick(MAX, PER_STACK);
        assertEquals(1, clock.stacks(), "20 online ticks give the first stack");
        assertEquals(0, clock.chargeTicks());

        advance(clock, 379, MAX, PER_STACK); // total 399 ticks
        assertEquals(19, clock.stacks());
        assertEquals(19, clock.chargeTicks());
        clock.tick(MAX, PER_STACK); // total 400 ticks = 20 s
        assertEquals(20, clock.stacks());
        assertEquals(0, clock.chargeTicks());

        // Full: no further growth, accumulator stays at zero.
        advance(clock, 200, MAX, PER_STACK);
        assertEquals(20, clock.stacks());
        assertEquals(0, clock.chargeTicks());
    }

    @Test
    void defaultLiberationDurationIsThreeSecondsSixtyTicks() {
        assertEquals(60, ArchetypeMath.liberationTicks(3.0));
        assertEquals(200, ArchetypeMath.liberationTicks(10.0));
    }

    @Test
    void hitAtFullStacksTriggersAndConsumesEverything() {
        LiberatorClock clock = new LiberatorClock();
        advance(clock, 400, MAX, PER_STACK);
        assertEquals(20, clock.stacks());

        HitOutcome outcome = clock.onHit(MAX, BONUS_PER_STACK, LIBERATION);
        assertEquals(HitOutcome.TRIGGERED, outcome);
        assertEquals(0, clock.stacks());
        assertEquals(0, clock.chargeTicks());
        assertEquals(LIBERATION, clock.remainingTicks());
        assertEquals(2.0, clock.bonus(), EPS);
        assertTrue(clock.isLiberated());
    }

    @Test
    void partialStacksLockBonusOfConsumedStacks() {
        LiberatorClock clock = new LiberatorClock();
        advance(clock, 100, MAX, PER_STACK); // 5 stacks
        assertEquals(5, clock.stacks());
        assertEquals(HitOutcome.TRIGGERED, clock.onHit(MAX, BONUS_PER_STACK, LIBERATION));
        assertEquals(0.5, clock.bonus(), EPS);
        assertEquals(0, clock.stacks());
        assertEquals(LIBERATION, clock.remainingTicks());
    }

    @Test
    void duringLiberationStacksDoNotGrowAndHitsChangeNothing() {
        LiberatorClock clock = new LiberatorClock();
        advance(clock, 400, MAX, PER_STACK);
        clock.onHit(MAX, BONUS_PER_STACK, LIBERATION);

        advance(clock, 599, MAX, PER_STACK);
        assertEquals(1, clock.remainingTicks());
        assertEquals(0, clock.stacks(), "no stacks build while liberated");
        assertEquals(0, clock.chargeTicks());
        assertEquals(2.0, clock.bonus(), EPS, "bonus stays locked for the whole duration");

        HitOutcome during = clock.onHit(MAX, BONUS_PER_STACK, LIBERATION);
        assertEquals(HitOutcome.ALREADY_LIBERATED, during);
        assertEquals(1, clock.remainingTicks(), "a hit during liberation must not refresh or extend it");
        assertEquals(2.0, clock.bonus(), EPS);
        assertEquals(0, clock.stacks());
    }

    @Test
    void lastTickClearsEverythingAndRechargeStartsFromZero() {
        LiberatorClock clock = new LiberatorClock();
        advance(clock, 400, MAX, PER_STACK);
        clock.onHit(MAX, BONUS_PER_STACK, LIBERATION);
        advance(clock, 599, MAX, PER_STACK);
        clock.tick(MAX, PER_STACK); // remaining hits zero
        assertEquals(0, clock.remainingTicks());
        assertEquals(0.0, clock.bonus(), EPS);
        assertEquals(0, clock.stacks());
        assertEquals(0, clock.chargeTicks());
        assertFalse(clock.isLiberated());

        advance(clock, 19, MAX, PER_STACK);
        assertEquals(0, clock.stacks(), "recharge restarts from zero after liberation ended");
        assertEquals(19, clock.chargeTicks());
        clock.tick(MAX, PER_STACK);
        assertEquals(1, clock.stacks());

        advance(clock, 380, MAX, PER_STACK); // total 400 after the end
        assertEquals(20, clock.stacks());
        assertEquals(0, clock.chargeTicks());
    }

    @Test
    void defaultDurationPathIsSixtyTicks() {
        int ticks = ArchetypeMath.liberationTicks(3.0);
        LiberatorClock clock = new LiberatorClock();
        advance(clock, 400, MAX, PER_STACK);
        assertEquals(HitOutcome.TRIGGERED, clock.onHit(MAX, BONUS_PER_STACK, ticks));
        advance(clock, ticks - 1, MAX, PER_STACK);
        assertEquals(1, clock.remainingTicks());
        assertEquals(2.0, clock.bonus(), EPS);
        assertEquals(0, clock.stacks());
        clock.tick(MAX, PER_STACK);
        assertEquals(0, clock.remainingTicks());
        assertEquals(0.0, clock.bonus(), EPS);
    }

    @Test
    void hitWithZeroStacksOnlyResetsChargeAccumulator() {
        LiberatorClock clock = new LiberatorClock();
        advance(clock, 15, MAX, PER_STACK);
        assertEquals(0, clock.stacks());
        assertEquals(15, clock.chargeTicks());

        HitOutcome outcome = clock.onHit(MAX, BONUS_PER_STACK, LIBERATION);
        assertEquals(HitOutcome.NO_STACKS, outcome);
        assertEquals(0, clock.chargeTicks(), "charge timer restarts from the hit");
        assertEquals(0, clock.remainingTicks());
        assertEquals(0.0, clock.bonus(), EPS);
        assertEquals(0, clock.stacks());

        advance(clock, 19, MAX, PER_STACK);
        assertEquals(0, clock.stacks(), "19 ticks after the hit are not yet a stack");
        clock.tick(MAX, PER_STACK);
        assertEquals(1, clock.stacks());
    }

    @Test
    void hitWithZeroStacksAndNoChargeResetsToZero() {
        LiberatorClock clock = new LiberatorClock();
        assertEquals(HitOutcome.NO_STACKS, clock.onHit(MAX, BONUS_PER_STACK, LIBERATION));
        assertEquals(0, clock.chargeTicks());
        assertEquals(0, clock.remainingTicks());
        assertEquals(0.0, clock.bonus(), EPS);
    }

    @Test
    void clearDropsStacksAndLiberation() {
        LiberatorClock clock = new LiberatorClock();
        advance(clock, 400, MAX, PER_STACK);
        clock.onHit(MAX, BONUS_PER_STACK, LIBERATION);
        advance(clock, 10, MAX, PER_STACK);
        clock.clear();
        assertEquals(0, clock.stacks());
        assertEquals(0, clock.chargeTicks());
        assertEquals(0, clock.remainingTicks());
        assertEquals(0.0, clock.bonus(), EPS);
    }

    @Test
    void clearFromSavedStateDropsStacksAndCharge() {
        LiberatorClock clock = new LiberatorClock(7, 12, 0, 0.0);
        assertEquals(7, clock.stacks());
        assertEquals(12, clock.chargeTicks());
        clock.clear();
        assertEquals(0, clock.stacks());
        assertEquals(0, clock.chargeTicks());
    }

    @Test
    void decodingClampsToSaneState() {
        // Remaining time zero discards a stray bonus; liberated saves hold no stacks.
        LiberatorClock idle = new LiberatorClock(3, 5, 0, 1.5);
        assertEquals(3, idle.stacks());
        assertEquals(5, idle.chargeTicks());
        assertEquals(0.0, idle.bonus(), EPS);

        LiberatorClock liberated = new LiberatorClock(9, 9, 50, 1.2);
        assertEquals(0, liberated.stacks());
        assertEquals(0, liberated.chargeTicks());
        assertEquals(50, liberated.remainingTicks());
        assertEquals(1.2, liberated.bonus(), EPS);

        LiberatorClock negative = new LiberatorClock(-5, -2, -1, -3.0);
        assertEquals(0, negative.stacks());
        assertEquals(0, negative.chargeTicks());
        assertEquals(0, negative.remainingTicks());
        assertEquals(0.0, negative.bonus(), EPS);
    }

    @Test
    void loweringMaxStacksTruncatesSavedStacks() {
        LiberatorClock clock = new LiberatorClock(20, 0, 0, 0.0);
        clock.tick(10, PER_STACK);
        assertEquals(10, clock.stacks());
        assertEquals(0, clock.chargeTicks());
        // Trigger locks only the stacks allowed by the current config.
        assertEquals(HitOutcome.TRIGGERED, clock.onHit(10, BONUS_PER_STACK, LIBERATION));
        assertEquals(1.0, clock.bonus(), EPS);
    }
}
