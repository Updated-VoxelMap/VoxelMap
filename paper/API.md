# VoxelMap Paper API

The VoxelMap Paper plugin lets other plugins show categories, regions, markers and custom icons on the VoxelMap world map and minimap of connected clients.

The plugin stores the overlays in memory. Players get the full state of their current world when they join or change world, and every change you make is sent right away to listening players in that world. Nothing is saved to disk, so register your overlays again in `onEnable`.

## Getting the API

Add `depend: [VoxelMap]` (or `softdepend`) to your `plugin.yml`, compile against the VoxelMap Paper jar (`compileOnly`), and look up the service:

```java
VoxelMapApi api = Bukkit.getServicesManager().load(VoxelMapApi.class);
```

## Methods

| Method | Purpose |
| --- | --- |
| `void putCategory(OverlayCategory category)` | Add or replace a category. Categories are shared by all worlds |
| `boolean removeCategory(String id)` | Remove a category |
| `String registerIcon(byte[] png)` | Register a PNG icon (at most 64×64 pixels and 32768 bytes) and return its SHA-256 hash |
| `void putRegion(World world, OverlayRegion region)` | Add or replace a region in a world |
| `boolean removeRegion(World world, String id)` | Remove a region |
| `void putMarker(World world, OverlayMarker marker)` | Add or replace a marker in a world |
| `boolean removeMarker(World world, String id)` | Remove a marker |
| `void hidePlayer(Plugin owner, UUID player)` | Hide a player from the live player map at once |
| `void showPlayer(Plugin owner, UUID player)` | Undo your hide (other owners' hides stay) |
| `boolean isPlayerHidden(UUID player)` | Whether any owner hides the player |
| `void setPlayerFilter(Plugin owner, BiPredicate<Player, Player> visible)` | Set your `(viewer, target)` visibility filter, `null` removes it |

Invalid input throws `IllegalArgumentException`. Ids are 1 to 128 characters long. A polygon has 3 to 4096 points. A marker's `iconHash` must be `""` for the default icon, or a hash returned by `registerIcon`. A region or marker with an empty or unknown `categoryId` shows up as "uncategorized". The methods are thread-safe.

The model classes live in `com.mamiyaotaru.voxelmap.server.overlay`.

## Example

```java
VoxelMapApi api = Bukkit.getServicesManager().load(VoxelMapApi.class);
World world = Bukkit.getWorld("world");

api.putCategory(new OverlayCategory("claims", "Claims", 0xFF33AA33, true, 0));

api.putRegion(world, new OverlayRegion(
        "claim-spawn", "claims", "Spawn", "Protected area",
        0x4033AA33, 0xFF33AA33,
        new OverlayRegion.Rectangle(-50, -50, 50, 50),
        null));

api.putRegion(world, new OverlayRegion(
        "claim-castle", "claims", "Castle", "Owned by Steve",
        0x40AA3333, 0xFFAA3333,
        new OverlayRegion.Polygon(List.of(
                new OverlayRegion.Point(100, 100),
                new OverlayRegion.Point(160, 100),
                new OverlayRegion.Point(130, 150))),
        new OverlayRegion.YRange(60, 120)));

byte[] png = getResource("shop.png").readAllBytes();
String shopIcon = api.registerIcon(png);
api.putMarker(world, new OverlayMarker("shop-1", "claims", "Shop", "Open daily", 12, 64, -8, shopIcon, 0xFFFFFFFF));

api.removeRegion(world, "claim-spawn");
```

## Without code: `overlays.json`

If you don't want to write a plugin, you can put static overlays in `plugins/VoxelMap/overlays.json`. Icons go into `plugins/VoxelMap/icons/` as PNG files, at most 64×64 pixels and 32 KB each. Markers reference an icon by its file name without `.png`.

On a Fabric server, the same files are named `config/voxelmap-overlays.json` and `config/voxelmap-icons/`. `/voxelmap reload` reloads them there.

```json
{
  "categories": [
    { "id": "claims", "name": "Claims", "color": "#00FF00", "defaultVisible": true, "sortOrder": 1 }
  ],
  "worlds": {
    "minecraft:overworld": {
      "regions": [
        { "id": "spawn", "category": "claims", "label": "Spawn", "tooltip": "Protected", "fill": "#40FFAA00", "stroke": "#FFFFAA00", "rect": [-40, -40, 40, 40] },
        { "id": "base", "category": "claims", "label": "Base", "polygon": [[60, -30], [140, -50], [170, 20]] },
        { "id": "arena", "label": "Arena", "circle": [-100, 80, 35] }
      ],
      "markers": [
        { "id": "shop", "category": "claims", "label": "Shop", "tooltip": "Diamonds", "x": 20, "y": 70, "z": 60, "icon": "info", "color": "#FF4040" }
      ]
    }
  }
}
```

Colors are `#RRGGBB` or `#AARRGGBB`. The world keys are the dimension ids, for example `minecraft:the_nether`.
