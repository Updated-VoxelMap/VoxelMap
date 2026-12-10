package com.mamiyaotaru.voxelmap;

import com.mamiyaotaru.voxelmap.legacy.Legacy;
import com.mamiyaotaru.voxelmap.legacy.BakedQuads;
import com.google.common.collect.UnmodifiableIterator;
import com.mamiyaotaru.voxelmap.interfaces.AbstractMapData;
import com.mamiyaotaru.voxelmap.interfaces.IReloadListener;
import com.mamiyaotaru.voxelmap.rendering.RenderUtils;
import com.mamiyaotaru.voxelmap.textures.ConfiguredDynamicTexture;
import com.mamiyaotaru.voxelmap.util.BlockModel;
import com.mamiyaotaru.voxelmap.util.BlockRepository;
import com.mamiyaotaru.voxelmap.util.BlockTintSource;
import com.mamiyaotaru.voxelmap.util.ColorUtils;
import com.mamiyaotaru.voxelmap.util.MessageUtils;
import com.mamiyaotaru.voxelmap.util.MutableBlockPos;
import java.awt.Graphics;
import java.awt.Image;
import java.awt.image.BufferedImage;
import java.awt.image.RasterFormatException;
import java.io.IOException;
import java.io.InputStream;
import java.util.Collection;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Properties;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.stream.Collectors;
import java.util.stream.IntStream;
import javax.imageio.ImageIO;
import java.io.File;
import java.util.Enumeration;
import java.util.zip.ZipEntry;
import java.util.zip.ZipFile;
import net.minecraft.block.Block;
import net.minecraft.block.BlockDoor;
import net.minecraft.block.BlockDoublePlant;
import net.minecraft.block.BlockLiquid;
import net.minecraft.block.BlockOldLeaf;
import net.minecraft.block.BlockPlanks;
import net.minecraft.block.BlockRedstoneWire;
import net.minecraft.block.BlockSign;
import net.minecraft.block.material.Material;
import net.minecraft.block.properties.IProperty;
import net.minecraft.block.state.IBlockState;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.WorldClient;
import net.minecraft.client.renderer.BlockModelShapes;
import net.minecraft.client.renderer.block.model.BakedQuad;
import net.minecraft.client.resources.model.IBakedModel;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.client.renderer.texture.TextureMap;
import net.minecraft.client.resources.IResourceManager;
import net.minecraft.client.resources.ResourcePackRepository;
import com.mamiyaotaru.voxelmap.util.TextureContents;
import net.minecraft.world.biome.BiomeGenBase;
import net.minecraft.init.Blocks;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.util.EnumFacing;
import net.minecraft.util.ResourceLocation;
import net.minecraft.util.BlockPos;
import net.minecraft.util.MathHelper;
import com.mamiyaotaru.voxelmap.util.Resource;
import com.mamiyaotaru.voxelmap.util.ARGB;
import net.minecraft.world.ColorizerFoliage;
import net.minecraft.world.ColorizerGrass;
import net.minecraft.world.IBlockAccess;
import net.minecraft.world.WorldType;
import net.minecraft.world.chunk.Chunk;

public class ColorManager implements IReloadListener {
    private boolean resourcePacksChanged;
    private WorldClient world;
    private BufferedImage terrainBuff;
    private final ResourceLocation hueColorWheel = new ResourceLocation(VoxelConstants.MOD_ID, "images/color_picker/color_wheel_hue.png");
    private final ResourceLocation hueSatColorWheel = new ResourceLocation(VoxelConstants.MOD_ID, "images/color_picker/color_wheel_hue_sat.png");
    private int sizeOfBiomeArray;
    private int[] blockColors = new int[16384];
    private int[] blockColorsWithDefaultTint = new int[16384];
    private final Set<Integer> biomeTintsAvailable = ConcurrentHashMap.newKeySet();
    private final HashMap<Integer, int[][]> blockTintTables = new HashMap<>();
    private final HashSet<Integer> biomeTextureAvailable = new HashSet<>();
    private final HashMap<String, Integer> blockBiomeSpecificColors = new HashMap<>();
    private float failedToLoadX;
    private float failedToLoadY;
    private String renderPassThreeBlendMode;
    private boolean loaded;
    private boolean loadedTerrainImage;
    private boolean terrainDependentColorsProcessed;
    private final MutableBlockPos dummyBlockPos = new MutableBlockPos(BlockPos.ORIGIN.getX(), BlockPos.ORIGIN.getY(), BlockPos.ORIGIN.getZ());
    private final ColorResolver spruceColorResolver = (blockState, biome, blockPos) -> ColorizerFoliage.getFoliageColorPine();
    private final ColorResolver birchColorResolver = (blockState, biome, blockPos) -> ColorizerFoliage.getFoliageColorBirch();
    private final ColorResolver grassColorResolver = (blockState, biome, blockPos) -> biome.getGrassColorAtPos(blockPos);
    private final ColorResolver foliageColorResolver = (blockState, biome, blockPos) -> biome.getFoliageColorAtPos(blockPos);
    private final ColorResolver waterColorResolver = (blockState, biome, blockPos) -> biome.getWaterColorMultiplier();
    private final ColorResolver redstoneColorResolver = (blockState, biome, blockPos) -> Legacy.redstoneColor(blockState.getValue(BlockRedstoneWire.POWER));

    public ColorManager() {
        ++this.sizeOfBiomeArray;
    }

    public int getAirColor() {
        return ARGB.toABGR(this.blockColors[BlockRepository.airID]);
    }

    public ResourceLocation getHueColorWheel() {
        return this.hueColorWheel;
    }

    public ResourceLocation getHueSatColorWheel() {
        return this.hueSatColorWheel;
    }

    @Override
    public void onResourceManagerReload(IResourceManager resourceManager) {
        this.resourcePacksChanged = true;
    }

    public BufferedImage getTerrainImage() {
        return this.terrainBuff;
    }

    public boolean checkForChanges() {
        boolean biomesChanged = false;

        if (VoxelConstants.getClientWorld() != this.world) {
            this.world = VoxelConstants.getClientWorld();
            int largestBiomeID = 0;

            for (BiomeGenBase biome : Legacy.biomes()) {
                int biomeID = biome.biomeID;
                if (biomeID > largestBiomeID) {
                    largestBiomeID = biomeID;
                }
            }

            if (this.sizeOfBiomeArray != largestBiomeID + 1) {
                this.sizeOfBiomeArray = largestBiomeID + 1;
                biomesChanged = true;
            }
        }

        boolean changed = this.resourcePacksChanged || biomesChanged;
        this.resourcePacksChanged = false;
        if (changed) {
            this.loadColors();
        }

        return changed;
    }

    private void loadColors() {
        this.loaded = false;
        this.loadedTerrainImage = false;
        this.terrainDependentColorsProcessed = false;
        BlockRepository.getBlocks();
        this.loadColorPicker();
        this.loadTexturePackTerrainImage();
        TextureAtlasSprite missing = VoxelConstants.getMinecraft().getTextureMapBlocks().getMissingSprite();
        this.failedToLoadX = missing.getMinU();
        this.failedToLoadY = missing.getMinV();

        try {
            Arrays.fill(this.blockColors, 0xFEFF00FF);
            Arrays.fill(this.blockColorsWithDefaultTint, 0xFEFF00FF);
            this.loadSpecialColors();
            this.biomeTintsAvailable.clear();
            this.biomeTextureAvailable.clear();
            this.blockBiomeSpecificColors.clear();
            this.blockTintTables.clear();
            if (this.loadedTerrainImage) {
                this.processTerrainDependentColors();
            }

            VoxelConstants.getVoxelMapInstance().getMap().forceFullRender(true);
        } catch (Exception var5) {
            VoxelConstants.getLogger().error("error loading pack", var5);
        }

        this.loaded = true;
    }

