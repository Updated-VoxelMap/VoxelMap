# VoxelMap 1.21.1 porting notes

Branch `backport/1.21.1`, based on `origin/archive/1.21.1` (a77edbd4, 2024-10-09). Ported from `backport/1.21.11` (06a911f8, adaptations in 5bfe7f78), which carries master fd537b2f (26.3, VoxelMap 1.17.0).

## Base

The last 1.21.1 release on Modrinth is `1.21-1.13.1` (Fabric only, 2024-06-28, game versions 1.21 and 1.21.1), built from 0587e5e3 on the `archive/1.21` line. There are no 1.21.1 git tags. `origin/archive/1.21.1` contains that release commit and continues it with the unreleased Mojang-mappings and NeoForge work (`1.21-1.14-beta.1`), so it is the newest 1.21.1 state and already has the multi-loader layout and the 1.21.1 build versions (Minecraft 1.21.1, NeoForge 21.1.65, Fabric loader 0.16.5, Fabric API 0.105.0, Loom 1.7.3, ModDevGradle 2.0.32-beta, Gradle 8.10.2). `archive/1.21` has two more commits (a merge and a sub-image fix for 1.21), both superseded by master's code.

## Approach

As on 1.21.11: the topic commits contain master's files (the same blobs as on `backport/1.21.11`, `backport/26.1` and `backport/26.2`), build and metadata files carry the 1.21.1 values directly in the first commit, and all 1.21.1 API differences are in the adaptation commits. Master's class layout is kept. Where 1.21.1 lacks an API that many call sites use, a small VoxelMap stand-in with the same name keeps those lines identical to master, so cherry-picks still apply:

| stand-in | replaces |
| --- | --- |
| `rendering.RenderPipeline`, `rendering.RenderPipelines` | `com.mojang.blaze3d.pipeline.RenderPipeline`, `net.minecraft.client.renderer.RenderPipelines` (GUI, GUI_TEXTURED, GUI_TEXTURED_PREMULTIPLIED_ALPHA, CROSSHAIR). A pipeline is a set of GL state plus a shader and produces 1.21.1 `RenderType`s per texture |
| `rendering.GpuSampler` | sampler objects; applied as texture parameters (re-applied after every upload, since 1.21.1 `NativeImage.upload` resets them); vanilla textures get their parameters restored after use |
| `rendering.ProjectionType` | `com.mojang.blaze3d.ProjectionType` (maps to `VertexSorting`) |
| `util.ARGB` | `net.minecraft.util.ARGB` (only the used methods, incl. `meanLinear`) |
| `util.TextureContents` | `net.minecraft.client.renderer.texture.TextureContents` |
| `textures.MipmapGenerator`, `textures.MipmapStrategy` | the 1.21.11 `MEAN` mip strategy; 1.21.1's generator would cut alpha of region textures with unexplored pixels |
| `gui.overridden.CursorTypes` | 1.21.9 cursor requests, via GLFW standard cursors (`MixinScreen`, reset on `setScreen`) |
| `gui.overridden.VoxelMapSelectionList` | the 1.21.9 list entry API (`renderContent`, entry bounds, `addEntry(entry, height)`, `scrollBarX`, `entriesCanBeSelected`) |

## API mapping (1.21.11 -> 1.21.1)

