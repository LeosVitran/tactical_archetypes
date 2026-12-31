package com.tacticalarchetypes.mixin;

import com.tacticalarchetypes.combat.CombatFilters;
import com.tacticalarchetypes.combat.MeleeFollowUps;
import com.tacticalarchetypes.handler.MysticHandler;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.projectile.AbstractArrow;
import net.minecraft.server.level.ServerLevel;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(LivingEntity.class)
abstract class LivingEntityMixin implements MeleeFollowUps {
    // reobfJar remaps this shadow via gradle/mixin-fields.tsrg in the release jar.
    @Shadow(remap = false) protected float lastHurt;
    @Unique private Hit tacticalArchetypes$hit;

    @Override
    public Hit tacticalArchetypes$currentHit() {
        return tacticalArchetypes$hit;
    }

    @Inject(method = {"hurt", "m_6469_"}, at = @At("HEAD"), remap = false)
    private void tacticalArchetypes$begin(DamageSource source, float amount, CallbackInfoReturnable<Boolean> cir) {
        LivingEntity target = (LivingEntity) (Object) this;
        if (!(target.getCommandSenderWorld() instanceof ServerLevel)) {
            return;
        }
        if (CombatFilters.directMeleePlayer(source) != null) {
            tacticalArchetypes$hit = Hit.melee(tacticalArchetypes$hit, source);
        } else if (source.getDirectEntity() instanceof AbstractArrow arrow
                && arrow.getPersistentData().getBoolean(MysticHandler.EXTRA_ARROW_TAG)) {
            tacticalArchetypes$hit = Hit.extraArrow(tacticalArchetypes$hit, source, target.invulnerableTime, lastHurt);
            target.invulnerableTime = 0;
        }
    }

    @Inject(method = {"hurt", "m_6469_"}, at = @At("RETURN"), remap = false)
    private void tacticalArchetypes$end(DamageSource source, float amount, CallbackInfoReturnable<Boolean> cir) {
        Hit hit = tacticalArchetypes$hit;
        if (hit == null || hit.source() != source) {
            return;
        }
        tacticalArchetypes$hit = hit.parent();
        LivingEntity target = (LivingEntity) (Object) this;
        if (hit.followUps() == null) {
            // Also restore on a cancelled, blocked or fully absorbed extra arrow.
            target.invulnerableTime = hit.ticks();
            lastHurt = hit.threshold();
            return;
        }
        // Forge LivingDamageEvent runs before health subtraction, totem use and death checks.
        if (!cir.getReturnValueZ() || hit.followUps().isEmpty()) {
            return;
        }
        int ticks = target.invulnerableTime;
        float threshold = lastHurt;
        for (Runnable followUp : hit.followUps()) {
            if (!target.isAlive() || target.isRemoved()) {
                break;
            }
            try {
                followUp.run();
            } finally {
                lastHurt = threshold;
                target.invulnerableTime = ticks;
            }
        }
    }
}
