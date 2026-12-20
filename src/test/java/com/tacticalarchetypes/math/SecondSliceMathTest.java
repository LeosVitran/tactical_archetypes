package com.tacticalarchetypes.math;

import static org.junit.jupiter.api.Assertions.assertEquals;
import org.junit.jupiter.api.Test;

/**
 * Pure formulas of the second content slice: Mystic Caster (mystic), Phalanx Caster (phalanx) and Reaper
 * (reaper). No game is started; every assertion is plain arithmetic.
 */
class SecondSliceMathTest {

    private static final double EPS = 1.0e-9;

    // ---------------------------------------------------------------- Mystic Caster / mystic

    @Test
    void mysticThresholdsAtDefaultOneSecondPerStack() {
        double secondsPerStack = 1.0; // default mystic.secondsPerStack (owner ruling, PLAN section 16)
        int maxStacks = 3;            // default mystic.maxStacks
        assertEquals(20, ArchetypeMath.ticksPerStack(secondsPerStack));
        int[] ticks = {0, 19, 20, 39, 40, 59, 60};
        int[] expected = {0, 0, 1, 1, 2, 2, 3};
        for (int i = 0; i < ticks.length; i++) {
            assertEquals(expected[i], ArchetypeMath.mysticStacks(ticks[i], secondsPerStack, maxStacks),
                    "ticks=" + ticks[i]);
        }
    }

    @Test
    void mysticStacksAreCappedAtMaxStacks() {
        // Default cap 3: holding past 60 ticks (full draw) never exceeds 3 stacks.
        assertEquals(3, ArchetypeMath.mysticStacks(61, 1.0, 3));
        assertEquals(3, ArchetypeMath.mysticStacks(80, 1.0, 3));
        assertEquals(3, ArchetypeMath.mysticStacks(1000, 1.0, 3));
        // A lower cap truncates.
        assertEquals(1, ArchetypeMath.mysticStacks(60, 1.0, 1));
        assertEquals(1, ArchetypeMath.mysticStacks(20, 1.0, 1));
        assertEquals(0, ArchetypeMath.mysticStacks(19, 1.0, 1)); // a lower cap never lowers the threshold
        // A higher cap allows more.
        assertEquals(4, ArchetypeMath.mysticStacks(80, 1.0, 5));
        assertEquals(5, ArchetypeMath.mysticStacks(100, 1.0, 5));
        assertEquals(5, ArchetypeMath.mysticStacks(1000, 1.0, 5));
        // Guard rails.
        assertEquals(0, ArchetypeMath.mysticStacks(-5, 1.0, 3));
        assertEquals(0, ArchetypeMath.mysticStacks(100, 1.0, 0));
    }

    @Test
    void mysticStacksFollowConfiguredSecondsPerStack() {
        // mystic.secondsPerStack = 2.0 -> 40 ticks per stack, still capped at maxStacks.
        assertEquals(40, ArchetypeMath.ticksPerStack(2.0));
        int[] ticks = {0, 19, 20, 39, 40, 59, 60, 79, 80, 119, 120, 160, 1000};
        int[] expected = {0, 0, 0, 0, 1, 1, 1, 1, 2, 2, 3, 3, 3};
        for (int i = 0; i < ticks.length; i++) {
            assertEquals(expected[i], ArchetypeMath.mysticStacks(ticks[i], 2.0, 3), "ticks=" + ticks[i]);
        }
        // The per-stack value is rounded to whole ticks first: 0.5 s -> 10 ticks, 0.3 s -> 6 ticks.
        assertEquals(3, ArchetypeMath.mysticStacks(30, 0.5, 3));
        assertEquals(1, ArchetypeMath.mysticStacks(6, 0.3, 3));
        assertEquals(0, ArchetypeMath.mysticStacks(5, 0.3, 3));
    }

