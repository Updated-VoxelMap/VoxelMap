# VoxelMap 1.19.2 porting notes

Branch `backport/1.19.2`, based on `origin/archive/1.19.1` (2c866aa9, 2022-09-10). Ported from `backport/1.20.1` (9b9aa845, adaptations in 94287aa8..d1c72487), which carries master fd537b2f (26.3, VoxelMap 1.17.0).

## Base

There is no `archive/1.19.2` branch and there are no 1.19.x tags. The newest 1.19.2 release on Modrinth is `1.19.1-2-1.11.10` (Fabric only, game versions 1.19.1 and 1.19.2). `origin/archive/1.19.1` builds exactly that version (`mod_version=1.19.2-1.11.10`, Minecraft 1.19.2, yarn) and ends with the world id and settings channel work it shipped with. `archive/1.19` is still on 1.19 (`1.19-1.11.7`), `archive/1.19.3` and `archive/1.19.4` are on newer versions. The old base is a single-loader yarn project; the first commit replaces its build with the multi-loader layout of the newer branches.

## Approach

As on 1.20.1: the topic commits contain master's files, build and metadata files carry the 1.19.2 values directly in the first commit, and all 1.19.2 differences are in the adaptation commits. Each adaptation commit contains both layers per topic (master to 1.20.1 and 1.20.1 to 1.19.2), the stand-ins of 1.21.1 and 1.20.1 are kept unchanged where 1.19.2 has the same API. New stand-ins for APIs that 1.19.2 lacks:

| stand-in | replaces |
| --- | --- |
| JOML (`org.joml`, 1.10.5) | Minecraft 1.19.2 does not ship JOML. It is shaded and relocated to `com.mamiyaotaru.voxelmap.shadow.joml` like VoxelConfig, so master's `Matrix4f`, `Matrix4fStack`, `Vector*` code stays unchanged; `rendering.JomlMath` converts to `com.mojang.math` types where Minecraft APIs are called (projection, shader uniforms, light directions, PoseStack loads) |
| `rendering.Axis` | `com.mojang.math.Axis` (1.19.3), returns JOML quaternions |
| `rendering.GuiPoseStack` | a `PoseStack` that also accepts JOML quaternions and matrices, so `graphics.pose().mulPose(Axis...)` stays unchanged |
| `gui.overridden.GuiGraphics` | `GuiGraphics` (1.20). Wraps a `PoseStack` and draws immediately through `Font`, `GuiComponent` and `Screen.renderTooltip`; scissor rectangles are stacked and intersected |
| `gui.overridden.Button`, `EditBox`, `AbstractSliderButton`, `VoxelMapWidget` | the 1.19.3+ widget API: `getX/getY/setX/setY/setPosition`, `Button.builder`, `DEFAULT_NARRATION`, `renderWidget(GuiGraphics)`, `renderString`, public `setFocused(boolean)`, `setTooltip`, `EditBox.setHint`. `Button.OnPress` receives the stand-in `Button`. `VoxelMapWidget` is the base of VoxelMap's own widgets (`AbstractColorPicker`, `EntityTypeDialog`); references typed as `AbstractWidget` stay vanilla |
| `gui.overridden.Tooltip`, `TooltipRenderUtil` | widget tooltips (1.19.3) and the 1.20 tooltip background. Hovered widgets queue their tooltip, `GuiScreenMinimap` draws it after the screen |
| `gui.overridden.Focus` | `GuiEventListener.setFocused(boolean)` (1.19.4); `EditBox.setFocus` or `changeFocus` |
| `GuiScreenMinimap` background, `MenuStyle` list shade and separators | as on 1.20.1: `shaders/post/menu_blur.json` blurs the main target before the screen draws (the GUI draws immediately on 1.19.2, so nothing is pending), the list separators are drawn after the list scissor is released |
| `VoxelMapSelectionList` scissor | 1.20 lists clip their rows; 1.19.2 lists rely on the dirt top and bottom masks, which VoxelMap turns off, so the stand-in clips the list itself |
| `GuiScreenMinimap.render(PoseStack)`, `added()` | the screen entry point: begins the cursor frame, draws the background, calls `render(GuiGraphics)`, draws the queued tooltip and applies the cursor (1.20.1 did this in `MixinScreen.renderWithTooltip`, which 1.19.2 lacks). `added()` is called from `Minecraft.setScreen`. `setFocused` focuses and unfocuses edit boxes as 1.19.4+ screens do |

