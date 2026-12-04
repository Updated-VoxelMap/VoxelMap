package com.mamiyaotaru.voxelmap.legacy;

import java.lang.reflect.Field;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.block.Block;
import net.minecraft.client.Minecraft;
import net.minecraft.init.Blocks;
import net.minecraft.world.EnumSkyBlock;
import net.minecraft.world.IBlockAccess;
import net.minecraft.util.MathHelper;
import net.minecraft.util.ResourceLocation;
import net.minecraft.util.Timer;
import net.minecraft.world.World;
import net.minecraft.world.biome.BiomeGenBase;
import net.minecraft.world.chunk.Chunk;
import net.minecraft.world.chunk.EmptyChunk;
import net.minecraft.world.chunk.IChunkProvider;

public final class Legacy {
    private static Field timerField;
    private static Field textureObjectsField;
    private static final java.util.concurrent.ConcurrentLinkedQueue<Runnable> TASKS = new java.util.concurrent.ConcurrentLinkedQueue<>();

    private Legacy() {
    }

    public static Field field(Class<?> owner, String srgName, String mcpName) {
        for (String name : new String[] {srgName, mcpName}) {
            try {
                Field field = owner.getDeclaredField(name);
                field.setAccessible(true);
                return field;
            } catch (ReflectiveOperationException | RuntimeException ignored) {
            }
        }
        return null;
    }

    public static boolean isClientThread() {
        Minecraft minecraft = Minecraft.getMinecraft();
        return minecraft != null && minecraft.func_152345_ab();
    }

    public static void addScheduledTask(Runnable task) {
        if (isClientThread()) {
            task.run();
        } else {
            TASKS.add(task);
        }
    }

    public static void runScheduledTasks() {
        Runnable task;
        while ((task = TASKS.poll()) != null) {
            try {
                task.run();
            } catch (RuntimeException e) {
                org.apache.logging.log4j.LogManager.getLogger("VoxelMap").error("Scheduled task failed", e);
            }
        }
    }

    public static int drawString(net.minecraft.client.gui.FontRenderer font, String text, float x, float y, int color, boolean shadow) {
        org.lwjgl.opengl.GL11.glPushMatrix();
        org.lwjgl.opengl.GL11.glTranslatef(x, y, 0.0F);
        int width = font.drawString(text, 0, 0, color, shadow);
        org.lwjgl.opengl.GL11.glPopMatrix();
        return width;
    }

    public static net.minecraft.util.Vec3 look(net.minecraft.entity.Entity entity, float partialTicks) {
        if (entity instanceof net.minecraft.entity.EntityLivingBase living) {
            return living.getLook(partialTicks);
        }
        float pitch = entity.prevRotationPitch + (entity.rotationPitch - entity.prevRotationPitch) * partialTicks;
        float yaw = entity.prevRotationYaw + (entity.rotationYaw - entity.prevRotationYaw) * partialTicks;
        float f = MathHelper.cos(-yaw * 0.017453292F - (float) Math.PI);
        float f1 = MathHelper.sin(-yaw * 0.017453292F - (float) Math.PI);
        float f2 = -MathHelper.cos(-pitch * 0.017453292F);
        float f3 = MathHelper.sin(-pitch * 0.017453292F);
        return net.minecraft.util.Vec3.createVectorHelper(f1 * f2, f3, f * f2);
    }

    public static net.minecraft.client.model.ModelBase mainModel(net.minecraft.client.renderer.entity.RendererLivingEntity renderer) {
        try {
            return (net.minecraft.client.model.ModelBase) cpw.mods.fml.common.ObfuscationReflectionHelper.getPrivateValue(net.minecraft.client.renderer.entity.RendererLivingEntity.class, renderer, "field_77045_g", "mainModel");
        } catch (RuntimeException e) {
            return null;
        }
    }

    public static net.minecraft.util.EnumChatFormatting teamColor(net.minecraft.scoreboard.Team team) {
        if (team instanceof net.minecraft.scoreboard.ScorePlayerTeam scoreTeam) {
            String prefix = scoreTeam.getColorPrefix();
            for (int i = prefix.length() - 2; i >= 0; i--) {
                if (prefix.charAt(i) == '\u00a7') {
                    char code = Character.toLowerCase(prefix.charAt(i + 1));
                    for (net.minecraft.util.EnumChatFormatting format : net.minecraft.util.EnumChatFormatting.values()) {
                        if (format.getFormattingCode() == code && format.isColor()) {
                            return format;
                        }
                    }
                }
            }
        }
        return null;
    }

    public static net.minecraft.entity.player.EntityPlayer playerByUUID(World world, java.util.UUID id) {
        if (world == null) {
            return null;
        }
        for (Object entry : world.playerEntities) {
            if (entry instanceof net.minecraft.entity.player.EntityPlayer player && id.equals(player.getUniqueID())) {
                return player;
            }
        }
        return null;
    }

    public static String readString(net.minecraft.network.PacketBuffer buf, int maxLength) {
        try {
            return buf.readStringFromBuffer(maxLength);
        } catch (java.io.IOException e) {
            throw new io.netty.handler.codec.DecoderException(e);
        }
    }