    private void processTerrainDependentColors() {
        if (this.terrainDependentColorsProcessed) {
            return;
        }

        this.terrainDependentColorsProcessed = true;
        if (VoxelConstants.usesConnectedTextures()) {
            try {
                this.processCTM();
            } catch (Exception var4) {
                VoxelConstants.getLogger().error("error loading CTM " + var4.getLocalizedMessage(), var4);
            }

            try {
                this.processColorProperties();
            } catch (Exception var3) {
                VoxelConstants.getLogger().error("error loading custom color properties " + var3.getLocalizedMessage(), var3);
            }
        }

        VoxelConstants.getVoxelMapInstance().getMap().forceFullRender(true);
    }

    private void loadColorPicker() {
        try {
            ConfiguredDynamicTexture hueWheelTexture = new ConfiguredDynamicTexture(() -> "Hue Color Wheel", TextureContents.load(Minecraft.getMinecraft().getResourceManager(), this.hueColorWheel).image());
            hueWheelTexture.setSampler(RenderUtils.getSampler(true, false));
            VoxelConstants.getMinecraft().getTextureManager().loadTexture(this.hueColorWheel, hueWheelTexture);

            ConfiguredDynamicTexture hueSatWheelTexture = new ConfiguredDynamicTexture(() -> "Hue Saturation Color Wheel", TextureContents.load(Minecraft.getMinecraft().getResourceManager(), this.hueSatColorWheel).image());
            hueSatWheelTexture.setSampler(RenderUtils.getSampler(true, false));
            VoxelConstants.getMinecraft().getTextureManager().loadTexture(this.hueSatColorWheel, hueSatWheelTexture);

        } catch (Exception exception) {
        }

    }

    public void setSkyColor(int skyColor) {
        this.blockColors[BlockRepository.airID] = skyColor;
        this.blockColors[BlockRepository.voidAirID] = skyColor;
        this.blockColors[BlockRepository.caveAirID] = skyColor;
    }

    private void loadTexturePackTerrainImage() {
        RenderUtils.readTextureContentsToBufferedImage(VoxelConstants.getMinecraft().getTextureManager().getTexture(TextureMap.locationBlocksTexture).getGlTextureId(), image -> {
            terrainBuff = image;
            loadedTerrainImage = true;
            if (loaded) {
                this.processTerrainDependentColors();
            }
        });
    }

    private void loadSpecialColors() {
        int blockStateID;
        for (Iterator<IBlockState> blockStateIterator = BlockRepository.pistonTechBlock.getBlockState().getValidStates().iterator(); blockStateIterator.hasNext(); this.blockColors[blockStateID] = 0) {
            IBlockState blockState = blockStateIterator.next();
            blockStateID = BlockRepository.getStateId(blockState);
        }

        for (Iterator<IBlockState> var6 = BlockRepository.barrier.getBlockState().getValidStates().iterator(); var6.hasNext(); this.blockColors[blockStateID] = 0) {
            IBlockState blockState = var6.next();
            blockStateID = BlockRepository.getStateId(blockState);
        }

    }

    public final int getBlockColorWithDefaultTint(MutableBlockPos blockPos, int blockStateID) {
        if (this.loaded && loadedTerrainImage) {
            int col = 0x1B000000;

            try {
                col = this.blockColorsWithDefaultTint[blockStateID];
            } catch (ArrayIndexOutOfBoundsException ignored) {
            }
            return ARGB.toABGR(col != 0xFEFF00FF ? col : this.getBlockColor(blockPos, blockStateID));
        } else {
            return 0;
        }
    }

    public final int getBlockColor(MutableBlockPos blockPos, int blockStateID, BiomeGenBase biomeID) {
        if (this.loaded && loadedTerrainImage) {
            if (VoxelConstants.usesConnectedTextures() && this.biomeTextureAvailable.contains(blockStateID)) {
                Integer col = this.blockBiomeSpecificColors.get(blockStateID + " " + biomeID);
                if (col != null) {
                    return ARGB.toABGR(col);
                }
            }

            return ARGB.toABGR(this.getBlockColor(blockPos, blockStateID));
        } else {
            return 0;
        }
    }

    private int getBlockColor(int blockStateID) {
        return this.getBlockColor(this.dummyBlockPos, blockStateID);
    }

    private int getBlockColor(MutableBlockPos blockPos, int blockStateID) {
        int col = 0x1B000000;

        try {
            col = this.blockColors[blockStateID];
        } catch (ArrayIndexOutOfBoundsException var5) {
            this.resizeColorArrays(blockStateID);
        }

        if (col == 0xFEFF00FF || col == 0x1B000000) {
            col = this.computeBlockColor(blockPos, blockStateID);
        }

        return col;
    }

    private synchronized int computeBlockColor(MutableBlockPos blockPos, int blockStateID) {
        int col = this.blockColors[blockStateID];
        if (col == 0xFEFF00FF || col == 0x1B000000) {
            col = this.blockColors[blockStateID] = this.getColor(blockPos, BlockRepository.getStateById(blockStateID));
        }

        return col;
    }

    private int getBlockTint(IBlockState state, int layer) {
        BlockTintSource tintSource = BlockTintSource.get(state, layer);
        if (tintSource == null) {
            return 0xFFFFFFFF;
        }

        return tintSource.color(state);
    }

    private int getBlockTint(IBlockState state, IBlockAccess world, BlockPos pos, int layer) {
        BlockTintSource tintSource = BlockTintSource.get(state, layer);
        if (tintSource == null) {
            return 0xFFFFFFFF;
        }

        return tintSource.colorInWorld(state, world, pos);
    }

    private synchronized void resizeColorArrays(int queriedID) {
        if (queriedID >= this.blockColors.length) {
            int[] newBlockColors = new int[this.blockColors.length * 2];
            int[] newBlockColorsWithDefaultTint = new int[this.blockColors.length * 2];
            System.arraycopy(this.blockColors, 0, newBlockColors, 0, this.blockColors.length);
            System.arraycopy(this.blockColorsWithDefaultTint, 0, newBlockColorsWithDefaultTint, 0, this.blockColorsWithDefaultTint.length);
            Arrays.fill(newBlockColors, this.blockColors.length, newBlockColors.length, 0xFEFF00FF);
            Arrays.fill(newBlockColorsWithDefaultTint, this.blockColorsWithDefaultTint.length, newBlockColorsWithDefaultTint.length, 0xFEFF00FF);
            this.blockColors = newBlockColors;
            this.blockColorsWithDefaultTint = newBlockColorsWithDefaultTint;
        }

    }

    private int getColor(MutableBlockPos blockPos, IBlockState state) {
        try {
            int color = this.getColorForBlockPosBlockStateAndFacing(blockPos, state, EnumFacing.UP);
            if (color == 0x1B000000) {
                color = this.getColorForTerrainSprite(state);
            }

            Block block = state.getBlock();
            if (block == BlockRepository.cobweb) {
                color |= -16777216;
            }

            if (block == BlockRepository.redstone) {
                color = ColorUtils.colorMultiplier(color, this.getBlockTint(state, 0) | 0xFF000000);
            }

            if (biomeBlock(state)) {
                this.applyDefaultBuiltInShading(state, color);
            } else {
                this.checkForBiomeTinting(blockPos, state, color);
            }

            if (BlockRepository.shapedBlocks.contains(block)) {
                color = this.applyShape(block, color);
            }

            if ((color >> 24 & 0xFF) < 27) {
                color |= 0x1B000000;
            }
            return color;
        } catch (Exception var5) {
            VoxelConstants.getLogger().error("failed getting color: " + state.getBlock().getLocalizedName(), var5);
            return 0x1B000000;
        }
    }