    @Test
    void mysticChargeGlyphsShowFilledAndHollowDots() {
        assertEquals("\u25CB\u25CB\u25CB", ArchetypeMath.mysticChargeGlyphs(0, 3));
        assertEquals("\u25CF\u25CB\u25CB", ArchetypeMath.mysticChargeGlyphs(1, 3));
        assertEquals("\u25CF\u25CF\u25CB", ArchetypeMath.mysticChargeGlyphs(2, 3));
        assertEquals("\u25CF\u25CF\u25CF", ArchetypeMath.mysticChargeGlyphs(3, 3));
        // Out-of-range stacks are clamped so the bar never shows more or fewer than maxStacks glyphs.
        assertEquals("\u25CF\u25CF\u25CF", ArchetypeMath.mysticChargeGlyphs(7, 3));
        assertEquals("\u25CB\u25CB\u25CB", ArchetypeMath.mysticChargeGlyphs(-2, 3));
        assertEquals("", ArchetypeMath.mysticChargeGlyphs(2, 0));
        assertEquals("\u25CF\u25CB\u25CB\u25CB\u25CB", ArchetypeMath.mysticChargeGlyphs(1, 5));
    }

    @Test
    void mysticExtraArrowBaseDamageIsTwoTimesRatio() {
        // Default ratio 0.50: base damage 1.0 (half of the vanilla arrow base damage 2.0).
        assertEquals(1.0, ArchetypeMath.mysticExtraArrowBaseDamage(0.50), EPS);
        assertEquals(2.0, ArchetypeMath.mysticExtraArrowBaseDamage(1.0), EPS);
        assertEquals(0.5, ArchetypeMath.mysticExtraArrowBaseDamage(0.25), EPS);
        assertEquals(0.0, ArchetypeMath.mysticExtraArrowBaseDamage(0.0), EPS);
        assertEquals(0.0, ArchetypeMath.mysticExtraArrowBaseDamage(-1.0), EPS);
        // The config caps the ratio at 2.0.
        assertEquals(4.0, ArchetypeMath.mysticExtraArrowBaseDamage(2.0), EPS);
        assertEquals(4.0, ArchetypeMath.mysticExtraArrowBaseDamage(5.0), EPS);
    }

    // ---------------------------------------------------------------- Phalanx Caster / phalanx

    @Test
    void phalanxSneakDamageIsReducedByConfiguredFraction() {
        // Default reduction 0.40: 10 damage -> 6.0 HP (60%).
        assertEquals(6.0f, ArchetypeMath.phalanxDamageAfterReduction(10.0f, 0.40), 1.0e-5f);
        assertEquals(4.5f, ArchetypeMath.phalanxDamageAfterReduction(7.5f, 0.40), 1.0e-5f);
        assertEquals(12.0f, ArchetypeMath.phalanxDamageAfterReduction(20.0f, 0.40), 1.0e-5f);
        // Other configured reductions.
        assertEquals(7.0f, ArchetypeMath.phalanxDamageAfterReduction(10.0f, 0.30), 1.0e-5f);
        assertEquals(10.0f, ArchetypeMath.phalanxDamageAfterReduction(10.0f, 0.0), 1.0e-5f);
        assertEquals(0.5f, ArchetypeMath.phalanxDamageAfterReduction(10.0f, 0.95), 1.0e-5f);
        // Zero / negative / out-of-range reductions never amplify or turn damage negative.
        assertEquals(0.0f, ArchetypeMath.phalanxDamageAfterReduction(0.0f, 0.40), 1.0e-5f);
        assertEquals(0.0f, ArchetypeMath.phalanxDamageAfterReduction(-3.0f, 0.40), 1.0e-5f);
        assertEquals(10.0f, ArchetypeMath.phalanxDamageAfterReduction(10.0f, -0.5), 1.0e-5f);
        assertEquals(0.0f, ArchetypeMath.phalanxDamageAfterReduction(10.0f, 1.0), 1.0e-5f);
    }

