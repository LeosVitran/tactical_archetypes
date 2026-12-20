package com.tacticalarchetypes.network;

import com.tacticalarchetypes.TacticalArchetypes;
import com.tacticalarchetypes.client.vfx.VfxManager;
import java.util.function.Supplier;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.fml.DistExecutor;
import net.minecraftforge.network.NetworkDirection;
import net.minecraftforge.network.NetworkEvent;
import net.minecraftforge.network.NetworkRegistry;
import net.minecraftforge.network.PacketDistributor;
import net.minecraftforge.network.simple.SimpleChannel;

/**
 * Registers the mod's Forge 1.19.2 {@link SimpleChannel} and broadcasts custom 3D VFX packets safely.
 */
public final class TaNetwork {

    private static final String PROTOCOL_VERSION = "1";
    private static final double BROADCAST_RADIUS = 64.0;

    public static final SimpleChannel CHANNEL = NetworkRegistry.newSimpleChannel(
            new ResourceLocation(TacticalArchetypes.MODID, "main"),
            () -> PROTOCOL_VERSION,
            PROTOCOL_VERSION::equals,
            PROTOCOL_VERSION::equals);

    private static boolean registered;

    private TaNetwork() {
    }

    public static synchronized void register() {
        if (registered) {
            return;
        }
        registered = true;
        CHANNEL.messageBuilder(VfxPayload.class, 0, NetworkDirection.PLAY_TO_CLIENT)
                .encoder(VfxPayload::encode)
                .decoder(VfxPayload::decode)
                .consumerMainThread(TaNetwork::handleVfx)
                .add();
    }

    private static void handleVfx(VfxPayload payload, Supplier<NetworkEvent.Context> ctxSupplier) {
        NetworkEvent.Context ctx = ctxSupplier.get();
        DistExecutor.unsafeRunWhenOn(Dist.CLIENT, () -> () -> ClientDispatch.accept(payload));
        ctx.setPacketHandled(true);
    }

    /** Sends a VFX payload to all real players within 64 blocks (safe in headless GameTests). */
    public static void sendNear(ServerLevel level, VfxPayload payload) {
        if (level == null || payload == null || level.getServer() == null) {
            return;
        }
        if (level.players().isEmpty()) {
            return;
        }
        CHANNEL.send(
                PacketDistributor.NEAR.with(() -> new PacketDistributor.TargetPoint(
                        payload.x1(), payload.y1(), payload.z1(), BROADCAST_RADIUS, level.dimension())),
                payload);
    }

    /** Inner class isolates client-only {@link VfxManager} from dedicated-server classloading. */
    private static final class ClientDispatch {
        private static void accept(VfxPayload payload) {
            VfxManager.spawn(payload);
        }
    }
}
