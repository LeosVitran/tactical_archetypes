package com.tacticalarchetypes.ally;

import com.tacticalarchetypes.TacticalArchetypes;
import com.tacticalarchetypes.TaConfig;
import com.tacticalarchetypes.combat.ExternalHealingGuard;
import java.util.UUID;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.TagKey;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.OwnableEntity;
import net.minecraft.world.entity.TamableAnimal;
import net.minecraft.world.entity.animal.horse.AbstractHorse;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.scores.PlayerTeam;

/**
 * Minecraft adapter for the ally rules of PLAN §7.5. Pure decisions live in {@link AllyRules}.
 *
 * <p>The caster is never returned by the player rule; {@link #isHealableAlly} also excludes the caster
 * explicitly (Incantation Medic never heals its owner) while {@link #isShieldableAlly} includes the caster
 * (Guardian shields its owner too). Entities whose type is in {@code #tactical_archetypes:allies} always
 * count as partners, independent of {@code allies.healPets}.</p>
 */
public final class AllyResolver {

    /** Empty tag shipped by the mod; modpacks append partner entity types to it. */
    public static final TagKey<EntityType<?>> ALLIES_TAG =
            TagKey.create(Registries.ENTITY_TYPE, ResourceLocation.fromNamespaceAndPath(TacticalArchetypes.MODID, "allies"));

    private AllyResolver() {
    }

    /** True when the entity's type is in {@code #tactical_archetypes:allies}. */
    public static boolean isTaggedPartner(LivingEntity entity) {
        return entity != null && entity.getType().is(ALLIES_TAG);
    }

    /**
     * Ownership based pet check (ignores the allies tag and the {@code healPets} switch):
     * owner UUID equals the caster's UUID and the entity is a tamed {@link TamableAnimal} or an
     * {@link AbstractHorse} with an owner.
     */
    public static boolean isOwnedPet(ServerPlayer caster, LivingEntity candidate) {
        if (caster == null || candidate == null || !(candidate instanceof OwnableEntity ownable)) {
            return false;
        }
        UUID owner = ownable.getOwnerUUID();
        if (owner == null || !owner.equals(caster.getUUID())) {
            return false;
        }
        if (candidate instanceof TamableAnimal tamable) {
            return tamable.isTame();
        }
        return candidate instanceof AbstractHorse;
    }

    /** Tagged partner, or an owned pet when {@code allies.healPets} is on. */
    public static boolean isAllyPet(ServerPlayer caster, LivingEntity candidate) {
        if (candidate == null) {
            return false;
        }
        boolean tagged = isTaggedPartner(candidate);
        boolean healPets = TaConfig.ALLY_HEAL_PETS.get();
        boolean ownerMatches = isOwnedPet(caster, candidate);
        return AllyRules.isAllyPet(healPets, tagged, ownerMatches, ownerMatches);
    }

    /** Player ally rule for the configured policy; the caster is never its own ally here. */
    public static boolean isAllyPlayer(ServerPlayer caster, Player other) {
        if (caster == null || other == null) {
            return false;
        }
        boolean self = caster == other || caster.getUUID().equals(other.getUUID());
        PlayerTeam otherTeam = other.getTeam();
        boolean otherHasTeam = otherTeam != null;
        boolean sameTeam = caster.isAlliedTo(other);
        boolean canHarm = caster.canHarmPlayer(other) && other.canHarmPlayer(caster);
        return AllyRules.isAllyPlayer(TaConfig.ALLY_POLICY.get(), self, otherHasTeam, sameTeam, canHarm);
    }

    /** Alive, not dying, not spectator, not invulnerable, and not a creative player. */
    public static boolean isValidTarget(LivingEntity entity) {
        if (entity == null) {
            return false;
        }
        boolean player = entity instanceof Player;
        boolean creative = entity instanceof Player p && p.isCreative();
        return AllyRules.isValidTarget(entity.isAlive(), entity.isDeadOrDying(), entity.isSpectator(), entity.isInvulnerable(), player, creative);
    }

    /** Player ally rule, pet rule, or tagged partner. Does not apply validity or self rules. */
    public static boolean isFriendly(LivingEntity caster, LivingEntity candidate) {
        if (candidate == null) {
            return false;
        }
        if (isTaggedPartner(candidate)) {
            return true;
        }
        if (!(caster instanceof ServerPlayer player)) {
            return false;
        }
        if (candidate instanceof Player other) {
            return isAllyPlayer(player, other);
        }
        return isAllyPet(player, candidate);
    }

    /** True when the entity is a pet owned by the caster or a tagged partner (used to keep splash off allies). */
    public static boolean isFriendlyEntity(Player caster, LivingEntity candidate) {
        if (candidate == null) {
            return false;
        }
        if (isTaggedPartner(candidate)) {
            return true;
        }
        return caster instanceof ServerPlayer player && isOwnedPet(player, candidate);
    }

    /**
     * Heal target for Incantation Medic: not the caster, valid, friendly under the ally policy, wounded, and not
     * under the external-healing block.
     */
    public static boolean isHealableAlly(ServerPlayer caster, LivingEntity candidate) {
        if (caster == null || candidate == null) {
            return false;
        }
        AllyPolicy policy = TaConfig.ALLY_POLICY.get();
        boolean healPets = TaConfig.ALLY_HEAL_PETS.get();
        boolean self = candidate == caster || caster.getUUID().equals(candidate.getUUID());
        boolean valid = isValidTarget(candidate);
        boolean wounded = AllyRules.needsHealing(candidate.getHealth(), candidate.getMaxHealth());
        boolean fasting = ExternalHealingGuard.isFasting(candidate);
        if (candidate instanceof Player other) {
            PlayerTeam otherTeam = other.getTeam();
            boolean sameTeam = caster.isAlliedTo(other);
            boolean canHarm = caster.canHarmPlayer(other) && other.canHarmPlayer(caster);
            return AllyRules.isHealableTarget(policy, healPets, self, true, otherTeam != null, sameTeam, canHarm,
                    false, false, false, valid, wounded, fasting);
        }
        boolean tagged = isTaggedPartner(candidate);
        boolean owned = isOwnedPet(caster, candidate);
        return AllyRules.isHealableTarget(policy, healPets, self, false, false, false, true, tagged, owned, owned,
                valid, wounded, fasting);
    }

    /**
     * Shield target for Guardian: the caster himself (if valid) or a valid friendly entity. Targets do not
     * need to be wounded and fasting targets are allowed (absorption is not healing).
     */
    public static boolean isShieldableAlly(ServerPlayer caster, LivingEntity candidate) {
        if (caster == null || candidate == null) {
            return false;
        }
        AllyPolicy policy = TaConfig.ALLY_POLICY.get();
        boolean healPets = TaConfig.ALLY_HEAL_PETS.get();
        boolean self = candidate == caster || caster.getUUID().equals(candidate.getUUID());
        boolean valid = isValidTarget(candidate);
        if (candidate instanceof Player other) {
            PlayerTeam otherTeam = other.getTeam();
            boolean sameTeam = caster.isAlliedTo(other);
            boolean canHarm = caster.canHarmPlayer(other) && other.canHarmPlayer(caster);
            return AllyRules.isShieldableTarget(policy, healPets, self, true, otherTeam != null, sameTeam, canHarm,
                    false, false, false, valid);
        }
        boolean tagged = isTaggedPartner(candidate);
        boolean owned = isOwnedPet(caster, candidate);
        return AllyRules.isShieldableTarget(policy, healPets, self, false, false, false, true, tagged, owned, owned, valid);
    }
}
