package com.tacticalarchetypes.ally;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import org.junit.jupiter.api.Test;

class AllyRulesTest {

    // ---------- player policy matrix ----------

    @Test
    void smartPolicyMatrix() {
        AllyPolicy p = AllyPolicy.SMART;
        assertFalse(AllyRules.isAllyPlayer(p, true, false, false), "self is never an ally");
        assertTrue(AllyRules.isAllyPlayer(p, false, false, false), "teamless other player counts");
        assertTrue(AllyRules.isAllyPlayer(p, false, true, true), "teammate counts");
        assertFalse(AllyRules.isAllyPlayer(p, false, true, false), "player of another team does not count");
    }

    @Test
    void allPlayersPolicyMatrix() {
        AllyPolicy p = AllyPolicy.ALL_PLAYERS;
        assertFalse(AllyRules.isAllyPlayer(p, true, true, true), "self is never an ally");
        assertTrue(AllyRules.isAllyPlayer(p, false, false, false));
        assertTrue(AllyRules.isAllyPlayer(p, false, true, true));
        assertTrue(AllyRules.isAllyPlayer(p, false, true, false));
    }

    @Test
    void teamOnlyPolicyMatrix() {
        AllyPolicy p = AllyPolicy.TEAM_ONLY;
        assertFalse(AllyRules.isAllyPlayer(p, true, true, true), "self is never an ally");
        assertFalse(AllyRules.isAllyPlayer(p, false, false, false), "no team: nobody counts");
        assertTrue(AllyRules.isAllyPlayer(p, false, true, true));
        assertFalse(AllyRules.isAllyPlayer(p, false, true, false));
    }

    @Test
    void petsOnlyPolicyMatrix() {
        AllyPolicy p = AllyPolicy.PETS_ONLY;
        assertFalse(AllyRules.isAllyPlayer(p, true, true, true));
        assertFalse(AllyRules.isAllyPlayer(p, false, false, false));
        assertFalse(AllyRules.isAllyPlayer(p, false, true, true));
        assertFalse(AllyRules.isAllyPlayer(p, false, true, false));
    }

    @Test
    void fullPolicyTableIsExhaustive() {
        for (AllyPolicy p : AllyPolicy.values()) {
            for (boolean self : new boolean[]{false, true}) {
                for (boolean otherHasTeam : new boolean[]{false, true}) {
                    for (boolean sameTeam : new boolean[]{false, true}) {
                        if (self) {
                            assertFalse(AllyRules.isAllyPlayer(p, true, otherHasTeam, sameTeam));
                            continue;
                        }
                        boolean expected = switch (p) {
                            case SMART -> !otherHasTeam || sameTeam;
                            case ALL_PLAYERS -> true;
                            case TEAM_ONLY -> sameTeam;
                            case PETS_ONLY -> false;
                        };
                        org.junit.jupiter.api.Assertions.assertEquals(expected,
                                AllyRules.isAllyPlayer(p, false, otherHasTeam, sameTeam),
                                p + " otherHasTeam=" + otherHasTeam + " sameTeam=" + sameTeam);
                    }
                }
            }
        }
        assertFalse(AllyRules.isAllyPlayer(null, false, false, false), "null policy fails closed");
    }

    // ---------- pets / partners ----------

    @Test
    void petRuleMatrix() {
        assertTrue(AllyRules.isAllyPet(true, false, true, true), "healPets + owner match + tame counts");
        assertFalse(AllyRules.isAllyPet(false, false, true, true), "healPets off: owned pet does not count");
        assertTrue(AllyRules.isAllyPet(false, true, false, false), "tagged partner always counts");
        assertTrue(AllyRules.isAllyPet(true, true, false, false), "tagged partner counts regardless of healing switch");
        assertFalse(AllyRules.isAllyPet(true, false, false, true), "someone else's pet does not count");
        assertFalse(AllyRules.isAllyPet(true, false, true, false), "untamed or ownerless does not count");
        assertFalse(AllyRules.isAllyPet(true, false, false, false));
    }

    // ---------- target validity ----------

    @Test
    void validTargetRequiresAliveAndNotDying() {
        assertTrue(AllyRules.isValidTarget(true, false, false, false, true, false));
        assertTrue(AllyRules.isValidTarget(true, false, false, false, false, false), "mobs count");
        assertFalse(AllyRules.isValidTarget(false, false, false, false, true, false), "dead");
        assertFalse(AllyRules.isValidTarget(true, true, false, false, true, false), "dying");
    }

    @Test
    void validTargetExcludesSpectatorsInvulnerableAndCreativePlayers() {
        assertFalse(AllyRules.isValidTarget(true, false, true, false, true, false), "spectator");
        assertFalse(AllyRules.isValidTarget(true, false, true, false, false, false), "spectating mob");
        assertFalse(AllyRules.isValidTarget(true, false, false, true, false, false), "invulnerable");
        assertFalse(AllyRules.isValidTarget(true, false, false, false, true, true), "creative player");
        assertFalse(AllyRules.isValidTarget(true, false, false, true, false, false), "invulnerable mob excluded");
        // creative flag only matters for players
        assertTrue(AllyRules.isValidTarget(true, false, false, false, false, true));
    }

    @Test
    void needsHealingOnlyWhenBelowMaxHealth() {
        assertTrue(AllyRules.needsHealing(19.9f, 20.0f));
        assertTrue(AllyRules.needsHealing(1.0f, 4.0f));
        assertFalse(AllyRules.needsHealing(20.0f, 20.0f), "full health is skipped");
        assertFalse(AllyRules.needsHealing(4.0f, 4.0f));
    }

