package com.mamiyaotaru.voxelmap.util;

import java.util.ArrayList;
import java.util.Locale;
import net.minecraft.util.ResourceLocation;
import net.minecraft.world.DimensionType;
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
        int id = world.provider.getDimension();
        if (id == 0 || id == -1 || id == 1) {
            return id == 0 ? "overworld" : id == -1 ? "the_nether" : "the_end";
        }
        DimensionType type = world.provider.getDimensionType();
        String name = type.getName() == null ? "dim" + id : type.getName().toLowerCase(Locale.ROOT).replace(' ', '_');
        return net.minecraftforge.common.DimensionManager.getDimensions(type).length > 1 ? name + "_" + id : name;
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
            DimensionContainer dimensionContainer = new DimensionContainer(dimensionType, vanillaWorldKey.getPath(), vanillaWorldKey);
            this.dimensions.add(dimensionContainer);
        }

        this.sort();
    }

    public void enteredWorld(World world) {
        ResourceLocation Identifier = identifier(world);
        DimensionContainer dim = this.getDimensionContainerByIdentifier(Identifier);
        if (dim == null) {
            dim = new DimensionContainer(world.provider.getDimensionType(), Identifier.getPath(), Identifier);
            this.dimensions.add(dim);
            this.sort();
        }

        if (dim.type == null) {
            try {
                dim.type = world.provider.getDimensionType();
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
            dim = new DimensionContainer(world.provider.getDimensionType(), Identifier.getPath(), Identifier);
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
            dim = new DimensionContainer(null, identifier.getPath(), identifier);
            this.dimensions.add(dim);
            this.sort();
        }

        return dim;
    }

    public DimensionContainer getDimensionContainerByIdentifier(ResourceLocation Identifier) {
        return this.dimensions.stream().filter(dim -> Identifier.equals(dim.Identifier)).findFirst().orElse(null);
    }
}
