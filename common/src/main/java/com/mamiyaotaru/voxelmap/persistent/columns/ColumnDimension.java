package com.mamiyaotaru.voxelmap.persistent.columns;

public enum ColumnDimension {
    OVERWORLD,
    NETHER,
    END;

    public String filler(int y) {
        return switch (this) {
            case OVERWORLD -> y >= 0 ? "minecraft:stone" : "minecraft:deepslate[axis=y]";
            case NETHER -> "minecraft:netherrack";
            case END -> "minecraft:end_stone";
        };
    }
}
