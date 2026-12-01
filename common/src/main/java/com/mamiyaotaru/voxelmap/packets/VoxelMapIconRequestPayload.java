package com.mamiyaotaru.voxelmap.packets;

import com.mamiyaotaru.voxelmap.VoxelConstants;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.Identifier;

public record VoxelMapIconRequestPayload(byte[] data) implements CustomPacketPayload {
    public static final CustomPacketPayload.Type<VoxelMapIconRequestPayload> PACKET_ID = new CustomPacketPayload.Type<>(Identifier.fromNamespaceAndPath(VoxelConstants.MOD_ID, "icon_request"));
    public static final StreamCodec<FriendlyByteBuf, VoxelMapIconRequestPayload> PACKET_CODEC = StreamCodec.of((buf, payload) -> buf.writeBytes(payload.data), buf -> {
        byte[] data = new byte[buf.readableBytes()];
        buf.readBytes(data);
        return new VoxelMapIconRequestPayload(data);
    });

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return PACKET_ID;
    }
}
