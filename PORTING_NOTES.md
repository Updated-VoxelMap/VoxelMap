# VoxelMap 1.18.2 porting notes

Branch `backport/1.18.2`, based on 28b975a9 ("Fix Waypoint render", 2022-04-03). Ported from `backport/1.19.2` (c560dcb0, adaptations in e3c92e47..a091f62e) plus the screen background commit 16afa317, which carry master fd537b2f (26.3, VoxelMap 1.17.0). The 1.19.2 notes (`PORTING_NOTES.md` on `backport/1.19.2`) describe the master -> 1.20.1 -> 1.19.2 layers and their stand-ins; all of it applies here, this file only adds the 1.19.2 -> 1.18.2 layer.

## Base

There is no `archive/1.18.2` branch and there are no 1.18.x tags. The newest 1.18.x release on Modrinth is `1.18.2-1.11.2` (Fabric only, 2023-02-18, game version 1.18.2). `origin/archive/1.18` is still on 1.18.1 (`1.18.1-1.10.19`, the `1.18.0-1-1.10.19` release). The commit that builds `1.18.2-1.11.2` is 28b975a9 (`mod_version=1.18.2-1.11.2`, Minecraft 1.18.2, yarn); it is in master's history between "Update 1.18.2" (52475609) and "Start Update 1.19" (02d4bd8f). The first commit replaces its single-loader yarn build with the multi-loader layout.

## Approach

As on 1.19.2: the content commits are 1.19.2's commits unchanged (master's files), build and metadata files carry the 1.18.2 values in the first commit, and every 1.18.2 difference is folded into the four topic "Adapt ..." commits, each holding the master -> 1.20.1 -> 1.19.2 -> 1.18.2 layers of its topic. "Draw 26.3-style screen backgrounds" (16afa317) and "Fix stacked world map hover tooltip" (84d40b44) are cherry-picked from 1.19.2, the first with the 1.18.2 text component. New stand-ins:

| stand-in | replaces |
| --- | --- |
| `util.Resource` | the 1.19 `Optional<Resource> ResourceManager.getResource`, `getResourceOrThrow` and `Resource.open()`. 1.18.2 throws when a resource is missing and its `Resource` must be closed; the stand-in checks `hasResource`, reads the stream fully and closes the vanilla resource |
| `entityrender.ModelPartAccess` + `mixins.MixinModelPart` | `ModelPart.hasChild` and `resetPose` (1.19). `MixinModelPart` exposes `children` and records the first pose loaded into a part, which is the pose `PartDefinition.bake` gives it |
| `rendering.MeshData` | now wraps a 1.18.2 `BufferBuilder` after `end()` and its last `DrawState` (widened `drawStates`); `buffer()` hands the builder to `VertexBuffer.upload` or `BufferUploader.end`, which pop the buffer |

## API mapping (1.19.2 -> 1.18.2)

| 1.19.2 | 1.18.2 |
| --- | --- |
| `Component.literal/translatable/empty` | `new TextComponent`, `new TranslatableComponent`, `new TextComponent("")` |
| `TranslatableContents` | `TranslatableComponent` |
| `LocalPlayer.commandSigned/chatSigned`, command hooks on them | `LocalPlayer.chat("/" + command)` / `chat(message)`; the hook injects into `LocalPlayer.chat` and handles messages starting with `/` |
| `ChatComponent.addMessage(Component, MessageSignature, GuiMessageTag)` | `addMessage(Component)` |
| `GameNarrator.sayChatNow` | `NarratorChatListener.INSTANCE.sayNow` |
| `RandomSource` | `java.util.Random` (`BakedModel.getQuads`) |
| `BufferBuilder.endOrDiscardIfEmpty`, `RenderedBuffer` | `end()` + draw state, see `MeshData` |
| `BufferUploader.drawWithShader(buffer)` | `BufferUploader.end(builder)` |
| `RenderSystem.getSequentialBuffer(mode)` + `bind(count)` | `getSequentialBuffer(mode, count)` bound with `GlStateManager._glBindBuffer`; the 3D map binds the tile's vertex array (widened `bindVertexArray`) and sets up the vertex format per tile |
| `GuiComponent.enableScissor/disableScissor` | `RenderSystem.enableScissor` in window pixels |
| `Options.gamma()/renderDistance()/ambientOcclusion()` | plain fields |
| `DimensionType.ambientLight()` | widened field |
| `ClimateSettings.downfall()`, Forge `getModifiedClimateSettings` | widened `climateSettings` and `downfall` fields on both loaders |
| `BuiltinDimensionTypes.OVERWORLD` | `DimensionType.OVERWORLD_LOCATION` |
| `UUIDUtil` | `Player.createPlayerUUID` |
| `ChunkStorage.read(pos).join()` (Optional) | `read(pos)`, nullable and throwing `IOException` |
| `ResourceManager.listResources(path, Predicate<ResourceLocation>)` map | `listResources(path, Predicate<String>)` collection |
| `RealmsClient.create(Minecraft)` | `RealmsClient.create()` |
| `WorldOpenFlows.loadLevel(Screen, String)` | `Minecraft.loadLevel(String)`; the migration hook (still `MixinWorldOpenFlows`) returns to a new world selection screen on cancel |
| GeckoLib 3.1 `getModelResource` | GeckoLib 3.0 `getModelLocation` |
| Fabric command API v2, `ServerLivingEntityEvents.AFTER_DEATH` | command API v1; live players are removed in `ServerPlayerEvents.ALLOW_DEATH` |
| Forge 43 `ClientPlayerNetworkEvent.LoggingIn/LoggingOut`, `GameShuttingDownEvent`, `ConfigScreenHandler`, `PathPackResources`, `ResourceLocation.withPrefix` | Forge 40 `LoggedInEvent/LoggedOutEvent`, a Forge-only `MixinMinecraft` on `destroy`, `ConfigGuiHandler.ConfigGuiFactory`, `PathResourcePack`, a seven-argument `PackConstructor` |
| `FoliageColor.getMangroveColor`, `Blocks.MANGROVE_LEAVES` | removed (1.19 block) |