    private int getColorForBlockPosBlockStateAndFacing(BlockPos blockPos, IBlockState blockState, EnumFacing facing) {
        int color = 0x1B000000;

        try {
            int blockRenderType = blockState.getBlock().getRenderType();
            BlockModelShapes blockModelSet = VoxelConstants.getMinecraft().getBlockRendererDispatcher().getBlockModelShapes();
            if (blockRenderType == 3) {
                IBakedModel bakedModel = blockModelSet.getModelForState(blockState);

                List<BakedQuad> quads = new ArrayList<>();
                quads.addAll(BakedQuads.get(bakedModel, facing, 42L));
                quads.addAll(BakedQuads.get(bakedModel, null, 42L));
                BlockModel model = new BlockModel(quads, this.failedToLoadX, this.failedToLoadY);
                if (model.numberOfFaces() > 0) {
                    BufferedImage modelImage = model.getImage(this.terrainBuff);
                    if (modelImage != null) {
                        color = this.getColorForCoordinatesAndImage(new float[]{0.0F, 1.0F, 0.0F, 1.0F}, modelImage);
                    } else {
                        VoxelConstants.getLogger().warn(String.format("Block texture for block %s is missing!", Legacy.blockName(blockState.getBlock())));
                    }
                }
            }
        } catch (Exception var11) {
            VoxelConstants.getLogger().error(var11.getMessage(), var11);
        }

        return color;
    }

    private int getColorForTerrainSprite(IBlockState blockState) {
        BlockModelShapes blockModelSet = VoxelConstants.getMinecraft().getBlockRendererDispatcher().getBlockModelShapes();
        TextureAtlasSprite icon = blockModelSet.getTexture(blockState);
        if (icon == blockModelSet.getModelManager().getMissingModel().getParticleTexture()) {
            Block block = blockState.getBlock();
            Material material = blockState.getBlock().getMaterial();
            if (block instanceof BlockLiquid) {
                if (material == Material.water) {
                    icon = VoxelConstants.getMinecraft().getTextureMapBlocks().getAtlasSprite("minecraft:blocks/water_flow");
                } else if (material == Material.lava) {
                    icon = VoxelConstants.getMinecraft().getTextureMapBlocks().getAtlasSprite("minecraft:blocks/lava_flow");
                }
            } else if (material == Material.water) {
                icon = VoxelConstants.getMinecraft().getTextureMapBlocks().getAtlasSprite("minecraft:blocks/water_still");
            } else if (material == Material.lava) {
                icon = VoxelConstants.getMinecraft().getTextureMapBlocks().getAtlasSprite("minecraft:blocks/lava_still");
            }
        }

        return this.getColorForIcon(icon);
    }

    private int getColorForIcon(TextureAtlasSprite icon) {
        int color = 0x1B000000;
        if (icon != null) {
            float left = icon.getMinU();
            float right = icon.getMaxU();
            float top = icon.getMinV();
            float bottom = icon.getMaxV();
            color = this.getColorForCoordinatesAndImage(new float[]{left, right, top, bottom}, this.terrainBuff);
        }

        return color;
    }

    private int getColorForCoordinatesAndImage(float[] uv, BufferedImage imageBuff) {
        int color = 0x1B000000;
        if (uv[0] != this.failedToLoadX || uv[2] != this.failedToLoadY) {
            int left = (int) (uv[0] * imageBuff.getWidth());
            int right = (int) Math.ceil(uv[1] * imageBuff.getWidth());
            int top = (int) (uv[2] * imageBuff.getHeight());
            int bottom = (int) Math.ceil(uv[3] * imageBuff.getHeight());

            try {
                BufferedImage blockTexture = imageBuff.getSubimage(left, top, right - left, bottom - top);
                Image singlePixel = blockTexture.getScaledInstance(1, 1, 4);
                BufferedImage singlePixelBuff = new BufferedImage(1, 1, imageBuff.getType());
                Graphics gfx = singlePixelBuff.createGraphics();
                gfx.drawImage(singlePixel, 0, 0, null);
                gfx.dispose();
                color = singlePixelBuff.getRGB(0, 0);
            } catch (RasterFormatException var12) {
                VoxelConstants.getLogger().warn("error getting color");
                VoxelConstants.getLogger().warn(IntStream.of(left, right, top, bottom).mapToObj(String::valueOf).collect(Collectors.joining(" ")));
            }
        }

        return color;
    }

    private void applyDefaultBuiltInShading(IBlockState blockState, int color) {
        Block block = blockState.getBlock();
        int blockStateID = BlockRepository.getStateId(blockState);
        if (block != BlockRepository.largeFern && block != BlockRepository.tallGrass && block != BlockRepository.reeds) {
            if (blockState.getBlock().getMaterial() == Material.water) {
                this.blockColorsWithDefaultTint[blockStateID] = ColorUtils.colorMultiplier(color, 0xFF3F76E4);
            } else {
                this.blockColorsWithDefaultTint[blockStateID] = ColorUtils.colorMultiplier(color, this.getBlockTint(blockState, 0) | 0xFF000000);
            }
        } else {
            this.blockColorsWithDefaultTint[blockStateID] = ColorUtils.colorMultiplier(color, ColorizerGrass.getGrassColor(0.7, 0.8) | 0xFF000000);
        }

    }

    private void checkForBiomeTinting(MutableBlockPos blockPos, IBlockState blockState, int color) {
        try {
            Block block = blockState.getBlock();
            String blockName = String.valueOf(Legacy.blockName(block));
            boolean modded = !blockName.startsWith("minecraft:");
            if (biomeBlock(blockState) || modded) {
                int tint;
                MutableBlockPos tempBlockPos = new MutableBlockPos(0, 0, 0);
                if (blockPos == this.dummyBlockPos) {
                    tint = this.tintFromFakePlacedBlock(blockState, tempBlockPos, null); // Biome 4?
                } else {
                    WorldClient clientWorld = VoxelConstants.getClientWorld();

                    Chunk chunk = Legacy.loadedChunk(clientWorld, blockPos.getX() >> 4, blockPos.getZ() >> 4);
                    if (chunk != null && !chunk.isEmpty()) {
                        tint = this.getBlockTint(blockState, clientWorld, blockPos, 0) | 0xFF000000;
                    } else {
                        tint = this.tintFromFakePlacedBlock(blockState, tempBlockPos, null); // Biome 4?
                    }
                }

                if (tint != 16777215 && tint != -1 || modded && BlockTintSource.get(blockState, 0) != null) {
                    int blockStateID = BlockRepository.getStateId(blockState);
                    this.biomeTintsAvailable.add(blockStateID);
                    this.blockColorsWithDefaultTint[blockStateID] = ColorUtils.colorMultiplier(color, tint);
                } else {
                    this.blockColorsWithDefaultTint[BlockRepository.getStateId(blockState)] = 0x1B000000;
                }
            }
        } catch (Exception ignored) {
        }

    }