    @Test
    void phalanxBurstCooldownSecondsBecomeTicks() {
        // Default burstCooldownSeconds = 3.0 -> 60 ticks.
        assertEquals(60, ArchetypeMath.secondsToTicks(3.0));
        assertEquals(10, ArchetypeMath.secondsToTicks(0.5));
        assertEquals(25, ArchetypeMath.secondsToTicks(1.25));
        assertEquals(2400, ArchetypeMath.secondsToTicks(120.0));
        assertEquals(0, ArchetypeMath.secondsToTicks(0.0), "a zero cooldown allows a burst on every hit");
    }

    // ---------------------------------------------------------------- Reaper / reaper

    @Test
    void reaperHealedCountCapsAtMaxTargetsIncludingMainTarget() {
        assertEquals(1, ArchetypeMath.reaperHealedCount(1, 3)); // main target only -> 1
        assertEquals(2, ArchetypeMath.reaperHealedCount(2, 3));
        assertEquals(3, ArchetypeMath.reaperHealedCount(3, 3)); // main + 2 splashed -> 3
        assertEquals(3, ArchetypeMath.reaperHealedCount(4, 3));
        assertEquals(3, ArchetypeMath.reaperHealedCount(5, 3)); // main + 4 splashed -> still 3
        assertEquals(3, ArchetypeMath.reaperHealedCount(50, 3));
        assertEquals(0, ArchetypeMath.reaperHealedCount(0, 3), "no damaged enemy -> nothing counted");
        assertEquals(0, ArchetypeMath.reaperHealedCount(-1, 3));
        // Configurable cap.
        assertEquals(1, ArchetypeMath.reaperHealedCount(5, 1));
        assertEquals(5, ArchetypeMath.reaperHealedCount(5, 16));
        assertEquals(0, ArchetypeMath.reaperHealedCount(5, 0));
    }

    @Test
    void reaperHealIsOneHpPerCountedEnemy() {
        assertEquals(1.0, ArchetypeMath.reaperHeal(1, 3, 1.0), EPS);
        assertEquals(2.0, ArchetypeMath.reaperHeal(2, 3, 1.0), EPS);
        assertEquals(3.0, ArchetypeMath.reaperHeal(3, 3, 1.0), EPS);
        assertEquals(3.0, ArchetypeMath.reaperHeal(5, 3, 1.0), EPS);
        assertEquals(3.0, ArchetypeMath.reaperHeal(5, 3, 1.0), EPS);
        // Configurable values.
        assertEquals(6.0, ArchetypeMath.reaperHeal(5, 3, 2.0), EPS);
        assertEquals(1.5, ArchetypeMath.reaperHeal(3, 3, 0.5), EPS);
        assertEquals(1.0, ArchetypeMath.reaperHeal(5, 1, 1.0), EPS);
        assertEquals(0.0, ArchetypeMath.reaperHeal(5, 3, 0.0), EPS);
        assertEquals(0.0, ArchetypeMath.reaperHeal(0, 3, 1.0), EPS);
    }

    @Test
    void reaperSplashIsRatioOfActualDamage() {
        // Default ratio 0.50.
        assertEquals(5.0f, ArchetypeMath.reaperSplashDamage(10.0f, 0.50), 1.0e-5f);
        assertEquals(6.0f, ArchetypeMath.reaperSplashDamage(12.0f, 0.50), 1.0e-5f);
        assertEquals(3.0f, ArchetypeMath.reaperSplashDamage(3.0f, 1.0), 1.0e-5f);
        assertEquals(0.0f, ArchetypeMath.reaperSplashDamage(10.0f, 0.0), 1.0e-5f);
        assertEquals(0.0f, ArchetypeMath.reaperSplashDamage(0.0f, 0.50), 1.0e-5f);
        assertEquals(0.0f, ArchetypeMath.reaperSplashDamage(-4.0f, 0.50), 1.0e-5f);
        // Ratios outside the configured 0..1 range are clamped.
        assertEquals(10.0f, ArchetypeMath.reaperSplashDamage(10.0f, 2.0), 1.0e-5f);
        assertEquals(0.0f, ArchetypeMath.reaperSplashDamage(10.0f, -0.5), 1.0e-5f);
    }
}
