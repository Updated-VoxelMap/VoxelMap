package com.mamiyaotaru.voxelmap.packets;

import com.mamiyaotaru.voxelmap.VoxelConstants;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;

public record VoxelMapOverlayPayload(byte[] data) implements CustomPacketPayload {
    public static final CustomPacketPayload.Type<VoxelMapOverlayPayload> PACKET_ID = new CustomPacketPayload.Type<>(ResourceLocation.fromNamespaceAndPath(VoxelConstants.MOD_ID, "overlay"));
    public static final StreamCodec<FriendlyByteBuf, VoxelMapOverlayPayload> PACKET_CODEC = StreamCodec.of((buf, payload) -> buf.writeBytes(payload.data), buf -> {
        byte[] data = new byte[buf.readableBytes()];
        buf.readBytes(data);
        return new VoxelMapOverlayPayload(data);
    });

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return PACKET_ID;
    }
}
