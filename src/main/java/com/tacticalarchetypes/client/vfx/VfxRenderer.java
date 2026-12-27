package com.tacticalarchetypes.client.vfx;

import com.mojang.blaze3d.vertex.PoseStack;
import com.tacticalarchetypes.client.TaClientConfig;
import com.tacticalarchetypes.fx.Fx;
import java.util.List;
import java.util.Random;
import net.minecraft.client.CameraType;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.client.event.RenderLevelStageEvent;
import org.joml.Matrix4f;

/**
 * Custom Arknights-inspired dual-pass 3D VFX renderer for all nine tactical archetypes.
 *
 * <p>Uses two distinct render passes flushed in strict order via {@link TaRenderTypes#flushAll}:
 * <ol>
 *   <li>Pass 1 ({@code translucentBase} / {@code solidTranslucent}): dark ink slash shadows, shaded 3D
 *       Originium crystal facets, and deep lightning underlays for high daylight contrast.</li>
 *   <li>Pass 2 ({@code additiveGlow} / {@code solidAdditive}): razor-sharp glowing blade spines,
 *       counter-rotating industrial tactical rings, anamorphic cross flares, and local debris.</li>
 * </ol>
 * </p>
 */
public final class VfxRenderer {

    private VfxRenderer() {
    }

    public static void onRenderLevelStage(RenderLevelStageEvent event) {
        if (event.getStage() != RenderLevelStageEvent.Stage.AFTER_PARTICLES) {
            return;
        }
        if (!TaClientConfig.isVfxEnabled()) {
            return;
        }
        List<ActiveVfx> list = VfxManager.active();
        List<VfxDebris> debris = VfxManager.debris();
        if (list.isEmpty() && debris.isEmpty()) {
            return;
        }
        Minecraft mc = Minecraft.getInstance();
        ClientLevel level = mc.level;
        if (level == null) {
            return;
        }

        float intensity = TaClientConfig.intensity();
        boolean firstPerson = mc.options.getCameraType() == CameraType.FIRST_PERSON;
        int localPlayerId = mc.player != null ? mc.player.getId() : -1;
        float fpSelfScale = TaClientConfig.firstPersonSelfAlpha();

        float partialTick = event.getPartialTick().getGameTimeDeltaPartialTick(false);
        Vec3 camPos = event.getCamera().getPosition();
        Vec3 camRight = new Vec3(event.getCamera().getLeftVector()).scale(-1.0);
        Vec3 camUp = new Vec3(event.getCamera().getUpVector());

        PoseStack poseStack = event.getPoseStack();
        poseStack.pushPose();
        poseStack.translate(-camPos.x, -camPos.y, -camPos.z);
        Matrix4f pose = poseStack.last().pose();

        MultiBufferSource.BufferSource buffers = mc.renderBuffers().bufferSource();

        for (int i = 0; i < list.size(); i++) {
            ActiveVfx vfx = list.get(i);
            float alphaScale = intensity;
            if (firstPerson && vfx.type.isRefreshablePerEntity() && vfx.entityId == localPlayerId) {
                alphaScale *= fpSelfScale;
                if (alphaScale <= 0.01f) {
                    continue;
                }
            }
            renderOne(vfx, level, partialTick, alphaScale, pose, buffers, camPos, camRight, camUp);
        }

        if (TaClientConfig.isDebrisEnabled()) {
            for (int i = 0; i < debris.size(); i++) {
                debris.get(i).render(partialTick, intensity, pose, buffers, camPos, camRight, camUp);
            }
        }

        // Strict two-pass flush: all dark translucent bases first, then all additive glow layers on top.
        TaRenderTypes.flushAll(buffers);

        poseStack.popPose();
    }

    private static void renderOne(ActiveVfx vfx, ClientLevel level, float pt, float scaleA, Matrix4f pose,
                                  MultiBufferSource buffers, Vec3 camPos, Vec3 camRight, Vec3 camUp) {
        float t = vfx.progress(pt);
        float elapsed = vfx.elapsedSeconds(pt);
        Vec3 p1 = resolveAnchor(vfx, level, pt, true);
        Vec3 p2 = resolveAnchor(vfx, level, pt, false);

        switch (vfx.type) {
            case MUSHA_AURA -> renderMushaAura(vfx, p1, t, elapsed, scaleA, pose, buffers, camPos);
            case MUSHA_DRAIN -> renderMushaDrain(vfx, p1, p2, t, scaleA, pose, buffers, camPos, camRight, camUp);
            case LIBERATOR_READY -> renderLiberatorReady(vfx, p1, t, elapsed, scaleA, pose, buffers, camRight, camUp);
            case LIBERATOR_BURST -> renderLiberatorBurst(vfx, p1, t, elapsed, scaleA, pose, buffers, camPos, camRight, camUp);
            case LIBERATOR_AURA -> renderLiberatorAura(vfx, p1, t, elapsed, scaleA, pose, buffers, camPos);
            case LIBERATOR_STRIKE -> renderLiberatorStrike(vfx, p1, t, scaleA, pose, buffers, camRight, camUp);
            case MYSTIC_ORBS -> renderMysticOrbs(vfx, p1, t, elapsed, scaleA, pose, buffers, camPos, camRight, camUp);
            case MYSTIC_VOLLEY -> renderMysticVolley(vfx, p1, p2, t, elapsed, scaleA, pose, buffers, camRight, camUp);
            case MYSTIC_ARROW_TRAIL -> renderMysticArrowTrail(vfx, level, pt, elapsed, scaleA, pose, buffers, camPos, camRight, camUp);
            case MYSTIC_IMPACT -> renderMysticImpact(vfx, p1, t, elapsed, scaleA, pose, buffers, camPos, camRight, camUp);
            case PHALANX_STANCE -> renderPhalanxStance(vfx, p1, t, elapsed, scaleA, pose, buffers, camPos);
            case PHALANX_BURST -> renderPhalanxBurst(vfx, p1, t, elapsed, scaleA, pose, buffers, camPos, camRight, camUp);
            case SWORDMASTER_SLASH -> renderSwordmasterSlash(vfx, p1, t, scaleA, pose, buffers, camRight, camUp);
            case REAPER_SWEEP -> renderReaperSweep(vfx, p1, t, scaleA, pose, buffers, camRight, camUp);
            case REAPER_DRAIN -> renderDrainBeam(vfx, p1, p2, t, scaleA, pose, buffers, camPos, camRight, camUp, 0.20f, Fx.DARK_VIOLET);
            case CHAIN_ARC -> renderChainArc(vfx, p1, p2, t, scaleA, pose, buffers, camPos, camRight, camUp);
            case CHAIN_SLOW_MARK -> renderChainSlowMark(vfx, p1, t, elapsed, scaleA, pose, buffers, camPos);
            case INCANTATION_HEAL -> renderIncantationHeal(vfx, p1, p2, t, elapsed, scaleA, pose, buffers, camPos, camRight, camUp);
            case GUARDIAN_BLOCK_WALL -> renderGuardianBlockWall(vfx, p1, p2, t, elapsed, scaleA, pose, buffers, camRight, camUp);
            case GUARDIAN_DOME -> renderGuardianDome(vfx, p1, t, elapsed, scaleA, pose, buffers);
        }
    }

    private static Vec3 resolveAnchor(ActiveVfx vfx, ClientLevel level, float pt, boolean primary) {
        if (primary && vfx.entityId >= 0) {
            Entity entity = level.getEntity(vfx.entityId);
            if (entity != null && entity.isAlive()) {
                double ex = Mth.lerp(pt, entity.xo, entity.getX());
                double ey = Mth.lerp(pt, entity.yo, entity.getY());
                double ez = Mth.lerp(pt, entity.zo, entity.getZ());
                return new Vec3(ex, ey, ez);
            }
        }
        return primary ? new Vec3(vfx.x1, vfx.y1, vfx.z1) : new Vec3(vfx.x2, vfx.y2, vfx.z2);
    }

    // ================================================================== 1. LIBERATOR (Platinum-Gold Radiance)

