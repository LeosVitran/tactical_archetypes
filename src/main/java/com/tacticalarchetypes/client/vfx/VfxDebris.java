package com.tacticalarchetypes.client.vfx;

import java.util.List;
import java.util.Random;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;
import com.mojang.math.Matrix4f;

/**
 * Purely client-side local debris/shard/cross/spark particles spawned automatically when a
 * {@code VfxPayload} arrives — zero extra network traffic, huge Arknights-style kinetic punch.
 */
public final class VfxDebris {

    public enum Kind {
        RHOMBUS,
        CROSS,
        SPARK,
        EMBER
    }

    public final Kind kind;
    public double x, y, z;
    public double xo, yo, zo;
    public double vx, vy, vz;
    public final float drag;
    public final float gravity;
    public final float baseSize;
    public float rot;
    public final float rotSpeed;
    public final int darkRgb;
    public final int brightRgb;
    public final int maxTicks;
    public int ageTicks;

    public VfxDebris(Kind kind, double x, double y, double z, double vx, double vy, double vz,
                     float drag, float gravity, float baseSize, float rot, float rotSpeed,
                     int darkRgb, int brightRgb, int maxTicks) {
        this.kind = kind;
        this.x = this.xo = x;
        this.y = this.yo = y;
        this.z = this.zo = z;
        this.vx = vx;
        this.vy = vy;
        this.vz = vz;
        this.drag = drag;
        this.gravity = gravity;
        this.baseSize = baseSize;
        this.rot = rot;
        this.rotSpeed = rotSpeed;
        this.darkRgb = darkRgb;
        this.brightRgb = brightRgb;
        this.maxTicks = Math.max(2, maxTicks);
    }

    /** Advances one client tick; returns true when expired. */
    public boolean tick() {
        xo = x;
        yo = y;
        zo = z;
        x += vx;
        y += vy;
        z += vz;
        vx *= drag;
        vy = vy * drag - gravity;
        vz *= drag;
        rot += rotSpeed;
        ageTicks++;
        return ageTicks >= maxTicks;
    }

    public void render(float pt, float intensity, Matrix4f pose, MultiBufferSource buffers,
                       Vec3 camPos, Vec3 camRight, Vec3 camUp) {
        float t = VfxPrimitives.clamp01((ageTicks + pt) / (float) maxTicks);
        float alpha = VfxPrimitives.smoothEnvelope(t, 0.10f, 0.45f) * intensity;
        if (alpha <= 0.01f) {
            return;
        }
        double rx = Mth.lerp(pt, xo, x);
        double ry = Mth.lerp(pt, yo, y);
        double rz = Mth.lerp(pt, zo, z);
        Vec3 pos = new Vec3(rx, ry, rz);

        float scale = baseSize * (0.55f + 0.55f * VfxPrimitives.fastSnap(Math.min(1.0f, t * 2.5f))) * (1.0f - t * 0.45f);
        float rRot = rot + rotSpeed * pt;

        switch (kind) {
            case RHOMBUS -> {
                if (darkRgb >= 0) {
                    VfxPrimitives.drawBillboardQuad(buffers, TaRenderTypes.TEX_RHOMBUS_CRYSTAL, false, pose,
                            pos, camRight, camUp, scale * 1.15f, rRot, darkRgb, alpha * 0.72f);
                }
                VfxPrimitives.drawBillboardQuad(buffers, TaRenderTypes.TEX_RHOMBUS_CRYSTAL, true, pose,
                        pos, camRight, camUp, scale, rRot, brightRgb, alpha * 0.95f);
            }
            case CROSS -> {
                // Arknights medic crisp upright '+' cross (never spins wildly)
                if (darkRgb >= 0) {
                    VfxPrimitives.drawBillboardQuad(buffers, TaRenderTypes.TEX_HEAL_CROSS, false, pose,
                            pos, camRight, camUp, scale * 1.12f, 0.0f, darkRgb, alpha * 0.55f);
                }
                VfxPrimitives.drawBillboardQuad(buffers, TaRenderTypes.TEX_HEAL_CROSS, true, pose,
                        pos, camRight, camUp, scale, 0.0f, brightRgb, alpha * 0.95f);
            }
            case SPARK -> {
                Vec3 vel = new Vec3(vx, vy, vz);
                if (vel.lengthSqr() > 1.0e-5) {
                    Vec3 tail = pos.subtract(vel.normalize().scale(scale * 3.2));
                    if (darkRgb >= 0) {
                        VfxPrimitives.drawBeamRibbon(buffers, false, pose, camPos, tail, pos,
                                scale * 0.36f, darkRgb, darkRgb, alpha * 0.6f);
                    }
                    VfxPrimitives.drawBeamRibbon(buffers, true, pose, camPos, tail, pos,
                            scale * 0.24f, brightRgb, 0xFFFFFF, alpha);
                } else {
                    VfxPrimitives.drawBillboardQuad(buffers, TaRenderTypes.TEX_RHOMBUS_CRYSTAL, true, pose,
                            pos, camRight, camUp, scale * 0.7f, rRot, brightRgb, alpha);
                }
            }
            case EMBER -> {
                ResourceLocation tex = TaRenderTypes.TEX_RHOMBUS_CRYSTAL;
                if (darkRgb >= 0) {
                    VfxPrimitives.drawBillboardQuad(buffers, tex, false, pose,
                            pos, camRight, camUp, scale * 1.2f, rRot, darkRgb, alpha * 0.55f);
                }
                VfxPrimitives.drawBillboardQuad(buffers, tex, true, pose,
                        pos, camRight, camUp, scale * 0.85f, rRot, brightRgb, alpha * 0.9f);
            }
        }
    }

