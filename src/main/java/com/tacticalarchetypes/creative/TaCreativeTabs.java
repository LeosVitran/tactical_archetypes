package com.tacticalarchetypes.creative;

import com.tacticalarchetypes.TacticalArchetypes;
import net.minecraft.core.NonNullList;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import org.jetbrains.annotations.NotNull;

/**
 * Dedicated 1.19.2 creative-mode tab collecting all nine archetype enchanted books in one place.
 * Uses the existing {@code itemGroup.tactical_archetypes} translation key across all 21 languages.
 */
public final class TaCreativeTabs {

    public static final String TAB_TRANSLATION_KEY = "itemGroup." + TacticalArchetypes.MODID;

    public static final CreativeModeTab ARCHETYPE_BOOKS = new CreativeModeTab(TacticalArchetypes.MODID) {
        @Override
        public @NotNull ItemStack makeIcon() {
            return new ItemStack(Items.ENCHANTED_BOOK);
        }

        @Override
        public void fillItemList(@NotNull NonNullList<ItemStack> items) {
            items.addAll(EnchantedBookVariants.createAll());
        }
    };

    private TaCreativeTabs() {
    }

    /** Ensures the static tab instance is initialized during mod construction. */
    public static void init() {
        // triggers static initialization of ARCHETYPE_BOOKS
    }
}
