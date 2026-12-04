package com.mamiyaotaru.voxelmap.util;

import it.unimi.dsi.fastutil.objects.ReferenceArrayList;
import java.util.Arrays;
import java.util.HashSet;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.locks.ReadWriteLock;
import java.util.concurrent.locks.ReentrantReadWriteLock;
import net.minecraft.block.Block;
import net.minecraft.block.BlockDoor;
import net.minecraft.block.BlockPistonMoving;
import net.minecraft.block.BlockSign;
import net.minecraft.block.state.IBlockState;
import net.minecraft.init.Blocks;

public class BlockRepository {
    public static Block air = Blocks.AIR;
    public static Block voidAir;
    public static Block caveAir;
    public static int airID;
    public static int voidAirID;
    public static int caveAirID;
    public static BlockPistonMoving pistonTechBlock;
    public static Block water;
    public static Block lava;
    public static Block ice;
    public static Block grassBlock;
    public static Block oakLeaves;
    public static Block spruceLeaves;
    public static Block birchLeaves;
    public static Block jungleLeaves;
    public static Block acaciaLeaves;
    public static Block darkOakLeaves;
    public static Block grass;
    public static Block fern;
    public static Block tallGrass;
    public static Block largeFern;
    public static Block reeds;
    public static Block vine;
    public static Block lilypad;
    public static Block tallFlower;
    public static Block cobweb;
    public static Block stickyPiston;
    public static Block piston;
    public static Block redstone;
    public static Block ladder;
    public static Block barrier;
    public static Block chorusPlant;
    public static Block chorusFlower;
    public static HashSet<Block> biomeBlocks;
    public static Block[] biomeBlocksArray;
    public static HashSet<Block> shapedBlocks;
    public static Block[] shapedBlocksArray;
    private static final ConcurrentHashMap<IBlockState, Integer> stateToInt = new ConcurrentHashMap<>(1024);
    private static final ReferenceArrayList<IBlockState> blockStates = new ReferenceArrayList<>(16384);
    private static int count = 1;
    private static final ReadWriteLock incrementLock = new ReentrantReadWriteLock();

    public static void getBlocks() {
        air = Blocks.AIR;
        airID = getStateId(air.getDefaultState());
        voidAir = Blocks.AIR;
        voidAirID = airID;
        caveAir = Blocks.AIR;
        caveAirID = airID;
        pistonTechBlock = Blocks.PISTON_EXTENSION;
        water = Blocks.WATER;
        lava = Blocks.LAVA;
        ice = Blocks.ICE;
        grassBlock = Blocks.GRASS;
        oakLeaves = Blocks.LEAVES;
        spruceLeaves = Blocks.LEAVES;
        birchLeaves = Blocks.LEAVES;
        jungleLeaves = Blocks.LEAVES;
        acaciaLeaves = Blocks.LEAVES2;
        darkOakLeaves = Blocks.LEAVES2;
        grass = Blocks.TALLGRASS;
        fern = Blocks.TALLGRASS;
        tallGrass = Blocks.DOUBLE_PLANT;
        largeFern = Blocks.DOUBLE_PLANT;
        reeds = Blocks.REEDS;
        vine = Blocks.VINE;
        lilypad = Blocks.WATERLILY;
        cobweb = Blocks.WEB;
        stickyPiston = Blocks.STICKY_PISTON;
        piston = Blocks.PISTON;
        redstone = Blocks.REDSTONE_WIRE;
        ladder = Blocks.LADDER;
        barrier = Blocks.BARRIER;
        chorusPlant = Blocks.CHORUS_PLANT;
        chorusFlower = Blocks.CHORUS_FLOWER;
        biomeBlocksArray = new Block[]{grassBlock, oakLeaves, spruceLeaves, birchLeaves, jungleLeaves, acaciaLeaves, darkOakLeaves, grass, fern, tallGrass, largeFern, reeds, vine, lilypad, tallFlower, water};
        biomeBlocks = new HashSet<>(Arrays.asList(biomeBlocksArray));
        shapedBlocksArray = new Block[]{ladder, vine};
        shapedBlocks = new HashSet<>(Arrays.asList(shapedBlocksArray));

        for (Block block : Block.REGISTRY) {
            if (block instanceof BlockDoor || block instanceof BlockSign) {
                shapedBlocks.add(block);
            }
        }

    }

    public static int getStateId(IBlockState blockState) {
        Integer id = stateToInt.get(blockState);
        if (id == null) {
            synchronized (incrementLock) {
                id = stateToInt.get(blockState);
                if (id == null) {
                    id = count;
                    blockStates.add(blockState);
                    stateToInt.put(blockState, id);
                    ++count;
                }
            }
        }

        return id;
    }

    public static IBlockState getStateById(int id) {
        return blockStates.get(id);
    }

    static {
        IBlockState airBlockState = Blocks.AIR.getDefaultState();
        stateToInt.put(airBlockState, 0);
        blockStates.add(airBlockState);
    }
}