    // ------------------------------------------------------------------ Burst Spawners

    public static void addBounded(List<VfxDebris> pool, int maxPool, VfxDebris item) {
        if (pool.size() >= maxPool) {
            pool.remove(0);
        }
        pool.add(item);
    }

    /** Radial burst of Originium rhombus shards that explode fast then brake into a graceful hover. */
    public static void spawnCrystalBurst(List<VfxDebris> pool, int maxPool, Random rng,
                                         double cx, double cy, double cz, int count, float spreadR,
                                         float speed, float size, int darkRgb, int brightRgb, int ticks) {
        for (int i = 0; i < count; i++) {
            double ang = rng.nextDouble() * Math.PI * 2.0;
            double elev = (rng.nextDouble() - 0.25) * 1.1;
            double ox = Math.cos(ang) * spreadR * rng.nextDouble();
            double oz = Math.sin(ang) * spreadR * rng.nextDouble();
            double oy = (rng.nextDouble() - 0.2) * spreadR * 0.6;
            double spd = speed * (0.55 + 0.75 * rng.nextDouble());
            double vx = Math.cos(ang) * Math.cos(elev) * spd;
            double vy = Math.sin(elev) * spd + 0.03;
            double vz = Math.sin(ang) * Math.cos(elev) * spd;
            float s = size * (0.65f + 0.7f * rng.nextFloat());
            float rot = rng.nextFloat() * 6.283f;
            float rotSpd = (rng.nextFloat() - 0.5f) * 0.28f;
            int life = ticks + rng.nextInt(Math.max(2, ticks / 2));
            addBounded(pool, maxPool, new VfxDebris(Kind.RHOMBUS, cx + ox, cy + oy, cz + oz,
                    vx, vy, vz, 0.82f, -0.004f, s, rot, rotSpd, darkRgb, brightRgb, life));
        }
    }

    /** Crisp directional sparks shearing away from a blade or lightning impact. */
    public static void spawnSlashSparks(List<VfxDebris> pool, int maxPool, Random rng,
                                        double cx, double cy, double cz, int count, float speed,
                                        float size, int darkRgb, int brightRgb, int ticks) {
        for (int i = 0; i < count; i++) {
            double ang = rng.nextDouble() * Math.PI * 2.0;
            double vy = (rng.nextDouble() - 0.35) * speed * 1.1;
            double horiz = speed * (0.6 + 0.7 * rng.nextDouble());
            double vx = Math.cos(ang) * horiz;
            double vz = Math.sin(ang) * horiz;
            float s = size * (0.7f + 0.6f * rng.nextFloat());
            int life = ticks + rng.nextInt(Math.max(2, ticks / 2));
            addBounded(pool, maxPool, new VfxDebris(Kind.SPARK, cx, cy, cz,
                    vx, vy, vz, 0.84f, 0.012f, s, 0.0f, 0.0f, darkRgb, brightRgb, life));
        }
    }

    /** Arknights medic signature rising '+' crosses around a healed entity. */
    public static void spawnRisingCrosses(List<VfxDebris> pool, int maxPool, Random rng,
                                          double cx, double baseY, double cz, int count, float radius,
                                          float size, int darkRgb, int brightRgb, int ticks) {
        for (int i = 0; i < count; i++) {
            double ang = rng.nextDouble() * Math.PI * 2.0;
            double dist = radius * (0.25 + 0.75 * rng.nextDouble());
            double ox = Math.cos(ang) * dist;
            double oz = Math.sin(ang) * dist;
            double oy = rng.nextDouble() * 1.1;
            double vy = 0.045 + 0.04 * rng.nextDouble();
            float s = size * (0.65f + 0.65f * rng.nextFloat());
            int life = ticks + rng.nextInt(Math.max(3, ticks / 2));
            addBounded(pool, maxPool, new VfxDebris(Kind.CROSS, cx + ox, baseY + oy, cz + oz,
                    ox * 0.02, vy, oz * 0.02, 0.94f, -0.003f, s, 0.0f, 0.0f, darkRgb, brightRgb, life));
        }
    }

    /** Slow rising glowing embers/rhombus motes for auras and ready states. */
    public static void spawnRisingEmbers(List<VfxDebris> pool, int maxPool, Random rng,
                                         double cx, double baseY, double cz, int count, float radius,
                                         float heightSpan, float size, int darkRgb, int brightRgb, int ticks) {
        for (int i = 0; i < count; i++) {
            double ang = rng.nextDouble() * Math.PI * 2.0;
            double dist = radius * (0.35 + 0.65 * rng.nextDouble());
            double ox = Math.cos(ang) * dist;
            double oz = Math.sin(ang) * dist;
            double oy = rng.nextDouble() * heightSpan;
            double vy = 0.035 + 0.035 * rng.nextDouble();
            float s = size * (0.65f + 0.65f * rng.nextFloat());
            float rot = rng.nextFloat() * 6.283f;
            float rotSpd = (rng.nextFloat() - 0.5f) * 0.14f;
            int life = ticks + rng.nextInt(Math.max(2, ticks / 2));
            addBounded(pool, maxPool, new VfxDebris(Kind.EMBER, cx + ox, baseY + oy, cz + oz,
                    (rng.nextDouble() - 0.5) * 0.02, vy, (rng.nextDouble() - 0.5) * 0.02,
                    0.95f, -0.002f, s, rot, rotSpd, darkRgb, brightRgb, life));
        }
    }
}