World height, light and chunk APIs are the same as on 1.19.2 for what VoxelMap uses: 1.18 already has the -64..320 overworld, `LevelChunk.isClientLightReady()` is set by `ClientLevel` once the queued light data is applied (polled from `LevelRenderer`), and the server-side LOD path still lights chunks through `ThreadedLevelLightEngine.lightChunk`.

Not available on 1.18.2 and skipped: mangrove leaf tint, frog, tadpole, allay and warden icons (1.19 mobs, VoxelMap has no hard references), plus everything 1.19.2 already skipped. Alex's Mobs Continued does not exist for 1.18.2; the original Alex's Mobs 1.18.6 goes through `CitadelMeshSupport`.

## Build

Minecraft 1.18.2, Java 17, Loom 1.7.3, ForgeGradle 6.0.29 with MixinGradle 0.7.38, Gradle 8.10.2, Forge 40.3.12, Fabric loader 0.16.14, Fabric API 0.77.0+1.18.2, Mod Menu 3.2.5, Shadow 8.3.9, JOML 1.10.5 (shaded, relocated), GeckoLib `geckolib-forge-1.18:3.0.57` (compile only), Alex's Mobs `1.18.6` and Citadel `1.11.3` (compile only, Modrinth maven), Paper API `1.18.2-R0.1-20220920.010157-167`. Forge tasks need `--no-daemon`. The unit tests add the LWJGL 3.2.2 natives because 1.18.2 `InputConstants` initialises GLFW in its static block.

Release name `1.18.2-1.17.0`: it sorts after `1.18.2-1.11.2` and `1.18.0-1-1.10.19` (`1,18,2,1,17` > `1,18,2,1,11`). Metadata allows only 1.18.2: Fabric `"minecraft": "1.18.2"`, Forge `[1.18.2]` with Forge and loader `[40,)`. `pack.mcmeta` files use `pack_format` 8. CI checks out VoxelConfig at `backport/1.18.2`.

## VoxelConfig

Worktree `/home/tobi/Documents/git/VoxelConfig-1.18.2`, branch `backport/1.18.2` on top of VoxelConfig `backport/1.19.2`, published as `de.voxelmap:voxelconfig-mc1.18.2:1.0.2` (`./gradlew publishToMavenLocal`). Change: `TextComponent`/`TranslatableComponent` instead of the 1.19 component factories.

## Toolchain

- JDK 21 for Gradle (`JAVA_HOME=~/.gradle/jdks/eclipse_adoptium-21-amd64-linux.2`), JDK 17 toolchain for compiling and running.
- `./gradlew --no-daemon build` builds all loaders into `build/libs` and runs the unit tests (64 + 30).
- Minecraft 1.18.2 sources: `genSourcesWithVineflower` in the VoxelConfig worktree; Forge sources: `forge-1.18.2-40.3.12-sources.jar` in the ForgeGradle cache.
- SRG names for the access transformer: join `minecraft_repo/versions/1.18.2/client_mappings.txt` and `mcp_config-1.18.2-obf_to_srg.tsrg` from the ForgeGradle cache on the obfuscated names.