## API mapping (1.20.1 -> 1.19.2)

| 1.20.1 | 1.19.2 |
| --- | --- |
| `BuiltInRegistries.X`, `Registries.X` | `Registry.X`, `Registry.X_REGISTRY` |
| `Entity.level()` | `Entity.level` |
| JOML `PoseStack`, `VertexConsumer.vertex(Matrix4f)` | `com.mojang.math` types; GUI render states hold a Mojang `Matrix4f` |
| `RenderSystem.setProjectionMatrix(matrix, VertexSorting)` | `setProjectionMatrix(matrix)`; `ProjectionType` has no sorting |
| `VertexBuffer(Usage.STATIC)` | `VertexBuffer()` |
| `ShaderInstance.GLINT_ALPHA` | none |
| `Font.drawInBatch(..., DisplayMode, ...)` | `drawInBatch(..., boolean seeThrough, ...)` |
| `Screen.renderWithTooltip`, `Renderable.render(GuiGraphics)`, `renderWidget` | `Screen.render(PoseStack)`, `AbstractWidget.renderButton(PoseStack)`; bridged by the stand-ins |
| `ComponentPath`/`FocusNavigationEvent` tab navigation | `ContainerEventHandler.changeFocus(forward)`; the export panel's bound fields refuse focus unless the custom area is selected |
| `ClientPacketListener.sendCommand/sendChat`, command hooks | `LocalPlayer.commandSigned/chatSigned`; the command hook targets `LocalPlayer.commandSigned` and `commandUnsigned` |
| `getConnection().getServerData()` | `Minecraft.getCurrentServer()` |
| `GuiMessageTag.systemSinglePlayer()` | `GuiMessageTag.system()` |
| `GameNarrator.sayChat` | `sayChatNow` |
| `Component.translatableWithFallback` | `Language.has(key)` check |
| `getLastInputType()` | none, tooltips always follow the mouse |
| `BlockState.isSolid()` | `getMaterial().isSolid()` |
| `LevelLightEngine.lightOnInSection` | `LevelChunk.isClientLightReady()`, set once the client applied the chunk's light data |
| `NativeImage.getPixelsRGBA` (ABGR), `read(byte[])` | `makePixelArray()` (ARGB), `read(InputStream)` |
| `TextureUtil.writeAsPNG(Path, ...)` | `writeAsPNG(String, ...)` |
| `ambientOcclusion().get()` (boolean) | `AmbientOcclusionStatus` |
| `Holder.Reference` from `getHolder` | `Holder` |
| `Rabbit.Variant.EVIL` | `getRabbitType() == Rabbit.TYPE_EVIL` |
| `TropicalFish.Pattern` | int variant: `TropicalFish.getBaseColor(variant)`, `getPatternTextureLocation()` |
| `SkullBlock.Types.PIGLIN` | removed (1.20 head) |
| `TextureAtlasSprite.atlasLocation()` | `atlas().location()` |
| `JsonArray.asList()` (Gson 2.10) | `StreamSupport` over the array (Gson 2.8.9) |
| `Gui.displayScoreboardSidebar(GuiGraphics, ...)`, `BossHealthOverlay.render(GuiGraphics)` | the `PoseStack` versions; the HUD gets a `GuiGraphics` wrapper |
| GeckoLib 4 (`software.bernie.geckolib`) | GeckoLib 3.1 (`software.bernie.geckolib3`): `IGeoRenderer.getGeoModelProvider()`, `GeoModelProvider.getModel(getModelResource(entity))`, `topLevelBones`/`childBones` fields, `BoneSnapshot` fields, `renderCubesOfBone(bone, pose, ...)` |
| Alex's Mobs Continued (bundled Citadel models) | does not exist for 1.19.2; `AlexsMobsMeshSupport` keeps only the multipart check, the original Alex's Mobs 1.21.1 goes through `CitadelMeshSupport` |
| Fabric API 0.92 `registerBuiltinResourcePack(..., Component, ...)`, `sendSuccess(Supplier)` | 0.77 takes the display name as a string, `sendSuccess(Component)` |
| Forge 47 `Pack.readMetaAndCreate`, vanilla `PathPackResources` | Forge 43 `PathPackResources(name, path)`, the repository source builds the pack with its `PackConstructor` |

