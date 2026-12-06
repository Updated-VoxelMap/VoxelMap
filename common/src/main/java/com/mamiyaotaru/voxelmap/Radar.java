package com.mamiyaotaru.voxelmap;

import com.github.bsideup.jabel.Desugar;
import com.mamiyaotaru.voxelmap.entityrender.EntityMapImageManager;
import com.mamiyaotaru.voxelmap.entityrender.EntityTypes;
import com.mamiyaotaru.voxelmap.interfaces.AbstractRadar;
import com.mamiyaotaru.voxelmap.overlay.LivePlayers;
import com.mamiyaotaru.voxelmap.rendering.SubmitPass;
import com.mamiyaotaru.voxelmap.rendering.VoxelMapRenderTypes;
import com.mamiyaotaru.voxelmap.util.Contact;
import com.mamiyaotaru.voxelmap.util.MinimapContext;
import com.mamiyaotaru.voxelmap.util.TextUtils;
import com.mamiyaotaru.voxelmap.util.VoxelMapMobCategory;
import com.mamiyaotaru.voxelmap.rendering.Axis;
import java.util.HashMap;
import java.util.Properties;
import net.minecraft.client.resources.IResourceManager;
import com.mamiyaotaru.voxelmap.util.ARGB;
import net.minecraft.entity.Entity;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.entity.player.EnumPlayerModelParts;
import net.minecraft.scoreboard.ScorePlayerTeam;
import net.minecraft.scoreboard.Team;
import net.minecraft.util.IChatComponent;
import net.minecraft.util.ChatStyle;
import net.minecraft.util.ChatComponentText;
import net.minecraft.util.EnumChatFormatting;
import org.joml.Matrix4fStack;

public class Radar extends AbstractRadar {
    private final EntityMapImageManager entityMapImageManager;
    private final HashMap<Class<? extends Entity>, MobIconConfig> iconConfigs = new HashMap<>();

    public Radar() {
        super();
        entityMapImageManager = new EntityMapImageManager();
    }

    @Override
    public void onResourceManagerReload(IResourceManager resourceManager) {
        entityMapImageManager.reset();
    }

    @Override
    public void onTickInGame(MinimapContext minimapContext) {
        entityMapImageManager.onRenderTick();
        super.onTickInGame(minimapContext);
    }

    @Override
    protected void initContact(Contact contact) {
        if (contact.category == VoxelMapMobCategory.PLAYER || contact.entity.hasCustomName()) {
            contact.name = radarOptions.showFullEntityNames ? contact.entity.getDisplayName() : getSimplifiedName(contact);
        }

        if (contact.entity.ridingEntity != null && isEntityShown(contact.entity.ridingEntity)) {
            contact.yFudge = 1;
        }

        String scrubbedName = TextUtils.scrubCodes(contact.entity.getName());
        if ((scrubbedName.equals("Dinnerbone") || scrubbedName.equals("Grumm")) && (!(contact.entity instanceof EntityPlayer player) || player.isWearing(EnumPlayerModelParts.CAPE))) {
            contact.rotationFactor += 180;
        }

        if (contact.icon == null) {
            contact.icon = entityMapImageManager.requestImageForMob(contact.entity, radarOptions.outlines);
        }

        if (radarOptions.showPlayerHelmets && contact.category == VoxelMapMobCategory.PLAYER || radarOptions.showMobHelmets && contact.category != VoxelMapMobCategory.PLAYER) {
            contact.armorIcon = entityMapImageManager.requestImageForArmor(contact.entity, radarOptions.outlines);
        }
    }

    @Override
    protected void updateContact(Contact contact) {
        if (contact.icon != null) {
            super.updateContact(contact);
        }
    }

