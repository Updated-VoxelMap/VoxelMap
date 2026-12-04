package com.mamiyaotaru.voxelmap.forge;

import com.mamiyaotaru.voxelmap.overlay.OverlayManager;
import com.mamiyaotaru.voxelmap.packets.StreamCodec;
import com.mamiyaotaru.voxelmap.packets.VoxelMapIconRequestPayload;
import com.mamiyaotaru.voxelmap.packets.VoxelMapOverlayPayload;
import com.mamiyaotaru.voxelmap.packets.VoxelMapSettingsPayload;
import com.mamiyaotaru.voxelmap.packets.VoxelMapWorldIdPayload;
import io.netty.buffer.Unpooled;
import java.util.function.Consumer;
import net.minecraft.network.Connection;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.protocol.game.ClientboundCustomPayloadPacket;
import net.minecraft.network.protocol.game.ServerboundCustomPayloadPacket;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.fml.network.NetworkEvent;
import net.minecraftforge.fml.network.NetworkRegistry;
import net.minecraftforge.fml.network.event.EventNetworkChannel;

public class ForgePacketHandler {
    private ForgePacketHandler() {
    }

    private static EventNetworkChannel settingsChannel;
    private static EventNetworkChannel worldIdChannel;
    private static EventNetworkChannel overlayChannel;
    private static EventNetworkChannel iconRequestChannel;

    public static void register() {
        settingsChannel = channel(VoxelMapSettingsPayload.PACKET_ID.id());
        worldIdChannel = channel(VoxelMapWorldIdPayload.PACKET_ID.id());
        overlayChannel = channel(VoxelMapOverlayPayload.PACKET_ID.id());
        iconRequestChannel = channel(VoxelMapIconRequestPayload.PACKET_ID.id());

        clientReceiver(settingsChannel, VoxelMapSettingsPayload.PACKET_CODEC, VoxelMapSettingsPayload::parse);
        clientReceiver(worldIdChannel, VoxelMapWorldIdPayload.PACKET_CODEC, VoxelMapWorldIdPayload::parse);
        clientReceiver(overlayChannel, VoxelMapOverlayPayload.PACKET_CODEC, payload -> OverlayManager.receive(payload.data()));
    }

    private static EventNetworkChannel channel(ResourceLocation id) {
        return NetworkRegistry.ChannelBuilder.named(id)
                .networkProtocolVersion(() -> "1")
                .clientAcceptedVersions(version -> true)
                .serverAcceptedVersions(version -> true)
                .eventNetworkChannel();
    }

    private static <T> void clientReceiver(EventNetworkChannel channel, StreamCodec<FriendlyByteBuf, T> codec, Consumer<T> handler) {
        channel.addListener((NetworkEvent event) -> {
            if (!(event instanceof NetworkEvent.ServerCustomPayloadEvent) || event instanceof NetworkEvent.ServerCustomPayloadLoginEvent || event.getPayload() == null) {
                return;
            }
            NetworkEvent.Context context = event.getSource().get();
            T payload = codec.decode(event.getPayload());
            if (payload != null) {
                context.enqueueWork(() -> handler.accept(payload));
            }
            context.setPacketHandled(true);
        });
    }

    static <T> FriendlyByteBuf encode(StreamCodec<FriendlyByteBuf, T> codec, T payload) {
        FriendlyByteBuf buf = new FriendlyByteBuf(Unpooled.buffer());
        codec.encode(buf, payload);
        return buf;
    }

    static <T> void sendToServer(EventNetworkChannel channel, Connection connection, ResourceLocation id, StreamCodec<FriendlyByteBuf, T> codec, T payload) {
        if (channel.isRemotePresent(connection)) {
            connection.send(new ServerboundCustomPayloadPacket(id, encode(codec, payload)));
        }
    }

    static <T> boolean sendToPlayer(EventNetworkChannel channel, ServerPlayer player, ResourceLocation id, StreamCodec<FriendlyByteBuf, T> codec, T payload) {
        if (channel == null || !channel.isRemotePresent(player.connection.connection)) {
            return false;
        }
        player.connection.send(new ClientboundCustomPayloadPacket(id, encode(codec, payload)));
        return true;
    }

    public static EventNetworkChannel settingsChannel() {
        return settingsChannel;
    }

    public static EventNetworkChannel worldIdChannel() {
        return worldIdChannel;
    }

    public static EventNetworkChannel iconRequestChannel() {
        return iconRequestChannel;
    }
}
