package com.tacticalarchetypes.handler;

import com.tacticalarchetypes.Archetype;
import com.tacticalarchetypes.TaConfig;
import com.tacticalarchetypes.combat.CombatFilters;
import com.tacticalarchetypes.enchant.TaEnchantments;
import com.tacticalarchetypes.fx.Fx;
import com.tacticalarchetypes.math.ArchetypeMath;
import com.tacticalarchetypes.math.LiberatorClock;
import com.tacticalarchetypes.network.VfxType;
import com.tacticalarchetypes.state.PlayerArchetypeState;
import com.tacticalarchetypes.state.TaAttachments;
import java.util.Locale;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.LivingEntity;
import net.neoforged.neoforge.event.entity.living.LivingDamageEvent;

/**
 * Liberator (internal id {@code liberator}), chest armor.
 *
 * <ul>
 *   <li>Tick: while qualified, one stack per {@code ticksPerStack} online ticks up to {@code maxStacks}; while
 *       liberated only the remaining ticks count down. Losing qualification (armor removed, switch off,
 *       death, spectator) clears every field immediately.</li>
 *   <li>Action bar: displays the live damage bonus and stack count while charging (yielding to Mystic Caster
 *       when the player is drawing a Mystic bow), and shows the active bonus plus remaining seconds while
 *       liberated.</li>
 *   <li>Visual effects: particle and sound bursts only trigger when reaching or unleashing full stacks
 *       ({@code stacks >= maxStacks}), keeping continuous low-stack combat clean and uncluttered.</li>
 *   <li>{@code LivingDamageEvent.Pre} (LOW): when a qualified wearer lands a direct melee hit with positive
 *       damage and has stored stacks while not yet liberated, all stacks are consumed immediately, the bonus
 *       {@code stacks * bonusPerStack} is locked in and liberation starts for {@code round(liberationSeconds * 20)}
 *       ticks (default 3.0 s = 60 ticks). Outgoing direct melee damage of a liberated wearer is then multiplied
 *       by {@code 1 + bonus}, so the triggering first hit is boosted immediately as well.</li>
 *   <li>Melee hit (Post dispatch): if not yet liberated and stacks == 0, restarts the charge accumulator.
 *       Hits while liberated do nothing.</li>
 * </ul>
 */
public final class LiberatorHandler {

    private static final double BONUS_EPSILON = 1.0e-6;

    private LiberatorHandler() {
    }

    public static boolean isQualified(ServerPlayer player) {
        return player != null && player.isAlive() && !player.isSpectator()
                && TaEnchantments.hasActiveOnChest(player, Archetype.LIBERATOR);
    }

    private static boolean isFullLiberation(LiberatorClock clock, int maxStacks, double bonusPerStack) {
        if (!clock.isLiberated()) {
            return false;
        }
        double fullBonus = ArchetypeMath.liberatorBonus(Math.max(1, maxStacks), bonusPerStack);
        return fullBonus > 0.0 && clock.bonus() + BONUS_EPSILON >= fullBonus;
    }

