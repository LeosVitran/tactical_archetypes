package com.tacticalarchetypes.handler;

import com.tacticalarchetypes.Archetype;
import com.tacticalarchetypes.fx.Fx;
import com.tacticalarchetypes.network.VfxType;
import net.minecraft.world.phys.Vec3;
import com.tacticalarchetypes.TaConfig;
import com.tacticalarchetypes.enchant.TaEnchantments;
import com.tacticalarchetypes.math.ArchetypeMath;
import com.tacticalarchetypes.state.PlayerArchetypeState;
import com.tacticalarchetypes.state.TaAttachments;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.ShieldItem;
import net.minecraftforge.event.entity.living.ShieldBlockEvent;

/**
 * Guardian (internal id {@code guardian}), shields (Forge 1.19.2).
 */
public final class GuardianHandler {

    private GuardianHandler() {
    }

    /** Listener for {@code ShieldBlockEvent}, registered at LOWEST priority. */
    public static void onShieldBlock(ShieldBlockEvent event) {
        if (event == null || event.isCanceled()) {
            return;
        }
        if (!(event.getBlockedDamage() > 0.0f)) {
            return;
        }
        if (!(event.getEntity() instanceof ServerPlayer player)) {
            return;
        }
        if (!player.isAlive() || player.isSpectator()) {
            return;
        }
        if (!TaConfig.isEffectivelyEnabled(Archetype.GUARDIAN)) {
            return;
        }
        ItemStack use = player.getUseItem();
        if (!(use.getItem() instanceof ShieldItem)) {
            return;
        }
        if (!TaEnchantments.has(use, Archetype.GUARDIAN)) {
            return;
        }
        PlayerArchetypeState state = TaAttachments.get(player);
        if (state.getGuardianCooldownTicks() > 0) {
            return;
        }
        state.setGuardianCooldownTicks(ArchetypeMath.secondsToTicks(TaConfig.GUARDIAN_COOLDOWN_SECONDS.get()));
        GuardianShieldManager.scheduleGrant(player);
        Vec3 look = player.getLookAngle().normalize();
        Vec3 wallPos = player.getEyePosition().add(look.scale(0.95)).add(0.0, -0.25, 0.0);
        Fx.vfxDirected(player.getLevel(), VfxType.GUARDIAN_BLOCK_WALL, wallPos, look,
                (float) Math.max(1.5, TaConfig.ALLY_RADIUS.get()), Fx.GOLD, Fx.CYAN, 16);
    }
}
