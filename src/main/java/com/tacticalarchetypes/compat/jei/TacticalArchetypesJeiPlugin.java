package com.tacticalarchetypes.compat.jei;

import com.tacticalarchetypes.TacticalArchetypes;
import com.tacticalarchetypes.creative.EnchantedBookVariants;
import java.util.ArrayList;
import java.util.List;
import mezz.jei.api.IModPlugin;
import mezz.jei.api.JeiPlugin;
import mezz.jei.api.constants.VanillaTypes;
import mezz.jei.api.runtime.IIngredientManager;
import mezz.jei.api.runtime.IJeiRuntime;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;
import org.jetbrains.annotations.NotNull;

/**
 * Optional JEI 11.x integration for Minecraft 1.19.2.
 */
@JeiPlugin
public final class TacticalArchetypesJeiPlugin implements IModPlugin {

    private static final ResourceLocation PLUGIN_UID =
            new ResourceLocation(TacticalArchetypes.MODID, "jei");

    @Override
    public @NotNull ResourceLocation getPluginUid() {
        return PLUGIN_UID;
    }

    @Override
    public void onRuntimeAvailable(@NotNull IJeiRuntime runtime) {
        IIngredientManager manager = runtime.getIngredientManager();
        List<ItemStack> existing = new ArrayList<>(manager.getAllItemStacks());
        List<ItemStack> missing = EnchantedBookVariants.missing(existing);
        if (!missing.isEmpty()) {
            manager.addIngredientsAtRuntime(VanillaTypes.ITEM_STACK, missing);
        }
    }
}
