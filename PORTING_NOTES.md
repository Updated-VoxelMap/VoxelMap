# VoxelMap 1.12.2 porting notes

Branch `backport/1.12.2`, based on `backport/1.16.5` (c5fe6fb1), which carries master fd537b2f (26.3, VoxelMap 1.17.0) through the 1.20.1 -> 1.19.2 -> 1.18.2 -> 1.16.5 layers. Their notes still apply; this file adds the 1.16.5 -> 1.12.2 layer. The older, separate 1.12.2 port (1.7.10/1.8.9 lineage) is kept locally as `backport/1.12.2-old` (c0b330b4); its flattening tables, Forge build, Bukkit plugin, SRG reflection names and Via findings were reused.

## Approach

As on 1.16.5: master's files stay where 1.12.2 can compile them, and every 1.12.2 difference sits in a few topic "Adapt ..." commits. Mojang classes that do not exist on 1.12.2 get stand-ins with the same simple name and the same 1.16.5 method signatures, so most files only swap imports:

| Stand-in | Replaces |
| --- | --- |
| `legacy/*` (`PoseStack`, `Matrix4f`, `Matrix3f`, `Quaternion`, `Vector3f`, `Vector4f`, `RenderSystem`, `GlStateManager` (1.16 `_xxx` subset), `VertexConsumer`, `BufferBuilder`, `Tesselator`, `BufferUploader`, `VertexBuffer`, `VertexFormat`, `DefaultVertexFormat`, `RenderTarget`, `NativeImage`, `TextureUtil`, `DynamicTexture`, `Lighting`, `LightTexture`, `OverlayTexture`, `RenderType`, `MultiBufferSource`, `Window`) | `com.mojang.blaze3d.*`, `com.mojang.math.*` and the 1.16 render helpers. `PoseStack` is a software stack like 1.16; vertices get the pose in software, vanilla 1.12 draws (font, items, models) get it multiplied into the GL model view. `NativeImage` is int[] backed with the 1.16 ABGR layout. All state changes go through `GlStateManager` so its cache stays in sync. |
| `gui/overridden/GuiScreenMinimap`, `Button`, `EditBox`, `AbstractSliderButton`, `AbstractWidget`, `AbstractSelectionList`, `GuiEventListener`, `ContainerEventHandler`, `Widget`, `ConfirmScreen`, `BooleanConsumer`, `GuiGraphics` | the 1.16 screen and widget API. `GuiScreenMinimap` extends `GuiScreen` and bridges `initGui/drawScreen/updateScreen/keyTyped/mouseClicked/mouseReleased/mouseClickMove/handleMouseInput/onGuiClosed` to `init/render/tick/keyPressed/charTyped/mouseClicked/mouseReleased/mouseDragged/mouseScrolled/removed`. Key codes are LWJGL 2. |
| `entityrender/ModelPartAccess`, `entityrender/EntityTypes` | `MixinModelPart`/`AccessorAgeableListModel` and `EntityType`: icons walk 1.12 `ModelRenderer` trees; an entity type is its class, stored ids are 26.3 ids |
| `persistent/Flattening`, `util/BlockStateParser`, `util/BiomeParser` | flattened block states and biome registry names (see Data compatibility) |
| `forge/ForgeEvents` and friends | every mixin (none are left; 1.12.2 Forge has no Mixin) |

Text is `ITextComponent`, fonts are `FontRenderer`, world types are `World`/`WorldClient`/`Chunk`/`IBlockState`/`EnumFacing`/`EnumSkyBlock`, `FriendlyByteBuf` is `PacketBuffer`, and the world is 0..256 high.

## Data compatibility (verified)

- Region zips, LOD tiles (`lod/v3/<style hash>/<level>/<x>,<z>.png`, same `Objects.hash` style), `.v3d` column files, waypoints (`voxelmap/<server>.points`, `<save>/data/voxelmap/way.points`), `config/voxelmap.properties` and `config/voxelmap/data.json` use the 26.3 names, folders and keys. Dimension folders are `overworld`, `the_nether`, `the_end`; modded dimensions use the lower-cased `DimensionType` name, or `<name>_<id>` when several ids share one type.
- Palettes hold 26.3 block state strings translated from 1.12 id:meta with `assets/voxelmap/flattening/blocks.txt` (generated from Mojang's DataFixer, see the old port's `tools/flattening`) and modern biome ids from `biomes.txt`. 1.12 states that map to the same modern state are collapsed before they get an id, so names stay unique. Mod blocks are written as `Block{modid:name}[meta=N]`. Stationary water and lava win over flowing ones when a modern name is read back.
- Reading a 26.3 palette where two modern names map to one 1.12 state keeps the first id and rewrites the other ids in the data layers (`CompressibleMapData.remapIds`), so no pixel is lost.
- Check 1.12.2 -> 26.3 (real 26.3 classes: `BlockStateParser`, `CompressibleMapData`, `ColumnRegion`, `TextUtils`, `Biomes`, settings keys of the three 26.3 settings managers) on the files of the GPU test run: 42 regions, 1369/1369 palette lines parse to an identical `toString`, all 174 biome lines are 26.3 biomes, 19118/19118 sampled cells decode with a state, 42 `.v3d` files with 2970 palette states and 19556 chunks load, 4 waypoints parse, 91/91 settings keys are known to 26.3.
- Check 26.3 -> 1.12.2 (1.12.2 classes, offline after `Bootstrap.register()`) on 40 regions written in the 26.3 format by the 1.16.5 port: 2049/2049 palette lines and 228/228 biome lines resolve, 604 duplicate ids remapped, 23707/23707 sampled cells decode. The 26.3-format waypoint file of the test is read and rewritten by the client.

