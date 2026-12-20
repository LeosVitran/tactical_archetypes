package com.tacticalarchetypes.combat;

import java.util.ArrayDeque;
import java.util.Deque;
import java.util.IdentityHashMap;
import java.util.Map;
import net.minecraft.world.entity.LivingEntity;
import net.neoforged.neoforge.event.entity.living.LivingDamageEvent;

/**
 * Server-side ledger of the health actually removed by each damage instance.
 *
 * <p>{@code LivingDamageEvent.Pre} runs after armor/protection and before the absorption shield: the
 * pre-hit health h0 is pushed. {@code Post} pops h0 and computes
 * {@code actual = max(0, min(h0, Post.getNewDamage()))}: Post's newDamage already excludes the part eaten by
 * absorption, and capping by h0 removes overkill. A per-entity stack keeps nested damage (our own secondary
 * hits fired from inside a Post callback) paired correctly. Only actual &gt; 0 is dispatched.</p>
 */
public final class DamageLedger {

    private static final Map<LivingEntity, Deque<Float>> STACKS = new IdentityHashMap<>();

    private DamageLedger() {
    }

    /** The actual damage formula (pure, unit-testable). */
    public static float actualDamage(float healthBefore, float postNewDamage) {
        return Math.max(0.0f, Math.min(healthBefore, postNewDamage));
    }

    /** Listener for {@code LivingDamageEvent.Pre} (registered at HIGHEST priority). */
    public static void onPre(LivingDamageEvent.Pre event) {
        LivingEntity entity = event.getEntity();
        STACKS.computeIfAbsent(entity, key -> new ArrayDeque<>()).push(entity.getHealth());
    }

    /** Listener for {@code LivingDamageEvent.Post} (registered at LOWEST priority). */
    public static void onPost(LivingDamageEvent.Post event) {
        LivingEntity entity = event.getEntity();
        Deque<Float> stack = STACKS.get(entity);
        if (stack == null || stack.isEmpty()) {
            return;
        }
        float healthBefore = stack.pop();
        if (stack.isEmpty()) {
            STACKS.remove(entity);
        }
        float actual = actualDamage(healthBefore, event.getNewDamage());
        if (actual > 0.0f) {
            MeleeHitDispatcher.dispatch(event.getSource(), entity, actual);
        }
    }

    /** Called on server stop. */
    public static void clear() {
        STACKS.clear();
    }

    /** Diagnostics: entities that currently have a pending Pre record. */
    public static int pendingEntities() {
        return STACKS.size();
    }
}
