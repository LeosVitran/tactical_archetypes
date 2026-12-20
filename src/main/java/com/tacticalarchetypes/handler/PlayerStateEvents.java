package com.tacticalarchetypes.handler;

import com.tacticalarchetypes.combat.DamageLedger;
import com.tacticalarchetypes.state.PlayerArchetypeState;
import com.tacticalarchetypes.state.TaAttachments;
import net.minecraft.world.entity.player.Player;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.event.server.ServerStoppingEvent;

/**
 * Lifecycle cleanup for player state and transient combat state.
 *
 * <ul>
 *   <li>Logout / dimension change: strip the Soloblade transient attribute modifier immediately (the state
 *       attachment itself is kept; the ticker reconciles the modifier again when the player is present).</li>
 *   <li>Clone: when the player died, install a brand-new {@link PlayerArchetypeState} (cooldowns, stacks,
 *       liberation, food window all cleared); when the player merely returned from the End, keep the state
 *       that NeoForge copied for living clones. Strip the transient modifier from the new instance.</li>
 *   <li>Server stopping: clear the damage ledger.</li>
 * </ul>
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
            newPlayer.setData(TaAttachments.PLAYER_STATE.get(), new PlayerArchetypeState());
        }
        // Non-death clone: NeoForge already copied the attachment; nothing to do besides removing the
        // transient ATTACK_SPEED modifier from the new player (it is never copied).
        MushaHandler.cleanup(newPlayer);
    }

    public static void onServerStopping(ServerStoppingEvent event) {
        DamageLedger.clear();
    }
}
