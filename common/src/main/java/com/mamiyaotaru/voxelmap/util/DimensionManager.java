package com.mamiyaotaru.voxelmap.util;

import java.util.ArrayList;
import net.minecraft.util.ResourceLocation;
import com.mamiyaotaru.voxelmap.legacy.DimensionType;
import net.minecraft.world.World;

public class DimensionManager {
    public static final ResourceLocation OVERWORLD = new ResourceLocation("minecraft", "overworld");
    public static final ResourceLocation NETHER = new ResourceLocation("minecraft", "the_nether");
    public static final ResourceLocation END = new ResourceLocation("minecraft", "the_end");
    public final ArrayList<DimensionContainer> dimensions;
    private final ArrayList<ResourceLocation> vanillaWorlds = new ArrayList<>();

    public DimensionManager() {
        this.dimensions = new ArrayList<>();
        this.vanillaWorlds.add(OVERWORLD);
        this.vanillaWorlds.add(NETHER);
        this.vanillaWorlds.add(END);
    }

    public static String dimensionPath(World world) {
        return DimensionType.path(world.provider);
    }

    public static ResourceLocation identifier(World world) {
        return new ResourceLocation("minecraft", dimensionPath(world));
    }

    public ArrayList<DimensionContainer> getDimensions() {
        return this.dimensions;
    }

    public void populateDimensions(World world) {
        this.dimensions.clear();

        for (ResourceLocation vanillaWorldKey : this.vanillaWorlds) {
            DimensionType dimensionType = vanillaWorldKey.equals(OVERWORLD) ? DimensionType.OVERWORLD : vanillaWorldKey.equals(NETHER) ? DimensionType.NETHER : DimensionType.THE_END;
            DimensionContainer dimensionContainer = new DimensionContainer(dimensionType, vanillaWorldKey.getResourcePath(), vanillaWorldKey);
            this.dimensions.add(dimensionContainer);
        }

        this.sort();
    }

    public void enteredWorld(World world) {
        ResourceLocation Identifier = identifier(world);
        DimensionContainer dim = this.getDimensionContainerByIdentifier(Identifier);
        if (dim == null) {
            dim = new DimensionContainer(DimensionType.of(world.provider), Identifier.getResourcePath(), Identifier);
            this.dimensions.add(dim);
            this.sort();
        }

        if (dim.type == null) {
            try {
                dim.type = DimensionType.of(world.provider);
            } catch (RuntimeException ignored) {}
        }

    }

    private void sort() {
        this.dimensions.sort((dim1, dim2) -> {
            if (dim1.Identifier.equals(OVERWORLD)) {
                return -1;
            } else if (dim1.Identifier.equals(NETHER) && !dim2.Identifier.equals(OVERWORLD)) {
                return -1;
            } else {
                return dim1.Identifier.equals(END) && !dim2.Identifier.equals(OVERWORLD) && !dim2.Identifier.equals(NETHER) ? -1 : String.CASE_INSENSITIVE_ORDER.compare(dim1.name, dim2.name);
            }
        });
    }

    public DimensionContainer getDimensionContainerByWorld(World world) {
        ResourceLocation Identifier = identifier(world);
        DimensionContainer dim = this.getDimensionContainerByIdentifier(Identifier);
        if (dim == null) {
            dim = new DimensionContainer(DimensionType.of(world.provider), Identifier.getResourcePath(), Identifier);
            this.dimensions.add(dim);
            this.sort();
        }

        return dim;
    }

    public DimensionContainer getDimensionContainerByIdentifier(String ident) {
        DimensionContainer dim;
        ResourceLocation identifier = new ResourceLocation(ident);
        dim = this.getDimensionContainerByIdentifier(identifier);
        if (dim == null) {
            dim = new DimensionContainer(null, identifier.getResourcePath(), identifier);
            this.dimensions.add(dim);
            this.sort();
        }

        return dim;
    }

    public DimensionContainer getDimensionContainerByIdentifier(ResourceLocation Identifier) {
        return this.dimensions.stream().filter(dim -> Identifier.equals(dim.Identifier)).findFirst().orElse(null);
    }
}
