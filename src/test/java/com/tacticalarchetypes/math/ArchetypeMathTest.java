package com.tacticalarchetypes.math;

import static org.junit.jupiter.api.Assertions.assertEquals;
import org.junit.jupiter.api.Test;

class ArchetypeMathTest {

    private static final double EPS = 1.0e-9;

    @Test
    void mushaBerserkScalesLinearlyAndMaxesAtHalfHealth() {
        assertEquals(0.0, ArchetypeMath.mushaBerserkScale(20.0, 20.0), EPS);
        assertEquals(0.5, ArchetypeMath.mushaBerserkScale(15.0, 20.0), EPS);
        assertEquals(1.0, ArchetypeMath.mushaBerserkScale(10.0, 20.0), EPS);
        assertEquals(1.0, ArchetypeMath.mushaBerserkScale(2.0, 20.0), EPS);
        assertEquals(0.0, ArchetypeMath.mushaBerserkScale(0.0, 20.0), EPS);
        assertEquals(0.50, ArchetypeMath.mushaScaledBonus(0.50, 10.0, 20.0), EPS);
        assertEquals(0.25, ArchetypeMath.mushaScaledBonus(0.25, 10.0, 20.0), EPS);
        assertEquals(0.25, ArchetypeMath.mushaScaledBonus(0.50, 15.0, 20.0), EPS);
    }

    @Test
    void mushaAttackSpeedHalfHealthGivesMaxEightyPercentBonus() {
        // 10/20 health, coefficient 1.60, cap 0.80: 1.60 * 0.5 = 0.80 (max at 50% HP)
        assertEquals(0.80, ArchetypeMath.attackSpeedBonus(1.60, 0.80, 10.0, 20.0), EPS);
        // 15/20 health (25% missing): 1.60 * 0.25 = 0.40
        assertEquals(0.40, ArchetypeMath.attackSpeedBonus(1.60, 0.80, 15.0, 20.0), EPS);
    }

    @Test
    void mushaAttackSpeedIsZeroAtFullHealthAndForDeadPlayers() {
        assertEquals(0.0, ArchetypeMath.attackSpeedBonus(1.60, 0.80, 20.0, 20.0), EPS);
        assertEquals(0.0, ArchetypeMath.attackSpeedBonus(1.60, 0.80, 0.0, 20.0), EPS);
        assertEquals(0.0, ArchetypeMath.attackSpeedBonus(1.60, 0.80, 5.0, 0.0), EPS);
    }

    @Test
    void mushaAttackSpeedIsCappedAtLowHealth() {
        // missing 95%: raw 1.52, capped at 0.80
        assertEquals(0.80, ArchetypeMath.attackSpeedBonus(1.60, 0.80, 1.0, 20.0), EPS);
        // with a higher cap the raw value shows: missing 25% -> 0.80 * 0.25 = 0.20
        assertEquals(0.20, ArchetypeMath.attackSpeedBonus(0.80, 1.0, 15.0, 20.0), EPS);
    }

    @Test
    void mushaHealIsRatioOfActualDamageCappedPerHit() {
        assertEquals(0.8, ArchetypeMath.cappedHeal(4.0, 10.0, 0.08), EPS);
        assertEquals(4.0, ArchetypeMath.cappedHeal(4.0, 100.0, 0.08), EPS);
        assertEquals(0.24, ArchetypeMath.cappedHeal(4.0, 3.0, 0.08), EPS);
        assertEquals(0.0, ArchetypeMath.cappedHeal(4.0, 0.0, 0.08), EPS);
        assertEquals(0.0, ArchetypeMath.cappedHeal(4.0, -5.0, 0.08), EPS);
        assertEquals(0.0, ArchetypeMath.cappedHeal(0.0, 10.0, 0.08), EPS);
    }

    @Test
    void incantationUsesSameCappedHealFormula() {
        assertEquals(1.5, ArchetypeMath.cappedHeal(4.0, 10.0, 0.15), EPS);
        assertEquals(4.0, ArchetypeMath.cappedHeal(4.0, 100.0, 0.15), EPS);
    }

    @Test
    void liberatorBonusIsStacksTimesPerStack() {
        assertEquals(2.0, ArchetypeMath.liberatorBonus(20, 0.10), EPS);
        assertEquals(0.5, ArchetypeMath.liberatorBonus(5, 0.10), EPS);
        assertEquals(0.0, ArchetypeMath.liberatorBonus(0, 0.10), EPS);
    }

