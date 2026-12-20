package com.tacticalarchetypes;

import java.util.Optional;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.enchantment.Enchantment;

/**
 * The nine enchantments of the mod. The enum name and the internal {@link #id()} never change; the
 * player facing names live only in the language files and are resolved through
 * {@code enchantment.tactical_archetypes.<id>}.
 */
public enum Archetype {
    MUSHA("musha", 4),
    LIBERATOR("liberator", 3),
    MYSTIC("mystic", 3),
    PHALANX("phalanx", 3),
    SWORDMASTER("swordmaster", 2),
    REAPER("reaper", 4),
    CHAIN("chain", 3),
    INCANTATION("incantation", 3),
    GUARDIAN("guardian", 3);

    private final String id;
    private final int tooltipLines;
    private final ResourceKey<Enchantment> key;

    Archetype(String id, int tooltipLines) {
        this.id = id;
        this.tooltipLines = tooltipLines;
        // Enchantments are data-pack driven (dynamic registry): keep the key, never a DeferredHolder.
        this.key = ResourceKey.create(net.minecraft.core.registries.Registries.ENCHANTMENT,
                ResourceLocation.fromNamespaceAndPath(TacticalArchetypes.MODID, id));
    }

    /** Internal id, also the path of the enchantment, damage type suffix and config section. */
    public String id() {
        return id;
    }

    /** Number of {@code tooltip.tactical_archetypes.<id>.N} lines (2..4). */
    public int tooltipLines() {
        return tooltipLines;
    }

    /** Translation key of the public enchantment name. */
    public String translationKey() {
        return "enchantment." + TacticalArchetypes.MODID + "." + id;
    }

    /** Dynamic registry key; resolve per event with {@code TaEnchantments.holder(registryAccess, key)}. */
    public ResourceKey<Enchantment> key() {
        return key;
    }

    public static Optional<Archetype> byId(String id) {
        for (Archetype archetype : values()) {
            if (archetype.id.equals(id)) {
                return Optional.of(archetype);
            }
        }
        return Optional.empty();
    }

    public static Optional<Archetype> byKey(ResourceKey<Enchantment> key) {
        if (key == null || !TacticalArchetypes.MODID.equals(key.location().getNamespace())) {
            return Optional.empty();
        }
        return byId(key.location().getPath());
    }
}
