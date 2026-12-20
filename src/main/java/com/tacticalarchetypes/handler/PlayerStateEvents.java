package com.tacticalarchetypes.handler;

import com.tacticalarchetypes.combat.DamageLedger;
import com.tacticalarchetypes.state.TaAttachments;
import net.minecraft.world.entity.player.Player;
import net.minecraftforge.event.entity.player.PlayerEvent;
import net.minecraftforge.event.server.ServerStoppingEvent;

/**
 * Lifecycle cleanup for player state capabilities and transient combat state (Forge 1.19.2).
 */
public final class PlayerStateEvents {

    private PlayerStateEvents() {
    }

    public static void onLoggedOut(PlayerEvent.PlayerLoggedOutEvent event) {
        MushaHandler.cleanup(event.getEntity());
    }

    public static void onChangedDimension(PlayerEvent.PlayerChangedDimensionEvent event) {
        MushaHandler.cleanup(event.getEntity());
    }

    public static void onClone(PlayerEvent.Clone event) {
        Player newPlayer = event.getEntity();
        if (event.isWasDeath()) {
            TaAttachments.get(newPlayer).resetAll();
        } else {
            Player original = event.getOriginal();
            original.reviveCaps();
            try {
                TaAttachments.get(newPlayer).copyFrom(TaAttachments.get(original));
            } finally {
                original.invalidateCaps();
            }
        }
        MushaHandler.cleanup(newPlayer);
    }

    public static void onServerStopping(ServerStoppingEvent event) {
        DamageLedger.clear();
        MysticHandler.clearTracking();
    }
}
