package com.tacticalarchetypes.client;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.tacticalarchetypes.client.vfx.VfxPrimitives;
import com.tacticalarchetypes.network.VfxType;
import java.io.InputStream;
import java.util.List;
import net.neoforged.neoforge.common.ModConfigSpec;
import org.junit.jupiter.api.Test;

/**
 * Plain JUnit 5 verification for the 0.3.0 Arknights-style VFX pipeline:
 * client config defaults, easing math, VfxType id round-trips, and presence of all 12 VFX texture PNGs.
 */
class VfxClientSpecTest {

    private static final List<String> TEXTURE_NAMES = List.of(
            "tactical_circle_outer",
            "tactical_circle_inner",
            "magic_circle",
            "slash_arc",
            "slash_shadow",
            "shockwave_ring",
            "beam_glow",
            "flare_orb",
            "shield_hex",
            "rhombus_crystal",
            "heal_cross",
            "ready_diamond"
    );

    private static Object clientDefault(String path) {
        Object raw = TaClientConfig.SPEC.getValues().get(path);
        assertTrue(raw instanceof ModConfigSpec.ConfigValue<?>, "missing client config key: " + path);
        return ((ModConfigSpec.ConfigValue<?>) raw).getDefault();
    }

    @Test
    void clientConfigDefinesExpectedVfxKeysAndDefaults() {
        assertNotNull(TaClientConfig.SPEC);
        assertEquals(Boolean.TRUE, clientDefault("vfx.enabled"));
        assertEquals(1.0, ((Number) clientDefault("vfx.intensity")).doubleValue(), 1.0e-9);
        assertEquals(Boolean.TRUE, clientDefault("vfx.debrisEnabled"));
        assertEquals(0.55, ((Number) clientDefault("vfx.firstPersonSelfAlpha")).doubleValue(), 1.0e-9);
        assertEquals(Boolean.FALSE, clientDefault("vfx.shaderCompatMode"));
    }

    @Test
    void allVfxTexturesExistInResources() throws Exception {
        for (String name : TEXTURE_NAMES) {
            String path = "assets/tactical_archetypes/textures/vfx/" + name + ".png";
            try (InputStream in = getClass().getClassLoader().getResourceAsStream(path)) {
                assertNotNull(in, "missing VFX texture resource: " + path);
                byte[] header = in.readNBytes(8);
                assertEquals(8, header.length, "truncated PNG: " + path);
                assertEquals((byte) 0x89, header[0], "invalid PNG magic byte: " + path);
                assertEquals((byte) 'P', header[1], "invalid PNG magic byte: " + path);
            }
        }
    }

    @Test
    void vfxTypeOrdinalsRoundTripCleanly() {
        assertEquals(20, VfxType.values().length);
        for (VfxType type : VfxType.values()) {
            assertEquals(type, VfxType.byId(type.ordinal()));
        }
        assertTrue(VfxType.CHAIN_SLOW_MARK.isRefreshablePerEntity());
        assertFalse(VfxType.GUARDIAN_BLOCK_WALL.isRefreshablePerEntity());
    }

    @Test
    void easingAndStaggerMathFollowExpectedCurves() {
        assertEquals(0.0f, VfxPrimitives.fastSnap(0.0f), 1.0e-6f);
        assertEquals(1.0f, VfxPrimitives.fastSnap(1.0f), 1.0e-6f);
        assertTrue(VfxPrimitives.fastSnap(0.35f) > 0.80f, "fastSnap should open rapidly");

        assertEquals(1.0f, VfxPrimitives.flashPulse(0.0f, 0.4f), 1.0e-6f);
        assertEquals(0.0f, VfxPrimitives.flashPulse(0.4f, 0.4f), 1.0e-6f);
        assertEquals(0.0f, VfxPrimitives.flashPulse(0.8f, 0.4f), 1.0e-6f);

        assertTrue(VfxPrimitives.delayedProgress(0.10f, 0.22f) < 0.0f);
        assertEquals(0.0f, VfxPrimitives.delayedProgress(0.22f, 0.22f), 1.0e-5f);
        assertEquals(1.0f, VfxPrimitives.delayedProgress(1.0f, 0.22f), 1.0e-5f);
    }
}
