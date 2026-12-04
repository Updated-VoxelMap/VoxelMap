package com.mamiyaotaru.voxelmap.entityrender.variants;

import com.mamiyaotaru.voxelmap.entityrender.EntityTypes;
import com.mamiyaotaru.voxelmap.entityrender.VariantDataHolder;
import net.minecraft.entity.Entity;
import net.minecraft.util.ResourceLocation;

public class EntityVariantData extends VariantDataHolder {
    private final Class<? extends Entity> type;
    private final String id;
    private final boolean addBorder;

    public EntityVariantData(Class<? extends Entity> type, String id, ResourceLocation tex0, int col0, boolean addBorder) {
        this(type, id, tex0, col0, null, -1, addBorder);
    }

    public EntityVariantData(Class<? extends Entity> type, String id, ResourceLocation tex0, int col0, ResourceLocation tex1, int col1, boolean addBorder) {
        this(type, id, tex0, col0, tex1, col1, null, -1, addBorder);
    }

    public EntityVariantData(Class<? extends Entity> type, String id, ResourceLocation tex0, int col0, ResourceLocation tex1, int col1, ResourceLocation tex2, int col2, boolean addBorder) {
        this(type, id, tex0, col0, tex1, col1, tex2, col2, null, -1, addBorder);
    }

    public EntityVariantData(Class<? extends Entity> type, String id, ResourceLocation tex0, int col0, ResourceLocation tex1, int col1, ResourceLocation tex2, int col2, ResourceLocation tex3, int col3, boolean addBorder) {
        super(buildName(type, id, addBorder), tex0, col0, tex1, col1, tex2, col2, tex3, col3);
        this.type = type;
        this.id = id;
        this.addBorder = addBorder;
    }

    private static String buildName(Class<? extends Entity> type, String id, boolean addBorder) {
        return EntityTypes.getDescriptionId(type) + "id:\"" + id + "\", addBorder:" + addBorder;
    }

    public Class<? extends Entity> type() {
        return type;
    }

    public String id() {
        return id;
    }

    public boolean outline() {
        return addBorder;
    }
}
