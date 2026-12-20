package com.tacticalarchetypes.client.vfx;

import com.tacticalarchetypes.network.VfxPayload;
import com.tacticalarchetypes.network.VfxType;
import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;
import net.minecraftforge.client.event.ClientPlayerNetworkEvent;
import net.minecraftforge.event.TickEvent;

/**
 * Client-side lifecycle manager for active custom 3D VFX instances (Forge 1.19.2).
 */
public final class VfxManager {

    private static final int MAX_ACTIVE = 256;
    private static final List<ActiveVfx> ACTIVE = new ArrayList<>();
    private static long seedCounter = 1L;

    private VfxManager() {
    }

    public static void spawn(VfxPayload payload) {
        if (payload == null) {
            return;
        }
        VfxType type = payload.vfxType();
        if (type.isRefreshablePerEntity() && payload.entityId() >= 0) {
            for (ActiveVfx existing : ACTIVE) {
                if (existing.type == type && existing.entityId == payload.entityId()) {
                    existing.refresh(payload);
                    return;
                }
            }
        }
        if (ACTIVE.size() >= MAX_ACTIVE) {
            ACTIVE.remove(0);
        }
        ACTIVE.add(new ActiveVfx(payload, seedCounter++ * 0x9E3779B97F4A7C15L));
    }

    public static List<ActiveVfx> active() {
        return ACTIVE;
    }

    public static void onClientTick(TickEvent.ClientTickEvent event) {
        if (event.phase != TickEvent.Phase.END || ACTIVE.isEmpty()) {
            return;
        }
        Iterator<ActiveVfx> it = ACTIVE.iterator();
        while (it.hasNext()) {
            if (it.next().tick()) {
                it.remove();
            }
        }
    }

    public static void onLogout(ClientPlayerNetworkEvent.LoggingOut event) {
        ACTIVE.clear();
    }

    public static void clear() {
        ACTIVE.clear();
    }
}
