# VoxelMap 26.1 porting notes

Branch `backport/26.1`, based on `origin/archive/26.1.x_new` (ef8f4880). Ported from `backport/26.2` (03af2f0d), which carries master fd537b2f (26.3, VoxelMap 1.17.0).

## Base

`archive/26.1.x_new` is master (26.2 development, up to 1.16.8) merged into the 26.1 line with the 26.1 APIs kept. It has the Paper plugin and server-common, the radar, Vulkan and multiworld fixes, and it is the newest 26.1 state (2026-07-16). `archive/26.1.x` instead merged the cancelled 1.21.11 refactoring line (179 files diverge from master). Both contain the last tagged 26.1 release (`v26.1.1-1.16.7`, 93b1ea50); the last 26.1 release on Modrinth is `26.1-1.16.6`.

## Approach

The topic commits contain master's files, the same blobs as the topic commits on `backport/26.2`. All 26.1 API differences are in the single commit "Adapt to the Minecraft 26.1 rendering, depth and GUI APIs". Build and metadata files carry the 26.1 values directly in the first commit. Cherry-picks from `backport/26.2` or master apply cleanly outside the files listed below.

## API mapping (26.2 -> 26.1)

| 26.2 | 26.1 |
| --- | --- |
| `minecraft.gui.setScreen(s)`, `minecraft.gui.screen()` | `minecraft.setScreen(s)`, `minecraft.screen` |
| `minecraft.gui.hud.isHidden()`, `gui.hud.getChat()` | `minecraft.options.hideGui`, `gui.getChat()` |
| `minecraft.gui.toastManager()` | `minecraft.getToastManager()` |
| `gameRenderer.mainRenderTarget()`, `mainCamera()`, `gameRenderState()`, `bossOverlayWorldDarkening()` | `minecraft.getMainRenderTarget()`, `getMainCamera()`, `getGameRenderState()`, `getBossOverlayWorldDarkening()` |
| `EntityTypes.X` | `EntityType.X` |
| `GpuFormat.RGBA8_UNORM`, `GpuFormat.D32_FLOAT` | `TextureFormat.RGBA8`, `TextureFormat.DEPTH32`; `VoxelMapRenderTarget` keeps master's constructor |
| `ColorTargetState(blend, format, mask)` | `ColorTargetState(blend, mask)` |
| `.withBindGroupLayout(BindGroupLayouts.SAMPLER1)` | `.withSampler("Sampler1")` |
| `PrimitiveTopology.QUADS` | `VertexFormat.Mode.QUADS` |
| `StagedVertexBuffer` | `BufferBuilder` on a `ByteBufferBuilder`, uploaded with `uploadImmediateVertexBuffer`/sequential index buffer before the render pass opens |
| `pass.setVertexBuffer(0, buffer.slice())` | `pass.setVertexBuffer(0, buffer)` |
| `drawIndexed(indexCount, instances, firstIndex, baseVertex, firstInstance)` | `drawIndexed(baseVertex, firstIndex, indexCount, instances)` |
| `writeToTexture(tex, image, mip, layer, x, y)` | `writeToTexture(tex, image, mip, layer, x, y, w, h, 0, 0)` |
| `clearColorTexture(tex, Vector4fc)`, `createRenderPass(..., Optional<Vector4fc>, ...)` | ARGB int / `OptionalInt` via `RenderUtils.toArgb` |
| `getDeviceInfo().limits().maxTextureSize()` | `getMaxTextureSize()` |
| `GpuBufferSlice.MappedView`, `buffer.map(r, w)` | `GpuBuffer.MappedView`, `encoder.mapBuffer(buffer, r, w)` |
| `TextureFormat.blockSize()` | `pixelSize()` |
| `CommandEncoder.submit()` | does not exist (GL executes immediately); dropped from `RenderUtils.flushCmds` |
| `getModelViewMatrixCopy()` | `getModelViewMatrix()` |
| `featureRenderDispatcher().renderAllFeatures(storage)` | `RenderUtils.renderAllFeatures()`: a VoxelMap-owned `FeatureRenderDispatcher` bound to VoxelMap's `SubmitNodeStorage` and its own immediate `BufferSource`, then `endBatch()` |
| `OrderedSubmitNodeCollector` 26.2 signatures | 26.1 signatures in `EmptySubmitNodeCollector` (taken from the 26.1 archive) |
| `Hud` (`extractBossOverlay`, `displayScoreboardSidebar`) | `Gui`; scoreboard `@ModifyVariable` ordinal 5 / `@Local` ordinal 4 (26.2 has one extra `int width` local) |
| `LevelExtractor.setSectionDirty(III)` | `LevelRenderer.setSectionDirty(III)` |
| `LevelRenderer.render(...)` | `LevelRenderer.renderLevel(..., ChunkSectionsToRender)` |
| reverse-Z: depth clear `0.0`, `GREATER_THAN_OR_EQUAL` | standard depth: depth clear `1.0`, `LESS_THAN_OR_EQUAL`. The pipeline names (`*_GEQUAL_DEPTH`) are kept to stay close to master |
| `SulfurCubeModel`, `ModelLayers.SULFUR_CUBE_INNER` | the sulfur cube does not exist in 26.1, its radar icon case is dropped |

