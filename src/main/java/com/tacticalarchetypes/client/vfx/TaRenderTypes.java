package com.tacticalarchetypes.client.vfx;

import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.VertexFormat;
import com.tacticalarchetypes.TacticalArchetypes;
import com.tacticalarchetypes.client.TaClientConfig;
import java.util.List;
import java.util.function.Function;
import net.minecraft.Util;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderStateShard;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.resources.ResourceLocation;

/**
 * Dual-pass RenderTypes for Arknights-inspired tactical 3D VFX:
 * <ul>
 *   <li><b>Pass 1 (Translucent Base)</b>: standard alpha blending ({@code SRC_ALPHA, ONE_MINUS_SRC_ALPHA})
 *       for dark ink slash shadows, solid crystal facets, and dark lightning underlays so effects remain
 *       razor-sharp even in bright daylight.</li>
 *   <li><b>Pass 2 (Additive Glow)</b>: additive blending ({@code SRC_ALPHA, ONE}) for blazing edges,
 *       white-hot cores, anamorphic flares, tactical rings, and floating sparks.</li>
 * </ul>
 * Supports switching between {@code PARTICLES_TARGET} (default, Fabulous-compatible) and {@code MAIN_TARGET}
 * via {@link TaClientConfig#isShaderCompatMode()}.
 */
public final class TaRenderTypes extends RenderType {

    public static final ResourceLocation TEX_TACTICAL_OUTER = tex("tactical_circle_outer");
    public static final ResourceLocation TEX_TACTICAL_INNER = tex("tactical_circle_inner");
    public static final ResourceLocation TEX_MAGIC_CIRCLE = tex("magic_circle");
    public static final ResourceLocation TEX_SLASH_ARC = tex("slash_arc");
    public static final ResourceLocation TEX_SLASH_SHADOW = tex("slash_shadow");
    public static final ResourceLocation TEX_SHOCKWAVE_RING = tex("shockwave_ring");
    public static final ResourceLocation TEX_BEAM_GLOW = tex("beam_glow");
    public static final ResourceLocation TEX_FLARE_ORB = tex("flare_orb");
    public static final ResourceLocation TEX_SHIELD_HEX = tex("shield_hex");
    public static final ResourceLocation TEX_RHOMBUS_CRYSTAL = tex("rhombus_crystal");
    public static final ResourceLocation TEX_HEAL_CROSS = tex("heal_cross");
    public static final ResourceLocation TEX_READY_DIAMOND = tex("ready_diamond");

    private static final List<ResourceLocation> ALL_TEXTURES = List.of(
            TEX_TACTICAL_OUTER,
            TEX_TACTICAL_INNER,
            TEX_MAGIC_CIRCLE,
            TEX_SLASH_ARC,
            TEX_SLASH_SHADOW,
            TEX_SHOCKWAVE_RING,
            TEX_BEAM_GLOW,
            TEX_FLARE_ORB,
            TEX_SHIELD_HEX,
            TEX_RHOMBUS_CRYSTAL,
            TEX_HEAL_CROSS,
            TEX_READY_DIAMOND
    );

    private static final Function<ResourceLocation, RenderType> TRANSLUCENT_PARTICLES =
            Util.memoize(texture -> createTextured("ta_vfx_alpha_p_" + texture.getPath(), texture, false, false));

    private static final Function<ResourceLocation, RenderType> TRANSLUCENT_MAIN =
            Util.memoize(texture -> createTextured("ta_vfx_alpha_m_" + texture.getPath(), texture, false, true));

    private static final Function<ResourceLocation, RenderType> ADDITIVE_PARTICLES =
            Util.memoize(texture -> createTextured("ta_vfx_add_p_" + texture.getPath(), texture, true, false));

    private static final Function<ResourceLocation, RenderType> ADDITIVE_MAIN =
            Util.memoize(texture -> createTextured("ta_vfx_add_m_" + texture.getPath(), texture, true, true));

    private static final RenderType SOLID_TRANSLUCENT_PARTICLES =
            createSolid("ta_vfx_solid_alpha_p", false, false);
    private static final RenderType SOLID_TRANSLUCENT_MAIN =
            createSolid("ta_vfx_solid_alpha_m", false, true);
    private static final RenderType SOLID_ADDITIVE_PARTICLES =
            createSolid("ta_vfx_solid_add_p", true, false);
    private static final RenderType SOLID_ADDITIVE_MAIN =
            createSolid("ta_vfx_solid_add_m", true, true);

