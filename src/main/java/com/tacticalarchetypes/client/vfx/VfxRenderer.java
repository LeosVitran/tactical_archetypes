package com.tacticalarchetypes.client.vfx;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Matrix4f;
import com.mojang.math.Vector3f;
import java.util.List;
import java.util.Random;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.client.event.RenderLevelStageEvent;

/**
 * Custom 3D additive-glow VFX renderer for all nine tactical archetypes.
 * Renders textured 3D magic circles, sweeping crescent blade slashes, multi-segment jagged lightning ribbons,
 * double-helix healing ribbons, rising spiral auras, energy pillars, and hexagonal shield domes directly in
 * {@link RenderLevelStageEvent.Stage#AFTER_PARTICLES} without using any vanilla Minecraft particles.
 */
public final class VfxRenderer {

    private VfxRenderer() {
    }

    public static void onRenderLevelStage(RenderLevelStageEvent event) {
        if (event.getStage() != RenderLevelStageEvent.Stage.AFTER_PARTICLES) {
            return;
        }
        List<ActiveVfx> list = VfxManager.active();
        if (list.isEmpty()) {
            return;
        }
        Minecraft mc = Minecraft.getInstance();
        ClientLevel level = mc.level;
        if (level == null) {
            return;
        }
        float partialTick = event.getPartialTick();
        Vec3 camPos = event.getCamera().getPosition();
        Vec3 camLook = toVec3(event.getCamera().getLookVector());
        Vec3 camRight = toVec3(event.getCamera().getLeftVector()).scale(-1.0);
        Vec3 camUp = toVec3(event.getCamera().getUpVector());

        PoseStack poseStack = event.getPoseStack();
        poseStack.pushPose();
        poseStack.translate(-camPos.x, -camPos.y, -camPos.z);
        Matrix4f pose = poseStack.last().pose();

        MultiBufferSource.BufferSource buffers = mc.renderBuffers().bufferSource();

        for (int i = 0; i < list.size(); i++) {
            ActiveVfx vfx = list.get(i);
            renderOne(vfx, level, partialTick, pose, buffers, camPos, camLook, camRight, camUp);
        }

        // Flush our custom additive render layers right inside AFTER_PARTICLES (supports Fabulous graphics too).
        endBatch(buffers, TaRenderTypes.TEX_MAGIC_CIRCLE);
        endBatch(buffers, TaRenderTypes.TEX_SLASH_ARC);
        endBatch(buffers, TaRenderTypes.TEX_SHOCKWAVE_RING);
        endBatch(buffers, TaRenderTypes.TEX_BEAM_GLOW);
        endBatch(buffers, TaRenderTypes.TEX_FLARE_ORB);
        endBatch(buffers, TaRenderTypes.TEX_SHIELD_HEX);

        poseStack.popPose();
    }

    private static void endBatch(MultiBufferSource.BufferSource buffers, ResourceLocation tex) {
        buffers.endBatch(TaRenderTypes.additiveGlow(tex));
    }

