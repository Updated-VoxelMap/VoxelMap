# VoxelMap 1.21.11 porting notes

Branch `backport/1.21.11`, based on 8b4c4ca4 ("bump version, update translations"), the commit released on Modrinth as `1.21.11-1.16.6`. Ported from `backport/26.1` (186383af), which carries master fd537b2f (26.3, VoxelMap 1.17.0).

## Base

8b4c4ca4 is the last released 1.21.11 state. `origin/archive/1.21.11` (= `merge/1.21.11_Cancelled_Large_Refactoring`) contains it, but adds 87 unreleased commits of the cancelled refactoring line on top. The local branch `1.21.11` stops at the `1.21.11-1.16.5` release (5052b762, tag `v1.21.11-1.16.5`), `1.21.11_Forge` and the other `1.21.11_*` branches and `merge/1.21.11_*` remotes are older feature branches. The archive is still useful as an API reference for 1.21.11.

## Approach

The topic commits contain master's files, the same blobs as the topic commits on `backport/26.1` and `backport/26.2`. All 1.21.11 API differences (from master, so including the 26.x differences already mapped on 26.1) are in the single commit "Adapt to the Minecraft 1.21.11 rendering, model and GUI APIs". Build and metadata files carry the 1.21.11 values directly in the first commit. Cherry-picks from master apply cleanly outside the files listed below.

## API mapping (26.1 -> 1.21.11)

1.21.11 is the last obfuscated version. The code uses the official Mojang names (Loom `officialMojangMappings()`, ForgeGradle `official` channel); 1.21.11 already uses `Identifier`, not `ResourceLocation`, and already has the reorganised model packages (`net.minecraft.client.model.animal.*`, `monster.*`, ...).