    private static void renderLiberatorReady(ActiveVfx vfx, Vec3 base, float t, float elapsed, float scaleA,
                                             Matrix4f pose, MultiBufferSource buffers, Vec3 camRight, Vec3 camUp) {
        float fade = VfxPrimitives.smoothEnvelope(t, 0.12f, 0.32f) * scaleA;
        float pulse = 0.92f + 0.10f * Mth.sin(elapsed * 6.5f);
        double bob = 0.06 * Mth.sin(elapsed * 4.2f);
        Vec3 markPos = new Vec3(base.x, base.y + 2.38 + bob, base.z);

        // Arknights signature skill-ready double diamond reticle pulsing overhead
        VfxPrimitives.drawBillboardQuad(buffers, TaRenderTypes.TEX_READY_DIAMOND, false, pose,
                markPos, camRight, camUp, 0.44f * pulse, 0.0f, Fx.OBSIDIAN, fade * 0.60f);
        VfxPrimitives.drawBillboardQuad(buffers, TaRenderTypes.TEX_READY_DIAMOND, true, pose,
                markPos, camRight, camUp, 0.42f * pulse, 0.0f, Fx.GOLD, fade * 0.95f);
        VfxPrimitives.drawAnamorphicFlare(buffers, pose, markPos, camRight, camUp,
                0.78f * pulse, 0.28f * pulse, 0.0f, Fx.WHITE_GOLD, fade * 0.65f);

        // Understated tactical golden ring at feet
        VfxPrimitives.drawHorizontalQuad(buffers, TaRenderTypes.TEX_TACTICAL_OUTER, true, pose,
                base.x, base.y + 0.05, base.z, 0.92f, elapsed * 1.1f, Fx.GOLD, fade * 0.45f);
    }

    private static void renderLiberatorBurst(ActiveVfx vfx, Vec3 base, float t, float elapsed, float scaleA,
                                             Matrix4f pose, MultiBufferSource buffers, Vec3 camPos,
                                             Vec3 camRight, Vec3 camUp) {
        float snap = VfxPrimitives.fastSnap(t);
        float alpha = VfxPrimitives.crispFade(t) * scaleA;
        float maxR = Math.max(2.9f, vfx.radius);

        // Pass 1: Obsidian-gold ground contrast disc + dark radiant shockwave shadow
        VfxPrimitives.drawHorizontalQuad(buffers, TaRenderTypes.TEX_TACTICAL_OUTER, false, pose,
                base.x, base.y + 0.06, base.z, maxR * (0.40f + 0.65f * snap),
                elapsed * 2.0f, Fx.OBSIDIAN, alpha * 0.72f);

        // Pass 2: Counter-rotating industrial Originium tactical rings + razor golden shockwave
        VfxPrimitives.drawHorizontalQuad(buffers, TaRenderTypes.TEX_TACTICAL_OUTER, true, pose,
                base.x, base.y + 0.08, base.z, maxR * (0.38f + 0.68f * snap),
                elapsed * 2.4f, Fx.GOLD, alpha * 0.95f);
        VfxPrimitives.drawHorizontalQuad(buffers, TaRenderTypes.TEX_TACTICAL_INNER, true, pose,
                base.x, base.y + 0.11, base.z, maxR * (0.28f + 0.56f * snap),
                -elapsed * 3.1f, Fx.WHITE_GOLD, alpha * 0.88f);
        VfxPrimitives.drawHorizontalQuad(buffers, TaRenderTypes.TEX_SHOCKWAVE_RING, true, pose,
                base.x, base.y + 0.14, base.z, maxR * (0.25f + 1.15f * snap),
                elapsed * 1.4f, Fx.WHITE_GOLD, alpha * 0.92f);

        // Twin sweeping ground-level golden blade waves radiating from the unsheathing burst
        double yawRad = Math.toRadians(vfx.yaw);
        Vec3 forward = new Vec3(-Math.sin(yawRad), 0.0, Math.cos(yawRad)).normalize();
        Vec3 right = new Vec3(Math.cos(yawRad), 0.0, Math.sin(yawRad)).normalize();
        Vec3 waveCenter = base.add(0.0, 0.95, 0.0);
        float outerR = maxR * (0.45f + 0.85f * snap);
        float innerR = outerR * 0.52f;
        float sweepAngle = -1.6f + 2.4f * snap;

        VfxPrimitives.drawArcRibbon(buffers, TaRenderTypes.TEX_SLASH_SHADOW, false, pose,
                waveCenter, forward, right, innerR * 0.92f, outerR * 1.04f,
                sweepAngle, 2.8f, 16, Fx.OBSIDIAN, Fx.DARK_GOLD, alpha * 0.80f);
        VfxPrimitives.drawArcRibbon(buffers, TaRenderTypes.TEX_BEAM_GLOW, true, pose,
                waveCenter, forward, right, innerR, outerR,
                sweepAngle, 2.8f, 16, Fx.GOLD, Fx.WHITE_GOLD, alpha * 0.98f);
        VfxPrimitives.drawArcRibbon(buffers, TaRenderTypes.TEX_BEAM_GLOW, true, pose,
                waveCenter.add(0.0, 0.04, 0.0), forward, right, outerR * 0.86f, outerR * 1.02f,
                sweepAngle + 0.15f, 2.65f, 16, Fx.WHITE_GOLD, 0xFFFFFF, alpha);

        // Crisp cinematic anamorphic unsheath flash
        float flash = VfxPrimitives.flashPulse(t, 0.45f) * scaleA;
        if (flash > 0.01f) {
            VfxPrimitives.drawAnamorphicFlare(buffers, pose, waveCenter, camRight, camUp,
                    maxR * 1.75f * (0.5f + 0.5f * snap), maxR * 0.48f, 0.0f, Fx.WHITE_GOLD, flash);
            VfxPrimitives.drawAnamorphicFlare(buffers, pose, waveCenter, camRight, camUp,
                    maxR * 0.55f, maxR * 1.15f, 0.0f, Fx.GOLD, flash * 0.85f);
        }
    }

    private static void renderLiberatorAura(ActiveVfx vfx, Vec3 base, float t, float elapsed, float scaleA,
                                            Matrix4f pose, MultiBufferSource buffers, Vec3 camPos) {
        float fade = VfxPrimitives.smoothEnvelope(t, 0.10f, 0.30f) * scaleA;
        float r = Math.max(0.95f, vfx.radius);

        // Compact counter-rotating tactical gold rings at feet
        VfxPrimitives.drawHorizontalQuad(buffers, TaRenderTypes.TEX_TACTICAL_OUTER, false, pose,
                base.x, base.y + 0.05, base.z, r * 1.18f, elapsed * 2.2f, Fx.OBSIDIAN, fade * 0.50f);
        VfxPrimitives.drawHorizontalQuad(buffers, TaRenderTypes.TEX_TACTICAL_OUTER, true, pose,
                base.x, base.y + 0.07, base.z, r * 1.15f, elapsed * 2.2f, Fx.GOLD, fade * 0.85f);
        VfxPrimitives.drawHorizontalQuad(buffers, TaRenderTypes.TEX_TACTICAL_INNER, true, pose,
                base.x, base.y + 0.09, base.z, r * 0.82f, -elapsed * 3.0f, Fx.WHITE_GOLD, fade * 0.65f);

        // Twin orbiting 3D golden Originium octahedra circling at waist level
        for (int i = 0; i < 2; i++) {
            double ang = elapsed * 3.2 + Math.PI * i;
            double ox = base.x + Math.cos(ang) * (r * 0.98);
            double oy = base.y + 1.05 + 0.14 * Math.sin(elapsed * 4.5 + i * 2.0);
            double oz = base.z + Math.sin(ang) * (r * 0.98);
            VfxPrimitives.drawOctahedron(buffers, pose, camPos, new Vec3(ox, oy, oz),
                    0.12f, 0.24f, elapsed * 4.0f + i, Fx.DARK_GOLD, Fx.WHITE_GOLD, fade * 0.92f);
        }
    }

