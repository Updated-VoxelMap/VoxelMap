package com.mamiyaotaru.voxelmap.entityrender;

import com.mamiyaotaru.voxelmap.VoxelConstants;
import com.mamiyaotaru.voxelmap.entityrender.armors.ArmorVariantData;
import com.mamiyaotaru.voxelmap.entityrender.armors.ArmorVariantDataFactory;
import com.mamiyaotaru.voxelmap.entityrender.variants.EnderDragonVariantDataFactory;
import com.mamiyaotaru.voxelmap.entityrender.variants.EntityVariantData;
import com.mamiyaotaru.voxelmap.entityrender.variants.EntityVariantDataFactory;
import com.mamiyaotaru.voxelmap.rendering.RenderUtils;
import com.mamiyaotaru.voxelmap.rendering.VoxelMapPipelines;
import com.mamiyaotaru.voxelmap.textures.Sprite;
import com.mamiyaotaru.voxelmap.textures.TextureAtlas;
import com.mamiyaotaru.voxelmap.util.ImageUtils;
import com.mamiyaotaru.voxelmap.util.VoxelMapMobCategory;
import java.awt.image.BufferedImage;
import java.io.IOException;
import java.io.InputStream;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Optional;
import java.util.Properties;
import java.util.Set;
import java.util.concurrent.ConcurrentLinkedQueue;
import java.util.concurrent.ForkJoinPool;
import javax.imageio.ImageIO;
import net.minecraft.client.Minecraft;
import net.minecraft.client.entity.AbstractClientPlayer;
import net.minecraft.client.renderer.entity.Render;
import net.minecraft.util.ResourceLocation;
import com.mamiyaotaru.voxelmap.util.Resource;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.monster.EntityEnderman;
import net.minecraft.entity.boss.EntityDragon;
import net.minecraft.init.Items;
import net.minecraft.inventory.EntityEquipmentSlot;
import net.minecraft.item.Item;
import net.minecraft.item.ItemArmor;
import net.minecraft.item.ItemStack;
import net.minecraftforge.fml.common.registry.ForgeRegistries;

public class EntityMapImageManager {
    public static final ResourceLocation resourceTextureAtlasMarker = new ResourceLocation(VoxelConstants.MOD_ID, "atlas/mobs");
    private final Minecraft minecraft = Minecraft.getMinecraft();
    private final TextureAtlas textureAtlas;
    private final StringBuilder stringBuilder = new StringBuilder();

    private final HashMap<Class<? extends Entity>, EntityVariantDataFactory> entityVariantDataFactories = new HashMap<>();
    private final HashMap<Item, ArmorVariantDataFactory> armorVariantDataFactories = new HashMap<>();
    private final HashMap<Class<? extends Entity>, Properties> customMobProperties = new HashMap<>();
    private final Set<Class<? extends Entity>> failedIconTypes = new HashSet<>();

    private final EntityMeshBuilder meshBuilder = new EntityMeshBuilder();
    private final EntityMeshRenderer meshRenderer = new EntityMeshRenderer();

    private int totalSpriteCreations;
    private int doneSpriteCreations;
    private final ConcurrentLinkedQueue<Runnable> spriteCreationTask = new ConcurrentLinkedQueue<>();

    public EntityMapImageManager() {
        textureAtlas = new TextureAtlas("mobsmap", resourceTextureAtlasMarker);
    }