    /** Called every tick for each ServerPlayer from {@code PlayerStateTicker}. */
    public static void tick(ServerPlayer player) {
        PlayerArchetypeState state = player.getData(TaAttachments.PLAYER_STATE.get());
        LiberatorClock clock = state.getLiberator();
        if (!isQualified(player)) {
            clock.clear();
            return;
        }
        int maxStacks = TaConfig.LIBERATOR_MAX_STACKS.get();
        double bonusPerStack = TaConfig.LIBERATOR_BONUS_PER_STACK.get();
        int ticksPerStack = ArchetypeMath.ticksPerStack(TaConfig.LIBERATOR_SECONDS_PER_STACK.get());
        int previousStacks = clock.stacks();
        boolean wasLiberated = clock.isLiberated();
        clock.tick(maxStacks, ticksPerStack);

        if (clock.isLiberated()) {
            if (isFullLiberation(clock, maxStacks, bonusPerStack) && player.tickCount % 6 == 0) {
                liberationRing(player);
            }
            if (player.tickCount % 4 == 0 && !MysticHandler.isChanneling(player)) {
                showActiveActionBar(player, clock.bonus(), clock.remainingTicks());
            }
            return;
        }

        int stacks = clock.stacks();
        // Only emit milestone & ready VFX when reaching/holding full stacks.
        if (stacks >= maxStacks && previousStacks < maxStacks) {
            ServerLevel level = player.serverLevel();
            Fx.aura(level, VfxType.LIBERATOR_READY, player, 0.7f, Fx.GOLD, Fx.ICE_WHITE, 18, 1);
            Fx.sound(level, null, player.getX(), player.getY() + player.getBbHeight() * 0.6, player.getZ(),
                    SoundEvents.AMETHYST_BLOCK_CHIME, SoundSource.PLAYERS, 0.75f, 1.4f);
        }
        if (stacks >= maxStacks && player.tickCount % 8 == 0) {
            Fx.aura(player.serverLevel(), VfxType.LIBERATOR_READY, player, 0.7f, Fx.GOLD, Fx.ICE_WHITE, 16, 1);
        }

        if (!MysticHandler.isChanneling(player)) {
            if (stacks > 0 && (stacks != previousStacks || player.tickCount % 10 == 0)) {
                showChargeActionBar(player, stacks, maxStacks, bonusPerStack);
            } else if (wasLiberated) {
                showChargeActionBar(player, 0, maxStacks, bonusPerStack);
            }
        }
    }

    private static void showChargeActionBar(ServerPlayer player, int stacks, int maxStacks, double bonusPerStack) {
        double bonus = ArchetypeMath.liberatorBonus(stacks, bonusPerStack);
        String pct = String.valueOf(Math.round(bonus * 100.0));
        boolean full = stacks >= maxStacks && maxStacks > 0;
        Component name = Component.translatable("enchantment.tactical_archetypes.liberator")
                .withStyle(full ? new ChatFormatting[] {ChatFormatting.GOLD, ChatFormatting.BOLD}
                        : new ChatFormatting[] {ChatFormatting.GOLD});
        String key = full ? "actionbar.tactical_archetypes.liberator.ready"
                : "actionbar.tactical_archetypes.liberator.charge";
        Component bar = Component.translatable(key, name, pct, String.valueOf(stacks), String.valueOf(maxStacks))
                .withStyle(full ? ChatFormatting.GOLD : ChatFormatting.YELLOW);
        player.displayClientMessage(bar, true);
    }

    private static void showActiveActionBar(ServerPlayer player, double bonus, int remainingTicks) {
        String pct = String.valueOf(Math.round(bonus * 100.0));
        String seconds = String.format(Locale.ROOT, "%.1f", Math.max(0, remainingTicks) / 20.0);
        Component name = Component.translatable("enchantment.tactical_archetypes.liberator")
                .withStyle(ChatFormatting.GOLD, ChatFormatting.BOLD);
        Component bar = Component.translatable("actionbar.tactical_archetypes.liberator.active", name, pct, seconds)
                .withStyle(ChatFormatting.RED, ChatFormatting.BOLD);
        player.displayClientMessage(bar, true);
    }

    private static void liberationRing(ServerPlayer player) {
        float radius = (float) Math.max(0.9, player.getBbWidth() * 0.5 + 0.55);
        Fx.aura(player.serverLevel(), VfxType.LIBERATOR_AURA, player, radius, Fx.GOLD, Fx.EMBER_RED, 14, 1);
    }

