package com.tacticalarchetypes.enchant;

import com.tacticalarchetypes.TacticalArchetypes;
import java.util.List;
import net.minecraft.core.Holder;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.damagesource.DamageType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;

/**
 * The four custom data-driven damage types for Forge 1.20.1.
 *
 * <p>Tagged in datapack JSON to bypass armor, enchantments, resistance, shields and cooldowns.
 * Because Minecraft 1.20.1 does not yet have the {@code no_knockback} damage-type tag (added in 1.20.5),
 * {@link #dealSecondary} also preserves the target's velocity so secondary hits never impart knockback.</p>
 */
public final class TaDamageTypes {

    public static final ResourceKey<DamageType> SECONDARY_SLASH = key("secondary_slash");
    public static final ResourceKey<DamageType> PHALANX_BURST = key("phalanx_burst");
    public static final ResourceKey<DamageType> REAPER_SPLASH = key("reaper_splash");
    public static final ResourceKey<DamageType> CHAIN_BOUNCE = key("chain_bounce");

    private static final List<ResourceKey<DamageType>> ALL =
            List.of(SECONDARY_SLASH, PHALANX_BURST, REAPER_SPLASH, CHAIN_BOUNCE);

    private TaDamageTypes() {
    }

    private static ResourceKey<DamageType> key(String name) {
        return ResourceKey.create(Registries.DAMAGE_TYPE, new ResourceLocation(TacticalArchetypes.MODID, name));
    }

    public static List<ResourceKey<DamageType>> all() {
        return ALL;
    }

    /** Damage source whose direct and causing entity are both {@code attacker}. */
    public static DamageSource source(ServerLevel level, ResourceKey<DamageType> key, ServerPlayer attacker) {
        Holder<DamageType> holder = level.registryAccess().registryOrThrow(Registries.DAMAGE_TYPE).getHolderOrThrow(key);
        return new DamageSource(holder, attacker);
    }

    /** Deals secondary damage while preserving velocity (no knockback impulse). */
    public static boolean dealSecondary(ServerLevel level, LivingEntity target, ResourceKey<DamageType> key,
                                        ServerPlayer attacker, float amount) {
        if (level == null || target == null || !(amount > 0.0f)) {
            return false;
        }
        Vec3 prevMotion = target.getDeltaMovement();
        boolean dealt;
        try {
            dealt = target.hurt(source(level, key, attacker), amount);
        } finally {
            target.setDeltaMovement(prevMotion);
        }
        return dealt;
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
}
