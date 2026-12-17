# Third-party material in `core:map`

The offline map style, sprites and fonts below are bundled under
`src/commonMain/composeResources/files/map/`. Their license texts are in
[licenses/](licenses/). Everything here is compatible with GPL-3.0-or-later.

## Style: OSM Liberty

- Source: <https://github.com/maputnik/osm-liberty> (`style.json`, gh-pages branch)
- Code license: BSD 3-clause, derived from Mapbox's OSM Bright
  ([licenses/OSM-Liberty.md](licenses/OSM-Liberty.md))
- Design license: CC-BY 3.0 (OSM Bright); the OpenMapTiles schema is CC-BY 4.0

`files/map/style.json` is OSM Liberty with these changes, so that it works fully offline:

- the `openmaptiles` and `natural_earth_shaded_relief` sources, the `sprite` and
  `glyphs` URLs, and the raster `natural_earth` layer are removed;
- `text-font` is mapped to the bundled `roboto-regular` / `roboto-medium` stacks
  (Roboto Condensed Italic became Roboto Regular).

`MapStyleBuilder` adds, at runtime, one `pmtiles://file://…` source per installed
region, a copy of every layer for each source, and the `file://` sprite and glyph URLs.
`DarkStyle` derives the dark variant by inverting the lightness of every colour.

**Attribution required.** OpenMapTiles asks that maps using its schema visibly credit
"OpenMapTiles", and the ODbL requires crediting OpenStreetMap. `PathwaysMap` always shows
"© OpenMapTiles © OpenStreetMap contributors" (string `map_attribution`); do not remove it.

## Sprites: Maki icons

`files/map/sprite/` is OSM Liberty's sprite sheet (`sprites/osm-liberty*.{json,png}`),
built from [Maki](https://github.com/mapbox/maki) icons, CC0 1.0. The right arrow is
public domain.

## Fonts: Roboto

`files/map/glyphs/roboto-regular` and `roboto-medium` are Roboto, Copyright 2011 Google
Inc., licensed under the Apache License 2.0 ([licenses/Apache-2.0.txt](licenses/Apache-2.0.txt)),
as protocol buffer glyph ranges prebuilt by
[orangemug/font-glyphs](https://github.com/orangemug/font-glyphs) (gh-pages branch). Empty
ranges are left out; Roboto covers Latin, Greek and Cyrillic, not CJK.

## Updating

`files/map/assets.txt` lists the files MapLibre reads from disk. When you change any of them,
raise its first line (the version): installed copies are replaced when the version changes.