## Platform differences

- Key bindings: `KeyBinding` + `ClientRegistry`, stored in `options.txt`; the 26.3 key lines in `voxelmap.properties` are kept unchanged.
- HUD: `RenderGameOverlayEvent.Post` (BOSSHEALTH, ALL as fallback); in-world waypoints on `RenderWorldLastEvent`; camera spin on `EntityViewRenderEvent.CameraSetup`; block and light changes through an `IWorldEventListener` on each client world; scoreboard move by drawing the vanilla sidebar shifted through reflection.
- Pre-load migration hook: `Minecraft.saveLoader` is wrapped; `canLoadWorld` runs on the main thread before the integrated server starts (world list only) and resumes through `FMLClientHandler.tryLoadExistingWorld`.
- Shutdown: no client stopping event; `Minecraft.running` is watched at render tick end.
- Reflection always tries the SRG and the MCP name (`forge/ForgeReflection`).
- Networking: channels `voxelmap:settings`, `voxelmap:overlay`, `voxelmap:icons`, `worldinfo:world_id` (all within the 20 character limit of 1.12, unchanged by ViaBackwards); byte formats as 26.3. The dedicated Forge server and the Bukkit 1.12.2 plugin serve settings, overlays, icons and live players through `server-common` (Gson 2.8.0 shaded and relocated in the plugin, Bukkit ships 2.2.4).
- The legacy resource pack `voxelmap_legacy` is offered in the resource pack screen (pack format 3), not forced on. Waypoint icons are listed by scanning the mod jar (1.12 cannot list resources).
- Lang files: master's `lang/*.json` are converted to lower-case `lang/*.lang` at build time (`convertLang` in `forge/build.gradle.kts`).
- Screen backgrounds: the existing `voxelmap:shaders/post/menu_blur.json` runs unchanged as a 1.12 `ShaderGroup`, plus the 0x40000000 darken; a dark gradient without a world; no dirt.
- 3D world map: works; tiles are drawn from 1.12 VBOs/client arrays with baked lighting like 1.16.5, block models come from the 1.12 model shapes (plain state, not world-resolved: fences and walls mesh in their default shape).

## Not available on 1.12.2

Custom mouse cursors (LWJGL 2 has none), widget narration, Iris/VulkanMod hooks, the hurt tint of mob icons (no overlay texture), Retina scaling (LWJGL 2 reports no separate framebuffer size), RGB chat colours (nearest formatting colour), mobs added after 1.12 (their icon configs stay unused; horse, villager and tropical fish variant factories are gone because 1.12 textures already contain markings and professions), Alex's Mobs and Citadel (no 1.12 versions; the compat classes stay inert); GeckoLib 3 for 1.12 is supported reflectively. Distant waypoint signs are pulled in to the 1.12 far plane.

## Build

Minecraft 1.12.2, Forge 14.23.5.2847 (the newest build Essential Loom can read; the jar runs on 2860), MCP stable_39-1.12, `gg.essential.loom` 0.10.0.5 on Gradle 8.8, javac 17 + Jabel with `--release 8`, Java 8 runtime, Shadow 8.3.9, JOML 1.10.5 and VoxelConfig shaded and relocated. `common/` has no Gradle project: `forge/` compiles `common`, `server-common` and `forge` sources and runs `common/src/test` on JDK 17; `bukkit/` builds the Spigot 1.12.2 plugin. `JAVA_HOME` must point at the JDK 21 in `~/.gradle/jdks` (newer system Java breaks Gradle 8.8). `./gradlew --no-daemon build` writes `build/libs/voxelmap-forge-1.12.2-1.17.0.jar` and `voxelmap-bukkit-1.12.2-1.17.0.jar` and runs 64 + 30 unit tests. Release name `1.12.2-1.17.0`, metadata `[1.12.2]` only.

VoxelConfig: `/home/tobi/Documents/git/VoxelConfig-1.12.2`, branch `backport/1.12.2` on top of VoxelConfig `backport/1.16.5`, published as `de.voxelmap:voxelconfig-mc1.12.2:1.0.2` (`./gradlew publishToMavenLocal`, the dev jar with MCP names; VoxelMap shades and remaps it).

## Test setup

