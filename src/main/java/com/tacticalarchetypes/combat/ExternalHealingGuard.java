package com.tacticalarchetypes.combat;

import com.mojang.datafixers.util.Pair;
import com.tacticalarchetypes.Archetype;
import com.tacticalarchetypes.TaConfig;
import com.tacticalarchetypes.enchant.TaEnchantments;
import com.tacticalarchetypes.state.PlayerArchetypeState;
import com.tacticalarchetypes.state.TaAttachments;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.food.FoodProperties;
import net.minecraftforge.event.entity.living.LivingEntityUseItemEvent;
import net.minecraftforge.event.entity.living.LivingHealEvent;

/**
 * External-healing block for Soloblade (musha) and Reaper (reaper), and the food regeneration window.
 */
public final class ExternalHealingGuard {

    private ExternalHealingGuard() {
    }

    /** The archetype that currently blocks external healing for this player, or {@code null}. */
    public static Archetype activeFastingArchetype(ServerPlayer player) {
        if (player == null || !player.isAlive() || player.isSpectator()) {
            return null;
        }
        if (!TaConfig.MASTER_ENABLED.get()) {
            return null;
        }
        if (TaConfig.MUSHA_ENABLED.get() && TaEnchantments.hasOnChest(player, Archetype.MUSHA)) {
            return Archetype.MUSHA;
        }
        if (TaConfig.REAPER_ENABLED.get() && TaEnchantments.hasOnChest(player, Archetype.REAPER)) {
            return Archetype.REAPER;
        }
        return null;
    }

    public static boolean isFasting(ServerPlayer player) {
        return activeFastingArchetype(player) != null;
    }

    public static boolean isFasting(LivingEntity entity) {
        return entity instanceof ServerPlayer player && isFasting(player);
    }

    /** External multiplier of the active fasting enchantment; 1.0 when the player is not fasting. */
    public static double externalHealingMultiplier(ServerPlayer player) {
        Archetype active = activeFastingArchetype(player);
        if (active == Archetype.MUSHA) {
            return TaConfig.MUSHA_EXTERNAL_HEALING_MULTIPLIER.get();
        }
        if (active == Archetype.REAPER) {
            return TaConfig.REAPER_EXTERNAL_HEALING_MULTIPLIER.get();
        }
        return 1.0;
    }

    /** Listener for {@code LivingHealEvent} (registered at LOWEST priority). */
    public static void onLivingHeal(LivingHealEvent event) {
        if (!(event.getEntity() instanceof ServerPlayer player)) {
            return;
        }
        if (InternalHealing.isActive()) {
            return;
        }
        if (!player.isAlive()) {
            return;
        }
        if (!isFasting(player)) {
            return;
        }
        float amount = event.getAmount();
        if (!(amount > 0.0f)) {
            return;
        }
        boolean eatingFood = player.isUsingItem() && player.getUseItem().getFoodProperties(player) != null;
        PlayerArchetypeState state = TaAttachments.get(player);
        boolean windowActive = state.getFoodRegenTicksRemaining() > 0;
        HealSourceClassifier.HealCategory category = HealSourceClassifier.classifyCurrent(eatingFood, windowActive, false);
        float adjusted = HealSourceClassifier.adjustAmount(amount, category, externalHealingMultiplier(player));
        if (adjusted <= 0.0f) {
            event.setAmount(0.0f);
            event.setCanceled(true);
        } else {
            event.setAmount(adjusted);
        }
    }

    /** Listener for {@code LivingEntityUseItemEvent.Finish}. */
    public static void onItemUseFinish(LivingEntityUseItemEvent.Finish event) {
        if (!(event.getEntity() instanceof ServerPlayer player)) {
            return;
        }
        FoodProperties food = event.getItem().getFoodProperties(player);
        if (food == null) {
            return;
        }
        int longest = 0;
        for (Pair<MobEffectInstance, Float> possible : food.getEffects()) {
            MobEffectInstance instance = possible.getFirst();
            if (instance != null && instance.getEffect() == MobEffects.REGENERATION) {
                longest = Math.max(longest, instance.getDuration());
            }
        }
        if (longest > 0) {
            TaAttachments.get(player).extendFoodRegenWindow(longest);
        }
    }
}
