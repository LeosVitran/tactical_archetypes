package com.tacticalarchetypes.combat;

import com.tacticalarchetypes.math.ArchetypeMath;
import java.util.List;

/**
 * Classifies a {@code LivingEntity.heal(float)} call by looking at the calling stack.
 *
 * <p>The pure entry point is {@link #classify(List, boolean, boolean, boolean)} taking innermost-first
 * {@link Frame}s; {@link #classifyCurrent(boolean, boolean, boolean)} is the {@link StackWalker} adapter used at
 * runtime. First matching frame wins, which is why an instant-health potion (HealOrHarmMobEffect frame while
 * not eating food) is EXTERNAL even though {@code Item.finishUsingItem} sits further down its stack.</p>
 *
 * <p>Known risk: a JIT may inline small methods and drop frames. With the default external multiplier of 0.0
 * every EXTERNAL/FOOD/NATURAL_REGEN heal is cancelled regardless of classification, so the default behaviour
 * does not depend on the walker.</p>
 */
public final class HealSourceClassifier {

    public enum HealCategory {
        /** Our own attack healing (InternalHealing channel): always passes untouched. */
        INTERNAL,
        /** Saturation / slow natural regeneration from FoodData.tick: always blocked for fasting players. */
        NATURAL_REGEN,
        /** Regeneration or instant health that came from eating food: always blocked for fasting players. */
        FOOD,
        /** Potions, other mods, teammates: scaled by the configured external multiplier. */
        EXTERNAL
    }

    public record Frame(String className, String methodName) {
    }

    private static final StackWalker WALKER = StackWalker.getInstance();

    private HealSourceClassifier() {
    }

    /** Runtime adapter: walks the current thread's stack (innermost first). */
    public static HealCategory classifyCurrent(boolean eatingFood, boolean foodRegenWindowActive, boolean internal) {
        if (internal) {
            return HealCategory.INTERNAL;
        }
        List<Frame> frames = WALKER.walk(stream -> stream.map(f -> new Frame(f.getClassName(), f.getMethodName())).toList());
        return classify(frames, eatingFood, foodRegenWindowActive, false);
    }

    /**
     * Pure classification.
     *
     * @param frames              call stack, innermost first (as StackWalker yields it)
     * @param eatingFood          player.isUsingItem() and the used item is food
     * @param foodRegenWindowActive the player recently finished a food that grants Regeneration
     * @param internal            InternalHealing.isActive()
     */
    public static HealCategory classify(List<Frame> frames, boolean eatingFood, boolean foodRegenWindowActive, boolean internal) {
        if (internal) {
            return HealCategory.INTERNAL;
        }
        if (frames != null) {
            for (Frame frame : frames) {
                if (frame == null) {
                    continue;
                }
                HealCategory match = matchFrame(frame, eatingFood, foodRegenWindowActive);
                if (match != null) {
                    return match;
                }
            }
        }
        return HealCategory.EXTERNAL;
    }

    private static HealCategory matchFrame(Frame frame, boolean eatingFood, boolean foodRegenWindowActive) {
        String owner = frame.className();
        String method = frame.methodName();
        switch (owner) {
            case "net.minecraft.world.food.FoodData":
                if ("tick".equals(method)) {
                    return HealCategory.NATURAL_REGEN;
                }
                break;
            case "net.minecraft.world.effect.MobEffect":
                if ("applyEffectTick".equals(method)) {
                    return foodRegenWindowActive ? HealCategory.FOOD : HealCategory.EXTERNAL;
                }
                if ("applyInstantenousEffect".equals(method)) {
                    return eatingFood ? HealCategory.FOOD : HealCategory.EXTERNAL;
                }
                break;
            case "net.minecraft.world.effect.RegenerationMobEffect":
                if ("applyEffectTick".equals(method)) {
                    return foodRegenWindowActive ? HealCategory.FOOD : HealCategory.EXTERNAL;
                }
                break;
            case "net.minecraft.world.effect.HealOrHarmMobEffect":
                if ("applyInstantenousEffect".equals(method) || "applyEffectTick".equals(method)) {
                    return eatingFood ? HealCategory.FOOD : HealCategory.EXTERNAL;
                }
                break;
            case "net.minecraft.world.entity.LivingEntity":
            case "net.minecraft.world.entity.player.Player":
                if ("eat".equals(method)) {
                    return HealCategory.FOOD;
                }
                break;
            case "net.minecraft.world.item.Item":
                if ("finishUsingItem".equals(method)) {
                    return HealCategory.FOOD;
                }
                break;
            default:
                break;
        }
        return null;
    }

    /**
     * Pure amount adjustment for a fasting player (already known to be guarding a heal).
     * INTERNAL passes unchanged; NATURAL_REGEN and FOOD are always zero (no config relaxes them);
     * EXTERNAL is multiplied by the external multiplier clamped to [0, 1].
     */
    public static float adjustAmount(float amount, HealCategory category, double externalMultiplier) {
        if (category == null) {
            return 0.0f;
        }
        return switch (category) {
            case INTERNAL -> amount;
            case NATURAL_REGEN, FOOD -> 0.0f;
            case EXTERNAL -> (float) (amount * ArchetypeMath.clamp(externalMultiplier, 0.0, 1.0));
        };
    }
}