    private int tintFromFakePlacedBlock(IBlockState blockState, MutableBlockPos loopBlockPos, BiomeGenBase biomeID) {
        BlockTintSource tintSource = BlockTintSource.get(blockState, 0);
        WorldClient world = VoxelConstants.getClientWorld();
        if (tintSource == null || biomeID == null || world == null) {
            return this.getBlockTint(blockState, 0) | 0xFF000000;
        }

        IBlockAccess biomeView = new IBlockAccess() {
            @Override
            public TileEntity getTileEntity(BlockPos pos) {
                return null;
            }

            @Override
            public int getCombinedLight(BlockPos pos, int lightValue) {
                return world.getCombinedLight(pos, lightValue);
            }

            @Override
            public IBlockState getBlockState(BlockPos pos) {
                return blockState;
            }

            @Override
            public boolean isAirBlock(BlockPos pos) {
                return blockState.getBlock().isAir(this, pos);
            }

            @Override
            public BiomeGenBase getBiomeGenForCoords(BlockPos pos) {
                return biomeID;
            }

            @Override
            public boolean extendedLevelsInChunkCache() {
                return world.extendedLevelsInChunkCache();
            }

            @Override
            public int getStrongPower(BlockPos pos, EnumFacing direction) {
                return 0;
            }

            @Override
            public WorldType getWorldType() {
                return world.getWorldType();
            }

            @Override
            public boolean isSideSolid(BlockPos pos, EnumFacing side, boolean _default) {
                return blockState.getBlock().isSideSolid(this, pos, side);
            }
        };
        return tintSource.colorInWorld(blockState, biomeView, loopBlockPos) | 0xFF000000;
    }

    public int getBiomeTint(AbstractMapData mapData, WorldClient world, IBlockState blockState, int blockStateID, MutableBlockPos blockPos, MutableBlockPos loopBlockPos, int startX, int startZ) {
        Chunk chunk = Legacy.loadedChunk(world, blockPos.getX() >> 4, blockPos.getZ() >> 4);
        boolean live = chunk != null && !chunk.isEmpty();
        int tint = -2;
        if (VoxelConstants.usesConnectedTextures() || !live && this.biomeTintsAvailable.contains(blockStateID)) {
            try {
                int[][] tints = this.blockTintTables.get(blockStateID);
                if (tints != null) {
                    int r = 0;
                    int g = 0;
                    int b = 0;

                    for (int t = blockPos.getX() - 1; t <= blockPos.getX() + 1; ++t) {
                        for (int s = blockPos.getZ() - 1; s <= blockPos.getZ() + 1; ++s) {
                            BiomeGenBase biome;
                            if (live) {
                                biome = world.getBiomeGenForCoords(loopBlockPos.withXYZ(t, blockPos.getY(), s));
                            } else {
                                int dataX = t - startX;
                                int dataZ = s - startZ;
                                dataX = Math.max(dataX, 0);
                                dataX = Math.min(dataX, mapData.getWidth() - 1);
                                dataZ = Math.max(dataZ, 0);
                                dataZ = Math.min(dataZ, mapData.getHeight() - 1);
                                biome = mapData.getBiome(dataX, dataZ);
                            }

                            if (biome == null) {
                                biome = BiomeGenBase.plains;
                            }
                            int biomeID = biome.biomeID;
                            int biomeTint = tints[biomeID][loopBlockPos.y / 8];
                            r += (biomeTint & 0xFF0000) >> 16;
                            g += (biomeTint & 0xFF00) >> 8;
                            b += biomeTint & 0xFF;
                        }
                    }

                    tint = 0xFF000000 | (r / 9 & 0xFF) << 16 | (g / 9 & 0xFF) << 8 | b / 9 & 0xFF;
                }
            } catch (Exception ignored) {
            }
        }

        if (tint == -2) {
            tint = this.getBuiltInBiomeTint(mapData, world, blockState, blockStateID, blockPos, loopBlockPos, startX, startZ, live);
        }

        return ARGB.toABGR(tint);
    }

    private int getBuiltInBiomeTint(AbstractMapData mapData, WorldClient world, IBlockState blockState, int blockStateID, MutableBlockPos blockPos, MutableBlockPos loopBlockPos, int startX, int startZ, boolean live) {
        int tint = -1;
        Block block = blockState.getBlock();
        if (biomeBlock(blockState) || this.biomeTintsAvailable.contains(blockStateID)) {
            if (live) {
                try {
                    DebugRenderState.blockX = blockPos.x;
                    DebugRenderState.blockY = blockPos.y;
                    DebugRenderState.blockZ = blockPos.z;
                    tint = this.getBlockTint(blockState, world, blockPos, 0) | 0xFF000000;
                } catch (Exception ignored) {
                }
            }

            if (tint == -1) {
                tint = this.getBuiltInBiomeTintFromUnloadedChunk(mapData, world, blockState, blockStateID, blockPos, loopBlockPos, startX, startZ) | 0xFF000000;
            }
        }

        return tint;
    }

    private int getBuiltInBiomeTintFromUnloadedChunk(AbstractMapData mapData, WorldClient world, IBlockState blockState, int blockStateID, MutableBlockPos blockPos, MutableBlockPos loopBlockPos, int startX, int startZ) {
        int tint = -1;
        Block block = blockState.getBlock();
        ColorResolver colorResolver = null;
        if (blockState.getBlock().getMaterial() == Material.water) {
            colorResolver = this.waterColorResolver;
        } else if (leaves(blockState, BlockPlanks.EnumType.SPRUCE)) {
            colorResolver = this.spruceColorResolver;
        } else if (leaves(blockState, BlockPlanks.EnumType.BIRCH)) {
            colorResolver = this.birchColorResolver;
        } else {
            boolean isFoliage = block == BlockRepository.oakLeaves || block == BlockRepository.jungleLeaves || block == BlockRepository.acaciaLeaves || block == BlockRepository.darkOakLeaves || block == BlockRepository.vine;
            if (isFoliage) {
                colorResolver = this.foliageColorResolver;
            } else if (block == BlockRepository.redstone) {
                colorResolver = this.redstoneColorResolver;
            } else if (biomeBlock(blockState)) {
                colorResolver = this.grassColorResolver;
            }
        }

        if (colorResolver != null) {
            int r = 0;
            int g = 0;
            int b = 0;

            for (int t = blockPos.getX() - 1; t <= blockPos.getX() + 1; ++t) {
                for (int s = blockPos.getZ() - 1; s <= blockPos.getZ() + 1; ++s) {
                    int dataX = blockPos.getX() - startX;
                    int dataZ = blockPos.getZ() - startZ;
                    dataX = Math.max(dataX, 0);
                    dataX = Math.min(dataX, mapData.getWidth() - 1);
                    dataZ = Math.max(dataZ, 0);
                    dataZ = Math.min(dataZ, mapData.getHeight() - 1);

                    BiomeGenBase biome = mapData.getBiome(dataX, dataZ);
                    if (biome == null) {
                        MessageUtils.printDebug("Null biome ID! " + " at " + t + "," + s);
                        MessageUtils.printDebug("block: " + mapData.getBlockstate(dataX, dataZ) + ", height: " + mapData.getHeight(dataX, dataZ));
                        MessageUtils.printDebug("Mapdata: " + mapData);
                    }

                    int biomeTint = biome == null ? 0 : colorResolver.getColorAtPos(blockState, biome, loopBlockPos.withXYZ(t, blockPos.getY(), s));
                    r += (biomeTint & 0xFF0000) >> 16;
                    g += (biomeTint & 0xFF00) >> 8;
                    b += biomeTint & 0xFF;
                }
            }

            tint = (r / 9 & 0xFF) << 16 | (g / 9 & 0xFF) << 8 | b / 9 & 0xFF;
        } else if (this.biomeTintsAvailable.contains(blockStateID)) {
            tint = this.getCustomBlockBiomeTintFromUnloadedChunk(mapData, world, blockState, blockPos, startX, startZ);
        }

        return tint;
    }