| 1.21.11 | 1.21.1 |
| --- | --- |
| `Identifier`, `ResourceKey.identifier()` | `ResourceLocation`, `location()` (variables named `Identifier` kept) |
| `GpuDevice`, `RenderPass`, `GpuBuffer`, uniform buffers | `RenderSystem` state, `ShaderInstance.setDefaultUniforms`, `VertexBuffer`; `RenderSystem.setShaderLights(Vector3f, Vector3f)` |
| `SubmitNodeCollector` / `FeatureRenderDispatcher` | `SubmitPass` keeps master's API and order semantics (per-order collections, text before custom geometry, insertion order per render type) and draws through a `MultiBufferSource.immediate` at flush |
| `RenderTarget(name, useDepth)` + texture views | `VoxelMapRenderTarget(name, useDepth)` on `RenderTarget`; color texture registered as `AllocatedTexture`; `RenderUtils.beginTarget/endTarget` save and restore the bound framebuffer and viewport |
| `GuiGraphics` render state (`submitGuiElement`, `Matrix3x2fStack`) | immediate drawing (`graphics.flush()` first), `PoseStack` (`pushPose`, `translate(x, y, 0)`, `mulPose(Axis.ZP.rotation)`) |
| `graphics.blit(pipeline, ...)`, `blitSprite(pipeline, ...)` | `VoxelMapGuiGraphics.blit(graphics, pipeline, ...)` |
| screen background drawn before `render` | `GuiScreenMinimap` suppresses it in `render` and `MixinScreen` draws it first |
| `nextStratum`/`blurBeforeThisStratum` | flush, `renderBlurredBackground(float)`, depth clear |
| `MouseButtonEvent`, `KeyEvent`, `CharacterEvent` | int/double callbacks; `isConfirmation`, `hasShiftDown`, `isPaste`, ... expanded inline |
| `Button.Plain`, `renderContents` | `Button`, `renderWidget` |
| `EntityRenderState`, `renderer.submit` | `renderer.render(entity, ...)` into a no-op buffer source (guarded) to pose and select the model, then master's part selection; `getTextureLocation(entity)` |
| model `root()`, `allParts()`, `resetPose()` | `HierarchicalModel.root()`, `AgeableListModel` head/body parts (`AccessorAgeableListModel`), `ListModel.parts()`, reflection over `ModelPart` fields for other models |
| `EnderDragonModel` head child | `EnderDragonRenderer.DragonModel.head` with its pose reset |
| model packages (`animal.fish`, `monster.slime`, ...), `TropicalFishSmall/Large`, `MagmaCubeModel` | flat `net.minecraft.client.model`, `TropicalFishModelA/B`, `LavaSlimeModel` |
| `EntityModelSet.vanilla()` | `LayerDefinitions.createRoots()` (slime outer), `getEntityModels()` (skulls) |
| GeckoLib 5.4 `RenderPassInfo`, render states | GeckoLib 4.x: `GeoModel.getModelResource(animatable)`, `RenderUtil.prepMatrixForBone`, `renderCubesOfBone`, bones set to the initial snapshot and restored |
| `BlockStateModel`/`BlockModelPart`, `BakedQuad.position/packedUV` | `BakedModel.getQuads(state, side, random)` (re-seeded per side), vertex data of `getVertices()` |
| `Block.shouldRenderFace(state, neighbor, dir)` | 1.21.1 `shouldRenderFace` on a two-block `BlockGetter` |
| `getLightBlock()`, `getFaceOcclusionShape(dir)`, `isSolidRender()` | `(EmptyBlockGetter.INSTANCE, BlockPos.ZERO, ...)` |
| `getMinY()`, `getMaxY()` | `getMinBuildHeight()`, `(getMaxBuildHeight() - 1)` |
| `NativeImage.getPixel/setPixel` (ARGB), `setPixelABGR`, `getPointer()` | `ARGB.fromABGR(getPixelRGBA)`, `setPixelRGBA(ARGB.toABGR(..))`, `setPixelRGBA`, `pixels` (access widener) |
| `Registry.get(key)` returning holders, `lookupOrThrow` | `registryOrThrow`, `getOrThrow`, `getOptional`, `getHolder` |
| `CardinalLightType.NETHER` | `DimensionSpecialEffects.forType(type).constantAmbientLight()` |
| `FogRenderer.computeFogColor` | `FogRenderer.setupColor` + read back the clear color (restored) |
| `LevelRenderer.renderLevel(..., GpuBufferSlice, ...)` | 1.21.1 signature (`GameRenderer`, `LightTexture`, model view, projection) |
| `Gui.renderBossOverlay` | `BossHealthOverlay.render` (`MixinBossHealthOverlay`); 1.21.1 draws it from a layer lambda |
| scoreboard `@ModifyVariable` + MixinExtras `@Local` | `@Inject` at HEAD computes the offset, `@ModifyArg` wraps the `drawManaged` runnable in a translate (Forge 52 ships no MixinExtras, and the 1.21.1 code is inside a lambda) |
| `ManageServerScreen`, `sendUnattendedCommand`, `ClientLevel.setSectionRangeDirty` | `EditServerScreen`, `sendUnsignedCommand`, dropped (covered by `LevelRenderer.setSectionDirty`) |
| `KeyMapping.Category` | string category plus `CATEGORY_SORT_ORDER` (access widener). Fabric 1.21.1 keeps one binding per key, so the Fabric-only `MixinKeyMapping` forwards clicks of shared keys to VoxelMap bindings (NeoForge/Forge have their own multi-binding lookup) |
| `ClickEvent.OpenUrl`, `HoverEvent.ShowText` | `new ClickEvent(Action, String)`, `new HoverEvent(Action.SHOW_TEXT, ...)` |
| CompoundTag optional getters, `upgradeChunkTag(tag, -1)` | plain getters, `upgradeChunkTag(dimension, dataStorage, tag, Optional.empty())` |
| `ProfileResolver`, `PlayerSkin.body().texturePath()`, `SkinManager.get` | `ResolvableProfile.resolve()`, `PlayerSkin.texture()`, `getOrLoad` |
| equipment assets, `DataComponents.EQUIPPABLE` | `ArmorItem` material layers, `DyedItemColor.LEATHER_COLOR` |
| `Minecraft.schedule`, `getDeltaTracker()` | `tell`, `getTimer()` |
| `PreparableReloadListener.reload(SharedState, ...)` | 1.21.1 six-argument `reload` |

