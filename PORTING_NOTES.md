# VoxelMap 1.20.1 porting notes

Branch `backport/1.20.1`, based on `origin/archive/1.20` (7b72f1a6, 2023-07-31). Ported from `backport/1.21.1` (a44426a1, adaptations in c8f48ec5..5feaa413), which carries master fd537b2f (26.3, VoxelMap 1.17.0).

## Base

There is no `archive/1.20.1` branch and there are no 1.20.x tags. The newest 1.20.1 release on Modrinth is `1.20.1-1.12.13` (Fabric only, 2023-07-27, game version 1.20.1); `origin/archive/1.20` builds exactly that version (`mod_version=1.20.1-1.12.13`, Minecraft 1.20.1, yarn) and adds two small fixes after it. `archive/1.20.2` is already on 1.20.2. The old base is a single-loader yarn project; the first commit replaces its build with the multi-loader layout of the newer branches.

## Approach

As on 1.21.1: the topic commits contain master's files, build and metadata files carry the 1.20.1 values directly in the first commit, and all 1.20.1 differences are in the adaptation commits. The 1.21.1 adaptations are the starting point; the 1.20.1 commits contain both layers (master to 1.21.1 and 1.21.1 to 1.20.1) per topic. Master's class layout is kept and the stand-ins of 1.21.1 are kept unchanged where 1.20.1 has the same API. New stand-ins for APIs that 1.20.1 lacks:

| stand-in | replaces |
| --- | --- |
| `packets.CustomPacketPayload`, `packets.StreamCodec` | `CustomPacketPayload` with `Type` and `StreamCodec.of/ofMember` (1.20.5); the payload classes stay identical apart from imports, the loader handlers encode and decode them on plain `FriendlyByteBuf` channels |
| `rendering.ByteBufferBuilder`, `rendering.MeshData` | the 1.21 `ByteBufferBuilder`/`MeshData`. A 1.20.1 `BufferBuilder` whose native buffer is freed on `close()` (1.20.1 never frees it; `BufferBuilder.buffer` is widened) and a wrapper of `BufferBuilder.RenderedBuffer`; `buffer()` hands the buffer to vanilla, which releases it in `VertexBuffer.upload`/`BufferUploader.drawWithShader` |
| `rendering.GuiSprites` | the GUI sprite atlas (1.20.2). Sprite-style texture paths used by master (`container/beacon/confirm`, `cancel`, `hud/crosshair`, `icon/language`) map to their regions in 1.20.1's `beacon.png`, `icons.png` and `widgets.png`; `voxelmap:` sprites load from `textures/gui/sprites/<path>.png` |
| `gui.overridden.SpriteIconButton` | `SpriteIconButton` (1.20.2), builder API as in vanilla; the multiworld button uses the 1.20.1 language button image |
| `GuiScreenMinimap.renderMenuBackground`, `renderBlurredBackground`, `renderTransparentBackground` | the 1.20.5 background hooks; blur is VoxelMap's `shaders/post/menu_blur.json` (vanilla `blur` program, fixed radius 6, 1.20.1 has no blur setting) on the main target, then a 0x40 black menu shade; without a world a dark gradient stands in for the panorama |
| `VoxelMapSelectionList` widget methods | 1.20.1 selection lists are not widgets: `getX/getY/getWidth/getHeight/getRight/getBottom`, `setX/setY/setPosition/setSize`, `renderWidget` and `updateWidgetNarration` are provided on top of `x0/y0/x1/y1` |

## API mapping (1.21.1 -> 1.20.1)

