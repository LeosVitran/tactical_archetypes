package com.tacticalarchetypes.client.vfx;

import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;
import com.mojang.math.Matrix4f;

/**
 * Reusable 3D mesh primitives and Arknights-inspired timing curves shared by {@link VfxRenderer}
 * and {@link VfxDebris}. Supports both Pass 1 (alpha-blended dark/solid base) and Pass 2 (additive glow).
 */
public final class VfxPrimitives {

    private VfxPrimitives() {
    }

    // ------------------------------------------------------------------ Timing & Color Math

    /** Snappy quartic ease-out: slams to ~90% within the first 40% of lifetime. */
    public static float fastSnap(float t) {
        float c = clamp01(t);
        float inv = 1.0f - c;
        return 1.0f - inv * inv * inv * inv;
    }

    /** Quadratic ease-out. */
    public static float easeOutQuad(float t) {
        float c = clamp01(t);
        float inv = 1.0f - c;
        return 1.0f - inv * inv;
    }

    /** Sharp impact flash envelope: peaks at 1.0 at t=0 and decays smoothly to 0 by {@code durationFrac}. */
    public static float flashPulse(float t, float durationFrac) {
        if (durationFrac <= 0.0f || t < 0.0f || t >= durationFrac) {
            return 0.0f;
        }
        float f = 1.0f - t / durationFrac;
        return f * f;
    }

    /** Maps {@code [delayFrac, 1.0]} onto {@code [0.0, 1.0]}; returns negative while before {@code delayFrac}. */
    public static float delayedProgress(float t, float delayFrac) {
        if (t < delayFrac) {
            return -1.0f;
        }
        float span = Math.max(1.0e-4f, 1.0f - delayFrac);
        return clamp01((t - delayFrac) / span);
    }

    /** Smooth fade-in and fade-out envelope in [0, 1]. */
    public static float smoothEnvelope(float t, float fadeIn, float fadeOut) {
        float in = fadeIn > 0.0f ? Math.min(1.0f, t / fadeIn) : 1.0f;
        float out = fadeOut > 0.0f ? Math.min(1.0f, (1.0f - t) / fadeOut) : 1.0f;
        return Math.max(0.0f, Math.min(in, out));
    }

    /** Fast-attack, crisp-tail alpha fade for bursts and slashes. */
    public static float crispFade(float t) {
        float c = clamp01(t);
        return (1.0f - c) * (1.0f - c * 0.25f);
    }

    public static float clamp01(float v) {
        return Math.max(0.0f, Math.min(1.0f, v));
    }

    public static int lerpColor(int c0, int c1, float t) {
        float f = clamp01(t);
        int r0 = (c0 >> 16) & 0xFF, g0 = (c0 >> 8) & 0xFF, b0 = c0 & 0xFF;
        int r1 = (c1 >> 16) & 0xFF, g1 = (c1 >> 8) & 0xFF, b1 = c1 & 0xFF;
        int r = (int) (r0 + (r1 - r0) * f);
        int g = (int) (g0 + (g1 - g0) * f);
        int b = (int) (b0 + (b1 - b0) * f);
        return (r << 16) | (g << 8) | b;
    }

    public static int clampByte(float normalized) {
        return Math.max(0, Math.min(255, Math.round(normalized * 255.0f)));
    }

    public static Vec3 quadBezier(Vec3 p0, Vec3 p1, Vec3 p2, float t) {
        double u = 1.0 - t;
        return p0.scale(u * u).add(p1.scale(2.0 * u * t)).add(p2.scale(t * t));
    }

    public static Vec3 perpendicular(Vec3 unitDir) {
        Vec3 cross = unitDir.cross(new Vec3(0.0, 1.0, 0.0));
        if (cross.lengthSqr() < 1.0e-6) {
            return new Vec3(1.0, 0.0, 0.0);
        }
        return cross.normalize();
    }

    // ------------------------------------------------------------------ Textured Quad Primitives

