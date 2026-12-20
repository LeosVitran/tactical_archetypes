package com.tacticalarchetypes.enchant;

import com.tacticalarchetypes.Archetype;
import com.tacticalarchetypes.TaConfig;
import com.tacticalarchetypes.TacticalArchetypes;
import java.util.EnumMap;
import java.util.Map;
import java.util.Optional;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.ItemTags;
import net.minecraft.tags.TagKey;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.item.BowItem;
import net.minecraft.world.item.CrossbowItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.ShieldItem;
import net.minecraft.world.item.enchantment.Enchantment;
import net.minecraft.world.item.enchantment.EnchantmentCategory;
import net.minecraft.world.item.enchantment.EnchantmentHelper;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegistryObject;

/**
 * Code-registered Forge 1.19.2 enchantments and lookup helpers for the nine tactical archetypes.
 *
 * <p>Preserves all exact rules from the 1.21.1 design: single-level (max 1), non-treasure,
 * chest-archetype mutual exclusivity (musha/liberator/phalanx/reaper/incantation),
 * ranged-caster mutual exclusivity (mystic/chain), bow+crossbow support for Chain Caster,
 * and shield support for Guardian.</p>
 */
public final class TaEnchantments {

    public static final DeferredRegister<Enchantment> ENCHANTMENTS =
            DeferredRegister.create(ForgeRegistries.ENCHANTMENTS, TacticalArchetypes.MODID);

    public static final TagKey<Item> SHIELD_ENCHANTABLE_TAG =
            ItemTags.create(new ResourceLocation(TacticalArchetypes.MODID, "shield_enchantable"));
    public static final TagKey<Item> CHAIN_ENCHANTABLE_TAG =
            ItemTags.create(new ResourceLocation(TacticalArchetypes.MODID, "enchantable/chain"));

    public static final EnchantmentCategory CHAIN_CATEGORY = EnchantmentCategory.create(
            TacticalArchetypes.MODID + "_chain",
            item -> item instanceof BowItem || item instanceof CrossbowItem);

    public static final EnchantmentCategory SHIELD_CATEGORY = EnchantmentCategory.create(
            TacticalArchetypes.MODID + "_shield",
            item -> item instanceof ShieldItem);

    public enum ExclusiveGroup {
        NONE,
        CHEST_ARCHETYPE,
        RANGED_CASTER
    }

    public static final RegistryObject<Enchantment> MUSHA = register(
            Archetype.MUSHA, Enchantment.Rarity.UNCOMMON, EnchantmentCategory.ARMOR_CHEST,
            ExclusiveGroup.CHEST_ARCHETYPE, null, EquipmentSlot.CHEST);

    public static final RegistryObject<Enchantment> LIBERATOR = register(
            Archetype.LIBERATOR, Enchantment.Rarity.RARE, EnchantmentCategory.ARMOR_CHEST,
            ExclusiveGroup.CHEST_ARCHETYPE, null, EquipmentSlot.CHEST);

    public static final RegistryObject<Enchantment> MYSTIC = register(
            Archetype.MYSTIC, Enchantment.Rarity.UNCOMMON, EnchantmentCategory.BOW,
            ExclusiveGroup.RANGED_CASTER, null, EquipmentSlot.MAINHAND);

    public static final RegistryObject<Enchantment> PHALANX = register(
            Archetype.PHALANX, Enchantment.Rarity.RARE, EnchantmentCategory.ARMOR_CHEST,
            ExclusiveGroup.CHEST_ARCHETYPE, null, EquipmentSlot.CHEST);

    public static final RegistryObject<Enchantment> SWORDMASTER = register(
            Archetype.SWORDMASTER, Enchantment.Rarity.COMMON, EnchantmentCategory.WEAPON,
            ExclusiveGroup.NONE, null, EquipmentSlot.MAINHAND);

    public static final RegistryObject<Enchantment> REAPER = register(
            Archetype.REAPER, Enchantment.Rarity.RARE, EnchantmentCategory.ARMOR_CHEST,
            ExclusiveGroup.CHEST_ARCHETYPE, null, EquipmentSlot.CHEST);

    public static final RegistryObject<Enchantment> CHAIN = register(
            Archetype.CHAIN, Enchantment.Rarity.RARE, CHAIN_CATEGORY,
            ExclusiveGroup.RANGED_CASTER, CHAIN_ENCHANTABLE_TAG, EquipmentSlot.MAINHAND, EquipmentSlot.OFFHAND);

    public static final RegistryObject<Enchantment> INCANTATION = register(
            Archetype.INCANTATION, Enchantment.Rarity.UNCOMMON, EnchantmentCategory.ARMOR_CHEST,
            ExclusiveGroup.CHEST_ARCHETYPE, null, EquipmentSlot.CHEST);

    public static final RegistryObject<Enchantment> GUARDIAN = register(
            Archetype.GUARDIAN, Enchantment.Rarity.UNCOMMON, SHIELD_CATEGORY,
            ExclusiveGroup.NONE, SHIELD_ENCHANTABLE_TAG, EquipmentSlot.MAINHAND, EquipmentSlot.OFFHAND);

    private static final Map<Archetype, RegistryObject<Enchantment>> BY_ARCHETYPE = new EnumMap<>(Archetype.class);