    @Test
    void mysticStacksFromUseTicks() {
        assertEquals(0, ArchetypeMath.stacksFromUseTicks(0, 20, 3));
        assertEquals(0, ArchetypeMath.stacksFromUseTicks(19, 20, 3));
        assertEquals(1, ArchetypeMath.stacksFromUseTicks(20, 20, 3));
        assertEquals(1, ArchetypeMath.stacksFromUseTicks(39, 20, 3));
        assertEquals(2, ArchetypeMath.stacksFromUseTicks(40, 20, 3));
        assertEquals(2, ArchetypeMath.stacksFromUseTicks(59, 20, 3));
        assertEquals(3, ArchetypeMath.stacksFromUseTicks(60, 20, 3));
        assertEquals(3, ArchetypeMath.stacksFromUseTicks(1000, 20, 3));
        assertEquals(0, ArchetypeMath.stacksFromUseTicks(100, 20, 0));
        assertEquals(5, ArchetypeMath.stacksFromUseTicks(5, 0, 10), "ticksPerStack is guarded to at least 1");
    }

    @Test
    void phalanxSneakMultiplier() {
        assertEquals(0.6, ArchetypeMath.phalanxMultiplier(0.40), EPS);
        assertEquals(1.0, ArchetypeMath.phalanxMultiplier(0.0), EPS);
        assertEquals(0.05, ArchetypeMath.phalanxMultiplier(0.95), EPS);
        assertEquals(0.0, ArchetypeMath.phalanxMultiplier(1.0), EPS);
        assertEquals(1.0, ArchetypeMath.phalanxMultiplier(-0.5), EPS);
    }

    @Test
    void reaperHealCountsAtMostMaxTargets() {
        assertEquals(1.0, ArchetypeMath.reaperHeal(1, 3, 1.0), EPS);
        assertEquals(3.0, ArchetypeMath.reaperHeal(3, 3, 1.0), EPS);
        assertEquals(3.0, ArchetypeMath.reaperHeal(5, 3, 1.0), EPS);
        assertEquals(0.0, ArchetypeMath.reaperHeal(0, 3, 1.0), EPS);
        assertEquals(1.5, ArchetypeMath.reaperHeal(3, 3, 0.5), EPS);
    }

    @Test
    void chainHopsDecayByRatio() {
        assertEquals(8.5, ArchetypeMath.hopDamage(10.0, 0.85), EPS);
        assertEquals(7.225, ArchetypeMath.hopDamage(8.5, 0.85), EPS);
        assertEquals(0.0, ArchetypeMath.hopDamage(0.0, 0.85), EPS);
        assertEquals(0.0, ArchetypeMath.hopDamage(10.0, 0.0), EPS);
    }

    @Test
    void secondsToTicksRoundsToNearestTick() {
        assertEquals(20, ArchetypeMath.secondsToTicks(1.0));
        assertEquals(6, ArchetypeMath.secondsToTicks(0.3));
        assertEquals(10, ArchetypeMath.secondsToTicks(0.5));
        assertEquals(1, ArchetypeMath.secondsToTicks(0.05));
        assertEquals(60, ArchetypeMath.secondsToTicks(3.0));
        assertEquals(200, ArchetypeMath.secondsToTicks(10.0));
        assertEquals(1200, ArchetypeMath.secondsToTicks(60.0));
        assertEquals(2400, ArchetypeMath.secondsToTicks(120.0));
        assertEquals(0, ArchetypeMath.secondsToTicks(0.0));
        assertEquals(0, ArchetypeMath.secondsToTicks(-1.0));
    }

    @Test
    void ticksPerStackAndLiberationTicksAreAtLeastOne() {
        assertEquals(1, ArchetypeMath.ticksPerStack(0.0));
        assertEquals(20, ArchetypeMath.ticksPerStack(1.0));
        assertEquals(1, ArchetypeMath.ticksPerStack(0.01));
        assertEquals(1, ArchetypeMath.liberationTicks(0.0));
        assertEquals(60, ArchetypeMath.liberationTicks(3.0));
        assertEquals(200, ArchetypeMath.liberationTicks(10.0));
    }
}