    private static void renderLiberatorStrike(ActiveVfx vfx, Vec3 center, float t, float scaleA,
                                              Matrix4f pose, MultiBufferSource buffers, Vec3 camRight, Vec3 camUp) {
        float snap = VfxPrimitives.fastSnap(t);
        float alpha = VfxPrimitives.crispFade(t) * scaleA;
        float r = Math.max(2.2f, vfx.radius) * (0.68f + 0.42f * snap);
        double yawRad = Math.toRadians(vfx.yaw);
        Vec3 forward = new Vec3(-Math.sin(yawRad), 0.0, Math.cos(yawRad)).normalize();
        Vec3 flatRight = new Vec3(Math.cos(yawRad), 0.0, Math.sin(yawRad)).normalize();
        Vec3 up = new Vec3(0.0, 1.0, 0.0);
        Vec3 tiltedRight = flatRight.scale(Math.cos(Math.toRadians(11.0))).add(up.scale(Math.sin(Math.toRadians(11.0)))).normalize();

        // Huge horizontal platinum-gold radiant sword wave (dark gold-ink base + blazing white-gold blade edge)
        float sweep = -0.85f + 1.95f * snap;
        VfxPrimitives.drawOrientedQuad(buffers, TaRenderTypes.TEX_SLASH_SHADOW, false, pose,
                center, forward, tiltedRight, r * 1.06f, sweep, Fx.OBSIDIAN, alpha * 0.82f);
        VfxPrimitives.drawOrientedQuad(buffers, TaRenderTypes.TEX_SLASH_ARC, true, pose,
                center, forward, tiltedRight, r, sweep, Fx.GOLD, alpha * 0.96f);
        VfxPrimitives.drawOrientedQuad(buffers, TaRenderTypes.TEX_SLASH_ARC, true, pose,
                center.add(0.0, 0.03, 0.0), forward, tiltedRight, r * 0.92f, sweep + 0.06f, Fx.WHITE_GOLD, alpha);

        // Extra wide procedural sweeping outer blade arc for unmistakable Mlynar-style reach
        VfxPrimitives.drawArcRibbon(buffers, TaRenderTypes.TEX_BEAM_GLOW, true, pose,
                center, forward, tiltedRight, r * 0.74f, r * 1.08f,
                sweep - 1.15f, 2.35f, 14, Fx.GOLD, 0xFFFFFF, alpha * 0.85f);

        // Razor anamorphic horizontal hit-glint
        float flash = VfxPrimitives.flashPulse(t, 0.50f) * scaleA;
        if (flash > 0.01f) {
            VfxPrimitives.drawAnamorphicFlare(buffers, pose, center, camRight, camUp,
                    r * 1.45f, r * 0.34f, 0.0f, Fx.WHITE_GOLD, flash);
        }
    }

    // ================================================================== 2. SWORDMASTER (Chi Xiao Crimson & White-Gold Two-Hit Iai)

    private static void renderSwordmasterSlash(ActiveVfx vfx, Vec3 center, float t, float scaleA,
                                               Matrix4f pose, MultiBufferSource buffers, Vec3 camRight, Vec3 camUp) {
        float baseR = Math.max(1.7f, vfx.radius);
        double yawRad = Math.toRadians(vfx.yaw);
        Vec3 forward = new Vec3(-Math.sin(yawRad), 0.0, Math.cos(yawRad)).normalize();
        Vec3 flatRight = new Vec3(Math.cos(yawRad), 0.0, Math.sin(yawRad)).normalize();
        Vec3 up = new Vec3(0.0, 1.0, 0.0);

        Vec3 tilt1 = flatRight.scale(Math.cos(Math.toRadians(36.0))).add(up.scale(Math.sin(Math.toRadians(36.0)))).normalize();
        Vec3 tilt2 = flatRight.scale(Math.cos(Math.toRadians(-36.0))).add(up.scale(Math.sin(Math.toRadians(-36.0)))).normalize();

        // --- Strike 1 (t = 0.0 .. 0.78): Chi Xiao Crimson ink-backed diagonal cut
        float t1 = VfxPrimitives.clamp01(t / 0.78f);
        if (t < 0.80f) {
            float snap1 = VfxPrimitives.fastSnap(t1);
            float a1 = VfxPrimitives.crispFade(t1) * scaleA;
            float r1 = baseR * (0.76f + 0.36f * snap1);
            float sweep1 = -0.68f + 1.55f * snap1;

            VfxPrimitives.drawOrientedQuad(buffers, TaRenderTypes.TEX_SLASH_SHADOW, false, pose,
                    center, forward, tilt1, r1 * 1.08f, sweep1, Fx.CHI_XIAO_DARK, a1 * 0.88f);
            VfxPrimitives.drawOrientedQuad(buffers, TaRenderTypes.TEX_SLASH_ARC, true, pose,
                    center, forward, tilt1, r1, sweep1, Fx.CHI_XIAO_RED, a1);
            VfxPrimitives.drawOrientedQuad(buffers, TaRenderTypes.TEX_SLASH_ARC, true, pose,
                    center, forward, tilt1, r1 * 0.91f, sweep1 + 0.05f, Fx.WHITE_GOLD, a1 * 0.92f);

            float f1 = VfxPrimitives.flashPulse(t1, 0.42f) * scaleA;
            if (f1 > 0.01f) {
                VfxPrimitives.drawAnamorphicFlare(buffers, pose, center, camRight, camUp,
                        r1 * 1.45f, r1 * 0.26f, (float) Math.toRadians(28.0), Fx.WHITE_GOLD, f1);
            }
        }

        // --- Strike 2 (delayed by ~2-3 ticks, t = 0.22 .. 1.0): Counter-angle blinding white-gold & crimson cross-cut
        float t2 = VfxPrimitives.delayedProgress(t, 0.22f);
        if (t2 >= 0.0f) {
            float snap2 = VfxPrimitives.fastSnap(t2);
            float a2 = VfxPrimitives.crispFade(t2) * scaleA;
            float r2 = baseR * 1.08f * (0.76f + 0.38f * snap2);
            float sweep2 = 0.68f - 1.55f * snap2;

            VfxPrimitives.drawOrientedQuad(buffers, TaRenderTypes.TEX_SLASH_SHADOW, false, pose,
                    center, forward, tilt2, r2 * 1.08f, sweep2, Fx.OBSIDIAN, a2 * 0.90f);
            VfxPrimitives.drawOrientedQuad(buffers, TaRenderTypes.TEX_SLASH_ARC, true, pose,
                    center, forward, tilt2, r2, sweep2, Fx.CHI_XIAO_RED, a2 * 0.98f);
            VfxPrimitives.drawOrientedQuad(buffers, TaRenderTypes.TEX_SLASH_ARC, true, pose,
                    center, forward, tilt2, r2 * 0.93f, sweep2 - 0.05f, 0xFFFFFF, a2);

            float f2 = VfxPrimitives.flashPulse(t2, 0.48f) * scaleA;
            if (f2 > 0.01f) {
                VfxPrimitives.drawAnamorphicFlare(buffers, pose, center, camRight, camUp,
                        r2 * 1.70f, r2 * 0.30f, (float) Math.toRadians(-24.0), Fx.WHITE_GOLD, f2);
                VfxPrimitives.drawAnamorphicFlare(buffers, pose, center, camRight, camUp,
                        r2 * 1.10f, r2 * 0.18f, 0.0f, Fx.CHI_XIAO_RED, f2 * 0.90f);
            }
        }
    }

    // ================================================================== 3. PHALANX CASTER (Originium Crystal Array & Spires)

    private static void renderPhalanxStance(ActiveVfx vfx, Vec3 base, float t, float elapsed, float scaleA,
                                            Matrix4f pose, MultiBufferSource buffers, Vec3 camPos) {
        float fade = VfxPrimitives.smoothEnvelope(t, 0.12f, 0.32f) * scaleA;
        float r = Math.max(1.25f, vfx.radius);

        // Counter-rotating industrial tactical Originium rings beneath the crouching caster
        VfxPrimitives.drawHorizontalQuad(buffers, TaRenderTypes.TEX_TACTICAL_OUTER, false, pose,
                base.x, base.y + 0.04, base.z, r * 1.04f, elapsed * 1.4f, Fx.ARCANE_DEEP, fade * 0.62f);
        VfxPrimitives.drawHorizontalQuad(buffers, TaRenderTypes.TEX_TACTICAL_OUTER, true, pose,
                base.x, base.y + 0.06, base.z, r, elapsed * 1.4f, Fx.BLUE, fade * 0.92f);
        VfxPrimitives.drawHorizontalQuad(buffers, TaRenderTypes.TEX_TACTICAL_INNER, true, pose,
                base.x, base.y + 0.09, base.z, r * 0.78f, -elapsed * 2.1f, Fx.CYAN, fade * 0.85f);

        // 4 hovering 3D blue-cyan Originium crystal octahedra orbiting slowly as protective wards
        for (int i = 0; i < 4; i++) {
            double ang = elapsed * 1.85 + Math.PI * 0.5 * i;
            double ox = base.x + Math.cos(ang) * (r * 0.86);
            double oy = base.y + 0.88 + 0.12 * Math.sin(elapsed * 3.4 + i * 1.5);
            double oz = base.z + Math.sin(ang) * (r * 0.86);
            VfxPrimitives.drawOctahedron(buffers, pose, camPos, new Vec3(ox, oy, oz),
                    0.13f, 0.27f, elapsed * 2.6f + i, Fx.ARCANE_DEEP, Fx.CYAN, fade * 0.90f);
        }
    }

