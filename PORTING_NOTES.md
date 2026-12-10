# VoxelMap 1.8.9 porting notes

Branch `backport/1.8.9`, based on `backport/1.12.2` (bdce2a55), which carries master fd537b2f (26.3, VoxelMap 1.17.0) through the 1.20.1 -> 1.19.2 -> 1.18.2 -> 1.16.5 -> 1.12.2 layers. The 1.12.2 notes (`git show bdce2a55:PORTING_NOTES.md`) still apply: the `legacy/*` stand-ins, the `GuiScreenMinimap` bridge, the Forge event wiring and the data compatibility rules are unchanged. This file adds the 1.12.2 -> 1.8.9 layer. The older, separate 1.8.9 port is kept locally as `backport/1.8.9-old` (bbf672d8); its Forge 1.8.9 build, Bukkit 1.8.8 plugin (identical sources), Via findings and flattening tables were reused.

## Approach

The 1.12.2 tree was converted mechanically, then fixed by hand:

- Class renames from shared SRG members (`BufferBuilder` -> `WorldRenderer`, `ITextComponent` -> `IChatComponent`, `Biome` -> `BiomeGenBase`, `BlockPos`/`MathHelper`/`Vec3` out of `util.math`, packet classes ...).
- Member renames by SRG id: unambiguous names globally after a `.`, ambiguous names (`player`, `world`, `fontRenderer`, `floor`, `clamp`, ...) from javac's "cannot find symbol" location plus the 1.8.9 class hierarchy. A rename must only touch code after a `.`: bare and string-literal replacements broke settings keys ("Display Biome") and translation keys once; check `git diff` for changed string literals after any mechanical pass.
- Forge 1.8.9 events expose public fields (`event.gui`, `event.type`, `event.packet`, `event.message = ...`).

New stand-ins in `legacy/`:

| Stand-in | Replaces |
| --- | --- |
| `DimensionType` | 1.9+ `DimensionType`: vanilla types by provider type (0, -1, 1), modded ones keyed by provider type with `getDimensionName()`; `path()` gives the same folder names as 1.12.2 (`<name>_<id>` when several dimensions share a type) |
| `BakedQuads` | `IBakedModel.getQuads(state, side, rand)`: `getFaceQuads`/`getGeneralQuads`, weighted variants through `getAlternativeModel(seed)`; quads have no format, the layout is 7 ints (xyz, colour at 3, uv at 4) |
| `SingleBlockAccess` | `getBlockFaceShape`: Forge `isSideSolid` on a one-block world |
| `Legacy` | `getLoadedChunk` (`chunkExists` + `provideChunk`, never loads), the biome registry (`getBiomeGenArray`), block registry names, redstone tint, render partial ticks (private `Minecraft.timer`) |

Other mappings: `isNether()` -> `doesWaterVaporize()`, `hasSkyLight()` -> `!getHasNoSky()` (the End has no sky light on 1.8 either), `IBlockState.getMaterial()/getLightOpacity()/isOpaqueCube()/getRenderType()` -> the `Block` methods (`getRenderType() == 3` is a model), `IWorldEventListener` -> `IWorldAccess` (`markBlockForUpdate`), block tints -> `Block.colorMultiplier(world, pos, pass)` and `getRenderColor(state)` (`BlockTintSource` detects a tinted block by a declared `colorMultiplier(IBlockAccess, BlockPos, int)`), `KeyBinding.conflicts` -> key code equality, team colours -> `ScorePlayerTeam.getChatFormat()`, armor -> `getCurrentArmor(3)`. fastutil does not ship with 1.8 (plain collections), Guava is 17, Gson 2.2.4 (no `JsonArray.add(String)`/`contains`), log4j 2.0-beta9.

## Entity types

An entity type is still its class. 1.8 keeps several 26.3 mobs in one class, so `EntityTypes` has marker subclasses (`WitherSkeleton`, `ZombieVillager`, `ElderGuardian`, `Donkey`, `Mule`, `ZombieHorse`, `SkeletonHorse`): `of(entity)` picks them from skeleton type, villager flag, elder flag and horse type, `create()` builds the vanilla entity with the flag set, ids and icon configs use the 26.3 names. `EntityList` names are mapped to modern ids (`PigZombie` -> `zombified_piglin`, `LavaSlime` -> `magma_cube`, ...); mod entities (`modid.Name`) become `modid:name`. `EntityTypes.all()` replaces `ForgeRegistries.ENTITIES`. Model fields are read with SRG and MCP names (dev runs MCP names, the release jar SRG).

## Data compatibility (verified)

