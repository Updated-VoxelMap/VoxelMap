# VoxelMap 1.16.5 porting notes

Branch `backport/1.16.5`, based on `origin/archive/1.17` (aeef6f7b, 1.17.1-1.10.16). Ported from `backport/1.18.2` (59165bda, adaptations in ea51b453..55dd0fae plus 82e68076 and 92773c1f), which carries master fd537b2f (26.3, VoxelMap 1.17.0). The notes of 1.18.2 and 1.19.2 describe the master -> 1.20.1 -> 1.19.2 -> 1.18.2 layers and their stand-ins; all of it applies here, this file only adds the 1.18.2 -> 1.16.5 layer.

## Base

There is no 1.16.x history in origin: no `archive/1.16*` branch, no 1.16 tag, and master starts with the 1.17.1 "Initial commit" (655d9f62). VoxelMap-Updated never published a 1.16.x file on Modrinth; its oldest release is `1.17.1-1.10.16`. The closest history is `origin/archive/1.17` (655d9f62 plus "Remove Licens"), which builds `1.17.1-1.10.16`, so the branch starts there. The first commit replaces its single-loader yarn build with the multi-loader layout.

## Approach

As on 1.18.2: the content commits are 1.18.2's commits unchanged (master's files), build and metadata files carry the 1.16.5 values in the first commit, and every 1.16.5 difference is folded into the four topic "Adapt ..." commits, each holding all layers of its topic. "Draw 26.3-style screen backgrounds" and "Fix stacked world map hover tooltip" are cherry-picked from 1.18.2 (the screen keeps the renderables list of the 1.16.5 stand-in).

Java 8: Forge 36 and the 1.16.5 launcher run on Java 8, so everything compiles with javac 17, `--release 8` and the GTNH Jabel plugin (`com.github.GTNewHorizons:jabel-javac-plugin:1.0.2-GTNH`, like the legacy branches). Records carry `@Desugar`; `sealed` and Java 9+ APIs are replaced (`List.of`/`Set.of`/`Map.of` -> Guava `Immutable*`, `Map.ofEntries` -> `ImmutableMap.builder`, `readAllBytes` -> `ByteStreams.toByteArray`, `HexFormat` -> `BaseEncoding.base16().lowerCase()`, `isBlank` -> `trim().isEmpty()`, `Optional.isEmpty` -> `!isPresent()`, `Thread.onSpinWait` -> `Thread.yield`, ranged `Arrays.equals` -> `ByteBuffer.wrap(...).equals`, `java.net.http` -> `HttpURLConnection`, `ByteArrayOutputStream.writeBytes` -> `write(b, 0, len)`). Unit tests compile with `--release 17` and without Jabel. server-common compiles against Guava 21 and Gson 2.8.0, which every 1.16.5 platform ships (no `JsonParser.parseReader`, `JsonObject.keySet/isEmpty`).

Build: Forge 1.16.5 with the official channel keeps MCP class names (`MatrixStack`, `util.math.BlockPos`), so ForgeGradle cannot compile the Mojang-named common sources. The whole build uses Architectury Loom 1.7.416 instead of Fabric Loom and ForgeGradle (`forge/gradle.properties` sets `loom.platform=forge`); Forge compiles the common sources with full Mojang names, generates the SRG refmap (`voxelmap-forge-forge-refmap.json`, injected into both mixin configs) and converts the access widener into the access transformer, so there is no hand-written `accesstransformer.cfg`.

New stand-ins and replacements:

| 1.16.5 code | replaces |
| --- | --- |
| `RenderPipeline` fixed-function setup | 1.17+ core shaders: texturing from the vertex format, alpha test (0 for GUI, 0.1 entity, 0.5 3D map), smooth shading, `Lighting.turnBackOn` for entity and 3D pipelines; GL modes instead of `VertexFormat.Mode` |
| `Map3DRenderer`, `Map3DMesher.vertex` | the `voxelmap_map_3d` core shader: the shader's two-light diffuse term (world-space normals, 0.6 power, 0.4 ambient) is baked into the vertex colors when the tile is meshed; tile VBOs are drawn as `GL_QUADS` with `turnOnLightLayer` and the 3D lightmap bound on unit 2, the overlay unit, alpha cutout 0.5 and fog off |
| `EntityMeshRenderer.drawLayer` | `setShaderColor` per layer: the color array is disabled and the layer color set as current color |
| `RenderUtils.setupProjectionMatrix` | the 1.17 model view stack and projection setter: GL projection/model view stacks |
| `RenderUtils.getTexture` | 1.17 `TextureManager.getTexture`, which registers a missing `SimpleTexture` |
| `JomlMath.toMojang` / `load` | `Matrix4f.load`: widened `m00..m33`, Mojang copies via `setIdentity` + `multiply` |
| `MeshData`, `ByteBufferBuilder` | read the pending `vertexCounts` draw state; 1.16 buffers are Java direct buffers, nothing to free |
| `GuiPoseStack.setIdentity` / `mulPoseMatrix` | `PoseStack.setIdentity` / `mulPoseMatrix` (1.17) |
| `SubmitPass.DisplayMode`, `drawInBatch8xOutline` | `Font.DisplayMode` and the 1.17 outline text |
| `GuiScreenMinimap` renderables, `addRenderableWidget`, `removeWidget`, `clearWidgets` | the 1.17 screen widget lists; 1.16 screens only draw `buttons` |
| `ModelPartAccess` + `MixinModelPart` | named model children and `PartPose`: children list and the position of the first `setPos` |
| `forge/PathResourcePack` | Forge 40 `PathResourcePack` |

