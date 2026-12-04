package com.mamiyaotaru.voxelmap.util;

import com.mamiyaotaru.voxelmap.VoxelConstants;
import java.util.ArrayList;
import java.util.Optional;
import net.minecraft.core.Holder.Reference;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.dimension.DimensionType;

public class DimensionManager {
    public final ArrayList<DimensionContainer> dimensions;
    private final ArrayList<ResourceKey<Level>> vanillaWorlds = new ArrayList<>();

    public DimensionManager() {
        this.dimensions = new ArrayList<>();
        this.vanillaWorlds.add(Level.OVERWORLD);
        this.vanillaWorlds.add(Level.NETHER);
        this.vanillaWorlds.add(Level.END);
    }

    public ArrayList<DimensionContainer> getDimensions() {
        return this.dimensions;
    }

    public void populateDimensions(Level world) {
        this.dimensions.clear();
        Registry<DimensionType> dimensionTypeRegistry = VoxelConstants.getMinecraft().getConnection().registryAccess().registryOrThrow(Registries.DIMENSION_TYPE);

        for (ResourceKey<Level> vanillaWorldKey : this.vanillaWorlds) {
            ResourceKey<DimensionType> typeKey = ResourceKey.create(Registries.DIMENSION_TYPE, vanillaWorldKey.location());
            Optional<Reference<DimensionType>> optionalDimension = dimensionTypeRegistry.getHolder(typeKey);
            if (optionalDimension.isPresent()) {
                DimensionType dimensionType = optionalDimension.get().value();
                DimensionContainer dimensionContainer = new DimensionContainer(dimensionType, vanillaWorldKey.location().getPath(), vanillaWorldKey.location());
                this.dimensions.add(dimensionContainer);
            }
        }

        this.sort();
    }

    public void enteredWorld(Level world) {
        ResourceLocation Identifier = world.dimension().location();
        DimensionContainer dim = this.getDimensionContainerByIdentifier(Identifier);
        if (dim == null) {
            dim = new DimensionContainer(world.dimensionType(), Identifier.getPath(), Identifier);
            this.dimensions.add(dim);
            this.sort();
        }

        if (dim.type == null) {
            try {
                dim.type = world.dimensionType();
            } catch (RuntimeException ignored) {}
        }

    }

    private void sort() {
        this.dimensions.sort((dim1, dim2) -> {
            if (dim1.Identifier.equals(Level.OVERWORLD.location())) {
                return -1;
            } else if (dim1.Identifier.equals(Level.NETHER.location()) && !dim2.Identifier.equals(Level.OVERWORLD.location())) {
                return -1;
            } else {
                return dim1.Identifier.equals(Level.END.location()) && !dim2.Identifier.equals(Level.OVERWORLD.location()) && !dim2.Identifier.equals(Level.NETHER.location()) ? -1 : String.CASE_INSENSITIVE_ORDER.compare(dim1.name, dim2.name);
            }
        });
    }

    public DimensionContainer getDimensionContainerByWorld(Level world) {
        ResourceLocation Identifier = world.dimension().location();
        DimensionContainer dim = this.getDimensionContainerByIdentifier(Identifier);
        if (dim == null) {
            dim = new DimensionContainer(world.dimensionType(), Identifier.getPath(), Identifier);
            this.dimensions.add(dim);
            this.sort();
        }

        return dim;
    }

    public DimensionContainer getDimensionContainerByIdentifier(String ident) {
        DimensionContainer dim;
        ResourceLocation identifier = ResourceLocation.parse(ident);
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
