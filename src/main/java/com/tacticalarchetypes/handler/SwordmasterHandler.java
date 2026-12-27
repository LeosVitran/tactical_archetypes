package com.tacticalarchetypes.handler;

import com.tacticalarchetypes.Archetype;
import com.tacticalarchetypes.TaConfig;
import com.tacticalarchetypes.enchant.TaDamageTypes;
import com.tacticalarchetypes.enchant.TaEnchantments;
import com.tacticalarchetypes.fx.Fx;
import com.tacticalarchetypes.network.VfxType;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.ItemTags;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;

/**
 * Swordmaster (internal id {@code swordmaster}), swords.
 *
 * <p>When a direct melee hit was made with a sword in the main hand, the sword carries the enchantment,
 * switches are on, the hit dealt actual damage and the victim is still alive, a second damage instance of
 * {@code actual * secondStrikeRatio} is dealt with {@code tactical_archetypes:secondary_slash}. That type
 * bypasses armor, enchantments, resistance, shields, invulnerability frames and knockback, so it does not
 * consume durability and cannot hit again. The first hit killing the target (or an all-absorbed hit, which
 * never reaches the dispatcher) yields no second strike.</p>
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
        if (!mainHand.is(ItemTags.SWORDS)) {
            return; // axes, bare hands and off-hand items never trigger
        }
        if (!TaEnchantments.has(mainHand, Archetype.SWORDMASTER, attacker.registryAccess())) {
            return;
        }
        if (!victim.isAlive() || victim.isDeadOrDying()) {
            return; // the first hit killed the target: no follow-up
        }
        double ratio = TaConfig.SWORDMASTER_SECOND_STRIKE_RATIO.get();
        float second = (float) (actualDamage * ratio);
        if (!(second > 0.0f)) {
            return;
        }
        boolean dealt = victim.hurt(level.damageSources().source(TaDamageTypes.SECONDARY_SLASH, attacker), second);
        if (!dealt) {
            return;
        }
        double x = victim.getX();
        double y = victim.getY() + victim.getBbHeight() * 0.6;
        double z = victim.getZ();
        float slashRadius = (float) Math.max(1.75, victim.getBbWidth() * 0.95 + 0.95);
        Fx.vfx(level, VfxType.SWORDMASTER_SLASH, x, y, z, slashRadius, attacker.getYRot(),
                Fx.CHI_XIAO_RED, Fx.WHITE_GOLD, 14);
        Fx.sound(level, null, x, y, z, SoundEvents.PLAYER_ATTACK_CRIT, SoundSource.PLAYERS, 0.85f, 1.35f);
        Fx.sound(level, null, x, y, z, SoundEvents.PLAYER_ATTACK_SWEEP, SoundSource.PLAYERS, 0.7f, 1.5f);
    }
}