Not available on 1.19.2 and skipped: Alex's Mobs Continued (only exists for 1.20.1 and later; the original Alex's Mobs 1.21.1 is supported through Citadel), piglin head icons (no piglin head), keyboard-only tooltip display (no last input type), 1.20 nine-slice buttons (1.19.2 buttons are drawn from the two halves of `widgets.png`, so buttons lower than 20 pixels are cut like in vanilla 1.19.2), plus everything 1.20.1 already skipped.

## Build

Minecraft 1.19.2, Java 17, Loom 1.7.3, ForgeGradle 6.0.29 with MixinGradle 0.7.38, Gradle 8.10.2, Forge 43.5.2, Fabric loader 0.16.14, Fabric API 0.77.0+1.19.2, Mod Menu 4.2.0-beta.2, Shadow 8.3.9, JOML 1.10.5 (shaded, relocated), GeckoLib `geckolib-forge-1.19:3.1.40` (compile only), Alex's Mobs `1.21.1` and Citadel `1.12.6` (compile only, Modrinth maven; Citadel for 1.19.2 is not on Modrinth, 1.12.6 has the same model API), Paper API `1.19.2-R0.1-20221206.184705-189`. Forge tasks need `--no-daemon`. The Forge resources unpack the shaded jars without `module-info.class`, otherwise JOML's module descriptor puts the Forge compile into module mode.

Release name `1.19.2-1.17.0`: the update checker compares segments, and `1.19.2-1.17.0` sorts after the existing `1.19.1-2-1.11.10` (`1,19,2` > `1,19,1`). Metadata allows only 1.19.2: Fabric `"minecraft": "1.19.2"`, Forge `[1.19.2]` with Forge `[43,)`. `pack.mcmeta` files use `pack_format` 9. Paper 1.19.2 has the same 32766 byte plugin message limit as 1.20.1. CI checks out VoxelConfig at `backport/1.19.2`.

## VoxelConfig

Worktree `/home/tobi/Documents/git/VoxelConfig-1.19.2`, branch `backport/1.19.2` on top of VoxelConfig `backport/1.20.1`, published as `de.voxelmap:voxelconfig-mc1.19.2:1.0.2`. Changes: `PoseStack` and `GuiComponent` instead of `GuiGraphics`, the 1.19.2 `Button` constructor, widget `x`/`y` fields, tooltips collected during the list render and drawn by the screen, the edit box hint as suggestion text, focus through `setFocus`/`changeFocus`.

## Toolchain

- JDK 21 for Gradle (`JAVA_HOME=~/.gradle/jdks/eclipse_adoptium-21-amd64-linux.2`), JDK 17 toolchain for compiling and running.
- `./gradlew --no-daemon build` builds all loaders into `build/libs` and runs the unit tests (63 + 30).
- Minecraft 1.19.2 sources: `genSourcesWithVineflower` in the VoxelConfig worktree; Forge sources: `forge-1.19.2-43.5.2-sources.jar` in the ForgeGradle cache.
- SRG names for the access transformer: join `client_mappings.txt` and `mcp_config-1.19.2-obf_to_srg.tsrg` from the ForgeGradle cache on the obfuscated names.

