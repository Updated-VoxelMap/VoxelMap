package com.mamiyaotaru.voxelmap.util;

import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.WorldClient;
import net.minecraft.util.math.MathHelper;

public class CPULightmap {
    private static final CPULightmap INSTANCE = new CPULightmap();
    private static final Minecraft MINECRAFT = Minecraft.getMinecraft();

    private float blockLightRedFlicker = 0.0F;

    private float sunBrightness = 1.0F;
    private float skyFactor = 0.0F;
    private float blockFactor = 0.0F;
    private float skyLightColorR = 1.0F;
    private float skyLightColorG = 1.0F;
    private float skyLightColorB = 1.0F;
    private float brightnessFactor = 0.0F;
    private float[] brightnessTable = new float[16];
    private boolean lightning;
    private boolean end;
    private WorldClient world;

    public static CPULightmap getInstance() {
        return INSTANCE;
    }

    float mix(float v1, float v2, float mix) {
        return v1 * (1.0F - mix) + v2 * mix;
    }

    float notGamma(float x) {
        float nx = 1.0F - x;
        return 1.0F - nx * nx * nx * nx;
    }

    public void setup() {
        world = MINECRAFT.world;
        brightnessTable = world.provider.getLightBrightnessTable();
        lightning = world.getLastLightningBolt() > 0;
        end = world.provider.getDimensionType().getId() == 1;

        float g = world.getSunBrightness(1.0F);
        sunBrightness = g;
        skyFactor = g * 0.95F + 0.05F;

        blockLightRedFlicker = blockLightRedFlicker + (float) ((Math.random() - Math.random()) * Math.random() * Math.random() * 0.1);
        blockLightRedFlicker *= 0.9F;
        blockFactor = blockLightRedFlicker + 1.5F;

        skyLightColorR = g * 0.65F + 0.35F;
        skyLightColorG = g * 0.65F + 0.35F;
        skyLightColorB = 1.0F;

        brightnessFactor = Math.max(0.0F, MINECRAFT.gameSettings.gammaSetting);
    }

    public int getLight(int blockLight, int skyLight) {
        float blockBrightness = brightnessTable[blockLight] * blockFactor;
        float skyBrightness = lightning ? brightnessTable[skyLight] : brightnessTable[skyLight] * skyFactor;

        float blockR = blockBrightness;
        float blockG = blockBrightness * ((blockBrightness * 0.6F + 0.4F) * 0.6F + 0.4F);
        float blockB = blockBrightness * (blockBrightness * blockBrightness * 0.6F + 0.4F);

        float colorR = skyLightColorR * skyBrightness + blockR;
        float colorG = skyLightColorG * skyBrightness + blockG;
        float colorB = skyLightColorB * skyBrightness + blockB;

        colorR = mix(colorR, 0.75F, 0.04F);
        colorG = mix(colorG, 0.75F, 0.04F);
        colorB = mix(colorB, 0.75F, 0.04F);

        if (end) {
            colorR = 0.22F + blockR * 0.75F;
            colorG = 0.28F + blockG * 0.75F;
            colorB = 0.25F + blockB * 0.75F;
        }

        float[] colors = {colorR, colorG, colorB};
        world.provider.getLightmapColors(1.0F, sunBrightness, skyBrightness, blockBrightness, colors);
        colorR = colors[0];
        colorG = colors[1];
        colorB = colors[2];

        colorR = MathHelper.clamp(colorR, 0.0F, 1.0F);
        colorG = MathHelper.clamp(colorG, 0.0F, 1.0F);
        colorB = MathHelper.clamp(colorB, 0.0F, 1.0F);

        colorR = mix(colorR, notGamma(colorR), brightnessFactor);
        colorG = mix(colorG, notGamma(colorG), brightnessFactor);
        colorB = mix(colorB, notGamma(colorB), brightnessFactor);

        colorR = mix(colorR, 0.75F, 0.04F);
        colorG = mix(colorG, 0.75F, 0.04F);
        colorB = mix(colorB, 0.75F, 0.04F);

        colorR = MathHelper.clamp(colorR, 0.0F, 1.0F);
        colorG = MathHelper.clamp(colorG, 0.0F, 1.0F);
        colorB = MathHelper.clamp(colorB, 0.0F, 1.0F);

        return ARGB.colorFromFloat(1.0F, colorB, colorG, colorR);
    }
}
