package com.tacticalarchetypes.combat;

import com.tacticalarchetypes.enchant.TaDamageTypes;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.damagesource.DamageTypes;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.AbstractArrow;

/** Hit qualification shared by the ledger and the handlers (Forge 1.20.1). */
public final class CombatFilters {

    private CombatFilters() {
    }

    public static boolean isDirectMelee(DamageSource source, Player p) {
        return p != null && source != null
                && source.is(DamageTypes.PLAYER_ATTACK) && !TaDamageTypes.isSecondary(source)
                && source.getDirectEntity() == p && source.getEntity() == p;
    }

    public static ServerPlayer directMeleePlayer(DamageSource source) {
        if (source == null || !source.is(DamageTypes.PLAYER_ATTACK) || TaDamageTypes.isSecondary(source)) {
            return null;
        }
        if (source.getDirectEntity() == null || source.getDirectEntity() != source.getEntity()) {
            return null;
        }
        return source.getEntity() instanceof ServerPlayer player ? player : null;
    }

    public static boolean isArrowHit(DamageSource source) {
        return source != null && source.getDirectEntity() instanceof AbstractArrow && source.is(DamageTypes.ARROW);
    }

    public static ServerPlayer arrowShooter(DamageSource source) {
        if (isArrowHit(source) && source.getDirectEntity() instanceof AbstractArrow arrow
                && arrow.getOwner() instanceof ServerPlayer shooter) {
            return shooter;
        }
        return null;
    }
}