| 1.21.1 | 1.20.1 |
| --- | --- |
| Java 21 (switch patterns, `getFirst/getLast`, `Math.clamp`) | Java 17: `instanceof` chains, `get(0)`, `Mth.clamp` or min/max |
| `ResourceLocation.fromNamespaceAndPath`, `withDefaultNamespace`, `parse` | `new ResourceLocation(...)` |
| `VertexConsumer.addVertex(...).setColor().setUv()...` (any order, no end) | `vertex(...)` then the elements in format order and `endVertex()`. VoxelMap's GUI pipelines use `POSITION_COLOR_TEX` (`getPositionColorTexShader`) so every chain is written as color, uv, overlay, light, normal; elements a format does not have are skipped by `BufferVertexConsumer` |
| `addVertex(Pose, ...)`, `setNormal(Pose, ...)` | `vertex(pose.pose(), ...)`, `normal(pose.normal(), ...)`; `Pose.copy()` replaced by a copy through a new `PoseStack` |
| `Tesselator.begin`, `BufferBuilder.build()`, `RenderType.draw(mesh)` | `getBuilder().begin`, `endOrDiscardIfEmpty()`, `setupRenderState` + `BufferUploader.drawWithShader` + `clearRenderState` |
| `ShaderInstance.setDefaultUniforms` | the uniform setup of 1.20.1 `VertexBuffer._drawWithShader`, copied into `Map3DRenderer` |
| 3D map shader (copy of 1.21.1 `rendertype_entity_cutout`) | copy of the 1.20.1 shader (`IViewRotMat`, `fog_distance(ModelViewMat, ...)`) with the 0.5 alpha cutout |
| model view `Matrix4fStack` | `PoseStack` (`pushPose/setIdentity/popPose`) |
| `ModelPart.render(..., color)`, `renderToBuffer(..., color)`, `putBulkData(..., r, g, b, a, ...)` | four-argument `render`, `renderToBuffer(..., 1, 1, 1, 1)`, `putBulkData` without alpha |
| GeckoLib 4 for 1.21.1 (`animatable.GeoAnimatable`, `animation.state.BoneSnapshot`, `RenderUtil`, packed color) | GeckoLib 4 for 1.20.1 (`core.animatable.GeoAnimatable`, `core.state.BoneSnapshot`, `RenderUtils`, float color) |
| `DataComponents.PROFILE`, `DYED_COLOR`, `ArmorMaterial.Layer` | `SkullOwner` NBT (`NbtUtils.readGameProfile`, `SkullBlockEntity.updateGameprofile`, `SkinManager.registerSkins`), `DyeableLeatherItem`, `textures/models/armor/<material>_layer_1.png` with the Forge namespace rule |
| `PlayerSkin`, `getSkin().texture()`, `DefaultPlayerSkin.get(id)` | `getSkinTextureLocation()`, `PlayerInfo.getSkinLocation()`, `DefaultPlayerSkin.getDefaultSkin(id)` |
| `DeltaTracker` (`getGameTimeDeltaPartialTick`, `getRealtimeDeltaTicks`) | `getFrameTime()`, `getDeltaFrameTime()` |
| `LevelRenderer.renderLevel(DeltaTracker, ..., Matrix4f modelView, Matrix4f projection)` | `renderLevel(PoseStack, float, long, boolean, Camera, GameRenderer, LightTexture, Matrix4f)`; the waypoint pass takes the model view from the pose stack |
| `ChunkStatus` in `chunk.status`, `getPersistedStatus()` | `chunk.ChunkStatus`, `getStatus()` |
| `MutableComponent.withColor` | `withStyle(style -> style.withColor(...))` |
| `DataResult.isSuccess/getOrThrow` | `result()` |
| `Blocks.SHORT_GRASS` (`minecraft:short_grass`) | `Blocks.GRASS` (`minecraft:grass`). Palettes and LOD column caches are written with `minecraft:short_grass` and read back to `grass`, so 1.20.1 files load in newer versions |
| `getDebugOverlay().showDebugScreen()` | `options.renderDebug` |
| `MobEffectInstance.getEffect().value()` | `getEffect()` |
| `RealmsClient.listRealms()`, `ServerData.isRealm()` | `listWorlds()`, `Minecraft.isConnectedToRealms()` |
| `WorldData.isAllowCommands()`, `LevelStorageSource.getLevelPath` | `getAllowCommands()`, `getBaseDir().resolve(id)` |
| `WorldOpenFlows.openWorld(id, onFail)` | `loadLevel(lastScreen, id)`; the migration hook returns to `lastScreen` on cancel |
| scoreboard offset: `@Inject` + `@ModifyArg` on `drawManaged` | no `drawManaged`: `@ModifyVariable` on the stored bottom line (local 12, `require = 0`), entry count from `getPlayerScores` without `#` owners |
| `Screen.renderBackground(g, x, y, d)`, `mouseScrolled(x, y, h, v)` | `renderBackground(g)`, `mouseScrolled(x, y, amount)` |
| `AbstractWidget.setRectangle`, `setHeight`, `setSize` | `setWidth` + `setPosition`; `AbstractColorPicker.setHeight/setSize`; `AbstractWidget.height` widened for `GuiButtonText` |
| `Screen.HEADER_SEPARATOR`, `MENU_BACKGROUND`, `menu_list_background.png` | drawn in code with the 1.21 texture colours: list shade 0x70000000, separators 0x33FFFFFF/0xBF000000 rows above and below the list; no dirt |
| `EntityType.BOGGED` | removed (1.21 mob) |
| Iris `net.irisshaders.iris.vertices.ImmediateState` | also `net.coderbot.iris.vertices.ImmediateState` (Iris 1.6 and Oculus on 1.20.1) |

