# Region packages

Pathways works offline. Everything it needs for an area — map, search, routing —
comes in a **region package** that the user downloads from the **catalog**.
`tools/region-builder` produces both from OpenStreetMap data; the app reads them
in `core:data` (download, install), `core:map`, `core:search` and `core:routing`.

The Kotlin types for everything below live in `core:model`
(`dev.neoworks.pathways.core.model.Regions.kt`) and are shared by the app and
the builder, so the format cannot drift between them.

## Catalog (`catalog.json`)

Served at the URL in `AppConfig.catalogUrl`. Schema version **1**.

```json
{
  "schemaVersion": 1,
  "generatedAt": "2026-12-01T04:00:00Z",
  "regions": [
    { "id": "europe", "name": "Europe", "bbox": [-25.0, 34.0, 45.0, 72.0] },
    { "id": "europe/germany", "name": "Germany", "bbox": [5.8, 47.2, 15.1, 55.1] },
    {
      "id": "europe/germany/bremen",
      "name": "Bremen",
      "bbox": [8.48, 53.01, 8.99, 53.61],
      "package": {
        "version": "2026-12-01",
        "files": [
          { "kind": "map",     "url": "europe/germany/bremen/2026-12-01/map.pmtiles",   "sizeBytes": 41234567, "sha256": "…" },
          { "kind": "search",  "url": "europe/germany/bremen/2026-12-01/search.sqlite", "sizeBytes": 9876543,  "sha256": "…" },
          { "kind": "routing", "url": "europe/germany/bremen/2026-12-01/routing.zip",   "sizeBytes": 23456789, "sha256": "…" }
        ]
      }
    }
  ]
}
```

- **`id`** is a lowercase path (`[a-z0-9-]` segments joined by `/`). The tree is
  implied by it: the parent of `europe/germany/bremen` is `europe/germany`. A
  region's parent always appears in the list.
- **`bbox`** is `[west, south, east, north]` in WGS84 degrees.
- **`package`** is absent on pure grouping nodes. A node may have both children
  and a package (e.g. a small country that can also be downloaded whole).
- **`url`** is resolved against the catalog URL, so a catalog and its files can
  move together. Absolute URLs are allowed.
- **`sha256`** is lowercase hex of the file as served. The app verifies it
  before installing.
- Clients ignore unknown fields. A client refuses a catalog whose
  `schemaVersion` is higher than it knows; incompatible changes bump it.

## Package files

| kind      | file            | contents |
| --------- | --------------- | -------- |
| `map`     | `map.pmtiles`   | [PMTiles v3](https://github.com/protomaps/PMTiles) archive of Mapbox Vector Tiles, zoom 0–14, OpenMapTiles schema (as produced by [Planetiler](https://github.com/onthegomap/planetiler)). |
| `search`  | `search.sqlite` | SQLite database, see below. |
| `routing` | `routing.zip`   | A zipped GraphHopper graph directory, extracted to `routing/` on install. Built with the same GraphHopper version as the app (`libs.versions.toml` → `graphhopper`) and the profiles `car`, `bike`, `foot`. |

The routing graph contains landmark data (GraphHopper "LM") for the three profiles,
and it is only readable by the GraphHopper version and profile setup it was built
with: both live in `core:routing-graphhopper`, which `tools/region-builder` uses to
build it. After changing either, rebuild the packages.

`tools/region-builder` writes packages to `<root>/<region id>/<version>/` (the
three files plus a `region.json` holding the catalog entry) and `catalog.json` to
`<root>`; see its [README](../tools/region-builder/README.md) for a walkthrough.

### Search index (`search.sqlite`)

```sql
CREATE TABLE meta (key TEXT PRIMARY KEY, value TEXT NOT NULL);
-- rows: ('schema_version', '1'), ('region_id', 'europe/germany/bremen'), ('osm_date', '2026-12-01')

CREATE TABLE place (
  id        INTEGER PRIMARY KEY,
  osm_id    TEXT NOT NULL,      -- n123 / w45 / r6
  name      TEXT NOT NULL,
  category  TEXT NOT NULL,      -- a PlaceCategory name, e.g. 'Food'
  lat       REAL NOT NULL,
  lon       REAL NOT NULL,
  address   TEXT,               -- display string, e.g. 'Obernstraße 12, Bremen'
  rank      INTEGER NOT NULL    -- higher = more important (city > village > shop)
);
-- Reverse lookup ("what is here?") queries a small lat/lon box.
CREATE INDEX place_lat_lon ON place(lat, lon);

-- Full-text index over names and addresses; unicode61 strips diacritics.
CREATE VIRTUAL TABLE place_fts USING fts5(
  name, address,
  content='place', content_rowid='id',
  tokenize='unicode61 remove_diacritics 2', prefix='2 3 4'
);
```

How `core:search` uses it (`SqlitePlaceSearch`): the file is opened read-only with
the bundled SQLite. A query is every typed word as a phrase, the last one as a prefix,
ranked by `bm25(place_fts, 10, 1)` (name matches weigh ten times an address match).
The ranker adds a bonus for `rank` and for being near the user, so **`rank` should
range from 0 (a shop) to about 100 (a country capital)**; categories not in
`PlaceCategory` are shown as `Other`. Reverse lookup reads the rows in a box of 30,
100, then 300 m around the point and takes the nearest.

## On the device

```
<AppDirectories.regions>/
  europe/germany/bremen/
    map.pmtiles
    search.sqlite
    routing/          ← extracted routing.zip
```

Files are downloaded to `AppDirectories.downloads`, verified, then moved into
place, so a region directory only ever contains complete files. Updating a
region installs the new version next to the old one and swaps them when done.

A region's directory can also hold the directories of its child regions
(`europe/germany/map.pmtiles` next to `europe/germany/bremen/`), so installing,
updating and deleting only touch the three entries above, never the directory as
a whole.

### How the app installs a package

1. Download each file to `downloads/<id with / as ~>/<version>/<name>.part`,
   resuming with an HTTP `Range` request if a partial file exists; the file is
   renamed once complete. A server that ignores `Range` just restarts the file.
2. Check size and `sha256` of every file; a mismatch deletes the file and fails
   the download as corrupted.
3. Build the new files in `regions/.staging/<id>/new/` (`routing.zip` is
   unpacked into `routing/`), move the old ones to `.staging/<id>/previous/`,
   move the new ones into the region directory, write a `committed` marker, then
   delete the staging directory. After a crash the next start rolls back a
   commit that has no marker.
4. Record the region (version, size, kinds, install time) in the app database.

Before starting, the app checks for free space: the files still to download, plus
twice the size of `routing.zip` for unpacking, plus 64 MB of headroom.

A catalog to try the app against is in [sample-catalog.json](sample-catalog.json)
(its hashes are fake, so downloads from it fail verification). Point a debug
build at your own catalog with `./gradlew :androidApp:installDebug
-Ppathways.catalogUrl=https://example.org/catalog.json`.
