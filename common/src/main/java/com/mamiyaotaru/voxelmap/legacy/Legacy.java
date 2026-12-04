package com.mamiyaotaru.voxelmap.legacy;

import java.lang.reflect.Field;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.block.Block;
import net.minecraft.client.Minecraft;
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
        return Block.blockRegistry.getNameForObject(block);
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