    public static void drawHorizontalQuad(MultiBufferSource buffers, ResourceLocation tex, boolean additive,
                                          Matrix4f pose, double cx, double cy, double cz, float radius,
                                          float rotRad, int rgb, float alpha) {
        if (alpha <= 0.005f || radius <= 0.001f) {
            return;
        }
        float c = Mth.cos(rotRad) * radius;
        float s = Mth.sin(rotRad) * radius;
        VertexConsumer vc = buffers.getBuffer(TaRenderTypes.of(tex, additive));
        int r = (rgb >> 16) & 0xFF;
        int g = (rgb >> 8) & 0xFF;
        int b = rgb & 0xFF;
        int a = clampByte(alpha);

        vtx(vc, pose, (float) cx - c + s, (float) cy, (float) cz - s - c, r, g, b, a, 0f, 0f);
        vtx(vc, pose, (float) cx - c - s, (float) cy, (float) cz - s + c, r, g, b, a, 0f, 1f);
        vtx(vc, pose, (float) cx + c - s, (float) cy, (float) cz + s + c, r, g, b, a, 1f, 1f);
        vtx(vc, pose, (float) cx + c + s, (float) cy, (float) cz + s - c, r, g, b, a, 1f, 0f);
    }

    public static void drawOrientedQuad(MultiBufferSource buffers, ResourceLocation tex, boolean additive,
                                        Matrix4f pose, Vec3 center, Vec3 basisU, Vec3 basisV,
                                        float radiusU, float radiusV, float rotRad, int rgb, float alpha) {
        if (alpha <= 0.005f || radiusU <= 0.001f || radiusV <= 0.001f) {
            return;
        }
        float cos = Mth.cos(rotRad);
        float sin = Mth.sin(rotRad);
        Vec3 u = basisU.scale(cos).add(basisV.scale(sin)).scale(radiusU);
        Vec3 v = basisV.scale(cos).subtract(basisU.scale(sin)).scale(radiusV);

        Vec3 p0 = center.subtract(u).subtract(v);
        Vec3 p1 = center.subtract(u).add(v);
        Vec3 p2 = center.add(u).add(v);
        Vec3 p3 = center.add(u).subtract(v);

        VertexConsumer vc = buffers.getBuffer(TaRenderTypes.of(tex, additive));
        int r = (rgb >> 16) & 0xFF;
        int g = (rgb >> 8) & 0xFF;
        int b = rgb & 0xFF;
        int a = clampByte(alpha);

        vtx(vc, pose, (float) p0.x, (float) p0.y, (float) p0.z, r, g, b, a, 0f, 0f);
        vtx(vc, pose, (float) p1.x, (float) p1.y, (float) p1.z, r, g, b, a, 0f, 1f);
        vtx(vc, pose, (float) p2.x, (float) p2.y, (float) p2.z, r, g, b, a, 1f, 1f);
        vtx(vc, pose, (float) p3.x, (float) p3.y, (float) p3.z, r, g, b, a, 1f, 0f);
    }

    public static void drawOrientedQuad(MultiBufferSource buffers, ResourceLocation tex, boolean additive,
                                        Matrix4f pose, Vec3 center, Vec3 basisU, Vec3 basisV,
                                        float radius, float rotRad, int rgb, float alpha) {
        drawOrientedQuad(buffers, tex, additive, pose, center, basisU, basisV, radius, radius, rotRad, rgb, alpha);
    }

    public static void drawBillboardQuad(MultiBufferSource buffers, ResourceLocation tex, boolean additive,
                                         Matrix4f pose, Vec3 center, Vec3 camRight, Vec3 camUp,
                                         float radius, float rotRad, int rgb, float alpha) {
        drawOrientedQuad(buffers, tex, additive, pose, center, camRight, camUp, radius, radius, rotRad, rgb, alpha);
    }

    public static void drawAnamorphicFlare(MultiBufferSource buffers, Matrix4f pose, Vec3 center,
                                           Vec3 camRight, Vec3 camUp, float width, float height,
                                           float rotRad, int rgb, float alpha) {
        drawOrientedQuad(buffers, TaRenderTypes.TEX_FLARE_ORB, true, pose, center, camRight, camUp,
                width, height, rotRad, rgb, alpha);
    }