    private int getCustomBlockBiomeTintFromUnloadedChunk(AbstractMapData mapData, WorldClient world, IBlockState blockState, MutableBlockPos blockPos, int startX, int startZ) {
        int tint;

        try {
            int dataX = blockPos.getX() - startX;
            int dataZ = blockPos.getZ() - startZ;
            dataX = Math.max(dataX, 0);
            dataX = Math.min(dataX, mapData.getWidth() - 1);
            dataZ = Math.max(dataZ, 0);
            dataZ = Math.min(dataZ, mapData.getHeight() - 1);
            BiomeGenBase biome = mapData.getBiome(dataX, dataZ);
            tint = this.tintFromFakePlacedBlock(blockState, blockPos, biome);
        } catch (Exception var12) {
            tint = -1;
        }

        return tint;
    }

    private int applyShape(Block block, int color) {
        int alpha = color >> 24 & 0xFF;
        int red = color >> 16 & 0xFF;
        int green = color >> 8 & 0xFF;
        int blue = color & 0xFF;
        if (block instanceof BlockSign) {
            alpha = 31;
        } else if (block instanceof BlockDoor) {
            alpha = 47;
        } else if (block == BlockRepository.ladder || block == BlockRepository.vine) {
            alpha = 15;
        }

        return (alpha & 0xFF) << 24 | (red & 0xFF) << 16 | (green & 0xFF) << 8 | blue & 0xFF;
    }

    private void processCTM() {
        this.renderPassThreeBlendMode = "alpha";
        Properties properties = new Properties();
        ResourceLocation propertiesFile = new ResourceLocation("optifine/renderpass.properties");

        try {
            Optional<Resource> resource = Resource.get(VoxelConstants.getMinecraft().getResourceManager(), propertiesFile);
            if (resource.isPresent()) {
                InputStream input = resource.get().open();
                properties.load(input);
                input.close();
                this.renderPassThreeBlendMode = properties.getProperty("blend.3", "alpha");
            }
        } catch (IOException var9) {
            this.renderPassThreeBlendMode = "alpha";
        }

        String namespace = "minecraft";

        for (ResourceLocation s : this.findResources(namespace, "/optifine/ctm", ".properties", true, false, true)) {
            try {
                this.loadCTM(s);
            } catch (IllegalArgumentException ignored) {
            }
        }

        for (int t = 0; t < this.blockColors.length; ++t) {
            if (this.blockColors[t] != 0x1B000000 && this.blockColors[t] != 0xFEFF00FF) {
                if ((this.blockColors[t] >> 24 & 0xFF) < 27) {
                    this.blockColors[t] |= 0x1B000000;
                }

                this.checkForBiomeTinting(this.dummyBlockPos, BlockRepository.getStateById(t), this.blockColors[t]);
            }
        }

    }

    private void loadCTM(ResourceLocation propertiesFile) {
        if (propertiesFile != null) {
            BlockModelShapes blockModelSet = VoxelConstants.getMinecraft().getBlockRendererDispatcher().getBlockModelShapes();
            Properties properties = new Properties();

            try {
                InputStream input = Resource.get(VoxelConstants.getMinecraft().getResourceManager(), propertiesFile).get().open();
                if (input != null) {
                    properties.load(input);
                    input.close();
                }
            } catch (IOException var39) {
                return;
            }

            String filePath = propertiesFile.getResourcePath();
            String method = properties.getProperty("method", "").trim().toLowerCase();
            String faces = properties.getProperty("faces", "").trim().toLowerCase();
            String matchBlocks = properties.getProperty("matchBlocks", "").trim().toLowerCase();
            String matchTiles = properties.getProperty("matchTiles", "").trim().toLowerCase();
            String metadata = properties.getProperty("metadata", "").trim().toLowerCase();
            String tiles = properties.getProperty("tiles", "").trim();
            String biomes = properties.getProperty("biomes", "").trim().toLowerCase();
            String renderPass = properties.getProperty("renderPass", "").trim().toLowerCase();
            metadata = metadata.replaceAll("\\s+", ",");
            Set<IBlockState> blockStates = new HashSet<>(this.parseBlocksList(matchBlocks, metadata));
            String directory = filePath.substring(0, filePath.lastIndexOf("/") + 1);
            String[] tilesParsed = this.parseStringList(tiles);
            String tilePath = directory + "0";
            if (tilesParsed.length > 0) {
                tilePath = tilesParsed[0].trim();
            }

            if (tilePath.startsWith("~")) {
                tilePath = tilePath.replace("~", "optifine");
            } else if (!tilePath.contains("/")) {
                tilePath = directory + tilePath;
            }

            if (!tilePath.toLowerCase().endsWith(".png")) {
                tilePath = tilePath + ".png";
            }

            String[] biomesArray = biomes.split(" ");
            if (blockStates.isEmpty()) {
                Block block;
                Pattern pattern = Pattern.compile(".*/block_(.+).properties");
                Matcher matcher = pattern.matcher(filePath);
                if (matcher.find()) {
                    block = this.getBlockFromName(matcher.group(1));
                    if (block != null) {
                        Set<IBlockState> matching = this.parseBlockMetadata(block, metadata);
                        if (matching.isEmpty()) {
                            matching.addAll(block.getBlockState().getValidStates());
                        }

                        blockStates.addAll(matching);
                    }
                } else {
                    if (matchTiles.isEmpty()) {
                        matchTiles = filePath.substring(filePath.lastIndexOf('/') + 1, filePath.lastIndexOf(".properties"));
                    }

                    if (!matchTiles.contains(":")) {
                        matchTiles = "minecraft:blocks/" + matchTiles;
                    }

                    ResourceLocation matchID = new ResourceLocation(matchTiles);
                    TextureAtlasSprite compareIcon = VoxelConstants.getMinecraft().getTextureMapBlocks().getAtlasSprite(matchID.toString());
                    if (compareIcon != VoxelConstants.getMinecraft().getTextureMapBlocks().getMissingSprite()) {
                        ArrayList<IBlockState> tmpList = new ArrayList<>();

                        for (Block testBlock : Block.blockRegistry) {

                            for (IBlockState blockState : testBlock.getBlockState().getValidStates()) {
                                try {
                                    IBakedModel bakedModel = blockModelSet.getModelForState(blockState);

                                    List<BakedQuad> quads = new ArrayList<>();
                                    quads.addAll(BakedQuads.get(bakedModel, EnumFacing.UP, 42L));
                                    quads.addAll(BakedQuads.get(bakedModel, null, 42L));
                                    BlockModel model = new BlockModel(quads, this.failedToLoadX, this.failedToLoadY);
                                    if (model.numberOfFaces() > 0) {
                                        ArrayList<BlockModel.BlockFace> blockFaces = model.getFaces();

                                        for (int i = 0; i < blockFaces.size(); ++i) {
                                            BlockModel.BlockFace face = model.getFaces().get(i);
                                            float minU = face.getMinU();
                                            float maxU = face.getMaxU();
                                            float minV = face.getMinV();
                                            float maxV = face.getMaxV();
                                            if (this.similarEnough(minU, maxU, minV, maxV, compareIcon.getMinU(), compareIcon.getMaxU(), compareIcon.getMinV(), compareIcon.getMaxV())) {
                                                tmpList.add(blockState);
                                            }
                                        }
                                    }
                                } catch (Exception ignored) {
                                }
                            }
                        }

                        blockStates.addAll(tmpList);
                    }
                }
            }

            if (!blockStates.isEmpty()) {
                if (!method.equals("horizontal") && !method.startsWith("overlay") && (method.equals("sandstone") || method.equals("top") || faces.contains("top") || faces.contains("all") || faces.isEmpty())) {
                    try {
                        ResourceLocation pngResource = new ResourceLocation(propertiesFile.getResourceDomain(), tilePath);
                        Optional<Resource> pngResourceOptional = Resource.get(VoxelConstants.getMinecraft().getResourceManager(), pngResource);
                        if (!pngResourceOptional.isPresent()) {
                            VoxelConstants.getLogger().error("error getting CTM block from " + propertiesFile.getResourcePath() + ": missing " + tilePath);
                            return;
                        }
                        InputStream is = pngResourceOptional.get().open();
                        Image top = ImageIO.read(is);
                        is.close();
                        top = top.getScaledInstance(1, 1, 4);
                        BufferedImage topBuff = new BufferedImage(top.getWidth(null), top.getHeight(null), 6);
                        Graphics gfx = topBuff.createGraphics();
                        gfx.drawImage(top, 0, 0, null);
                        gfx.dispose();
                        int topRGB = topBuff.getRGB(0, 0);
                        if ((topRGB >> 24 & 0xFF) == 0) {
                            return;
                        }

                        for (IBlockState blockState : blockStates) {
                            topRGB = topBuff.getRGB(0, 0);
                            if (blockState.getBlock() == BlockRepository.cobweb) {
                                topRGB |= 0xFF000000;
                            }

                            if (renderPass.equals("3")) {
                                topRGB = this.processRenderPassThree(topRGB);
                                int blockStateID = BlockRepository.getStateId(blockState);
                                int baseRGB = this.blockColors[blockStateID];
                                if (baseRGB != 0x1B000000 && baseRGB != 0xFEFF00FF) {
                                    topRGB = ColorUtils.colorMultiplier(baseRGB, topRGB);
                                }
                            }

                            if (BlockRepository.shapedBlocks.contains(blockState.getBlock())) {
                                topRGB = this.applyShape(blockState.getBlock(), topRGB);
                            }

                            int blockStateID = BlockRepository.getStateId(blockState);
                            if (!biomes.isEmpty()) {
                                this.biomeTextureAvailable.add(blockStateID);

                                for (String s : biomesArray) {
                                    int biomeInt = this.parseBiomeName(s);
                                    if (biomeInt != -1) {
                                        this.blockBiomeSpecificColors.put(blockStateID + " " + biomeInt, topRGB);
                                    }
                                }
                            } else {
                                this.blockColors[blockStateID] = topRGB;
                            }
                        }
                    } catch (IOException var40) {
                        VoxelConstants.getLogger().error("error getting CTM block from " + propertiesFile.getResourcePath() + ": " + filePath + " " + Legacy.blockName(blockStates.iterator().next().getBlock()) + " " + tilePath, var40);
                    }
                }

            }
        }
    }