    private static void renderPhalanxBurst(ActiveVfx vfx, Vec3 base, float t, float elapsed, float scaleA,
                                           Matrix4f pose, MultiBufferSource buffers, Vec3 camPos,
                                           Vec3 camRight, Vec3 camUp) {
        float snap = VfxPrimitives.fastSnap(t);
        float alpha = VfxPrimitives.crispFade(t) * scaleA;
        float fullR = Math.max(1.8f, vfx.radius);

        // Pass 1: Deep blue ground contrast disc matching exact AOE radius
        VfxPrimitives.drawHorizontalQuad(buffers, TaRenderTypes.TEX_TACTICAL_OUTER, false, pose,
                base.x, base.y + 0.05, base.z, fullR * (0.55f + 0.48f * snap),
                elapsed * 1.9f, Fx.ARCANE_DEEP, alpha * 0.72f);

        // Pass 2: Expanding industrial Originium tactical array + sharp shockwave
        VfxPrimitives.drawHorizontalQuad(buffers, TaRenderTypes.TEX_TACTICAL_OUTER, true, pose,
                base.x, base.y + 0.08, base.z, fullR * (0.52f + 0.50f * snap),
                elapsed * 2.1f, Fx.BLUE, alpha * 0.96f);
        VfxPrimitives.drawHorizontalQuad(buffers, TaRenderTypes.TEX_TACTICAL_INNER, true, pose,
                base.x, base.y + 0.11, base.z, fullR * (0.40f + 0.52f * snap),
                -elapsed * 2.8f, Fx.CYAN, alpha * 0.92f);
        VfxPrimitives.drawHorizontalQuad(buffers, TaRenderTypes.TEX_SHOCKWAVE_RING, true, pose,
                base.x, base.y + 0.15, base.z, fullR * (0.20f + 0.92f * snap),
                elapsed * 1.4f, Fx.ICE_WHITE, alpha * 0.94f);

        // 7 sharp 3D Originium crystal spires erupting asymmetrically around the blast zone
        int spikeCount = 7;
        for (int i = 0; i < spikeCount; i++) {
            double ang = (Math.PI * 2.0 * i / spikeCount) + ((vfx.seed & 0xFF) * 0.025);
            float distFrac = (i % 2 == 0) ? 0.55f : 0.78f;
            double sx = base.x + Math.cos(ang) * fullR * distFrac * (0.45f + 0.55f * snap);
            double sz = base.z + Math.sin(ang) * fullR * distFrac * (0.45f + 0.55f * snap);
            Vec3 tiltDir = new Vec3(Math.cos(ang) * 0.28, 1.0, Math.sin(ang) * 0.28).normalize();
            float len = ((i % 2 == 0) ? 2.15f : 1.55f) * (0.20f + 0.85f * snap);
            float baseRad = ((i % 2 == 0) ? 0.26f : 0.20f) * (1.0f - t * 0.35f);
            VfxPrimitives.drawCrystalSpike(buffers, pose, camPos, new Vec3(sx, base.y + 0.04, sz),
                    tiltDir, len, baseRad, Fx.ARCANE_DEEP, (i % 2 == 0) ? Fx.CYAN : Fx.BLUE, alpha * 0.95f);
        }

        // Central towering sharp crystal core + impact flare
        VfxPrimitives.drawCrystalSpike(buffers, pose, camPos, base.add(0.0, 0.04, 0.0),
                new Vec3(0.0, 1.0, 0.0), 2.85f * (0.25f + 0.80f * snap), 0.34f * (1.0f - t * 0.35f),
                Fx.ARCANE_DEEP, Fx.ICE_WHITE, alpha);

        float flash = VfxPrimitives.flashPulse(t, 0.42f) * scaleA;
        if (flash > 0.01f) {
            VfxPrimitives.drawAnamorphicFlare(buffers, pose, base.add(0.0, 0.9, 0.0), camRight, camUp,
                    fullR * 1.15f, fullR * 0.35f, 0.0f, Fx.ICE_WHITE, flash);
        }
    }

    // ================================================================== 4. MYSTIC CASTER (3D Floating Octahedra & Aperture)

    private static void renderMysticOrbs(ActiveVfx vfx, Vec3 base, float t, float elapsed, float scaleA,
                                         Matrix4f pose, MultiBufferSource buffers, Vec3 camPos,
                                         Vec3 camRight, Vec3 camUp) {
        int stacks = Math.max(1, vfx.extraInt);
        float fade = VfxPrimitives.smoothEnvelope(t, 0.12f, 0.32f) * scaleA;
        double cy = base.y + 2.30;
        float orbitR = 0.78f;

        // Clean geometric orbital track overhead
        VfxPrimitives.drawHorizontalQuad(buffers, TaRenderTypes.TEX_TACTICAL_OUTER, true, pose,
                base.x, cy, base.z, orbitR * 1.08f, elapsed * 1.8f, Fx.BLUE, fade * 0.55f);

        // 1..3 faceted 3D cyan-blue Originium octahedra orbiting in formation
        for (int i = 0; i < stacks; i++) {
            double ang = elapsed * 3.1 + Math.PI * 2.0 * i / stacks;
            Vec3 orbPos = new Vec3(base.x + Math.cos(ang) * orbitR,
                    cy + Math.sin(elapsed * 4.2 + i * 1.7) * 0.08,
                    base.z + Math.sin(ang) * orbitR);
            VfxPrimitives.drawOctahedron(buffers, pose, camPos, orbPos,
                    0.13f, 0.25f, elapsed * 4.2f + i, Fx.ARCANE_DEEP, Fx.CYAN, fade * 0.96f);
            VfxPrimitives.drawAnamorphicFlare(buffers, pose, orbPos, camRight, camUp,
                    0.46f, 0.18f, 0.0f, Fx.ICE_WHITE, fade * 0.65f);
        }
    }

    private static void renderMysticVolley(ActiveVfx vfx, Vec3 center, Vec3 lookDir, float t, float elapsed, float scaleA,
                                           Matrix4f pose, MultiBufferSource buffers, Vec3 camRight, Vec3 camUp) {
        float snap = VfxPrimitives.fastSnap(t);
        float alpha = VfxPrimitives.crispFade(t) * scaleA;
        Vec3 look = lookDir.lengthSqr() > 1.0e-6 ? lookDir.normalize() : new Vec3(0.0, 0.0, 1.0);
        Vec3 right = VfxPrimitives.perpendicular(look);
        Vec3 up = right.cross(look).normalize();
        float r = Math.max(1.1f, vfx.radius) * (0.50f + 0.62f * snap);

        // Vertical dual-layer Originium rhombus aperture facing aim
        VfxPrimitives.drawOrientedQuad(buffers, TaRenderTypes.TEX_TACTICAL_INNER, false, pose,
                center, right, up, r * 0.98f, elapsed * 2.8f, Fx.ARCANE_DEEP, alpha * 0.68f);
        VfxPrimitives.drawOrientedQuad(buffers, TaRenderTypes.TEX_TACTICAL_OUTER, true, pose,
                center, right, up, r, elapsed * 3.0f, Fx.BLUE, alpha * 0.95f);
        VfxPrimitives.drawOrientedQuad(buffers, TaRenderTypes.TEX_TACTICAL_INNER, true, pose,
                center.add(look.scale(0.18 * snap)), right, up, r * 0.78f, -elapsed * 3.6f, Fx.CYAN, alpha);
        VfxPrimitives.drawOrientedQuad(buffers, TaRenderTypes.TEX_SHOCKWAVE_RING, true, pose,
                center.add(look.scale(0.36 * snap)), right, up, r * (0.55f + 0.65f * snap),
                elapsed * 2.0f, Fx.ICE_WHITE, alpha * 0.80f);

        float flash = VfxPrimitives.flashPulse(t, 0.45f) * scaleA;
        if (flash > 0.01f) {
            VfxPrimitives.drawAnamorphicFlare(buffers, pose, center, camRight, camUp,
                    r * 1.45f, r * 0.32f, 0.0f, Fx.ICE_WHITE, flash);
        }
    }