## API mapping (1.18.2 -> 1.16.5)

| 1.18.2 | 1.16.5 |
| --- | --- |
| `level.getMinBuildHeight()` | 0 |
| `RenderSystem.setShader/setShaderTexture/setShaderColor` | fixed function, `TextureManager.bind`, `RenderSystem.color4f` |
| `RenderSystem.assertOnRenderThread()` | `assertThread(RenderSystem::isOnRenderThread)` |
| `GlStateManager.getBoundFramebuffer()` | `glGetInteger(GL_FRAMEBUFFER_BINDING)` |
| `RenderTarget(useDepth)` | `RenderTarget(w, h, useDepth, onOsx)`; `VoxelMapRenderTarget` skips the buffers the super constructor would create |
| `VertexBuffer()` + `drawWithShader` | `VertexBuffer(format)`, `setupBufferState(0)`, `draw(matrix, mode)` |
| `VertexConsumer.color(int)` | `color(r, g, b, a)` |
| `LightTexture.FULL_BRIGHT` | `LightTexture.pack(15, 15)` |
| `HierarchicalModel`, `getChild`, `LayerDefinitions`, `SkullModelBase`, `CubeDeformation` | see the radar commit: `HeadedModel`, list parts, widened head fields, `new SlimeModel<>(0)`, `new HumanoidModel<>(1.0F)`, `SkullModel`/`HumanoidHeadModel`/`DragonHeadModel` |
| `OwnableEntity` | `TamableAnimal` |
| `Rabbit.TYPE_EVIL` | 99 |
| `ItemStack.is`, `SkullBlockEntity.TAG_SKULL_OWNER`, `updateGameprofile(profile, callback)` | `getItem() ==`, `"SkullOwner"`, synchronous `updateGameprofile` on the background executor |
| `Holder`, `getHolder`, `getBiome(pos).value()` | `getOptional`, `getBiome(pos)` |
| `Style.withColor(int)` | `withColor(TextColor.fromRgb(int))` |
| `NarrationElementOutput`, `updateNarration` | none |
| `InputConstants.KEY_*`, `MOUSE_BUTTON_*` | `GLFW.GLFW_KEY_*`, `GLFW_MOUSE_BUTTON_*` |
| `Mth.DEG_TO_RAD` | `(float) Math.PI / 180.0F` |
| `isHoveredOrFocused()` | `isHovered()` (vanilla) / stand-in `isHoveredOrFocused` |
| `LevelChunk.isClientLightReady()` | the published (not only queued) block light data of the chunk's highest section exists (widened `LayerLightEngine.storage` and `LayerLightSectionStorage.getDataLayer`). Light packets arrive before the chunk and block and sky light of one packet are applied in the same `runUpdates`; sky sections at full light have no data layer, so sky light cannot be checked the same way |
| `Camera.getLeftVector()` | widened `left` |
| `GameRenderer.getDepthFar()` | `getRenderDistance() * 4` |
| `ClientLevelData.getHorizonHeight(level)` | `getHorizonHeight()` |
| `Block.shouldRenderFace(state, getter, pos, dir, neighborPos)` | four arguments |
| `Screenshot.grab(dir, name, target, callback)` | with window width and height |
| `TextureUtil.writeAsPNG` | `NativeImage.downloadTexture` + `writeToFile` |
| `ChunkStorage.upgradeChunkTag(..., Optional)`, `ServerChunkCache.tick(supplier, bool)`, `DimensionType.getStorageFolder(key, Path)` | 3 arguments, 1 argument, `File` |
| GeckoLib 3.0.57 `renderers.geo.IGeoRenderer`, `RenderUtils.prepMatrixForBone` | 3.0.106: Forge `renderers.geo`, Fabric `renderer.geo` (found by name, called reflectively), `translate/moveToPivot/rotate/scale/moveBackFromPivot` |
| Citadel `basic.BasicEntityModel` | `AdvancedEntityModel` (Citadel 1.8.1), reflective |
| Fabric API 0.77 (`fabric-api` id), `registerBuiltinResourcePack(id, container, name, type)`, `listener.getPlayer()` | 0.42 (`fabric` id), without display name, `listener.player` |
| Forge 40 `net.minecraftforge.network`, `ServerStartingEvent`, `ConfigGuiHandler`, `RegisterClientReloadListenersEvent`, `AddPackFindersEvent` | Forge 36 `net.minecraftforge.fml.network`, `FMLServerStartingEvent`, `ExtensionPoint.CONFIGGUIFACTORY`, `ReloadableResourceManager.registerReloadListener` and `PackRepository.addPackFinder` at mod construction |