    /** Camera-facing 3D ribbon segment between {@code from} and {@code to}. */
    public static void drawBeamRibbon(MultiBufferSource buffers, ResourceLocation tex, boolean additive,
                                      Matrix4f pose, Vec3 camPos, Vec3 from, Vec3 to, float halfWidth,
                                      int rgbStart, int rgbEnd, float alpha) {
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

        VertexConsumer vc = buffers.getBuffer(TaRenderTypes.of(tex, additive));
        int r0 = (rgbStart >> 16) & 0xFF, g0 = (rgbStart >> 8) & 0xFF, b0 = rgbStart & 0xFF;
        int r1 = (rgbEnd >> 16) & 0xFF, g1 = (rgbEnd >> 8) & 0xFF, b1 = rgbEnd & 0xFF;
        int a = clampByte(alpha);

        vtx(vc, pose, (float) f0.x, (float) f0.y, (float) f0.z, r0, g0, b0, a, 0f, 0f);
        vtx(vc, pose, (float) f1.x, (float) f1.y, (float) f1.z, r0, g0, b0, a, 0f, 1f);
        vtx(vc, pose, (float) t1.x, (float) t1.y, (float) t1.z, r1, g1, b1, a, 1f, 1f);
        vtx(vc, pose, (float) t0.x, (float) t0.y, (float) t0.z, r1, g1, b1, a, 1f, 0f);
    }

    /** Convenience overload for {@code TEX_BEAM_GLOW}. */
    public static void drawBeamRibbon(MultiBufferSource buffers, boolean additive, Matrix4f pose, Vec3 camPos,
                                      Vec3 from, Vec3 to, float halfWidth, int rgbStart, int rgbEnd, float alpha) {
        drawBeamRibbon(buffers, TaRenderTypes.TEX_BEAM_GLOW, additive, pose, camPos, from, to, halfWidth,
                rgbStart, rgbEnd, alpha);
    }

    /** Continuous rising spiral ribbon around (cx, baseY..baseY+height, cz). */
    public static void drawSpiralRibbon(MultiBufferSource buffers, boolean additive, Matrix4f pose, Vec3 camPos,
                                        double cx, double baseY, double cz, float radius, float height,
                                        float turns, float phaseRad, float halfWidth, int rgbBot, int rgbTop,
                                        float alpha) {
        int segs = 18;
        Vec3 prev = null;
        for (int i = 0; i <= segs; i++) {
            float f = (float) i / segs;
            double ang = phaseRad + f * Math.PI * 2.0 * turns;
            double rad = radius * (1.0 - 0.12 * f);
            Vec3 curr = new Vec3(cx + Math.cos(ang) * rad, baseY + height * f, cz + Math.sin(ang) * rad);
            if (prev != null) {
                float env = Mth.sin(f * (float) Math.PI);
                int c0 = lerpColor(rgbBot, rgbTop, (float) (i - 1) / segs);
                int c1 = lerpColor(rgbBot, rgbTop, f);
                drawBeamRibbon(buffers, additive, pose, camPos, prev, curr,
                        halfWidth * (0.35f + 0.65f * env), c0, c1, alpha * env);
            }
            prev = curr;
        }
    }

    // ------------------------------------------------------------------ Arknights 3D Geometry Primitives