    static {
        BY_ARCHETYPE.put(Archetype.MUSHA, MUSHA);
        BY_ARCHETYPE.put(Archetype.LIBERATOR, LIBERATOR);
        BY_ARCHETYPE.put(Archetype.MYSTIC, MYSTIC);
        BY_ARCHETYPE.put(Archetype.PHALANX, PHALANX);
        BY_ARCHETYPE.put(Archetype.SWORDMASTER, SWORDMASTER);
        BY_ARCHETYPE.put(Archetype.REAPER, REAPER);
        BY_ARCHETYPE.put(Archetype.CHAIN, CHAIN);
        BY_ARCHETYPE.put(Archetype.INCANTATION, INCANTATION);
        BY_ARCHETYPE.put(Archetype.GUARDIAN, GUARDIAN);
    }

    private TaEnchantments() {
    }

    private static RegistryObject<Enchantment> register(Archetype archetype, Enchantment.Rarity rarity,
                                                        EnchantmentCategory category, ExclusiveGroup group,
                                                        TagKey<Item> extraTag, EquipmentSlot... slots) {
        return ENCHANTMENTS.register(archetype.id(),
                () -> new ArchetypeEnchantment(archetype, rarity, category, group, extraTag, slots));
    }

    public static Enchantment get(Archetype archetype) {
        RegistryObject<Enchantment> obj = BY_ARCHETYPE.get(archetype);
        return obj != null && obj.isPresent() ? obj.get() : null;
    }

    public static Optional<Archetype> archetypeOf(Enchantment enchantment) {
        if (enchantment instanceof ArchetypeEnchantment ae) {
            return Optional.of(ae.archetype());
        }
        ResourceLocation id = ForgeRegistries.ENCHANTMENTS.getKey(enchantment);
        return Archetype.byLocation(id);
    }

    /** Level of the enchantment on {@code stack}; 0 for an empty stack. */
    public static int level(ItemStack stack, Archetype archetype) {
        if (stack == null || stack.isEmpty()) {
            return 0;
        }
        Enchantment ench = get(archetype);
        if (ench == null) {
            return 0;
        }
        return EnchantmentHelper.getTagEnchantmentLevel(ench, stack);
    }

    public static boolean has(ItemStack stack, Archetype archetype) {
        return level(stack, archetype) > 0;
    }

    /** The chest stack of a player (the only slot chest archetypes read). */
    public static ItemStack chest(ServerPlayer player) {
        return player.getItemBySlot(EquipmentSlot.CHEST);
    }

    /** True when the player's current chest armor carries the enchantment, regardless of switches. */
    public static boolean hasOnChest(ServerPlayer player, Archetype archetype) {
        return level(chest(player), archetype) > 0;
    }

    /** True when the stack carries the enchantment AND both master and per-enchantment switches are on. */
    public static boolean hasActive(ItemStack stack, Archetype archetype) {
        return TaConfig.isEffectivelyEnabled(archetype) && has(stack, archetype);
    }

    /** True when the chest enchantment is present AND both master and per-enchantment switches are on. */
    public static boolean hasActiveOnChest(ServerPlayer player, Archetype archetype) {
        return TaConfig.isEffectivelyEnabled(archetype) && hasOnChest(player, archetype);
    }

    /** Concrete single-level, non-treasure enchantment implementation for Forge 1.19.2. */
    public static final class ArchetypeEnchantment extends Enchantment {

        private final Archetype archetype;
        private final ExclusiveGroup exclusiveGroup;
        private final TagKey<Item> extraAllowedTag;

        public ArchetypeEnchantment(Archetype archetype, Rarity rarity, EnchantmentCategory category,
                                    ExclusiveGroup exclusiveGroup, TagKey<Item> extraAllowedTag,
                                    EquipmentSlot... slots) {
            super(rarity, category, slots);
            this.archetype = archetype;
            this.exclusiveGroup = exclusiveGroup;
            this.extraAllowedTag = extraAllowedTag;
        }

        public Archetype archetype() {
            return archetype;
        }

        @Override
        public int getMinCost(int level) {
            return 1;
        }

        @Override
        public int getMaxCost(int level) {
            return 50;
        }

        @Override
        public int getMaxLevel() {
            return 1;
        }

        @Override
        public boolean isTreasureOnly() {
            return false;
        }

        @Override
        public boolean isTradeable() {
            return true;
        }

        @Override
        public boolean isDiscoverable() {
            return true;
        }

        @Override
        public boolean canEnchant(ItemStack stack) {
            if (extraAllowedTag != null && stack.is(extraAllowedTag)) {
                return true;
            }
            return super.canEnchant(stack);
        }

        @Override
        public boolean canApplyAtEnchantingTable(ItemStack stack) {
            if (extraAllowedTag != null && stack.is(extraAllowedTag)) {
                return true;
            }
            return super.canApplyAtEnchantingTable(stack);
        }

        @Override
        protected boolean checkCompatibility(Enchantment other) {
            if (other instanceof ArchetypeEnchantment otherArch
                    && this.exclusiveGroup != ExclusiveGroup.NONE
                    && this.exclusiveGroup == otherArch.exclusiveGroup) {
                return false;
            }
            return super.checkCompatibility(other);
        }
    }
}
