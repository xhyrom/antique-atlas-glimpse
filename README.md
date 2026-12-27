<h1 align="center">
  <img src=".github/logo.png" alt="Antique Atlas 4: Glimpse" width="720">
</h1>

<div align="center">

[![github](https://cdn.jsdelivr.net/npm/@intergrav/devins-badges@3/assets/cozy/available/github_vector.svg)](https://github.com/xhyrom/antique-atlas-glimpse)

![fabric](https://cdn.jsdelivr.net/npm/@intergrav/devins-badges@3/assets/cozy/supported/fabric_vector.svg)

[![ko-fi](https://cdn.jsdelivr.net/npm/@intergrav/devins-badges@3/assets/cozy/donate/kofi-singular-alt_vector.svg)](https://ko-fi.com/xhyrom)

</div>

**Antique Atlas: Glimpse** adds a live minimap HUD to [Antique Atlas 4](https://modrinth.com/mod/antique-atlas-4): a small north-up page of your atlas in the top-right corner, drawn in the same ink on parchment.

## What is Antique Atlas: Glimpse?

Antique Atlas 4 shows your map when you open the book. Glimpse keeps a piece of it on screen while you play.

- **North-up map**: the map is locked with north at the top and the N/E/S/W letters stay put; the player arrow turns to show your facing. Set `rotate = true` if you prefer the map to turn around you instead.
- **Same map as the book**: Glimpse draws the atlas's own tiles and markers. It does not scan the world itself, so what you have not explored stays blank parchment.
- **Markers**: waypoints and structure markers show on the HUD. Ones outside the view stick to the edge, slightly faded.
- **Players**: other online players whose position Surveyor shares with you show up the same way.
- **Coordinates**: your `x, y, z` sit on a small tag under the frame.
- **Caves with Caverns**: if [Antique Atlas: Caverns](https://github.com/xhyrom/antique-atlas-caverns) is installed, the HUD switches to **Caves at Y** automatically while you are under a solid roof underground (badge `Caves at Y <y>`), and returns to the surface map when you are back outside. It follows your feet Y and works whichever layer the book is showing. Turn it off with `autoCaves = false`.
- The HUD hides while a screen is open (inventory, chat, the atlas itself), with the debug screen (`F3`) and with the HUD hidden (`F1`).

<p align="center">
  <img src=".github/screenshots/hud-surface.png" alt="Glimpse HUD on the surface, north-up with the player arrow turning" width="300">
  <img src=".github/screenshots/hud-caves.png" alt="Glimpse HUD underground showing Caves at Y -31 from Antique Atlas: Caverns" width="300">
</p>

## How do I use it?

Install it and join a world. The minimap appears in the top-right corner, blank parchment until you have explored.

| Key | Action |
| --- | --- |
| `G` | Toggle the minimap |
| `]` | Zoom in |
| `[` | Zoom out |

All three can be rebound under **Controls → Antique Atlas: Glimpse**.

## Supported versions

| Minecraft | Fabric |
| --- | :---: |
| 1.21.1 | ✅ |
| 1.20.1 | planned |

Glimpse is a Fabric mod, like Antique Atlas 4. Quilt, and NeoForge/Forge through [Connector](https://modrinth.com/mod/connector), have not been tested.

Download the jar matching your Minecraft version:

- **Fabric / Quilt:** `antique_atlas_glimpse-<version>+<minecraft>.jar` (for example `antique_atlas_glimpse-0.1.0+1.21.1.jar`)

Required mods: [Antique Atlas 4](https://modrinth.com/mod/antique-atlas-4), [Surveyor](https://modrinth.com/mod/surveyor), [Fabric API](https://modrinth.com/mod/fabric-api). Optional: [Antique Atlas: Caverns](https://github.com/xhyrom/antique-atlas-caverns) for the automatic cave layer.

## Configuration

Glimpse is configured from `config/antique-atlas-glimpse.toml`:

| Option | Default | Meaning |
| --- | --- | --- |
| `enabled` | `true` | Whether the minimap is shown. |
| `mapSize` | `96` | Side length of the map in GUI-scaled pixels (48–192). |
| `zoom` | `1.0` | GUI-scaled pixels per block (0.5–3.0, higher is closer). |
| `margin` | `8` | Distance from the top and right screen edges (0–64). The map moves lower while status effect icons are shown. |
| `rotate` | `false` | `false` keeps the map north-up and turns the player arrow; `true` turns the map with your facing direction. |
| `showCompass` | `true` | Draw the N/E/S/W letters. |
| `showCoordinates` | `true` | Draw the coordinates tag. |
| `showMarkers` | `true` | Draw waypoint and structure markers. |
| `showPlayers` | `true` | Draw other online players. |
| `autoCaves` | `true` | With Antique Atlas: Caverns installed, show its Caves at Y layer while underground. |

The toggle and zoom keys save their values to this file.

## Architecture

Minecraft-free math and layout live in `common/`. Each Minecraft version has its own adapter under `versions/`, and `gradle/targets.json` lists the targets to build.

```text
common/                      layout, rotation, zoom, clamping (pure Java + JUnit)
gradle/targets.json          one entry per Minecraft version + loader
versions/1.21.1/
  shared/                    API, config, HUD rendering, layers, assets
  fabric/                    Fabric entrypoint
```

Each frame:

```text
HudRenderCallback
    │
    ▼
HudVisibility ──► HudLayout ──► HudLayers (highest priority active layer)
                                    │
                                    ▼
                    clipped map: layer tiles, markers, players, arrow
                                    │
                                    ▼
                      frame, compass, badge, coordinates
```

- **Surface layer** draws the atlas tiles around the player.
- **Caverns layer** (priority 100) takes over when Caverns is installed, `autoCaves` is on, the dimension is supported by Caverns, the player is under a solid roof, and a Caves at Y snapshot is ready. It draws Caverns' ink textures at the player's feet Y and shows the `Caves at Y <y>` badge. Glimpse talks to Caverns through a small reflective bridge (`CavernsHud`), so neither mod needs the other at build time or runtime.
- **Overlays** (markers and other players) are drawn over whichever layer is active. On the cave layer, structure markers are hidden while waypoints and players stay.

### Layer API

The map content is a `HudLayer`. The built-in surface layer has priority 0, and another mod can register one with a higher priority to take over while it is active:

```java
HudLayers.register(new HudLayer() {
    @Override
    public Identifier id() {
        return Identifier.of("example", "my_layer");
    }

    @Override
    public int priority() {
        return 200;
    }

    @Override
    public boolean isActive(HudLayerContext context) {
        return context.player() != null && context.player().isSneaking();
    }

    @Override
    public void render(HudLayerRenderContext context) {
        // draw inside the clipped map; context.map() converts world to screen
    }
});
```

A layer that throws is logged once and disabled, and the next one takes over.

### Building

```bash
./gradlew test     # layout, math, config, layer registry and visibility tests
./gradlew build    # builds build/libs/antique_atlas_glimpse-<version>+1.21.1.jar
./gradlew :targets:1.21.1-fabric:runClient
```

### Current limitations

- Only chunks explored on the atlas are drawn.
- Markers without a single position (area landmarks) are not shown.
- No entity radar, and only your current dimension is shown.
- No cave map without Antique Atlas: Caverns; underground you see the surface above you.
- The automatic cave switch checks a 3×3 footprint for a solid, non-leaf roof above your eye. Open ravines, tree canopies and water stay on the surface map, but a tall player-built roof at the surface also counts as underground.
- The cave HUD always uses Caves at Y; the other book layers (All caves, Shallow, Deep) are only shown in the atlas book.

## Licensing + Credit

Code is licensed under **LGPL-3.0-or-later**; original textures and visual assets are licensed under **CC BY-NC-SA 4.0**. Please match these licenses for add-ons or resource packs that adapt this project, as the Antique Atlas ecosystem requests.

- [Antique Atlas 4](https://github.com/sisby-folk/antique-atlas) by Hunternif, tyra314, Sisby folk and contributors — the map, tiles, markers and ink-on-parchment art style this add-on builds on.
- [Surveyor](https://github.com/sisby-folk/surveyor) by Sisby folk and contributors — the terrain and landmark backend.

Glimpse is an unofficial add-on and is not affiliated with the Antique Atlas or Surveyor maintainers.
