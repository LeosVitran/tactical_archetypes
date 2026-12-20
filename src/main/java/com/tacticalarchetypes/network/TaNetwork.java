package com.tacticalarchetypes.network;

import com.tacticalarchetypes.client.vfx.VfxManager;
import net.minecraft.server.level.ServerLevel;
import net.neoforged.fml.loading.FMLEnvironment;
import net.neoforged.neoforge.network.PacketDistributor;
import net.neoforged.neoforge.network.event.RegisterPayloadHandlersEvent;
import net.neoforged.neoforge.network.handling.IPayloadContext;
import net.neoforged.neoforge.network.registration.PayloadRegistrar;

/**
 * Registers the mod's custom VFX network payload and broadcasts it safely to nearby players.
 */
public final class TaNetwork {

    private static final double BROADCAST_RADIUS = 64.0;

    private TaNetwork() {
    }

    /** Mod-bus listener for {@code RegisterPayloadHandlersEvent}. */
    public static void onRegisterPayloads(RegisterPayloadHandlersEvent event) {
        PayloadRegistrar registrar = event.registrar("1");
        registrar.playToClient(VfxPayload.TYPE, VfxPayload.STREAM_CODEC, TaNetwork::handleVfx);
    }

    private static void handleVfx(VfxPayload payload, IPayloadContext context) {
        if (!FMLEnvironment.dist.isClient()) {
            return;
        }
        context.enqueueWork(() -> ClientDispatch.accept(payload));
    }

    /** Sends a VFX payload to all real players within 64 blocks (safe in headless GameTests). */
    public static void sendNear(ServerLevel level, VfxPayload payload) {
        if (level == null || payload == null || level.getServer() == null) {
            return;
        }
        if (level.players().isEmpty()) {
            return;
        }
        PacketDistributor.sendToPlayersNear(level, null, payload.x1(), payload.y1(), payload.z1(),
                BROADCAST_RADIUS, payload);
    }

    /** Inner class isolates client-only {@link VfxManager} from dedicated-server classloading. */
    private static final class ClientDispatch {
        private static void accept(VfxPayload payload) {
            VfxManager.spawn(payload);
        }
    }
}
