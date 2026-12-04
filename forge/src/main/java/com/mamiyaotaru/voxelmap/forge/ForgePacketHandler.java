package com.mamiyaotaru.voxelmap.forge;

import com.mamiyaotaru.voxelmap.legacy.Legacy;
import com.mamiyaotaru.voxelmap.VoxelConstants;
import com.mamiyaotaru.voxelmap.overlay.OverlayManager;
import com.mamiyaotaru.voxelmap.packets.StreamCodec;
import com.mamiyaotaru.voxelmap.packets.VoxelMapOverlayPayload;
import com.mamiyaotaru.voxelmap.packets.VoxelMapSettingsPayload;
import com.mamiyaotaru.voxelmap.packets.VoxelMapWorldIdPayload;
import io.netty.buffer.Unpooled;
import java.util.function.Consumer;
import net.minecraft.client.Minecraft;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.network.PacketBuffer;
import net.minecraft.util.ResourceLocation;
import cpw.mods.fml.common.eventhandler.SubscribeEvent;
import cpw.mods.fml.common.network.FMLEventChannel;
import cpw.mods.fml.common.network.FMLNetworkEvent;
import cpw.mods.fml.common.network.NetworkRegistry;
import cpw.mods.fml.common.network.internal.FMLProxyPacket;

public class ForgePacketHandler {
    static final String[] CHANNELS = {"voxelmap:settings", "voxelmap:overlay", "voxelmap:icons", "worldinfo:world_id", "voxelmap:setting"};
    static final String LEGACY_SETTINGS = CHANNELS[4];

    private ForgePacketHandler() {
    }

    private static FMLEventChannel settingsChannel;
    private static FMLEventChannel worldIdChannel;
    private static FMLEventChannel overlayChannel;
    private static FMLEventChannel iconRequestChannel;
    private static FMLEventChannel legacySettingsChannel;

    public static void register() {
        settingsChannel = NetworkRegistry.INSTANCE.newEventDrivenChannel(CHANNELS[0]);
        overlayChannel = NetworkRegistry.INSTANCE.newEventDrivenChannel(CHANNELS[1]);
        iconRequestChannel = NetworkRegistry.INSTANCE.newEventDrivenChannel(CHANNELS[2]);
        worldIdChannel = NetworkRegistry.INSTANCE.newEventDrivenChannel(CHANNELS[3]);
        legacySettingsChannel = NetworkRegistry.INSTANCE.newEventDrivenChannel(LEGACY_SETTINGS);
    }

    public static void registerClient() {
        ClientReceiver receiver = new ClientReceiver();
        settingsChannel.register(receiver);
        worldIdChannel.register(receiver);
        overlayChannel.register(receiver);
        legacySettingsChannel.register(receiver);
    }

    static PacketBuffer copy(FMLProxyPacket packet) {
        return new PacketBuffer(packet.payload().duplicate());
    }

    static <T> PacketBuffer encode(StreamCodec<PacketBuffer, T> codec, T payload) {
        PacketBuffer buf = new PacketBuffer(Unpooled.buffer());
        codec.encode(buf, payload);
        byte[] data = new byte[buf.readableBytes()];
        buf.readBytes(data);
        return new PacketBuffer(Unpooled.wrappedBuffer(data));
    }

    static <T> void sendToServer(FMLEventChannel channel, ResourceLocation id, StreamCodec<PacketBuffer, T> codec, T payload) {
        if (channel != null) {
            channel.sendToServer(new FMLProxyPacket(encode(codec, payload), id.toString()));
        }
    }

    static <T> boolean sendToPlayer(FMLEventChannel channel, EntityPlayerMP player, ResourceLocation id, StreamCodec<PacketBuffer, T> codec, T payload) {
        if (channel == null || player.playerNetServerHandler == null) {
            return false;
        }
        channel.sendTo(new FMLProxyPacket(encode(codec, payload), id.toString()), player);
        return true;
    }

    static boolean sendToPlayer(FMLEventChannel channel, EntityPlayerMP player, String id, byte[] data) {
        if (channel == null || player.playerNetServerHandler == null) {
            return false;
        }
        channel.sendTo(new FMLProxyPacket(new PacketBuffer(Unpooled.wrappedBuffer(data)), id), player);
        return true;
    }

    public static FMLEventChannel settingsChannel() {
        return settingsChannel;
    }

    public static FMLEventChannel legacySettingsChannel() {
        return legacySettingsChannel;
    }

    public static FMLEventChannel worldIdChannel() {
        return worldIdChannel;
    }

    public static FMLEventChannel overlayChannel() {
        return overlayChannel;
    }

    public static FMLEventChannel iconRequestChannel() {
        return iconRequestChannel;
    }

    public static final class ClientReceiver {
        @SubscribeEvent
        public void onPacket(FMLNetworkEvent.ClientCustomPacketEvent event) {
            String channel = event.packet.channel();
            if (VoxelMapSettingsPayload.PACKET_ID.id().toString().equals(channel) || LEGACY_SETTINGS.equals(channel)) {
                receive(event, VoxelMapSettingsPayload.PACKET_CODEC, VoxelMapSettingsPayload::parse);
            } else if (VoxelMapWorldIdPayload.PACKET_ID.id().toString().equals(channel)) {
                receive(event, VoxelMapWorldIdPayload.PACKET_CODEC, VoxelMapWorldIdPayload::parse);
            } else if (VoxelMapOverlayPayload.PACKET_ID.id().toString().equals(channel)) {
                receive(event, VoxelMapOverlayPayload.PACKET_CODEC, payload -> OverlayManager.receive(payload.data()));
            }
        }

        private static <T> void receive(FMLNetworkEvent.ClientCustomPacketEvent event, StreamCodec<PacketBuffer, T> codec, Consumer<T> handler) {
            T payload;
            try {
                payload = codec.decode(copy(event.packet));
            } catch (RuntimeException e) {
                VoxelConstants.getLogger().warn("Ignoring malformed VoxelMap payload on " + event.packet.channel() + ": " + e.getMessage());
                return;
            }
            if (payload != null) {
                Legacy.addScheduledTask(() -> {
                    VoxelConstants.getVoxelMapInstance().ensureInitialized();
                    handler.accept(payload);
                });
            }
        }
    }
}