    private boolean similarEnough(float a, float b, float c, float d, float one, float two, float three, float four) {
        boolean similar = Math.abs(a - one) < 1.0E-4;
        similar = similar && Math.abs(b - two) < 1.0E-4;
        similar = similar && Math.abs(c - three) < 1.0E-4;
        return similar && Math.abs(d - four) < 1.0E-4;
    }

    private int processRenderPassThree(int rgb) {
        if (this.renderPassThreeBlendMode.equals("color") || this.renderPassThreeBlendMode.equals("overlay")) {
            int red = rgb >> 16 & 0xFF;
            int green = rgb >> 8 & 0xFF;
            int blue = rgb & 0xFF;
            float colorAverage = (red + blue + green) / 3.0F;
            float lighteningFactor = (colorAverage - 127.5F) * 2.0F;
            red += (int) (red * (lighteningFactor / 255.0F));
            blue += (int) (red * (lighteningFactor / 255.0F));
            green += (int) (red * (lighteningFactor / 255.0F));
            int newAlpha = (int) Math.abs(lighteningFactor);
            rgb = newAlpha << 24 | (red & 0xFF) << 16 | (green & 0xFF) << 8 | blue & 0xFF;
        }

        return rgb;
    }

    private String[] parseStringList(String list) {
        ArrayList<String> tmpList = new ArrayList<>();

        for (String token : list.split("\\s+")) {
            token = token.trim();

            try {
                if (token.matches("^\\d+$")) {
                    tmpList.add(String.valueOf(Integer.parseInt(token)));
                } else if (token.matches("^\\d+-\\d+$")) {
                    String[] t = token.split("-");
                    int min = Integer.parseInt(t[0]);
                    int max = Integer.parseInt(t[1]);

                    for (int i = min; i <= max; ++i) {
                        tmpList.add(String.valueOf(i));
                    }
                } else if (!token.isEmpty()) {
                    tmpList.add(token);
                }
            } catch (NumberFormatException ignored) {
            }
        }

        return tmpList.toArray(new String[0]);
    }

    private Set<IBlockState> parseBlocksList(String blocks, String metadataLine) {
        Set<IBlockState> blockStates = new HashSet<>();

        for (String blockString : blocks.split("\\s+")) {
            StringBuilder metadata = new StringBuilder(metadataLine);
            blockString = blockString.trim();
            String[] blockComponents = blockString.split(":");
            int tokensUsed = 0;
            Block block;
            block = this.getBlockFromName(blockComponents[0]);
            if (block != null) {
                tokensUsed = 1;
            } else if (blockComponents.length > 1) {
                block = this.getBlockFromName(blockComponents[0] + ":" + blockComponents[1]);
                if (block != null) {
                    tokensUsed = 2;
                }
            }

            if (block != null) {
                if (blockComponents.length > tokensUsed) {
                    metadata = new StringBuilder(blockComponents[tokensUsed]);

                    for (int t = tokensUsed + 1; t < blockComponents.length; ++t) {
                        metadata.append(":").append(blockComponents[t]);
                    }
                }

                blockStates.addAll(this.parseBlockMetadata(block, metadata.toString()));
            }
        }

        return blockStates;
    }

    private Set<IBlockState> parseBlockMetadata(Block block, String metadataList) {
        Set<IBlockState> blockStates = new HashSet<>();
        if (metadataList.isEmpty()) {
            blockStates.addAll(block.getBlockState().getValidStates());
        } else {
            Set<String> valuePairs = Arrays.stream(metadataList.split(":")).map(String::trim).filter(metadata -> metadata.contains("=")).collect(Collectors.toSet());

            if (!valuePairs.isEmpty()) {

                for (IBlockState blockState : block.getBlockState().getValidStates()) {
                    boolean matches = true;

                    for (String pair : valuePairs) {
                        String[] propertyAndValues = pair.split("\\s*=\\s*", 5);
                        if (propertyAndValues.length == 2) {
                            IProperty<?> property = findProperty(block, propertyAndValues[0]);
                            if (property != null) {
                                boolean valueIncluded = false;
                                String[] values = propertyAndValues[1].split(",");

                                for (String value : values) {
                                    if (property.getValueClass() == Integer.class && value.matches("^\\d+-\\d+$")) {
                                        String[] range = value.split("-");
                                        int min = Integer.parseInt(range[0]);
                                        int max = Integer.parseInt(range[1]);
                                        int intValue = (Integer) blockState.getValue(property);
                                        if (intValue >= min && intValue <= max) {
                                            valueIncluded = true;
                                        }
                                    } else if (!blockState.getValue(property).equals(parsePropertyValue(property, value))) {
                                        valueIncluded = true;
                                    }
                                }

                                matches = matches && valueIncluded;
                            }
                        }
                    }

                    if (matches) {
                        blockStates.add(blockState);
                    }
                }
            }
        }

        return blockStates;
    }

