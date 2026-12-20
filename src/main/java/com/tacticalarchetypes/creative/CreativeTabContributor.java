package com.tacticalarchetypes.creative;

import java.util.Set;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.CreativeModeTabs;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.event.BuildCreativeModeTabContentsEvent;

/**
 * Adds the nine enchanted-book variants to the Combat, Tools &amp; Utilities and Ingredients creative tabs.
 *
 * <p>Vanilla already generates every registered enchantment's max-level book for Ingredients, so entries
 * are checked first and only missing parent/search entries are inserted. That keeps the listener safe with
 * datapacks, JEI's ingredient discovery and other mods that add the same books to a tab.</p>
 */
public final class CreativeTabContributor {

    /** Tabs where a player naturally looks for enchantments, utility books or ingredients. */
    public static final Set<ResourceKey<CreativeModeTab>> TARGET_TABS = Set.of(
            CreativeModeTabs.COMBAT,
            CreativeModeTabs.TOOLS_AND_UTILITIES,
            CreativeModeTabs.INGREDIENTS);

    private CreativeTabContributor() {
    }

    /** Listener for {@code BuildCreativeModeTabContentsEvent} on the mod event bus. */
    public static void onBuildContents(BuildCreativeModeTabContentsEvent event) {
        if (!TARGET_TABS.contains(event.getTabKey())) {
            return;
        }
        for (ItemStack book : EnchantedBookVariants.createAll(event.getParameters().holders())) {
            boolean inParent = event.getParentEntries().contains(book);
            boolean inSearch = event.getSearchEntries().contains(book);
            if (!inParent && !inSearch) {
                event.accept(book, CreativeModeTab.TabVisibility.PARENT_AND_SEARCH_TABS);
            } else if (!inParent) {
                event.accept(book, CreativeModeTab.TabVisibility.PARENT_TAB_ONLY);
            } else if (!inSearch) {
                event.accept(book, CreativeModeTab.TabVisibility.SEARCH_TAB_ONLY);
            }
        }
    }
}
