package com.tacticalarchetypes.state;

import com.tacticalarchetypes.math.LiberatorClock;
import net.minecraft.nbt.CompoundTag;

/**
 * Per-player persistent state (Forge 1.19.2 capability {@code tactical_archetypes:player_state}).
 *
 * <p>All nine fields are persisted to NBT with safe defaults. Cooldowns and the food-regeneration window
 * count down only while the player is online ({@code PlayerStateTicker}). Death resets every field;
 * non-death End-exit clone copies the state cleanly.</p>
 */
public final class PlayerArchetypeState {

    private LiberatorClock liberator;
    private int phalanxCooldownTicks;
    private int chainCooldownTicks;
    private int incantationCooldownTicks;
    private int guardianCooldownTicks;
    private int foodRegenTicksRemaining;

    public PlayerArchetypeState() {
        this.liberator = new LiberatorClock();
    }

    public LiberatorClock getLiberator() {
        return liberator;
    }

    public int getPhalanxCooldownTicks() {
        return phalanxCooldownTicks;
    }

    public void setPhalanxCooldownTicks(int ticks) {
        this.phalanxCooldownTicks = Math.max(0, ticks);
    }

    public int getChainCooldownTicks() {
        return chainCooldownTicks;
    }

    public void setChainCooldownTicks(int ticks) {
        this.chainCooldownTicks = Math.max(0, ticks);
    }

    public int getIncantationCooldownTicks() {
        return incantationCooldownTicks;
    }

    public void setIncantationCooldownTicks(int ticks) {
        this.incantationCooldownTicks = Math.max(0, ticks);
    }

    public int getGuardianCooldownTicks() {
        return guardianCooldownTicks;
    }

    public void setGuardianCooldownTicks(int ticks) {
        this.guardianCooldownTicks = Math.max(0, ticks);
    }

    public int getFoodRegenTicksRemaining() {
        return foodRegenTicksRemaining;
    }

    public void setFoodRegenTicksRemaining(int ticks) {
        this.foodRegenTicksRemaining = Math.max(0, ticks);
    }

    /** Raises the regeneration window to {@code duration} if that is longer than what is left. */
    public void extendFoodRegenWindow(int duration) {
        if (duration > this.foodRegenTicksRemaining) {
            this.foodRegenTicksRemaining = duration;
        }
    }

    /** Online-tick countdown for every cooldown and the food-regeneration window. */
    public void tickCooldowns() {
        if (phalanxCooldownTicks > 0) {
            phalanxCooldownTicks--;
        }
        if (chainCooldownTicks > 0) {
            chainCooldownTicks--;
        }
        if (incantationCooldownTicks > 0) {
            incantationCooldownTicks--;
        }
        if (guardianCooldownTicks > 0) {
            guardianCooldownTicks--;
        }
        if (foodRegenTicksRemaining > 0) {
            foodRegenTicksRemaining--;
        }
    }

    /** Clears every field (death / fresh start). */
    public void resetAll() {
        liberator.clear();
        phalanxCooldownTicks = 0;
        chainCooldownTicks = 0;
        incantationCooldownTicks = 0;
        guardianCooldownTicks = 0;
        foodRegenTicksRemaining = 0;
    }

    public void copyFrom(PlayerArchetypeState other) {
        if (other == null) {
            return;
        }
        this.liberator = new LiberatorClock(
                other.liberator.stacks(),
                other.liberator.chargeTicks(),
                other.liberator.remainingTicks(),
                other.liberator.bonus());
        this.phalanxCooldownTicks = other.phalanxCooldownTicks;
        this.chainCooldownTicks = other.chainCooldownTicks;
        this.incantationCooldownTicks = other.incantationCooldownTicks;
        this.guardianCooldownTicks = other.guardianCooldownTicks;
        this.foodRegenTicksRemaining = other.foodRegenTicksRemaining;
    }

    public CompoundTag saveNBT() {
        CompoundTag tag = new CompoundTag();
        tag.putInt("liberatorStacks", liberator.stacks());
        tag.putInt("liberatorChargeTicks", liberator.chargeTicks());
        tag.putInt("liberatorRemainingTicks", liberator.remainingTicks());
        tag.putDouble("liberatorBonus", liberator.bonus());
        tag.putInt("phalanxCooldownTicks", phalanxCooldownTicks);
        tag.putInt("chainCooldownTicks", chainCooldownTicks);
        tag.putInt("incantationCooldownTicks", incantationCooldownTicks);
        tag.putInt("guardianCooldownTicks", guardianCooldownTicks);
        tag.putInt("foodRegenTicksRemaining", foodRegenTicksRemaining);
        return tag;
    }

    public void loadNBT(CompoundTag tag) {
        if (tag == null) {
            resetAll();
            return;
        }
        this.liberator = new LiberatorClock(
                tag.getInt("liberatorStacks"),
                tag.getInt("liberatorChargeTicks"),
                tag.getInt("liberatorRemainingTicks"),
                tag.getDouble("liberatorBonus"));
        this.phalanxCooldownTicks = Math.max(0, tag.getInt("phalanxCooldownTicks"));
        this.chainCooldownTicks = Math.max(0, tag.getInt("chainCooldownTicks"));
        this.incantationCooldownTicks = Math.max(0, tag.getInt("incantationCooldownTicks"));
        this.guardianCooldownTicks = Math.max(0, tag.getInt("guardianCooldownTicks"));
        this.foodRegenTicksRemaining = Math.max(0, tag.getInt("foodRegenTicksRemaining"));
    }
}