    /**
     * Draws a sharp, faceted 3D Originium octahedron crystal (Pass 1 shaded translucent body +
     * Pass 2 glowing rim facets + optional bright edge highlights).
     */
    public static void drawOctahedron(MultiBufferSource buffers, Matrix4f pose, Vec3 camPos,
                                      Vec3 center, float radiusXZ, float radiusY, float rotY,
                                      int darkBodyRgb, int brightEdgeRgb, float alpha) {
        if (alpha <= 0.005f || radiusXZ <= 0.005f || radiusY <= 0.005f) {
            return;
        }
        Vec3 top = center.add(0.0, radiusY, 0.0);
        Vec3 bot = center.add(0.0, -radiusY, 0.0);
        Vec3[] eq = new Vec3[4];
        for (int i = 0; i < 4; i++) {
            double ang = rotY + Math.PI * 0.5 * i;
            eq[i] = new Vec3(center.x + Math.cos(ang) * radiusXZ, center.y, center.z + Math.sin(ang) * radiusXZ);
        }

        // Pass 1: shaded solid translucent faces (alternating brightness for crisp Originium facet look)
        VertexConsumer baseVc = buffers.getBuffer(TaRenderTypes.solidTranslucent());
        for (int i = 0; i < 4; i++) {
            Vec3 a = eq[i];
            Vec3 b = eq[(i + 1) & 3];
            int upperCol = (i % 2 == 0) ? lerpColor(darkBodyRgb, brightEdgeRgb, 0.35f) : darkBodyRgb;
            int lowerCol = (i % 2 == 0) ? lerpColor(0x090C12, darkBodyRgb, 0.72f) : lerpColor(0x06080D, darkBodyRgb, 0.55f);
            solidTri(baseVc, pose, top, a, b, upperCol, alpha * 0.82f);
            solidTri(baseVc, pose, bot, b, a, lowerCol, alpha * 0.86f);
        }

        // Pass 2: glowing additive sheen on upper facets + crisp bright crystal edges
        VertexConsumer addVc = buffers.getBuffer(TaRenderTypes.solidAdditive());
        for (int i = 0; i < 4; i++) {
            Vec3 a = eq[i];
            Vec3 b = eq[(i + 1) & 3];
            solidTri(addVc, pose, top, a, b, brightEdgeRgb, alpha * (i % 2 == 0 ? 0.38f : 0.20f));
            solidTri(addVc, pose, bot, b, a, brightEdgeRgb, alpha * 0.16f);
        }

        float edgeW = Math.max(0.018f, radiusXZ * 0.13f);
        for (int i = 0; i < 4; i++) {
            Vec3 a = eq[i];
            Vec3 b = eq[(i + 1) & 3];
            drawBeamRibbon(buffers, true, pose, camPos, top, a, edgeW, 0xFFFFFF, brightEdgeRgb, alpha * 0.92f);
            drawBeamRibbon(buffers, true, pose, camPos, bot, a, edgeW * 0.85f, brightEdgeRgb, darkBodyRgb, alpha * 0.75f);
            drawBeamRibbon(buffers, true, pose, camPos, a, b, edgeW * 0.95f, brightEdgeRgb, 0xFFFFFF, alpha * 0.88f);
        }
    }

    /**
     * Draws a sharp 4-sided 3D crystal spire erupting from {@code base} along {@code axisDir}.
     */
    public static void drawCrystalSpike(MultiBufferSource buffers, Matrix4f pose, Vec3 camPos,
                                        Vec3 base, Vec3 axisDir, float length, float baseRadius,
                                        int darkRgb, int brightRgb, float alpha) {
        if (alpha <= 0.005f || length <= 0.01f || baseRadius <= 0.005f) {
            return;
        }
        Vec3 dir = axisDir.lengthSqr() > 1.0e-6 ? axisDir.normalize() : new Vec3(0.0, 1.0, 0.0);
        Vec3 u = perpendicular(dir);
        Vec3 v = u.cross(dir).normalize();
        Vec3 tip = base.add(dir.scale(length));
        Vec3 collarCenter = base.add(dir.scale(length * 0.22));

        Vec3[] ring = new Vec3[4];
        for (int i = 0; i < 4; i++) {
            double ang = Math.PI * 0.5 * i + Math.PI * 0.25;
            ring[i] = collarCenter.add(u.scale(Math.cos(ang) * baseRadius)).add(v.scale(Math.sin(ang) * baseRadius));
        }

        VertexConsumer baseVc = buffers.getBuffer(TaRenderTypes.solidTranslucent());
        VertexConsumer addVc = buffers.getBuffer(TaRenderTypes.solidAdditive());
        for (int i = 0; i < 4; i++) {
            Vec3 a = ring[i];
            Vec3 b = ring[(i + 1) & 3];
            int shade = (i % 2 == 0) ? lerpColor(darkRgb, brightRgb, 0.30f) : darkRgb;
            solidTri(baseVc, pose, tip, a, b, shade, alpha * 0.80f);
            solidTri(baseVc, pose, base, b, a, lerpColor(0x060A12, darkRgb, 0.7f), alpha * 0.75f);
            solidTri(addVc, pose, tip, a, b, brightRgb, alpha * (i % 2 == 0 ? 0.42f : 0.22f));
        }

        float edgeW = Math.max(0.025f, baseRadius * 0.18f);
        for (int i = 0; i < 4; i++) {
            drawBeamRibbon(buffers, true, pose, camPos, ring[i], tip, edgeW, brightRgb, 0xFFFFFF, alpha * 0.85f);
        }
    }

