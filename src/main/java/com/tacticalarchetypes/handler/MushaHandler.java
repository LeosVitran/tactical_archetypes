package com.tacticalarchetypes.handler;

import com.tacticalarchetypes.Archetype;
import com.tacticalarchetypes.TaConfig;
import com.tacticalarchetypes.combat.CombatFilters;
import com.tacticalarchetypes.combat.InternalHealing;
import com.tacticalarchetypes.enchant.TaEnchantments;
import com.tacticalarchetypes.fx.Fx;
import com.tacticalarchetypes.math.ArchetypeMath;
import com.tacticalarchetypes.network.VfxType;
import java.util.UUID;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.player.Player;
import net.minecraftforge.event.entity.living.LivingDamageEvent;

/**
 * Soloblade (internal id {@code musha}), chest armor — low-health berserk mobility &amp; power.
 */
public final class MushaHandler {

    public static final UUID MOVEMENT_SPEED_MODIFIER_ID =
            UUID.fromString("6d2c1b0e-8d41-4c72-9f4e-5f3b8c01a201");
    public static final UUID KNOCKBACK_RESISTANCE_MODIFIER_ID =
            UUID.fromString("6d2c1b0e-8d41-4c72-9f4e-5f3b8c01a202");
    public static final UUID LEGACY_ATTACK_SPEED_MODIFIER_ID =
            UUID.fromString("6d2c1b0e-8d41-4c72-9f4e-5f3b8c01a200");

    private static final double EPSILON = 1.0e-4;

    private MushaHandler() {
    }

    public static boolean isQualified(ServerPlayer player) {
        return player != null && player.isAlive() && !player.isSpectator()
                && TaEnchantments.hasActiveOnChest(player, Archetype.MUSHA);
    }

    /** Listener for {@code LivingDamageEvent} (registered at LOW priority): low-health melee damage boost. */
    public static void onDamagePre(LivingDamageEvent event) {
        ServerPlayer attacker = CombatFilters.directMeleePlayer(event.getSource());
        if (attacker == null || !isQualified(attacker) || event.getEntity() == attacker) {
            return;
        }
        if (!(event.getAmount() > 0.0f)) {
            return;
        }
        double bonus = ArchetypeMath.mushaScaledBonus(
                TaConfig.MUSHA_DAMAGE_BONUS_CAP.get(),
                attacker.getHealth(),
                attacker.getMaxHealth());
        if (bonus > 0.0) {
            event.setAmount((float) (event.getAmount() * (1.0 + bonus)));
        }
    }

    /** Called every tick for each ServerPlayer from {@code PlayerStateTicker}. */
    public static void tick(ServerPlayer player) {
        boolean qualified = isQualified(player);
        double desiredSpeed = 0.0;
        double desiredKb = 0.0;
        if (qualified) {
            desiredSpeed = ArchetypeMath.mushaScaledBonus(
                    TaConfig.MUSHA_MOVEMENT_SPEED_CAP.get(),
                    player.getHealth(),
                    player.getMaxHealth());
            desiredKb = ArchetypeMath.mushaScaledBonus(
                    TaConfig.MUSHA_KNOCKBACK_RESISTANCE_CAP.get(),
                    player.getHealth(),
                    player.getMaxHealth());
        }
        reconcileModifier(player.getAttribute(Attributes.MOVEMENT_SPEED), MOVEMENT_SPEED_MODIFIER_ID,
                "tactical_archetypes.musha_movement_speed", desiredSpeed, AttributeModifier.Operation.MULTIPLY_BASE);
        reconcileModifier(player.getAttribute(Attributes.KNOCKBACK_RESISTANCE), KNOCKBACK_RESISTANCE_MODIFIER_ID,
                "tactical_archetypes.musha_knockback_resistance", desiredKb, AttributeModifier.Operation.ADDITION);
        AttributeInstance legacyAttackSpeed = player.getAttribute(Attributes.ATTACK_SPEED);
        if (legacyAttackSpeed != null && legacyAttackSpeed.getModifier(LEGACY_ATTACK_SPEED_MODIFIER_ID) != null) {
            legacyAttackSpeed.removeModifier(LEGACY_ATTACK_SPEED_MODIFIER_ID);
        }
        if (qualified) {
            tickAura(player);
        }
    }

    private static void reconcileModifier(AttributeInstance attribute, UUID id, String name, double desired,
                                          AttributeModifier.Operation operation) {
        if (attribute == null) {
            return;
        }
        AttributeModifier current = attribute.getModifier(id);
        if (desired <= 1.0e-9) {
            if (current != null) {
                attribute.removeModifier(id);
            }
        } else if (current == null || current.getOperation() != operation || Math.abs(current.getAmount() - desired) > EPSILON) {
            attribute.removeModifier(id);
            attribute.addTransientModifier(new AttributeModifier(id, name, desired, operation));
        }
    }

    private static void tickAura(ServerPlayer player) {
        double scale = ArchetypeMath.mushaBerserkScale(player.getHealth(), player.getMaxHealth());
        if (scale < 0.4) {
            return;
        }
        if (player.tickCount % 6 != 0) {
            return;
        }
        boolean maxed = scale >= 0.999;
        float radius = (float) Math.max(0.7, player.getBbWidth() * 0.5 + 0.4);
        Fx.aura(player.serverLevel(), VfxType.MUSHA_AURA, player, radius,
                Fx.CRIMSON, Fx.EMBER_RED, 14, maxed ? 2 : 1);
    }

    /** Melee-hit hook: attack healing through the internal channel plus custom 3D blood-drain VFX. */
    public static void onMeleeHit(ServerLevel level, ServerPlayer attacker, LivingEntity victim, float actualDamage) {
        if (!(actualDamage > 0.0f) || attacker == null || !attacker.isAlive()) {
            return;
        }
        if (!isQualified(attacker)) {
            return;
        }
        double amount = ArchetypeMath.cappedHeal(
                TaConfig.MUSHA_HEAL_CAP.get(),
                actualDamage,
                TaConfig.MUSHA_HEAL_RATIO.get());
        if (!(amount > 0.0)) {
            return;
        }
        float before = attacker.getHealth();
        InternalHealing.run(() -> attacker.heal((float) amount));
        float gained = attacker.getHealth() - before;
        if (gained > 0.0f && victim != null) {
            Fx.beam(level, VfxType.MUSHA_DRAIN,
                    victim.getBoundingBox().getCenter(),
                    attacker.getBoundingBox().getCenter(),
                    0.25f, Fx.CRIMSON, Fx.EMBER_RED, 12);
        }
    }

    /** Removes all transient modifiers immediately (logout, dimension change, clone). */
    public static void cleanup(Player player) {
        if (player == null) {
            return;
        }
        AttributeInstance moveSpeed = player.getAttribute(Attributes.MOVEMENT_SPEED);
        if (moveSpeed != null) {
            moveSpeed.removeModifier(MOVEMENT_SPEED_MODIFIER_ID);
        }
        AttributeInstance kbResist = player.getAttribute(Attributes.KNOCKBACK_RESISTANCE);
        if (kbResist != null) {
            kbResist.removeModifier(KNOCKBACK_RESISTANCE_MODIFIER_ID);
        }
        AttributeInstance legacyAttackSpeed = player.getAttribute(Attributes.ATTACK_SPEED);
        if (legacyAttackSpeed != null) {
            legacyAttackSpeed.removeModifier(LEGACY_ATTACK_SPEED_MODIFIER_ID);
        }
    }
}
