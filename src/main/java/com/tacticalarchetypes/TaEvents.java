package com.tacticalarchetypes;

import com.tacticalarchetypes.combat.DamageLedger;
import com.tacticalarchetypes.combat.ExternalHealingGuard;
import com.tacticalarchetypes.combat.MeleeHitDispatcher;
import com.tacticalarchetypes.handler.ChainHandler;
import com.tacticalarchetypes.handler.GuardianHandler;
import com.tacticalarchetypes.handler.GuardianShieldManager;
import com.tacticalarchetypes.handler.IncantationHandler;
import com.tacticalarchetypes.handler.LiberatorHandler;
import com.tacticalarchetypes.handler.MushaHandler;
import com.tacticalarchetypes.handler.MysticHandler;
import com.tacticalarchetypes.handler.PhalanxHandler;
import com.tacticalarchetypes.handler.PlayerStateEvents;
import com.tacticalarchetypes.handler.PlayerStateTicker;
import com.tacticalarchetypes.handler.ReaperHandler;
import com.tacticalarchetypes.handler.SwordmasterHandler;
import com.tacticalarchetypes.tooltip.EnchantTooltipHandler;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.entity.EntityJoinLevelEvent;
import net.neoforged.neoforge.event.entity.EntityTravelToDimensionEvent;
import net.neoforged.neoforge.event.entity.ProjectileImpactEvent;
import net.neoforged.neoforge.event.entity.living.LivingDamageEvent;
import net.neoforged.neoforge.event.entity.living.LivingDeathEvent;
import net.neoforged.neoforge.event.entity.living.LivingEntityUseItemEvent;
import net.neoforged.neoforge.event.entity.living.LivingHealEvent;
import net.neoforged.neoforge.event.entity.living.LivingIncomingDamageEvent;
import net.neoforged.neoforge.event.entity.living.LivingShieldBlockEvent;
import net.neoforged.neoforge.event.entity.player.ArrowLooseEvent;
import net.neoforged.neoforge.event.entity.player.ItemTooltipEvent;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.event.server.ServerStoppingEvent;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;
import net.neoforged.neoforge.event.tick.ServerTickEvent;

/**
 * The single place where every game-bus listener of the mod is attached ({@code NeoForge.EVENT_BUS}).
 *
 * <p>Priority layout:</p>
 * <ul>
 *   <li>{@code LivingDamageEvent.Pre} HIGHEST → {@link DamageLedger#onPre} records the pre-hit health;</li>
 *   <li>{@code LivingDamageEvent.Pre} LOW → {@link LiberatorHandler#onDamagePre} multiplies a liberated
 *       wearer's outgoing melee damage (after other mods' normal-priority reductions, before absorption);</li>
 *   <li>{@code LivingDamageEvent.Pre} LOW → {@link PhalanxHandler#onDamagePre} scales incoming damage of a
 *       sneaking Phalanx Caster wearer (after armor/protection, before absorption);</li>
 *   <li>{@code LivingDamageEvent.Post} LOWEST → {@link DamageLedger#onPost} computes actual damage and fans
 *       out to {@link MeleeHitDispatcher};</li>
 *   <li>{@code LivingHealEvent} LOWEST → {@link ExternalHealingGuard#onLivingHeal};</li>
 *   <li>{@code LivingEntityUseItemEvent.Finish} → {@link ExternalHealingGuard#onItemUseFinish};</li>
 *   <li>{@code ArrowLooseEvent} LOWEST → {@link MysticHandler#onArrowLoose} fires the Mystic Caster extra arrows;</li>
 *   <li>{@code PlayerTickEvent.Post} LOWEST → {@link PlayerStateTicker#onPlayerTick};</li>
 *   <li>tick hooks → {@link MysticHandler#tick} (Mystic Caster action bar/particles) and
 *       {@link PhalanxHandler#tick} (Phalanx Caster sneak rune ring);</li>
 *   <li>{@code LivingShieldBlockEvent} LOWEST → {@link GuardianHandler#onShieldBlock}: reads the final block
 *       state and only occupies the Guardian cooldown and queues the grant;</li>
 *   <li>{@code ServerTickEvent.Post} → {@link GuardianShieldManager#onServerTick}: hands out the queued
 *       Guardian shields after this tick's damage is settled, then sweeps expired shields;</li>
 *   <li>Guardian cleanup: {@code LivingDeathEvent} → {@link GuardianShieldManager#onLivingDeath};
 *       {@code PlayerLoggedOutEvent} / {@code PlayerChangedDimensionEvent} → the manager's matching
 *       handlers (in addition to {@link PlayerStateEvents}); {@code PlayerEvent.Clone} →
 *       {@link GuardianShieldManager#onPlayerClone}; {@code EntityTravelToDimensionEvent} →
 *       {@link GuardianShieldManager#onEntityTravelToDimension}; {@code ServerStoppingEvent} → both
 *       {@link PlayerStateEvents#onServerStopping} and {@link GuardianShieldManager#onServerStopping};</li>
 *   <li>melee hooks in fixed order (see below) including {@link IncantationHandler#onMeleeHit} at
 *       {@code ORDER_INCANTATION} (600);</li>
 *   <li>ranged hook {@link ChainHandler#onRangedHit} at {@code ORDER_CHAIN} (100);</li>
 *   <li>player lifecycle → {@link PlayerStateEvents};</li>
 *   <li>{@code ItemTooltipEvent} → {@link EnchantTooltipHandler#onTooltip}.</li>
 * </ul>
 *
 * <p>All nine enchantments are wired here: melee hooks via {@code MeleeHitDispatcher.registerMelee},
 * the Chain Caster arrow bounce via {@code MeleeHitDispatcher.registerRanged}, the Guardian shield block at
 * LOWEST priority plus its server-tick/lifecycle listeners, and the Mystic Caster action bar / Phalanx Caster rune
 * ring via {@code PlayerStateTicker.registerTickHook}. Do not register the same listener twice.</p>
 */
