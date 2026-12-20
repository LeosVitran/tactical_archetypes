package com.tacticalarchetypes.ally;

/** How a support effect decides which other players count as allies (PLAN §7.5). */
public enum AllyPolicy {
    /** Other teamless players and teammates count; players of other teams do not. */
    SMART,
    /** Every other player counts. */
    ALL_PLAYERS,
    /** Only players of the caster's own team count. */
    TEAM_ONLY,
    /** No player counts; only pets/partners (and the caster where explicitly included). */
    PETS_ONLY
}
