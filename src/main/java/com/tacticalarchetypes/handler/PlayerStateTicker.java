package com.tacticalarchetypes.handler;

import com.tacticalarchetypes.state.PlayerArchetypeState;
import com.tacticalarchetypes.state.TaAttachments;
import java.util.List;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.function.Consumer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.event.TickEvent;

/**
 * Single per-player tick entry point ({@code TickEvent.PlayerTickEvent} Phase.END, ServerPlayer only).
 */
public final class PlayerStateTicker {

    private static final List<Consumer<ServerPlayer>> EXTRA_TICK_HOOKS = new CopyOnWriteArrayList<>();

    private PlayerStateTicker() {
    }

    public static void registerTickHook(Consumer<ServerPlayer> hook) {
        if (hook != null) {
            EXTRA_TICK_HOOKS.add(hook);
        }
    }

    public static void clearTickHooks() {
        EXTRA_TICK_HOOKS.clear();
    }

    /** Listener for {@code TickEvent.PlayerTickEvent}. */
    public static void onPlayerTick(TickEvent.PlayerTickEvent event) {
        if (event.phase != TickEvent.Phase.END) {
            return;
        }
        if (!(event.player instanceof ServerPlayer player)) {
            return;
        }
        PlayerArchetypeState state = TaAttachments.get(player);
        state.tickCooldowns();
        MushaHandler.tick(player);
        LiberatorHandler.tick(player);
        for (Consumer<ServerPlayer> hook : EXTRA_TICK_HOOKS) {
            hook.accept(player);
        }
    }
}