    private TaRenderTypes() {
        super("", DefaultVertexFormat.POSITION_COLOR_TEX_LIGHTMAP, VertexFormat.Mode.QUADS, 256, false, true, () -> {
        }, () -> {
        });
    }

    private static RenderType createTextured(String name, ResourceLocation texture, boolean additive, boolean mainTarget) {
        return create(
                name,
                DefaultVertexFormat.POSITION_COLOR_TEX_LIGHTMAP,
                VertexFormat.Mode.QUADS,
                1536,
                false,
                true,
                CompositeState.builder()
                        .setShaderState(POSITION_COLOR_TEX_LIGHTMAP_SHADER)
                        .setTextureState(new TextureStateShard(texture, true, false))
                        .setTransparencyState(additive ? LIGHTNING_TRANSPARENCY : TRANSLUCENT_TRANSPARENCY)
                        .setCullState(NO_CULL)
                        .setLightmapState(LIGHTMAP)
                        .setWriteMaskState(COLOR_WRITE)
                        .setOutputState(mainTarget ? MAIN_TARGET : PARTICLES_TARGET)
                        .createCompositeState(false)
        );
    }

    private static RenderType createSolid(String name, boolean additive, boolean mainTarget) {
        return create(
                name,
                DefaultVertexFormat.POSITION_COLOR,
                VertexFormat.Mode.QUADS,
                1536,
                false,
                true,
                CompositeState.builder()
                        .setShaderState(POSITION_COLOR_SHADER)
                        .setTransparencyState(additive ? LIGHTNING_TRANSPARENCY : TRANSLUCENT_TRANSPARENCY)
                        .setCullState(NO_CULL)
                        .setWriteMaskState(COLOR_WRITE)
                        .setOutputState(mainTarget ? MAIN_TARGET : PARTICLES_TARGET)
                        .createCompositeState(false)
        );
    }

    private static ResourceLocation tex(String name) {
        return ResourceLocation.fromNamespaceAndPath(TacticalArchetypes.MODID, "textures/vfx/" + name + ".png");
    }

    public static RenderType translucentBase(ResourceLocation texture) {
        return TaClientConfig.isShaderCompatMode()
                ? TRANSLUCENT_MAIN.apply(texture)
                : TRANSLUCENT_PARTICLES.apply(texture);
    }

    public static RenderType additiveGlow(ResourceLocation texture) {
        return TaClientConfig.isShaderCompatMode()
                ? ADDITIVE_MAIN.apply(texture)
                : ADDITIVE_PARTICLES.apply(texture);
    }

    public static RenderType of(ResourceLocation texture, boolean additive) {
        return additive ? additiveGlow(texture) : translucentBase(texture);
    }

    public static RenderType solidTranslucent() {
        return TaClientConfig.isShaderCompatMode() ? SOLID_TRANSLUCENT_MAIN : SOLID_TRANSLUCENT_PARTICLES;
    }

    public static RenderType solidAdditive() {
        return TaClientConfig.isShaderCompatMode() ? SOLID_ADDITIVE_MAIN : SOLID_ADDITIVE_PARTICLES;
    }

    /**
     * Flushes all custom VFX batches in strict two-pass order:
     * Pass 1 (all dark/translucent bases) first, then Pass 2 (all additive glow layers) on top.
     */
    public static void flushAll(MultiBufferSource.BufferSource buffers) {
        boolean compat = TaClientConfig.isShaderCompatMode();
        buffers.endBatch(compat ? SOLID_TRANSLUCENT_MAIN : SOLID_TRANSLUCENT_PARTICLES);
        for (ResourceLocation tex : ALL_TEXTURES) {
            buffers.endBatch(compat ? TRANSLUCENT_MAIN.apply(tex) : TRANSLUCENT_PARTICLES.apply(tex));
        }
        buffers.endBatch(compat ? SOLID_ADDITIVE_MAIN : SOLID_ADDITIVE_PARTICLES);
        for (ResourceLocation tex : ALL_TEXTURES) {
            buffers.endBatch(compat ? ADDITIVE_MAIN.apply(tex) : ADDITIVE_PARTICLES.apply(tex));
        }
    }
}
