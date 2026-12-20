package com.tacticalarchetypes.client;

import com.tacticalarchetypes.client.vfx.VfxManager;
import com.tacticalarchetypes.client.vfx.VfxRenderer;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.eventbus.api.IEventBus;

/**
 * Client-only event wiring for custom 3D VFX rendering and tick cleanup (Forge 1.19.2).
 * Never loaded on a dedicated server.
 */
public final class TaClientEvents {

    private static boolean registered;

    private TaClientEvents() {
    }

    public static synchronized void register() {
        if (registered) {
            return;
        }
        registered = true;
        IEventBus bus = MinecraftForge.EVENT_BUS;
        bus.addListener(VfxManager::onClientTick);
        bus.addListener(VfxManager::onLogout);
        bus.addListener(VfxRenderer::onRenderLevelStage);
    }
}
