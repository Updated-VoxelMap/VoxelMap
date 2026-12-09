# VoxelMap 26.2 porting notes

Branch `backport/26.2`, based on `26.2` (6cd5399f, VoxelMap 1.16.10). Ported from master fd537b2f (26.3, VoxelMap 1.17.0).

## Approach

The source tree is master's tree with the 26.3 API differences mapped back to 26.2. Keep the code as close to master as possible so later master fixes cherry-pick cleanly. Only the places listed below differ from master.

Not ported: the Minecraft, loader and dependency version bumps from the 26.3 update commits (585b605e, c0690e69, a23a7c37, 7b4ac9e8, 626cffc0, 7a6f351e, 1259885e, the snapshot merges).

## API mapping (26.3 -> 26.2)

| 26.3 | 26.2 |
| --- | --- |
| `com.mojang.renderpearl.api.buffers.*` | `com.mojang.blaze3d.buffers.*` |
| `com.mojang.renderpearl.api.commands.{CommandEncoder,RenderPass}` | `com.mojang.blaze3d.systems.*` |
| `com.mojang.renderpearl.api.device.GpuDevice` | `com.mojang.blaze3d.systems.GpuDevice` |
| `com.mojang.renderpearl.api.GpuFormat` | `com.mojang.blaze3d.GpuFormat` |
| `com.mojang.renderpearl.api.pipeline.CompareOp` | `com.mojang.blaze3d.platform.CompareOp` |
| `com.mojang.renderpearl.api.pipeline.{PrimitiveTopology,IndexType}` | `com.mojang.blaze3d.*` |
| `com.mojang.renderpearl.api.pipeline.*` (others) | `com.mojang.blaze3d.pipeline.*` |
| `com.mojang.renderpearl.api.textures.*` | `com.mojang.blaze3d.textures.*` |
| `RenderPass.setPipeline(RenderSystem.getCompiledPipeline(p))` | `RenderPass.setPipeline(p)` |
| `RenderPass.setUniform("SamplerN", view, sampler)` | `RenderPass.bindTexture("SamplerN", view, sampler)` |
| `RenderTarget(name, colorFormat, depthFormat)` | `RenderTarget(name, useDepth, colorFormat)`; `VoxelMapRenderTarget` keeps master's constructor and maps it |
| `PoseStack.rotateDegrees(Axis.X, deg)` | `PoseStack.mulPose(Axis.X.rotationDegrees(deg))` |
| `RedstoneWireBlock` | `RedStoneWireBlock` |
| `InputConstants.isKeyDown(int)` | `InputConstants.isKeyDown(Window, int)` |
| `KeyEvent.shortcutKey()`, `InputConstants.KEYCODE_F` | `KeyEvent.key()`, `InputConstants.KEY_F` |
| SDL scancodes, `InputConstants.Type.KEYBOARD` | GLFW keys, `InputConstants.Type.KEYSYM`; `MapSettingsManager.sanitizeKey` checks the GLFW key range |
| `VertexConsumer.setUv3` | does not exist, the override is dropped |
| `FeatureRenderDispatcher.prepareFrame` + `renderAllFeatures(pass, frame)` | `renderAllFeatures(storage)` with `RenderSystem.outputColorTextureOverride`; `SubmitPass` is the 26.2 version |
| `SubmitNodeCollector` with `UvMapping`, `ItemQuads`, `submitTextBackground`, `submitCrumblingOverlay` | 26.2 signatures; `EmptySubmitNodeCollector` is the 26.2 version |
| `LevelRenderer.render(..., CameraRenderState, GpuBufferSlice, Vector4f, boolean, boolean)` | 26.2 signature with `DeltaTracker` and `Matrix4fc`; `MixinWorldRenderer` is the 26.2 version |
| access widener `RenderPipeline$Snippet` in `renderpearl` | `com/mojang/blaze3d/pipeline/RenderPipeline$Snippet` |

`BlockState.isSolid()` has the same implementation (`legacySolid`) in 26.2 and 26.3, so master's calls are kept. `AbstractTexture.sampler` is protected in both, so master's `VoxelMapTexture.setSampler` design works unchanged.

Build files: master's structure (shadow plugin, VoxelConfig shading and relocation, GeckoLib and Alex's Mobs compile-only, Fabric dev server run) with 26.2 versions: Loom 1.17-SNAPSHOT, ForgeGradle 7.0.35, ModDevGradle 2.0.144, Forge 65.1.2, NeoForge 26.2.0.67, Fabric loader 0.19.3, Fabric API 0.158.0+26.2, Mod Menu 20.0.1, Paper API pinned to `26.2.build.135-stable` (the 26.2 range `[26.2.build,)` resolved to a 26.3 build), GeckoLib `geckolib-common-26.2:5.5.7`, Alex's Mobs `2.3.0+26.2-fabric`, sponge-mixin 0.16.4, Gradle 9.7.1. `fabric.mod.json`, `pack.mcmeta`, `neoforge.mods.toml` and the NeoForge mixin config (`JAVA_21`) stay at their 26.2 values.

