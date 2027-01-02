<h1 align="center">
  <img src=".github/logo.png" alt="Antique Atlas 4: Glimpse" width="720">
</h1>

<div align="center">

[![modrinth](https://cdn.jsdelivr.net/npm/@intergrav/devins-badges@3/assets/cozy/available/modrinth_vector.svg)](https://modrinth.com/mod/antique-atlas-glimpse)
[![curseforge](https://cdn.jsdelivr.net/npm/@intergrav/devins-badges@3/assets/cozy/available/curseforge_vector.svg)](https://www.curseforge.com/minecraft/mc-mods/antique-atlas-glimpse)
[![github](https://cdn.jsdelivr.net/npm/@intergrav/devins-badges@3/assets/cozy/available/github_vector.svg)](https://github.com/xhyrom/antique-atlas-glimpse)

![fabric](https://cdn.jsdelivr.net/npm/@intergrav/devins-badges@3/assets/cozy/supported/fabric_vector.svg)
![neoforge](https://cdn.jsdelivr.net/npm/@intergrav/devins-badges@3/assets/cozy/supported/neoforge_vector.svg)

[![ko-fi](https://cdn.jsdelivr.net/npm/@intergrav/devins-badges@3/assets/cozy/donate/kofi-singular-alt_vector.svg)](https://ko-fi.com/xhyrom)

</div>

**Antique Atlas: Glimpse** adds a live minimap HUD to [Antique Atlas 4](https://modrinth.com/mod/antique-atlas-4): a small north-up page of your atlas in the top-right corner, drawn in the same ink on parchment.

## What is Antique Atlas: Glimpse?

Antique Atlas 4 shows your map when you open the book. Glimpse keeps a piece of it on screen while you play: the atlas's own tiles and markers on parchment, with a frame, coordinates tag and your player arrow. Only chunks you have explored on the surface map are drawn, so what you have not explored stays blank parchment.

The map stays north-up and the N/E/S/W letters stay put; the player arrow turns to show your facing. Set `rotate = true` to turn the map around you instead.

Waypoints and other online players clamp to the map edge when out of view. Structure markers appear only while they are inside the map, and are hidden on the cave layer. The HUD hides while a screen is open (inventory, chat, the atlas itself), with the debug screen (`F3`) and with the HUD hidden (`F1`).

## How do I use it?

Join a world and the minimap appears in the top-right corner, blank parchment until you have explored. `G` toggles the HUD and `[` / `]` zoom; all three can be rebound under **Controls → Antique Atlas: Glimpse**.

| **Surface · north-up** | **Caves at Y · with Antique Atlas: Caverns** |
| :---: | :---: |
| ![Surface HUD](.github/screenshots/hud-surface.png) | ![Caves at Y HUD](.github/screenshots/hud-caves.png) |
| The map stays north-up and the player arrow turns. | Switches automatically while underground, with a `Caves at Y <y>` badge. |

Glimpse is configured from `config/antique-atlas-glimpse.toml`: `enabled`, `mapSize`, `zoom`, `margin`, `rotate`, `showCompass`, `showCoordinates`, `showMarkers`, `showPlayers` and `autoCaves`.

## With Antique Atlas: Caverns

If [Antique Atlas: Caverns](https://github.com/xhyrom/antique-atlas-caverns) is installed, Glimpse shows its Caves at Y slice on the HUD while you are under a solid roof underground, following your feet Y with a `Caves at Y <y>` badge. Above ground (or in open ravines, under trees and underwater) it stays on the surface map. This works whichever layer the atlas book is showing, and can be turned off with `autoCaves = false`.

## Supported versions

| Minecraft | Fabric | Quilt | NeoForge / Forge |
| --- | :---: | :---: | :---: |
| 1.21.1 | ✅ | ✅ | via Connector |
| 1.20.1 | planned | planned | planned |

Antique Atlas 4 itself is a Fabric mod, so Glimpse is **Fabric-only** too. On NeoForge and Forge, install [Connector](https://modrinth.com/mod/connector) and [Forgified Fabric API](https://modrinth.com/mod/forgified-fabric-api) and use the Fabric jar, exactly as you would for Antique Atlas 4. The Connector route has not been separately tested yet.

Required mods: [Antique Atlas 4](https://modrinth.com/mod/antique-atlas-4), [Surveyor](https://modrinth.com/mod/surveyor), [Fabric API](https://modrinth.com/mod/fabric-api) (plus Connector and FFAPI on NeoForge/Forge). Optional: [Antique Atlas: Caverns](https://github.com/xhyrom/antique-atlas-caverns) for the automatic cave HUD layer.

## Licensing + Credit

Code is licensed under **LGPL-3.0-or-later**; original textures and visual assets are licensed under **CC BY-NC-SA 4.0**. Please match these licenses for add-ons or resource packs that adapt this project, as the Antique Atlas ecosystem requests.

- [Antique Atlas 4](https://github.com/sisby-folk/antique-atlas) by Hunternif, tyra314, Sisby folk and contributors — the map, tiles, markers and ink-on-parchment art style this add-on builds on.
- [Surveyor](https://github.com/sisby-folk/surveyor) by Sisby folk and contributors — the terrain and landmark backend.

Glimpse is an unofficial add-on and is not affiliated with the Antique Atlas or Surveyor maintainers.
