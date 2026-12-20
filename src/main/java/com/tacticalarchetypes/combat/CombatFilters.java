package com.tacticalarchetypes.combat;

import com.tacticalarchetypes.enchant.TaDamageTypes;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.damagesource.DamageTypes;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.AbstractArrow;

/** Hit qualification shared by the ledger and the handlers. */
public final class CombatFilters {

    private CombatFilters() {
    }

    /**
     * Direct melee hit by {@code p}: vanilla {@code player_attack}, direct entity and causing entity both the
     * player, and never one of our secondary damage types. Sweep attacks count (they are player_attack with the
     * player as direct entity).
     */
    public static boolean isDirectMelee(DamageSource source, Player p) {
        return p != null && source != null
                && source.is(DamageTypes.PLAYER_ATTACK) && !TaDamageTypes.isSecondary(source)
                && source.getDirectEntity() == p && source.getEntity() == p;
    }

    /** Returns the attacking {@link ServerPlayer} for a direct melee hit, otherwise {@code null}. */
    public static ServerPlayer directMeleePlayer(DamageSource source) {
        if (source == null || !source.is(DamageTypes.PLAYER_ATTACK) || TaDamageTypes.isSecondary(source)) {
            return null;
        }
        if (source.getDirectEntity() == null || source.getDirectEntity() != source.getEntity()) {
            return null;
        }
        return source.getEntity() instanceof ServerPlayer player ? player : null;
    }

    /** Vanilla arrow damage whose direct entity is an arrow (tipped arrows included). */
    public static boolean isArrowHit(DamageSource source) {
        return source != null && source.getDirectEntity() instanceof AbstractArrow && source.is(DamageTypes.ARROW);
    }

    /** The {@link ServerPlayer} that fired the arrow, or {@code null} when this is not an arrow hit by a player. */
    public static ServerPlayer arrowShooter(DamageSource source) {
        if (isArrowHit(source) && source.getDirectEntity() instanceof AbstractArrow arrow
                && arrow.getOwner() instanceof ServerPlayer shooter) {
            return shooter;
        }
        return null;
    }
}
