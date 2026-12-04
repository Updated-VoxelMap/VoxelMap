package com.mamiyaotaru.voxelmap.fabric;

import com.mamiyaotaru.voxelmap.overlay.OverlayManager;
import com.mamiyaotaru.voxelmap.packets.StreamCodec;
import com.mamiyaotaru.voxelmap.packets.VoxelMapOverlayPayload;
import com.mamiyaotaru.voxelmap.packets.VoxelMapSettingsPayload;
import com.mamiyaotaru.voxelmap.packets.VoxelMapWorldIdPayload;
import java.util.function.Consumer;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.fabricmc.fabric.api.networking.v1.PacketByteBufs;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.resources.ResourceLocation;

public class FabricPacketHandler {
    private FabricPacketHandler() {
    }

    static <T> FriendlyByteBuf encode(StreamCodec<FriendlyByteBuf, T> codec, T payload) {
        FriendlyByteBuf buf = PacketByteBufs.create();
        codec.encode(buf, payload);
        return buf;
    }

    private static <T> void registerClientReceiver(ResourceLocation id, StreamCodec<FriendlyByteBuf, T> codec, Consumer<T> handler) {
        ClientPlayNetworking.registerGlobalReceiver(id, (client, listener, buf, sender) -> {
            T payload = codec.decode(buf);
            if (payload != null) {
                client.execute(() -> handler.accept(payload));
            }
        });
    }

    public static void initClient() {
        registerClientReceiver(VoxelMapSettingsPayload.PACKET_ID.id(), VoxelMapSettingsPayload.PACKET_CODEC, VoxelMapSettingsPayload::parse);
        registerClientReceiver(VoxelMapWorldIdPayload.PACKET_ID.id(), VoxelMapWorldIdPayload.PACKET_CODEC, VoxelMapWorldIdPayload::parse);
        registerClientReceiver(VoxelMapOverlayPayload.PACKET_ID.id(), VoxelMapOverlayPayload.PACKET_CODEC, payload -> OverlayManager.receive(payload.data()));
    }

    public static void initServer() {
    }
}
