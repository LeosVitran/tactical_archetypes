package com.tacticalarchetypes.client;

import net.minecraftforge.common.ForgeConfigSpec;

/**
 * Client-only configuration ({@code tactical_archetypes-client.toml}) controlling custom 3D VFX rendering,
 * brightness intensity, local debris particles, first-person self-aura dimming, and shader compatibility.
 */
public final class TaClientConfig {

    public static final ForgeConfigSpec SPEC;

    public static final ForgeConfigSpec.BooleanValue VFX_ENABLED;
    public static final ForgeConfigSpec.DoubleValue VFX_INTENSITY;
    public static final ForgeConfigSpec.BooleanValue VFX_DEBRIS_ENABLED;
    public static final ForgeConfigSpec.DoubleValue VFX_FIRST_PERSON_SELF_ALPHA;
    public static final ForgeConfigSpec.BooleanValue VFX_SHADER_COMPAT_MODE;

    static {
        ForgeConfigSpec.Builder b = new ForgeConfigSpec.Builder();

        b.push("vfx");
        VFX_ENABLED = b.comment("Enable custom 3D tactical VFX rendering on the client.")
                .define("enabled", true);
        VFX_INTENSITY = b.comment("Global opacity and glow intensity multiplier for custom 3D VFX (0.2..1.5).")
                .defineInRange("intensity", 1.0, 0.2, 1.5);
        VFX_DEBRIS_ENABLED = b.comment("Enable client-side local crystal shards, slash sparks, embers, and heal crosses.")
                .define("debrisEnabled", true);
        VFX_FIRST_PERSON_SELF_ALPHA = b.comment("Opacity multiplier for continuous self-attached auras/shields in first-person view (0.0..1.0).")
                .defineInRange("firstPersonSelfAlpha", 0.55, 0.0, 1.0);
        VFX_SHADER_COMPAT_MODE = b.comment("Render VFX onto the main target instead of the particles target. Enable if a shaderpack hides or clips VFX.")
                .define("shaderCompatMode", false);
        b.pop();

        SPEC = b.build();
    }

    private TaClientConfig() {
    }

    public static boolean isVfxEnabled() {
        return !SPEC.isLoaded() || VFX_ENABLED.get();
    }

    public static float intensity() {
        return SPEC.isLoaded() ? VFX_INTENSITY.get().floatValue() : 1.0f;
    }

    public static boolean isDebrisEnabled() {
        return !SPEC.isLoaded() || VFX_DEBRIS_ENABLED.get();
    }

    public static float firstPersonSelfAlpha() {
        return SPEC.isLoaded() ? VFX_FIRST_PERSON_SELF_ALPHA.get().floatValue() : 0.55f;
    }

    public static boolean isShaderCompatMode() {
        return SPEC.isLoaded() && VFX_SHADER_COMPAT_MODE.get();
    }
}