3D map: tiles are uploaded into `VertexBuffer`s; solid and translucent index ranges are drawn with `glDrawElements` offsets on the shared sequential quad index buffer. The entity pipeline's 0.5 alpha cutout uses a VoxelMap core shader copy (`assets/voxelmap/shaders/core/voxelmap_map_3d.*`, rendertype_entity_cutout with 0.5) loaded through a redirecting `ResourceProvider`, so it works on all loaders. Fog is disabled for the draw, the blocks atlas parameters are restored afterwards.

Not available on 1.21.1 and skipped: baby villager textures (1.21.1 babies use the adult type texture), salmon size variants (scale 1), leaf litter and bush (no dry foliage tint), IME preedit forwarding, widget cursors.

Fabric/NeoForge/Forge APIs: Fabric `ResourceManagerHelper` (builtin pack, `IdentifiableResourceReloadListener` wrapper), `hasPermission(2)` for commands; NeoForge 21.1 `PayloadRegistrar` handlers (bidirectional world id handler checks the flow), `PacketDistributor.sendToServer`, `RegisterClientReloadListenersEvent`, `FMLEnvironment.dist`; Forge 52 EventBus 6 (`IEventBus`, `MinecraftForge.EVENT_BUS.addListener`).

Access: Fabric access widener (named), NeoForge AT with Mojang names, Forge AT with SRG names (from `mcp.zip` of 1.21.1). `Biome.climateSettings` stays private on NeoForge/Forge (NeoForge's coremod requires it).

## Build

Minecraft 1.21.1, Loom 1.7.3 with `mixin.useLegacyMixinAp = false` (tiny-remapper remaps the mixin annotations in `remapJar`; the AP refmap was not referenced), ModDevGradle 2.0.32-beta, ForgeGradle 6.0.29 (6.0.47 fails on Gradle 8.10.2 with "project services has been closed"), Gradle 8.10.2 (Loom 1.7 does not run on 8.11+), Forge 52.1.20 (recommended), NeoForge 21.1.65, Fabric loader 0.16.5, Fabric API 0.105.0+1.21.1, Shadow 8.3.9, Java 21. Mod Menu 11.0.3, GeckoLib `geckolib-common-1.21.1:4.7.3` (the used API is identical in 4.6.6 and 4.9.6), Alex's Mobs `2.3.0+1.21.1-neoforge` (compile only), Paper API pinned to the timestamped snapshot `1.21.1-R0.1-20250328.161643-128` (published with the final stable server build 133; Paper has no versioned 1.21.1 API builds).

Release name `1.21-1.17.0` (`fullVersion`): the update checker compares segments, and `1.21.1-1.17.0` would sort before the existing `1.21-1.13.1` (`1,21,1,1` < `1,21,1,13`). Metadata allows only 1.21.1: Fabric `"minecraft": "1.21.1"`, Forge `[1.21.1]` with Forge `[52,)`, NeoForge `[1.21.1]` with NeoForge `[21.1.0,)`. `pack.mcmeta` files use `pack_format` 34.

## VoxelConfig

Worktree `/home/tobi/Documents/git/VoxelConfig-1.21.1`, branch `backport/1.21.1` on top of VoxelConfig `backport/1.21.11`, published as `de.voxelmap:voxelconfig-mc1.21.1:1.0.2` (`./gradlew publishToMavenLocal`, JDK 21, Loom 1.13). Changes: int/double input callbacks, fixed-height list rows (group rows keep their 24 pixel box), `Screen.font`. The inlined Enter key codes are the GLFW values 257/335, correct for 1.21.1. CI checks out VoxelConfig at `ref: backport/1.21.1`; shading and relocation as on master.

## Toolchain

- JDK 21 (`JAVA_HOME=~/.gradle/jdks/eclipse_adoptium-21-amd64-linux.2`).
- `./gradlew build` builds all loaders into `build/libs` and runs the unit tests (63 + 30).
- Minecraft 1.21.1 sources: `genSourcesWithVineflower` in the VoxelConfig worktree.

## Test setup

As on 1.21.11 (Fabric dev server seed 1234567, explore over RCON, end with a `kick`, clients in headless gamescope on the GPU, keys through the Xwayland display). The Xwayland keymap follows the system layout, so the zoom key Z is sent as keysym `y`. Forge dev: a world copy without entities avoids the Forge dev crash "Can not retrieve LootModifierManager" when a mob dies on the first tick. Production: Fabric loader 0.16.5, Fabric API 0.105.0+1.21.1 and `build/libs/voxelmap-fabric-1.21-1.17.0.jar` in `mods/`.

### Backport test notes (Dec 2026)

- Quick Play cannot create a world, and a world from another version or loader stops on the upgrade or missing data pack prompt. Run it once through the Fabric dev server (`fabric/run-server`, `--args="--nogui --forceUpgrade"`, `stop` on stdin) and copy the result to `fabric/run/saves`. For Forge/NeoForge copies, set `Data.DataPacks` in `level.dat` to `{Enabled:["vanilla"],Disabled:[]}` (nbtlib).
- The autotest takes no minimap shot. For one, add a temporary, uncommitted `shot("minimap");` after `opened = true;` in `Map3DAutotest.tick` and create `<out>/screenshots` beforehand (1.21.1 and older do not create it).
- Never send keys with XTest, xdotool or python-xlib: Xwayland forwards XTest through the libei portal, and KDE then asks the user for remote input control on the real desktop.
- A client can hang at shutdown in `GlFence.awaitCompletion` after gamescope restarts its Xwayland; the screenshots are already written then, so kill the client tree.
- ForgeGradle 6 names the Forge run task `Client`: `./gradlew :forge:Client --args="..."` (`runClient` does not exist).