    private static void renderMysticArrowTrail(ActiveVfx vfx, ClientLevel level, float pt, float elapsed, float scaleA,
                                               Matrix4f pose, MultiBufferSource buffers, Vec3 camPos,
                                               Vec3 camRight, Vec3 camUp) {
        if (vfx.trail == null) {
            return;
        }
        Entity entity = vfx.entityId >= 0 ? level.getEntity(vfx.entityId) : null;
        boolean flying = entity != null && entity.isAlive() && !entity.isRemoved()
                && !entity.onGround() && entity.getDeltaMovement().lengthSqr() > 0.002;

        Vec3 liveHead = null;
        Vec3 flightDir = null;
        float alpha = 1.0f;

        if (flying) {
            vfx.everAttached = true;
            liveHead = new Vec3(
                    Mth.lerp(pt, entity.xo, entity.getX()),
                    Mth.lerp(pt, entity.yo, entity.getY()),
                    Mth.lerp(pt, entity.zo, entity.getZ()));
            flightDir = entity.getDeltaMovement().normalize();
            recordTrailPoint(vfx.trail, liveHead, 16);
        } else if (!vfx.everAttached && vfx.ageTicks < 3) {
            Vec3 initVel = new Vec3(vfx.x2, vfx.y2, vfx.z2);
            liveHead = new Vec3(vfx.x1, vfx.y1, vfx.z1).add(initVel.scale(vfx.ageTicks + pt));
            if (initVel.lengthSqr() > 1.0e-5) {
                flightDir = initVel.normalize();
            }
            recordTrailPoint(vfx.trail, liveHead, 16);
        } else {
            if (vfx.detachedAge < 0) {
                vfx.detachedAge = vfx.ageTicks;
                if (entity != null) {
                    recordTrailPoint(vfx.trail, entity.position(), 16);
                }
            }
            alpha = Math.max(0.0f, 1.0f - (vfx.ageTicks + pt - vfx.detachedAge) / 7.0f);
        }

        alpha *= scaleA;
        if (alpha <= 0.01f) {
            return;
        }

        float baseW = Math.max(0.15f, vfx.radius);
        int count = vfx.trail.size();
        // Dual-pass dark-blue shadow underlay + blazing cyan/white razor core ribbon
        if (count >= 2) {
            for (int i = 0; i < count - 1; i++) {
                Vec3 a = vfx.trail.get(i);
                Vec3 b = vfx.trail.get(i + 1);
                float frac = (float) (i + 1) / (count - 1);
                float segAlpha = alpha * (0.18f + 0.82f * frac);
                float wOuter = baseW * (0.20f + 0.80f * frac);
                VfxPrimitives.drawBeamRibbon(buffers, false, pose, camPos, a, b, wOuter * 1.15f,
                        Fx.ARCANE_DEEP, Fx.ARCANE_DEEP, segAlpha * 0.55f);
                VfxPrimitives.drawBeamRibbon(buffers, true, pose, camPos, a, b, wOuter * 0.90f,
                        Fx.BLUE, Fx.CYAN, segAlpha * 0.88f);
                VfxPrimitives.drawBeamRibbon(buffers, true, pose, camPos, a, b, wOuter * 0.34f,
                        Fx.CYAN, 0xFFFFFF, segAlpha);
            }
        }
        if (liveHead != null && count >= 1) {
            Vec3 tail = vfx.trail.get(count - 1);
            if (liveHead.distanceToSqr(tail) > 1.0e-4) {
                VfxPrimitives.drawBeamRibbon(buffers, false, pose, camPos, tail, liveHead, baseW * 1.15f,
                        Fx.ARCANE_DEEP, Fx.ARCANE_DEEP, alpha * 0.55f);
                VfxPrimitives.drawBeamRibbon(buffers, true, pose, camPos, tail, liveHead, baseW * 0.90f,
                        Fx.BLUE, Fx.CYAN, alpha * 0.88f);
                VfxPrimitives.drawBeamRibbon(buffers, true, pose, camPos, tail, liveHead, baseW * 0.34f,
                        Fx.CYAN, 0xFFFFFF, alpha);
            }
        }

        if (liveHead != null) {
            float flareSize = vfx.extraInt > 0 ? 0.55f : 0.44f;
            VfxPrimitives.drawBillboardQuad(buffers, TaRenderTypes.TEX_RHOMBUS_CRYSTAL, true, pose,
                    liveHead, camRight, camUp, flareSize * 0.65f, elapsed * 6.0f, Fx.ICE_WHITE, alpha);
            VfxPrimitives.drawAnamorphicFlare(buffers, pose, liveHead, camRight, camUp,
                    flareSize * 1.4f, flareSize * 0.42f, 0.0f, Fx.CYAN, alpha * 0.90f);
            if (flightDir != null) {
                Vec3 right = VfxPrimitives.perpendicular(flightDir);
                Vec3 up = right.cross(flightDir).normalize();
                VfxPrimitives.drawOrientedQuad(buffers, TaRenderTypes.TEX_TACTICAL_INNER, true, pose,
                        liveHead.subtract(flightDir.scale(0.18)), right, up, 0.36f,
                        elapsed * 8.0f, Fx.CYAN, alpha * 0.82f);
            }
        }
    }

    private static void recordTrailPoint(List<Vec3> trail, Vec3 point, int maxPoints) {
        if (trail.isEmpty() || point.distanceToSqr(trail.get(trail.size() - 1)) > 0.025) {
            trail.add(point);
            while (trail.size() > maxPoints) {
                trail.remove(0);
            }
        }
    }

    private static void renderMysticImpact(ActiveVfx vfx, Vec3 pos, float t, float elapsed, float scaleA,
                                           Matrix4f pose, MultiBufferSource buffers, Vec3 camPos,
                                           Vec3 camRight, Vec3 camUp) {
        float snap = VfxPrimitives.fastSnap(t);
        float alpha = VfxPrimitives.crispFade(t) * scaleA;
        boolean entityHit = vfx.extraInt > 0;
        float baseR = Math.max(entityHit ? 1.05f : 0.65f, vfx.radius);

        if (entityHit) {
            VfxPrimitives.drawBillboardQuad(buffers, TaRenderTypes.TEX_TACTICAL_INNER, false, pose, pos,
                    camRight, camUp, baseR * (0.40f + 0.65f * snap), elapsed * 4.0f, Fx.ARCANE_DEEP, alpha * 0.72f);
            VfxPrimitives.drawBillboardQuad(buffers, TaRenderTypes.TEX_TACTICAL_INNER, true, pose, pos,
                    camRight, camUp, baseR * (0.40f + 0.65f * snap), elapsed * 4.5f, Fx.CYAN, alpha * 0.95f);
            VfxPrimitives.drawBillboardQuad(buffers, TaRenderTypes.TEX_SHOCKWAVE_RING, true, pose, pos,
                    camRight, camUp, baseR * (0.30f + 1.05f * snap), -elapsed * 3.5f, Fx.BLUE, alpha * 0.90f);
            VfxPrimitives.drawAnamorphicFlare(buffers, pose, pos, camRight, camUp,
                    baseR * (1.1f + 0.6f * snap), baseR * 0.34f, 0.0f, Fx.ICE_WHITE, alpha);

            float shardLen = baseR * (0.35f + 0.85f * snap);
            for (int i = 0; i < 4; i++) {
                double ang = Math.PI * 0.5 * i + Math.PI * 0.25 + (vfx.seed & 0xFF) * 0.02;
                Vec3 dir = camRight.scale(Math.cos(ang)).add(camUp.scale(Math.sin(ang)));
                VfxPrimitives.drawBeamRibbon(buffers, true, pose, camPos,
                        pos.add(dir.scale(shardLen * 0.18)), pos.add(dir.scale(shardLen)),
                        0.10f * (1.0f - t * 0.5f), 0xFFFFFF, Fx.CYAN, alpha * 0.92f);
            }
        } else {
            VfxPrimitives.drawBillboardQuad(buffers, TaRenderTypes.TEX_SHOCKWAVE_RING, true, pose, pos,
                    camRight, camUp, baseR * (0.40f + 0.85f * snap), -elapsed * 3.0f, Fx.BLUE, alpha * 0.85f);
            VfxPrimitives.drawBillboardQuad(buffers, TaRenderTypes.TEX_TACTICAL_INNER, true, pose, pos,
                    camRight, camUp, baseR * (0.38f + 0.55f * snap), elapsed * 3.2f, Fx.CYAN, alpha * 0.78f);
            VfxPrimitives.drawAnamorphicFlare(buffers, pose, pos, camRight, camUp,
                    baseR * 1.0f, baseR * 0.28f, 0.0f, Fx.ICE_WHITE, alpha * 0.9f);
        }
    }

    // ================================================================== 5. MUSHA / SOLOBLADE (Dark Ink & Crimson Berserk)