    public void reset() {
        if (VoxelConstants.DEBUG) VoxelConstants.getLogger().info("EntityMapImageManager: Resetting");

        textureAtlas.reset();
        textureAtlas.registerIconForBufferedImage("hostile", ImageUtils.loadImage(new ResourceLocation(VoxelConstants.MOD_ID, "images/radar/hostile.png"), 0, 0, 16, 16, 16, 16));
        textureAtlas.registerIconForBufferedImage("neutral", ImageUtils.loadImage(new ResourceLocation(VoxelConstants.MOD_ID, "images/radar/neutral.png"), 0, 0, 16, 16, 16, 16));
        textureAtlas.registerIconForBufferedImage("tame", ImageUtils.loadImage(new ResourceLocation(VoxelConstants.MOD_ID, "images/radar/tame.png"), 0, 0, 16, 16, 16, 16));
        textureAtlas.stitch();

        boolean useFiltering = Boolean.parseBoolean(VoxelConstants.getVoxelMapInstance().getImageProperties().getProperty("radarIconFiltering", "true"));
        textureAtlas.setSampler(RenderUtils.getSampler(useFiltering, false));

        entityVariantDataFactories.clear();
        customMobProperties.clear();
        failedIconTypes.clear();

        addVariantDataFactory(new EntityVariantDataFactory(EntityEnderman.class, new ResourceLocation("textures/entity/enderman/enderman_eyes.png"), 0xFFFFFFFF));
        addVariantDataFactory(new EnderDragonVariantDataFactory(EntityDragon.class));

        addVariantDataFactory(new ArmorVariantDataFactory(Items.LEATHER_HELMET, new ResourceLocation("textures/models/armor/leather_layer_1_overlay.png"), 0xFFFFFFFF));

        if (VoxelConstants.DEBUG) {
            VoxelConstants.getLogger().info("EntityMapImageManager: Resetting");
            ForgeRegistries.ENTITIES.getValuesCollection().forEach(t -> requestImageForMobType(t.getEntityClass(), true));
        }
    }

    // Mob image

    private void addVariantDataFactory(EntityVariantDataFactory factory) {
        entityVariantDataFactories.put(factory.type(), factory);
    }

    private String getMobIdentifier(Entity entity) {
        stringBuilder.setLength(0);

        // Common state
        stringBuilder.append(",scale:").append(getUniqueMobScale(entity));
        stringBuilder.append(",isBaby:").append(entity instanceof EntityLivingBase le && le.isChild());

        return stringBuilder.deleteCharAt(0).toString();
    }

    private float getUniqueMobScale(Entity entity) {
        return 1.0F;
    }

    @SuppressWarnings({"rawtypes", "unchecked"})
    private VariantDataHolder getOrCreateVariantData(Entity entity, Render renderer, boolean addBorder) {
        if (entity instanceof AbstractClientPlayer player) {
            return new EntityVariantData(EntityTypes.of(entity), "", player.getLocationSkin(), 0xFFFFFFFF, addBorder);
        }

        String id = getMobIdentifier(entity);

        EntityVariantDataFactory factory = entityVariantDataFactories.get(EntityTypes.of(entity));
        if (factory != null) {
            EntityVariantData data = factory.create(entity, renderer, id, addBorder);
            if (data != null) {
                return data;
            }
        }
        return EntityVariantDataFactory.createSimple(entity, renderer, id, addBorder);
    }

    public Sprite requestImageForMobType(Class<? extends Entity> type, boolean addBorder) {
        try {
            if (minecraft.world != null && EntityTypes.create(type, minecraft.world) instanceof EntityLivingBase entity) {
                entity.setEntityId(-1);
                return requestImageForMob(entity, addBorder);
            }
        } catch (Exception e) {
            VoxelConstants.getLogger().warn("Failed to load entity for icon: {}", EntityTypes.getDescriptionId(type));
        }
        return null;
    }

    public Sprite requestImageForMob(Entity entity, boolean addBorder) {
        if (failedIconTypes.contains(EntityTypes.of(entity))) {
            return fallbackIcon(entity);
        }
        try {
            return renderImageForMob(entity, addBorder);
        } catch (RuntimeException | LinkageError e) {
            failedIconTypes.add(EntityTypes.of(entity));
            VoxelConstants.getLogger().warn("Failed to create the radar icon of {}", EntityTypes.getDescriptionId(EntityTypes.of(entity)), e);
            return fallbackIcon(entity);
        }
    }

    private Sprite fallbackIcon(Entity entity) {
        return textureAtlas.getAtlasSprite(VoxelMapMobCategory.isHostile(entity) ? "hostile" : "neutral");
    }

