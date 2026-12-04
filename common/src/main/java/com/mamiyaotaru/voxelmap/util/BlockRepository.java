package com.mamiyaotaru.voxelmap.util;

import java.util.Arrays;
import java.util.HashSet;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.locks.ReadWriteLock;
import java.util.concurrent.locks.ReentrantReadWriteLock;
import net.minecraft.block.Block;
import net.minecraft.block.BlockDoor;
import net.minecraft.block.BlockPistonMoving;
import net.minecraft.block.BlockSign;
import com.mamiyaotaru.voxelmap.legacy.IBlockState;
import net.minecraft.init.Blocks;

public class BlockRepository {
    public static Block air = Blocks.air;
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
    public static HashSet<Block> biomeBlocks;
    public static Block[] biomeBlocksArray;
    public static HashSet<Block> shapedBlocks;
    public static Block[] shapedBlocksArray;
    private static final ConcurrentHashMap<IBlockState, Integer> stateToInt = new ConcurrentHashMap<>(1024);
    private static final java.util.ArrayList<IBlockState> blockStates = new java.util.ArrayList<>(16384);
    private static int count = 1;
    private static final ReadWriteLock incrementLock = new ReentrantReadWriteLock();

    public static void getBlocks() {
        air = Blocks.air;
        airID = getStateId(IBlockState.defaultState(air));
        voidAir = Blocks.air;
        voidAirID = airID;
        caveAir = Blocks.air;
        caveAirID = airID;
        pistonTechBlock = Blocks.piston_extension;
        water = Blocks.water;
        lava = Blocks.lava;
        ice = Blocks.ice;
        grassBlock = Blocks.grass;
        oakLeaves = Blocks.leaves;
        spruceLeaves = Blocks.leaves;
        birchLeaves = Blocks.leaves;
        jungleLeaves = Blocks.leaves;
        acaciaLeaves = Blocks.leaves2;
        darkOakLeaves = Blocks.leaves2;
        grass = Blocks.tallgrass;
        fern = Blocks.tallgrass;
        tallGrass = Blocks.double_plant;
        largeFern = Blocks.double_plant;
        reeds = Blocks.reeds;
        vine = Blocks.vine;
        lilypad = Blocks.waterlily;
        cobweb = Blocks.web;
        stickyPiston = Blocks.sticky_piston;
        piston = Blocks.piston;
        redstone = Blocks.redstone_wire;
        ladder = Blocks.ladder;
        barrier = Blocks.air;
        biomeBlocksArray = new Block[]{grassBlock, oakLeaves, spruceLeaves, birchLeaves, jungleLeaves, acaciaLeaves, darkOakLeaves, grass, fern, tallGrass, largeFern, reeds, vine, lilypad, tallFlower, water};
        biomeBlocks = new HashSet<>(Arrays.asList(biomeBlocksArray));
        shapedBlocksArray = new Block[]{ladder, vine};
        shapedBlocks = new HashSet<>(Arrays.asList(shapedBlocksArray));

        for (Object entry : Block.blockRegistry) {
            Block block = (Block) entry;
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
        IBlockState airBlockState = IBlockState.defaultState(Blocks.air);
        stateToInt.put(airBlockState, 0);
        blockStates.add(airBlockState);
    }
}