    private static void renderMushaAura(ActiveVfx vfx, Vec3 base, float t, float elapsed, float scaleA,
                                        Matrix4f pose, MultiBufferSource buffers, Vec3 camPos) {
        float fade = VfxPrimitives.smoothEnvelope(t, 0.14f, 0.34f) * scaleA;
        boolean maxed = vfx.extraInt >= 2;
        float r = Math.max(0.70f, vfx.radius);
        float height = maxed ? 2.05f : 1.75f;
        float spin = elapsed * (maxed ? 5.6f : 3.8f);

        // Pass 1: Obsidian dark-ink tactical ring + rising shadow flame spiral
        VfxPrimitives.drawHorizontalQuad(buffers, TaRenderTypes.TEX_TACTICAL_OUTER, false, pose,
                base.x, base.y + 0.04, base.z, r * (maxed ? 1.28f : 1.02f),
                elapsed * 2.0f, Fx.OBSIDIAN, fade * (maxed ? 0.75f : 0.45f));
        VfxPrimitives.drawSpiralRibbon(buffers, false, pose, camPos, base.x, base.y + 0.08, base.z,
                r * 0.88f, height, 1.35f, spin, 0.22f, Fx.OBSIDIAN, Fx.DARK_RED, fade * (maxed ? 0.78f : 0.48f));

        // Pass 2: Blazing crimson ground pulse + razor-sharp rising scarlet aura ribbons
        VfxPrimitives.drawHorizontalQuad(buffers, TaRenderTypes.TEX_SHOCKWAVE_RING, true, pose,
                base.x, base.y + 0.07, base.z, r * (maxed ? 1.24f : 0.96f),
                -elapsed * 2.6f, Fx.CRIMSON, fade * (maxed ? 0.90f : 0.55f));
        VfxPrimitives.drawSpiralRibbon(buffers, true, pose, camPos, base.x, base.y + 0.08, base.z,
                r * 0.84f, height, 1.35f, spin + 0.12f, 0.12f, Fx.CRIMSON, Fx.EMBER_RED, fade * (maxed ? 0.95f : 0.62f));
        if (maxed) {
            VfxPrimitives.drawSpiralRibbon(buffers, false, pose, camPos, base.x, base.y + 0.08, base.z,
                    r * 0.92f, height, 1.35f, spin + (float) Math.PI, 0.20f, Fx.OBSIDIAN, Fx.DARK_RED, fade * 0.72f);
            VfxPrimitives.drawSpiralRibbon(buffers, true, pose, camPos, base.x, base.y + 0.08, base.z,
                    r * 0.90f, height, 1.35f, spin + (float) Math.PI + 0.12f, 0.11f, Fx.EMBER_RED, Fx.WHITE_GOLD, fade * 0.85f);
        }
    }

    private static void renderMushaDrain(ActiveVfx vfx, Vec3 from, Vec3 to, float t, float scaleA,
                                         Matrix4f pose, MultiBufferSource buffers, Vec3 camPos,
                                         Vec3 camRight, Vec3 camUp) {
        float snap = VfxPrimitives.fastSnap(t);
        float alpha = VfxPrimitives.crispFade(t) * scaleA;

        // Crisp dark-crimson quick diagonal slash at the struck victim
        float slashR = 1.05f * (0.70f + 0.40f * snap);
        float rot = (float) Math.toRadians(32.0) + snap * 0.85f;
        VfxPrimitives.drawBillboardQuad(buffers, TaRenderTypes.TEX_SLASH_SHADOW, false, pose,
                from, camRight, camUp, slashR * 1.08f, rot, Fx.OBSIDIAN, alpha * 0.75f);
        VfxPrimitives.drawBillboardQuad(buffers, TaRenderTypes.TEX_SLASH_ARC, true, pose,
                from, camRight, camUp, slashR, rot, Fx.CRIMSON, alpha * 0.92f);

        // Fast dual-pass crimson blood-silk whipping back to the Soloblade
        renderDrainBeam(vfx, from, to, t, scaleA, pose, buffers, camPos, camRight, camUp, 0.19f, Fx.OBSIDIAN);
    }

    // ================================================================== 6. REAPER (Obsidian-Crimson Giant Scythe Fan)

    private static void renderReaperSweep(ActiveVfx vfx, Vec3 center, float t, float scaleA,
                                          Matrix4f pose, MultiBufferSource buffers, Vec3 camRight, Vec3 camUp) {
        float snap = VfxPrimitives.fastSnap(t);
        float alpha = VfxPrimitives.crispFade(t) * scaleA;
        float r = Math.max(2.35f, vfx.radius) * (0.62f + 0.44f * snap);
        double yawRad = Math.toRadians(vfx.yaw);
        Vec3 forward = new Vec3(-Math.sin(yawRad), 0.0, Math.cos(yawRad)).normalize();
        Vec3 flatRight = new Vec3(Math.cos(yawRad), 0.0, Math.sin(yawRad)).normalize();
        Vec3 up = new Vec3(0.0, 1.0, 0.0);
        Vec3 tiltedRight = flatRight.scale(Math.cos(Math.toRadians(13.0))).add(up.scale(Math.sin(Math.toRadians(13.0)))).normalize();

        float sweep = -0.95f + 2.25f * snap;

        // Pass 1: Heavy obsidian-violet ink scythe body
        VfxPrimitives.drawOrientedQuad(buffers, TaRenderTypes.TEX_SLASH_SHADOW, false, pose,
                center, forward, tiltedRight, r * 1.08f, sweep, Fx.OBSIDIAN, alpha * 0.88f);
        VfxPrimitives.drawArcRibbon(buffers, TaRenderTypes.TEX_SLASH_SHADOW, false, pose,
                center, forward, tiltedRight, r * 0.42f, r * 1.06f,
                sweep - 1.35f, 2.75f, 16, Fx.OBSIDIAN, Fx.DARK_VIOLET, alpha * 0.78f);

        // Pass 2: Blazing crimson razor scythe outer edge + violet inner echo + crisp ground ring
        VfxPrimitives.drawOrientedQuad(buffers, TaRenderTypes.TEX_SLASH_ARC, true, pose,
                center, forward, tiltedRight, r, sweep, Fx.CRIMSON, alpha);
        VfxPrimitives.drawOrientedQuad(buffers, TaRenderTypes.TEX_SLASH_ARC, true, pose,
                center.add(0.0, 0.06, 0.0), forward, tiltedRight, r * 0.86f, sweep - 0.18f, Fx.VIOLET, alpha * 0.75f);
        VfxPrimitives.drawArcRibbon(buffers, TaRenderTypes.TEX_BEAM_GLOW, true, pose,
                center, forward, tiltedRight, r * 0.82f, r * 1.04f,
                sweep - 1.25f, 2.65f, 16, Fx.CRIMSON, Fx.EMBER_RED, alpha * 0.92f);

        VfxPrimitives.drawHorizontalQuad(buffers, TaRenderTypes.TEX_SHOCKWAVE_RING, true, pose,
                center.x, center.y - 0.45, center.z, r * (0.45f + 0.62f * snap), sweep * 0.4f, Fx.CRIMSON, alpha * 0.82f);

        float flash = VfxPrimitives.flashPulse(t, 0.40f) * scaleA;
        if (flash > 0.01f) {
            VfxPrimitives.drawAnamorphicFlare(buffers, pose, center, camRight, camUp,
                    r * 1.15f, r * 0.25f, 0.0f, Fx.EMBER_RED, flash * 0.90f);
        }
    }

    private static void renderDrainBeam(ActiveVfx vfx, Vec3 from, Vec3 to, float t, float scaleA,
                                        Matrix4f pose, MultiBufferSource buffers, Vec3 camPos,
                                        Vec3 camRight, Vec3 camUp, float width, int darkBaseRgb) {
        float alpha = VfxPrimitives.crispFade(t) * scaleA;
        Vec3 mid = from.add(to).scale(0.5).add(0.0, 0.48, 0.0);
        int segs = 10;
        Vec3 prev = from;
        for (int i = 1; i <= segs; i++) {
            float s = (float) i / segs;
            Vec3 next = VfxPrimitives.quadBezier(from, mid, to, s);
            float w = width * (0.45f + 0.55f * Mth.sin(s * (float) Math.PI));
            VfxPrimitives.drawBeamRibbon(buffers, false, pose, camPos, prev, next, w * 1.25f,
                    darkBaseRgb, darkBaseRgb, alpha * 0.62f);
            VfxPrimitives.drawBeamRibbon(buffers, true, pose, camPos, prev, next, w * 0.78f,
                    vfx.colorA, vfx.colorB, alpha * 0.96f);
            prev = next;
        }
        // Fast Originium rhombus soul packet zipping to the healer
        Vec3 orb = VfxPrimitives.quadBezier(from, mid, to, Math.min(1.0f, t * 1.35f));
        VfxPrimitives.drawBillboardQuad(buffers, TaRenderTypes.TEX_RHOMBUS_CRYSTAL, false, pose,
                orb, camRight, camUp, 0.34f, t * 5.0f, darkBaseRgb, alpha * 0.75f);
        VfxPrimitives.drawBillboardQuad(buffers, TaRenderTypes.TEX_RHOMBUS_CRYSTAL, true, pose,
                orb, camRight, camUp, 0.30f, t * 5.0f, vfx.colorA, alpha);
    }

