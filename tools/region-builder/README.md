# region-builder

A command line tool that turns an OpenStreetMap extract into the **region
packages** the Pathways app downloads, and lists them in the **catalog** the app
reads. The formats are specified in [docs/REGION_PACKAGES.md](../../docs/REGION_PACKAGES.md).

A package of one region is three files:

| file            | made by                                                    |
| --------------- | ---------------------------------------------------------- |
| `map.pmtiles`   | [Planetiler](https://github.com/onthegomap/planetiler), OpenMapTiles schema, zoom 0–14 |
| `search.sqlite` | this tool (SQLite + FTS5): places, streets and addresses   |
| `routing.zip`   | GraphHopper, profiles `car`, `bike`, `foot` (+ landmark data), by `core:routing-graphhopper` — the code the app reads it with |

## Requirements

- JDK 21 (the Gradle build finds it; the tool itself needs 21 too).
- About 8 GB of RAM for a city-sized extract (Planetiler 4 GB, GraphHopper 6 GB,
  one after the other). Large extracts need more: about 1 GB of heap per 100 MB of
  `.osm.pbf` for the routing graph, see [Memory](#memory).
- Disk: the first build downloads about **1.4 GB** of global source data that
  Planetiler needs (see [Planetiler's source data](#planetilers-source-data));
  every package after that needs about three times the size of its extract.
- Internet access for the first build.

## Walkthrough: Bremen

Bremen is small (21 MB) and builds in about a minute once the source data is in
place.

```sh
# 1. Build the tool (from the repository root).
./gradlew :tools:region-builder:installDist
alias region-builder=$PWD/tools/region-builder/build/install/region-builder/bin/region-builder

# 2. Download the extract. Working files go to tools/region-builder/work/, which git ignores.
mkdir -p tools/region-builder/work && cd tools/region-builder
curl -L -o work/bremen-latest.osm.pbf \
  https://download.geofabrik.de/europe/germany/bremen-latest.osm.pbf

# 3. Build the package. The first run also downloads Planetiler and its source data.
region-builder build \
  --pbf work/bremen-latest.osm.pbf \
  --id europe/germany/bremen --name Bremen \
  --out work/site --work work

# 4. List everything in work/site as work/site/catalog.json.
region-builder catalog --root work/site

# 5. Serve it.
cd work/site && python -m http.server 8000
```

Without installing, `./gradlew :tools:region-builder:run --args="build --pbf …"`
works too (relative paths then start at `tools/region-builder/`).

Now point a debug build of the app at it:

```sh
# Android emulator: the host is 10.0.2.2.
./gradlew :androidApp:installDebug -Ppathways.catalogUrl=http://10.0.2.2:8000/catalog.json

# A phone on USB: forward the port, then use localhost.
adb reverse tcp:8000 tcp:8000
./gradlew :androidApp:installDebug -Ppathways.catalogUrl=http://localhost:8000/catalog.json
```

(or put `pathways.catalogUrl=…` in `~/.gradle/gradle.properties`). Debug builds
allow plain `http`; release builds only talk `https`. Open the region browser: Europe
→ Germany → Bremen, download, and the map, search and routing work offline.

What a build looks like (a 2026 laptop, 16 cores; Bremen extract of 2026-12-16):

| step           | time | result                |
| -------------- | ---- | --------------------- |
| map tiles      | 41 s | `map.pmtiles` 11.4 MB |
| search index   | 3 s  | `search.sqlite` 32.8 MB (166 000 rows, 146 000 of them house addresses) |
| routing graph  | 8 s  | `routing.zip` 12.0 MB |

## Commands

### `build`

```
region-builder build --pbf FILE --id REGION-ID --name NAME --out DIR [options]
```

| option | meaning |
| ------ | ------- |
| `--pbf` | The extract, `.osm.pbf` (or `.osm`). [Geofabrik](https://download.geofabrik.de) offers regions; [BBBike](https://extract.bbbike.org) cuts cities. |
| `--id` | The region's id, a path of lowercase segments: `europe/germany/bremen`. It is the catalog tree: `europe/germany` is its parent. |
| `--name` | The name shown in the app. |
| `--out` | Output root. The package goes to `<out>/<id>/<version>/`. Serve this folder. |
| `--work` | Downloads and scratch files (default `./work`). Can be reused between builds and regions. |
| `--version` | The package version, `YYYY-MM-DD`. Default: the date in the extract's header. |
| `--bbox` | `west,south,east,north`. Default: the extent Planetiler took from the extract's header (it follows the border; the box around all nodes is wider, because extracts include whole ways that cross the border). |
| `--steps` | Build only some of `map,search,routing`. Handy to redo one part; the first build needs all. |
| `--planetiler-heap` | Heap for Planetiler (default `4g`). |
| `--planetiler-jar` | Use your own Planetiler jar instead of the pinned release. |
| `--no-download` | Do not fetch missing source data; fail instead. |

Output, for `europe/germany/bremen` with the data of 2026-12-16:

```
site/europe/germany/bremen/2026-12-16/
  map.pmtiles
  search.sqlite
  routing.zip
  region.json        ← the package's entry for the catalog (with sizes and sha256)
```

New data goes into a new version directory; older ones stay until you delete them.

### `catalog`

```
region-builder catalog --root DIR [--regions regions.json]
```

Scans `<root>` for `region.json` files, keeps the newest version of each region,
checks that the files exist with the recorded size, adds grouping nodes for every
parent id (`europe`, `europe/germany`, …) and writes `<root>/catalog.json`. Run it
again after every `build`.

Grouping nodes are named after their id (`north-america` becomes "North America")
and span the regions below them. To choose names or extents, pass a
`regions.json`:

```json
[
  { "id": "europe", "name": "Europe" },
  { "id": "europe/germany", "name": "Deutschland", "bbox": [5.8, 47.2, 15.1, 55.1] }
]
```

A name here also replaces the one a package was built with.

## How the parts are built

**Map.** The builder runs Planetiler's OpenMapTiles profile in a separate process
and checks the PMTiles header afterwards. Planetiler's profile is not on Maven
Central, and its releases from 0.11 on need Java 25, so the tool downloads the
pinned release (0.10.2, the newest for Java 21, checked against its SHA-256) into
`<work>/tools/` the first time. Map data © OpenStreetMap contributors (ODbL); the
OpenMapTiles schema requires the credit "© OpenMapTiles" on maps made with the
tiles.

**Search.** Two passes over the extract with GraphHopper's OSM reader: ways first
(to learn which nodes locate them), then nodes. Rows:

- places (`place=city|town|village|hamlet|suburb|…`) → `City`, `Town`, `Village`, `Suburb`;
- streets (named `highway=*` roads and paths; the segments of one street in one
  locality become one row) → `Street`;
- named shops, food, transport, lodging, leisure, health, fuel, offices and the
  like → their category, or `Other`;
- house addresses (`addr:street` + `addr:housenumber`, also on points of interest)
  → `Address`, named `Street 12`, displayed `Street 12, City`.

The locality shown after a street is the `addr:city` tag, or the nearest city,
town or village within 25 km. `rank` is on a 0–100 scale (city 95, town 85, village
70, suburb 60, streets 34–40, points of interest 8–32, addresses 4); the schema is
the one in the format document, with the `meta` rows `schema_version`,
`region_id` and `osm_date`. Not indexed: relations (such as multipolygon
buildings or boundary relations) and unnamed things without addresses.

**Routing.** `core:routing-graphhopper` imports the extract with GraphHopper
(`RoutingGraphBuilder`), including landmark data for fast queries, and the tool
zips the graph folder. The app reads graphs with the same code, which is why a
graph only works with the app version it was built for: the GraphHopper version is
pinned in `gradle/libs.versions.toml` and the profiles live in
`core/routing-graphhopper`. Rebuild packages after changing either.

## Planetiler's source data

The OpenMapTiles profile needs three global datasets, which Planetiler downloads
into `<work>/sources/` on the first build (this is what `--download` does, and the
builder passes it unless you pass `--no-download`):

| data                      | size    | source |
| ------------------------- | ------- | ------ |
| OSM water polygons        | ~940 MB | osmdata.openstreetmap.de |
| Natural Earth (SQLite)    | ~430 MB | naciscdn.org |
| lake centerlines          | ~80 MB  | github.com/acalcutt/osm-lakelines |

They are reused by every later build. To work offline, download them once on a
connected machine, copy `<work>/sources/` over, and pass `--no-download`.

## Memory

- **Map:** `--planetiler-heap`, about the size of the extract and at least `2g`.
  Planetiler also uses memory-mapped temp files in `<work>/tmp/`.
- **Search:** grows with the number of named ways and addresses, not nodes: under
  1 GB for Bremen, roughly 8 GB for a country. Run with `JAVA_OPTS=-Xmx12g`.
- **Routing:** GraphHopper keeps the whole graph in memory while importing, about
  1 GB per 100 MB of extract.

The start script reads `JAVA_OPTS` (default `-Xmx6g`).

## Troubleshooting

- *"Planetiler failed … see its output above"*: out of memory (raise
  `--planetiler-heap`), no network for the first run, or a full disk.
- *"Out of memory while building the routing graph"*: raise `JAVA_OPTS=-Xmx…`.
- *`catalog` says a file's size differs from `region.json`*: a package was
  rebuilt or copied half-way; run `build` for it again.
- *The app says the graph was built by an incompatible version*: rebuild the
  package with this checkout of the tool.
- Tests: `./gradlew :tools:region-builder:test`. `BremenPackageTest` additionally
  checks the real package of the walkthrough (PMTiles header, SQLite schema and a
  full-text query, a route through the GraphHopper graph) when `work/site` exists,
  and is skipped otherwise.
