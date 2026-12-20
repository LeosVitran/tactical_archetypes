package com.tacticalarchetypes.client.vfx;

import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.VertexFormat;
import com.tacticalarchetypes.TacticalArchetypes;
import java.util.function.Function;
import net.minecraft.Util;
import net.minecraft.client.renderer.RenderStateShard;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.resources.ResourceLocation;

/**
 * Custom additive-glow RenderTypes for the mod's 3D VFX meshes.
 *
 * <p>Uses {@link RenderStateShard#LIGHTNING_TRANSPARENCY} (SRC_ALPHA, ONE) with {@code NO_CULL},
 * {@code COLOR_WRITE} (no depth write so overlapping translucent ribbons never clip each other),
 * bilinear texture filtering for crisp anti-aliased edges, and full-bright emissive shading.</p>
 */
public final class TaRenderTypes extends RenderType {

    public static final ResourceLocation TEX_MAGIC_CIRCLE = tex("magic_circle");
    public static final ResourceLocation TEX_SLASH_ARC = tex("slash_arc");
    public static final ResourceLocation TEX_SHOCKWAVE_RING = tex("shockwave_ring");
    public static final ResourceLocation TEX_BEAM_GLOW = tex("beam_glow");
    public static final ResourceLocation TEX_FLARE_ORB = tex("flare_orb");
    public static final ResourceLocation TEX_SHIELD_HEX = tex("shield_hex");

    private static final Function<ResourceLocation, RenderType> ADDITIVE_GLOW = Util.memoize(texture ->
            create(
                    "ta_vfx_additive_" + texture.getPath(),
                    DefaultVertexFormat.POSITION_COLOR_TEX_LIGHTMAP,
                    VertexFormat.Mode.QUADS,
                    1536,
                    false,
                    true,
                    CompositeState.builder()
                            .setShaderState(POSITION_COLOR_TEX_LIGHTMAP_SHADER)
                            .setTextureState(new TextureStateShard(texture, true, false))
                            .setTransparencyState(LIGHTNING_TRANSPARENCY)
                            .setCullState(NO_CULL)
                            .setLightmapState(LIGHTMAP)
                            .setWriteMaskState(COLOR_WRITE)
                            .setOutputState(PARTICLES_TARGET)
                            .createCompositeState(false)
            ));

    private TaRenderTypes() {
        super("", DefaultVertexFormat.POSITION_COLOR_TEX_LIGHTMAP, VertexFormat.Mode.QUADS, 256, false, true, () -> {
        }, () -> {
        });
    }

    private static ResourceLocation tex(String name) {
        return ResourceLocation.fromNamespaceAndPath(TacticalArchetypes.MODID, "textures/vfx/" + name + ".png");
    }

    public static RenderType additiveGlow(ResourceLocation texture) {
        return ADDITIVE_GLOW.apply(texture);
    }
}
