package com.tacticalarchetypes;

import java.util.Optional;
import net.minecraft.resources.ResourceLocation;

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
    private final ResourceLocation location;

    Archetype(String id, int tooltipLines) {
        this.id = id;
        this.tooltipLines = tooltipLines;
        this.location = new ResourceLocation(TacticalArchetypes.MODID, id);
    }

    /** Internal id, also the path of the enchantment, damage source suffix and config section. */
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

    /** Registry location of this enchantment ({@code tactical_archetypes:<id>}). */
    public ResourceLocation location() {
        return location;
    }

    public static Optional<Archetype> byId(String id) {
        for (Archetype archetype : values()) {
            if (archetype.id.equals(id)) {
                return Optional.of(archetype);
            }
        }
        return Optional.empty();
    }

    public static Optional<Archetype> byLocation(ResourceLocation location) {
        if (location == null || !TacticalArchetypes.MODID.equals(location.getNamespace())) {
            return Optional.empty();
        }
        return byId(location.getPath());
    }
}
