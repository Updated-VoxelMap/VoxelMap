# VoxelMap 1.7.10 porting notes

Branch `backport/1.7.10`, based on `backport/1.8.9` (ceb2d566), which carries master fd537b2f (26.3, VoxelMap 1.17.0) through the 1.20.1 -> 1.19.2 -> 1.18.2 -> 1.16.5 -> 1.12.2 -> 1.8.9 layers. The 1.12.2 and 1.8.9 notes (`git show bdce2a55:PORTING_NOTES.md`, `git show ceb2d566:PORTING_NOTES.md`) still apply; this file adds the 1.8.9 -> 1.7.10 layer. The older, separate 1.7.10 port is kept locally as `backport/1.7.10-old` (0cfecba8); its GTNH/RetroFuturaGradle build, Bukkit 1.7.10 plugin changes, channel and payload limits, Via findings and flattening rules were reused.

## Approach

The 1.8.9 tree was converted with an SRG-driven resolver (1.8.9 MCP name -> SRG id -> 1.7.10 MCP name, chosen from javac's "cannot find symbol" location and the 1.8.9 class hierarchy), then by hand. `net.minecraftforge.fml` became `cpw.mods.fml`. Many 1.7.10 members only have SRG names in stable_12 (`func_147104_D` current server data, `func_152345_ab` client thread check, `func_152348_aa` dispatch keypresses, `func_96539_a`/`func_96534_i` scoreboard, OpenGlHelper framebuffer calls `func_153171_g` ...).

New stand-ins in `legacy/`:

| Stand-in | Replaces |
| --- | --- |
| `BlockPos`, `Vec3i`, `EnumFacing` | the 1.8 classes; `EnumFacing` keeps the 1.8 order and offsets (1.7's own `EnumFacing` has EAST and WEST swapped); index = 1.7 side number |
| `IBlockState` | block + metadata, interned per id:meta so identity comparisons and palette maps keep working; `Legacy.validStates` gives the 16 metas |
| `BakedQuad`, `IBakedModel`, `BlockModelShapes` | 1.8 baked models. Quads (7 ints per vertex like 1.8) are built from the 1.7 render type, block bounds and `getIcon(side, meta)`: cubes with bounds (slabs, snow layers and carpets from metadata, other non-full blocks from their current bounds, read only), crossed planes (1, 40), crop planes (6, 19), flat plates (5, 23), torches (2); fluids (4) and invisible blocks have none. Tint index 0 for blocks that declare `colorMultiplier`, grass sides untinted. Cached per state, cleared on resource reload. Used by the colour sampling and the 3D mesher. |
| `GlStateManager` | the 1.8 vanilla API (pushMatrix, color, enableBlend ...) on raw GL, plus the 1.16 `_xxx` subset. 1.7 has no state cache, so there is nothing to keep in sync. |
| `Tessellator`, `WorldRenderer`, `DefaultVertexFormats` | the 1.8 builder API on top of the 1.7 Tessellator |
| `NetworkPlayerInfo` | the 1.8 tab list entry: names from `GuiPlayerInfo`, profiles from loaded players (offline UUID otherwise), skins from the player entity or fetched through the session service |
| `Legacy` | world, chunk and light access by BlockPos, precipitation height, `addScheduledTask` (runs at once on the client thread, otherwise queued and drained at the start of each client tick), PacketBuffer string helpers, team colour from the prefix, main model reflection, texture deletion that also drops the TextureManager registry entry (1.7's `deleteTexture` keeps it) |

Other mappings: `isHellWorld`, `hasNoSky`, `dimensionId`, `skylightSubtracted`, `lastLightningBolt` are fields; `EnumSkyBlock.Sky/Block`; `getRenderViewEntity()` -> `renderViewEntity`; `getRenderManager()` -> `RenderManager.instance`; `getCurrentArmor(3)` -> `getEquipmentInSlot(4)`; swing progress is `ModelBase.onGround`; `ItemStack.getItemDamage`; light updates arrive in `IWorldAccess.markBlockForRenderUpdate` (no `notifyLightSet`); the client player is `EntityClientPlayerMP` and its `posY` is eye height, so feet heights use `boundingBox.minY` (shim, contacts, radar, waypoint distance, 3D map); 1.7 skins are 64x32.

## Platform differences

- Event buses: tick and network events are on `FMLCommonHandler.instance().bus()`, the rest on `MinecraftForge.EVENT_BUS`; `ForgeEvents` registers on both.
- No `EntityViewRenderEvent.CameraSetup`: the subworld selection spin sets the view entity's yaw and pitch at render tick start and restores them at the end.
- Scoreboard move: GuiIngameForge draws the sidebar between the TEXT post and CHAT pre events through the protected `func_96136_a(objective, height, width, font)`, which is called shifted; 1.7 has only display slot 1 and draws every row (at most 15).
- Screens: `setWorldAndResolution` is used for both display and window resize; GuiScreenMinimap calls `resize` only when the screen is already shown and the size changed. Mouse release is `mouseMovedOrUp`; Alt and Ctrl+A/C/V/X helpers are local. Tooltips use a local copy of the clamped Forge renderer (1.7 has no GuiUtils).
- Networking: channel names may have 20 characters on Forge and 16 on Bukkit 1.7. The client listens on `voxelmap:settings` (26.3 through Via) and `voxelmap:setting`; the Forge 1.7 server and the Bukkit 1.7.10 plugin send settings on `voxelmap:setting`. `voxelmap:overlay`, `voxelmap:icons`, `worldinfo:world_id` are unchanged. Overlay payloads are capped at 32000 bytes (see the old port's Via notes). `FMLProxyPacket` sends the whole backing array of its buffer on 1.7, so outgoing payloads are copied into exactly sized arrays.
- Shutdown is still detected through `Minecraft.running` (`field_71425_J`).
- Not on 1.7: world border, Realms, player model parts (hat and cape are always shown), spectator mode, `PacketBuffer.writeString`, the 1.8 tab list profile and skin data.
- The menu blur is the 1.7 `ShaderGroup` with the vanilla `blur` program (exists since 1.7.10), plus the 0x40000000 darken; no dirt.
- 3D world map: works. Block geometry is approximate where 1.7 shapes depend on world state (stairs, fences, doors, ladders and vines use the block's current bounds or a full cube), as on 1.8.9 where fences and walls mesh in their default shape.

## Not available on 1.7.10

Everything listed for 1.8.9, plus: guardians, elder guardians, rabbits, endermites and armor stands (their configs stay unused), the world border overlay, Realms server names, spectator handling in the live player tracker, separate hat/cape layer toggles.

## Data compatibility (verified)

- Same files, folders, keys and palette rules as 1.8.9. Only ids 0-164 and 170-175 are taken from `blocks.txt`; ids 165-169 and 176-197 are 1.8 blocks that belong to mods on 1.7 Forge and are written as `Block{modid:name}[meta=N]`. No settings or translation key was changed by the conversion (checked string literal by string literal against 1.8.9).
- Check 1.7.10 -> 26.3 (`Compat263`, scratchpad `report-1.7.10/compat`) on the files of the final GPU run (overworld and Nether): 40 regions, 1205/1205 palette lines parse to an identical `toString`, all 168 biome lines are 26.3 biomes, 17360/17360 sampled cells decode, 40 `.v3d` files with 2799 palette states and 17732 chunks load, 4 waypoints parse, 83/83 settings keys are known to 26.3. Check 26.3 -> 1.7.10 (`Reverse1710`, offline: the FML `Loader` singleton is allocated without its constructor so `Block.registerBlocks()` runs outside LaunchClassLoader) on the 40 26.3-format regions of the 1.16.5 run: 2049/2049 palette lines and 228/228 biome lines resolve, 625 duplicate ids remapped, 23707/23707 sampled cells decode.

## Build

Minecraft 1.7.10, Forge 10.13.4.1614, MCP stable_12, `com.gtnewhorizons.gtnhconvention` 2.0.33 (RetroFuturaGradle 2.0.5) on Gradle 9.7.1. Gradle must run on JDK 25 (`JAVA_HOME=~/.gradle/jdks/eclipse_adoptium-25-amd64-linux.2`; the system Java 27 breaks it, `gradle/gradle-daemon-jvm.properties` pins 25). The convention plugin's structure check and checkstyle are off (sources live in `common/`, `server-common/`, `forge/`). Main code is Java 8 bytecode through Jabel; tests compile without Jabel for Java 17 and need LWJGL on the test runtime path. `./gradlew --no-daemon build` writes `build/libs/voxelmap-forge-1.7.10-1.17.0.jar` (reobfuscated, VoxelConfig and JOML relocated) and `voxelmap-bukkit-1.7.10-1.17.0.jar` and runs 64 + 30 unit tests. `writeLaunch` writes the dev client and server command lines. Release name `1.7.10-1.17.0`, metadata `[1.7.10]` only.

VoxelConfig: `/home/tobi/Documents/git/VoxelConfig-1.7.10`, branch `backport/1.7.10` on top of VoxelConfig `backport/1.8.9`, published as `de.voxelmap:voxelconfig-mc1.7.10:1.0.2` (the dev jar with MCP names; the mod jar shades and reobfuscates it).

## Test setup

RCON is unusable on 1.7.10: `RConThreadClient` closes the socket in a `finally` after every packet, so only the login gets through. The dev server (`build/launch_server.txt`, port 25791) reads its console from a FIFO instead (scratchpad `report-1.7.10/test/srvstart.sh`, `R.sh`). The dev client runs in `gamescope --backend headless -W 1280 -H 720` on Java 8 and is driven with XTest. 1.7 has no `/fill`, no spectator mode and no `NoAI`: the Nether portal frame is built with `setblock` and lit by a `setblock ... fire` inside it (placing portal blocks one by one breaks them), mobs are summoned at absolute coordinates with helmets (`Equipment`) so they survive daylight. Console `tp VmTest ~ ~ ~` prints the player's position. GUI scale 3 at 1280x720 (3D toggle at 42,168). The dev client's OpenAL breaks when the sound system is initialised twice (`UnsatisfiedLinkError` in `AL10` once music starts), so the test client gets `soundCategory_master:0.0` in `options.txt` and a natives directory without the bundled OpenAL.

The dev environment does not catch MCP-only reflection names: run the reobfuscated release jar once in an obfuscated client (Forge universal jar + vanilla client jar + libraries from the Gradle cache, `net.minecraft.launchwrapper.Launch` with `FMLTweaker`, scratchpad `report-1.7.10/obf/cl.sh`). A user test of an early jar crashed on `EntityRenderer.fogColorRed`, whose SRG id differs between 1.8 and 1.7 (`field_78518_n`); every SRG literal is now checked against the 1.7.10 `joined.srg`.

## Review

Codex reviewed the 1.8.9 -> 1.7.10 diff once. Fixed: the 1.8 "render type 3 = model" checks in the colour sampling and the 3D mesher (on 1.7 that is fire; now every non-invisible, non-fluid, non-chest type is a model), the client-thread check reading a field by a name that does not exist in every environment (now `func_152345_ab`), proxy packets carrying the whole buffer backing array, texture registry entries kept after deletion, the scoreboard offset ignoring `#` rows that 1.7 draws, an unclosed pack icon stream. Not changed (same reasoning as on 1.8.9/1.12.2): the column saver reading live client chunks, mod blocks written with a synthetic `meta` property, double plant and door halves translated per metadata, mutable block bounds read by workers (read only here, never set), VoxelMap key bindings living in `options.txt`, mod dimension names depending on how many dimensions share a provider, and tab-list players out of entity range getting an offline UUID for their skin lookup.

## 26.4 fixes (December 2026)

From `snapshot-26.4` e1fca629, cd5dfa81, 4fa32bdc, a738addf, ported from the 1.8.9 port: grey modded biome-tinted blocks (tint index 0, default tint instead of -1), per-biome tint of modded blocks in unloaded chunks, the minimap change flag (volatile, cleared before `processChunk`) and the de-duplicated world map chunk queue (a set of `Chunk`). The unloaded-chunk tint in `ColorManager.tintFromFakePlacedBlock` hands the block's tint handler (through `BlockTintSource`) an anonymous `IBlockAccess` that returns the one block state everywhere, with the block and metadata of the state, the stored biome from `getBiomeGenForCoords`, light, height and `extendedLevelsInChunkCache` from the client world, no tile entity and no power (the tint handler is the block's own `colorMultiplier(IBlockAccess, int, int, int)`). daff38b0 (3D terrain under overhangs) is waiting for a revised version and is not ported yet.

Client tests are driven only by `Map3DAutotest` (`voxelmap/autotest.properties` in the client run directory, mode `scenario`, then `zoom` for the zoomed-in and LOD shots): it needs an empty `saves/map3dtest/data/voxelmap` when joining a server and an opped player. The server console is fed through a FIFO (RCON is unusable on 1.7.10), the client joins with `--server`. Never inject keys or mouse input with XTest/xdotool: the DISPLAY inherited by gamescope is the user's desktop, and KWin then asks the user for input control.

Codex reviewed the four commits. Fixed: the stand-in answers `isSideSolid` from the block instead of the caller's default. Not changed, because 26.4 behaves the same: the scratch `loopBlockPos` is passed without being set, a state whose first default tint is -1 is never registered in `biomeTintsAvailable`, a `setModified(true)` racing between the flag check and the clear in `MapChunk` can still be lost.

The zoom autotest on 1.7.10 reports 0 loaded regions at zoom 0.125 while LOD tiles are resident; the same happens without the 26.4 fixes, so it predates them and is still open.

## 26.4 follow-ups (December 2026)

- 3D map under overhangs: daff38b0 and 48115462 (`Map3DMesher.exposeOverhangs`, `Dense.raiseSky`, `Dense.updateFirstLit`, `SHADE_SKY` = 8). Legacy: `passable` is `Material.air` or `isFluid`, and the fluid depth counts `isFluid` cells (no waterlogging).
- Small fixes eb7b7288, f86a1ae0, 22f7c021, d91c4ab4: the unloaded-chunk tint uses the block's own position; modded blocks with a tint source (`BlockTintSource.get(state, 0) != null`) are marked biome-tinted even when their default tint is white; the minimap change flag is an `AtomicBoolean` cleared with `getAndSet(false)`; `Map.isChunkLive` returns false on `ArrayIndexOutOfBoundsException` while the client chunk cache resizes. In legacy, `isChunkLive` guards the client chunk map lookup, which can throw while the map rehashes. 1.7.10 has no `/fill`, so its test is the scenario autotest, not the island scene.
- Test: a temporary island-over-ocean hook in `Map3DAutotest` (mode `island`, never committed) builds a stone/magenta/water ocean with an orange slab at y 110 to 113 around 5000,5000 and shoots the 3D map. Check without looking at the image: inside the island's bounding box on screen, the non-island pixels must not be near-black. Run one client at a time: several clients plus servers pushed the shared cgroup over `memory.high` and the throttled clients hung until their timeout.
- Codex review of the follow-ups: not changed because 26.4 does the same: the overhang sweep only sees its tile plus a one-chunk border, so a very wide overhang can end at a tile seam; `meshFluid` checks sky light only in the cell above; a valid white tint from a newly tracked modded block takes the unloaded-chunk path.
