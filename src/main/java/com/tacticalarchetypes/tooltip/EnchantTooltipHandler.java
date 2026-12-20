package com.tacticalarchetypes.tooltip;

import com.tacticalarchetypes.Archetype;
import com.tacticalarchetypes.TaConfig;
import com.tacticalarchetypes.TacticalArchetypes;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import net.minecraft.ChatFormatting;
import net.minecraft.core.Holder;
import net.minecraft.core.component.DataComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.enchantment.Enchantment;
import net.minecraft.world.item.enchantment.ItemEnchantments;
import net.neoforged.neoforge.event.entity.player.ItemTooltipEvent;

/**
 * Appends the localized description lines for our nine enchantments to any item tooltip, reading both the
 * {@code ENCHANTMENTS} component (enchanted gear/books) and {@code STORED_ENCHANTMENTS} (enchanted books).
 * The handler only uses registry-independent data: the holder's resource key is matched against
 * {@link Archetype}. Config values are interpolated into the tooltip placeholders. When the master switch or
 * the per-enchantment switch is off, a single "(disabled by configuration)" line is shown instead.
 */
public final class EnchantTooltipHandler {

    private EnchantTooltipHandler() {
    }

    /** Listener for {@code ItemTooltipEvent}. */
    public static void onTooltip(ItemTooltipEvent event) {
        ItemStack stack = event.getItemStack();
        if (stack == null || stack.isEmpty()) {
            return;
        }
        Set<Holder<Enchantment>> holders = new LinkedHashSet<>();
        holders.addAll(stack.getOrDefault(DataComponents.ENCHANTMENTS, ItemEnchantments.EMPTY).keySet());
        holders.addAll(stack.getOrDefault(DataComponents.STORED_ENCHANTMENTS, ItemEnchantments.EMPTY).keySet());
        if (holders.isEmpty()) {
            return;
        }
        List<Component> tooltip = event.getToolTip();
        for (Holder<Enchantment> holder : holders) {
            Optional<ResourceKey<Enchantment>> key = holder.unwrapKey();
            if (key.isEmpty()) {
                continue;
            }
            Optional<Archetype> found = Archetype.byKey(key.get());
            if (found.isEmpty()) {
                continue;
            }
            Archetype archetype = found.get();
            boolean enabled = true;
            if (TaConfig.isLoaded()) {
                try {
                    enabled = TaConfig.isEffectivelyEnabled(archetype);
                } catch (RuntimeException ignored) {
                    enabled = true;
                }
            }
            if (!enabled) {
                tooltip.add(Component.translatable("tooltip." + TacticalArchetypes.MODID + ".disabled").withStyle(ChatFormatting.DARK_RED));
                continue;
            }
            appendDescription(tooltip, archetype);
        }
    }

    private static void appendDescription(List<Component> tooltip, Archetype archetype) {
        switch (archetype) {
            case MUSHA -> {
                add(tooltip, archetype, 1,
                        pct(TaConfig.MUSHA_DAMAGE_BONUS_CAP.get()),
                        pct(TaConfig.MUSHA_MOVEMENT_SPEED_CAP.get()),
                        pct(TaConfig.MUSHA_KNOCKBACK_RESISTANCE_CAP.get()));
                add(tooltip, archetype, 2, pct(TaConfig.MUSHA_HEAL_RATIO.get()), num(TaConfig.MUSHA_HEAL_CAP.get()));
                add(tooltip, archetype, 3);
                add(tooltip, archetype, 4);
            }
            case LIBERATOR -> {
                add(tooltip, archetype, 1, num(TaConfig.LIBERATOR_SECONDS_PER_STACK.get()), String.valueOf(TaConfig.LIBERATOR_MAX_STACKS.get()));
                add(tooltip, archetype, 2, num(TaConfig.LIBERATOR_LIBERATION_SECONDS.get()), pct(TaConfig.LIBERATOR_BONUS_PER_STACK.get()));
                add(tooltip, archetype, 3);
            }
            case MYSTIC -> {
                add(tooltip, archetype, 1, num(TaConfig.MYSTIC_SECONDS_PER_STACK.get()), String.valueOf(TaConfig.MYSTIC_MAX_STACKS.get()));
                add(tooltip, archetype, 2, pct(TaConfig.MYSTIC_EXTRA_ARROW_DAMAGE_RATIO.get()), num(TaConfig.MYSTIC_EXTRA_ARROW_SPREAD_DEGREES.get()));
                add(tooltip, archetype, 3);
            }
            case PHALANX -> {
                add(tooltip, archetype, 1, pct(TaConfig.PHALANX_SNEAK_DAMAGE_REDUCTION.get()));
                add(tooltip, archetype, 2, num(TaConfig.PHALANX_BURST_DAMAGE.get()), num(TaConfig.PHALANX_BURST_RADIUS.get()));
                add(tooltip, archetype, 3, num(TaConfig.PHALANX_BURST_COOLDOWN_SECONDS.get()));
            }
            case SWORDMASTER -> {
                add(tooltip, archetype, 1, pct(TaConfig.SWORDMASTER_SECOND_STRIKE_RATIO.get()));
                add(tooltip, archetype, 2);
            }
            case REAPER -> {
                add(tooltip, archetype, 1, num(TaConfig.REAPER_SPLASH_RADIUS.get()), pct(TaConfig.REAPER_SPLASH_RATIO.get()));
                add(tooltip, archetype, 2, num(TaConfig.REAPER_HEAL_PER_ENEMY.get()), String.valueOf(TaConfig.REAPER_MAX_TARGETS_HEALED.get()));
                add(tooltip, archetype, 3);
                add(tooltip, archetype, 4);
            }
            case CHAIN -> {
                add(tooltip, archetype, 1, String.valueOf(TaConfig.CHAIN_MAX_BOUNCES.get()), num(TaConfig.CHAIN_SEARCH_RADIUS.get()));
                add(tooltip, archetype, 2, pct(TaConfig.CHAIN_HOP_RATIO.get()));
                add(tooltip, archetype, 3, num(TaConfig.CHAIN_COOLDOWN_SECONDS.get()));
            }
            case INCANTATION -> {
                add(tooltip, archetype, 1, num(TaConfig.ALLY_RADIUS.get()), pct(TaConfig.INCANTATION_HEAL_RATIO.get()), num(TaConfig.INCANTATION_HEAL_CAP.get()));
                add(tooltip, archetype, 2, num(TaConfig.INCANTATION_COOLDOWN_SECONDS.get()));
                add(tooltip, archetype, 3);
            }
            case GUARDIAN -> {
                add(tooltip, archetype, 1, num(TaConfig.GUARDIAN_ABSORPTION.get()), num(TaConfig.GUARDIAN_DURATION_SECONDS.get()), num(TaConfig.ALLY_RADIUS.get()));
                add(tooltip, archetype, 2, num(TaConfig.GUARDIAN_COOLDOWN_SECONDS.get()));
                add(tooltip, archetype, 3);
            }
        }
    }

    private static void add(List<Component> tooltip, Archetype archetype, int line, Object... args) {
        String key = "tooltip." + TacticalArchetypes.MODID + "." + archetype.id() + "." + line;
        tooltip.add(Component.translatable(key, args).withStyle(ChatFormatting.GRAY));
    }

    /** Formats a configuration number with at most two decimals and no trailing zeros. */
    static String num(double value) {
        return BigDecimal.valueOf(value).setScale(2, RoundingMode.HALF_UP).stripTrailingZeros().toPlainString();
    }

    /** Formats a ratio (0.40) as a percentage number (40). */
    static String pct(double ratio) {
        return num(ratio * 100.0);
    }
}
