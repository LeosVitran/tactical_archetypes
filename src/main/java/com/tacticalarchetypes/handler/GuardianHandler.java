package com.tacticalarchetypes.handler;

import com.tacticalarchetypes.Archetype;
import com.tacticalarchetypes.TaConfig;
import com.tacticalarchetypes.enchant.TaEnchantments;
import com.tacticalarchetypes.fx.Fx;
import com.tacticalarchetypes.math.ArchetypeMath;
import com.tacticalarchetypes.network.VfxType;
import com.tacticalarchetypes.state.PlayerArchetypeState;
import com.tacticalarchetypes.state.TaAttachments;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.ShieldItem;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.event.entity.living.LivingShieldBlockEvent;

/**
 * Guardian (internal id {@code guardian}), shields.
 *
 * <p>Listens to {@link LivingShieldBlockEvent} at LOWEST priority, so every other mod has already decided
 * whether the block happens. The trigger requires a non-cancelled event with {@code getBlocked() == true}
 * and a positive final blocked amount, a {@link ServerPlayer} blocker, both switches on, a shield
 * ({@link ShieldItem}) currently in use that carries the enchantment, and an available
 * {@code guardianCooldownTicks}.</p>
 *
 * <p>When it qualifies the cooldown is occupied immediately ({@code round(cooldownSeconds * 20)}, default
 * 10 s = 200 ticks) and the actual grant is queued with {@link GuardianShieldManager#scheduleGrant}. Nothing
 * is applied to any entity here: the event fires before {@code actuallyHurt}, so a shield given now to the
 * blocker would be eaten by the very hit it just blocked. The manager applies the queued grant at the end of
 * the tick, after the damage has been settled.</p>
 */
public final class GuardianHandler {

    private GuardianHandler() {
    }

    /** Listener for {@code LivingShieldBlockEvent}, registered at LOWEST priority. */
    public static void onShieldBlock(LivingShieldBlockEvent event) {
        if (event == null || event.isCanceled() || !event.getBlocked()) {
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
            return; // blocking without an actual shield in use never triggers Guardian
        }
        if (!TaEnchantments.has(use, Archetype.GUARDIAN, player.registryAccess())) {
            return;
        }
        PlayerArchetypeState state = player.getData(TaAttachments.PLAYER_STATE.get());
        if (state.getGuardianCooldownTicks() > 0) {
            return;
        }
        state.setGuardianCooldownTicks(ArchetypeMath.secondsToTicks(TaConfig.GUARDIAN_COOLDOWN_SECONDS.get()));
        Vec3 look = player.getLookAngle().normalize();
        Vec3 wallPos = player.getEyePosition().add(look.scale(0.95)).add(0.0, -0.25, 0.0);
        Fx.vfxDirected(player.serverLevel(), VfxType.GUARDIAN_BLOCK_WALL, wallPos, look,
                (float) Math.max(1.5, TaConfig.ALLY_RADIUS.get()), Fx.GOLD, Fx.CYAN, 16);
        GuardianShieldManager.scheduleGrant(player);
    }
}