World height, files and formats: 1.16.5 regions, LOD tiles, waypoints and settings use the same names, palettes (flattened 1.16 block and biome names) and layouts as 26.3. The singleplayer region backfill of `CachedRegion.loadAnvilData` checks for the pre-1.18 `Level`/`Sections` chunk NBT, so it never loads anything on 1.18+ and 26.3. 1.16 chunks still have that layout and it would load saved chunks into the integrated server and tick its chunk cache from a worker thread, so it is removed to behave like 26.3.

Not available on 1.16.5 and skipped: the 3D map fog (fixed-function fog is turned off, the shader had fog disabled too), named model children for modded entity models (the fallback draws the whole model), pack display names on Fabric (Fabric API 0.42), plus everything 1.18.2 already skipped. Mobs added after 1.16 (axolotl, goat, glow squid and later) do not exist; their icon configs stay unused.

## Build

Minecraft 1.16.5, Java 8 bytecode, Architectury Loom 1.7.416 (Fabric and Forge), Gradle 8.10.2, Forge 36.2.42, Fabric loader 0.16.14, Fabric API 0.42.0+1.16, Mod Menu 1.16.23, Shadow 8.3.9, JOML 1.10.5 (shaded, relocated), GeckoLib 3.0.106 (Forge `geckolib-forge-1.16.5` for Forge, Fabric `geckolib-fabric-1.16.5` for common; its `GeoProjectilesRenderer` is stripped before remapping because Mojang names give it two `getTextureLocation` methods), Paper API `com.destroystokyo.paper:paper-api:1.16.5-R0.1-SNAPSHOT`, Jabel 1.0.2-GTNH. Forge has a Java 8 toolchain, compiles with javac 17.

Release name `1.16.5-1.17.0`: no 1.16.x VoxelMap-Updated release exists; it sorts after old 1.16.x names like `1.16.5-1.10.x`. Metadata allows only 1.16.5: Fabric `"minecraft": "1.16.5"` and `"fabric": ">=0.42.0"`, Forge `[1.16.5]` with Forge and loader `[36,)`. `pack.mcmeta` files use `pack_format` 6. CI checks out VoxelConfig at `backport/1.16.5` and installs JDK 8 too.

## VoxelConfig

Worktree `/home/tobi/Documents/git/VoxelConfig-1.16.5`, branch `backport/1.16.5` on top of VoxelConfig `backport/1.18.2`, published as `de.voxelmap:voxelconfig-mc1.16.5:1.0.2` (`./gradlew publishToMavenLocal`). Changes: Java 8 bytecode with Jabel, `addButton`/`addWidget` and a manually rendered options list, no narration, GLFW key constants, log4j instead of slf4j.

## Toolchain

- JDK 21 for Gradle (`JAVA_HOME=~/.gradle/jdks/eclipse_adoptium-21-amd64-linux.2`), JDK 17 compiler, JDK 8 (`~/.gradle/jdks/temurin-8-amd64-linux.2`) for running.
- `./gradlew --no-daemon build` builds all loaders into `build/libs` and runs the unit tests (64 + 30).
- Minecraft 1.16.5 sources: `genSourcesWithVineflower` in the VoxelConfig worktree.

## Review

Codex reviewed the 1.18.2 -> 1.16.5 diff once. Fixed: the region backfill (see above), the light readiness check accepted queued, not yet applied light packets, the fixed-function 3D map lighting moved with pan and zoom (light directions were transformed with w = 1 and normals scaled by the view), and `PathResourcePack` threw `UnsupportedOperationException` instead of `FileNotFoundException` for missing files in the mod jar. Not changed: GL state left by `RenderPipeline.clear` (alpha test enabled with the default function, flat shading, lighting off; vanilla 1.16 render types set these themselves), the off-thread `SkullBlockEntity.updateGameprofile` (it only touches `GameProfileCache` for player heads without a complete profile, which 1.16 servers fill in), Y = 0 waypoints using the unknown-height fallback (master does the same at the minimum build height) and animated child rotations in radar icons (1.16 has no baked default pose; only positions are reset).