- Same files, folders, keys and palette rules as 1.12.2. 1.8 id:meta equals 1.12 id:meta for every block that exists on 1.8, so `blocks.txt` is unchanged. Modern names whose legacy id does not exist on 1.8 (beetroots, magma block, 1.9+ blocks) skip the table and use the keyword fallback.
- Vanilla biomes use `biomes.txt` by numeric id; mod biomes (non `net.minecraft` classes) are written as `minecraft:<biomeName>` lower-cased and reduced to `[a-z0-9_./-]` (1.8 biomes have no registry name or namespace).
- Check 1.8.9 -> 26.3 with the 26.3 classes (`Compat263`, scratchpad `report-1.8.9/compat`) on the files of the final GPU run: 12 regions, 288/288 palette lines parse to an identical `toString`, all 35 biome lines are 26.3 biomes, 3143/3143 sampled cells decode, 12 `.v3d` files with 620 palette states and 3452 chunks load, 4 waypoints parse, 83/83 settings keys are known to 26.3; check 26.3 -> 1.8.9 (`Reverse189`, offline: `Bootstrap.alreadyRegistered` set by reflection, then `Block.registerBlocks()`, because `Bootstrap.register()` needs FML) on the 40 26.3-format regions of the 1.16.5 run: 2049/2049 palette lines and 228/228 biome lines resolve, 626 duplicate ids remapped, 23707/23707 sampled cells decode.

## Platform differences

- No `ClientChatEvent`: the waypoint chat commands (`voxelmapAddWaypoint`, `voxelmapHighlightWaypoint`, `newWaypoint`, `ztp`) are `ClientCommandHandler` commands. Forge 1.8.9 matches them without a slash, so a message that was typed as plain chat (last entry of the sent history) is passed to the server.
- Scoreboard move: the sidebar is drawn right after the TEXT overlay post event (there is no SUBTITLES element).
- No tutorial or toast system: `OpenMapTutorialStep` draws its own toast (top right, after 5 s, until the menu opens), as the 26.3 tutorial toast does.
- No potion icons in the 1.8 HUD, so the minimap never moves below them; no narrator; button click is `gui.button.press`.
- The legacy resource pack entry is built through the private `Entry(File)` constructor with the pack, metadata and icon set by reflection; pack format 1.
- Gui factory: `mainConfigGuiClass()`; lang files are converted to `xx_YY.lang`; chat shares are split at 100 characters.
- 3D world map: works as on 1.12.2 (VBOs, baked quads, `shouldSideBeRendered` with the neighbour position, weighted variants by position seed).

## Not available on 1.8.9

Everything listed for 1.12.2, plus: mobs added in 1.9-1.12 (shulker, polar bear, llama, parrot, illagers, stray, husk; their configs stay unused), the dragon head skull, the vanilla tutorial hook, HUD potion icons, `WorldProvider.getLightmapColors` (Forge hook added after 1.8.9; vanilla colours are used).

## Build

Minecraft 1.8.9, Forge 11.15.1.2318, MCP stable_22, `gg.essential.loom` 0.10.0.5 on Gradle 8.8, javac 17 + Jabel `--release 8`, Java 8 runtime, Shadow 8.3.9, JOML 1.10.5 and VoxelConfig shaded and relocated (the release jar contains only Java 8 class files; FML 1.8.9 cannot scan newer ones). `JAVA_HOME` must point at the JDK 21 in `~/.gradle/jdks`. `./gradlew --no-daemon build` writes `build/libs/voxelmap-forge-1.8.9-1.17.0.jar` and `voxelmap-bukkit-1.8.9-1.17.0.jar` and runs 64 + 30 unit tests. Release name `1.8.9-1.17.0`, metadata `[1.8.9]` only.

VoxelConfig: `/home/tobi/Documents/git/VoxelConfig-1.8.9`, branch `backport/1.8.9` on top of VoxelConfig `backport/1.12.2`, published as `de.voxelmap:voxelconfig-mc1.8.9:1.0.2`.

## Test setup

Forge dev server (`forge/build/launch_server.txt`, port 25781, RCON 25782, seed 1234567) and the dev client in `gamescope --backend headless -W 1280 -H 720`, Java 8, driven with RCON and XTest (scripts in scratchpad `report-1.8.9/test`). The server log colours names (`VmTest§r§e joined`), so grep for `joined the game`. 1.8.9 Forge has no `setdimension`: the dimension hop fills a portal (`fill ... portal 1` inside an obsidian frame; `setblock fire` from RCON did not light it), teleports the creative player into it, steps out in the Nether and back into the reported portal position. After a long teleport the dev client often shows no terrain at the target (sky colour only, minimap and world map empty there, F3+A does not help). The same happens with a client and a server without VoxelMap, and not every time, so it is a 1.8.9 dev-environment issue, not the mod. The test therefore parks the player at the shot position after exploring, logs out and starts the client again there; a fresh login always loaded the terrain. Quote `~` in shell scripts. RCON runs commands on its own thread, so `kill @e` is avoided as on 1.12.2. GUI scale is 3 at 1280x720 (3D toggle at 42,168).

## Review