    public static void writeString(net.minecraft.network.PacketBuffer buf, String value) {
        try {
            buf.writeStringToBuffer(value);
        } catch (java.io.IOException e) {
            throw new io.netty.handler.codec.EncoderException(e);
        }
    }

    public static boolean isModel(Block block) {
        int type = block.getRenderType();
        return type >= 0 && type != 4 && type != 22;
    }

    public static void deleteTexture(net.minecraft.client.renderer.texture.TextureManager manager, ResourceLocation location) {
        manager.deleteTexture(location);
        try {
            if (textureObjectsField == null) {
                textureObjectsField = field(net.minecraft.client.renderer.texture.TextureManager.class, "field_110585_a", "mapTextureObjects");
            }
            ((java.util.Map<?, ?>) textureObjectsField.get(manager)).remove(location);
        } catch (ReflectiveOperationException | RuntimeException ignored) {
        }
    }

    public static float partialTicks() {
        try {
            if (timerField == null) {
                timerField = field(Minecraft.class, "field_71428_T", "timer");
            }
            Timer timer = (Timer) timerField.get(Minecraft.getMinecraft());
            return timer == null ? 1.0F : timer.renderPartialTicks;
        } catch (ReflectiveOperationException | RuntimeException e) {
            return 1.0F;
        }
    }

    public static ResourceLocation blockName(Block block) {
        String name = Block.blockRegistry.getNameForObject(block);
        return name == null ? null : new ResourceLocation(name);
    }

    public static IBlockState getBlockState(IBlockAccess world, BlockPos pos) {
        return getBlockState(world, pos.getX(), pos.getY(), pos.getZ());
    }

    public static IBlockState getBlockState(IBlockAccess world, int x, int y, int z) {
        if (y < 0 || y > 255) {
            return IBlockState.of(Blocks.air, 0);
        }
        return IBlockState.of(world.getBlock(x, y, z), world.getBlockMetadata(x, y, z));
    }

    public static IBlockState getBlockState(Chunk chunk, BlockPos pos) {
        int y = pos.getY();
        if (y < 0 || y > 255) {
            return IBlockState.of(Blocks.air, 0);
        }
        int x = pos.getX() & 15;
        int z = pos.getZ() & 15;
        return IBlockState.of(chunk.getBlock(x, y, z), chunk.getBlockMetadata(x, y, z));
    }

    public static int getLight(World world, EnumSkyBlock type, BlockPos pos) {
        return world.getSavedLightValue(type, pos.getX(), MathHelper.clamp_int(pos.getY(), 0, 255), pos.getZ());
    }

    public static int getLight(Chunk chunk, EnumSkyBlock type, BlockPos pos) {
        return chunk.getSavedLightValue(type, pos.getX() & 15, MathHelper.clamp_int(pos.getY(), 0, 255), pos.getZ() & 15);
    }

    public static List<IBlockState> validStates(Block block) {
        List<IBlockState> states = new ArrayList<>(16);
        for (int meta = 0; meta < 16; meta++) {
            states.add(IBlockState.of(block, meta));
        }
        return states;
    }

    public static int precipitationHeight(Chunk chunk, BlockPos pos) {
        return chunk.getPrecipitationHeight(pos.getX() & 15, pos.getZ() & 15);
    }

    public static int precipitationHeight(World world, BlockPos pos) {
        return world.getPrecipitationHeight(pos.getX(), pos.getZ());
    }

    public static BiomeGenBase biome(World world, BlockPos pos) {
        return world.getBiomeGenForCoords(pos.getX(), pos.getZ());
    }

    public static Chunk chunkAt(World world, BlockPos pos) {
        return world.getChunkFromBlockCoords(pos.getX(), pos.getZ());
    }

    public static Chunk loadedChunk(World world, int chunkX, int chunkZ) {
        return world == null ? null : loadedChunk(world.getChunkProvider(), chunkX, chunkZ);
    }

    public static Chunk loadedChunk(IChunkProvider provider, int chunkX, int chunkZ) {
        if (provider == null || !provider.chunkExists(chunkX, chunkZ)) {
            return null;
        }
        Chunk chunk = provider.provideChunk(chunkX, chunkZ);
        return chunk == null || chunk instanceof EmptyChunk ? null : chunk;
    }

    public static List<BiomeGenBase> biomes() {
        List<BiomeGenBase> biomes = new ArrayList<>();
        for (BiomeGenBase biome : BiomeGenBase.getBiomeGenArray()) {
            if (biome != null) {
                biomes.add(biome);
            }
        }
        return biomes;
    }

    public static int redstoneColor(int power) {
        float f = power / 15.0F;
        float red = power == 0 ? 0.3F : f * 0.6F + 0.4F;
        float green = Math.max(0.0F, f * f * 0.7F - 0.5F);
        float blue = Math.max(0.0F, f * f * 0.6F - 0.7F);
        int r = MathHelper.clamp_int((int) (red * 255.0F), 0, 255);
        int g = MathHelper.clamp_int((int) (green * 255.0F), 0, 255);
        int b = MathHelper.clamp_int((int) (blue * 255.0F), 0, 255);
        return 0xFF000000 | r << 16 | g << 8 | b;
    }
}
