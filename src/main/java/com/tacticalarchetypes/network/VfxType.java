package com.tacticalarchetypes.network;

/**
 * Custom client-rendered 3D VFX archetypes synced from the server via {@link VfxPayload}.
 * None of these use vanilla Minecraft particles.
 */
public enum VfxType {
    MUSHA_AURA(true),
    MUSHA_DRAIN(false),
    LIBERATOR_READY(true),
    LIBERATOR_BURST(false),
    LIBERATOR_AURA(true),
    LIBERATOR_STRIKE(false),
    MYSTIC_ORBS(true),
    MYSTIC_VOLLEY(false),
    MYSTIC_ARROW_TRAIL(false),
    MYSTIC_IMPACT(false),
    PHALANX_STANCE(true),
    PHALANX_BURST(false),
    SWORDMASTER_SLASH(false),
    REAPER_SWEEP(false),
    REAPER_DRAIN(false),
    CHAIN_ARC(false),
    INCANTATION_HEAL(false),
    GUARDIAN_DOME(true),
    CHAIN_SLOW_MARK(true),
    GUARDIAN_BLOCK_WALL(false);

    private static final VfxType[] BY_ID = values();

    private final boolean refreshablePerEntity;

    VfxType(boolean refreshablePerEntity) {
        this.refreshablePerEntity = refreshablePerEntity;
    }

    /** True for continuous entity-attached auras/shields that refresh smoothly instead of stacking duplicates. */
    public boolean isRefreshablePerEntity() {
        return refreshablePerEntity;
    }

    public static VfxType byId(int id) {
        if (id < 0 || id >= BY_ID.length) {
            return MUSHA_DRAIN;
        }
        return BY_ID[id];
    }
}