| 26.1 | 1.21.11 |
| --- | --- |
| `GuiGraphicsExtractor` | `GuiGraphics` |
| `extractRenderState`, `extractContent(s)`, `extractWidgetRenderState`, `extractMenuBackground(Texture)`, `extractBlurredBackground`, `extractTransparentBackground` | `render`, `renderContent(s)`, `renderWidget`, `renderMenuBackground(Texture)`, `renderBlurredBackground`, `renderTransparentBackground` |
| `graphics.text`, `centeredText`, `textWithWordWrap`, `outline` | `drawString`, `drawCenteredString`, `drawWordWrap`, `renderOutline` |
| `TooltipRenderUtil.extractTooltipBackground` | `renderTooltipBackground` |
| `net.minecraft.client.renderer.state.gui.GuiElementRenderState`, `guiRenderState.addGuiElement` | `net.minecraft.client.gui.render.state.GuiElementRenderState`, `submitGuiElement` |
| `net.minecraft.client.renderer.state.level.CameraRenderState` | `net.minecraft.client.renderer.state.CameraRenderState` |
| `gameRenderer.getGameRenderState().levelRenderState` | `gameRenderer.getLevelRenderState()` |
| `gameRenderer.lightmap()` | `gameRenderer.lightTexture().getTextureView()` |
| `getBossOverlayWorldDarkening`, `computeFogColor(..., Vector4f)` | `getDarkenWorldAmount`, `computeFogColor(...)` returning the color |
| `Camera.depthFar` | `GameRenderer.getDepthFar()` |
| `Camera.alignWithEntity(float)` (mixin target) | `Camera.setup(Level, Entity, boolean, boolean, float)` |
| `Gui.extractBossOverlay` (mixin target), scoreboard ordinal 5 / local 4 | `Gui.renderBossOverlay`, ordinal 6 / local 5 (one extra `int` local) |
| `LevelRenderer.renderLevel(..., CameraRenderState, Matrix4fc, ..., ChunkSectionsToRender)` | `renderLevel(..., Camera, Matrix4f modelView, Matrix4f projection, Matrix4f cullingProjection, GpuBufferSlice, Vector4f, boolean)` |
| `FeatureRenderDispatcher(storage, ModelManager, ..., font, GameRenderState)` | `FeatureRenderDispatcher(storage, BlockRenderDispatcher, ..., font)` |
| `Projection` + `ProjectionMatrixBuffer` | `CachedOrthoProjectionMatrixBuffer` / `CachedPerspectiveProjectionMatrixBuffer`, behind master's `CachedProjectionMatrixBuffer` API |
| `withDepthStencilState(new DepthStencilState(CompareOp.X, write))` | `withDepthTestFunction(DepthTestFunction.X)` + `withDepthWrite(write)` |
| `CompareOp.LESS_THAN_OR_EQUAL` | `DepthTestFunction.LEQUAL_DEPTH_TEST` |
| `CompareOp.ALWAYS_PASS` | `DepthTestFunction.NO_DEPTH_TEST` + `withDepthWrite`. GL disables depth writes together with the depth test, so `MixinGlCommandEncoder` re-enables the test with `GL_ALWAYS` for VoxelMap pipelines that declare `NO_DEPTH_TEST` with depth writes (the `*_ANY_DEPTH` waypoint/stencil pipelines keep writing depth as on 26.1) |
| `withColorTargetState(new ColorTargetState(blend[, WRITE_COLOR]))` | `withBlend(blend)` [+ `withColorWrite(true, false)`] |
| `RenderPipelines.GUI_SNIPPET` public | private, opened by access widener / transformers |
| `getModelManager().getBlockStateModelSet()`, `.get(state)`, `getParticleMaterial(state).sprite()`, `missingModel().particleMaterial().sprite()` | `getBlockRenderer().getBlockModelShaper()`, `getBlockModel(state)`, `getParticleIcon(state)`, `getModelManager().getMissingBlockStateModel().particleIcon()` |
| `block.dispatch.BlockStateModelPart`, `block.dispatch.BlockStateModel` | `block.model.BlockModelPart`, `block.model.BlockStateModel` |
| `resources.model.geometry.BakedQuad`, `quad.materialInfo().tintIndex()/isTinted()` | `block.model.BakedQuad`, `quad.tintIndex()/isTinted()` |
| `VertexConsumer.putBakedQuad(pose, quad, QuadInstance)` | `putBulkData(pose, quad, r, g, b, a, light, overlay)` |
| `DefaultVertexFormat.ENTITY` | `DefaultVertexFormat.NEW_ENTITY` |
| `FluidModel` (`getFluidStateModelSet()`, `stillMaterial()`, `tintSource()`) | `util.FluidModel`: `ModelBakery.WATER_STILL`/`LAVA_STILL` through the atlas manager, water tinted with `BiomeColors.getAverageWaterColor`, the missing sprite for other fluids, matching 26.1's `FluidStateModelSet` |
| `BlockColors.getTintSource(state, index)` / `BlockTintSource.color`, `colorInWorld` | `util.BlockTintSource`: `MixinBlockColors` records every `BlockColors.register` call, so "has a tint" stays exact on Fabric, Forge (which swaps the `IdMapper` for a holder map) and NeoForge. Water and bubble columns get a white tint like 26.1's `waterParticles()` (1.21.11 tints them with the biome water colour in world), so live water still falls back to the stored biome data |
| `BlockAndTintGetter.cardinalLighting()` (abstract, `ColorManager.tintFromFakePlacedBlock` stand-in) | `getShade(Direction, boolean)`, delegated to the client level |
| `ChatComponent.addClientSystemMessage` | `addMessage(message, null, GuiMessageTag.systemSinglePlayer())` |
| `LightCoordsUtil` | `LightTexture` (`pack`, `block`, `sky`, `FULL_BRIGHT`) |
| `BlockState.getLightDampening()` | `getLightBlock()` |
| `ChunkPos.x()`, `z()` | fields `x`, `z` |
| `StateHolder.getValues()` stream of `Property.Value` | `Map<Property<?>, Comparable<?>>`; `LevelChunkColumnSource.stateName` builds the same `name=value` string |
| `CardinalLighting.Type.NETHER` | `DimensionType.CardinalLightType.NETHER` |
| `MipmapGenerator.generateMipLevels(..., Transparency)` | no transparency argument (the strategy is fixed to `MEAN`) |
| `PreeditEvent` / `GuiEventListener.preeditUpdated` (IME preedit) | does not exist; the forwarding override in `GuiMinimapOptions` is dropped |
| Fabric API `PayloadTypeRegistry.clientboundPlay/clientboundConfiguration/serverboundPlay/serverboundConfiguration` | `playS2C`, `configurationS2C`, `playC2S`, `configurationC2S` |
| Fabric API `ServerEntityLevelChangeEvents.AFTER_PLAYER_CHANGE_LEVEL` | `ServerEntityWorldChangeEvents.AFTER_PLAYER_CHANGE_WORLD` |
| Fabric API `ResourceLoader.registerReloadListener` | `registerReloader` |
| Forge `ModList.isLoaded(...)` (static) | `ModList.get().isLoaded(...)` |
| GeckoLib 5.5 `com.geckolib.*`, `BakedGeoModel.isMissingno()` | GeckoLib 5.4 `software.bernie.geckolib.*`; a missing model is `null` |
| Java 25: unnamed lambda parameters `_`, `Deflater/Inflater.close()` | Java 21: named `ignored` parameters, `end()` |
| `core/entity.vsh` samples the lightmap with clamped normalised coordinates | 1.21.11 uses `texelFetch(Sampler2, UV2 / 16, 0)`, so the 3D map's white light texture is 16x16 instead of 1x1 (with 1x1 every cave/Nether 3D fragment read outside the texture and was discarded) |
| GUI state is extracted before the level is rendered | 1.21.11 renders the GUI after the level, so `Map3DAutotest` defers screenshots taken during GUI rendering (and the stops on those paths) to the next frame with `Minecraft.schedule` |