    /** Listener for {@code LivingDamageEvent.Pre} registered at LOW priority. */
    public static void onDamagePre(LivingDamageEvent.Pre event) {
        ServerPlayer attacker = CombatFilters.directMeleePlayer(event.getSource());
        if (attacker == null || !isQualified(attacker) || event.getEntity() == attacker) {
            return;
        }
        if (!(event.getNewDamage() > 0.0f)) {
            return;
        }
        LiberatorClock clock = attacker.getData(TaAttachments.PLAYER_STATE.get()).getLiberator();
        int maxStacks = TaConfig.LIBERATOR_MAX_STACKS.get();
        double bonusPerStack = TaConfig.LIBERATOR_BONUS_PER_STACK.get();
        if (!clock.isLiberated() && clock.stacks() > 0) {
            boolean fullTrigger = clock.stacks() >= maxStacks;
            int liberationTicks = ArchetypeMath.liberationTicks(TaConfig.LIBERATOR_LIBERATION_SECONDS.get());
            LiberatorClock.HitOutcome outcome = clock.onHit(maxStacks, bonusPerStack, liberationTicks);
            if (outcome == LiberatorClock.HitOutcome.TRIGGERED) {
                if (fullTrigger && event.getEntity().level() instanceof ServerLevel level) {
                    burst(level, attacker);
                }
                if (!MysticHandler.isChanneling(attacker)) {
                    showActiveActionBar(attacker, clock.bonus(), clock.remainingTicks());
                }
            }
        }
        if (!clock.isLiberated()) {
            return;
        }
        double multiplier = 1.0 + clock.bonus();
        event.setNewDamage((float) (event.getNewDamage() * multiplier));
        if (isFullLiberation(clock, maxStacks, bonusPerStack)
                && event.getEntity().level() instanceof ServerLevel level) {
            double hx = event.getEntity().getX();
            double hy = event.getEntity().getY() + event.getEntity().getBbHeight() * 0.55;
            double hz = event.getEntity().getZ();
            Fx.vfx(level, VfxType.LIBERATOR_STRIKE, hx, hy, hz, 2.55f, attacker.getYRot(),
                    Fx.GOLD, Fx.WHITE_GOLD, 13);
        }
    }

    /** Melee-hit hook (dispatched after the hit's damage was applied). */
    public static void onMeleeHit(ServerLevel level, ServerPlayer attacker, LivingEntity victim, float actualDamage) {
        if (!(actualDamage > 0.0f) || attacker == null || !attacker.isAlive()) {
            return;
        }
        if (!isQualified(attacker)) {
            return;
        }
        LiberatorClock clock = attacker.getData(TaAttachments.PLAYER_STATE.get()).getLiberator();
        int maxStacks = TaConfig.LIBERATOR_MAX_STACKS.get();
        double bonusPerStack = TaConfig.LIBERATOR_BONUS_PER_STACK.get();
        boolean fullTrigger = !clock.isLiberated() && clock.stacks() >= maxStacks;
        int liberationTicks = ArchetypeMath.liberationTicks(TaConfig.LIBERATOR_LIBERATION_SECONDS.get());
        LiberatorClock.HitOutcome outcome = clock.onHit(maxStacks, bonusPerStack, liberationTicks);
        if (outcome == LiberatorClock.HitOutcome.TRIGGERED) {
            if (fullTrigger) {
                burst(level, attacker);
            }
            if (!MysticHandler.isChanneling(attacker)) {
                showActiveActionBar(attacker, clock.bonus(), clock.remainingTicks());
            }
        }
    }

    private static void burst(ServerLevel level, ServerPlayer player) {
        double x = player.getX();
        double baseY = player.getY();
        double y = baseY + player.getBbHeight() * 0.6;
        double z = player.getZ();
        Fx.vfx(level, VfxType.LIBERATOR_BURST, x, baseY, z, 2.8f, player.getYRot(), Fx.GOLD, Fx.EMBER_RED, 22);
        Fx.aura(level, VfxType.LIBERATOR_AURA, player, 0.95f, Fx.GOLD, Fx.EMBER_RED, 16, 1);
        Fx.sound(level, null, x, y, z, SoundEvents.BEACON_ACTIVATE, SoundSource.PLAYERS, 0.95f, 1.05f);
        Fx.sound(level, null, x, y, z, SoundEvents.ANVIL_LAND, SoundSource.PLAYERS, 0.35f, 1.25f);
    }
}
