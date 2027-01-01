# Changelog

## 0.1.2

- Batched marker, friend and player icon drawing and culled structure markers to the visible map area
- Kept all waypoint markers (including global and non-editable ones) visible on the cave layer
- Cached marker snapshots and friend snapshots, and reduced per-frame HUD allocations
- Made surface tile caching version-driven with incremental chunks and rotation-aware bounds
- Cached backdrop textures across resource reloads and saved config changes off the client tick


## 0.1.1

- Pre-composed the HUD parchment backdrop and nine-slice frame into cached textures so rendering takes two draw calls per frame
- Cached flat quad batches for visible surface atlas tiles across frames, refreshing at most once per second for newly surveyed chunks
- Cached landmark marker snapshots (500 ms TTL) and sorted `HudLayers.snapshot()` lists instead of rebuilding them every frame
- Precomputed rotation trigonometry once per frame in `HudMapTransform`
- Passed visible world bounds to Antique Atlas: Caverns (`renderInBounds`, with fallback to `render`) to cull off-screen cave regions from the HUD

## 0.1.0

- Added a live north-up minimap HUD in the top-right corner, drawn with Antique Atlas 4 tiles, markers and player arrow on the atlas parchment
- Added a turning player arrow while the map stays north-up, with an optional `rotate = true` mode that turns the map instead
- Added edge-clamped waypoint and structure markers, plus other online players in the current dimension
- Added `G` to toggle the HUD and `[` / `]` to zoom, all rebindable under **Controls → Antique Atlas: Glimpse**
- Added the automatic **Caves at Y** HUD layer when Antique Atlas: Caverns is installed, switching underground and back to the surface above ground
- Added editable options for map size, zoom, margin, rotation, compass, coordinates, markers, players and automatic caves