Access: the Fabric access widener is `accessWidener v2 named`. The Forge access transformer uses SRG names (as on the 1.16.x 1.21.11 releases), the NeoForge one Mojang names.

## Build

Minecraft 1.21.11, Loom `fabric-loom` 1.13-SNAPSHOT (remapping), ForgeGradle 6.0.47 (`official` mappings, `reobf = false`), ModDevGradle 2.0.137, Forge 61.0.1, NeoForge 21.11.21-beta, Fabric loader 0.18.2, Fabric API 0.140.0+1.21.11, Gradle 8.14.3, Java 21, Shadow 8.3.9 (Shadow 9 needs Gradle 9). All versions as on the 1.21.11 releases. Mod Menu 17.0.1, GeckoLib `software.bernie.geckolib:geckolib-common-1.21.11:5.4.6`, Alex's Mobs `2.3.0+1.21.11-neoforge` (compile only; the Fabric jar was built with a newer Loom than 1.13 can read, and the common classes are the same), Paper API pinned to the timestamped snapshot `1.21.11-R0.1-20260511.115010-91` (Paper has no versioned 1.21.11 API builds; this is the snapshot published with the final stable server build 132).

Forge: the ForgeGradle 6 run `mods` block lists only the Forge source set (the common and server-common sources are compiled into it); listing the common source set put its Loom runtime classpath (Fabric API) on the Forge dev run.

Fabric: the shadow jar (classifier `dev-shadow`, Mojang names, VoxelConfig relocated into `com.mamiyaotaru.voxelmap.shadow.voxelconfig`) is the input of `remapJar`, which writes `build/libs/voxelmap-fabric-1.21.11-1.17.0.jar` in intermediary names. Loom remaps the mixin targets in the bytecode, so no refmap is needed. Forge and NeoForge run on Mojang names and ship the shadow jar directly.

The release name is `1.21.11-1.17.0` (`fullVersion`), the same scheme as the earlier `1.21.11-1.16.x` versions on Modrinth, so the update checker sorts it after `1.21.11-1.16.6`.

Metadata allows only 1.21.11: Fabric `"minecraft": "1.21.11"`, Forge `[1.21.11]` with Forge `[61,)`, NeoForge `[1.21.11]` with NeoForge `[21.11.0-beta,)`.

## VoxelConfig

