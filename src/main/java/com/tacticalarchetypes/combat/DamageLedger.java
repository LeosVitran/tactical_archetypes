package com.tacticalarchetypes.combat;

import net.minecraft.world.entity.LivingEntity;
import net.minecraftforge.event.entity.living.LivingDamageEvent;

/**
 * Server-side ledger of the health actually removed by each damage instance (Forge 1.19.2).
 *
 * <p>In Forge 1.19.2 {@link LivingDamageEvent} runs inside {@code LivingEntity.actuallyHurt} after armor,
 * protection enchantments and resistance, and directly before absorption is subtracted. At {@code LOWEST}
 * priority, every modifier (including Liberator, Soloblade and Phalanx Caster) has already adjusted
 * {@code event.getAmount()}. Computing {@code afterAbsorption = max(0, amount - absorption)} and capping
 * by {@code entity.getHealth()} yields the exact health that vanilla is about to remove.</p>
 */
public final class DamageLedger {

    private DamageLedger() {
    }

    /** The actual damage formula (pure, unit-testable). */
    public static float actualDamage(float healthBefore, float postNewDamage) {
        return Math.max(0.0f, Math.min(healthBefore, postNewDamage));
    }

    /** Listener for {@code LivingDamageEvent} (registered at LOWEST priority). */
    public static void onDamageLowest(LivingDamageEvent event) {
        if (event.isCanceled()) {
            return;
        }
        LivingEntity entity = event.getEntity();
        float afterAbsorption = Math.max(0.0f, event.getAmount() - entity.getAbsorptionAmount());
        float actual = actualDamage(entity.getHealth(), afterAbsorption);
        if (actual > 0.0f) {
            MeleeHitDispatcher.dispatch(event.getSource(), entity, actual);
        }
    }

    /** Kept for lifecycle API parity. */
    public static void clear() {
    }
}
