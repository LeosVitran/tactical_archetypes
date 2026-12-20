package com.tacticalarchetypes.creative;

import com.tacticalarchetypes.TacticalArchetypes;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.CreativeModeTabs;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.RegistryObject;

/**
 * Dedicated 1.20.1 creative-mode tab collecting all nine archetype enchanted books in one place.
 */
public final class TaCreativeTabs {

    public static final String TAB_TRANSLATION_KEY = "itemGroup." + TacticalArchetypes.MODID;

    public static final DeferredRegister<CreativeModeTab> CREATIVE_MODE_TABS =
            DeferredRegister.create(Registries.CREATIVE_MODE_TAB, TacticalArchetypes.MODID);

    public static final RegistryObject<CreativeModeTab> ARCHETYPE_BOOKS =
            CREATIVE_MODE_TABS.register("archetype_books", () -> CreativeModeTab.builder()
                    .title(Component.translatable(TAB_TRANSLATION_KEY))
                    .withTabsBefore(CreativeModeTabs.SPAWN_EGGS)
                    .icon(() -> new ItemStack(Items.ENCHANTED_BOOK))
                    .displayItems((parameters, output) -> {
                        for (ItemStack book : EnchantedBookVariants.createAll()) {
                            output.accept(book);
                        }
                    })
                    .build());

    private TaCreativeTabs() {
    }
}
