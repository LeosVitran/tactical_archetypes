package com.tacticalarchetypes.client.vfx;

import com.tacticalarchetypes.network.VfxPayload;
import com.tacticalarchetypes.network.VfxType;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.world.phys.Vec3;

/**
 * Live client-side 3D VFX instance animated smoothly across frames with {@code partialTick}.
 */
public final class ActiveVfx {

    private static final double TRAIL_SPACING = 0.375;
    private static final int MAX_TRAIL_POINTS = 16;

    public final VfxType type;
    public double x1, y1, z1;
    public double x2, y2, z2;
    public float radius;
    public float yaw;
    public int colorA;
    public int colorB;
    public int durationTicks;
    public int entityId;
    public int extraInt;
    public int ageTicks;
    public int totalTicks;
    public final long seed;
    public final List<Vec3> trail;
    public boolean everAttached;
    public int detachedAge = -1;

    public ActiveVfx(VfxPayload payload, long seed) {
        this.type = payload.vfxType();
        this.seed = seed;
        this.trail = this.type == VfxType.MYSTIC_ARROW_TRAIL ? new ArrayList<>(MAX_TRAIL_POINTS) : null;
        apply(payload, false);
        if (this.trail != null) {
            this.trail.add(new Vec3(this.x1, this.y1, this.z1));
        }
    }

    /** Refreshes a continuous entity-bound aura without resetting its spin phase. */
    public void refresh(VfxPayload payload) {
        apply(payload, true);
    }

    private void apply(VfxPayload payload, boolean keepTotal) {
        this.x1 = payload.x1();
        this.y1 = payload.y1();
        this.z1 = payload.z1();
        this.x2 = payload.x2();
        this.y2 = payload.y2();
        this.z2 = payload.z2();
        this.radius = payload.radius();
        this.yaw = payload.yaw();
        this.colorA = payload.colorA();
        this.colorB = payload.colorB();
        this.durationTicks = Math.max(1, payload.durationTicks());
        this.entityId = payload.entityId();
        this.extraInt = payload.extraInt();
        this.ageTicks = 0;
        if (!keepTotal) {
            this.totalTicks = 0;
        }
    }

    public boolean tick() {
        ageTicks++;
        totalTicks++;
        if (detachedAge >= 0 && ageTicks - detachedAge >= 7) {
            return true;
        }
        return ageTicks >= durationTicks;
    }

    /** Normalized lifetime progress in [0, 1]. */
    public float progress(float partialTick) {
        return Math.max(0.0f, Math.min(1.0f, (ageTicks + partialTick) / (float) Math.max(1, durationTicks)));
    }

    /** Fade in once from spawn, then fade out only when the server stops refreshing the aura. */
    public float envelope(float progress, float fadeIn, float fadeOut) {
        float sinceSpawn = progress + (totalTicks - ageTicks) / (float) durationTicks;
        float in = fadeIn > 0 ? sinceSpawn / fadeIn : 1;
        float out = fadeOut > 0 ? (1 - progress) / fadeOut : 1;
        float alpha = VfxPrimitives.clamp01(Math.min(in, out));
        return alpha * alpha * (3 - 2 * alpha);
    }

    /** Sample by distance so low and high frame rates leave the same length of ribbon. */
    public void recordTrailPoint(Vec3 point) {
        if (trail == null) {
            return;
        }
        Vec3 last = trail.get(trail.size() - 1);
        double distance = last.distanceTo(point);
        if (distance > MAX_TRAIL_POINTS * TRAIL_SPACING * 2) {
            // A tracking correction must not draw a beam across the entire gap.
            trail.clear();
            trail.add(point);
            return;
        }
        int steps = (int) (distance / TRAIL_SPACING);
        for (int i = 1; i <= steps; i++) {
            if (trail.size() == MAX_TRAIL_POINTS) {
                trail.remove(0);
            }
            trail.add(last.lerp(point, i * TRAIL_SPACING / distance));
        }
    }

    /** Continuous elapsed seconds (uninterrupted across aura refreshes, ideal for rotation). */
    public float elapsedSeconds(float partialTick) {
        return (totalTicks + partialTick) / 20.0f;
    }
}
