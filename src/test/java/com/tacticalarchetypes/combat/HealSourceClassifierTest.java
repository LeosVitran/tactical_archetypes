package com.tacticalarchetypes.combat;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import com.tacticalarchetypes.combat.HealSourceClassifier.Frame;
import com.tacticalarchetypes.combat.HealSourceClassifier.HealCategory;
import java.util.ArrayList;
import java.util.List;
import org.junit.jupiter.api.Test;

class HealSourceClassifierTest {

    private static final double EPS = 1.0e-6;

    private static Frame frame(String className, String methodName) {
        return new Frame(className, methodName);
    }

    private static List<Frame> stack(Frame... frames) {
        return List.of(frames);
    }

    @Test
    void naturalRegenerationFromFoodDataTick() {
        List<Frame> frames = stack(
                frame("net.minecraft.world.entity.LivingEntity", "heal"),
                frame("net.neoforged.neoforge.event.EventHooks", "onLivingHeal"),
                frame("net.minecraft.world.food.FoodData", "tick"),
                frame("net.minecraft.world.entity.player.Player", "tick"));
        assertEquals(HealCategory.NATURAL_REGEN, HealSourceClassifier.classify(frames, false, false, false));
        // Even while eating another item or inside a food window it stays natural regeneration.
        assertEquals(HealCategory.NATURAL_REGEN, HealSourceClassifier.classify(frames, true, true, false));
    }

    @Test
    void regenerationEffectIsFoodOnlyWhileWindowIsActive() {
        List<Frame> frames = stack(
                frame("net.minecraft.world.entity.LivingEntity", "heal"),
                frame("net.minecraft.world.effect.RegenerationMobEffect", "applyEffectTick"),
                frame("net.minecraft.world.effect.MobEffect", "applyEffectTick"));
        assertEquals(HealCategory.FOOD, HealSourceClassifier.classify(frames, false, true, false));
        assertEquals(HealCategory.EXTERNAL, HealSourceClassifier.classify(frames, false, false, false));
    }

    @Test
    void instantHealthEffectDependsOnWhetherFoodIsBeingEaten() {
        List<Frame> instant = stack(
                frame("net.minecraft.world.entity.LivingEntity", "heal"),
                frame("net.minecraft.world.effect.HealOrHarmMobEffect", "applyInstantenousEffect"));
        assertEquals(HealCategory.FOOD, HealSourceClassifier.classify(instant, true, false, false));
        assertEquals(HealCategory.EXTERNAL, HealSourceClassifier.classify(instant, false, false, false));

        List<Frame> ticking = stack(
                frame("net.minecraft.world.entity.LivingEntity", "heal"),
                frame("net.minecraft.world.effect.HealOrHarmMobEffect", "applyEffectTick"));
        assertEquals(HealCategory.FOOD, HealSourceClassifier.classify(ticking, true, false, false));
        assertEquals(HealCategory.EXTERNAL, HealSourceClassifier.classify(ticking, false, false, false));
    }

    @Test
    void instantHealthPotionIsExternalEvenThoughItFinishesUsingAnItem() {
        // A potion is used (isUsingItem true) but is not food, so eatingFood is false. The innermost
        // HealOrHarmMobEffect frame decides EXTERNAL before Item.finishUsingItem is reached.
        List<Frame> frames = stack(
                frame("net.minecraft.world.entity.LivingEntity", "heal"),
                frame("net.minecraft.world.effect.HealOrHarmMobEffect", "applyInstantenousEffect"),
                frame("net.minecraft.world.effect.MobEffectInstance", "applyEffect"),
                frame("net.minecraft.world.item.PotionItem", "finishUsingItem"),
                frame("net.minecraft.world.item.Item", "finishUsingItem"),
                frame("net.minecraft.world.entity.LivingEntity", "completeUsingItem"));
        assertEquals(HealCategory.EXTERNAL, HealSourceClassifier.classify(frames, false, false, false));
    }

    @Test
    void eatingFramesClassifyAsFood() {
        List<Frame> viaLivingEat = stack(
                frame("net.minecraft.world.entity.LivingEntity", "heal"),
                frame("net.minecraft.world.entity.LivingEntity", "eat"));
        assertEquals(HealCategory.FOOD, HealSourceClassifier.classify(viaLivingEat, false, false, false));

        List<Frame> viaPlayerEat = stack(
                frame("net.minecraft.world.entity.LivingEntity", "heal"),
                frame("net.minecraft.world.entity.player.Player", "eat"));
        assertEquals(HealCategory.FOOD, HealSourceClassifier.classify(viaPlayerEat, false, false, false));

        List<Frame> viaFinish = stack(
                frame("net.minecraft.world.entity.LivingEntity", "heal"),
                frame("net.minecraft.world.item.Item", "finishUsingItem"));
        assertEquals(HealCategory.FOOD, HealSourceClassifier.classify(viaFinish, false, false, false));
    }

    @Test
    void foodWithInstantHealthIsFood() {
        List<Frame> frames = stack(
                frame("net.minecraft.world.entity.LivingEntity", "heal"),
                frame("net.minecraft.world.effect.HealOrHarmMobEffect", "applyInstantenousEffect"),
                frame("net.minecraft.world.entity.LivingEntity", "addEatEffect"),
                frame("net.minecraft.world.entity.LivingEntity", "eat"),
                frame("net.minecraft.world.entity.player.Player", "eat"),
                frame("net.minecraft.world.item.Item", "finishUsingItem"));
        assertEquals(HealCategory.FOOD, HealSourceClassifier.classify(frames, true, false, false));
    }

