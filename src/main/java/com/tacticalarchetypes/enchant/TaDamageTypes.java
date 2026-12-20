package com.tacticalarchetypes.enchant;

import com.tacticalarchetypes.TacticalArchetypes;
import java.util.List;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.damagesource.DamageType;

/**
 * The four custom data-driven damage types. All of them are tagged (see the generated data files) to bypass
 * armor, enchantments, resistance, shields, invulnerability frames and knockback, and none of them is a
 * {@code player_attack}: damage dealt with them never re-enters the on-hit pipeline. Both the direct and the
 * causing entity are the owning player, so kills are credited to the player.
 */
public final class TaDamageTypes {

    public static final ResourceKey<DamageType> SECONDARY_SLASH = key("secondary_slash");
    public static final ResourceKey<DamageType> PHALANX_BURST = key("phalanx_burst");
    public static final ResourceKey<DamageType> REAPER_SPLASH = key("reaper_splash");
    public static final ResourceKey<DamageType> CHAIN_BOUNCE = key("chain_bounce");

    private static final List<ResourceKey<DamageType>> ALL = List.of(SECONDARY_SLASH, PHALANX_BURST, REAPER_SPLASH, CHAIN_BOUNCE);

    private TaDamageTypes() {
    }

    private static ResourceKey<DamageType> key(String name) {
        return ResourceKey.create(Registries.DAMAGE_TYPE, ResourceLocation.fromNamespaceAndPath(TacticalArchetypes.MODID, name));
    }

    public static List<ResourceKey<DamageType>> all() {
        return ALL;
    }

    /** Damage source whose direct and causing entity are both {@code attacker}. */
    public static DamageSource source(ServerLevel level, ResourceKey<DamageType> key, ServerPlayer attacker) {
        return level.damageSources().source(key, attacker);
    }

    /** True for any of the mod's four secondary (non-on-hit) damage types. */
    public static boolean isSecondary(DamageSource source) {
        if (source == null) {
            return false;
        }
        for (ResourceKey<DamageType> key : ALL) {
            if (source.is(key)) {
                return true;
            }
        }
        return false;
    }

    public static boolean isSecondary(ResourceKey<DamageType> key) {
        return ALL.contains(key);
    }
}
