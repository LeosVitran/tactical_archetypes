package com.tacticalarchetypes.handler;

import com.tacticalarchetypes.Archetype;
import com.tacticalarchetypes.TaConfig;
import com.tacticalarchetypes.combat.MeleeFollowUps;
import com.tacticalarchetypes.enchant.TaDamageTypes;
import com.tacticalarchetypes.enchant.TaEnchantments;
import com.tacticalarchetypes.fx.Fx;
import com.tacticalarchetypes.network.VfxType;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.SwordItem;

/**
 * Swordmaster (internal id {@code swordmaster}), swords (Forge 1.19.2).
 */
public final class SwordmasterHandler {

    private SwordmasterHandler() {
    }

    /** Melee-hit hook. */
    public static void onMeleeHit(ServerLevel level, ServerPlayer attacker, LivingEntity victim, float actualDamage) {
        if (!(actualDamage > 0.0f) || attacker == null || victim == null) {
            return;
        }
        if (!TaConfig.isEffectivelyEnabled(Archetype.SWORDMASTER)) {
            return;
        }
        ItemStack mainHand = attacker.getMainHandItem();
        if (!(mainHand.getItem() instanceof SwordItem)) {
            return;
        }
        if (!TaEnchantments.has(mainHand, Archetype.SWORDMASTER)) {
            return;
        }
        // In 1.19.2 LivingDamageEvent runs right before vanilla subtracts actualDamage from victim health:
        // skip if the first hit itself is already lethal.
        if (!victim.isAlive() || victim.isDeadOrDying() || victim.getHealth() - actualDamage <= 0.0f) {
            return;
        }
        double ratio = TaConfig.SWORDMASTER_SECOND_STRIKE_RATIO.get();
        float second = (float) (actualDamage * ratio);
        if (!(second > 0.0f)) {
            return;
        }
        MeleeFollowUps.afterHit(victim, () -> strike(level, attacker, victim, second));
    }

    private static void strike(ServerLevel level, ServerPlayer attacker, LivingEntity victim, float second) {
        boolean dealt = TaDamageTypes.dealSecondary(victim, TaDamageTypes.SECONDARY_SLASH, attacker, second);
        if (!dealt) {
            return;
        }
        double x = victim.getX();
        double y = victim.getY() + victim.getBbHeight() * 0.6;
        double z = victim.getZ();
        float slashRadius = (float) Math.max(1.75, victim.getBbWidth() * 0.95 + 0.95);
        Fx.vfx(level, VfxType.SWORDMASTER_SLASH, x, y, z, slashRadius, attacker.getYRot(), Fx.CHI_XIAO_RED, Fx.WHITE_GOLD, 14);
        Fx.sound(level, null, x, y, z, SoundEvents.PLAYER_ATTACK_CRIT, SoundSource.PLAYERS, 0.85f, 1.35f);
        Fx.sound(level, null, x, y, z, SoundEvents.PLAYER_ATTACK_SWEEP, SoundSource.PLAYERS, 0.7f, 1.5f);
    }
}