    // ================================================================== 7. CHAIN CASTER (High-Voltage Forked Arc + Stasis)

    private static void renderChainArc(ActiveVfx vfx, Vec3 from, Vec3 to, float t, float scaleA,
                                       Matrix4f pose, MultiBufferSource buffers, Vec3 camPos,
                                       Vec3 camRight, Vec3 camUp) {
        float snap = VfxPrimitives.fastSnap(t);
        float alpha = VfxPrimitives.crispFade(t) * scaleA;
        Vec3 diff = to.subtract(from);
        double dist = diff.length();
        if (dist < 1.0e-4) {
            return;
        }
        Vec3 dir = diff.scale(1.0 / dist);
        Vec3 right = VfxPrimitives.perpendicular(dir);
        Vec3 up = right.cross(dir).normalize();

        // Crackle seed shifts every 2 ticks for crisp dancing lightning
        long crackleStep = vfx.ageTicks / 2;
        Random rng = new Random(vfx.seed ^ (crackleStep * 0x517CC1B727220A95L));
        int segments = Math.max(5, Math.min(14, (int) Math.ceil(dist * 1.7)));
        double maxOffset = Math.min(0.72, Math.max(0.22, dist * 0.10));

        Vec3 prev = from;
        for (int s = 1; s <= segments; s++) {
            double frac = (double) s / segments;
            Vec3 next = from.add(diff.scale(frac));
            if (s < segments) {
                double offR = (rng.nextDouble() * 2.0 - 1.0) * maxOffset;
                double offU = (rng.nextDouble() * 2.0 - 1.0) * maxOffset;
                next = next.add(right.scale(offR)).add(up.scale(offU));
            }
            float wScale = 1.0f - t * 0.35f;
            // 3-layer high-voltage lightning: dark-violet base + violet-cyan glow + razor white core
            VfxPrimitives.drawBeamRibbon(buffers, false, pose, camPos, prev, next, 0.40f * wScale,
                    Fx.DARK_VIOLET, Fx.OBSIDIAN, alpha * 0.68f);
            VfxPrimitives.drawBeamRibbon(buffers, true, pose, camPos, prev, next, 0.30f * wScale,
                    Fx.VIOLET, Fx.CYAN, alpha * 0.90f);
            VfxPrimitives.drawBeamRibbon(buffers, true, pose, camPos, prev, next, 0.11f * wScale,
                    0xFFFFFF, Fx.ICE_WHITE, alpha);

            // 1..2 sharp forked branch bolts shooting off mid-chain segments
            if (s == segments / 3 || s == (segments * 2) / 3) {
                Vec3 branchDir = dir.scale(0.55)
                        .add(right.scale((rng.nextDouble() * 2.0 - 1.0) * 0.85))
                        .add(up.scale((rng.nextDouble() * 2.0 - 1.0) * 0.75))
                        .normalize();
                double bLen = Math.min(1.6, Math.max(0.7, dist * 0.24));
                Vec3 bMid = next.add(branchDir.scale(bLen * 0.5))
                        .add(right.scale((rng.nextDouble() - 0.5) * 0.35));
                Vec3 bEnd = next.add(branchDir.scale(bLen));
                VfxPrimitives.drawBeamRibbon(buffers, false, pose, camPos, next, bMid, 0.16f * wScale,
                        Fx.DARK_VIOLET, Fx.DARK_VIOLET, alpha * 0.55f);
                VfxPrimitives.drawBeamRibbon(buffers, true, pose, camPos, next, bMid, 0.11f * wScale,
                        Fx.CYAN, Fx.VIOLET, alpha * 0.85f);
                VfxPrimitives.drawBeamRibbon(buffers, true, pose, camPos, bMid, bEnd, 0.06f * wScale,
                        Fx.VIOLET, 0xFFFFFF, alpha * 0.75f);
            }
            prev = next;
        }

        // Rotating 3D violet Originium relay node + crisp shockwave + anamorphic spark at target
        VfxPrimitives.drawOctahedron(buffers, pose, camPos, to, 0.18f * (1.0f - t * 0.3f),
                0.34f * (1.0f - t * 0.3f), t * 7.0f, Fx.DARK_VIOLET, Fx.CYAN, alpha * 0.92f);
        VfxPrimitives.drawHorizontalQuad(buffers, TaRenderTypes.TEX_SHOCKWAVE_RING, true, pose,
                to.x, to.y - 0.50, to.z, 0.50f + 1.15f * snap, t * 4.0f, Fx.VIOLET, alpha * 0.90f);
        VfxPrimitives.drawAnamorphicFlare(buffers, pose, to, camRight, camUp,
                1.65f * (1.0f - t * 0.35f), 0.42f * (1.0f - t * 0.35f), t * 2.0f, Fx.CYAN, alpha);
    }

    private static void renderChainSlowMark(ActiveVfx vfx, Vec3 base, float t, float elapsed, float scaleA,
                                            Matrix4f pose, MultiBufferSource buffers, Vec3 camPos) {
        float fade = VfxPrimitives.smoothEnvelope(t, 0.12f, 0.35f) * scaleA;
        float r = Math.max(0.72f, vfx.radius);
        double midY = base.y + 0.95;

        // Rotating purple-cyan stasis diamond reticle encircling the slowed enemy
        VfxPrimitives.drawHorizontalQuad(buffers, TaRenderTypes.TEX_READY_DIAMOND, false, pose,
                base.x, midY, base.z, r * 1.06f, elapsed * 2.8f, Fx.DARK_VIOLET, fade * 0.55f);
        VfxPrimitives.drawHorizontalQuad(buffers, TaRenderTypes.TEX_READY_DIAMOND, true, pose,
                base.x, midY, base.z, r, elapsed * 2.8f, Fx.VIOLET, fade * 0.92f);
        VfxPrimitives.drawHorizontalQuad(buffers, TaRenderTypes.TEX_TACTICAL_INNER, true, pose,
                base.x, base.y + 0.08, base.z, r * 0.95f, -elapsed * 2.2f, Fx.CYAN, fade * 0.72f);

        // Twin tiny orbiting stasis octahedra
        for (int i = 0; i < 2; i++) {
            double ang = elapsed * 4.5 + Math.PI * i;
            Vec3 p = new Vec3(base.x + Math.cos(ang) * r, midY, base.z + Math.sin(ang) * r);
            VfxPrimitives.drawOctahedron(buffers, pose, camPos, p, 0.09f, 0.18f,
                    -elapsed * 5.0f, Fx.DARK_VIOLET, Fx.CYAN, fade * 0.88f);
        }
    }

    // ================================================================== 8. INCANTATION MEDIC (Emerald Helix + Arknights '+' Crosses)