## VoxelConfig

26.2 uses its own VoxelConfig build: worktree `/home/tobi/Documents/git/VoxelConfig-26.2`, branch `backport/26.2` of VoxelConfig, published as `de.voxelmap:voxelconfig-mc26.2:1.0.2` (`./gradlew publishToMavenLocal`). The only changes from VoxelConfig master are `minecraftVersion = "26.2"`, Fabric loader 0.19.3 and the artifact name, so it does not clash with the 26.3 `de.voxelmap:voxelconfig:1.0.2` in the local Maven repository. CI checks out VoxelConfig at `ref: backport/26.2`. Shading and relocation into `com.mamiyaotaru.voxelmap.shadow.voxelconfig` are the same as on master.

The 26.3 jar cannot be reused: javac inlines `InputConstants.KEY_RETURN`/`KEY_NUMPADENTER`, which are SDL values (40/88) in 26.3 and GLFW values (257/335) in 26.2. With the 26.3 jar, Enter would not commit a settings text field and X would commit and unfocus it.

## Toolchain

- JDK 25 (Gradle toolchain). The system JDK is 27; Gradle 9.7.1 runs the Kotlin build scripts on it, but Groovy init scripts need `JAVA_HOME=~/.gradle/jdks/eclipse_adoptium-25-amd64-linux.2`.
- `./gradlew build` builds all loaders into `build/libs` and runs the common and server-common unit tests.

## Test setup

- Dump the Fabric dev launch with an init script that writes `runClient`/`runServer` main class, JVM args and classpath, then start the client from a separate game folder with `--gameDir`, `--quickPlayMultiplayer` or `--quickPlaySingleplayer`.
- Xvfb with `LIBGL_ALWAYS_SOFTWARE=1 ALSOFT_DRIVERS=null`, `options.txt` with `onboardAccessibility:false`, and `voxelmap/voxelmap.properties` with `Welcome Message:false` so no screen blocks the autotest.
- World: generated by the Fabric dev server (seed 1234567), explored by teleporting the client over a 7x7 grid (300 block spacing) through RCON.
- Autotest: `voxelmap/autotest.properties` in the game folder with `voxelmap.autotest=1`, `voxelmap.autotest.mode=` (empty for the 3D pan/zoom/rotate steps, `ui`, `zoom`, `scenario`) and `voxelmap.autotest.out=<dir>`. The game stops itself when the run is done. Scenario mode lists `saves/<voxelmap.autotest.world>/data/voxelmap`, so that folder must exist.
- Paper: `paper-26.2-135.jar` with `build/libs/voxelmap-paper-26.2-1.17.0.jar` in `plugins/`, client joined with `--quickPlayMultiplayer`.

### Backport test notes (Dec 2026)

- Quick Play cannot create a world, and a world from another version or loader stops on the upgrade or missing data pack prompt. Run it once through the Fabric dev server (`fabric/run-server`, `--args="--nogui --forceUpgrade"`, `stop` on stdin) and copy the result to `fabric/run/saves`. For Forge/NeoForge copies, set `Data.DataPacks` in `level.dat` to `{Enabled:["vanilla"],Disabled:[]}` (nbtlib).
- The autotest takes no minimap shot. For one, add a temporary, uncommitted `shot("minimap");` after `opened = true;` in `Map3DAutotest.tick` and create `<out>/screenshots` beforehand (1.21.1 and older do not create it).
- Never send keys with XTest, xdotool or python-xlib: Xwayland forwards XTest through the libei portal, and KDE then asks the user for remote input control on the real desktop.
- A client can hang at shutdown in `GlFence.awaitCompletion` after gamescope restarts its Xwayland; the screenshots are already written then, so kill the client tree.
- Forge dev run: `:forge:runClient` fails with ForgeGradle 7.0.35 on Gradle 9.7.1 in `slimeLauncherMetadataForForge` ("Querying the mapped value of ... outputDirectory before task ... has completed"), before Minecraft starts.
- NeoForge dev run: with the quick-play arguments appended to `clientRunProgramArgs.txt` (as on 26.1), the client loads VoxelMap but stays idle in a menu and never opens the world. 26.1 joins with the same setup.
