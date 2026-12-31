package com.tacticalarchetypes.handler;

import com.tacticalarchetypes.Archetype;
import com.tacticalarchetypes.TaConfig;
import com.tacticalarchetypes.ally.TargetFilters;
import com.tacticalarchetypes.enchant.TaDamageTypes;
import com.tacticalarchetypes.enchant.TaEnchantments;
import com.tacticalarchetypes.fx.Fx;
import com.tacticalarchetypes.math.ArchetypeMath;
import com.tacticalarchetypes.math.ChainRules;
import com.tacticalarchetypes.network.VfxType;
import com.tacticalarchetypes.state.PlayerArchetypeState;
import com.tacticalarchetypes.state.TaAttachments;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.projectile.AbstractArrow;
import net.minecraft.world.item.BowItem;
import net.minecraft.world.item.CrossbowItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.event.entity.EntityJoinLevelEvent;

/**
 * Chain Caster (internal id {@code chain}), bows and crossbows (Forge 1.19.2).
 *
 * <p>Since Minecraft 1.19.2 arrows do not store their firing weapon stack, {@link #onEntityJoinLevel}
 * stamps {@link #CHAIN_ARROW_TAG} onto arrows fired from an active Chain Caster bow or crossbow
 * (explicitly skipping Mystic Caster extra arrows).</p>
 */
public final class ChainHandler {

    public static final String CHAIN_ARROW_TAG = "ta_chain_arrow";

    private ChainHandler() {
    }

    /** Tags arrows fired by a player holding/using an active Chain Caster bow or crossbow. */
    public static void onEntityJoinLevel(EntityJoinLevelEvent event) {
        if (!(event.getLevel() instanceof ServerLevel)) {
            return;
        }
        if (!(event.getEntity() instanceof AbstractArrow arrow)) {
            return;
        }
        if (arrow.getPersistentData().getBoolean(MysticHandler.EXTRA_ARROW_TAG)) {
            return; // Mystic Caster extra arrows never bounce
        }
        if (!(arrow.getOwner() instanceof ServerPlayer shooter)) {
            return;
        }
        if (!TaConfig.isEffectivelyEnabled(Archetype.CHAIN)) {
            return;
        }
        if (hasChainRangedWeapon(shooter)) {
            arrow.getPersistentData().putBoolean(CHAIN_ARROW_TAG, true);
        }
    }

    private static boolean hasChainRangedWeapon(ServerPlayer shooter) {
        ItemStack use = shooter.getUseItem();
        if (isChainRangedStack(use)) {
            return true;
        }
        ItemStack main = shooter.getMainHandItem();
        if (isChainRangedStack(main)) {
            return true;
        }
        ItemStack off = shooter.getOffhandItem();
        return isChainRangedStack(off);
    }

    private static boolean isChainRangedStack(ItemStack stack) {
        if (stack == null || stack.isEmpty()) {
            return false;
        }
        boolean ranged = stack.getItem() instanceof BowItem
                || stack.getItem() instanceof CrossbowItem
                || stack.is(TaEnchantments.CHAIN_ENCHANTABLE_TAG);
        return ranged && TaEnchantments.hasActive(stack, Archetype.CHAIN);
    }

