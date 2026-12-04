package com.mamiyaotaru.voxelmap.util;

import com.mamiyaotaru.voxelmap.VoxelConstants;
import com.mamiyaotaru.voxelmap.textures.Sprite;
import java.util.UUID;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.util.text.ITextComponent;

public class Contact {
    public enum DisplayState {
        HIDDEN,
        BELOW_FRAME
    }

    public final EntityLivingBase entity;
    public final VoxelMapMobCategory category;
    public final UUID uuid;

    public DisplayState displayState = DisplayState.HIDDEN;

    public ITextComponent name;
    public double x;
    public double z;
    public double y;
    public double distance;
    public int yFudge;
    public float angle;
    public float rotationFactor;
    public float brightness;

    public Sprite icon;
    public Sprite armorIcon;

    public Contact(EntityLivingBase entity, VoxelMapMobCategory category) {
        this.entity = entity;
        this.category = category;
        this.uuid = entity.getUniqueID();
        updateLocation();
    }

    public void updateLocation() {
        this.x = this.entity.prevPosX + (this.entity.posX - this.entity.prevPosX) * VoxelConstants.getMinecraft().getRenderPartialTicks();
        this.y = this.entity.posY + this.yFudge;
        this.z = this.entity.prevPosZ + (this.entity.posZ - this.entity.prevPosZ) * VoxelConstants.getMinecraft().getRenderPartialTicks();
    }
}