## Test setup

Fabric dev server (seed 1234567, port 25761, RCON 25762) and the Fabric dev client both on Java 8, client in headless gamescope on the GPU. 1.16.5 disables multiplayer when the privileges request returns 401 for the fake access token, so the client gets `--proxyHost 127.0.0.1 --proxyPort 9`: authlib cannot connect, falls back to offline social interactions and `--server` works. Waypoints file `voxelmap/127.0.0.1~colon~25761.points`, Nether hop before the LOD shots.

The Architectury Loom Forge dev client of 1.16.5 crashes in vanilla model baking (`NoSuchMethodError Transformation.func_227987_b_`), so Forge is tested with the release jar in a real Forge 36.2.42 client installed by the Forge installer (`--installClient`), launched through `cpw.mods.modlauncher.Launcher` on Java 8 with the vanilla libraries from the version JSON.

## 26.4 fixes (December 2026)

From `snapshot-26.4` e1fca629, cd5dfa81, 4fa32bdc, a738addf: grey modded biome-tinted blocks (tint index 0, default tint instead of -1), per-biome tint of modded blocks in unloaded chunks, the minimap change flag (volatile, cleared before `processChunk`), and the de-duplicated world map chunk queue. Only the unloaded-chunk tint needed an adaptation: `ColorManager.tintFromFakePlacedBlock` builds an anonymous `BlockAndTintGetter` (`getShade`, `getLightEngine`, `getBlockTint(BlockPos, ColorResolver)` and the block getters; 1.16.5 has no `LevelHeightAccessor`, so there is no height override) that answers every biome query with the stored biome and calls the `BlockTintSource` stand-in. 26.4's `cardinalLighting()` becomes `getShade(Direction, boolean)`. daff38b0 (3D terrain under overhangs) is waiting for a revised version and is not ported yet.

Client tests are driven only by `Map3DAutotest` (`voxelmap/autotest.properties` in the client run directory): mode `scenario` for the minimap, 2D and 3D shots plus the Nether hop that saves the regions, then mode `zoom` for the zoomed-in and LOD shots (`summary2d.csv` lists the resident LOD tiles), and mode `ui` for the Forge check. Scenario mode walks `saves/map3dtest/data/voxelmap`, so an empty directory must exist when joining a server, and the player must be op for the dimension commands. The Fabric dev server runs in `fabric/run-server`. Never inject keys or mouse input with XTest/xdotool: the DISPLAY inherited by gamescope is the user's desktop, and KWin then asks the user for input control.

Codex reviewed the four commits. Not changed, because 26.4 behaves the same: the unloaded-chunk tint passes the scratch `loopBlockPos` without setting it, a state whose first default tint is -1 is never registered in `biomeTintsAvailable`, and a `setModified(true)` racing between the flag check and the clear in `MapChunk` can still be lost.
For the Forge check of December 2026 the client was rebuilt from scratch: the Forge installer's `--installClient` into a scratch directory with an empty `launcher_profiles.json`, vanilla libraries from Loom's `minecraft-info.json`, assets from Loom's cache with the index copied to `indexes/1.16.json`; the release jar goes into `mods` and `voxelmap/autotest.properties` (mode `ui`) into the game directory.

## 26.4 follow-ups (December 2026)

- 3D map under overhangs: daff38b0 and 48115462 (`Map3DMesher.exposeOverhangs`, `Dense.raiseSky`, `Dense.updateFirstLit`, `SHADE_SKY` = 8). Applied unchanged.
- Small fixes eb7b7288, f86a1ae0, 22f7c021, d91c4ab4: the unloaded-chunk tint uses the block's own position; modded blocks with a tint source (`BlockTintSource.get(state, 0) != null`) are marked biome-tinted even when their default tint is white; the minimap change flag is an `AtomicBoolean` cleared with `getAndSet(false)`; `Map.isChunkLive` returns false on `ArrayIndexOutOfBoundsException` while the client chunk cache resizes.
- Test: a temporary island-over-ocean hook in `Map3DAutotest` (mode `island`, never committed) builds a stone/magenta/water ocean with an orange slab at y 110 to 113 around 5000,5000 and shoots the 3D map. Check without looking at the image: inside the island's bounding box on screen, the non-island pixels must not be near-black. Run one client at a time: several clients plus servers pushed the shared cgroup over `memory.high` and the throttled clients hung until their timeout.
- Codex review of the follow-ups: not changed because 26.4 does the same: the overhang sweep only sees its tile plus a one-chunk border, so a very wide overhang can end at a tile seam; `meshFluid` checks sky light only in the cell above; a valid white tint from a newly tracked modded block takes the unloaded-chunk path.
