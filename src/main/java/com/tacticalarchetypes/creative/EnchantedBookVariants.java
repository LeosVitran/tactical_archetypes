package com.tacticalarchetypes.creative;

import com.tacticalarchetypes.Archetype;
import java.util.ArrayList;
import java.util.Collection;
import java.util.List;
import java.util.Optional;
import net.minecraft.core.Holder;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.registries.Registries;
import net.minecraft.world.item.EnchantedBookItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.enchantment.Enchantment;
import net.minecraft.world.item.enchantment.EnchantmentHelper;
import net.minecraft.world.item.enchantment.EnchantmentInstance;

/**
 * Builds the nine max-level enchanted-book variants using vanilla's own book factory.
 *
 * <p>The same variants feed the creative-tab contributor and the optional JEI plugin, so both see exactly the
 * same {@code minecraft:stored_enchantments} component data. No custom item is introduced.</p>
 */
public final class EnchantedBookVariants {

    private EnchantedBookVariants() {
    }

    /** All nine books, or fewer if an enchantment datapack failed to load. */
    public static List<ItemStack> createAll(HolderLookup.Provider registries) {
        Optional<HolderLookup.RegistryLookup<Enchantment>> optional = registries.lookup(Registries.ENCHANTMENT);
        if (optional.isEmpty()) {
            return List.of();
        }
        HolderLookup.RegistryLookup<Enchantment> lookup = optional.get();
        List<ItemStack> books = new ArrayList<>(Archetype.values().length);
        for (Archetype archetype : Archetype.values()) {
            lookup.get(archetype.key()).ifPresent(holder -> books.add(create(holder)));
        }
        return List.copyOf(books);
    }

    /** Only those variants not already present in {@code existing}; used by the JEI runtime hook. */
    public static List<ItemStack> missing(HolderLookup.Provider registries, Collection<ItemStack> existing) {
        Optional<HolderLookup.RegistryLookup<Enchantment>> optional = registries.lookup(Registries.ENCHANTMENT);
        if (optional.isEmpty()) {
            return List.of();
        }
        HolderLookup.RegistryLookup<Enchantment> lookup = optional.get();
        List<ItemStack> missing = new ArrayList<>();
        for (Archetype archetype : Archetype.values()) {
            Optional<Holder.Reference<Enchantment>> holder = lookup.get(archetype.key());
            if (holder.isEmpty()) {
                continue;
            }
            boolean present = existing.stream().anyMatch(stack -> isVariantOf(stack, holder.get()));
            if (!present) {
                missing.add(create(holder.get()));
            }
        }
        return List.copyOf(missing);
    }

    /** True for an enchanted book carrying this exact enchantment at any level. */
    public static boolean isVariantOf(ItemStack stack, Holder<Enchantment> enchantment) {
        return stack != null && stack.is(Items.ENCHANTED_BOOK)
                && EnchantmentHelper.getEnchantmentsForCrafting(stack).getLevel(enchantment) > 0;
    }

    private static ItemStack create(Holder.Reference<Enchantment> holder) {
        return EnchantedBookItem.createForEnchantment(new EnchantmentInstance(holder, holder.value().getMaxLevel()));
    }
}
