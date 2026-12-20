package com.tacticalarchetypes.handler;

import com.tacticalarchetypes.Archetype;
import com.tacticalarchetypes.TaConfig;
import com.tacticalarchetypes.ally.TargetFilters;
import com.tacticalarchetypes.enchant.TaDamageTypes;
import com.tacticalarchetypes.enchant.TaEnchantments;
import com.tacticalarchetypes.fx.Fx;
import com.tacticalarchetypes.math.ArchetypeMath;
import com.tacticalarchetypes.network.VfxType;
import com.tacticalarchetypes.state.PlayerArchetypeState;
import com.tacticalarchetypes.state.TaAttachments;
import java.util.LinkedHashSet;
import java.util.Set;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.event.entity.living.LivingDamageEvent;

/**
 * Phalanx Caster (internal id {@code phalanx}), chest armor.
 *
 * <ul>
 *   <li>Incoming damage: {@link LivingDamageEvent.Pre} (LOW priority, i.e. after armor and enchantment
 *       protection are applied and before absorption is consumed). A qualified wearer who is holding sneak
 *       takes {@code newDamage * (1 - sneakDamageReduction)}; default 0.40 reduction means exactly 60% of
 *       the same hit's HP loss.</li>
 *   <li>Burst: melee hook order 400. When a confirmed melee hit ({@code actual > 0}) lands while the
 *       qualified wearer is still sneaking and {@code phalanxCooldownTicks == 0}, the cooldown is set to
 *       {@code round(burstCooldownSeconds * 20)} (default 60 ticks) and every enemy matching
 *       {@link TargetFilters#isEnemy} inside {@code victim.getBoundingBox().inflate(burstRadius)} takes
 *       {@code burstDamage} as {@code tactical_archetypes:phalanx_burst} from the attacker. The main target
 *       is included whenever it is still alive and an enemy; players, pets, villagers and non-hostile
 *       animals are never hit. The damage type bypasses armor etc., so 4.0 means 4.0 HP lost (absorption
 *       still eats first).</li>
 *   <li>Tick: every 10 ticks a qualified sneaking wearer gets a blue dust rune ring at their feet.</li>
 * </ul>
 */
public final class PhalanxHandler {

    private PhalanxHandler() {
    }

    /** Alive, not spectator, switches on, chest armor carries Phalanx Caster. */
    public static boolean isQualified(ServerPlayer player) {
        return player != null && player.isAlive() && !player.isSpectator()
                && TaEnchantments.hasActiveOnChest(player, Archetype.PHALANX);
    }

    /** Listener for {@code LivingDamageEvent.Pre} (registered at LOW priority, after Liberator's). */
    public static void onDamagePre(LivingDamageEvent.Pre event) {
        if (!(event.getEntity() instanceof ServerPlayer player)) {
            return;
        }
        if (!isQualified(player) || !player.isShiftKeyDown()) {
            return;
        }
        float reduced = ArchetypeMath.phalanxDamageAfterReduction(
                event.getNewDamage(), TaConfig.PHALANX_SNEAK_DAMAGE_REDUCTION.get());
        event.setNewDamage(reduced);
    }

    /** Per-player tick hook: smoothly rotating 3D azure magic circle beneath a sneaking wearer. */
    public static void tick(ServerPlayer player) {
        if (!isQualified(player) || !player.isShiftKeyDown()) {
            return;
        }
        if (player.tickCount % 6 != 0) {
            return;
        }
        float radius = (float) Math.max(1.25, player.getBbWidth() * 0.5 + 0.85);
        Fx.aura(player.serverLevel(), VfxType.PHALANX_STANCE, player, radius, Fx.BLUE, Fx.CYAN, 14, 1);
    }

    /** Melee-hit hook, order 400 (after Reaper). */
    public static void onMeleeHit(ServerLevel level, ServerPlayer attacker, LivingEntity victim, float actualDamage) {
        if (!(actualDamage > 0.0f) || attacker == null || victim == null) {
            return;
        }
        if (!isQualified(attacker) || !attacker.isShiftKeyDown()) {
            return;
        }
        PlayerArchetypeState state = attacker.getData(TaAttachments.PLAYER_STATE.get());
        if (state.getPhalanxCooldownTicks() > 0) {
            return;
        }
        double burstDamage = TaConfig.PHALANX_BURST_DAMAGE.get();
        if (!(burstDamage > 0.0)) {
            return; // a zero-damage burst does nothing and must not burn the cooldown
        }
        state.setPhalanxCooldownTicks(ArchetypeMath.secondsToTicks(TaConfig.PHALANX_BURST_COOLDOWN_SECONDS.get()));

        double radius = Math.max(0.0, TaConfig.PHALANX_BURST_RADIUS.get());
        Vec3 center = victim.getBoundingBox().getCenter();
        AABB searchBox = victim.getBoundingBox().inflate(radius);
        Set<LivingEntity> targets = new LinkedHashSet<>(level.getEntitiesOfClass(LivingEntity.class,
                searchBox, candidate -> TargetFilters.isEnemy(attacker, candidate)));
        for (ServerPlayer player : level.players()) {
            if (player.getBoundingBox().intersects(searchBox) && TargetFilters.isEnemy(attacker, player)) {
                targets.add(player);
            }
        }
        if (TargetFilters.isEnemy(attacker, victim)) {
            targets.add(victim);
        }
        if (!targets.isEmpty()) {
            DamageSource source = TaDamageTypes.source(level, TaDamageTypes.PHALANX_BURST, attacker);
            float damage = (float) burstDamage;
            for (LivingEntity target : targets) {
                target.hurt(source, damage);
            }
        }
        burstFx(level, victim, center, radius);
    }

    private static void burstFx(ServerLevel level, LivingEntity victim, Vec3 center, double radius) {
        float outer = (float) Math.max(radius, 1.2);
        Fx.vfx(level, VfxType.PHALANX_BURST, center.x, victim.getY(), center.z, outer, 0.0f, Fx.BLUE, Fx.CYAN, 22);
        Fx.sound(level, null, center.x, center.y, center.z,
                SoundEvents.AMETHYST_BLOCK_CHIME, SoundSource.PLAYERS, 1.0f, 0.8f);
        Fx.sound(level, null, center.x, center.y, center.z,
                SoundEvents.EVOKER_CAST_SPELL, SoundSource.PLAYERS, 0.8f, 1.0f);
    }
}
