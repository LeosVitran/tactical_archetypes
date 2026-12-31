package com.tacticalarchetypes.fx;

import com.tacticalarchetypes.network.TaNetwork;
import com.tacticalarchetypes.network.VfxPayload;
import com.tacticalarchetypes.network.VfxType;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;

/**
 * Server-side entry point for emitting custom 3D client-rendered VFX (synced via {@link TaNetwork}) and
 * sounds. Zero vanilla particles are used.
 */
public final class Fx {

    // Vibrant Arknights-inspired shared palette (RGB): deep dark bases + razor-sharp highlights.
    public static final int OBSIDIAN = 0x10131C;
    public static final int DARK_RED = 0x7A0918;
    public static final int CRIMSON = 0xE81C38;
    public static final int EMBER_RED = 0xFF4724;
    public static final int CHI_XIAO_DARK = 0x4A0814;
    public static final int CHI_XIAO_RED = 0xFF2842;
    public static final int DARK_GOLD = 0x5C3D0E;
    public static final int GOLD = 0xFFD447;
    public static final int WHITE_GOLD = 0xFFF3C4;
    public static final int ARCANE_DEEP = 0x0B2447;
    public static final int CYAN = 0x2CE8FF;
    public static final int BLUE = 0x2F7CFF;
    public static final int ICE_WHITE = 0xE8F8FF;
    public static final int HEAL_MINT = 0x45FF99;
    public static final int GREEN = 0x38F26C;
    public static final int VIOLET = 0xAC5CFF;
    public static final int DARK_VIOLET = 0x3B1261;

    private Fx() {
    }

    /** Emits a stationary or directional point 3D VFX at (x, y, z). */
    public static void vfx(ServerLevel level, VfxType type, double x, double y, double z,
                           float radius, float yaw, int colorA, int colorB, int durationTicks) {
        vfx(level, type, x, y, z, radius, yaw, colorA, colorB, durationTicks, 0);
    }

    /** Emits a stationary or directional point 3D VFX at (x, y, z) with an extra integer variant flag. */
    public static void vfx(ServerLevel level, VfxType type, double x, double y, double z,
                           float radius, float yaw, int colorA, int colorB, int durationTicks, int extraInt) {
        TaNetwork.sendNear(level, new VfxPayload(
                type.ordinal(), x, y, z, 0.0, 0.0, 0.0, radius, yaw, colorA, colorB, durationTicks, -1, extraInt));
    }

    /** Emits a 3D VFX with a secondary vector (e.g. look direction for a vertical magic circle). */
    public static void vfxDirected(ServerLevel level, VfxType type, Vec3 origin, Vec3 direction,
                                   float radius, int colorA, int colorB, int durationTicks) {
        TaNetwork.sendNear(level, new VfxPayload(
                type.ordinal(), origin.x, origin.y, origin.z, direction.x, direction.y, direction.z,
                radius, 0.0f, colorA, colorB, durationTicks, -1, 0));
    }

    /** Emits a 3D beam/arc/helix VFX connecting {@code from} and {@code to}. */
    public static void beam(ServerLevel level, VfxType type, Vec3 from, Vec3 to,
                            float radius, int colorA, int colorB, int durationTicks) {
        TaNetwork.sendNear(level, new VfxPayload(
                type.ordinal(), from.x, from.y, from.z, to.x, to.y, to.z,
                radius, 0.0f, colorA, colorB, durationTicks, -1, 0));
    }

    /** Emits a 3D VFX anchored to a moving entity (e.g. a projectile trail) with initial velocity vector. */
    public static void vfxEntity(ServerLevel level, VfxType type, Entity anchor, Vec3 velocity,
                                 float radius, int colorA, int colorB, int durationTicks, int extraInt) {
        if (anchor == null) {
            return;
        }
        Vec3 v = velocity != null ? velocity : Vec3.ZERO;
        TaNetwork.sendNear(level, new VfxPayload(
                type.ordinal(), anchor.getX(), anchor.getY(), anchor.getZ(), v.x, v.y, v.z,
                radius, anchor.getYRot(), colorA, colorB, durationTicks, anchor.getId(), extraInt));
    }

    /** Emits or refreshes a continuous entity-anchored 3D aura/dome/orb VFX that tracks {@code anchor}. */
    public static void aura(ServerLevel level, VfxType type, Entity anchor,
                            float radius, int colorA, int colorB, int durationTicks, int extraInt) {
        if (anchor == null) {
            return;
        }
        TaNetwork.sendNear(level, new VfxPayload(
                type.ordinal(), anchor.getX(), anchor.getY(), anchor.getZ(), 0.0, 0.0, 0.0,
                radius, anchor.getYRot(), colorA, colorB, durationTicks, anchor.getId(), extraInt));
    }

    /** Plays a sound at a position; {@code except} may be {@code null}. */
    public static void sound(ServerLevel level, Player except, double x, double y, double z, SoundEvent sound,
                             SoundSource source, float volume, float pitch) {
        level.playSound(except, x, y, z, sound, source, volume, pitch);
    }
}
