package com.tacticalarchetypes.client;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.tacticalarchetypes.client.vfx.ActiveVfx;
import com.tacticalarchetypes.client.vfx.VfxPrimitives;
import com.tacticalarchetypes.network.VfxPayload;
import com.tacticalarchetypes.network.VfxType;
import java.io.InputStream;
import java.util.List;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.common.ForgeConfigSpec;
import org.junit.jupiter.api.Test;

/**
 * Plain JUnit 5 verification for the Arknights-style VFX pipeline:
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
        assertTrue(raw instanceof ForgeConfigSpec.ConfigValue<?>, "missing client config key: " + path);
        return ((ForgeConfigSpec.ConfigValue<?>) raw).getDefault();
    }

    private static VfxPayload payload(VfxType type) {
        return new VfxPayload(type.ordinal(), 0, 0, 0, 0, 0, 0, 1, 0, 0, 0, 14, 1, 1);
    }

    @Test
    void auraRefreshPreservesBrightnessAndRotationUntilUpdatesStop() {
        VfxPayload payload = payload(VfxType.PHALANX_STANCE);
        ActiveVfx aura = new ActiveVfx(payload, 1L);
        assertEquals(0.0f, aura.envelope(aura.progress(0), 0.12f, 0.32f));
        for (int i = 0; i < 6; i++) {
            assertFalse(aura.tick());
        }
        float elapsed = aura.elapsedSeconds(0);
        assertEquals(1.0f, aura.envelope(aura.progress(0), 0.12f, 0.32f));
        aura.refresh(payload);
        assertEquals(elapsed, aura.elapsedSeconds(0));
        assertEquals(1.0f, aura.envelope(aura.progress(0), 0.12f, 0.32f));
        for (int i = 0; i < 13; i++) {
            assertFalse(aura.tick());
        }
        float fading = aura.envelope(aura.progress(0), 0.12f, 0.32f);
        assertTrue(fading > 0 && fading < 1);
        assertTrue(aura.tick());
        assertEquals(0.0f, aura.envelope(aura.progress(0), 0.12f, 0.32f));
    }

    @Test
    void arrowTrailLengthIsIndependentOfFrameRateAndResetsAfterPositionJumps() {
        VfxPayload payload = payload(VfxType.MYSTIC_ARROW_TRAIL);
        ActiveVfx fast = new ActiveVfx(payload, 1L);
        ActiveVfx slow = new ActiveVfx(payload, 1L);
        for (double x = 0.125; x <= 9; x += 0.125) {
            fast.recordTrailPoint(new Vec3(x, 0, 0));
        }
        for (int x = 3; x <= 9; x += 3) {
            slow.recordTrailPoint(new Vec3(x, 0, 0));
        }
        assertEquals(16, fast.trail.size());
        assertEquals(new Vec3(9, 0, 0), fast.trail.get(fast.trail.size() - 1));
        assertEquals(fast.trail, slow.trail);
        Vec3 corrected = new Vec3(40, 0, 0);
        slow.recordTrailPoint(corrected);
        assertEquals(List.of(corrected), slow.trail);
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