Paper 1.20.1 rejects plugin messages over 32766 bytes (1.20.5+ allows 1 MiB), so `OverlayPayloadEncoder.MAX_PAYLOAD_BYTES` is 32766 on this branch; icon data was already chunked to 30000 bytes. A single overlay operation larger than that (a polygon with thousands of points, an icon manifest with about 500 icons) does not fit and is rejected, as on master above 1 MiB.

Fabric API 0.92: `ClientPlayNetworking`/`ServerPlayNetworking` with `ResourceLocation` + `FriendlyByteBuf` (decoded on the network thread, handled on the main thread), no configuration phase, so `ClientPlayConnectionEvents.INIT` clears the server settings.

Forge 47: `NetworkRegistry.ChannelBuilder...eventNetworkChannel()` per channel (all versions accepted, so vanilla, Paper and Fabric servers work), client handlers on `ServerCustomPayloadEvent`, sending through vanilla `ServerboundCustomPayloadPacket`/`ClientboundCustomPayloadPacket` after `isRemotePresent`; no-argument mod constructor with `FMLJavaModLoadingContext.get()`, `ModLoadingContext.registerExtensionPoint`, 1.20.1 `Pack.readMetaAndCreate` with `PathPackResources`. Forge 1.20.1 runs on SRG names: the jar is reobfuscated (`reobfShadowJar`), mixins get a refmap from the Mixin annotation processor (MixinGradle 0.7.38, `mixin.voxelmap.refmap.json`, injected into both mixin configs by `processResources` and added to the shadow jar), the AT uses SRG names (generated from the access widener with FG's `srg_to_official_1.20.1.tsrg`). No MixinExtras is used (Forge 47 does not ship it).

## Modpack robustness

- Radar icons: `EntityMapImageManager.requestImageForMob` catches failures of modded renderers, models and variant lookups, remembers the entity type and uses the generic hostile/neutral icon for it.
- 3D map: a block whose model throws in `getQuads` (or anything else in `meshBlock`) is skipped and logged once per block instead of failing the whole tile.
- Alex's Mobs: the original Alex's Mobs 1.22.9 uses Citadel's models (`com.github.alexthe666.citadel.client.model`), Alex's Mobs Continued bundles them under `alexsmobs.citadel`. `CitadelMeshSupport` handles every Citadel model (also other Citadel mods), `AlexsMobsMeshSupport` the bundled copy; both share `IconBounds`.
- Radar icon rendering restores scissor, projection and pipeline state in `finally` blocks, so a failing modded model cannot leave GL state behind.
- Helmet icons: player heads use the insecure (unsigned) skin lookup like vanilla's skull renderer; on Forge the armor texture goes through `Item.getArmorTexture` (`ModApiBridge.getArmorTexture`), so modded armor with its own texture hook shows the right texture.
- NeoForge 1.20.1 (47.1.x) loads Forge mods and provides the `forge` mod id; the Forge jar accepts `forge [47.1,)`, so no separate NeoForge module.

Not available on 1.20.1 and skipped: the 1.21 menu textures (drawn in code instead) and the blur setting, bogged icons, configuration-phase settings delivery (play phase only), plus everything 1.21.1 already skipped.

## Build

Minecraft 1.20.1, Java 17 (toolchain and `release 17`), Loom 1.7.3 (`useLegacyMixinAp = false`), ForgeGradle 6.0.29 with MixinGradle 0.7.38, Gradle 8.10.2, Forge 47.4.28, Fabric loader 0.16.14, Fabric API 0.92.6+1.20.1, Mod Menu 7.2.2, Shadow 8.3.9, GeckoLib `geckolib-forge-1.20.1:4.8.6` (compile only, plain jar: Forge jars use official class names), Alex's Mobs Continued `2.3.0+1.20.1-forge`, Alex's Mobs `1.22.9` and Citadel `2.6.3` (compile only, Modrinth maven), Paper API `1.20.1-R0.1-20230921.165944-178`. ForgeGradle keeps a static reference to the first project it configured, so Forge tasks must run with `--no-daemon` (or after `./gradlew --stop`), otherwise MCP setup fails with "project services has been closed".

Release name `1.20.1-1.17.0`: the update checker filters by game version and loader, and `1.20.1-1.17.0` sorts after the existing `1.20.1-1.12.13` (`1,20,1,1,17` > `1,20,1,1,12`). Metadata allows only 1.20.1: Fabric `"minecraft": "1.20.1"`, Forge `[1.20.1]` with Forge `[47.1,)`. `pack.mcmeta` files use `pack_format` 15, mixin configs `JAVA_17`. CI installs JDK 17 and 21 and checks out VoxelConfig at `backport/1.20.1`.

## VoxelConfig

Worktree `/home/tobi/Documents/git/VoxelConfig-1.20.1`, branch `backport/1.20.1` on top of VoxelConfig `backport/1.21.1`, published as `de.voxelmap:voxelconfig-mc1.20.1:1.0.2` (`./gradlew publishToMavenLocal`). Changes: Java 17, the 1.20.1 selection list constructor (`y0`/`y1`), `setLeftPos`, `x0`/`width` fields, no list background or edges, `setWidth` + `setPosition` instead of `setRectangle`, the screen draws its own background and panel.

## Toolchain

- JDK 21 for Gradle (`JAVA_HOME=~/.gradle/jdks/eclipse_adoptium-21-amd64-linux.2`), JDK 17 toolchain for compiling and running (`eclipse_adoptium-17-amd64-linux.2`).
- `./gradlew --no-daemon build` builds all loaders into `build/libs` and runs the unit tests (63 + 30).
- Minecraft 1.20.1 sources: `genSourcesWithVineflower` in the VoxelConfig worktree; Forge sources: `forge-1.20.1-47.4.28-sources.jar` in the ForgeGradle cache.

## Test setup

Fabric dev server (seed 1234567, RCON 25722, port 25721) and a Fabric dev client on JDK 17 in headless gamescope on the GPU (`devlaunchinjector` with Loom's `launch.cfg`), joined with `--quickPlayMultiplayer`. Exploring over RCON in spectator, then creative, `spreadplayers`, summoned NoAI mobs, waypoints from a `.points` file whose waypoints carry `world:minecraft~colon~overworld` (the server sends that world name). Keys through the Xwayland display with python-xlib (the venv of the 26.2 test); the zoom key Z is sent as keysym `y`. RCON `~` coordinates are relative to the world spawn, so player-relative commands need `execute as ... at ...`. A player that died in an earlier session rejoins on the death screen, which swallows every key except F2; delete its `playerdata` before rerunning. Region zips are only written when regions are purged (disconnect or world change), and a killed client writes none, so the LOD has nothing to scan: after exploring, a hop to the Nether and back saves them within the same session. The world map autotest (`voxelmap/autotest.properties`, mode `zoom`) logs LOD residency in `frames2d.csv` and is a quick check that LOD tiles appear. Forge dev: `./gradlew --no-daemon :forge:Client --args="--quickPlaySingleplayer <world>"` in gamescope with a copy of the Fabric server world.

## Review

Codex reviewed the 1.21.1 -> 1.20.1 diff once. Fixed: Paper's 32766 byte plugin message limit, missing `--mixin.config` arguments in the Forge dev runs, the native memory of the 3D map buffers (pool replaced by freeing), GL state after a failing radar icon draw, unsigned player head skins, Forge armor texture hooks, and the scoreboard row count when hidden `#` scores push the list over 15 entries. Not changed: the UUID-keyed head skin cache (same as master) and splitting single overlay operations above the payload limit (the protocol has no multi-part operations).

### Backport test notes (Dec 2026)

- Quick Play cannot create a world, and a world from another version or loader stops on the upgrade or missing data pack prompt. Run it once through the Fabric dev server (`fabric/run-server`, `--args="--nogui --forceUpgrade"`, `stop` on stdin) and copy the result to `fabric/run/saves`. For Forge/NeoForge copies, set `Data.DataPacks` in `level.dat` to `{Enabled:["vanilla"],Disabled:[]}` (nbtlib).
- The autotest takes no minimap shot. For one, add a temporary, uncommitted `shot("minimap");` after `opened = true;` in `Map3DAutotest.tick` and create `<out>/screenshots` beforehand (1.21.1 and older do not create it).
- Never send keys with XTest, xdotool or python-xlib: Xwayland forwards XTest through the libei portal, and KDE then asks the user for remote input control on the real desktop.
- A client can hang at shutdown in `GlFence.awaitCompletion` after gamescope restarts its Xwayland; the screenshots are already written then, so kill the client tree.