    @Test
    void otherModsAndUnknownStacksAreExternal() {
        List<Frame> frames = stack(
                frame("net.minecraft.world.entity.LivingEntity", "heal"),
                frame("com.example.othermod.HealingTotem", "onHeal"),
                frame("net.neoforged.neoforge.event.EventHooks", "onLivingHeal"));
        assertEquals(HealCategory.EXTERNAL, HealSourceClassifier.classify(frames, false, false, false));
        assertEquals(HealCategory.EXTERNAL, HealSourceClassifier.classify(List.of(), false, false, false));
        assertEquals(HealCategory.EXTERNAL, HealSourceClassifier.classify(null, false, false, false));
    }

    @Test
    void internalFlagAlwaysWins() {
        List<Frame> foodFrames = stack(
                frame("net.minecraft.world.entity.LivingEntity", "heal"),
                frame("net.minecraft.world.food.FoodData", "tick"));
        assertEquals(HealCategory.INTERNAL, HealSourceClassifier.classify(foodFrames, false, false, true));
        assertEquals(HealCategory.INTERNAL, HealSourceClassifier.classify(List.of(), false, false, true));
    }

    @Test
    void multiplierZeroBlocksEveryCategoryExceptInternal() {
        for (double multiplier : new double[]{0.0, 0.5, 1.0}) {
            assertEquals(0.0f, HealSourceClassifier.adjustAmount(5.0f, HealCategory.NATURAL_REGEN, multiplier), EPS);
            assertEquals(0.0f, HealSourceClassifier.adjustAmount(5.0f, HealCategory.FOOD, multiplier), EPS);
        }
        assertEquals(0.0f, HealSourceClassifier.adjustAmount(5.0f, HealCategory.EXTERNAL, 0.0), EPS);
        assertEquals(2.5f, HealSourceClassifier.adjustAmount(5.0f, HealCategory.EXTERNAL, 0.5), EPS);
        assertEquals(5.0f, HealSourceClassifier.adjustAmount(5.0f, HealCategory.EXTERNAL, 1.0), EPS);
        assertEquals(5.0f, HealSourceClassifier.adjustAmount(5.0f, HealCategory.EXTERNAL, 2.0), EPS, "clamped to 1.0");
        assertEquals(0.0f, HealSourceClassifier.adjustAmount(5.0f, HealCategory.EXTERNAL, -1.0), EPS);
    }

    @Test
    void internalHealingAlwaysPassesUnchangedEvenAtZeroMultiplier() {
        assertEquals(3.2f, HealSourceClassifier.adjustAmount(3.2f, HealCategory.INTERNAL, 0.0), EPS);
        assertEquals(3.2f, HealSourceClassifier.adjustAmount(3.2f, HealCategory.INTERNAL, 0.5), EPS);
        assertEquals(3.2f, HealSourceClassifier.adjustAmount(3.2f, HealCategory.INTERNAL, 1.0), EPS);
    }

    @Test
    void eatingFoodOverridesMultiplierForFoodCategories() {
        // Fixed food sentence semantics: FOOD/NATURAL_REGEN are zero regardless of the external multiplier.
        assertEquals(0.0f, HealSourceClassifier.adjustAmount(4.0f, HealCategory.FOOD, 1.0), EPS);
        assertEquals(0.0f, HealSourceClassifier.adjustAmount(0.6f, HealCategory.NATURAL_REGEN, 1.0), EPS);
        assertEquals(0.0f, HealSourceClassifier.adjustAmount(4.0f, HealCategory.FOOD, 0.5), EPS);
        assertEquals(0.0f, HealSourceClassifier.adjustAmount(0.6f, HealCategory.NATURAL_REGEN, 0.5), EPS);
    }

    @Test
    void internalChannelIsScopedToTheCurrentRunAndRestoresOnException() {
        assertFalse(InternalHealing.isActive());
        List<Boolean> seen = new ArrayList<>();
        InternalHealing.run(() -> {
            seen.add(InternalHealing.isActive());
            InternalHealing.run(() -> seen.add(InternalHealing.isActive()));
            seen.add(InternalHealing.isActive());
        });
        assertEquals(List.of(true, true, true), seen);
        assertFalse(InternalHealing.isActive());

        HealCategory[] liveSeen = new HealCategory[1];
        InternalHealing.run(() -> liveSeen[0] = HealSourceClassifier.classifyCurrent(false, false, InternalHealing.isActive()));
        assertEquals(HealCategory.INTERNAL, liveSeen[0], "live classifier must honour the internal channel");
        assertThrows(IllegalStateException.class, () -> InternalHealing.run(() -> {
            throw new IllegalStateException("boom");
        }));
        assertFalse(InternalHealing.isActive(), "depth must be released even when the healed call throws");
        assertEquals(42, InternalHealing.supply(() -> 42));
        assertFalse(InternalHealing.isActive());
    }

    @Test
    void liveStackWalkerFallsBackToExternalOutsideKnownFrames() {
        // Calling classifyCurrent from ordinary test code has no food/effect frame: EXTERNAL.
        assertEquals(HealCategory.EXTERNAL, HealSourceClassifier.classifyCurrent(false, true, false));
        assertEquals(HealCategory.INTERNAL, HealSourceClassifier.classifyCurrent(false, false, true));
    }
}
