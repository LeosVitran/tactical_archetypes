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
 * Incantation Medic (internal id {@code incantation}), chest armor.
 *
 * <ul>
 *   <li>Melee hook, order 600 (last). Requires a confirmed melee hit ({@code actualDamage > 0}) by a living,
 *       non-spectator wearer whose chest armor carries Incantation Medic with both switches on, and an available
 *       {@code incantationCooldownTicks}.</li>
 *   <li>Candidates: {@code AllyResolver.isHealableAlly(attacker, e)} — friendly under the configured policy,
 *       never the caster himself, valid, wounded and not under the external-healing block. The wearer never
 *       heals himself even when no ally is in range.</li>
 *   <li>The candidate with the lowest {@code health / maxHealth} is chosen; ratios within 1e-6 are ties that
 *       go to the nearest ally, then to the smaller entity id ({@link IncantationRules#selectHealTarget}).</li>
 *   <li>Healing is {@code min(healCap, actualDamage * healRatio)} (default {@code min(4, 15%)}) applied with
 *       {@link LivingEntity#heal(float)} as ordinary external healing (normal heal events; never
 *       {@code InternalHealing}). The cooldown is set to {@code max(1, round(cooldownSeconds * 20))} (default
 *       0.3 s = 6 ticks) only after a target was found and healed. No candidate: no heal and no cooldown.</li>
 *   <li>Feedback: green/gold dust lines from the struck enemy's eyes to the healed ally's eyes, heart
 *       particles above the ally and a soft experience-orb pickup sound.</li>
 * </ul>
 */
public final class IncantationHandler {

    private IncantationHandler() {
    }

    /** Alive, not spectator, switches on, chest armor carries Incantation Medic. */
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
        PlayerArchetypeState state = attacker.getData(TaAttachments.PLAYER_STATE.get());
        if (state.getIncantationCooldownTicks() > 0) {
            return;
        }
        double amount = IncantationRules.healAmount(actualDamage, TaConfig.INCANTATION_HEAL_RATIO.get(), TaConfig.INCANTATION_HEAL_CAP.get());
        if (!(amount > 0.0)) {
            return; // a zero heal does nothing and must not burn the cooldown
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
            return; // nobody to heal: no self-heal, no cooldown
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
        // Ordinary external heal: the target is never fasting (isHealableAlly) and is never the caster.
        target.heal((float) amount);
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
