package com.tacticalarchetypes.combat;

import com.tacticalarchetypes.enchant.TaDamageTypes;
import java.util.Comparator;
import java.util.List;
import java.util.concurrent.CopyOnWriteArrayList;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.projectile.AbstractArrow;

/**
 * Fan-out of a confirmed damage instance (actual &gt; 0, registered by {@code DamageLedger} at LOWEST).
 *
 * <p>Melee hooks run in ascending {@code order}. The fixed order of PLAN §8 is expressed as constants:
 * LIBERATOR(100) → MUSHA(200) → REAPER(300) → PHALANX(400) → SWORDMASTER(500) → INCANTATION(600).
 * Later slices register their handler from {@code TaEvents} without editing this class.</p>
 *
 * <p>Ranged hooks only receive vanilla arrow hits whose {@code AbstractArrow} owner is a ServerPlayer.
 * Our four secondary damage types are ignored here, so a Swordmaster follow-up or a splash hit fired from
 * inside a hook never re-enters the dispatcher.</p>
 */
public final class MeleeHitDispatcher {

    public static final int ORDER_LIBERATOR = 100;
    public static final int ORDER_MUSHA = 200;
    public static final int ORDER_REAPER = 300;
    public static final int ORDER_PHALANX = 400;
    public static final int ORDER_SWORDMASTER = 500;
    public static final int ORDER_INCANTATION = 600;

    /** Ranged hook order for the arrow bounce handler (slice 3). */
    public static final int ORDER_CHAIN = 100;

    @FunctionalInterface
    public interface MeleeHitHook {
        void onMeleeHit(ServerLevel level, ServerPlayer attacker, LivingEntity victim, float actualDamage);
    }

    @FunctionalInterface
    public interface RangedHitHook {
        void onRangedHit(ServerLevel level, ServerPlayer shooter, AbstractArrow arrow, LivingEntity victim, float actualDamage);
    }

    private record Entry<E>(int order, String name, E hook) {
    }

    private static final List<Entry<MeleeHitHook>> MELEE = new CopyOnWriteArrayList<>();
    private static final List<Entry<RangedHitHook>> RANGED = new CopyOnWriteArrayList<>();

    private MeleeHitDispatcher() {
    }

    public static void registerMelee(int order, String name, MeleeHitHook hook) {
        if (hook == null) {
            return;
        }
        MELEE.add(new Entry<>(order, name, hook));
        MELEE.sort(Comparator.comparingInt(Entry::order));
    }

    public static void registerRanged(int order, String name, RangedHitHook hook) {
        if (hook == null) {
            return;
        }
        RANGED.add(new Entry<>(order, name, hook));
        RANGED.sort(Comparator.comparingInt(Entry::order));
    }

    /** Test hygiene only; production registration happens once in {@code TaEvents}. */
    public static void clearHooks() {
        MELEE.clear();
        RANGED.clear();
    }

    /**
     * Entry point from the ledger. Only damage with {@code actualDamage > 0} reaches this method.
     */
    public static void dispatch(DamageSource source, LivingEntity victim, float actualDamage) {
        if (source == null || victim == null || !(actualDamage > 0.0f)) {
            return;
        }
        if (TaDamageTypes.isSecondary(source)) {
            return;
        }
        if (!(victim.level() instanceof ServerLevel level)) {
            return;
        }
        ServerPlayer attacker = CombatFilters.directMeleePlayer(source);
        if (attacker != null) {
            for (Entry<MeleeHitHook> entry : MELEE) {
                entry.hook().onMeleeHit(level, attacker, victim, actualDamage);
            }
            return;
        }
        if (CombatFilters.isArrowHit(source) && source.getDirectEntity() instanceof AbstractArrow arrow
                && arrow.getOwner() instanceof ServerPlayer shooter) {
            for (Entry<RangedHitHook> entry : RANGED) {
                entry.hook().onRangedHit(level, shooter, arrow, victim, actualDamage);
            }
        }
    }
}
