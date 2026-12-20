package com.tacticalarchetypes.math;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

/**
 * Pure bookkeeping of active Guardian shields: which targets own a shield record, when it expires and how
 * much of the absorption pool belongs to it. {@code GuardianShieldManager} uses this class for every
 * grant/expiry/cleanup decision and keeps only the Minecraft handles (entity, level, modifier) beside it.
 *
 * <p>Not thread-safe on purpose: the manager calls it from the server main thread only.</p>
 */
public final class GuardianShieldBook {

    /** One live shield record. {@code granted} is our share of the pool; expiry is a game time in ticks. */
    public record Entry(UUID targetId, long expiresAtGameTime, double granted) {
    }

    private final Map<UUID, Entry> entries = new HashMap<>();

    /**
     * Decides whether a shield may be granted to {@code targetId} at {@code now}. An expired record is
     * treated as absent (the manager sweeps it before applying); a live record blocks any second grant.
     */
    public GuardianRules.Decision evaluate(UUID targetId, long now, float currentAbsorption,
                                           double configuredAbsorption, boolean hasVanillaAbsorption,
                                           int vanillaAmplifier) {
        Entry existing = targetId == null ? null : entries.get(targetId);
        boolean alreadyShielded = existing != null && !GuardianRules.isExpired(existing.expiresAtGameTime(), now);
        return GuardianRules.evaluate(alreadyShielded, currentAbsorption, configuredAbsorption,
                hasVanillaAbsorption, vanillaAmplifier);
    }

    /** Records a granted shield (replacing any expired record of the same target). */
    public Entry record(UUID targetId, long expiresAtGameTime, double granted) {
        Entry entry = new Entry(targetId, expiresAtGameTime, granted);
        entries.put(targetId, entry);
        return entry;
    }

    /** The record of {@code targetId}, or {@code null}. May already be expired until swept. */
    public Entry active(UUID targetId) {
        return targetId == null ? null : entries.get(targetId);
    }

    public boolean isTracked(UUID targetId) {
        return targetId != null && entries.containsKey(targetId);
    }

    /** True when {@code targetId} has a record whose expiry time has been reached. */
    public boolean isDue(UUID targetId, long now) {
        Entry entry = active(targetId);
        return entry != null && GuardianRules.isExpired(entry.expiresAtGameTime(), now);
    }

    /** Removes and returns the record of {@code targetId}, or {@code null} when none existed. */
    public Entry remove(UUID targetId) {
        return targetId == null ? null : entries.remove(targetId);
    }

    public int size() {
        return entries.size();
    }

    public void clear() {
        entries.clear();
    }
}
