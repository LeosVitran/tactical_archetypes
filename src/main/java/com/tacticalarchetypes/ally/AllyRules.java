package com.tacticalarchetypes.ally;

/**
 * Pure ally/target rules, independent of Minecraft classes so every policy combination is unit-testable.
 * {@code AllyResolver} feeds these functions from live entities and config.
 */
public final class AllyRules {

    private AllyRules() {
    }

    /**
     * Player-vs-player ally rule. The caster is never returned as an ally here ({@code self} always false).
     *
     * @param policy       configured policy
     * @param self         candidate is the caster
     * @param otherHasTeam candidate belongs to some team
     * @param sameTeam     candidate and caster both belong to the same non-null team
     */
    public static boolean isAllyPlayer(AllyPolicy policy, boolean self, boolean otherHasTeam, boolean sameTeam) {
        return isAllyPlayer(policy, self, otherHasTeam, sameTeam, true);
    }

    /**
     * Player-vs-player ally rule with friendly-fire awareness.
     *
     * <p>Under {@link AllyPolicy#SMART}, another player counts as an ally if they are teamless, on the same team,
     * or cannot be harmed by the caster (e.g. PvP disabled or team friendly fire disabled).</p>
     */
    public static boolean isAllyPlayer(AllyPolicy policy, boolean self, boolean otherHasTeam, boolean sameTeam, boolean canHarm) {
        if (self || policy == null) {
            return false;
        }
        return switch (policy) {
            case SMART -> !otherHasTeam || sameTeam || !canHarm;
            case ALL_PLAYERS -> true;
            case TEAM_ONLY -> sameTeam;
            case PETS_ONLY -> false;
        };
    }

    /**
     * Pet/partner rule.
     *
     * @param healPets       allies.healPets (only gates ownership based pets; tagged partners always count)
     * @param taggedPartner  entity type is in {@code #tactical_archetypes:allies}
     * @param ownerMatches   owner UUID equals the caster UUID
     * @param tameOrHorse    tamed TamableAnimal, or an AbstractHorse with an owner
     */
    public static boolean isAllyPet(boolean healPets, boolean taggedPartner, boolean ownerMatches, boolean tameOrHorse) {
        if (taggedPartner) {
            return true;
        }
        return healPets && ownerMatches && tameOrHorse;
    }

    /**
     * Whether a living entity is a valid support target at all: alive, not dying, not a spectator, not
     * invulnerable, and not a creative player.
     */
    public static boolean isValidTarget(boolean alive, boolean deadOrDying, boolean spectator, boolean invulnerable,
                                        boolean player, boolean creative) {
        return alive && !deadOrDying && !spectator && !invulnerable && !(player && creative);
    }

    /** Healing requires a wound that is not already full. */
    public static boolean needsHealing(float health, float maxHealth) {
        return health < maxHealth;
    }

    /**
     * Complete heal-target decision (Incantation Medic). The caster is never healable, the target must be valid
     * and wounded and must not be under the external-healing block; otherwise the player or pet rule decides.
     * Tagged partners are never players in practice; the player branch takes precedence for Player instances.
     */
    public static boolean isHealableTarget(AllyPolicy policy, boolean healPets, boolean self, boolean candidateIsPlayer,
                                           boolean otherHasTeam, boolean sameTeam, boolean tagged, boolean ownerMatches,
                                           boolean tameOrHorse, boolean validTarget, boolean wounded, boolean fasting) {
        return isHealableTarget(policy, healPets, self, candidateIsPlayer, otherHasTeam, sameTeam, true,
                tagged, ownerMatches, tameOrHorse, validTarget, wounded, fasting);
    }

    public static boolean isHealableTarget(AllyPolicy policy, boolean healPets, boolean self, boolean candidateIsPlayer,
                                           boolean otherHasTeam, boolean sameTeam, boolean canHarm, boolean tagged,
                                           boolean ownerMatches, boolean tameOrHorse, boolean validTarget,
                                           boolean wounded, boolean fasting) {
        if (self || !validTarget || !wounded || fasting) {
            return false;
        }
        if (candidateIsPlayer) {
            return isAllyPlayer(policy, false, otherHasTeam, sameTeam, canHarm);
        }
        return isAllyPet(healPets, tagged, ownerMatches, tameOrHorse);
    }

    /**
     * Complete shield-target decision (Guardian). The caster is included when he is a valid target; other
     * targets follow the ally rules, need not be wounded and may be fasting (absorption is not healing).
     */
    public static boolean isShieldableTarget(AllyPolicy policy, boolean healPets, boolean self, boolean candidateIsPlayer,
                                             boolean otherHasTeam, boolean sameTeam, boolean tagged, boolean ownerMatches,
                                             boolean tameOrHorse, boolean validTarget) {
        return isShieldableTarget(policy, healPets, self, candidateIsPlayer, otherHasTeam, sameTeam, true,
                tagged, ownerMatches, tameOrHorse, validTarget);
    }

    public static boolean isShieldableTarget(AllyPolicy policy, boolean healPets, boolean self, boolean candidateIsPlayer,
                                             boolean otherHasTeam, boolean sameTeam, boolean canHarm, boolean tagged,
                                             boolean ownerMatches, boolean tameOrHorse, boolean validTarget) {
        if (!validTarget) {
            return false;
        }
        if (self) {
            return true;
        }
        if (candidateIsPlayer) {
            return isAllyPlayer(policy, false, otherHasTeam, sameTeam, canHarm);
        }
        return isAllyPet(healPets, tagged, ownerMatches, tameOrHorse);
    }
}