public final class TaEvents {

    private static boolean registered;

    private TaEvents() {
    }

    public static synchronized void register() {
        if (registered) {
            return;
        }
        registered = true;
        IEventBus bus = NeoForge.EVENT_BUS;

        // --- damage pipeline ---
        bus.addListener(EventPriority.HIGHEST, LivingDamageEvent.Pre.class, DamageLedger::onPre);
        bus.addListener(EventPriority.LOW, LivingDamageEvent.Pre.class, LiberatorHandler::onDamagePre);
        bus.addListener(EventPriority.LOW, LivingDamageEvent.Pre.class, MushaHandler::onDamagePre);
        bus.addListener(EventPriority.LOW, LivingDamageEvent.Pre.class, PhalanxHandler::onDamagePre);
        bus.addListener(EventPriority.LOWEST, LivingDamageEvent.Post.class, DamageLedger::onPost);

        // --- Guardian: block trigger at LOWEST, deferred grant and expiry on ServerTickEvent.Post, cleanup ---
        bus.addListener(EventPriority.LOWEST, LivingShieldBlockEvent.class, GuardianHandler::onShieldBlock);
        bus.addListener(ServerTickEvent.Post.class, GuardianShieldManager::onServerTick);
        bus.addListener(LivingDeathEvent.class, GuardianShieldManager::onLivingDeath);
        bus.addListener(EntityTravelToDimensionEvent.class, GuardianShieldManager::onEntityTravelToDimension);
        bus.addListener(PlayerEvent.PlayerLoggedOutEvent.class, GuardianShieldManager::onPlayerLoggedOut);
        bus.addListener(PlayerEvent.PlayerChangedDimensionEvent.class, GuardianShieldManager::onPlayerChangedDimension);
        bus.addListener(PlayerEvent.Clone.class, GuardianShieldManager::onPlayerClone);
        bus.addListener(ServerStoppingEvent.class, GuardianShieldManager::onServerStopping);

        // --- healing guard and food regeneration window ---
        bus.addListener(EventPriority.LOWEST, LivingHealEvent.class, ExternalHealingGuard::onLivingHeal);
        bus.addListener(LivingEntityUseItemEvent.Finish.class, ExternalHealingGuard::onItemUseFinish);

        // --- ranged release & Mystic Caster extra-arrow impact/i-frame/trail handling ---
        bus.addListener(EventPriority.LOWEST, ArrowLooseEvent.class, MysticHandler::onArrowLoose);
        bus.addListener(EntityJoinLevelEvent.class, MysticHandler::onEntityJoinLevel);
        bus.addListener(EventPriority.LOWEST, LivingIncomingDamageEvent.class, MysticHandler::onIncomingDamage);
        bus.addListener(EventPriority.LOWEST, ProjectileImpactEvent.class, MysticHandler::onProjectileImpact);
        bus.addListener(ServerStoppingEvent.class, e -> MysticHandler.clearTracking());

        // --- per-player tick and lifecycle ---
        bus.addListener(EventPriority.LOWEST, PlayerTickEvent.Post.class, PlayerStateTicker::onPlayerTick);
        PlayerStateTicker.registerTickHook(MysticHandler::tick);
        PlayerStateTicker.registerTickHook(PhalanxHandler::tick);
        bus.addListener(PlayerEvent.PlayerLoggedOutEvent.class, PlayerStateEvents::onLoggedOut);
        bus.addListener(PlayerEvent.PlayerChangedDimensionEvent.class, PlayerStateEvents::onChangedDimension);
        bus.addListener(PlayerEvent.Clone.class, PlayerStateEvents::onClone);
        bus.addListener(ServerStoppingEvent.class, PlayerStateEvents::onServerStopping);

        // --- tooltip (client-safe, registry independent) ---
        bus.addListener(ItemTooltipEvent.class, EnchantTooltipHandler::onTooltip);

        // --- melee hit hooks, fixed order: Liberator -> Musha -> [Reaper -> Phalanx] -> Swordmaster -> [Incantation] ---
        MeleeHitDispatcher.registerMelee(MeleeHitDispatcher.ORDER_LIBERATOR, "liberator", LiberatorHandler::onMeleeHit);
        MeleeHitDispatcher.registerMelee(MeleeHitDispatcher.ORDER_MUSHA, "musha", MushaHandler::onMeleeHit);
        MeleeHitDispatcher.registerMelee(MeleeHitDispatcher.ORDER_REAPER, "reaper", ReaperHandler::onMeleeHit);
        MeleeHitDispatcher.registerMelee(MeleeHitDispatcher.ORDER_PHALANX, "phalanx", PhalanxHandler::onMeleeHit);
        MeleeHitDispatcher.registerMelee(MeleeHitDispatcher.ORDER_SWORDMASTER, "swordmaster", SwordmasterHandler::onMeleeHit);
        MeleeHitDispatcher.registerMelee(MeleeHitDispatcher.ORDER_INCANTATION, "incantation", IncantationHandler::onMeleeHit);

        // --- ranged hit hooks: Chain Caster arrow bounce (Mystic Caster extra arrows carry no weapon stack and never enter) ---
        MeleeHitDispatcher.registerRanged(MeleeHitDispatcher.ORDER_CHAIN, "chain", ChainHandler::onRangedHit);
    }
}