Worktree `/home/tobi/Documents/git/VoxelConfig-1.21.11`, branch `backport/1.21.11` of VoxelConfig, on top of VoxelConfig `backport/26.1`. Published as `de.voxelmap:voxelconfig-mc1.21.11:1.0.2` (`./gradlew publishToMavenLocal`, JDK 21). It is built with the remapping Loom and Mojang mappings and publishes the Mojang-named jar, which VoxelMap shades before remapping. Code changes: `GuiGraphics` and the `render*`/`draw*` names. The inlined Enter key codes are the GLFW values 257/335, correct for 1.21.11. CI checks out VoxelConfig at `ref: backport/1.21.11`.

## Toolchain

- JDK 21 for Gradle (`JAVA_HOME=~/.gradle/jdks/eclipse_adoptium-21-amd64-linux.2`); Gradle 8.14.3 does not run on the system JDK 27.
- `./gradlew build` builds all loaders into `build/libs` and runs the common and server-common unit tests (63 + 30).
- Minecraft 1.21.11 sources: `genSourcesWithVineflower` in the VoxelConfig worktree, jar in `~/.gradle/caches/fabric-loom/minecraftMaven/net/minecraft/minecraft-merged/1.21.11-loom.mappings.1_21_11.layered+hash.2198-v2/`.
- Forge SRG names: `config/joined.tsrg` in `~/.gradle/caches/forge_gradle/minecraft_repo/versions/1.21.11/mcp.zip` together with `client_mappings.txt`.

## Test setup

As on 26.1, with JDK 21 for the game. Clients ran on the GPU in headless gamescope (`gamescope --backend headless -W 1280 -H 720 -- <java ...>`, `ALSOFT_DRIVERS=null`); keys (F2, M, U, scroll) go to the Xwayland display gamescope prints ("Starting Xwayland on :N").

- End the explore client with an RCON `kick`, not a signal: 2D region zips are only written when regions are pruned or on disconnect.

- The dumped Fabric `runClient`/`runServer` JVM arguments miss the dev launch injector properties; add `-Dfabric.dli.config=fabric/.gradle/loom-cache/launch.cfg`, `-Dfabric.dli.env=client|server` and `-Dfabric.dli.main=net.fabricmc.loader.impl.launch.knot.KnotClient|KnotServer`.
- Forge: `./gradlew :forge:runClient --args="--quickPlaySingleplayer <world> --username <name>"`.
- NeoForge: append the quick-play arguments to `neoforge/build/moddev/clientRunProgramArgs.txt` in a `prepareClientRun` `doLast` from an init script.
- Paper: `paper-1.21.11-132.jar` with `build/libs/voxelmap-paper-1.21.11-1.17.0.jar` in `plugins/`.
- Production: Fabric loader 0.18.2 with Fabric API 0.140.0+1.21.11 and `build/libs/voxelmap-fabric-1.21.11-1.17.0.jar` (intermediary names) in `mods/`.

### Backport test notes (Dec 2026)

- Quick Play cannot create a world, and a world from another version or loader stops on the upgrade or missing data pack prompt. Run it once through the Fabric dev server (`fabric/run-server`, `--args="--nogui --forceUpgrade"`, `stop` on stdin) and copy the result to `fabric/run/saves`. For Forge/NeoForge copies, set `Data.DataPacks` in `level.dat` to `{Enabled:["vanilla"],Disabled:[]}` (nbtlib).
- The autotest takes no minimap shot. For one, add a temporary, uncommitted `shot("minimap");` after `opened = true;` in `Map3DAutotest.tick` and create `<out>/screenshots` beforehand (1.21.1 and older do not create it).
- Never send keys with XTest, xdotool or python-xlib: Xwayland forwards XTest through the libei portal, and KDE then asks the user for remote input control on the real desktop.
- A client can hang at shutdown in `GlFence.awaitCompletion` after gamescope restarts its Xwayland; the screenshots are already written then, so kill the client tree.
- ForgeGradle 6 names the Forge run task `Client`: `./gradlew :forge:Client --args="..."` (`runClient` does not exist).