    private static IProperty<?> findProperty(Block block, String name) {
        for (IProperty<?> property : block.getBlockState().getProperties()) {
            if (property.getName().equals(name)) {
                return property;
            }
        }
        return null;
    }

    @SuppressWarnings({"rawtypes", "unchecked"})
    private static Object parsePropertyValue(IProperty property, String value) {
        for (Object allowed : property.getAllowedValues()) {
            if (property.getName((Comparable) allowed).equals(value)) {
                return allowed;
            }
        }
        return null;
    }

    private int parseBiomeName(String name) {
        String path = name.substring(name.indexOf(':') + 1).replace("_", "");
        for (BiomeGenBase biome : Legacy.biomes()) {
            if (biome.biomeName != null && biome.biomeName.replace(" ", "").equalsIgnoreCase(path)) {
                return biome.biomeID;
            }
        }
        return -1;
    }

    private List<ResourceLocation> findResources(String namespace, String startingPath, String suffixMaybeNull, boolean recursive, boolean directories, boolean sortByFilename) {
        if (startingPath == null) {
            startingPath = "";
        }

        if (!startingPath.isEmpty() && startingPath.charAt(0) == '/') {
            startingPath = startingPath.substring(1);
        }

        String suffix = suffixMaybeNull == null ? "" : suffixMaybeNull;
        ArrayList<ResourceLocation> resources;

        Collection<ResourceLocation> resourceMap = this.listResources(namespace, startingPath, suffix);
        resources = resourceMap.stream().filter(candidate -> candidate.getResourceDomain().equals(namespace)).collect(Collectors.toCollection(ArrayList::new));

        if (sortByFilename) {
            resources.sort((o1, o2) -> {
                String f1 = o1.getResourcePath().replaceAll(".*/", "").replaceFirst("\\.properties", "");
                String f2 = o2.getResourcePath().replaceAll(".*/", "").replaceFirst("\\.properties", "");
                int result = f1.compareTo(f2);
                return result != 0 ? result : o1.getResourcePath().compareTo(o2.getResourcePath());
            });
        } else {
            resources.sort(Comparator.comparing(ResourceLocation::getResourcePath));
        }

        return resources;
    }

    private void processColorProperties() {
        Properties properties = new Properties();

        try {
            Optional<Resource> resource = Resource.get(VoxelConstants.getMinecraft().getResourceManager(), new ResourceLocation("optifine/color.properties"));
            if (resource.isPresent()) {
                InputStream input = resource.get().open();
                properties.load(input);
                input.close();
            }
        } catch (IOException exception) {
            VoxelConstants.getLogger().error(exception);
        }

        IBlockState blockState = BlockRepository.lilypad.getDefaultState();
        int blockStateID = BlockRepository.getStateId(blockState);
        int lilyRGB = this.getBlockColor(blockStateID);
        int lilypadMultiplier = 2129968;
        String lilypadMultiplierString = properties.getProperty("lilypad");
        if (lilypadMultiplierString != null) {
            lilypadMultiplier = Integer.parseInt(lilypadMultiplierString, 16);
        }

        for (UnmodifiableIterator<IBlockState> defaultFormat = BlockRepository.lilypad.getBlockState().getValidStates().iterator(); defaultFormat.hasNext(); this.blockColorsWithDefaultTint[blockStateID] = this.blockColors[blockStateID]) {
            IBlockState padBlockState = defaultFormat.next();
            blockStateID = BlockRepository.getStateId(padBlockState);
            this.blockColors[blockStateID] = ColorUtils.colorMultiplier(lilyRGB, lilypadMultiplier | 0xFF000000);
        }

        String defaultFormat = properties.getProperty("palette.format");
        boolean globalGrid = defaultFormat != null && defaultFormat.equalsIgnoreCase("grid");
        Enumeration<?> e = properties.propertyNames();

        while (e.hasMoreElements()) {
            String key = (String) e.nextElement();
            if (key.startsWith("palette.block")) {
                String filename = key.substring("palette.block.".length());
                filename = filename.replace("~", "optifine");
                this.processColorPropertyHelper(new ResourceLocation(filename), properties.getProperty(key), globalGrid);
            }
        }

        for (ResourceLocation resource : this.findResources("minecraft", "/optifine/colormap/blocks", ".properties", true, false, true)) {
            Properties colorProperties = new Properties();

            try {
                InputStream input = Resource.get(VoxelConstants.getMinecraft().getResourceManager(), resource).get().open();
                if (input != null) {
                    colorProperties.load(input);
                    input.close();
                }
            } catch (IOException var21) {
                break;
            }

            String names = colorProperties.getProperty("blocks");
            if (names == null) {
                String name = resource.getResourcePath();
                name = name.substring(name.lastIndexOf('/') + 1, name.lastIndexOf(".properties"));
                names = name;
            }

            String source = colorProperties.getProperty("source");
            ResourceLocation resourcePNG;
            if (source != null) {
                resourcePNG = new ResourceLocation(resource.getResourceDomain(), source);

                Resource.get(VoxelConstants.getMinecraft().getResourceManager(), resourcePNG);
            } else {
                resourcePNG = new ResourceLocation(resource.getResourceDomain(), resource.getResourcePath().replace(".properties", ".png"));
            }

            String format = colorProperties.getProperty("format");
            boolean grid;
            if (format != null) {
                grid = format.equalsIgnoreCase("grid");
            } else {
                grid = globalGrid;
            }

            String yOffsetString = colorProperties.getProperty("yOffset");
            int yOffset = 0;
            if (yOffsetString != null) {
                yOffset = Integer.parseInt(yOffsetString);
            }

            this.processColorProperty(resourcePNG, names, grid, yOffset);
        }

        this.processColorPropertyHelper(new ResourceLocation("optifine/colormap/water.png"), "water", globalGrid);
        this.processColorPropertyHelper(new ResourceLocation("optifine/colormap/watercolorx.png"), "water", globalGrid);
        this.processColorPropertyHelper(new ResourceLocation("optifine/colormap/swampgrass.png"), "grass tallgrass double_plant", globalGrid);
        this.processColorPropertyHelper(new ResourceLocation("optifine/colormap/swampgrasscolor.png"), "grass tallgrass double_plant", globalGrid);
        this.processColorPropertyHelper(new ResourceLocation("optifine/colormap/swampfoliage.png"), "leaves leaves2 vine", globalGrid);
        this.processColorPropertyHelper(new ResourceLocation("optifine/colormap/swampfoliagecolor.png"), "leaves leaves2 vine", globalGrid);
        this.processColorPropertyHelper(new ResourceLocation("optifine/colormap/pine.png"), "leaves:variant=spruce", globalGrid);
        this.processColorPropertyHelper(new ResourceLocation("optifine/colormap/pinecolor.png"), "leaves:variant=spruce", globalGrid);
        this.processColorPropertyHelper(new ResourceLocation("optifine/colormap/birch.png"), "leaves:variant=birch", globalGrid);
        this.processColorPropertyHelper(new ResourceLocation("optifine/colormap/birchcolor.png"), "leaves:variant=birch", globalGrid);
    }