    /** Ranged-hit hook, order 100. */
    public static void onRangedHit(ServerLevel level, ServerPlayer shooter, AbstractArrow arrow, LivingEntity victim, float actualDamage) {
        if (level == null || shooter == null || arrow == null || victim == null) {
            return;
        }
        if (!(actualDamage > 0.0f)) {
            return;
        }
        if (!shooter.isAlive() || shooter.isRemoved()) {
            return;
        }
        if (!TaConfig.isEffectivelyEnabled(Archetype.CHAIN)) {
            return;
        }
        if (arrow.getPersistentData().getBoolean(MysticHandler.EXTRA_ARROW_TAG)) {
            return;
        }
        if (!arrow.getPersistentData().getBoolean(CHAIN_ARROW_TAG)) {
            return;
        }
        PlayerArchetypeState state = TaAttachments.get(shooter);
        if (state.getChainCooldownTicks() > 0) {
            return;
        }
        state.setChainCooldownTicks(ArchetypeMath.secondsToTicks(TaConfig.CHAIN_COOLDOWN_SECONDS.get()));

        int maxBounces = Math.max(0, TaConfig.CHAIN_MAX_BOUNCES.get());
        if (maxBounces == 0) {
            return;
        }
        double radius = Math.max(0.0, TaConfig.CHAIN_SEARCH_RADIUS.get());
        double hopRatio = TaConfig.CHAIN_HOP_RATIO.get();
        int slowTicks = TaConfig.CHAIN_SLOW_TICKS.get();

        Set<Integer> hitIds = new HashSet<>();
        hitIds.add(victim.getId());
        float previousActual = actualDamage;
        LivingEntity from = victim;

        for (int bounce = 0; bounce < maxBounces; bounce++) {
            float hopDamage = ChainRules.nextHopDamage(previousActual, hopRatio);
            if (!(hopDamage > 0.0f)) {
                break;
            }
            LivingEntity target = findNext(level, shooter, from, radius, hitIds);
            if (target == null) {
                break;
            }
            float before = target.getHealth();
            boolean accepted = TaDamageTypes.dealSecondary(target, TaDamageTypes.CHAIN_BOUNCE, shooter, hopDamage);
            float dealt = before - target.getHealth();
            if (!accepted || !(dealt > 0.0f)) {
                break;
            }
            hitIds.add(target.getId());
            previousActual = dealt;
            if (slowTicks > 0) {
                target.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, slowTicks, 0), shooter);
                float markRadius = (float) Math.max(0.75, target.getBbWidth() * 0.75 + 0.35);
                Fx.aura(level, VfxType.CHAIN_SLOW_MARK, target, markRadius, Fx.VIOLET, Fx.CYAN,
                        Math.max(10, slowTicks), 1);
            }
            chainFx(level, from, target);
            from = target;
        }
    }

    private static LivingEntity findNext(ServerLevel level, ServerPlayer shooter, LivingEntity from, double radius, Set<Integer> hitIds) {
        AABB searchBox = from.getBoundingBox().inflate(radius);
        Set<LivingEntity> found = new LinkedHashSet<>(level.getEntitiesOfClass(LivingEntity.class, searchBox,
                candidate -> candidate != from
                        && !hitIds.contains(candidate.getId())
                        && TargetFilters.isEnemy(shooter, candidate)));
        for (ServerPlayer player : level.players()) {
            if (player != from
                    && !hitIds.contains(player.getId())
                    && player.getBoundingBox().intersects(searchBox)
                    && TargetFilters.isEnemy(shooter, player)) {
                found.add(player);
            }
        }
        if (found.isEmpty()) {
            return null;
        }
        List<LivingEntity> nearby = new ArrayList<>(found);
        List<ChainRules.Candidate> scored = new ArrayList<>(nearby.size());
        for (LivingEntity candidate : nearby) {
            scored.add(new ChainRules.Candidate(candidate.getId(), candidate.distanceToSqr(from)));
        }
        int index = ChainRules.selectNext(scored, radius, hitIds);
        return index < 0 ? null : nearby.get(index);
    }

    private static void chainFx(ServerLevel level, LivingEntity from, LivingEntity target) {
        Vec3 start = from.getBoundingBox().getCenter();
        Vec3 end = target.getBoundingBox().getCenter();
        Fx.beam(level, VfxType.CHAIN_ARC, start, end, 0.36f, Fx.VIOLET, Fx.CYAN, 14);
        Fx.sound(level, null, end.x, end.y, end.z, SoundEvents.LIGHTNING_BOLT_IMPACT, SoundSource.PLAYERS, 0.45f, 1.45f);
        Fx.sound(level, null, end.x, end.y, end.z, SoundEvents.TRIDENT_THUNDER, SoundSource.PLAYERS, 0.35f, 1.6f);
    }
}