Codex reviewed the 1.12.2 -> 1.8.9 diff once. Fixed: chat shares longer than the 1.8 limit of 100 characters, mod biome names with characters invalid in a 26.3 identifier, Nether-type mod dimensions classified by id instead of provider type, client commands intercepting plain chat, redstone losing its power tint without a world, weighted model variants ignored by the 3D mesher. Not changed (same reasoning as on 1.12.2): workers reading the client chunk map (`LongHashMap` on 1.8), mod blocks written with a synthetic `meta` property, and the 3D mesher calling `shouldSideBeRendered`, which reads mutable block bounds (vanilla 1.8 chunk builder threads do the same). Found in the test runs and fixed: the legacy pack entry constructor, and a client launched with `--server` (also launchers' "join server on launch") connecting and receiving server settings before the first client tick ran VoxelMap's lazy init; the connect and packet handlers now initialise it on demand. Also found: the mechanical class rename had changed the settings keys `Display Biome`, `Biomes` and `Biome Overlay` and three translation keys; the forward check against the 26.3 settings managers caught it.

## 26.4 fixes (December 2026)

From `snapshot-26.4` e1fca629, cd5dfa81, 4fa32bdc, a738addf, ported from the 1.12.2 port: grey modded biome-tinted blocks (tint index 0, default tint instead of -1), per-biome tint of modded blocks in unloaded chunks, the minimap change flag (volatile, cleared before `processChunk`) and the de-duplicated world map chunk queue (a set of `Chunk`). The unloaded-chunk tint in `ColorManager.tintFromFakePlacedBlock` hands the block's tint handler (through `BlockTintSource`) an anonymous `IBlockAccess` that returns the one block state everywhere, with the stored biome from `getBiomeGenForCoords`, light, world type and `extendedLevelsInChunkCache` from the client world, no tile entity and no strong power (the tint handler is the block's own `colorMultiplier(IBlockAccess, BlockPos, int)`). daff38b0 (3D terrain under overhangs) is waiting for a revised version and is not ported yet.

Client tests are driven only by `Map3DAutotest` (`voxelmap/autotest.properties` in the client run directory, mode `scenario`, then `zoom` for the zoomed-in and LOD shots): it needs an empty `saves/map3dtest/data/voxelmap` when joining a server and an opped player. The server console is fed through a FIFO, the client joins with `--server`. Never inject keys or mouse input with XTest/xdotool: the DISPLAY inherited by gamescope is the user's desktop, and KWin then asks the user for input control.

Codex reviewed the four commits. Fixed: the stand-in answers `isSideSolid` from the block instead of the caller's default. Not changed, because 26.4 behaves the same: the scratch `loopBlockPos` is passed without being set, a state whose first default tint is -1 is never registered in `biomeTintsAvailable`, a `setModified(true)` racing between the flag check and the clear in `MapChunk` can still be lost.

## 26.4 follow-ups (December 2026)

- 3D map under overhangs: daff38b0 and 48115462 (`Map3DMesher.exposeOverhangs`, `Dense.raiseSky`, `Dense.updateFirstLit`, `SHADE_SKY` = 8). Legacy: `passable` is `Material.air` or `isFluid`, and the fluid depth counts `isFluid` cells (no waterlogging).
- Small fixes eb7b7288, f86a1ae0, 22f7c021, d91c4ab4: the unloaded-chunk tint uses the block's own position; modded blocks with a tint source (`BlockTintSource.get(state, 0) != null`) are marked biome-tinted even when their default tint is white; the minimap change flag is an `AtomicBoolean` cleared with `getAndSet(false)`; `Map.isChunkLive` returns false on `ArrayIndexOutOfBoundsException` while the client chunk cache resizes. Codex found that `BlockTintSource` detected tints by signature only, so Forge's `getExpDrop(IBlockAccess, BlockPos, int)` counted as a tint; it now also requires the name `colorMultiplier` or `func_180662_a`. In legacy, `isChunkLive` guards the client chunk map lookup, which can throw while the map rehashes.
- Test: a temporary island-over-ocean hook in `Map3DAutotest` (mode `island`, never committed) builds a stone/magenta/water ocean with an orange slab at y 110 to 113 around 5000,5000 and shoots the 3D map. Check without looking at the image: inside the island's bounding box on screen, the non-island pixels must not be near-black. Run one client at a time: several clients plus servers pushed the shared cgroup over `memory.high` and the throttled clients hung until their timeout.
- Codex review of the follow-ups: not changed because 26.4 does the same: the overhang sweep only sees its tile plus a one-chunk border, so a very wide overhang can end at a tile seam; `meshFluid` checks sky light only in the cell above; a valid white tint from a newly tracked modded block takes the unloaded-chunk path.
- On 1.8.9 the island fills can stall the dev server for about 40 s, after which the client loses its connection; only the first island shot of a run that survived the fills is available.
