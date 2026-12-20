package com.tacticalarchetypes.math;

import net.minecraft.world.entity.LivingEntity;

/**
 * Pure, side-effect free formulas shared by the handlers and the unit tests.
 * Nothing in here touches the registry, a level or the config system.
 */
public final class ArchetypeMath {

    private ArchetypeMath() {
    }

    public static double clamp(double value, double min, double max) {
        if (value < min) {
            return min;
        }
        if (value > max) {
            return max;
        }
        return value;
    }

    /** Rounds seconds to ticks (20 ticks per second); never negative. */
    public static int secondsToTicks(double seconds) {
        if (!(seconds > 0.0) || Double.isNaN(seconds)) {
            return 0;
        }
        return (int) Math.round(seconds * 20.0);
    }

    /** Ticks needed for one stack; at least 1. */
    public static int ticksPerStack(double secondsPerStack) {
        return Math.max(1, secondsToTicks(secondsPerStack));
    }

    /** Duration of a liberation in ticks; at least 1. */
    public static int liberationTicks(double liberationSeconds) {
        return Math.max(1, secondsToTicks(liberationSeconds));
    }

    /**
     * Soloblade (musha) berserk scale in [0, 1]: 0 at full health, grows linearly with missing health and
     * reaches 1.0 (maximum) at 50% health or below.
     */
    public static double mushaBerserkScale(double health, double maxHealth) {
        if (maxHealth <= 0.0 || health <= 0.0 || health >= maxHealth) {
            return 0.0;
        }
        double missingFraction = 1.0 - health / maxHealth;
        return clamp(missingFraction * 2.0, 0.0, 1.0);
    }

    /** Soloblade scaled bonus for a given max bonus (reaches {@code maxBonus} at 50% HP or below). */
    public static double mushaScaledBonus(double maxBonus, double health, double maxHealth) {
        if (maxBonus <= 0.0) {
            return 0.0;
        }
        return maxBonus * mushaBerserkScale(health, maxHealth);
    }

    /**
     * Legacy helper kept for pure math compatibility:
     * {@code min(cap, coefficient * (1 - health / maxHealth))}, clamped to [0, cap].
     */
    public static double attackSpeedBonus(double coefficient, double cap, double health, double maxHealth) {
        if (maxHealth <= 0.0 || health <= 0.0 || health >= maxHealth) {
            return 0.0;
        }
        double missingFraction = 1.0 - health / maxHealth;
        double raw = coefficient * missingFraction;
        return clamp(raw, 0.0, Math.max(0.0, cap));
    }

    /** {@code min(cap, actual * ratio)}; zero when any factor is non-positive. */
    public static double cappedHeal(double cap, double actual, double ratio) {
        if (actual <= 0.0 || ratio <= 0.0 || cap <= 0.0) {
            return 0.0;
        }
        return Math.min(cap, actual * ratio);
    }

    /** Bonus damage ratio locked in when a liberation starts: {@code stacks * bonusPerStack}. */
    public static double liberatorBonus(int stacks, double bonusPerStack) {
        if (stacks <= 0 || bonusPerStack <= 0.0) {
            return 0.0;
        }
        return stacks * bonusPerStack;
    }

    /** Mystic stacks derived from the current bow draw time: {@code min(maxStacks, ticks / ticksPerStack)}. */
    public static int stacksFromUseTicks(int useTicks, int ticksPerStack, int maxStacks) {
        if (useTicks <= 0 || maxStacks <= 0) {
            return 0;
        }
        int per = Math.max(1, ticksPerStack);
        return Math.min(maxStacks, useTicks / per);
    }

    /**
     * Mystic stacks for a draw of {@code useTicks} with the configured seconds per stack:
     * {@code stacksFromUseTicks(useTicks, ticksPerStack(secondsPerStack), maxStacks)}.
     */
    public static int mysticStacks(int useTicks, double secondsPerStack, int maxStacks) {
        return stacksFromUseTicks(useTicks, ticksPerStack(secondsPerStack), maxStacks);
    }

    /**
     * Charge glyphs for the Mystic Caster action bar: one filled dot per stack and hollow dots up to
     * {@code maxStacks}. Stacks are clamped to [0, maxStacks] so the bar never shows more dots than the cap.
     */
    public static String mysticChargeGlyphs(int stacks, int maxStacks) {
        int max = Math.max(0, maxStacks);
        int filled = Math.min(Math.max(0, stacks), max);
        return "\u25CF".repeat(filled) + "\u25CB".repeat(max - filled);
    }

    /**
     * Base damage of one Mystic Caster extra arrow: the vanilla arrow base damage (2.0) times the configured
     * ratio (default 0.50 -> 1.0). Bow enchantments are never applied to extra arrows.
     */
    public static double mysticExtraArrowBaseDamage(double extraArrowDamageRatio) {
        return 2.0 * clamp(extraArrowDamageRatio, 0.0, 2.0);
    }

    /** Damage multiplier applied to the wearer while sneaking: {@code 1 - reduction}, clamped to [0, 1]. */
    public static double phalanxMultiplier(double sneakDamageReduction) {
        return 1.0 - clamp(sneakDamageReduction, 0.0, 1.0);
    }

    /** Incoming damage after the Phalanx Caster sneak reduction: {@code damage * (1 - reduction)}. */
    public static float phalanxDamageAfterReduction(float damage, double sneakDamageReduction) {
        if (!(damage > 0.0f)) {
            return 0.0f;
        }
        return (float) (damage * phalanxMultiplier(sneakDamageReduction));
    }

    /** Splash damage dealt to each nearby enemy by Reaper: {@code actual * splashRatio}. */
    public static float reaperSplashDamage(float actual, double splashRatio) {
        if (!(actual > 0.0f) || !(splashRatio > 0.0)) {
            return 0.0f;
        }
        return (float) (actual * clamp(splashRatio, 0.0, 1.0));
    }

    /** Number of damaged enemies counted for Reaper: {@code min(damagedEnemies, maxTargetsHealed)}. */
    public static int reaperHealedCount(int damagedEnemies, int maxTargetsHealed) {
        return Math.min(Math.max(0, damagedEnemies), Math.max(0, maxTargetsHealed));
    }

    /** Reaper healing: {@code min(damagedEnemies, maxTargetsHealed) * healPerEnemy}. */
    public static double reaperHeal(int damagedEnemies, int maxTargetsHealed, double healPerEnemy) {
        return reaperHealedCount(damagedEnemies, maxTargetsHealed) * Math.max(0.0, healPerEnemy);
    }

    /** Damage of the next chain hop: {@code previousActual * hopRatio}. */
    public static double hopDamage(double previousActual, double hopRatio) {
        if (previousActual <= 0.0) {
            return 0.0;
        }
        return previousActual * clamp(hopRatio, 0.0, 1.0);
    }

    /** Convenience for particles: height of the entity's body centre. */
    public static double bodyY(LivingEntity entity) {
        return entity.getY() + entity.getBbHeight() * 0.5;
    }
}