## Test setup

As on 1.20.1 (Fabric dev server seed 1234567, RCON 25722, port 25721, Fabric dev client on JDK 17 in headless gamescope on the GPU, keys through the Xwayland display, a dimension hop to save the regions before the LOD shot), except that 1.19.2 has no quick play: the client joins with `--server 127.0.0.1 --port 25721`. The Forge dev client (`./gradlew --no-daemon :forge:Client --args="--server 127.0.0.1 --port 25721 --username VmForge"`) joins the same Fabric server.

## 26.4 fixes (December 2026)

From `snapshot-26.4` e1fca629, cd5dfa81, 4fa32bdc, a738addf: grey modded biome-tinted blocks (tint index 0, default tint instead of -1), per-biome tint of modded blocks in unloaded chunks, the minimap change flag (volatile, cleared before `processChunk`), and the de-duplicated world map chunk queue. Only the unloaded-chunk tint needed an adaptation: `ColorManager.tintFromFakePlacedBlock` builds an anonymous `BlockAndTintGetter` (`getShade`, `getLightEngine`, `getBlockTint(BlockPos, ColorResolver)`, the block getters and `getHeight`/`getMinBuildHeight`) that answers every biome query with the stored biome and calls the `BlockTintSource` stand-in. 26.4's `cardinalLighting()` becomes `getShade(Direction, boolean)`. daff38b0 (3D terrain under overhangs) is waiting for a revised version and is not ported yet.

Client tests are driven only by `Map3DAutotest` (`voxelmap/autotest.properties` in the client run directory): mode `scenario` for the minimap, 2D and 3D shots plus the Nether hop that saves the regions, then mode `zoom` for the zoomed-in and LOD shots (`summary2d.csv` lists the resident LOD tiles), and mode `ui` for the Forge check. Scenario mode walks `saves/map3dtest/data/voxelmap`, so an empty directory must exist when joining a server, and the player must be op for the dimension commands. The Fabric dev server runs in `fabric/run-server`. Never inject keys or mouse input with XTest/xdotool: the DISPLAY inherited by gamescope is the user's desktop, and KWin then asks the user for input control.

Codex reviewed the four commits. Not changed, because 26.4 behaves the same: the unloaded-chunk tint passes the scratch `loopBlockPos` without setting it, a state whose first default tint is -1 is never registered in `biomeTintsAvailable`, and a `setModified(true)` racing between the flag check and the clear in `MapChunk` can still be lost.

## 26.4 follow-ups (December 2026)

- 3D map under overhangs: daff38b0 and 48115462 (`Map3DMesher.exposeOverhangs`, `Dense.raiseSky`, `Dense.updateFirstLit`, `SHADE_SKY` = 8). Applied unchanged.
- Small fixes eb7b7288, f86a1ae0, 22f7c021, d91c4ab4: the unloaded-chunk tint uses the block's own position; modded blocks with a tint source (`BlockTintSource.get(state, 0) != null`) are marked biome-tinted even when their default tint is white; the minimap change flag is an `AtomicBoolean` cleared with `getAndSet(false)`; `Map.isChunkLive` returns false on `ArrayIndexOutOfBoundsException` while the client chunk cache resizes.
- Test: a temporary island-over-ocean hook in `Map3DAutotest` (mode `island`, never committed) builds a stone/magenta/water ocean with an orange slab at y 110 to 113 around 5000,5000 and shoots the 3D map. Check without looking at the image: inside the island's bounding box on screen, the non-island pixels must not be near-black. Run one client at a time: several clients plus servers pushed the shared cgroup over `memory.high` and the throttled clients hung until their timeout.
- Codex review of the follow-ups: not changed because 26.4 does the same: the overhang sweep only sees its tile plus a one-chunk border, so a very wide overhang can end at a tile seam; `meshFluid` checks sky light only in the cell above; a valid white tint from a newly tracked modded block takes the unloaded-chunk path.