    /**
     * Draws a procedural swept arc ribbon (ideal for huge, razor-sharp Liberator golden waves or
     * Reaper scythe arcs with crisp control over inner/outer radius and sweep angle).
     */
    public static void drawArcRibbon(MultiBufferSource buffers, ResourceLocation tex, boolean additive,
                                     Matrix4f pose, Vec3 center, Vec3 axisU, Vec3 axisV,
                                     float innerR, float outerR, float startAngleRad, float sweepRad,
                                     int segments, int rgbTail, int rgbHead, float alpha) {
        if (alpha <= 0.005f || segments < 2 || outerR <= innerR) {
            return;
        }
        VertexConsumer vc = buffers.getBuffer(TaRenderTypes.of(tex, additive));
        for (int i = 0; i < segments; i++) {
            float f0 = (float) i / segments;
            float f1 = (float) (i + 1) / segments;
            float a0 = startAngleRad + sweepRad * f0;
            float a1 = startAngleRad + sweepRad * f1;

            // Taper width cleanly at tail (f=0) and tip (f=1), thickest near cutting head (f~0.75)
            float w0 = arcTaper(f0);
            float w1 = arcTaper(f1);
            float in0 = outerR - (outerR - innerR) * w0;
            float in1 = outerR - (outerR - innerR) * w1;

            Vec3 dir0 = axisU.scale(Mth.cos(a0)).add(axisV.scale(Mth.sin(a0)));
            Vec3 dir1 = axisU.scale(Mth.cos(a1)).add(axisV.scale(Mth.sin(a1)));

            Vec3 pIn0 = center.add(dir0.scale(in0));
            Vec3 pOut0 = center.add(dir0.scale(outerR));
            Vec3 pOut1 = center.add(dir1.scale(outerR));
            Vec3 pIn1 = center.add(dir1.scale(in1));

            int col0 = lerpColor(rgbTail, rgbHead, f0);
            int col1 = lerpColor(rgbTail, rgbHead, f1);
            float alpha0 = alpha * (0.15f + 0.85f * Mth.sin(f0 * (float) Math.PI));
            float alpha1 = alpha * (0.15f + 0.85f * Mth.sin(f1 * (float) Math.PI));

            int r0 = (col0 >> 16) & 0xFF, g0 = (col0 >> 8) & 0xFF, b0 = col0 & 0xFF, al0 = clampByte(alpha0);
            int r1 = (col1 >> 16) & 0xFF, g1 = (col1 >> 8) & 0xFF, b1 = col1 & 0xFF, al1 = clampByte(alpha1);

            vtx(vc, pose, (float) pIn0.x, (float) pIn0.y, (float) pIn0.z, r0, g0, b0, al0, f0, 0f);
            vtx(vc, pose, (float) pOut0.x, (float) pOut0.y, (float) pOut0.z, r0, g0, b0, al0, f0, 1f);
            vtx(vc, pose, (float) pOut1.x, (float) pOut1.y, (float) pOut1.z, r1, g1, b1, al1, f1, 1f);
            vtx(vc, pose, (float) pIn1.x, (float) pIn1.y, (float) pIn1.z, r1, g1, b1, al1, f1, 0f);
        }
    }

    private static float arcTaper(float f) {
        // Peak thickness around f=0.72 so the leading blade edge feels razor-sharp and sweeping
        if (f < 0.72f) {
            return 0.12f + 0.88f * (f / 0.72f);
        }
        return 1.0f - 0.82f * ((f - 0.72f) / 0.28f);
    }

