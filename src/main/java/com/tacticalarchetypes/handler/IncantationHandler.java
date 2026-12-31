package com.tacticalarchetypes.handler;

import com.tacticalarchetypes.Archetype;
import com.tacticalarchetypes.TaConfig;
import com.tacticalarchetypes.ally.AllyResolver;
import com.tacticalarchetypes.enchant.TaEnchantments;
import com.tacticalarchetypes.fx.Fx;
import com.tacticalarchetypes.math.IncantationRules;
import com.tacticalarchetypes.network.VfxType;
import com.tacticalarchetypes.state.PlayerArchetypeState;
import com.tacticalarchetypes.state.TaAttachments;
import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/**
 * Incantation Medic (internal id {@code incantation}), chest armor (Forge 1.19.2).
 */
public final class IncantationHandler {

    private IncantationHandler() {
    }

    public static boolean isQualified(ServerPlayer player) {
        return player != null && player.isAlive() && !player.isSpectator()
                && TaEnchantments.hasActiveOnChest(player, Archetype.INCANTATION);
    }

    /** Melee-hit hook, order 600 (after Swordmaster). */
    public static void onMeleeHit(ServerLevel level, ServerPlayer attacker, LivingEntity victim, float actualDamage) {
        if (level == null || attacker == null || victim == null || !(actualDamage > 0.0f)) {
            return;
        }
        if (!isQualified(attacker)) {
            return;
        }
        PlayerArchetypeState state = TaAttachments.get(attacker);
        if (state.getIncantationCooldownTicks() > 0) {
            return;
        }
        double amount = IncantationRules.healAmount(actualDamage, TaConfig.INCANTATION_HEAL_RATIO.get(), TaConfig.INCANTATION_HEAL_CAP.get());
        if (!(amount > 0.0)) {
            return;
        }
        double radius = Math.max(0.0, TaConfig.ALLY_RADIUS.get());
        AABB searchBox = attacker.getBoundingBox().inflate(radius);
        Set<LivingEntity> found = new LinkedHashSet<>(level.getEntitiesOfClass(LivingEntity.class, searchBox,
                candidate -> candidate != attacker && candidate != victim
                        && AllyResolver.isHealableAlly(attacker, candidate)));
        for (ServerPlayer player : level.players()) {
            if (player != attacker && player != victim
                    && player.getBoundingBox().intersects(searchBox)
                    && AllyResolver.isHealableAlly(attacker, player)) {
                found.add(player);
            }
        }
        if (found.isEmpty()) {
            return;
        }
        List<LivingEntity> nearby = new ArrayList<>(found);
        List<IncantationRules.Candidate> scored = new ArrayList<>(nearby.size());
        for (LivingEntity candidate : nearby) {
            scored.add(new IncantationRules.Candidate(candidate.getId(), candidate.getHealth(), candidate.getMaxHealth(),
                    candidate.distanceToSqr(attacker)));
        }
        int index = IncantationRules.selectHealTarget(scored);
        if (index < 0) {
            return;
        }
        LivingEntity target = nearby.get(index);
        float before = target.getHealth();
        target.heal((float) amount);
        if (target.getHealth() <= before) {
            return;
        }
        state.setIncantationCooldownTicks(IncantationRules.cooldownTicks(TaConfig.INCANTATION_COOLDOWN_SECONDS.get()));
        healFx(level, victim, target);
    }

    private static void healFx(ServerLevel level, LivingEntity victim, LivingEntity target) {
        Vec3 from = victim.getEyePosition();
        Vec3 to = target.getEyePosition();
        Fx.beam(level, VfxType.INCANTATION_HEAL, from, to, 0.28f, Fx.GREEN, Fx.GOLD, 18);
        Fx.sound(level, null, target.getX(), target.getY() + target.getBbHeight() * 0.5, target.getZ(),
                SoundEvents.EXPERIENCE_ORB_PICKUP, SoundSource.PLAYERS, 0.75f, 1.55f);
    }
}
