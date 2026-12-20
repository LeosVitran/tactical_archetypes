package com.tacticalarchetypes.ally;

import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.OwnableEntity;
import net.minecraft.world.entity.TamableAnimal;
import net.minecraft.world.entity.animal.horse.AbstractHorse;
import net.minecraft.world.entity.decoration.ArmorStand;
import net.minecraft.world.entity.player.Player;

/**
 * Target filter for offensive secondary effects (Phalanx Caster burst, Chain Caster bounce, Reaper splash).
 *
 * <p>Allows damaging any living entity except:
 * <ul>
 *   <li>the caster themselves, dead/dying, spectator, invulnerable, or marker armor stands;</li>
 *   <li>tamed/owned pets and mounts ({@link TamableAnimal#isTame()}, owned {@link AbstractHorse} /
 *       {@link OwnableEntity}) and entities tagged {@code #tactical_archetypes:allies};</li>
 *   <li>creative/spectator players, and players with friendly fire / PvP disabled relative to the caster
 *       ({@link Player#canHarmPlayer(Player)}).</li>
 * </ul>
 * </p>
 */
public final class TargetFilters {

    private TargetFilters() {
    }

    /** Pure decision helper for unit testing without Minecraft entities. */
    public static boolean isDamageableTarget(boolean self, boolean alive, boolean deadOrDying, boolean spectator,
                                             boolean invulnerable, boolean marker, boolean isPlayer,
                                             boolean creativePlayer, boolean canHarmPlayer, boolean protectedPetOrPartner) {
        if (self || !alive || deadOrDying || spectator || invulnerable || marker) {
            return false;
        }
        if (isPlayer) {
            return !creativePlayer && canHarmPlayer;
        }
        return !protectedPetOrPartner;
    }

    /** True when the entity is a tamed/owned pet, owned mount, or tagged ally partner. */
    public static boolean isProtectedPetOrPartner(LivingEntity candidate) {
        if (candidate == null) {
            return false;
        }
        if (AllyResolver.isTaggedPartner(candidate)) {
            return true;
        }
        if (candidate instanceof TamableAnimal tamable && tamable.isTame()) {
            return true;
        }
        if (candidate instanceof AbstractHorse horse && horse.getOwnerUUID() != null) {
            return true;
        }
        return candidate instanceof OwnableEntity ownable && ownable.getOwnerUUID() != null;
    }

    public static boolean isEnemy(Player caster, LivingEntity candidate) {
        if (candidate == null) {
            return false;
        }
        boolean self = candidate == caster || (caster != null && caster.getUUID().equals(candidate.getUUID()));
        boolean marker = candidate instanceof ArmorStand stand && stand.isMarker();
        boolean isPlayer = candidate instanceof Player;
        boolean creativePlayer = candidate instanceof Player other && other.isCreative();
        boolean canHarm = true;
        if (candidate instanceof Player other && caster != null) {
            canHarm = caster.canHarmPlayer(other) && other.canHarmPlayer(caster);
        }
        boolean protectedPet = !isPlayer && isProtectedPetOrPartner(candidate);
        return isDamageableTarget(self, candidate.isAlive(), candidate.isDeadOrDying(), candidate.isSpectator(),
                candidate.isInvulnerable(), marker, isPlayer, creativePlayer, canHarm, protectedPet);
    }
}
