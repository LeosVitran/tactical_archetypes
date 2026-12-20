package com.tacticalarchetypes.enchant;

import com.tacticalarchetypes.TacticalArchetypes;
import java.util.List;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.damagesource.EntityDamageSource;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;

/**
 * The four custom secondary damage sources for Forge 1.19.2.
 *
 * <p>All four bypass armor, enchantments, magic/resistance, shields, invulnerability frames, and knockback,
 * and never re-enter the on-hit pipeline ({@link #isSecondary(DamageSource)} is always true). Both direct
 * and causing entity are the owning player so kills are credited to the player.</p>
 */
public final class TaDamageTypes {

    public static final String SECONDARY_SLASH = TacticalArchetypes.MODID + ".secondary_slash";
    public static final String PHALANX_BURST = TacticalArchetypes.MODID + ".phalanx_burst";
    public static final String REAPER_SPLASH = TacticalArchetypes.MODID + ".reaper_splash";
    public static final String CHAIN_BOUNCE = TacticalArchetypes.MODID + ".chain_bounce";

    private static final List<String> ALL = List.of(SECONDARY_SLASH, PHALANX_BURST, REAPER_SPLASH, CHAIN_BOUNCE);

    private TaDamageTypes() {
    }

    public static List<String> all() {
        return ALL;
    }

    /** Creates a secondary damage source credited to {@code attacker} that bypasses armor/magic/invuln/knockback. */
    public static DamageSource source(String id, ServerPlayer attacker) {
        return new SecondaryDamageSource(id, attacker);
    }

    /**
     * Deals secondary damage to {@code target} while bypassing invulnerability frames and preserving knockback
     * (no knockback impulse applied by the secondary hit), matching the 1.21.1 damage-type tags.
     */
    public static boolean dealSecondary(LivingEntity target, String id, ServerPlayer attacker, float amount) {
        if (target == null || !(amount > 0.0f)) {
            return false;
        }
        int prevInvuln = target.invulnerableTime;
        Vec3 prevMotion = target.getDeltaMovement();
        target.invulnerableTime = 0;
        boolean dealt;
        try {
            dealt = target.hurt(source(id, attacker), amount);
        } finally {
            target.invulnerableTime = prevInvuln;
            target.setDeltaMovement(prevMotion);
        }
        return dealt;
    }

    /** True for any of the mod's four secondary (non-on-hit) damage sources. */
    public static boolean isSecondary(DamageSource source) {
        return source instanceof SecondaryDamageSource;
    }

    private static final class SecondaryDamageSource extends EntityDamageSource {
        SecondaryDamageSource(String msgId, ServerPlayer attacker) {
            super(msgId, attacker);
            this.bypassArmor();
            this.bypassMagic();
            this.bypassEnchantments();
        }
    }
}
