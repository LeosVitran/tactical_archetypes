package com.tacticalarchetypes.math;

/**
 * Pure rules for Guardian (internal id {@code guardian}). Absorption is a single vanilla float pool; these
 * functions only decide whether our shield may be applied, how much of it is ours, and what is left when it
 * ends. No Minecraft classes are referenced.
 */
public final class GuardianRules {

    /** Absorption granted by vanilla Absorption per effect level: {@code 4 * (1 + amplifier)}. */
    public static final double VANILLA_ABSORPTION_PER_LEVEL = 4.0;

    /** Outcome of the pre-grant check, in the order the checks are evaluated. */
    public enum Decision {
        /** A Guardian shield may be applied and recorded. */
        GRANT,
        /** The target already has a live Guardian record: never stack and never refresh it. */
        ALREADY_SHIELDED,
        /** The configured amount is not positive (nothing can be granted). */
        NON_POSITIVE_AMOUNT,
        /** The target already carries at least the configured absorption: do not overwrite it. */
        ABSORPTION_NOT_LOWER,
        /** A vanilla Absorption effect with a larger pool than ours is active: do not overwrite it. */
        VANILLA_SHIELD_STRONGER
    }

    private GuardianRules() {
    }

    /** Pool size a vanilla Absorption effect with this amplifier provides; {@code 0} when no effect is active. */
    public static double vanillaAbsorptionCapacity(int amplifier) {
        return amplifier < 0 ? 0.0 : VANILLA_ABSORPTION_PER_LEVEL * (1.0 + amplifier);
    }

    /** True when an active vanilla Absorption effect already provides strictly more than we would grant. */
    public static boolean isStrongerVanillaAbsorption(int amplifier, double configuredAbsorption) {
        return vanillaAbsorptionCapacity(amplifier) > configuredAbsorption;
    }

    /**
     * Full grant decision. {@code alreadyShielded} must be true only for an unexpired Guardian record.
     * {@code vanillaAmplifier} is the amplifier of the target's Absorption effect, or {@code -1} when absent.
     */
    public static Decision evaluate(boolean alreadyShielded, float currentAbsorption, double configuredAbsorption,
                                    boolean hasVanillaAbsorption, int vanillaAmplifier) {
        if (alreadyShielded) {
            return Decision.ALREADY_SHIELDED;
        }
        if (!(configuredAbsorption > 0.0)) {
            return Decision.NON_POSITIVE_AMOUNT;
        }
        if (currentAbsorption >= configuredAbsorption) {
            return Decision.ABSORPTION_NOT_LOWER;
        }
        if (hasVanillaAbsorption && isStrongerVanillaAbsorption(vanillaAmplifier, configuredAbsorption)) {
            return Decision.VANILLA_SHIELD_STRONGER;
        }
        return Decision.GRANT;
    }

    /**
     * How much of the new pool belongs to us: {@code configured - prior}, where {@code prior} is the
     * absorption the target had before we topped it up to the configured amount.
     */
    public static double grantedFor(float priorAbsorption, double configuredAbsorption) {
        double prior = Math.max(0.0, priorAbsorption);
        return Math.max(0.0, configuredAbsorption - prior);
    }

    /**
     * Absorption left to the target when our shield ends without a vanilla Absorption effect:
     * {@code max(0, current - granted)}. A depleted or partially consumed shield never goes negative.
     */
    public static double remainingOnExpiry(float currentAbsorption, double granted) {
        return Math.max(0.0, Math.max(0.0f, currentAbsorption) - Math.max(0.0, granted));
    }

    /** Spend the temporary top-up before the active potion's balance. Never restore consumed hearts. */
    public static double remainingOnExpiry(float currentAbsorption, double granted, float vanillaBalance) {
        return Math.max(remainingOnExpiry(currentAbsorption, granted), Math.min(currentAbsorption, vanillaBalance));
    }

    /** True once {@code now >= expiresAtGameTime}. */
    public static boolean isExpired(long expiresAtGameTime, long now) {
        return now >= expiresAtGameTime;
    }

    /** Shield duration in ticks; at least 1. */
    public static int durationTicks(double durationSeconds) {
        return Math.max(1, ArchetypeMath.secondsToTicks(durationSeconds));
    }

    /** Trigger cooldown in ticks; zero allows a trigger on every qualifying block. */
    public static int cooldownTicks(double cooldownSeconds) {
        return ArchetypeMath.secondsToTicks(cooldownSeconds);
    }
}
