package com.tacticalarchetypes.client.vfx;

import com.tacticalarchetypes.client.TaClientConfig;
import com.tacticalarchetypes.fx.Fx;
import com.tacticalarchetypes.network.VfxPayload;
import com.tacticalarchetypes.network.VfxType;
import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;
import java.util.Random;
import net.minecraftforge.client.event.ClientPlayerNetworkEvent;
import net.minecraftforge.event.TickEvent;

/**
 * Client-side lifecycle manager for active custom 3D VFX instances and local debris particles.
 */
public final class VfxManager {

    private static final int MAX_ACTIVE = 256;
    private static final int MAX_DEBRIS = 384;
    private static final List<ActiveVfx> ACTIVE = new ArrayList<>();
    private static final List<VfxDebris> DEBRIS = new ArrayList<>();
    private static long seedCounter = 1L;

    private VfxManager() {
    }

    public static void spawn(VfxPayload payload) {
        if (payload == null || !TaClientConfig.isVfxEnabled()) {
            return;
        }
        VfxType type = payload.vfxType();
        long seed = seedCounter++ * 0x9E3779B97F4A7C15L;
        boolean refreshed = false;

        if (type.isRefreshablePerEntity() && payload.entityId() >= 0) {
            for (ActiveVfx existing : ACTIVE) {
                if (existing.type == type && existing.entityId == payload.entityId()) {
                    existing.refresh(payload);
                    refreshed = true;
                    break;
                }
            }
        }
        if (!refreshed) {
            if (ACTIVE.size() >= MAX_ACTIVE) {
                ACTIVE.remove(0);
            }
            ACTIVE.add(new ActiveVfx(payload, seed));
        }
        if (TaClientConfig.isDebrisEnabled()) {
            spawnLocalDebris(payload, type, refreshed, seed);
        }
    }