    private static void renderIncantationHeal(ActiveVfx vfx, Vec3 from, Vec3 to, float t, float elapsed, float scaleA,
                                              Matrix4f pose, MultiBufferSource buffers, Vec3 camPos,
                                              Vec3 camRight, Vec3 camUp) {
        float snap = VfxPrimitives.fastSnap(t);
        float alpha = VfxPrimitives.crispFade(t) * scaleA;
        Vec3 diff = to.subtract(from);
        double dist = diff.length();

        // Double-helix emerald-gold healing tether from struck enemy to healed ally
        if (dist > 1.0e-4) {
            Vec3 dir = diff.scale(1.0 / dist);
            Vec3 right = VfxPrimitives.perpendicular(dir);
            Vec3 up = right.cross(dir).normalize();
            int segs = Math.max(14, Math.min(30, (int) Math.ceil(dist * 3.2)));
            double turns = Math.max(1.5, dist * 0.42);
            Vec3 prevA = from;
            Vec3 prevB = from;
            for (int i = 1; i <= segs; i++) {
                double frac = (double) i / segs;
                double env = Math.sin(Math.PI * frac);
                double ang = Math.PI * 2.0 * turns * frac - elapsed * 6.5;
                double rad = 0.25 * env;
                Vec3 base = from.add(diff.scale(frac));
                Vec3 off = right.scale(Math.cos(ang) * rad).add(up.scale(Math.sin(ang) * rad));
                Vec3 nextA = base.add(off);
                Vec3 nextB = base.subtract(off);

                VfxPrimitives.drawBeamRibbon(buffers, false, pose, camPos, prevA, nextA, 0.16f,
                        0x0D3B26, 0x0D3B26, alpha * 0.45f);
                VfxPrimitives.drawBeamRibbon(buffers, true, pose, camPos, prevA, nextA, 0.12f,
                        Fx.HEAL_MINT, Fx.GOLD, alpha * 0.96f);
                VfxPrimitives.drawBeamRibbon(buffers, true, pose, camPos, prevB, nextB, 0.10f,
                        Fx.GOLD, 0xE8FFF0, alpha * 0.90f);
                prevA = nextA;
                prevB = nextB;
            }
        }

        // Clean Arknights medical ground scan ring + rising crisp '+' emblem (NO medieval hexagram, NO heavy pillar)
        double footY = to.y - 1.3;
        VfxPrimitives.drawHorizontalQuad(buffers, TaRenderTypes.TEX_TACTICAL_OUTER, false, pose,
                to.x, footY + 0.08, to.z, 1.05f * (0.65f + 0.40f * snap), elapsed * 1.8f, 0x0B301E, alpha * 0.50f);
        VfxPrimitives.drawHorizontalQuad(buffers, TaRenderTypes.TEX_TACTICAL_OUTER, true, pose,
                to.x, footY + 0.11, to.z, 1.02f * (0.65f + 0.40f * snap), elapsed * 1.8f, Fx.HEAL_MINT, alpha * 0.92f);
        VfxPrimitives.drawHorizontalQuad(buffers, TaRenderTypes.TEX_TACTICAL_INNER, true, pose,
                to.x, footY + 0.14, to.z, 0.78f * (0.70f + 0.35f * snap), -elapsed * 2.2f, Fx.GOLD, alpha * 0.78f);

        // Rising crisp emerald '+' hero cross above healed ally
        Vec3 crossPos = to.add(0.0, 0.25 + 0.65 * snap, 0.0);
        float crossSize = 0.42f * (0.75f + 0.35f * snap);
        VfxPrimitives.drawBillboardQuad(buffers, TaRenderTypes.TEX_HEAL_CROSS, false, pose,
                crossPos, camRight, camUp, crossSize * 1.12f, 0.0f, 0x0B3822, alpha * 0.60f);
        VfxPrimitives.drawBillboardQuad(buffers, TaRenderTypes.TEX_HEAL_CROSS, true, pose,
                crossPos, camRight, camUp, crossSize, 0.0f, Fx.HEAL_MINT, alpha);
        VfxPrimitives.drawAnamorphicFlare(buffers, pose, crossPos, camRight, camUp,
                0.95f * (0.6f + 0.4f * snap), 0.26f, 0.0f, Fx.GOLD, alpha * 0.75f);
    }

    // ================================================================== 9. GUARDIAN (Tactical Hex Shield Wall & Orbiting Panels)

    private static void renderGuardianBlockWall(ActiveVfx vfx, Vec3 center, Vec3 lookDir, float t, float elapsed,
                                                float scaleA, Matrix4f pose, MultiBufferSource buffers,
                                                Vec3 camRight, Vec3 camUp) {
        float snap = VfxPrimitives.fastSnap(t);
        float alpha = VfxPrimitives.crispFade(t) * scaleA;
        Vec3 look = lookDir.lengthSqr() > 1.0e-6 ? lookDir.normalize() : new Vec3(0.0, 0.0, 1.0);
        Vec3 right = VfxPrimitives.perpendicular(look);
        Vec3 up = right.cross(look).normalize();

        // Front-facing hard-edged hexagonal barrier wall directly in front of the shield
        float wallR = 1.25f * (0.55f + 0.55f * snap);
        VfxPrimitives.drawOrientedQuad(buffers, TaRenderTypes.TEX_SHIELD_HEX, false, pose,
                center, right, up, wallR * 1.02f, 0.0f, Fx.DARK_GOLD, alpha * 0.60f);
        VfxPrimitives.drawOrientedQuad(buffers, TaRenderTypes.TEX_SHIELD_HEX, true, pose,
                center, right, up, wallR, 0.0f, Fx.GOLD, alpha * 0.92f);
        VfxPrimitives.drawOrientedQuad(buffers, TaRenderTypes.TEX_TACTICAL_OUTER, true, pose,
                center.add(look.scale(0.08)), right, up, wallR * 1.06f, elapsed * 2.4f, Fx.CYAN, alpha * 0.90f);
        VfxPrimitives.drawOrientedQuad(buffers, TaRenderTypes.TEX_SHOCKWAVE_RING, true, pose,
                center.add(look.scale(0.16 * snap)), right, up, wallR * (0.45f + 0.85f * snap),
                0.0f, Fx.WHITE_GOLD, alpha * 0.92f);

        // Tactical scan pulse expanding along the ground toward ally radius
        float scanR = Math.min(8.0f, Math.max(2.0f, vfx.radius)) * (0.20f + 0.82f * snap);
        double groundY = center.y - 1.15;
        VfxPrimitives.drawHorizontalQuad(buffers, TaRenderTypes.TEX_TACTICAL_OUTER, true, pose,
                center.x, groundY, center.z, scanR, elapsed * 1.6f, Fx.GOLD, alpha * 0.72f);
        VfxPrimitives.drawHorizontalQuad(buffers, TaRenderTypes.TEX_SHOCKWAVE_RING, true, pose,
                center.x, groundY + 0.04, center.z, scanR * 1.04f, -elapsed * 1.2f, Fx.CYAN, alpha * 0.68f);

        float flash = VfxPrimitives.flashPulse(t, 0.38f) * scaleA;
        if (flash > 0.01f) {
            VfxPrimitives.drawAnamorphicFlare(buffers, pose, center, camRight, camUp,
                    2.1f, 0.45f, 0.0f, Fx.WHITE_GOLD, flash);
        }
    }

    private static void renderGuardianDome(ActiveVfx vfx, Vec3 base, float t, float elapsed, float scaleA,
                                           Matrix4f pose, MultiBufferSource buffers) {
        float fade = VfxPrimitives.smoothEnvelope(t, 0.08f, 0.28f) * scaleA;
        float pulse = 0.97f + 0.03f * Mth.sin(elapsed * 4.5f);
        float r = Math.max(1.05f, vfx.radius) * pulse;
        float h = Math.max(1.85f, r * 1.75f);

        // Brief snappy full-dome hex flash on initial shield grant (first ~24% of lifetime)
        float domeFlash = VfxPrimitives.flashPulse(t, 0.26f) * scaleA;
        if (domeFlash > 0.01f) {
            VfxPrimitives.drawDomeMesh(buffers, TaRenderTypes.TEX_SHIELD_HEX, false, pose,
                    base.x, base.y + 0.04, base.z, r * 1.02f, h, Fx.DARK_GOLD, Fx.ARCANE_DEEP,
                    domeFlash * 0.38f, elapsed * 0.8f);
            VfxPrimitives.drawDomeMesh(buffers, TaRenderTypes.TEX_SHIELD_HEX, true, pose,
                    base.x, base.y + 0.04, base.z, r, h, Fx.GOLD, Fx.CYAN,
                    domeFlash * 0.78f, elapsed * 0.8f);
        }

        // Persistent sleek tactical ground seal + 3 orbiting curved holographic hexagonal armor panels
        // (keeps first-person view clean while unmistakably showing active Guardian absorption!)
        VfxPrimitives.drawHorizontalQuad(buffers, TaRenderTypes.TEX_TACTICAL_OUTER, false, pose,
                base.x, base.y + 0.04, base.z, r * 1.10f, elapsed * 1.4f, Fx.DARK_GOLD, fade * 0.45f);
        VfxPrimitives.drawHorizontalQuad(buffers, TaRenderTypes.TEX_TACTICAL_OUTER, true, pose,
                base.x, base.y + 0.06, base.z, r * 1.08f, elapsed * 1.4f, Fx.GOLD, fade * 0.85f);

        double panelY = base.y + 0.96 + 0.05 * Mth.sin(elapsed * 3.0f);
        float panelHalfH = 0.56f;
        float panelArc = (float) Math.toRadians(54.0);
        for (int i = 0; i < 3; i++) {
            float centerAng = elapsed * 1.35f + (float) (Math.PI * 2.0 * i / 3.0);
            VfxPrimitives.drawCurvedPanel(buffers, TaRenderTypes.TEX_SHIELD_HEX, false, pose,
                    base.x, panelY, base.z, r * 1.01f, panelHalfH, centerAng, panelArc, 6,
                    Fx.DARK_GOLD, Fx.ARCANE_DEEP, fade * 0.42f);
            VfxPrimitives.drawCurvedPanel(buffers, TaRenderTypes.TEX_SHIELD_HEX, true, pose,
                    base.x, panelY, base.z, r, panelHalfH, centerAng, panelArc, 6,
                    Fx.GOLD, Fx.CYAN, fade * 0.82f);
        }
    }
}
