package com.tacticalarchetypes.combat;

import java.util.function.Supplier;

/**
 * In-thread marker for healing that comes from our own archetype effects. The healing guard lets calls made
 * inside {@link #run(Runnable)} pass untouched, even when the healed player is under the external-healing
 * block. Uses a {@link ThreadLocal} depth so nested runs pair correctly; server main thread only.
 */
public final class InternalHealing {

    private static final ThreadLocal<Integer> DEPTH = ThreadLocal.withInitial(() -> 0);

    private InternalHealing() {
    }

    public static boolean isActive() {
        return DEPTH.get() > 0;
    }

    /** Runs {@code action} with the internal-healing marker raised for the current thread. */
    public static void run(Runnable action) {
        int previous = DEPTH.get();
        DEPTH.set(previous + 1);
        try {
            action.run();
        } finally {
            if (previous == 0) {
                DEPTH.remove();
            } else {
                DEPTH.set(previous);
            }
        }
    }

    /** Supplier variant, handy for tests and for returning a value from inside the channel. */
    public static <T> T supply(Supplier<T> action) {
        int previous = DEPTH.get();
        DEPTH.set(previous + 1);
        try {
            return action.get();
        } finally {
            if (previous == 0) {
                DEPTH.remove();
            } else {
                DEPTH.set(previous);
            }
        }
    }
}