    private void processColorPropertyHelper(ResourceLocation resource, String list, boolean grid) {
        ResourceLocation resourceProperties = new ResourceLocation(resource.getResourceDomain(), resource.getResourcePath().replace(".png", ".properties"));
        Properties colorProperties = new Properties();
        int yOffset = 0;

        try {
            Optional<Resource> resourceOptional = Resource.get(VoxelConstants.getMinecraft().getResourceManager(), resourceProperties);
            if (resourceOptional.isPresent()) {
                InputStream input = resourceOptional.get().open();
                colorProperties.load(input);
                input.close();
            }

            String format = colorProperties.getProperty("format");
            if (format != null) {
                grid = format.equalsIgnoreCase("grid");
            }

            String yOffsetString = colorProperties.getProperty("yOffset");
            if (yOffsetString != null) {
                yOffset = Integer.parseInt(yOffsetString);
            }
        } catch (IOException ignored) {
        }

        this.processColorProperty(resource, list, grid, yOffset);
    }

    private void processColorProperty(ResourceLocation resource, String list, boolean grid, int yOffset) {
        int[][] tints = new int[this.sizeOfBiomeArray][32];

        for (int[] row : tints) {
            Arrays.fill(row, -1);
        }

        boolean swamp = resource.getResourcePath().contains("/swamp");
        Image tintColors;

        try {
            Optional<Resource> resourceOptional = Resource.get(VoxelConstants.getMinecraft().getResourceManager(), resource);
            if (!resourceOptional.isPresent()) {
                return;
            }
            InputStream is = resourceOptional.get().open();
            tintColors = ImageIO.read(is);
            is.close();
        } catch (IOException var21) {
            return;
        }

        BufferedImage tintColorsBuff = new BufferedImage(tintColors.getWidth(null), tintColors.getHeight(null), 1);
        Graphics gfx = tintColorsBuff.createGraphics();
        gfx.drawImage(tintColors, 0, 0, null);
        gfx.dispose();
        int numBiomesToCheck = grid ? Math.min(tintColorsBuff.getWidth(), this.sizeOfBiomeArray) : this.sizeOfBiomeArray;

        for (int t = 0; t < numBiomesToCheck; ++t) {
            BiomeGenBase biome = BiomeGenBase.getBiome(t);
            if (biome != null) {
                int tintMult;
                int heightMultiplier = tintColorsBuff.getHeight() / 32;

                for (int s = 0; s < 32; ++s) {
                    if (grid) {
                        tintMult = tintColorsBuff.getRGB(t, Math.max(0, s * heightMultiplier - yOffset)) & 16777215;
                    } else {
                        double var1 = MathHelper.clamp_float(biome.temperature, 0.0F, 1.0F);
                        double var2 = MathHelper.clamp_float(biome.getFloatRainfall(), 0.0F, 1.0F);

                        var2 *= var1;
                        var1 = 1.0 - var1;
                        var2 = 1.0 - var2;
                        tintMult = tintColorsBuff.getRGB((int) ((tintColorsBuff.getWidth() - 1) * var1), (int) ((tintColorsBuff.getHeight() - 1) * var2)) & 16777215;
                    }

                    if (tintMult != 0 && !swamp) {
                        tints[t][s] = tintMult;
                    }
                }
            }
        }

        Set<IBlockState> blockStates = new HashSet<>(this.parseBlocksList(list, ""));

        for (IBlockState blockState : blockStates) {
            int blockStateID = BlockRepository.getStateId(blockState);
            int[][] previousTints = this.blockTintTables.get(blockStateID);
            if (swamp && previousTints == null) {
                ResourceLocation defaultResource;
                if (resource.getResourcePath().contains("grass")) {
                    defaultResource = new ResourceLocation("textures/colormap/grass.png");
                } else {
                    defaultResource = new ResourceLocation("textures/colormap/foliage.png");
                }

                String stateString = blockState.toString().toLowerCase();
                stateString = stateString.replaceAll("^block", "");
                stateString = stateString.replace("{", "");
                stateString = stateString.replace("}", "");
                stateString = stateString.replace("[", ":");
                stateString = stateString.replace("]", "");
                stateString = stateString.replace(",", ":");
                this.processColorProperty(defaultResource, stateString, false, 0);
                previousTints = this.blockTintTables.get(blockStateID);
            }

            if (previousTints != null) {
                for (int t = 0; t < this.sizeOfBiomeArray; ++t) {
                    for (int s = 0; s < 32; ++s) {
                        if (tints[t][s] == -1) {
                            tints[t][s] = previousTints[t][s];
                        }
                    }
                }
            }

            this.blockColorsWithDefaultTint[blockStateID] = ColorUtils.colorMultiplier(this.getBlockColor(blockStateID), tints[4][8] | 0xFF000000);
            this.blockTintTables.put(blockStateID, tints);
            this.biomeTintsAvailable.add(blockStateID);
        }

    }

    private Block getBlockFromName(String name) {
        try {
            ResourceLocation identifier = new ResourceLocation(name);
            return Block.blockRegistry.containsKey(identifier) ? Block.blockRegistry.getObject(identifier) : null;
        } catch (RuntimeException var3) {
            return null;
        }
    }

    private static boolean biomeBlock(IBlockState state) {
        Block block = state.getBlock();
        if (block == Blocks.double_plant) {
            BlockDoublePlant.EnumPlantType type = state.getValue(BlockDoublePlant.VARIANT);
            return type == BlockDoublePlant.EnumPlantType.GRASS || type == BlockDoublePlant.EnumPlantType.FERN;
        }
        return BlockRepository.biomeBlocks.contains(block);
    }

    private static boolean leaves(IBlockState state, BlockPlanks.EnumType type) {
        return state.getBlock() == Blocks.leaves && state.getValue(BlockOldLeaf.VARIANT) == type;
    }

    private List<ResourceLocation> listResources(String namespace, String startingPath, String suffix) {
        List<ResourceLocation> found = new ArrayList<>();
        String prefix = "assets/" + namespace + "/" + startingPath;
        ResourcePackRepository repository = VoxelConstants.getMinecraft().getResourcePackRepository();
        for (ResourcePackRepository.Entry entry : repository.getRepositoryEntries()) {
            File file = new File(repository.getDirResourcepacks(), entry.getResourcePackName());
            if (file.isDirectory()) {
                File start = new File(file, prefix);
                if (start.isDirectory()) {
                    this.listFolder(file.toPath(), start, namespace, suffix, found);
                }
            } else if (file.isFile()) {
                try (ZipFile zip = new ZipFile(file)) {
                    Enumeration<? extends ZipEntry> entries = zip.entries();
                    while (entries.hasMoreElements()) {
                        String name = entries.nextElement().getName();
                        if (name.startsWith(prefix) && name.endsWith(suffix)) {
                            found.add(new ResourceLocation(namespace, name.substring(("assets/" + namespace + "/").length())));
                        }
                    }
                } catch (IOException ignored) {
                }
            }
        }
        return found;
    }

    private void listFolder(java.nio.file.Path root, File dir, String namespace, String suffix, List<ResourceLocation> found) {
        File[] files = dir.listFiles();
        if (files == null) {
            return;
        }
        for (File child : files) {
            if (child.isDirectory()) {
                this.listFolder(root, child, namespace, suffix, found);
            } else if (child.getName().endsWith(suffix)) {
                String relative = root.relativize(child.toPath()).toString().replace(File.separatorChar, '/');
                found.add(new ResourceLocation(namespace, relative.substring(("assets/" + namespace + "/").length())));
            }
        }
    }

    @FunctionalInterface
    private interface ColorResolver {
        int getColorAtPos(IBlockState state, BiomeGenBase biome, BlockPos pos);
    }
}