    private Sprite renderImageForMob(Entity entity, boolean addBorder) {
        Sprite customIcon = tryCustomMobIcon(EntityTypes.of(entity), addBorder);
        if (customIcon != null && customIcon.getTextureData() != null && customIcon != textureAtlas.getMissingImage()) {
            return customIcon;
        }

        Render<Entity> baseRenderer = minecraft.getRenderManager().getEntityRenderObject(entity);
        if (baseRenderer == null) {
            throw new IllegalStateException("No renderer for " + entity.getClass().getName());
        }
        VariantDataHolder dataHolder = getOrCreateVariantData(entity, baseRenderer, addBorder);

        Sprite existing = textureAtlas.getAtlasSpriteIncludingYetToBeStitched(dataHolder);
        if (existing != null && existing != textureAtlas.getMissingImage()) {
            return existing;
        }
        if (VoxelConstants.DEBUG) VoxelConstants.getLogger().info("EntityMapImageManager: Rendering Mob of type {}", dataHolder.name());

        Sprite sprite = textureAtlas.registerEmptyIcon(dataHolder);

        boolean lastShaderRendering = RenderUtils.setShaderRendering(false);
        try {
            meshRenderer.setupMatrix(1.0F / getUniqueMobScale(entity), getCustomMobProperties(EntityTypes.of(entity)));
            meshRenderer.beginBatch(VoxelMapPipelines.ENTITY_ICON, dataHolder);
            meshBuilder.buildEntityMeshes(meshRenderer.matrix(), meshRenderer.vertexBuffer(), entity, baseRenderer);
            meshRenderer.endBatch((image) -> postProcessRenderedMobImage(entity, sprite, image, addBorder));
        } finally {
            RenderUtils.setShaderRendering(lastShaderRendering);
        }

        return sprite;
    }

    public Properties getCustomMobProperties(Class<? extends Entity> type) {
        if (customMobProperties.containsKey(type)) {
            return customMobProperties.get(type);
        }

        String entityId = EntityTypes.getDescriptionId(type);
        ResourceLocation filePath = new ResourceLocation(VoxelConstants.MOD_ID, "configs/radar_icon/" + entityId + ".properties");
        Optional<Resource> resource = Resource.get(minecraft.getResourceManager(), filePath);

        Properties properties = new Properties();
        if (resource.isPresent()) {
            try (InputStream is = resource.get().open()) {
                properties.load(is);
            } catch (IOException ignored) {
            }
        }
        customMobProperties.put(type, properties);

        return properties;
    }

    private Sprite tryCustomMobIcon(Class<? extends Entity> type, boolean addBorder) {
        String entityId = EntityTypes.getDescriptionId(type);
        String iconId = entityId + "(custom" + (addBorder ? ",outlined)" : ")");
        Sprite existing = textureAtlas.getAtlasSpriteIncludingYetToBeStitched(iconId);
        if (existing != null && existing != textureAtlas.getMissingImage()) {
            return existing;
        }

        Sprite sprite = textureAtlas.registerEmptyIcon(iconId);
        ResourceLocation filePath = new ResourceLocation(VoxelConstants.MOD_ID, "configs/radar_icon/" + entityId + ".png");
        Optional<Resource> resource = Resource.get(minecraft.getResourceManager(), filePath);

        BufferedImage image = null;
        if (resource.isPresent()) {
            try (InputStream is = resource.get().open()) {
                image = ImageIO.read(is);
            } catch (IOException ignored) {
            }
        }

        if (image != null) {
            image = ImageUtils.validateImage(image);
            image = ImageUtils.fillOutline(ImageUtils.pad(image), addBorder, 2);
            sprite.setTextureData(ImageUtils.nativeImageFromBufferedImage(image));
        }

        return sprite;
    }

    private void postProcessRenderedMobImage(Entity entity, Sprite sprite, BufferedImage image2, boolean addBorder) {
        ForkJoinPool.commonPool().execute(() -> {
            BufferedImage image = image2;

            image = ImageUtils.trim(image);
            image = ImageUtils.fillOutline(ImageUtils.pad(image), addBorder, 2);

            addSpriteCreationTask(sprite, image);
        });
    }

