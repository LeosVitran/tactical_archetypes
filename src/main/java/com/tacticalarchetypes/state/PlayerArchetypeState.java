package com.tacticalarchetypes.state;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import com.tacticalarchetypes.math.LiberatorClock;

/**
 * Per-player persistent state (NeoForge attachment {@code tactical_archetypes:player_state}).
 *
 * <p>All nine fields of PLAN §6.2 are persisted with defaults so older saves still decode. Cooldowns and
 * the food-regeneration window count down only while the player is online (they tick in
 * {@code PlayerStateTicker}). The attachment is NOT copied on death; {@code PlayerEvent.Clone} additionally
 * installs a fresh instance when the player died, and keeps the copied instance when the player merely
 * returned from the End.</p>
 */
public final class PlayerArchetypeState {

    public static final Codec<PlayerArchetypeState> CODEC = RecordCodecBuilder.create(instance -> instance.group(
            Codec.INT.optionalFieldOf("liberatorStacks", 0).forGetter(s -> s.liberator.stacks()),
            Codec.INT.optionalFieldOf("liberatorChargeTicks", 0).forGetter(s -> s.liberator.chargeTicks()),
            Codec.INT.optionalFieldOf("liberatorRemainingTicks", 0).forGetter(s -> s.liberator.remainingTicks()),
            Codec.DOUBLE.optionalFieldOf("liberatorBonus", 0.0).forGetter(s -> s.liberator.bonus()),
            Codec.INT.optionalFieldOf("phalanxCooldownTicks", 0).forGetter(PlayerArchetypeState::getPhalanxCooldownTicks),
            Codec.INT.optionalFieldOf("chainCooldownTicks", 0).forGetter(PlayerArchetypeState::getChainCooldownTicks),
            Codec.INT.optionalFieldOf("incantationCooldownTicks", 0).forGetter(PlayerArchetypeState::getIncantationCooldownTicks),
            Codec.INT.optionalFieldOf("guardianCooldownTicks", 0).forGetter(PlayerArchetypeState::getGuardianCooldownTicks),
            Codec.INT.optionalFieldOf("foodRegenTicksRemaining", 0).forGetter(PlayerArchetypeState::getFoodRegenTicksRemaining)
    ).apply(instance, PlayerArchetypeState::new));

    private final LiberatorClock liberator;
    private int phalanxCooldownTicks;
    private int chainCooldownTicks;
    private int incantationCooldownTicks;
    private int guardianCooldownTicks;
    private int foodRegenTicksRemaining;

    public PlayerArchetypeState() {
        this.liberator = new LiberatorClock();
    }

    private PlayerArchetypeState(int liberatorStacks, int liberatorChargeTicks, int liberatorRemainingTicks,
                                  double liberatorBonus, int phalanxCooldownTicks, int chainCooldownTicks,
                                  int incantationCooldownTicks, int guardianCooldownTicks,
                                  int foodRegenTicksRemaining) {
        this.liberator = new LiberatorClock(liberatorStacks, liberatorChargeTicks, liberatorRemainingTicks, liberatorBonus);
        this.phalanxCooldownTicks = Math.max(0, phalanxCooldownTicks);
        this.chainCooldownTicks = Math.max(0, chainCooldownTicks);
        this.incantationCooldownTicks = Math.max(0, incantationCooldownTicks);
        this.guardianCooldownTicks = Math.max(0, guardianCooldownTicks);
        this.foodRegenTicksRemaining = Math.max(0, foodRegenTicksRemaining);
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
}
