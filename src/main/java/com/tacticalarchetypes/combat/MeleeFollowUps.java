package com.tacticalarchetypes.combat;

import java.util.ArrayList;
import java.util.List;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.LivingEntity;

/** State belongs to the victim and is scoped to one call of LivingEntity.hurt, including nested hits. */
public interface MeleeFollowUps {
    record Hit(Hit parent, DamageSource source, int ticks, float threshold, List<Runnable> followUps) {
        public static Hit melee(Hit parent, DamageSource source) {
            return new Hit(parent, source, 0, 0, new ArrayList<>(2));
        }

        public static Hit extraArrow(Hit parent, DamageSource source, int ticks, float threshold) {
            return new Hit(parent, source, ticks, threshold, null);
        }
    }

    Hit tacticalArchetypes$currentHit();

    static void afterHit(LivingEntity target, Runnable followUp) {
        Hit hit = ((MeleeFollowUps) target).tacticalArchetypes$currentHit();
        if (hit != null && hit.followUps() != null) {
            hit.followUps().add(followUp);
        } else {
            followUp.run();
        }
    }
}