    // ---------- composed decisions ----------

    @Test
    void healTargetNeverIncludesSelfEvenWithTagOrTeam() {
        for (AllyPolicy p : AllyPolicy.values()) {
            for (boolean healPets : new boolean[]{false, true}) {
                // self as player, same team, tagged, valid, wounded, not fasting -> still false
                assertFalse(AllyRules.isHealableTarget(p, healPets, true, true, true, true, true, true, true, true, true, false));
                // self as non-player (impossible in game, but self must still always fail)
                assertFalse(AllyRules.isHealableTarget(p, healPets, true, false, false, false, true, true, true, true, true, false));
            }
        }
    }

    @Test
    void healTargetSkipsFastingFullHealthAndInvalidAllies() {
        AllyPolicy p = AllyPolicy.ALL_PLAYERS;
        assertTrue(AllyRules.isHealableTarget(p, true, false, true, false, false, false, false, false, true, true, false));
        assertFalse(AllyRules.isHealableTarget(p, true, false, true, false, false, false, false, false, true, true, true),
                "fasting ally is skipped");
        assertFalse(AllyRules.isHealableTarget(p, true, false, true, false, false, false, false, false, true, false, false),
                "full-health ally is skipped");
        assertFalse(AllyRules.isHealableTarget(p, true, false, true, false, false, false, false, false, false, true, false),
                "invalid target is skipped");
    }

    @Test
    void healTargetPetRulesRespectHealPetsTagAndFasting() {
        AllyPolicy p = AllyPolicy.PETS_ONLY;
        assertTrue(AllyRules.isHealableTarget(p, true, false, false, false, false, false, true, true, true, true, false));
        assertFalse(AllyRules.isHealableTarget(p, false, false, false, false, false, false, true, true, true, true, false),
                "owned pet ignored when healPets is off");
        assertFalse(AllyRules.isHealableTarget(p, false, false, false, false, false, false, true, true, true, true, true),
                "fasting pet is skipped");
        assertTrue(AllyRules.isHealableTarget(p, false, false, false, false, false, true, false, false, true, true, false),
                "tagged partner counts even with healPets off");
    }

    @Test
    void shieldTargetIncludesValidSelfButNotInvalidSelf() {
        for (AllyPolicy p : AllyPolicy.values()) {
            assertTrue(AllyRules.isShieldableTarget(p, false, true, true, false, false, false, false, false, true),
                    "caster is always shieldable when valid, under every policy");
            assertFalse(AllyRules.isShieldableTarget(p, false, true, true, true, true, true, true, true, false),
                    "invalid caster (e.g. spectator/creative) is skipped");
        }
    }

    @Test
    void shieldTargetAllowsFullHealthAndFastingAllies() {
        AllyPolicy p = AllyPolicy.ALL_PLAYERS;
        // wounded flag does not exist for shield targets; fasting is not a parameter: full health and fasting pass.
        assertTrue(AllyRules.isShieldableTarget(p, true, false, true, true, false, false, false, false, true),
                "other-team player under ALL_PLAYERS");
        AllyPolicy smart = AllyPolicy.SMART;
        assertTrue(AllyRules.isShieldableTarget(smart, true, false, false, false, false, false, true, true, true),
                "owned pet");
        assertFalse(AllyRules.isShieldableTarget(AllyPolicy.TEAM_ONLY, true, false, true, true, false, false, false, false, true),
                "other-team player under TEAM_ONLY");
        assertTrue(AllyRules.isShieldableTarget(AllyPolicy.PETS_ONLY, false, false, false, false, false, true, false, false, true),
                "tagged partner under PETS_ONLY with healPets off");
    }

    @Test
    void smartPolicyTreatsNonHarmablePlayerAsAllyEvenOnAnotherTeam() {
        // PvP / friendly fire disabled (!canHarm) -> SMART heals even if scoreboard teams differ.
        assertTrue(AllyRules.isAllyPlayer(AllyPolicy.SMART, false, true, false, false));
        assertFalse(AllyRules.isAllyPlayer(AllyPolicy.SMART, false, true, false, true));
        // TEAM_ONLY and PETS_ONLY still obey their stricter rules even when canHarm is false.
        assertFalse(AllyRules.isAllyPlayer(AllyPolicy.TEAM_ONLY, false, true, false, false));
        assertFalse(AllyRules.isAllyPlayer(AllyPolicy.PETS_ONLY, false, false, false, false));
    }

    @Test
    void targetFilterProtectsOnlyPetsAndFriendlyFireOffPlayers() {
        // Normal mob (hostile, passive, neutral, modded): damageable.
        assertTrue(TargetFilters.isDamageableTarget(false, true, false, false, false, false, false, false, true, false));
        // Protected pet or tagged partner: never damaged.
        assertFalse(TargetFilters.isDamageableTarget(false, true, false, false, false, false, false, false, true, true));
        // Player with PvP / friendly fire enabled: damageable.
        assertTrue(TargetFilters.isDamageableTarget(false, true, false, false, false, false, true, false, true, false));
        // Player with PvP / friendly fire disabled: protected.
        assertFalse(TargetFilters.isDamageableTarget(false, true, false, false, false, false, true, false, false, false));
        // Creative player, self, dead, spectator, invulnerable, marker: never damaged.
        assertFalse(TargetFilters.isDamageableTarget(false, true, false, false, false, false, true, true, true, false));
        assertFalse(TargetFilters.isDamageableTarget(true, true, false, false, false, false, true, false, true, false));
        assertFalse(TargetFilters.isDamageableTarget(false, true, false, false, false, true, false, false, true, false));
    }
}
