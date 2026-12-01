# VoxelMap overlay protocol (v1)

The server sends categories, regions, markers and custom icons to VoxelMap clients.
The client shows them on the world map, and optionally on the minimap, and lets the player toggle each category.

## Channels

| Channel | Direction | Purpose |
| --- | --- | --- |
| `voxelmap:overlay` | server to client | Categories, regions, markers, icon manifest and icon data |
| `voxelmap:icon_request` | client to server | The client asks for icon PNGs it does not have cached |
| `voxelmap:settings` | server to client | Existing JSON settings. New keys are listed below |

The client registers both channels. A server only sends overlay data to players that are listening on `voxelmap:overlay`.

## Encoding

All values are big-endian, using the same encoding as Minecraft's `FriendlyByteBuf`:

- `varint`: Minecraft VarInt (7 bits per byte, low bits first).
- `int`: 4 bytes, signed.
- `bool`: 1 byte, 0 or 1.
- `string`: `varint` byte length, then UTF-8 bytes. Maximum 32767 characters.
- `bytes`: `varint` length, then the raw bytes.

## `voxelmap:overlay` payload

```
byte    protocolVersion   (= 1)
varint  opCount
op[opCount]
```

Each op starts with a `varint opCode`:

| Code | Name | Fields |
| --- | --- | --- |
| 0 | RESET | none. Clears every category, region and marker the client received from this server. Icons stay cached. |
| 1 | CATEGORY_PUT | `string id`, `string name`, `int colorArgb`, `bool defaultVisible`, `varint sortOrder` |
| 2 | CATEGORY_REMOVE | `string id` |
| 3 | REGION_PUT | `string id`, `string categoryId`, `string label`, `string tooltip`, `int fillArgb`, `int strokeArgb`, `byte shape`, shape data, `bool hasY`, then `int minY`, `int maxY` if `hasY` |
| 4 | REGION_REMOVE | `string id` |
| 5 | MARKER_PUT | `string id`, `string categoryId`, `string label`, `string tooltip`, `int x`, `int y`, `int z`, `string iconHash` (empty string for the default icon), `int colorArgb` |
| 6 | MARKER_REMOVE | `string id` |
| 7 | ICON_MANIFEST | `varint count`, then `count` × `string iconHash`. These are all icons the server currently offers. |
| 8 | ICON_DATA | `string iconHash`, `varint totalLength`, `varint offset`, `bytes chunk` |
| 9 | PLAYER_PUT | `string uuid`, `string name`, `int x`, `int y`, `int z`, `varint ttlMillis` |
| 10 | PLAYER_REMOVE | `string uuid` |

Region shapes:

| `shape` | Meaning | Shape data |
| --- | --- | --- |
| 0 | Rectangle | `int x1`, `int z1`, `int x2`, `int z2` (inclusive block corners, any order) |
| 1 | Polygon | `varint pointCount` (3..4096), then `pointCount` × (`int x`, `int z`) |
| 2 | Circle | `int centerX`, `int centerZ`, `int radius` (0..30000000) |

Rules:

- Ids are free-form strings chosen by the server, 1..128 characters.
- A payload that cannot be decoded is dropped as a whole. Polygons with more than 512 points are drawn as an outline only.
- A PUT with an existing id replaces the old entry.
- A region or marker whose category is unknown still loads. It falls into a client-side "uncategorized" group.
- Overlays always belong to the world the player is in when the data arrives. When a player changes world, the server sends `RESET` and then the full state for the new world.
- `iconHash` is the lowercase hex SHA-256 of the PNG bytes (64 characters).
- Icon PNG limits: at most 64×64 pixels and at most 32768 bytes. The client discards icons that break these limits, or whose bytes do not hash to `iconHash`.
- `ICON_DATA` chunks are at most 30000 bytes. An icon is complete once `totalLength` bytes have arrived.
- A single payload must stay below 1 MiB. Servers split large syncs into several payloads.

## Live players

`PLAYER_PUT` and `PLAYER_REMOVE` show other players on the world map and minimap. They are only sent when the server enables `livePlayers` for the viewer's world.

- `uuid` is the canonical 36-character UUID string. `name` is the player name, at most 128 characters.
- The client moves the head smoothly from the old position to the new one over the time between two updates.
- The client drops an entry that has not been refreshed within `ttlMillis`. Servers send about two send intervals plus one second.
- `RESET` also clears all live players. The client clears them on disconnect, on world change, and when the settings say `livePlayers: false`.
- Player ops are sent in their own payloads, never mixed with other ops, so older clients only drop those payloads.

Server rules (Paper plugin and Fabric server):

- A viewer only gets players from the same world. It never gets itself.
- Players in spectator mode, dead players, vanished players (Paper metadata `vanished`), players the viewer cannot see (`Player#canSee`, for `hidePlayer`), and players with the permission `voxelmap.livemap.hidden` are left out. Fabric has no vanish or permission check.
- The server checks every 5 ticks. A player who stops being visible gets `PLAYER_REMOVE` at that check. Quit, death, world change, cross-world teleport and switching to spectator send `PLAYER_REMOVE` at once.
- Positions are sent every `livePlayersIntervalTicks` ticks (default 30, range 5 to 1200), rounded up to the 5-tick check.

## `voxelmap:icon_request` payload

```
byte    protocolVersion   (= 1)
varint  count             (<= 256)
string  iconHash[count]
```

The server answers with `ICON_DATA` ops for every hash it knows. It ignores unknown hashes, and it may rate-limit the replies.

## New keys in `voxelmap:settings`

The server can only turn features off, never force them on. A missing key means "allowed".

| Key | Type | Meaning |
| --- | --- | --- |
| `regionsAllowed` | bool | Show server regions |
| `markersAllowed` | bool | Show server markers and icons |
| `minimapCacheAllowed` | bool | The minimap may fill unloaded chunks from the world map cache |
| `caveViewAllowed` | bool | World map cave / Y-slice view |
| `map3dAllowed` | bool | 3D map and 3D data capture |
| `netherScale` | number or null | Overworld-to-Nether coordinate ratio (vanilla 8). `null` means the client uses its own setting |
| `livePlayers` | bool | Live player positions are on for this world. Unlike the other keys this one is off by default and must be turned on in the server config |
| `worldDisplayName` | string or null | Name shown in the top-right corner of the world map instead of the default server/world text. Display only, not used for data keys. `null` keeps the default |

Server config only (not sent to clients): `livePlayersIntervalTicks`, a whole number from 5 to 1200, default 30.

Example `voxelmap.json`:

```json
{
  "defaultConfig": {
    "livePlayers": true,
    "livePlayersIntervalTicks": 30
  },
  "worldOverrides": [
    {
      "worlds": ["minecraft:the_end"],
      "settings": { "livePlayers": false }
    }
  ]
}
```