## Test setup

As on 1.19.2 (Fabric dev server seed 1234567, Fabric dev client on JDK 17 in headless gamescope on the GPU, `--server` join, waypoints file named after the server address, Nether hop before the LOD shots), but on port 25741 and RCON 25742 because other workers use 25721. The Forge dev client (`./gradlew --no-daemon :forge:Client --args="--server 127.0.0.1 --port 25741 --username VmForge"`) joins the same server.

## Review

Codex reviewed the 1.19.2 -> 1.18.2 diff once. Fixed: `BufferUploader.reset()` around the 3D map's own vertex array and index buffer bindings, the 255 character limit of `/msg` waypoint shares (1.18.2 counts the slash), `pack_format` 8 for the bundled legacy pack, and a failing save in the Forge shutdown mixin no longer interrupts vanilla shutdown. Not changed: the singleplayer chunk backfill check for the pre-1.18 `Level`/`Sections` NBT layout (identical on 26.3, so it never matches 1.18+ chunks on any branch), the static blur `PostChain` lifetime (shared commit from 1.19.2), and removing live players in `ALLOW_DEATH` (a later listener that cancels the death leaves the marker missing until the next tracker update).

## 26.4 fixes (December 2026)

From `snapshot-26.4` e1fca629, cd5dfa81, 4fa32bdc, a738addf: grey modded biome-tinted blocks (tint index 0, default tint instead of -1), per-biome tint of modded blocks in unloaded chunks, the minimap change flag (volatile, cleared before `processChunk`), and the de-duplicated world map chunk queue. Only the unloaded-chunk tint needed an adaptation: `ColorManager.tintFromFakePlacedBlock` builds an anonymous `BlockAndTintGetter` (`getShade`, `getLightEngine`, `getBlockTint(BlockPos, ColorResolver)`, the block getters and `getHeight`/`getMinBuildHeight`) that answers every biome query with the stored biome and calls the `BlockTintSource` stand-in. 26.4's `cardinalLighting()` becomes `getShade(Direction, boolean)`. daff38b0 (3D terrain under overhangs) is waiting for a revised version and is not ported yet.

Client tests are driven only by `Map3DAutotest` (`voxelmap/autotest.properties` in the client run directory): mode `scenario` for the minimap, 2D and 3D shots plus the Nether hop that saves the regions, then mode `zoom` for the zoomed-in and LOD shots (`summary2d.csv` lists the resident LOD tiles), and mode `ui` for the Forge check. Scenario mode walks `saves/map3dtest/data/voxelmap`, so an empty directory must exist when joining a server, and the player must be op for the dimension commands. The Fabric dev server runs in `fabric/run-server`. Never inject keys or mouse input with XTest/xdotool: the DISPLAY inherited by gamescope is the user's desktop, and KWin then asks the user for input control.

Codex reviewed the four commits. Not changed, because 26.4 behaves the same: the unloaded-chunk tint passes the scratch `loopBlockPos` without setting it, a state whose first default tint is -1 is never registered in `biomeTintsAvailable`, and a `setModified(true)` racing between the flag check and the clear in `MapChunk` can still be lost.

## 26.4 follow-ups (December 2026)

- 3D map under overhangs: daff38b0 and 48115462 (`Map3DMesher.exposeOverhangs`, `Dense.raiseSky`, `Dense.updateFirstLit`, `SHADE_SKY` = 8). Applied unchanged.
- Small fixes eb7b7288, f86a1ae0, 22f7c021, d91c4ab4: the unloaded-chunk tint uses the block's own position; modded blocks with a tint source (`BlockTintSource.get(state, 0) != null`) are marked biome-tinted even when their default tint is white; the minimap change flag is an `AtomicBoolean` cleared with `getAndSet(false)`; `Map.isChunkLive` returns false on `ArrayIndexOutOfBoundsException` while the client chunk cache resizes.
- Test: a temporary island-over-ocean hook in `Map3DAutotest` (mode `island`, never committed) builds a stone/magenta/water ocean with an orange slab at y 110 to 113 around 5000,5000 and shoots the 3D map. Check without looking at the image: inside the island's bounding box on screen, the non-island pixels must not be near-black. Run one client at a time: several clients plus servers pushed the shared cgroup over `memory.high` and the throttled clients hung until their timeout.
- Codex review of the follow-ups: not changed because 26.4 does the same: the overhang sweep only sees its tile plus a one-chunk border, so a very wide overhang can end at a tile seam; `meshFluid` checks sky light only in the cell above; a valid white tint from a newly tracked modded block takes the unloaded-chunk path.