    /**
     * Draws a curved cylindrical holographic tactical panel floating at {@code radius} around {@code center}.
     * Used for Guardian floating hexagonal armor panels and Phalanx orbiting shields.
     */
    public static void drawCurvedPanel(MultiBufferSource buffers, ResourceLocation tex, boolean additive,
                                       Matrix4f pose, double cx, double cy, double cz, float radius,
                                       float halfHeight, float centerAngleRad, float arcSpanRad,
                                       int segments, int rgbBot, int rgbTop, float alpha) {
        if (alpha <= 0.005f || segments < 1 || radius <= 0.05f) {
            return;
        }
        VertexConsumer vc = buffers.getBuffer(TaRenderTypes.of(tex, additive));
        int rb = (rgbBot >> 16) & 0xFF, gb = (rgbBot >> 8) & 0xFF, bb = rgbBot & 0xFF;
        int rt = (rgbTop >> 16) & 0xFF, gt = (rgbTop >> 8) & 0xFF, bt = rgbTop & 0xFF;
        float start = centerAngleRad - arcSpanRad * 0.5f;
        float y0 = (float) (cy - halfHeight);
        float y1 = (float) (cy + halfHeight);

        for (int i = 0; i < segments; i++) {
            float u0 = (float) i / segments;
            float u1 = (float) (i + 1) / segments;
            float a0 = start + arcSpanRad * u0;
            float a1 = start + arcSpanRad * u1;

            float x0 = (float) (cx + Mth.cos(a0) * radius);
            float z0 = (float) (cz + Mth.sin(a0) * radius);
            float x1 = (float) (cx + Mth.cos(a1) * radius);
            float z1 = (float) (cz + Mth.sin(a1) * radius);

            // Soften vertical side edges slightly so panels look cleanly projected
            float edge0 = Mth.sin(u0 * (float) Math.PI);
            float edge1 = Mth.sin(u1 * (float) Math.PI);
            int al0 = clampByte(alpha * (0.35f + 0.65f * edge0));
            int al1 = clampByte(alpha * (0.35f + 0.65f * edge1));

            vtx(vc, pose, x0, y0, z0, rb, gb, bb, al0, u0, 0f);
            vtx(vc, pose, x1, y0, z1, rb, gb, bb, al1, u1, 0f);
            vtx(vc, pose, x1, y1, z1, rt, gt, bt, al1, u1, 1f);
            vtx(vc, pose, x0, y1, z0, rt, gt, bt, al0, u0, 1f);
        }
    }

    /** Draws a 3D hemispherical dome mesh mapped with {@code tex}. */
    public static void drawDomeMesh(MultiBufferSource buffers, ResourceLocation tex, boolean additive,
                                    Matrix4f pose, double cx, double baseY, double cz, float radius,
                                    float height, int rgbBot, int rgbTop, float alpha, float rotRad) {
        if (alpha <= 0.005f || radius <= 0.01f) {
            return;
        }
        int stacks = 6;
        int slices = 16;
        VertexConsumer vc = buffers.getBuffer(TaRenderTypes.of(tex, additive));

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

    // ------------------------------------------------------------------ Vertex Helpers

    private static void vtx(VertexConsumer vc, Matrix4f pose, float x, float y, float z,
                            int r, int g, int b, int a, float u, float v) {
        vc.vertex(pose, x, y, z).color(r, g, b, a).uv(u, v).uv2(LightTexture.FULL_BRIGHT).endVertex();
    }

    private static void solidTri(VertexConsumer vc, Matrix4f pose, Vec3 p0, Vec3 p1, Vec3 p2, int rgb, float alpha) {
        int r = (rgb >> 16) & 0xFF;
        int g = (rgb >> 8) & 0xFF;
        int b = rgb & 0xFF;
        int a = clampByte(alpha);
        vc.vertex(pose, (float) p0.x, (float) p0.y, (float) p0.z).color(r, g, b, a).endVertex();
        vc.vertex(pose, (float) p1.x, (float) p1.y, (float) p1.z).color(r, g, b, a).endVertex();
        vc.vertex(pose, (float) p2.x, (float) p2.y, (float) p2.z).color(r, g, b, a).endVertex();
        // Degenerate 4th vertex so every solid face batches cleanly in VertexFormat.Mode.QUADS.
        vc.vertex(pose, (float) p2.x, (float) p2.y, (float) p2.z).color(r, g, b, a).endVertex();
    }
}
