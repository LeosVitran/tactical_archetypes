package com.tacticalarchetypes.network;

import com.tacticalarchetypes.TacticalArchetypes;
import io.netty.buffer.ByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;

/**
 * Compact S2C payload instructing nearby clients to spawn or refresh a custom 3D rendered VFX.
 */
public record VfxPayload(
        int typeId,
        double x1,
        double y1,
        double z1,
        double x2,
        double y2,
        double z2,
        float radius,
        float yaw,
        int colorA,
        int colorB,
        int durationTicks,
        int entityId,
        int extraInt
) implements CustomPacketPayload {

    public static final Type<VfxPayload> TYPE =
            new Type<>(ResourceLocation.fromNamespaceAndPath(TacticalArchetypes.MODID, "vfx"));

    public static final StreamCodec<ByteBuf, VfxPayload> STREAM_CODEC = new StreamCodec<>() {
        @Override
        public VfxPayload decode(ByteBuf buf) {
            int typeId = buf.readByte() & 0xFF;
            double x1 = buf.readDouble();
            double y1 = buf.readDouble();
            double z1 = buf.readDouble();
            double x2 = buf.readDouble();
            double y2 = buf.readDouble();
            double z2 = buf.readDouble();
            float radius = buf.readFloat();
            float yaw = buf.readFloat();
            int colorA = buf.readInt();
            int colorB = buf.readInt();
            int durationTicks = buf.readInt();
            int entityId = buf.readInt();
            int extraInt = buf.readInt();
            return new VfxPayload(typeId, x1, y1, z1, x2, y2, z2, radius, yaw, colorA, colorB,
                    durationTicks, entityId, extraInt);
        }

        @Override
        public void encode(ByteBuf buf, VfxPayload p) {
            buf.writeByte(p.typeId);
            buf.writeDouble(p.x1);
            buf.writeDouble(p.y1);
            buf.writeDouble(p.z1);
            buf.writeDouble(p.x2);
            buf.writeDouble(p.y2);
            buf.writeDouble(p.z2);
            buf.writeFloat(p.radius);
            buf.writeFloat(p.yaw);
            buf.writeInt(p.colorA);
            buf.writeInt(p.colorB);
            buf.writeInt(p.durationTicks);
            buf.writeInt(p.entityId);
            buf.writeInt(p.extraInt);
        }
    };

    public VfxType vfxType() {
        return VfxType.byId(typeId);
    }

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }
}