    // Armor image

    private void addVariantDataFactory(ArmorVariantDataFactory factory) {
        armorVariantDataFactories.put(factory.type(), factory);
    }

    private String getArmorIdentifier(ItemStack itemStack) {
        return "";
    }

    private VariantDataHolder getOrCreateVariantData(ItemStack itemStack, boolean addBorder) {
        String id = getArmorIdentifier(itemStack);

        ArmorVariantDataFactory factory = armorVariantDataFactories.get(itemStack.getItem());
        if (factory != null) {
            ArmorVariantData data = factory.create(itemStack, id, addBorder);
            if (data != null) {
                return data;
            }
        }
        return ArmorVariantDataFactory.createSimple(itemStack, id, addBorder);
    }

    public Sprite requestImageForArmor(Entity entity, boolean addBorder) {
        ItemStack itemStack;
        if (!(entity instanceof EntityLivingBase livingEntity) || (itemStack = livingEntity.getItemStackFromSlot(EntityEquipmentSlot.HEAD)).isEmpty()) {
            return null;
        }

        VariantDataHolder dataHolder = getOrCreateVariantData(itemStack, addBorder);

        Sprite existing = textureAtlas.getAtlasSpriteIncludingYetToBeStitched(dataHolder);
        if (existing != null && existing != textureAtlas.getMissingImage()) {
            return existing;
        }
        Sprite sprite = textureAtlas.registerEmptyIcon(dataHolder);

        meshRenderer.setupMatrix(1.0F, getCustomMobProperties(EntityTypes.of(entity)));
        meshRenderer.beginBatch(VoxelMapPipelines.ENTITY_ICON_CULLED, dataHolder);
        meshBuilder.buildArmorMeshes(meshRenderer.matrix(), meshRenderer.vertexBuffer(), itemStack);
        meshRenderer.endBatch((image) ->  postProcessRenderedArmorImage(itemStack, sprite, image, addBorder));

        return sprite;
    }

    private void postProcessRenderedArmorImage(ItemStack itemStack, Sprite sprite, BufferedImage image2, boolean addBorder) {
        ForkJoinPool.commonPool().execute(() -> {
            BufferedImage image = image2;

            image = ImageUtils.trim(image);
            boolean isHelmetItem = itemStack.getItem() instanceof ItemArmor;
            if (isHelmetItem) {
                // Top align the helmet image
                BufferedImage canvas = new BufferedImage(image.getWidth(), image.getWidth(), image.getType());
                image = ImageUtils.addImages(canvas, image, 0, 0, image.getWidth(), image.getHeight());
            }
            image = ImageUtils.fillOutline(ImageUtils.pad(image), addBorder, true, 37.5F, 37.5F, 2);

            addSpriteCreationTask(sprite, image);
        });
    }

    private void addSpriteCreationTask(Sprite sprite, BufferedImage image) {
        totalSpriteCreations++;
        spriteCreationTask.add(() -> {
            doneSpriteCreations++;
            sprite.setTextureData(ImageUtils.nativeImageFromBufferedImage(image));
            if (VoxelConstants.DEBUG) VoxelConstants.getLogger().info("EntityMapImageManager: BufferedImage: ({} / {}) added to texture atlas {} ({} * {})", doneSpriteCreations, totalSpriteCreations, sprite.getIconName(), image.getWidth(), image.getHeight());
            if (doneSpriteCreations == totalSpriteCreations) {
                textureAtlas.stitchNew();
                if (VoxelConstants.DEBUG) {
                    VoxelConstants.getLogger().info("EntityMapImageManager: Stitching!");
                    textureAtlas.saveDebugImage();
                }
            }
        });
    }

    public void onRenderTick() {
        Runnable task;
        while ((task = spriteCreationTask.poll()) != null) {
            task.run();
        }
    }
}
