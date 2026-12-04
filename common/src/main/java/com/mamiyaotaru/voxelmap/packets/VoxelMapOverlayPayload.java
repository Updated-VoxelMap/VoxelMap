package com.mamiyaotaru.voxelmap.packets;

import com.github.bsideup.jabel.Desugar;
import com.mamiyaotaru.voxelmap.VoxelConstants;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.resources.ResourceLocation;

@Desugar
public record VoxelMapOverlayPayload(byte[] data) implements CustomPacketPayload {
    public static final CustomPacketPayload.Type<VoxelMapOverlayPayload> PACKET_ID = new CustomPacketPayload.Type<>(new ResourceLocation(VoxelConstants.MOD_ID, "overlay"));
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
