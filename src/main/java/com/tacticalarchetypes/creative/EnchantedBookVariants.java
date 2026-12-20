package com.tacticalarchetypes.creative;

import com.tacticalarchetypes.Archetype;
import com.tacticalarchetypes.enchant.TaEnchantments;
import java.util.ArrayList;
import java.util.Collection;
import java.util.List;
import net.minecraft.world.item.EnchantedBookItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.enchantment.Enchantment;
import net.minecraft.world.item.enchantment.EnchantmentHelper;
import net.minecraft.world.item.enchantment.EnchantmentInstance;

/**
 * Builds the nine max-level enchanted-book variants using vanilla's book factory (Forge 1.19.2).
 */
public final class EnchantedBookVariants {

    private EnchantedBookVariants() {
    }

    /** All nine archetype enchanted books. */
    public static List<ItemStack> createAll() {
        List<ItemStack> books = new ArrayList<>(Archetype.values().length);
        for (Archetype archetype : Archetype.values()) {
            Enchantment ench = TaEnchantments.get(archetype);
            if (ench != null) {
                books.add(create(ench));
            }
        }
        return List.copyOf(books);
    }

    /** Only those variants not already present in {@code existing}; used by the optional JEI plugin. */
    public static List<ItemStack> missing(Collection<ItemStack> existing) {
        List<ItemStack> missing = new ArrayList<>();
        for (Archetype archetype : Archetype.values()) {
            Enchantment ench = TaEnchantments.get(archetype);
            if (ench == null) {
                continue;
            }
            boolean present = existing.stream().anyMatch(stack -> isVariantOf(stack, ench));
            if (!present) {
                missing.add(create(ench));
            }
        }
        return List.copyOf(missing);
    }

    /** True for an enchanted book carrying this exact enchantment at any level. */
    public static boolean isVariantOf(ItemStack stack, Enchantment enchantment) {
        if (stack == null || !stack.is(Items.ENCHANTED_BOOK) || enchantment == null) {
            return false;
        }
        return EnchantmentHelper.getEnchantments(stack).getOrDefault(enchantment, 0) > 0;
    }

    private static ItemStack create(Enchantment enchantment) {
        return EnchantedBookItem.createForEnchantment(
                new EnchantmentInstance(enchantment, enchantment.getMaxLevel()));
    }
}