## Build

Minecraft 26.1.1, Loom 1.15-SNAPSHOT, ForgeGradle 7.0.17, ModDevGradle 2.0.141, Forge 63.0.1, NeoForge 26.1.1.1-beta, Fabric loader 0.18.6, Fabric API 0.145.3+26.1.1, Gradle 9.3.0, sponge-mixin 0.16.4 (all as on the 26.1 archive). Mod Menu 18.0.2, GeckoLib `geckolib-common-26.1.2:5.5.3`, Alex's Mobs `2.3.0+26.1.2-fabric`, Paper API pinned to `26.1.2.build.66-stable` (Paper has no stable 26.1.1 build; the 26.1.2 server accepts 26.1.1 clients). Shadow plugin, VoxelConfig shading and relocation as on master.

The release name is `26.1-1.17.0` (`fullVersion`), matching the earlier `26.1-1.16.6` on Modrinth. With `26.1.1-1.17.0` the update checker compares `26.1.1-1.17.0` against `26.1-1.16.6` segment by segment and reports 1.16.6 as newer.

Metadata allows only 26.1.x: Fabric `"minecraft": "~26.1"`, Forge `[26.1,26.2)` with Forge `[63,)`, NeoForge `[26.1,26.2)` with NeoForge `[26.1.0.0-beta,)`.

## VoxelConfig

Worktree `/home/tobi/Documents/git/VoxelConfig-26.1`, branch `backport/26.1` of VoxelConfig, on top of VoxelConfig `backport/26.2`. Published as `de.voxelmap:voxelconfig-mc26.1:1.0.2` (`./gradlew publishToMavenLocal`). Changes: Minecraft 26.1.1, Fabric loader 0.18.6, artifact name, and `minecraft.setScreen` instead of `minecraft.gui.setScreen`. The inlined Enter key codes are the GLFW values 257/335, which are correct for 26.1. CI checks out VoxelConfig at `ref: backport/26.1`.

## Toolchain

- JDK 25 (Gradle toolchain). Groovy init scripts need `JAVA_HOME=~/.gradle/jdks/eclipse_adoptium-25-amd64-linux.2`.
- `./gradlew build` builds all loaders into `build/libs` and runs the common and server-common unit tests (63 + 30).
- Minecraft 26.1.1 sources for API lookups: `forge-26.1.1-63.0.1-sources.jar` in `.gradle/mavenizer/repo/net/minecraftforge/forge/`.

## Test setup

As on 26.2: Fabric dev launch dumped with an init script, client started from separate game folders with `--gameDir --quickPlayMultiplayer`, Xvfb with `LIBGL_ALWAYS_SOFTWARE=1 ALSOFT_DRIVERS=null`, `onboardAccessibility:false`, `Welcome Message:false`, world from the Fabric dev server (seed 1234567) explored over a 7x7 grid (300 block spacing) through RCON, autotest modes via `voxelmap/autotest.properties`.

- Op test players over RCON while they are online. On the offline-mode server an `op` for an offline name stores the wrong UUID and the scenario autotest's `/execute in minecraft:the_nether` fails with "Unknown or incomplete command".
- Forge: `./gradlew :forge:runClient --args="--quickPlaySingleplayer <world> --username <name>"`. Joining the Fabric dev server crashes in Forge's `ForgeConfigSpec` (config not loaded, `Level.guardEntityTick`), a Forge dev-environment issue, so test Forge in singleplayer.
- NeoForge: `--args` replaces the main class, so append the quick-play arguments to `neoforge/build/moddev/clientRunProgramArgs.txt` in a `prepareClientRun` `doLast` from an init script.
- Paper: `paper-26.1.2-66.jar` with `build/libs/voxelmap-paper-26.1-1.17.0.jar` in `plugins/`.

### Backport test notes (Dec 2026)

- Quick Play cannot create a world, and a world from another version or loader stops on the upgrade or missing data pack prompt. Run it once through the Fabric dev server (`fabric/run-server`, `--args="--nogui --forceUpgrade"`, `stop` on stdin) and copy the result to `fabric/run/saves`. For Forge/NeoForge copies, set `Data.DataPacks` in `level.dat` to `{Enabled:["vanilla"],Disabled:[]}` (nbtlib).
- The autotest takes no minimap shot. For one, add a temporary, uncommitted `shot("minimap");` after `opened = true;` in `Map3DAutotest.tick` and create `<out>/screenshots` beforehand (1.21.1 and older do not create it).
- Never send keys with XTest, xdotool or python-xlib: Xwayland forwards XTest through the libei portal, and KDE then asks the user for remote input control on the real desktop.
- A client can hang at shutdown in `GlFence.awaitCompletion` after gamescope restarts its Xwayland; the screenshots are already written then, so kill the client tree.