    @Override
    public void renderMapMobs(SubmitPass pass, Matrix4fStack matrixStack, Contact.DisplayState displayState, int x, int y, int scScale, float scaleProj) {
        pass.setRenderType(VoxelMapRenderTypes.GUI_TEXTURED_GEQUAL_DEPTH.apply(EntityMapImageManager.resourceTextureAtlasMarker));

        matrixStack.pushMatrix();
        matrixStack.scale(scaleProj, scaleProj, 1.0F);

        for (int i = 0; i < contacts.size(); i++) {
            Contact contact = contacts.get(i);

            if (contact.displayState != displayState) {
                continue;
            }

            try {
                matrixStack.pushMatrix();

                float distance = (float) (contact.distance / minimapContext.zoomScaleAdjusted);
                if (radarOptions.filtering) {
                    matrixStack.translate(x, y, 0.0F);
                    matrixStack.rotate(Axis.ZP.rotationDegrees(-contact.angle));
                    matrixStack.translate(0.0F, -distance, 0.0F);
                    matrixStack.rotate(Axis.ZP.rotationDegrees(contact.angle + contact.rotationFactor));
                    matrixStack.translate(-x, -y, 0.0F);
                } else {
                    double wayZ = Math.cos(Math.toRadians(contact.angle)) * distance;
                    double wayX = Math.sin(Math.toRadians(contact.angle)) * distance;
                    matrixStack.translate((float) Math.round(-wayX * scScale) / scScale, (float) Math.round(-wayZ * scScale) / scScale, 0.0F);
                }

                int color;
                if (minimapContext.playerY - contact.y < 0) {
                    color = ARGB.colorFromFloat(contact.brightness, 1.0F, 1.0F, 1.0F);
                } else {
                    float brightness = contact.brightness * 0.7F + 0.3F;
                    color = ARGB.colorFromFloat(1.0F, brightness, brightness, brightness);
                }

                float zOffset = (i % 1000) * 0.1F; // 0.0 - 100.0
                float yOffset = 0.0F;
                if (contact.entity.ridingEntity != null && isEntityShown(contact.entity.ridingEntity)) {
                    yOffset = -4.0F;
                }

                if (contact.icon != null) {
                    float width = contact.icon.getIconWidth() / 8.0F;
                    float height = contact.icon.getIconHeight() / 8.0F;
                    pass.submitQuad(matrixStack, contact.icon, x - (width / 2.0F), y + yOffset - (height / 2.0F), zOffset, width, height, color);
                }

                if (contact.armorIcon != null) {
                    MobIconConfig iconConfig = getIconConfig(contact);
                    yOffset += iconConfig.armorOffset();

                    float width = contact.armorIcon.getIconWidth() / 8.0F;
                    float height = contact.armorIcon.getIconHeight() / 8.0F;
                    pass.submitQuad(matrixStack, contact.armorIcon, x - (width / 2.0F), y + yOffset - (height / 2.0F), zOffset, width, height, color);
                }

                if (contact.name != null && ((radarOptions.showPlayerNames && contact.category == VoxelMapMobCategory.PLAYER && (mapOptions.showLivePlayerNames || !LivePlayers.isLive(contact.entity))) || (radarOptions.showMobNames && contact.category != VoxelMapMobCategory.PLAYER))) {
                    float scaleFactor = radarOptions.fontScale / 4.0F;
                    matrixStack.pushMatrix();
                    matrixStack.scale(scaleFactor, scaleFactor, 1.0F);
                    pass.submitCenteredText(matrixStack, contact.name, x / scaleFactor, (y + 3) / scaleFactor, zOffset, color, radarOptions.outlines);
                    matrixStack.popMatrix();
                }
            } catch (Exception e) {
                VoxelConstants.getLogger().error("Error rendering mob icon! " + e.getLocalizedMessage() + " contact type " + EntityTypes.getKey(EntityTypes.of(contact.entity)), e);
            } finally {
                matrixStack.popMatrix();
            }
        }

        matrixStack.popMatrix();
    }

    private IChatComponent getSimplifiedName(Contact contact) {
        IChatComponent copy = new ChatComponentText(contact.entity.getName());
        Team team = contact.entity.getTeam();
        copy.setChatStyle(new ChatStyle().setColor(team instanceof ScorePlayerTeam scoreTeam && scoreTeam.getChatFormat().isColor() ? scoreTeam.getChatFormat() : EnumChatFormatting.WHITE));

        return copy;
    }

    private MobIconConfig getIconConfig(Contact contact) {
        return iconConfigs.computeIfAbsent(EntityTypes.of(contact.entity), key -> {
            Properties properties = entityMapImageManager.getCustomMobProperties(key);
            float armorOffset = Float.parseFloat(properties.getProperty("helmetOffset", "0.0"));

            return new MobIconConfig(armorOffset);
        });
    }

    @Override
    public void onJoinServer() {
        super.onJoinServer();
        entityMapImageManager.reset();
    }

    public Contact liveContact(EntityPlayer player) {
        Contact contact = new Contact(player, VoxelMapMobCategory.PLAYER);
        initContact(contact);
        if (!mapOptions.showLivePlayerNames) {
            contact.name = null;
        }
        return contact;
    }

    public EntityMapImageManager getEntityMapImageManager() {
        return entityMapImageManager;
    }

    @Desugar
    private record MobIconConfig(float armorOffset) {
    }
}
