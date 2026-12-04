package com.mamiyaotaru.voxelmap.legacy;

import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import net.minecraft.block.Block;
import net.minecraft.block.BlockCarpet;
import net.minecraft.block.BlockGrass;
import net.minecraft.block.BlockSlab;
import net.minecraft.block.BlockSnow;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.client.renderer.texture.TextureMap;
import net.minecraft.util.IIcon;
import net.minecraft.world.IBlockAccess;

public final class BlockModelShapes {
    public static final BlockModelShapes INSTANCE = new BlockModelShapes();
    private final Map<IBlockState, IBakedModel> models = new ConcurrentHashMap<>();
    private final Map<Class<?>, Boolean> tinted = new ConcurrentHashMap<>();

    private BlockModelShapes() {
    }

    public void clear() {
        this.models.clear();
    }

    public static TextureAtlasSprite missingSprite() {
        return Minecraft.getMinecraft().getTextureMapBlocks().getAtlasSprite("missingno");
    }

    public TextureAtlasSprite getTexture(IBlockState state) {
        return this.sprite(state, 1);
    }

    private TextureAtlasSprite sprite(IBlockState state, int side) {
        try {
            IIcon icon = state.getBlock().getIcon(side, state.getMeta());
            if (icon instanceof TextureAtlasSprite sprite) {
                return sprite;
            }
            if (icon != null) {
                TextureMap map = Minecraft.getMinecraft().getTextureMapBlocks();
                TextureAtlasSprite sprite = map.getTextureExtry(icon.getIconName());
                if (sprite != null) {
                    return sprite;
                }
            }
        } catch (RuntimeException ignored) {
        }
        return missingSprite();
    }

    public IBakedModel getModelForState(IBlockState state) {
        IBakedModel model = this.models.get(state);
        if (model == null) {
            try {
                model = this.build(state);
            } catch (RuntimeException e) {
                model = IBakedModel.EMPTY;
            }
            this.models.put(state, model);
        }
        return model;
    }

    private boolean tinted(Block block) {
        return this.tinted.computeIfAbsent(block.getClass(), type -> {
            for (Class<?> c = type; c != null && c != Block.class; c = c.getSuperclass()) {
                try {
                    c.getDeclaredMethod("colorMultiplier", IBlockAccess.class, int.class, int.class, int.class);
                    return true;
                } catch (NoSuchMethodException ignored) {
                }
                try {
                    c.getDeclaredMethod("func_149720_d", IBlockAccess.class, int.class, int.class, int.class);
                    return true;
                } catch (NoSuchMethodException ignored) {
                }
            }
            return false;
        });
    }

    private IBakedModel build(IBlockState state) {
        Block block = state.getBlock();
        int type = block.getRenderType();
        IBakedModel model = new IBakedModel();
        if (type == -1 || type == 4) {
            return model;
        }
        int tint = this.tinted(block) ? 0 : -1;
        switch (type) {
            case 1, 40 -> this.cross(model, this.sprite(state, 2), tint);
            case 6, 19 -> this.crops(model, this.sprite(state, 2), tint);
            case 5, 23 -> this.flat(model, this.sprite(state, 1), tint, type == 5 ? 0.015625F : 0.015625F);
            case 2 -> this.box(model, state, tint, 0.4375F, 0.0F, 0.4375F, 0.5625F, 0.625F, 0.5625F);
            default -> {
                float[] b = this.bounds(block, state.getMeta());
                this.box(model, state, tint, b[0], b[1], b[2], b[3], b[4], b[5]);
            }
        }
        return model;
    }

    private float[] bounds(Block block, int meta) {
        if (block instanceof BlockSlab && !block.isOpaqueCube()) {
            return (meta & 8) != 0 ? new float[]{0, 0.5F, 0, 1, 1, 1} : new float[]{0, 0, 0, 1, 0.5F, 1};
        }
        if (block instanceof BlockSnow) {
            return new float[]{0, 0, 0, 1, ((meta & 7) + 1) / 8.0F, 1};
        }
        if (block instanceof BlockCarpet) {
            return new float[]{0, 0, 0, 1, 0.0625F, 1};
        }
        if (block.renderAsNormalBlock()) {
            return new float[]{0, 0, 0, 1, 1, 1};
        }
        return new float[]{(float) block.getBlockBoundsMinX(), (float) block.getBlockBoundsMinY(), (float) block.getBlockBoundsMinZ(), (float) block.getBlockBoundsMaxX(), (float) block.getBlockBoundsMaxY(), (float) block.getBlockBoundsMaxZ()};
    }