    private static void renderOne(ActiveVfx vfx, ClientLevel level, float pt, Matrix4f pose,
                                  MultiBufferSource buffers, Vec3 camPos, Vec3 camLook, Vec3 camRight, Vec3 camUp) {
        float t = vfx.progress(pt);
        float elapsed = vfx.elapsedSeconds(pt);
        Vec3 p1 = resolveAnchor(vfx, level, pt, true);
        Vec3 p2 = resolveAnchor(vfx, level, pt, false);

        switch (vfx.type) {
            case MUSHA_AURA -> renderMushaAura(vfx, p1, t, elapsed, pose, buffers, camPos);
            case MUSHA_DRAIN -> renderDrainBeam(vfx, p1, p2, t, pose, buffers, camPos, camRight, camUp, 0.24f);
            case LIBERATOR_READY -> renderLiberatorReady(vfx, p1, t, elapsed, pose, buffers, camRight, camUp);
            case LIBERATOR_BURST -> renderLiberatorBurst(vfx, p1, t, elapsed, pose, buffers, camPos, camRight, camUp);
            case LIBERATOR_AURA -> renderLiberatorAura(vfx, p1, t, elapsed, pose, buffers, camPos);
            case LIBERATOR_STRIKE -> renderLiberatorStrike(vfx, p1, t, pose, buffers, camRight, camUp);
            case MYSTIC_ORBS -> renderMysticOrbs(vfx, p1, t, elapsed, pose, buffers, camRight, camUp);
            case MYSTIC_VOLLEY -> renderMysticVolley(vfx, p1, p2, t, elapsed, pose, buffers, camRight, camUp);
            case MYSTIC_ARROW_TRAIL -> renderMysticArrowTrail(vfx, level, pt, elapsed, pose, buffers, camPos, camRight, camUp);
            case MYSTIC_IMPACT -> renderMysticImpact(vfx, p1, t, elapsed, pose, buffers, camPos, camRight, camUp);
            case PHALANX_STANCE -> renderPhalanxStance(vfx, p1, t, elapsed, pose, buffers);
            case PHALANX_BURST -> renderPhalanxBurst(vfx, p1, t, elapsed, pose, buffers, camPos, camRight, camUp);
            case SWORDMASTER_SLASH -> renderSwordmasterSlash(vfx, p1, t, pose, buffers, camRight, camUp);
            case REAPER_SWEEP -> renderReaperSweep(vfx, p1, t, pose, buffers);
            case REAPER_DRAIN -> renderDrainBeam(vfx, p1, p2, t, pose, buffers, camPos, camRight, camUp, 0.22f);
            case CHAIN_ARC -> renderChainArc(vfx, p1, p2, t, pose, buffers, camPos, camRight, camUp);
            case INCANTATION_HEAL -> renderIncantationHeal(vfx, p1, p2, t, elapsed, pose, buffers, camPos, camRight, camUp);
            case GUARDIAN_DOME -> renderGuardianDome(vfx, p1, t, elapsed, pose, buffers);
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

    // ------------------------------------------------------------------ 1. MUSHA (Soloblade)

    private static void renderMushaAura(ActiveVfx vfx, Vec3 base, float t, float elapsed,
                                        Matrix4f pose, MultiBufferSource buffers, Vec3 camPos) {
        float fade = smoothEnvelope(t, 0.15f, 0.35f);
        boolean maxed = vfx.extraInt >= 2;
        float r = Math.max(0.65f, vfx.radius);
        float height = 1.95f;

        // Rotating crimson blood ring at feet
        drawHorizontalQuad(buffers, TaRenderTypes.TEX_SHOCKWAVE_RING, pose,
                base.x, base.y + 0.06, base.z, r * (maxed ? 1.25f : 0.95f),
                elapsed * 2.2f, vfx.colorA, fade * (maxed ? 0.85f : 0.45f));

        // Twin rising blood-flame ribbons spiraling smoothly around the warrior
        drawSpiralRibbon(buffers, pose, camPos, base.x, base.y + 0.08, base.z,
                r * 0.85f, height, 1.45f, elapsed * 4.5f, 0.16f, vfx.colorA, vfx.colorB, fade * (maxed ? 0.9f : 0.55f));
        if (maxed) {
            drawSpiralRibbon(buffers, pose, camPos, base.x, base.y + 0.08, base.z,
                    r * 0.92f, height, 1.45f, elapsed * 4.5f + (float) Math.PI, 0.14f,
                    vfx.colorB, vfx.colorA, fade * 0.85f);
        }
    }

    // ------------------------------------------------------------------ 2. LIBERATOR

    private static void renderLiberatorReady(ActiveVfx vfx, Vec3 base, float t, float elapsed,
                                             Matrix4f pose, MultiBufferSource buffers, Vec3 camRight, Vec3 camUp) {
        float fade = smoothEnvelope(t, 0.15f, 0.35f);
        float pulse = 0.92f + 0.12f * Mth.sin(elapsed * 6.0f);
        double crownY = base.y + 2.25;
        drawHorizontalQuad(buffers, TaRenderTypes.TEX_MAGIC_CIRCLE, pose,
                base.x, crownY, base.z, 0.68f * pulse, elapsed * 2.0f, vfx.colorA, fade * 0.9f);
        drawBillboardQuad(buffers, TaRenderTypes.TEX_FLARE_ORB, pose,
                new Vec3(base.x, crownY + 0.06, base.z), camRight, camUp, 0.55f * pulse,
                elapsed * 1.5f, vfx.colorB, fade * 0.75f);
    }

    private static void renderLiberatorBurst(ActiveVfx vfx, Vec3 base, float t, float elapsed,
                                             Matrix4f pose, MultiBufferSource buffers, Vec3 camPos,
                                             Vec3 camRight, Vec3 camUp) {
        float easeOut = 1.0f - (1.0f - t) * (1.0f - t);
        float alpha = (1.0f - t) * (1.0f - t * 0.35f);
        float maxR = Math.max(2.6f, vfx.radius);

        // Expanding golden-crimson ground magic circle + outer shockwave ring
        drawHorizontalQuad(buffers, TaRenderTypes.TEX_MAGIC_CIRCLE, pose,
                base.x, base.y + 0.08, base.z, maxR * (0.45f + 0.65f * easeOut),
                elapsed * 2.8f, vfx.colorA, alpha * 0.95f);
        drawHorizontalQuad(buffers, TaRenderTypes.TEX_SHOCKWAVE_RING, pose,
                base.x, base.y + 0.14, base.z, maxR * (0.3f + 1.25f * easeOut),
                -elapsed * 2.0f, vfx.colorB, alpha * 0.9f);

        // 4 rising golden-crimson energy pillars
        float pillarH = 3.8f * (0.35f + 0.65f * easeOut);
        float pillarR = maxR * (0.45f + 0.25f * easeOut);
        for (int i = 0; i < 4; i++) {
            double ang = Math.PI * 0.5 * i + Math.PI * 0.25 + elapsed * 0.9;
            Vec3 bot = new Vec3(base.x + Math.cos(ang) * pillarR, base.y + 0.05, base.z + Math.sin(ang) * pillarR);
            Vec3 top = bot.add(0.0, pillarH, 0.0);
            drawBeamRibbon(buffers, pose, camPos, bot, top, 0.42f * (1.0f - t * 0.4f), vfx.colorA, vfx.colorB, alpha * 0.9f);
        }

        // Core flash flare
        if (t < 0.55f) {
            float flashA = 1.0f - t / 0.55f;
            drawBillboardQuad(buffers, TaRenderTypes.TEX_FLARE_ORB, pose,
                    base.add(0.0, 1.1, 0.0), camRight, camUp, 2.8f * (0.4f + 0.8f * easeOut),
                    elapsed * 3.0f, 0xFFF7D0, flashA);
        }
    }

    private static void renderLiberatorAura(ActiveVfx vfx, Vec3 base, float t, float elapsed,
                                            Matrix4f pose, MultiBufferSource buffers, Vec3 camPos) {
        float fade = smoothEnvelope(t, 0.1f, 0.35f);
        float r = Math.max(0.85f, vfx.radius);
        drawHorizontalQuad(buffers, TaRenderTypes.TEX_MAGIC_CIRCLE, pose,
                base.x, base.y + 0.07, base.z, r * 1.25f, elapsed * 3.2f, vfx.colorA, fade * 0.85f);
        drawSpiralRibbon(buffers, pose, camPos, base.x, base.y + 0.08, base.z,
                r, 2.2f, 1.7f, elapsed * 6.0f, 0.20f, vfx.colorA, vfx.colorB, fade * 0.95f);
        drawSpiralRibbon(buffers, pose, camPos, base.x, base.y + 0.08, base.z,
                r, 2.2f, 1.7f, elapsed * 6.0f + (float) Math.PI, 0.18f, vfx.colorB, vfx.colorA, fade * 0.9f);
    }

    private static void renderLiberatorStrike(ActiveVfx vfx, Vec3 center, float t, Matrix4f pose,
                                              MultiBufferSource buffers, Vec3 camRight, Vec3 camUp) {
        float ease = 1.0f - (1.0f - t) * (1.0f - t);
        float alpha = 1.0f - t;
        drawHorizontalQuad(buffers, TaRenderTypes.TEX_SHOCKWAVE_RING, pose,
                center.x, center.y, center.z, 0.6f + 1.4f * ease, t * 3.0f, vfx.colorA, alpha * 0.95f);
        drawBillboardQuad(buffers, TaRenderTypes.TEX_FLARE_ORB, pose,
                center, camRight, camUp, 1.8f * (0.5f + 0.7f * ease), t * 4.0f, vfx.colorB, alpha);
    }

    // ------------------------------------------------------------------ 3. MYSTIC CASTER

    private static void renderMysticOrbs(ActiveVfx vfx, Vec3 base, float t, float elapsed,
                                         Matrix4f pose, MultiBufferSource buffers, Vec3 camRight, Vec3 camUp) {
        int stacks = Math.max(1, vfx.extraInt);
        float fade = smoothEnvelope(t, 0.12f, 0.35f);
        double cy = base.y + 2.25;
        float orbitR = 0.78f;

        drawHorizontalQuad(buffers, TaRenderTypes.TEX_SHOCKWAVE_RING, pose,
                base.x, cy, base.z, orbitR * 1.15f, elapsed * 2.2f, vfx.colorB, fade * 0.55f);

        for (int i = 0; i < stacks; i++) {
            double ang = elapsed * 3.4 + Math.PI * 2.0 * i / stacks;
            Vec3 orbPos = new Vec3(base.x + Math.cos(ang) * orbitR, cy + Math.sin(elapsed * 4.0 + i) * 0.08,
                    base.z + Math.sin(ang) * orbitR);
            drawBillboardQuad(buffers, TaRenderTypes.TEX_FLARE_ORB, pose, orbPos, camRight, camUp,
                    0.55f, elapsed * 2.5f + i, vfx.colorA, fade);
            drawBillboardQuad(buffers, TaRenderTypes.TEX_FLARE_ORB, pose, orbPos, camRight, camUp,
                    0.28f, -elapsed * 3.0f, 0xFFFFFF, fade);
        }
    }

    private static void renderMysticVolley(ActiveVfx vfx, Vec3 center, Vec3 lookDir, float t, float elapsed,
                                           Matrix4f pose, MultiBufferSource buffers, Vec3 camRight, Vec3 camUp) {
        float ease = 1.0f - (1.0f - t) * (1.0f - t);
        float alpha = (1.0f - t) * (1.0f - t * 0.25f);
        Vec3 look = lookDir.lengthSqr() > 1.0e-6 ? lookDir.normalize() : new Vec3(0.0, 0.0, 1.0);
        Vec3 right = perpendicular(look);
        Vec3 up = right.cross(look).normalize();
        float r = Math.max(1.1f, vfx.radius) * (0.55f + 0.65f * ease);

        // Vertical arcane hexagram magic circle facing the bow's aim
        drawOrientedQuad(buffers, TaRenderTypes.TEX_MAGIC_CIRCLE, pose, center, right, up, r,
                elapsed * 3.6f, vfx.colorA, alpha);
        drawOrientedQuad(buffers, TaRenderTypes.TEX_SHOCKWAVE_RING, pose, center.add(look.scale(0.35 * ease)),
                right, up, r * (0.6f + 0.7f * ease), -elapsed * 2.4f, vfx.colorB, alpha * 0.85f);
        if (t < 0.5f) {
            drawBillboardQuad(buffers, TaRenderTypes.TEX_FLARE_ORB, pose, center, camRight, camUp,
                    r * 0.9f, elapsed * 4.0f, 0xE8FAFF, (1.0f - t * 2.0f) * 0.9f);
        }
    }

    private static void renderMysticArrowTrail(ActiveVfx vfx, ClientLevel level, float pt, float elapsed,
                                               Matrix4f pose, MultiBufferSource buffers, Vec3 camPos,
                                               Vec3 camRight, Vec3 camUp) {
        if (vfx.trail == null) {
            return;
        }
        Entity entity = vfx.entityId >= 0 ? level.getEntity(vfx.entityId) : null;
        boolean flying = entity != null && entity.isAlive() && !entity.isRemoved()
                && !entity.isOnGround() && entity.getDeltaMovement().lengthSqr() > 0.002;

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
            // Extrapolate smoothly for 1-2 ticks until ClientboundAddEntityPacket arrives.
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

        if (alpha <= 0.01f) {
            return;
        }

        float baseW = Math.max(0.16f, vfx.radius);
        int count = vfx.trail.size();
        // Draw tapered dual-layer cyan-blue / ice-white arcane ribbon trail.
        if (count >= 2) {
            for (int i = 0; i < count - 1; i++) {
                Vec3 a = vfx.trail.get(i);
                Vec3 b = vfx.trail.get(i + 1);
                float frac = (float) (i + 1) / (count - 1);
                float segAlpha = alpha * (0.20f + 0.80f * frac);
                float wOuter = baseW * (0.22f + 0.78f * frac);
                float wInner = wOuter * 0.42f;
                drawBeamRibbon(buffers, pose, camPos, a, b, wOuter, vfx.colorB, vfx.colorA, segAlpha * 0.85f);
                drawBeamRibbon(buffers, pose, camPos, a, b, wInner, vfx.colorA, 0xFFFFFF, segAlpha);
            }
        }
        if (liveHead != null && count >= 1) {
            Vec3 tail = vfx.trail.get(count - 1);
            if (liveHead.distanceToSqr(tail) > 1.0e-4) {
                drawBeamRibbon(buffers, pose, camPos, tail, liveHead, baseW, vfx.colorB, vfx.colorA, alpha * 0.85f);
                drawBeamRibbon(buffers, pose, camPos, tail, liveHead, baseW * 0.42f, vfx.colorA, 0xFFFFFF, alpha);
            }
        }

        // Luminous arcane arrowhead flare & spinning micro-ring while flying.
        if (liveHead != null) {
            float flareSize = vfx.extraInt > 0 ? 0.65f : 0.52f;
            drawBillboardQuad(buffers, TaRenderTypes.TEX_FLARE_ORB, pose, liveHead, camRight, camUp,
                    flareSize, elapsed * 6.0f, vfx.colorA, alpha);
            drawBillboardQuad(buffers, TaRenderTypes.TEX_FLARE_ORB, pose, liveHead, camRight, camUp,
                    flareSize * 0.48f, -elapsed * 5.0f, 0xFFFFFF, alpha);
            if (flightDir != null) {
                Vec3 right = perpendicular(flightDir);
                Vec3 up = right.cross(flightDir).normalize();
                drawOrientedQuad(buffers, TaRenderTypes.TEX_SHOCKWAVE_RING, pose,
                        liveHead.subtract(flightDir.scale(0.18)), right, up, 0.34f,
                        elapsed * 8.0f, vfx.colorA, alpha * 0.85f);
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

    private static void renderMysticImpact(ActiveVfx vfx, Vec3 pos, float t, float elapsed, Matrix4f pose,
                                           MultiBufferSource buffers, Vec3 camPos, Vec3 camRight, Vec3 camUp) {
        float ease = 1.0f - (1.0f - t) * (1.0f - t);
        float alpha = (1.0f - t) * (1.0f - t * 0.2f);
        boolean entityHit = vfx.extraInt > 0;
        float baseR = Math.max(entityHit ? 1.05f : 0.65f, vfx.radius);

        if (entityHit) {
            // Vivid 3D arcane rune burst + dual rings + cross star beams on entity impact
            drawBillboardQuad(buffers, TaRenderTypes.TEX_MAGIC_CIRCLE, pose, pos, camRight, camUp,
                    baseR * (0.45f + 0.70f * ease), elapsed * 4.5f, vfx.colorA, alpha * 0.95f);
            drawBillboardQuad(buffers, TaRenderTypes.TEX_SHOCKWAVE_RING, pose, pos, camRight, camUp,
                    baseR * (0.35f + 1.05f * ease), -elapsed * 3.5f, vfx.colorB, alpha * 0.9f);
            drawHorizontalQuad(buffers, TaRenderTypes.TEX_SHOCKWAVE_RING, pose, pos.x, pos.y, pos.z,
                    baseR * (0.35f + 0.95f * ease), elapsed * 4.0f, vfx.colorA, alpha * 0.85f);
            drawBillboardQuad(buffers, TaRenderTypes.TEX_FLARE_ORB, pose, pos, camRight, camUp,
                    baseR * (0.65f + 0.55f * ease), elapsed * 6.0f, 0xE8FAFF, alpha);

            float shardLen = baseR * (0.35f + 0.85f * ease);
            for (int i = 0; i < 4; i++) {
                double ang = Math.PI * 0.5 * i + Math.PI * 0.25 + (vfx.seed & 0xFF) * 0.02;
                Vec3 dir = camRight.scale(Math.cos(ang)).add(camUp.scale(Math.sin(ang)));
                drawBeamRibbon(buffers, pose, camPos,
                        pos.add(dir.scale(shardLen * 0.22)), pos.add(dir.scale(shardLen)),
                        0.12f * (1.0f - t * 0.5f), 0xFFFFFF, vfx.colorA, alpha * 0.9f);
            }
        } else {
            // Crisp cyan-blue shockwave ring + star flare on block impact
            drawBillboardQuad(buffers, TaRenderTypes.TEX_FLARE_ORB, pose, pos, camRight, camUp,
                    baseR * (0.6f + 0.6f * ease), elapsed * 4.5f, vfx.colorA, alpha);
            drawBillboardQuad(buffers, TaRenderTypes.TEX_SHOCKWAVE_RING, pose, pos, camRight, camUp,
                    baseR * (0.45f + 0.85f * ease), -elapsed * 3.0f, vfx.colorB, alpha * 0.85f);
            drawBillboardQuad(buffers, TaRenderTypes.TEX_MAGIC_CIRCLE, pose, pos, camRight, camUp,
                    baseR * (0.4f + 0.55f * ease), elapsed * 3.0f, vfx.colorA, alpha * 0.7f);
        }
    }

    // ------------------------------------------------------------------ 4. PHALANX CASTER

    private static void renderPhalanxStance(ActiveVfx vfx, Vec3 base, float t, float elapsed,
                                            Matrix4f pose, MultiBufferSource buffers) {
        float fade = smoothEnvelope(t, 0.15f, 0.35f);
        float r = Math.max(1.2f, vfx.radius);
        drawHorizontalQuad(buffers, TaRenderTypes.TEX_MAGIC_CIRCLE, pose,
                base.x, base.y + 0.06, base.z, r, elapsed * 1.6f, vfx.colorA, fade * 0.9f);
        drawHorizontalQuad(buffers, TaRenderTypes.TEX_SHOCKWAVE_RING, pose,
                base.x, base.y + 0.10, base.z, r * 0.72f, -elapsed * 2.4f, vfx.colorB, fade * 0.65f);
    }

    private static void renderPhalanxBurst(ActiveVfx vfx, Vec3 base, float t, float elapsed,
                                           Matrix4f pose, MultiBufferSource buffers, Vec3 camPos,
                                           Vec3 camRight, Vec3 camUp) {
        float ease = 1.0f - (1.0f - t) * (1.0f - t);
        float alpha = (1.0f - t) * (1.0f - t * 0.25f);
        float fullR = Math.max(1.5f, vfx.radius);

        // Full-radius azure hexagram magic circle covering the exact burst AOE
        drawHorizontalQuad(buffers, TaRenderTypes.TEX_MAGIC_CIRCLE, pose,
                base.x, base.y + 0.08, base.z, fullR * (0.65f + 0.38f * ease),
                elapsed * 2.2f, vfx.colorA, alpha);
        drawHorizontalQuad(buffers, TaRenderTypes.TEX_SHOCKWAVE_RING, pose,
                base.x, base.y + 0.14, base.z, fullR * (0.25f + 0.95f * ease),
                -elapsed * 1.8f, vfx.colorB, alpha * 0.95f);

        // Central towering arcane pillar + flash
        Vec3 pillarTop = base.add(0.0, 4.2 * (0.4 + 0.6 * ease), 0.0);
        drawBeamRibbon(buffers, pose, camPos, base.add(0.0, 0.05, 0.0), pillarTop,
                0.75f * (1.0f - t * 0.45f), 0xE8FBFF, vfx.colorA, alpha * 0.95f);
        drawBeamRibbon(buffers, pose, camPos, base.add(0.0, 0.05, 0.0), pillarTop,
                1.35f * (1.0f - t * 0.35f), vfx.colorB, vfx.colorA, alpha * 0.55f);

        // Rising inner dome pulse
        drawDomeMesh(buffers, TaRenderTypes.TEX_SHIELD_HEX, pose,
                base.x, base.y + 0.05, base.z, fullR * (0.2f + 0.8f * ease), fullR * 0.55f * (0.3f + 0.7f * ease),
                vfx.colorA, vfx.colorB, alpha * 0.45f, elapsed * 1.2f);

        if (t < 0.45f) {
            drawBillboardQuad(buffers, TaRenderTypes.TEX_FLARE_ORB, pose,
                    base.add(0.0, 0.9, 0.0), camRight, camUp, fullR * 0.9f, elapsed * 3.0f, 0xE8FBFF, 1.0f - t / 0.45f);
        }
    }

    // ------------------------------------------------------------------ 5. SWORDMASTER

    private static void renderSwordmasterSlash(ActiveVfx vfx, Vec3 center, float t, Matrix4f pose,
                                               MultiBufferSource buffers, Vec3 camRight, Vec3 camUp) {
        float ease = 1.0f - (1.0f - t) * (1.0f - t);
        float alpha = (1.0f - t) * (1.0f - t * 0.2f);
        float r = Math.max(1.4f, vfx.radius) * (0.75f + 0.4f * ease);
        double yawRad = Math.toRadians(vfx.yaw);
        Vec3 forward = new Vec3(-Math.sin(yawRad), 0.0, Math.cos(yawRad)).normalize();
        Vec3 flatRight = new Vec3(Math.cos(yawRad), 0.0, Math.sin(yawRad)).normalize();
        Vec3 up = new Vec3(0.0, 1.0, 0.0);

        // Twin X-shaped 3D tilted crescent slashes sweeping rapidly across the victim
        float sweepAngle = -0.55f + 1.35f * ease;
        Vec3 tilt1 = flatRight.scale(Math.cos(Math.toRadians(34.0))).add(up.scale(Math.sin(Math.toRadians(34.0)))).normalize();
        Vec3 tilt2 = flatRight.scale(Math.cos(Math.toRadians(-34.0))).add(up.scale(Math.sin(Math.toRadians(-34.0)))).normalize();

        drawOrientedQuad(buffers, TaRenderTypes.TEX_SLASH_ARC, pose, center, forward, tilt1, r,
                sweepAngle, vfx.colorA, alpha);
        drawOrientedQuad(buffers, TaRenderTypes.TEX_SLASH_ARC, pose, center, forward, tilt2, r * 0.96f,
                -sweepAngle, vfx.colorB, alpha * 0.95f);

        if (t < 0.55f) {
            drawBillboardQuad(buffers, TaRenderTypes.TEX_FLARE_ORB, pose, center, camRight, camUp,
                    r * 0.75f, t * 5.0f, 0xFFFFFF, (1.0f - t / 0.55f) * 0.95f);
        }
    }

    // ------------------------------------------------------------------ 6. REAPER

    private static void renderReaperSweep(ActiveVfx vfx, Vec3 center, float t, Matrix4f pose, MultiBufferSource buffers) {
        float ease = 1.0f - (1.0f - t) * (1.0f - t);
        float alpha = (1.0f - t) * (1.0f - t * 0.2f);
        float r = Math.max(2.2f, vfx.radius) * (0.65f + 0.42f * ease);
        double yawRad = Math.toRadians(vfx.yaw);
        Vec3 forward = new Vec3(-Math.sin(yawRad), 0.0, Math.cos(yawRad)).normalize();
        Vec3 flatRight = new Vec3(Math.cos(yawRad), 0.0, Math.sin(yawRad)).normalize();
        Vec3 up = new Vec3(0.0, 1.0, 0.0);
        Vec3 tiltedRight = flatRight.scale(Math.cos(Math.toRadians(12.0))).add(up.scale(Math.sin(Math.toRadians(12.0)))).normalize();

        // Huge crimson-violet double-layered scythe crescent sweep + expanding blood shockwave
        float sweep = -0.85f + 2.1f * ease;
        drawOrientedQuad(buffers, TaRenderTypes.TEX_SLASH_ARC, pose, center, forward, tiltedRight, r,
                sweep, vfx.colorA, alpha);
        drawOrientedQuad(buffers, TaRenderTypes.TEX_SLASH_ARC, pose, center.add(0.0, 0.08, 0.0), forward, tiltedRight,
                r * 0.85f, sweep - 0.25f, vfx.colorB, alpha * 0.85f);
        drawHorizontalQuad(buffers, TaRenderTypes.TEX_SHOCKWAVE_RING, pose,
                center.x, center.y - 0.45, center.z, r * (0.45f + 0.65f * ease), sweep * 0.5f, vfx.colorA, alpha * 0.85f);
    }

    private static void renderDrainBeam(ActiveVfx vfx, Vec3 from, Vec3 to, float t, Matrix4f pose,
                                        MultiBufferSource buffers, Vec3 camPos, Vec3 camRight, Vec3 camUp, float width) {
        float alpha = (1.0f - t) * (1.0f - t * 0.25f);
        Vec3 mid = from.add(to).scale(0.5).add(0.0, 0.45, 0.0);
        int segs = 10;
        Vec3 prev = from;
        for (int i = 1; i <= segs; i++) {
            float s = (float) i / segs;
            Vec3 next = quadBezier(from, mid, to, s);
            drawBeamRibbon(buffers, pose, camPos, prev, next, width * (0.5f + 0.5f * Mth.sin(s * (float) Math.PI)),
                    vfx.colorA, vfx.colorB, alpha);
            prev = next;
        }
        // Moving soul orb travelling from victim to healer
        Vec3 orb = quadBezier(from, mid, to, Math.min(1.0f, t * 1.25f));
        drawBillboardQuad(buffers, TaRenderTypes.TEX_FLARE_ORB, pose, orb, camRight, camUp, 0.65f, t * 5.0f, vfx.colorA, alpha);
    }

    // ------------------------------------------------------------------ 7. CHAIN CASTER

    private static void renderChainArc(ActiveVfx vfx, Vec3 from, Vec3 to, float t, Matrix4f pose,
                                       MultiBufferSource buffers, Vec3 camPos, Vec3 camRight, Vec3 camUp) {
        float alpha = (1.0f - t) * (1.0f - t * 0.15f);
        Vec3 diff = to.subtract(from);
        double dist = diff.length();
        if (dist < 1.0e-4) {
            return;
        }
        Vec3 dir = diff.scale(1.0 / dist);
        Vec3 right = perpendicular(dir);
        Vec3 up = right.cross(dir).normalize();

        // Crackle seed shifts every 2 ticks so the lightning bolt visibly dances in mid-air
        long crackleStep = vfx.ageTicks / 2;
        Random rng = new Random(vfx.seed ^ (crackleStep * 0x517CC1B727220A95L));
        int segments = Math.max(5, Math.min(14, (int) Math.ceil(dist * 1.6)));
        double maxOffset = Math.min(0.75, Math.max(0.22, dist * 0.10));

        Vec3 prev = from;
        for (int s = 1; s <= segments; s++) {
            double frac = (double) s / segments;
            Vec3 next = from.add(diff.scale(frac));
            if (s < segments) {
                double offR = (rng.nextDouble() * 2.0 - 1.0) * maxOffset;
                double offU = (rng.nextDouble() * 2.0 - 1.0) * maxOffset;
                next = next.add(right.scale(offR)).add(up.scale(offU));
            }
            // Outer wide violet-cyan glow ribbon + inner razor-bright white-hot lightning core
            drawBeamRibbon(buffers, pose, camPos, prev, next, 0.36f * (1.0f - t * 0.35f), vfx.colorA, vfx.colorB, alpha * 0.85f);
            drawBeamRibbon(buffers, pose, camPos, prev, next, 0.14f * (1.0f - t * 0.35f), 0xFFFFFF, vfx.colorB, alpha);
            prev = next;
        }

        // Electric shockwave ring + star flare at the landing target
        float ease = 1.0f - (1.0f - t) * (1.0f - t);
        drawHorizontalQuad(buffers, TaRenderTypes.TEX_SHOCKWAVE_RING, pose,
                to.x, to.y - 0.55, to.z, 0.55f + 1.15f * ease, t * 4.0f, vfx.colorA, alpha * 0.9f);
        drawBillboardQuad(buffers, TaRenderTypes.TEX_FLARE_ORB, pose, to, camRight, camUp,
                1.35f * (1.0f - t * 0.4f), t * 6.0f, vfx.colorB, alpha);
    }

    // ------------------------------------------------------------------ 8. INCANTATION MEDIC

    private static void renderIncantationHeal(ActiveVfx vfx, Vec3 from, Vec3 to, float t, float elapsed,
                                              Matrix4f pose, MultiBufferSource buffers, Vec3 camPos,
                                              Vec3 camRight, Vec3 camUp) {
        float alpha = (1.0f - t) * (1.0f - t * 0.2f);
        float ease = 1.0f - (1.0f - t) * (1.0f - t);
        Vec3 diff = to.subtract(from);
        double dist = diff.length();
        if (dist > 1.0e-4) {
            Vec3 dir = diff.scale(1.0 / dist);
            Vec3 right = perpendicular(dir);
            Vec3 up = right.cross(dir).normalize();
            int segs = Math.max(14, Math.min(32, (int) Math.ceil(dist * 3.5)));
            double turns = Math.max(1.5, dist * 0.45);
            Vec3 prevA = from;
            Vec3 prevB = from;
            for (int i = 1; i <= segs; i++) {
                double frac = (double) i / segs;
                double env = Math.sin(Math.PI * frac);
                double ang = Math.PI * 2.0 * turns * frac - elapsed * 6.0;
                double r = 0.28 * env;
                Vec3 base = from.add(diff.scale(frac));
                Vec3 off = right.scale(Math.cos(ang) * r).add(up.scale(Math.sin(ang) * r));
                Vec3 nextA = base.add(off);
                Vec3 nextB = base.subtract(off);
                drawBeamRibbon(buffers, pose, camPos, prevA, nextA, 0.16f, vfx.colorA, vfx.colorB, alpha * 0.95f);
                drawBeamRibbon(buffers, pose, camPos, prevB, nextB, 0.14f, vfx.colorB, 0xE8FFF0, alpha * 0.9f);
                prevA = nextA;
                prevB = nextB;
            }
        }

        // Healing bloom ring + rising emerald-gold light pillar around the healed ally
        double footY = to.y - 1.3;
        drawHorizontalQuad(buffers, TaRenderTypes.TEX_SHOCKWAVE_RING, pose,
                to.x, footY + 0.15, to.z, 0.65f + 0.95f * ease, elapsed * 2.5f, vfx.colorA, alpha * 0.95f);
        drawHorizontalQuad(buffers, TaRenderTypes.TEX_MAGIC_CIRCLE, pose,
                to.x, footY + 0.10, to.z, 1.05f * (0.7f + 0.35f * ease), -elapsed * 2.0f, vfx.colorB, alpha * 0.75f);
        drawBeamRibbon(buffers, pose, camPos, new Vec3(to.x, footY + 0.1, to.z),
                new Vec3(to.x, footY + 2.5 * (0.4 + 0.6 * ease), to.z), 0.55f, vfx.colorA, vfx.colorB, alpha * 0.7f);
        drawBillboardQuad(buffers, TaRenderTypes.TEX_FLARE_ORB, pose, to.add(0.0, 0.35, 0.0), camRight, camUp,
                1.1f * (0.6f + 0.5f * ease), elapsed * 3.0f, vfx.colorA, alpha);
    }

    // ------------------------------------------------------------------ 9. GUARDIAN

    private static void renderGuardianDome(ActiveVfx vfx, Vec3 base, float t, float elapsed,
                                           Matrix4f pose, MultiBufferSource buffers) {
        float fade = smoothEnvelope(t, 0.12f, 0.30f);
        float pulse = 0.96f + 0.04f * Mth.sin(elapsed * 4.5f);
        float r = Math.max(1.0f, vfx.radius) * pulse;
        float h = Math.max(1.85f, r * 1.85f);

        // Translucent golden-azure 3D hexagonal barrier dome + luminous base seal
        drawDomeMesh(buffers, TaRenderTypes.TEX_SHIELD_HEX, pose,
                base.x, base.y + 0.04, base.z, r, h, vfx.colorA, vfx.colorB, fade * 0.72f, elapsed * 0.65f);
        drawHorizontalQuad(buffers, TaRenderTypes.TEX_SHOCKWAVE_RING, pose,
                base.x, base.y + 0.06, base.z, r * 1.15f, elapsed * 1.8f, vfx.colorA, fade * 0.85f);
    }

    // ------------------------------------------------------------------ 3D Mesh Primitives

    private static void drawHorizontalQuad(MultiBufferSource buffers, ResourceLocation tex, Matrix4f pose,
                                           double cx, double cy, double cz, float radius, float rotRad,
                                           int rgb, float alpha) {
        if (alpha <= 0.005f || radius <= 0.001f) {
            return;
        }
        float c = Mth.cos(rotRad) * radius;
        float s = Mth.sin(rotRad) * radius;
        VertexConsumer vc = buffers.getBuffer(TaRenderTypes.additiveGlow(tex));
        int r = (rgb >> 16) & 0xFF;
        int g = (rgb >> 8) & 0xFF;
        int b = rgb & 0xFF;
        int a = clampByte(alpha);

        vtx(vc, pose, (float) cx - c + s, (float) cy, (float) cz - s - c, r, g, b, a, 0f, 0f);
        vtx(vc, pose, (float) cx - c - s, (float) cy, (float) cz - s + c, r, g, b, a, 0f, 1f);
        vtx(vc, pose, (float) cx + c - s, (float) cy, (float) cz + s + c, r, g, b, a, 1f, 1f);
        vtx(vc, pose, (float) cx + c + s, (float) cy, (float) cz + s - c, r, g, b, a, 1f, 0f);
    }

    private static void drawOrientedQuad(MultiBufferSource buffers, ResourceLocation tex, Matrix4f pose,
                                         Vec3 center, Vec3 basisU, Vec3 basisV, float radius, float rotRad,
                                         int rgb, float alpha) {
        if (alpha <= 0.005f || radius <= 0.001f) {
            return;
        }
        float cos = Mth.cos(rotRad);
        float sin = Mth.sin(rotRad);
        Vec3 u = basisU.scale(cos).add(basisV.scale(sin)).scale(radius);
        Vec3 v = basisV.scale(cos).subtract(basisU.scale(sin)).scale(radius);

        Vec3 p0 = center.subtract(u).subtract(v);
        Vec3 p1 = center.subtract(u).add(v);
        Vec3 p2 = center.add(u).add(v);
        Vec3 p3 = center.add(u).subtract(v);

        VertexConsumer vc = buffers.getBuffer(TaRenderTypes.additiveGlow(tex));
        int r = (rgb >> 16) & 0xFF;
        int g = (rgb >> 8) & 0xFF;
        int b = rgb & 0xFF;
        int a = clampByte(alpha);

        vtx(vc, pose, (float) p0.x, (float) p0.y, (float) p0.z, r, g, b, a, 0f, 0f);
        vtx(vc, pose, (float) p1.x, (float) p1.y, (float) p1.z, r, g, b, a, 0f, 1f);
        vtx(vc, pose, (float) p2.x, (float) p2.y, (float) p2.z, r, g, b, a, 1f, 1f);
        vtx(vc, pose, (float) p3.x, (float) p3.y, (float) p3.z, r, g, b, a, 1f, 0f);
    }

    private static void drawBillboardQuad(MultiBufferSource buffers, ResourceLocation tex, Matrix4f pose,
                                          Vec3 center, Vec3 camRight, Vec3 camUp, float radius, float rotRad,
                                          int rgb, float alpha) {
        drawOrientedQuad(buffers, tex, pose, center, camRight, camUp, radius, rotRad, rgb, alpha);
    }

    /** Draws a camera-facing 3D ribbon segment between {@code from} and {@code to}. */
    private static void drawBeamRibbon(MultiBufferSource buffers, Matrix4f pose, Vec3 camPos,
                                       Vec3 from, Vec3 to, float halfWidth, int rgbStart, int rgbEnd, float alpha) {
        if (alpha <= 0.005f || halfWidth <= 0.001f) {
            return;
        }
        Vec3 dir = to.subtract(from);
        if (dir.lengthSqr() < 1.0e-7) {
            return;
        }
        Vec3 mid = from.add(to).scale(0.5);
        Vec3 view = camPos.subtract(mid);
        Vec3 side = dir.cross(view);
        if (side.lengthSqr() < 1.0e-7) {
            side = perpendicular(dir.normalize());
        } else {
            side = side.normalize();
        }
        side = side.scale(halfWidth);

        Vec3 f0 = from.subtract(side);
        Vec3 f1 = from.add(side);
        Vec3 t1 = to.add(side);
        Vec3 t0 = to.subtract(side);

        VertexConsumer vc = buffers.getBuffer(TaRenderTypes.additiveGlow(TaRenderTypes.TEX_BEAM_GLOW));
        int r0 = (rgbStart >> 16) & 0xFF, g0 = (rgbStart >> 8) & 0xFF, b0 = rgbStart & 0xFF;
        int r1 = (rgbEnd >> 16) & 0xFF, g1 = (rgbEnd >> 8) & 0xFF, b1 = rgbEnd & 0xFF;
        int a = clampByte(alpha);

        vtx(vc, pose, (float) f0.x, (float) f0.y, (float) f0.z, r0, g0, b0, a, 0f, 0f);
        vtx(vc, pose, (float) f1.x, (float) f1.y, (float) f1.z, r0, g0, b0, a, 0f, 1f);
        vtx(vc, pose, (float) t1.x, (float) t1.y, (float) t1.z, r1, g1, b1, a, 1f, 1f);
        vtx(vc, pose, (float) t0.x, (float) t0.y, (float) t0.z, r1, g1, b1, a, 1f, 0f);
    }

    /** Draws a continuous rising spiral ribbon around (cx, baseY..baseY+height, cz). */
    private static void drawSpiralRibbon(MultiBufferSource buffers, Matrix4f pose, Vec3 camPos,
                                         double cx, double baseY, double cz, float radius, float height,
                                         float turns, float phaseRad, float halfWidth, int rgbBot, int rgbTop,
                                         float alpha) {
        int segs = 18;
        Vec3 prev = null;
        for (int i = 0; i <= segs; i++) {
            float f = (float) i / segs;
            double ang = phaseRad + f * Math.PI * 2.0 * turns;
            double rad = radius * (1.0 - 0.15 * f);
            Vec3 curr = new Vec3(cx + Math.cos(ang) * rad, baseY + height * f, cz + Math.sin(ang) * rad);
            if (prev != null) {
                float env = Mth.sin(f * (float) Math.PI);
                int c0 = lerpColor(rgbBot, rgbTop, (float) (i - 1) / segs);
                int c1 = lerpColor(rgbBot, rgbTop, f);
                drawBeamRibbon(buffers, pose, camPos, prev, curr, halfWidth * (0.35f + 0.65f * env), c0, c1, alpha * env);
            }
            prev = curr;
        }
    }

    /** Draws a 3D hemispherical dome mesh mapped with {@code tex} (e.g. hexagonal energy barrier). */
    private static void drawDomeMesh(MultiBufferSource buffers, ResourceLocation tex, Matrix4f pose,
                                     double cx, double baseY, double cz, float radius, float height,
                                     int rgbBot, int rgbTop, float alpha, float rotRad) {
        if (alpha <= 0.005f || radius <= 0.01f) {
            return;
        }
        int stacks = 6;
        int slices = 16;
        VertexConsumer vc = buffers.getBuffer(TaRenderTypes.additiveGlow(tex));

        for (int st = 0; st < stacks; st++) {
            float v0 = (float) st / stacks;
            float v1 = (float) (st + 1) / stacks;
            double phi0 = v0 * Math.PI * 0.5;
            double phi1 = v1 * Math.PI * 0.5;
            float r0 = (float) (Math.cos(phi0) * radius);
            float r1 = (float) (Math.cos(phi1) * radius);
            float y0 = (float) (baseY + Math.sin(phi0) * height);
            float y1 = (float) (baseY + Math.sin(phi1) * height);

            int col0 = lerpColor(rgbBot, rgbTop, v0);
            int col1 = lerpColor(rgbBot, rgbTop, v1);
            int a0 = clampByte(alpha * (0.65f + 0.35f * (1.0f - v0)));
            int a1 = clampByte(alpha * (0.65f + 0.35f * (1.0f - v1)));

            int r0c = (col0 >> 16) & 0xFF, g0c = (col0 >> 8) & 0xFF, b0c = col0 & 0xFF;
            int r1c = (col1 >> 16) & 0xFF, g1c = (col1 >> 8) & 0xFF, b1c = col1 & 0xFF;

            for (int sl = 0; sl < slices; sl++) {
                float u0 = (float) sl / slices * 2.0f;
                float u1 = (float) (sl + 1) / slices * 2.0f;
                double th0 = rotRad + Math.PI * 2.0 * sl / slices;
                double th1 = rotRad + Math.PI * 2.0 * (sl + 1) / slices;

                float x00 = (float) (cx + Math.cos(th0) * r0);
                float z00 = (float) (cz + Math.sin(th0) * r0);
                float x10 = (float) (cx + Math.cos(th1) * r0);
                float z10 = (float) (cz + Math.sin(th1) * r0);
                float x11 = (float) (cx + Math.cos(th1) * r1);
                float z11 = (float) (cz + Math.sin(th1) * r1);
                float x01 = (float) (cx + Math.cos(th0) * r1);
                float z01 = (float) (cz + Math.sin(th0) * r1);

                vtx(vc, pose, x00, y0, z00, r0c, g0c, b0c, a0, u0, v0 * 1.5f);
                vtx(vc, pose, x10, y0, z10, r0c, g0c, b0c, a0, u1, v0 * 1.5f);
                vtx(vc, pose, x11, y1, z11, r1c, g1c, b1c, a1, u1, v1 * 1.5f);
                vtx(vc, pose, x01, y1, z01, r1c, g1c, b1c, a1, u0, v1 * 1.5f);
            }
        }
    }

    private static Vec3 toVec3(Vector3f v) {
        return new Vec3(v.x(), v.y(), v.z());
    }

    private static void vtx(VertexConsumer vc, Matrix4f pose, float x, float y, float z,
                            int r, int g, int b, int a, float u, float v) {
        vc.vertex(pose, x, y, z).color(r, g, b, a).uv(u, v).uv2(LightTexture.FULL_BRIGHT).endVertex();
    }

    private static Vec3 quadBezier(Vec3 p0, Vec3 p1, Vec3 p2, float t) {
        double u = 1.0 - t;
        return p0.scale(u * u).add(p1.scale(2.0 * u * t)).add(p2.scale(t * t));
    }

    private static Vec3 perpendicular(Vec3 unitDir) {
        Vec3 cross = unitDir.cross(new Vec3(0.0, 1.0, 0.0));
        if (cross.lengthSqr() < 1.0e-6) {
            return new Vec3(1.0, 0.0, 0.0);
        }
        return cross.normalize();
    }

    private static float smoothEnvelope(float t, float fadeIn, float fadeOut) {
        float in = fadeIn > 0f ? Math.min(1.0f, t / fadeIn) : 1.0f;
        float out = fadeOut > 0f ? Math.min(1.0f, (1.0f - t) / fadeOut) : 1.0f;
        return Math.max(0.0f, Math.min(in, out));
    }

    private static int lerpColor(int c0, int c1, float t) {
        float f = Math.max(0.0f, Math.min(1.0f, t));
        int r0 = (c0 >> 16) & 0xFF, g0 = (c0 >> 8) & 0xFF, b0 = c0 & 0xFF;
        int r1 = (c1 >> 16) & 0xFF, g1 = (c1 >> 8) & 0xFF, b1 = c1 & 0xFF;
        int r = (int) (r0 + (r1 - r0) * f);
        int g = (int) (g0 + (g1 - g0) * f);
        int b = (int) (b0 + (b1 - b0) * f);
        return (r << 16) | (g << 8) | b;
    }

    private static int clampByte(float normalized) {
        return Math.max(0, Math.min(255, Math.round(normalized * 255.0f)));
    }
}
