package com.tacticalarchetypes.state;

import com.tacticalarchetypes.TacticalArchetypes;
import net.minecraft.core.Direction;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.minecraftforge.common.capabilities.Capability;
import net.minecraftforge.common.capabilities.CapabilityManager;
import net.minecraftforge.common.capabilities.CapabilityToken;
import net.minecraftforge.common.capabilities.ICapabilitySerializable;
import net.minecraftforge.common.capabilities.RegisterCapabilitiesEvent;
import net.minecraftforge.common.util.LazyOptional;
import net.minecraftforge.event.AttachCapabilitiesEvent;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

/**
 * Forge 1.19.2 capability registration and lookup for {@link PlayerArchetypeState}.
 */
public final class TaAttachments {

    public static final ResourceLocation PLAYER_STATE_ID =
            new ResourceLocation(TacticalArchetypes.MODID, "player_state");

    public static final Capability<PlayerArchetypeState> PLAYER_STATE =
            CapabilityManager.get(new CapabilityToken<>() {});

    private TaAttachments() {
    }

    /** Mod-bus listener for {@code RegisterCapabilitiesEvent}. */
    public static void onRegisterCapabilities(RegisterCapabilitiesEvent event) {
        event.register(PlayerArchetypeState.class);
    }

    /** Forge-bus listener for {@code AttachCapabilitiesEvent<Entity>}. */
    public static void onAttachEntityCapabilities(AttachCapabilitiesEvent<Entity> event) {
        if (event.getObject() instanceof Player) {
            Provider provider = new Provider();
            event.addCapability(PLAYER_STATE_ID, provider);
            event.addListener(provider::invalidate);
        }
    }

    /** Returns the player's persistent archetype state (never null; falls back to an ephemeral instance if absent). */
    public static PlayerArchetypeState get(Player player) {
        if (player == null) {
            return new PlayerArchetypeState();
        }
        return player.getCapability(PLAYER_STATE).orElseGet(PlayerArchetypeState::new);
    }

    private static final class Provider implements ICapabilitySerializable<CompoundTag> {

        private final PlayerArchetypeState state = new PlayerArchetypeState();
        private final LazyOptional<PlayerArchetypeState> optional = LazyOptional.of(() -> state);

        @Override
        public @NotNull <T> LazyOptional<T> getCapability(@NotNull Capability<T> cap, @Nullable Direction side) {
            return cap == PLAYER_STATE ? optional.cast() : LazyOptional.empty();
        }

        @Override
        public CompoundTag serializeNBT() {
            return state.saveNBT();
        }

        @Override
        public void deserializeNBT(CompoundTag nbt) {
            state.loadNBT(nbt);
        }

        void invalidate() {
            optional.invalidate();
        }
    }
}
