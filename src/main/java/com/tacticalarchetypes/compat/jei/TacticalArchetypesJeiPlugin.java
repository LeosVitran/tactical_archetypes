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
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;

/**
 * Optional JEI integration.
 *
 * <p>JEI 19.x already reads creative-tab contents and already has an enchanted-book subtype interpreter, so
 * normally all nine variants appear from {@code CreativeTabContributor} alone. This plugin is a second,
 * deliberately idempotent safeguard: when JEI's runtime becomes available it checks the ingredients JEI
 * actually knows and adds only variants that are missing. It never re-adds an existing book and never
 * touches any class from this package unless JEI itself discovers the {@code @JeiPlugin}.</p>
 */
@JeiPlugin
public final class TacticalArchetypesJeiPlugin implements IModPlugin {

    private static final ResourceLocation PLUGIN_UID =
            ResourceLocation.fromNamespaceAndPath(TacticalArchetypes.MODID, "jei");

    @Override
    public ResourceLocation getPluginUid() {
        return PLUGIN_UID;
    }

    @Override
    public void onRuntimeAvailable(IJeiRuntime runtime) {
        Minecraft minecraft = Minecraft.getInstance();
        ClientLevel level = minecraft.level;
        if (level == null) {
            return;
        }
        IIngredientManager manager = runtime.getIngredientManager();
        List<ItemStack> existing = new ArrayList<>(manager.getAllItemStacks());
        List<ItemStack> missing = EnchantedBookVariants.missing(level.registryAccess(), existing);
        if (!missing.isEmpty()) {
            manager.addIngredientsAtRuntime(VanillaTypes.ITEM_STACK, missing);
        }
    }
}