Forge dev server (`forge/build/launch_server.txt` from `:forge:writeLaunch`, online-mode off, port 25771, RCON 25772, seed 1234567) and the dev client in `gamescope --backend headless -W 1280 -H 720` on the GPU, Java 8, `ALSOFT_DRIVERS=null`, driven with RCON and XTest. In dev the resources must live in the classes directory (`output.setResourcesDir`), otherwise FML's mod resource pack finds no assets. 1.12 RCON runs commands on its own thread: `kill @e` crashed the server with a `ConcurrentModificationException` in `EntityTracker`, so the test avoids it. The dimension hop uses `/forge setdimension`. At 1280x720 1.12 picks GUI scale 3, so toolbar positions differ from the 1.16.5 scripts (3D toggle at 42,168 px).

## Review

Codex reviewed the 1.16.5 -> 1.12.2 diff once. Fixed: duplicate ids when reading 26.3 palettes (remap instead of `forcePut`), stationary lava/water read back as flowing, fog mask and cave slice textures leaking a GL texture on every update (1.12 `TextureManager.loadTexture` does not delete the old one), an unreleased Netty copy per received payload. Not changed: world map workers read loaded chunks from `ChunkProviderClient` (an 8192-entry fastutil map that does not rehash below render distance 39; a missed lookup only skips the chunk until the next pass), workers calling baked-model code during a resource reload (as in 26.3), mod blocks written with a synthetic `meta` property (26.3 ignores unknown blocks; collisions only affect mod blocks that also exist on 26.3), dimension names changing when a mod registers a second dimension of the same type (inherited from the old port), clients without framebuffer objects (26.3 requires them too).

## 26.4 fixes (December 2026)

From `snapshot-26.4` e1fca629, cd5dfa81, 4fa32bdc, a738addf, ported from the 1.16.5 port: grey modded biome-tinted blocks (tint index 0, default tint instead of -1), per-biome tint of modded blocks in unloaded chunks, the minimap change flag (volatile, cleared before `processChunk`) and the de-duplicated world map chunk queue (a set of `Chunk`). The unloaded-chunk tint in `ColorManager.tintFromFakePlacedBlock` hands the block's tint handler (through `BlockTintSource`) an anonymous `IBlockAccess` that returns the one block state everywhere, with the stored biome from `getBiome`, light and world type from the client world, no tile entity and no strong power. daff38b0 (3D terrain under overhangs) is waiting for a revised version and is not ported yet.

Client tests are driven only by `Map3DAutotest` (`voxelmap/autotest.properties` in the client run directory, mode `scenario`, then `zoom` for the zoomed-in and LOD shots): it needs an empty `saves/map3dtest/data/voxelmap` when joining a server and an opped player. The server console is fed through a FIFO, the client joins with `--server`. Never inject keys or mouse input with XTest/xdotool: the DISPLAY inherited by gamescope is the user's desktop, and KWin then asks the user for input control.

Codex reviewed the four commits. Fixed: the stand-in answers `isSideSolid` from the block instead of the caller's default, and `isAirBlock` goes through Forge's `Block.isAir` hook. Not changed, because 26.4 behaves the same: the scratch `loopBlockPos` is passed without being set, a state whose first default tint is -1 is never registered in `biomeTintsAvailable`, a `setModified(true)` racing between the flag check and the clear in `MapChunk` can still be lost.

## 26.4 follow-ups (December 2026)

- 3D map under overhangs: daff38b0 and 48115462 (`Map3DMesher.exposeOverhangs`, `Dense.raiseSky`, `Dense.updateFirstLit`, `SHADE_SKY` = 8). Legacy: `passable` is `Material.AIR` or `isFluid`, and the fluid depth counts `isFluid` cells (no waterlogging).
- Small fixes eb7b7288, f86a1ae0, 22f7c021, d91c4ab4: the unloaded-chunk tint uses the block's own position; modded blocks with a tint source (`BlockTintSource.get(state, 0) != null`) are marked biome-tinted even when their default tint is white; the minimap change flag is an `AtomicBoolean` cleared with `getAndSet(false)`; `Map.isChunkLive` returns false on `ArrayIndexOutOfBoundsException` while the client chunk cache resizes. In legacy, `isChunkLive` guards the client chunk map lookup, which can throw while the map rehashes.
- Test: a temporary island-over-ocean hook in `Map3DAutotest` (mode `island`, never committed) builds a stone/magenta/water ocean with an orange slab at y 110 to 113 around 5000,5000 and shoots the 3D map. Check without looking at the image: inside the island's bounding box on screen, the non-island pixels must not be near-black. Run one client at a time: several clients plus servers pushed the shared cgroup over `memory.high` and the throttled clients hung until their timeout.
- Codex review of the follow-ups: not changed because 26.4 does the same: the overhang sweep only sees its tile plus a one-chunk border, so a very wide overhang can end at a tile seam; `meshFluid` checks sky light only in the cell above; a valid white tint from a newly tracked modded block takes the unloaded-chunk path.