    private void box(IBakedModel model, IBlockState state, int tint, float x0, float y0, float z0, float x1, float y1, float z1) {
        boolean grass = state.getBlock() instanceof BlockGrass;
        for (EnumFacing face : EnumFacing.values()) {
            TextureAtlasSprite sprite = this.sprite(state, face.getIndex());
            int faceTint = grass && face != EnumFacing.UP ? -1 : tint;
            float[][] v;
            float u0;
            float v0;
            float u1;
            float v1;
            switch (face) {
                case DOWN -> {
                    v = new float[][]{{x0, y0, z1}, {x0, y0, z0}, {x1, y0, z0}, {x1, y0, z1}};
                    u0 = x0; v0 = 1 - z1; u1 = x1; v1 = 1 - z0;
                }
                case UP -> {
                    v = new float[][]{{x0, y1, z0}, {x0, y1, z1}, {x1, y1, z1}, {x1, y1, z0}};
                    u0 = x0; v0 = z0; u1 = x1; v1 = z1;
                }
                case NORTH -> {
                    v = new float[][]{{x1, y1, z0}, {x1, y0, z0}, {x0, y0, z0}, {x0, y1, z0}};
                    u0 = 1 - x1; v0 = 1 - y1; u1 = 1 - x0; v1 = 1 - y0;
                }
                case SOUTH -> {
                    v = new float[][]{{x0, y1, z1}, {x0, y0, z1}, {x1, y0, z1}, {x1, y1, z1}};
                    u0 = x0; v0 = 1 - y1; u1 = x1; v1 = 1 - y0;
                }
                case WEST -> {
                    v = new float[][]{{x0, y1, z0}, {x0, y0, z0}, {x0, y0, z1}, {x0, y1, z1}};
                    u0 = z0; v0 = 1 - y1; u1 = z1; v1 = 1 - y0;
                }
                default -> {
                    v = new float[][]{{x1, y1, z1}, {x1, y0, z1}, {x1, y0, z0}, {x1, y1, z0}};
                    u0 = 1 - z1; v0 = 1 - y1; u1 = 1 - z0; v1 = 1 - y0;
                }
            }
            boolean onEdge = switch (face) {
                case DOWN -> y0 <= 0.0F;
                case UP -> y1 >= 1.0F;
                case NORTH -> z0 <= 0.0F;
                case SOUTH -> z1 >= 1.0F;
                case WEST -> x0 <= 0.0F;
                default -> x1 >= 1.0F;
            };
            model.add(onEdge ? face : null, this.quad(v, sprite, u0, v0, u1, v1, faceTint, face));
        }
    }

    private void cross(IBakedModel model, TextureAtlasSprite sprite, int tint) {
        float a = 0.05F;
        float b = 0.95F;
        model.add(null, this.quad(new float[][]{{a, 1, a}, {a, 0, a}, {b, 0, b}, {b, 1, b}}, sprite, 0, 0, 1, 1, tint, EnumFacing.SOUTH));
        model.add(null, this.quad(new float[][]{{b, 1, b}, {b, 0, b}, {a, 0, a}, {a, 1, a}}, sprite, 0, 0, 1, 1, tint, EnumFacing.NORTH));
        model.add(null, this.quad(new float[][]{{a, 1, b}, {a, 0, b}, {b, 0, a}, {b, 1, a}}, sprite, 0, 0, 1, 1, tint, EnumFacing.EAST));
        model.add(null, this.quad(new float[][]{{b, 1, a}, {b, 0, a}, {a, 0, b}, {a, 1, b}}, sprite, 0, 0, 1, 1, tint, EnumFacing.WEST));
    }

    private void crops(IBakedModel model, TextureAtlasSprite sprite, int tint) {
        for (float p : new float[]{0.25F, 0.75F}) {
            model.add(null, this.quad(new float[][]{{p, 1, 0}, {p, 0, 0}, {p, 0, 1}, {p, 1, 1}}, sprite, 0, 0, 1, 1, tint, EnumFacing.EAST));
            model.add(null, this.quad(new float[][]{{p, 1, 1}, {p, 0, 1}, {p, 0, 0}, {p, 1, 0}}, sprite, 0, 0, 1, 1, tint, EnumFacing.WEST));
            model.add(null, this.quad(new float[][]{{0, 1, p}, {0, 0, p}, {1, 0, p}, {1, 1, p}}, sprite, 0, 0, 1, 1, tint, EnumFacing.SOUTH));
            model.add(null, this.quad(new float[][]{{1, 1, p}, {1, 0, p}, {0, 0, p}, {0, 1, p}}, sprite, 0, 0, 1, 1, tint, EnumFacing.NORTH));
        }
    }

    private void flat(IBakedModel model, TextureAtlasSprite sprite, int tint, float y) {
        model.add(null, this.quad(new float[][]{{0, y, 0}, {0, y, 1}, {1, y, 1}, {1, y, 0}}, sprite, 0, 0, 1, 1, tint, EnumFacing.UP));
    }

    private BakedQuad quad(float[][] v, TextureAtlasSprite sprite, float u0, float v0, float u1, float v1, int tint, EnumFacing face) {
        float[][] uv = {{u0, v0}, {u0, v1}, {u1, v1}, {u1, v0}};
        int[] data = new int[28];
        for (int i = 0; i < 4; i++) {
            int o = i * 7;
            data[o] = Float.floatToRawIntBits(v[i][0]);
            data[o + 1] = Float.floatToRawIntBits(v[i][1]);
            data[o + 2] = Float.floatToRawIntBits(v[i][2]);
            data[o + 3] = -1;
            data[o + 4] = Float.floatToRawIntBits(sprite.getInterpolatedU(uv[i][0] * 16.0F));
            data[o + 5] = Float.floatToRawIntBits(sprite.getInterpolatedV(uv[i][1] * 16.0F));
        }
        return new BakedQuad(data, tint, face);
    }
}
