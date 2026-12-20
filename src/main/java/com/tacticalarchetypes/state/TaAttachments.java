package com.tacticalarchetypes.state;

import com.tacticalarchetypes.TacticalArchetypes;
import net.neoforged.neoforge.attachment.AttachmentType;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;
import net.neoforged.neoforge.registries.NeoForgeRegistries;

/**
 * Attachment type registration. {@code player_state} is serialized with {@link PlayerArchetypeState#CODEC}
 * and deliberately does NOT call {@code copyOnDeath()}: dying yields a fresh default state, logging out and
 * back in keeps the saved one, and the End-exit clone copies it by default.
 */
public final class TaAttachments {

    public static final DeferredRegister<AttachmentType<?>> ATTACHMENTS =
            DeferredRegister.create(NeoForgeRegistries.Keys.ATTACHMENT_TYPES, TacticalArchetypes.MODID);

    public static final DeferredHolder<AttachmentType<?>, AttachmentType<PlayerArchetypeState>> PLAYER_STATE =
            ATTACHMENTS.register("player_state", () -> AttachmentType.builder(PlayerArchetypeState::new)
                    .serialize(PlayerArchetypeState.CODEC)
                    .build());

    private TaAttachments() {
    }
}
