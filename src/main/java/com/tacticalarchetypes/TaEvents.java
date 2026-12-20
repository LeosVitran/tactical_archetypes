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
import com.tacticalarchetypes.state.TaAttachments;
import com.tacticalarchetypes.tooltip.EnchantTooltipHandler;
import net.minecraft.world.entity.Entity;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.entity.EntityJoinLevelEvent;
import net.minecraftforge.event.entity.EntityTravelToDimensionEvent;
import net.minecraftforge.event.entity.ProjectileImpactEvent;
import net.minecraftforge.event.entity.living.LivingAttackEvent;
import net.minecraftforge.event.entity.living.LivingDamageEvent;
import net.minecraftforge.event.entity.living.LivingDeathEvent;
import net.minecraftforge.event.entity.living.LivingEntityUseItemEvent;
import net.minecraftforge.event.entity.living.LivingHealEvent;
import net.minecraftforge.event.entity.living.ShieldBlockEvent;
import net.minecraftforge.event.entity.player.ArrowLooseEvent;
import net.minecraftforge.event.entity.player.ItemTooltipEvent;
import net.minecraftforge.event.entity.player.PlayerEvent;
import net.minecraftforge.event.server.ServerStoppingEvent;
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraftforge.eventbus.api.IEventBus;

/**
 * Single registration point for all Forge 1.19.2 game-bus listeners ({@code MinecraftForge.EVENT_BUS}).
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
        IEventBus bus = MinecraftForge.EVENT_BUS;

        // --- capabilities ---
        bus.addGenericListener(Entity.class, TaAttachments::onAttachEntityCapabilities);

        // --- damage pipeline ---
        bus.addListener(EventPriority.LOW, false, LivingDamageEvent.class, LiberatorHandler::onDamagePre);
        bus.addListener(EventPriority.LOW, false, LivingDamageEvent.class, MushaHandler::onDamagePre);
        bus.addListener(EventPriority.LOW, false, LivingDamageEvent.class, PhalanxHandler::onDamagePre);
        bus.addListener(EventPriority.LOWEST, false, LivingDamageEvent.class, MysticHandler::onLivingDamageRestoreInvuln);
        bus.addListener(EventPriority.LOWEST, false, LivingDamageEvent.class, DamageLedger::onDamageLowest);

        // --- Guardian: shield block, deferred grant/expiry, cleanup ---
        bus.addListener(EventPriority.LOWEST, false, ShieldBlockEvent.class, GuardianHandler::onShieldBlock);
        bus.addListener(GuardianShieldManager::onServerTick);
        bus.addListener(GuardianShieldManager::onLivingDeath);
        bus.addListener(GuardianShieldManager::onEntityTravelToDimension);
        bus.addListener(GuardianShieldManager::onPlayerLoggedOut);
        bus.addListener(GuardianShieldManager::onPlayerChangedDimension);
        bus.addListener(GuardianShieldManager::onPlayerClone);
        bus.addListener(GuardianShieldManager::onServerStopping);

        // --- healing guard and food regeneration window ---
        bus.addListener(EventPriority.LOWEST, false, LivingHealEvent.class, ExternalHealingGuard::onLivingHeal);
        bus.addListener(ExternalHealingGuard::onItemUseFinish);

        // --- ranged release, Mystic Caster arrow trails/i-frames/impacts, Chain Caster arrow tagging ---
        bus.addListener(EventPriority.LOWEST, false, ArrowLooseEvent.class, MysticHandler::onArrowLoose);
        bus.addListener(MysticHandler::onEntityJoinLevel);
        bus.addListener(ChainHandler::onEntityJoinLevel);
        bus.addListener(EventPriority.LOWEST, false, LivingAttackEvent.class, MysticHandler::onLivingAttack);
        bus.addListener(EventPriority.LOWEST, false, ProjectileImpactEvent.class, MysticHandler::onProjectileImpact);

        // --- per-player tick and lifecycle ---
        bus.addListener(EventPriority.LOWEST, false, TickEvent.PlayerTickEvent.class, PlayerStateTicker::onPlayerTick);
        PlayerStateTicker.registerTickHook(MysticHandler::tick);
        PlayerStateTicker.registerTickHook(PhalanxHandler::tick);
        bus.addListener(PlayerStateEvents::onLoggedOut);
        bus.addListener(PlayerStateEvents::onChangedDimension);
        bus.addListener(PlayerStateEvents::onClone);
        bus.addListener(PlayerStateEvents::onServerStopping);

        // --- tooltip ---
        bus.addListener(EnchantTooltipHandler::onTooltip);

        // --- melee hit hooks in fixed order ---
        MeleeHitDispatcher.registerMelee(MeleeHitDispatcher.ORDER_LIBERATOR, "liberator", LiberatorHandler::onMeleeHit);
        MeleeHitDispatcher.registerMelee(MeleeHitDispatcher.ORDER_MUSHA, "musha", MushaHandler::onMeleeHit);
        MeleeHitDispatcher.registerMelee(MeleeHitDispatcher.ORDER_REAPER, "reaper", ReaperHandler::onMeleeHit);
        MeleeHitDispatcher.registerMelee(MeleeHitDispatcher.ORDER_PHALANX, "phalanx", PhalanxHandler::onMeleeHit);
        MeleeHitDispatcher.registerMelee(MeleeHitDispatcher.ORDER_SWORDMASTER, "swordmaster", SwordmasterHandler::onMeleeHit);
        MeleeHitDispatcher.registerMelee(MeleeHitDispatcher.ORDER_INCANTATION, "incantation", IncantationHandler::onMeleeHit);

        // --- ranged hit hooks ---
        MeleeHitDispatcher.registerRanged(MeleeHitDispatcher.ORDER_CHAIN, "chain", ChainHandler::onRangedHit);
    }
}
