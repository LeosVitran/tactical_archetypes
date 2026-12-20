package com.tacticalarchetypes.handler;

import com.tacticalarchetypes.state.PlayerArchetypeState;
import com.tacticalarchetypes.state.TaAttachments;
import java.util.List;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.function.Consumer;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;

/**
 * Single per-player tick entry point ({@code PlayerTickEvent.Post}, ServerPlayer only). In order:
 * <ol>
 *   <li>decrement the four cooldowns and the food-regeneration window (online ticks only);</li>
 *   <li>Soloblade: attack-speed modifier reconciliation and low-health particles (removes itself when
 *       unqualified);</li>
 *   <li>Liberator: charge / countdown / particle milestones (clears everything when unqualified);</li>
 *   <li>extra hooks registered by later slices via {@link #registerTickHook(Consumer)} in registration
 *       order (e.g. Mystic Caster action bar, Phalanx Caster sneak runes).</li>
 * </ol>
 */
public final class PlayerStateTicker {

    private static final List<Consumer<ServerPlayer>> EXTRA_TICK_HOOKS = new CopyOnWriteArrayList<>();

    private PlayerStateTicker() {
    }

    /** Registers an extra per-player tick hook (called for every ServerPlayer after the built-in logic). */
    public static void registerTickHook(Consumer<ServerPlayer> hook) {
        if (hook != null) {
            EXTRA_TICK_HOOKS.add(hook);
        }
    }

    /** Test hygiene only. */
    public static void clearTickHooks() {
        EXTRA_TICK_HOOKS.clear();
    }

    /** Listener for {@code PlayerTickEvent.Post}. */
    public static void onPlayerTick(PlayerTickEvent.Post event) {
        if (!(event.getEntity() instanceof ServerPlayer player)) {
            return;
        }
        PlayerArchetypeState state = player.getData(TaAttachments.PLAYER_STATE.get());
        state.tickCooldowns();
        MushaHandler.tick(player);
        LiberatorHandler.tick(player);
        for (Consumer<ServerPlayer> hook : EXTRA_TICK_HOOKS) {
            hook.accept(player);
        }
    }
}
