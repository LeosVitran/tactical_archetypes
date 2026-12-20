package com.tacticalarchetypes.enchant;

import com.tacticalarchetypes.Archetype;
import com.tacticalarchetypes.TaConfig;
import net.minecraft.core.Holder;
import net.minecraft.core.RegistryAccess;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.enchantment.Enchantment;

/**
 * Lookup helpers for the nine data-driven enchantments.
 *
 * <p>Enchantments live in a data-pack dynamic registry, so holders are resolved per call from the player's
 * {@link RegistryAccess} (never cached across {@code /reload}). Levels are read from a specific
 * {@link ItemStack}: chest archetypes always read the chest slot, weapon archetypes read the stack that
 * actually triggered the event.</p>
 */
public final class TaEnchantments {

    private TaEnchantments() {
    }

    public static ResourceKey<Enchantment> key(Archetype archetype) {
        return archetype.key();
    }

    public static Holder<Enchantment> holder(RegistryAccess access, ResourceKey<Enchantment> key) {
        return access.registryOrThrow(Registries.ENCHANTMENT).getHolderOrThrow(key);
    }

    public static Holder<Enchantment> holder(RegistryAccess access, Archetype archetype) {
        return holder(access, archetype.key());
    }

    /** Level of the enchantment on {@code stack}; 0 for an empty stack. */
    public static int level(ItemStack stack, ResourceKey<Enchantment> key, RegistryAccess access) {
        if (stack == null || stack.isEmpty()) {
            return 0;
        }
        return stack.getEnchantmentLevel(holder(access, key));
    }

    public static int level(ItemStack stack, Archetype archetype, RegistryAccess access) {
        return level(stack, archetype.key(), access);
    }

    public static boolean has(ItemStack stack, Archetype archetype, RegistryAccess access) {
        return level(stack, archetype, access) > 0;
    }

    /** The chest stack of a player (the only slot chest archetypes read). */
    public static ItemStack chest(ServerPlayer player) {
        return player.getItemBySlot(EquipmentSlot.CHEST);
    }

    /** True when the player's current chest armor carries the enchantment, regardless of switches. */
    public static boolean hasOnChest(ServerPlayer player, Archetype archetype) {
        return level(chest(player), archetype, player.registryAccess()) > 0;
    }

    /**
     * True when the given stack carries the enchantment AND both the master switch and the
     * per-enchantment switch are on. The item-slot variant used by weapon handlers (e.g. the bow being
     * drawn) of the chest qualification above.
     */
    public static boolean hasActive(ItemStack stack, Archetype archetype, RegistryAccess access) {
        return TaConfig.isEffectivelyEnabled(archetype) && has(stack, archetype, access);
    }

    /**
     * True when the chest enchantment is present AND both the master switch and the per-enchantment switch
     * are on. This is the "qualification" used by every chest handler.
     */
    public static boolean hasActiveOnChest(ServerPlayer player, Archetype archetype) {
        return TaConfig.isEffectivelyEnabled(archetype) && hasOnChest(player, archetype);
    }
}
