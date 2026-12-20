package com.tacticalarchetypes.math;

/**
 * Pure state machine behind Liberator (internal id {@code liberator}).
 *
 * <p>Fields: current stacks (0..maxStacks), charge tick accumulator, remaining liberation ticks and the
 * bonus ratio locked in when the liberation started. All durations are parameters so the clock is
 * independent of the config system and directly unit-testable.</p>
 */
public final class LiberatorClock {

    public enum HitOutcome {
        /** Stacks were consumed and the liberation started. */
        TRIGGERED,
        /** Already liberated: the hit neither triggers nor changes any timer. */
        ALREADY_LIBERATED,
        /** No stacks: nothing triggers, only the charge accumulator restarts. */
        NO_STACKS
    }

    private int stacks;
    private int chargeTicks;
    private int remainingTicks;
    private double bonus;

    public LiberatorClock() {
    }

    public LiberatorClock(int stacks, int chargeTicks, int remainingTicks, double bonus) {
        this.stacks = Math.max(0, stacks);
        this.chargeTicks = Math.max(0, chargeTicks);
        this.remainingTicks = Math.max(0, remainingTicks);
        this.bonus = Math.max(0.0, Double.isFinite(bonus) ? bonus : 0.0);
        if (this.remainingTicks == 0) {
            this.bonus = 0.0;
        } else {
            // A liberation never accumulates stacks or charge.
            this.stacks = 0;
            this.chargeTicks = 0;
        }
    }

    public int stacks() {
        return stacks;
    }

    public int chargeTicks() {
        return chargeTicks;
    }

    public int remainingTicks() {
        return remainingTicks;
    }

    public double bonus() {
        return bonus;
    }

    public boolean isLiberated() {
        return remainingTicks > 0;
    }

    /**
     * Advances one online tick. While liberated only the remaining time decreases; the tick that
     * brings it to zero clears bonus, stacks and the charge accumulator. Otherwise stacks charge up
     * to {@code maxStacks}, one per {@code ticksPerStack} ticks.
     */
    public void tick(int maxStacks, int ticksPerStack) {
        int max = Math.max(1, maxStacks);
        int per = Math.max(1, ticksPerStack);
        if (remainingTicks > 0) {
            remainingTicks--;
            if (remainingTicks == 0) {
                bonus = 0.0;
                stacks = 0;
                chargeTicks = 0;
            }
            return;
        }
        bonus = 0.0;
        if (stacks > max) {
            stacks = max; // config was lowered after the stacks were saved
        }
        if (stacks < max) {
            chargeTicks++;
            if (chargeTicks >= per) {
                chargeTicks -= per;
                stacks++;
                if (stacks >= max) {
                    stacks = max;
                    chargeTicks = 0;
                }
            }
        } else {
            chargeTicks = 0;
        }
    }

    /**
     * Called for a valid melee hit while the wearer is qualified. A hit while already liberated
     * leaves every field untouched. A hit with stacks consumes all of them, locks the bonus and
     * starts the liberation. A hit with no stacks only restarts the charge accumulator.
     */
    public HitOutcome onHit(int maxStacks, double bonusPerStack, int liberationTicks) {
        if (remainingTicks > 0) {
            return HitOutcome.ALREADY_LIBERATED;
        }
        if (stacks > 0) {
            int consumed = Math.min(stacks, Math.max(1, maxStacks));
            bonus = ArchetypeMath.liberatorBonus(consumed, bonusPerStack);
            remainingTicks = Math.max(1, liberationTicks);
            stacks = 0;
            chargeTicks = 0;
            return HitOutcome.TRIGGERED;
        }
        chargeTicks = 0;
        return HitOutcome.NO_STACKS;
    }

    /** Drops everything (armor removed, enchantment disabled, death). */
    public void clear() {
        stacks = 0;
        chargeTicks = 0;
        remainingTicks = 0;
        bonus = 0.0;
    }
}