    private static void spawnLocalDebris(VfxPayload p, VfxType type, boolean refreshed, long seed) {
        Random rng = new Random(seed ^ 0x2545F4914F6CDD1DL);
        switch (type) {
            case LIBERATOR_READY -> VfxDebris.spawnRisingEmbers(DEBRIS, MAX_DEBRIS, rng,
                    p.x1(), p.y1() + 0.4, p.z1(), refreshed ? 2 : 5, 0.85f, 1.4f, 0.14f,
                    Fx.DARK_GOLD, Fx.WHITE_GOLD, 16);
            case LIBERATOR_BURST -> {
                VfxDebris.spawnCrystalBurst(DEBRIS, MAX_DEBRIS, rng,
                        p.x1(), p.y1() + 0.9, p.z1(), 14, 0.6f, 0.36f, 0.24f,
                        Fx.OBSIDIAN, Fx.GOLD, 18);
                VfxDebris.spawnSlashSparks(DEBRIS, MAX_DEBRIS, rng,
                        p.x1(), p.y1() + 1.0, p.z1(), 8, 0.34f, 0.18f,
                        Fx.DARK_GOLD, Fx.WHITE_GOLD, 12);
            }
            case LIBERATOR_AURA -> VfxDebris.spawnRisingEmbers(DEBRIS, MAX_DEBRIS, rng,
                    p.x1(), p.y1() + 0.15, p.z1(), 3, 1.05f, 1.8f, 0.15f,
                    Fx.DARK_GOLD, Fx.GOLD, 14);
            case LIBERATOR_STRIKE -> {
                VfxDebris.spawnCrystalBurst(DEBRIS, MAX_DEBRIS, rng,
                        p.x1(), p.y1(), p.z1(), 8, 0.45f, 0.26f, 0.19f,
                        Fx.OBSIDIAN, Fx.WHITE_GOLD, 14);
                VfxDebris.spawnSlashSparks(DEBRIS, MAX_DEBRIS, rng,
                        p.x1(), p.y1(), p.z1(), 7, 0.28f, 0.16f,
                        Fx.DARK_GOLD, Fx.GOLD, 10);
            }
            case SWORDMASTER_SLASH -> {
                VfxDebris.spawnSlashSparks(DEBRIS, MAX_DEBRIS, rng,
                        p.x1(), p.y1(), p.z1(), 10, 0.30f, 0.17f,
                        Fx.CHI_XIAO_DARK, Fx.CHI_XIAO_RED, 11);
                VfxDebris.spawnCrystalBurst(DEBRIS, MAX_DEBRIS, rng,
                        p.x1(), p.y1(), p.z1(), 5, 0.25f, 0.20f, 0.14f,
                        Fx.CHI_XIAO_DARK, Fx.WHITE_GOLD, 11);
            }
            case PHALANX_STANCE -> VfxDebris.spawnRisingEmbers(DEBRIS, MAX_DEBRIS, rng,
                    p.x1(), p.y1() + 0.15, p.z1(), 2, Math.max(1.0f, p.radius() * 0.85f), 1.2f, 0.12f,
                    Fx.ARCANE_DEEP, Fx.CYAN, 14);
            case PHALANX_BURST -> {
                VfxDebris.spawnCrystalBurst(DEBRIS, MAX_DEBRIS, rng,
                        p.x1(), p.y1() + 0.65, p.z1(), 16, Math.min(2.0f, p.radius() * 0.55f), 0.32f, 0.22f,
                        Fx.ARCANE_DEEP, Fx.CYAN, 20);
                VfxDebris.spawnSlashSparks(DEBRIS, MAX_DEBRIS, rng,
                        p.x1(), p.y1() + 0.8, p.z1(), 8, 0.30f, 0.16f,
                        Fx.ARCANE_DEEP, Fx.ICE_WHITE, 12);
            }
            case MYSTIC_VOLLEY -> VfxDebris.spawnCrystalBurst(DEBRIS, MAX_DEBRIS, rng,
                    p.x1(), p.y1(), p.z1(), 7, 0.35f, 0.18f, 0.14f,
                    Fx.ARCANE_DEEP, Fx.CYAN, 12);
            case MYSTIC_IMPACT -> VfxDebris.spawnCrystalBurst(DEBRIS, MAX_DEBRIS, rng,
                    p.x1(), p.y1(), p.z1(), p.extraInt() > 0 ? 10 : 5, 0.25f, 0.24f, 0.15f,
                    Fx.ARCANE_DEEP, Fx.CYAN, 13);
            case MUSHA_AURA -> VfxDebris.spawnRisingEmbers(DEBRIS, MAX_DEBRIS, rng,
                    p.x1(), p.y1() + 0.15, p.z1(), p.extraInt() >= 2 ? 4 : 2, 0.85f, 1.5f, 0.15f,
                    Fx.OBSIDIAN, Fx.CRIMSON, 13);
            case MUSHA_DRAIN -> {
                VfxDebris.spawnSlashSparks(DEBRIS, MAX_DEBRIS, rng,
                        p.x1(), p.y1(), p.z1(), 6, 0.22f, 0.14f,
                        Fx.OBSIDIAN, Fx.CRIMSON, 9);
                VfxDebris.spawnRisingCrosses(DEBRIS, MAX_DEBRIS, rng,
                        p.x2(), p.y2() - 0.5, p.z2(), 2, 0.45f, 0.15f,
                        Fx.OBSIDIAN, Fx.EMBER_RED, 13);
            }
            case REAPER_SWEEP -> {
                VfxDebris.spawnCrystalBurst(DEBRIS, MAX_DEBRIS, rng,
                        p.x1(), p.y1(), p.z1(), 12, Math.min(1.6f, p.radius() * 0.5f), 0.28f, 0.19f,
                        Fx.OBSIDIAN, Fx.CRIMSON, 14);
                VfxDebris.spawnSlashSparks(DEBRIS, MAX_DEBRIS, rng,
                        p.x1(), p.y1(), p.z1(), 7, 0.26f, 0.16f,
                        Fx.DARK_VIOLET, Fx.CRIMSON, 10);
            }
            case REAPER_DRAIN -> VfxDebris.spawnRisingCrosses(DEBRIS, MAX_DEBRIS, rng,
                    p.x2(), p.y2() - 0.45, p.z2(), 2, 0.5f, 0.16f,
                    Fx.OBSIDIAN, Fx.CRIMSON, 14);
            case CHAIN_ARC -> {
                VfxDebris.spawnSlashSparks(DEBRIS, MAX_DEBRIS, rng,
                        p.x2(), p.y2(), p.z2(), 8, 0.26f, 0.15f,
                        Fx.DARK_VIOLET, Fx.CYAN, 11);
                VfxDebris.spawnCrystalBurst(DEBRIS, MAX_DEBRIS, rng,
                        p.x2(), p.y2(), p.z2(), 4, 0.25f, 0.16f, 0.14f,
                        Fx.DARK_VIOLET, Fx.VIOLET, 12);
            }
            case INCANTATION_HEAL -> {
                VfxDebris.spawnRisingCrosses(DEBRIS, MAX_DEBRIS, rng,
                        p.x2(), p.y2() - 1.1, p.z2(), 8, 0.78f, 0.21f,
                        0x0D3B26, Fx.HEAL_MINT, 20);
                VfxDebris.spawnRisingEmbers(DEBRIS, MAX_DEBRIS, rng,
                        p.x2(), p.y2() - 1.0, p.z2(), 5, 0.7f, 1.2f, 0.13f,
                        0x1B3A24, Fx.GOLD, 18);
            }
            case GUARDIAN_BLOCK_WALL -> VfxDebris.spawnCrystalBurst(DEBRIS, MAX_DEBRIS, rng,
                    p.x1(), p.y1(), p.z1(), 9, 0.45f, 0.22f, 0.16f,
                    Fx.DARK_GOLD, Fx.CYAN, 14);
            default -> {
            }
        }
    }

    public static List<ActiveVfx> active() {
        return ACTIVE;
    }

    public static List<VfxDebris> debris() {
        return DEBRIS;
    }

    public static void onClientTick(TickEvent.ClientTickEvent event) {
        if (event.phase != TickEvent.Phase.END) {
            return;
        }
        if (!ACTIVE.isEmpty()) {
            Iterator<ActiveVfx> it = ACTIVE.iterator();
            while (it.hasNext()) {
                if (it.next().tick()) {
                    it.remove();
                }
            }
        }
        if (!DEBRIS.isEmpty()) {
            Iterator<VfxDebris> dit = DEBRIS.iterator();
            while (dit.hasNext()) {
                if (dit.next().tick()) {
                    dit.remove();
                }
            }
        }
    }

    public static void onLogout(ClientPlayerNetworkEvent.LoggingOut event) {
        clear();
    }

    public static void clear() {
        ACTIVE.clear();
        DEBRIS.clear();
    }
}
