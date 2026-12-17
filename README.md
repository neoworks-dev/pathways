# Pathways

An open source, offline-first navigation app built on OpenStreetMap, for
Android and iOS.

- **Region browser** — download maps by continent, country and region
- **Offline map** — vector maps (PMTiles) drawn with MapLibre
- **Offline search** — places and addresses from the downloaded regions
- **Navigation** — route planning and turn-by-turn guidance for car, bike and
  foot (GraphHopper; Android for now)

> Status: early development.

## Building

Requirements: JDK 21, the Android SDK (API 36), and — until it is published —
a checkout of the Neoworks design system next to this repository:

```
neoworks/
  pathways/                              ← this repository
  neoworks.dev/packages/ui-compose/      ← design system
```

If it lives elsewhere, set its path in `local.properties` (this checkout) or
`~/.gradle/gradle.properties` (all checkouts):

```properties
neoworks.uiCompose.path=/path/to/ui-compose
```

Then:

```sh
./gradlew :androidApp:installDebug        # build and install on a device
./gradlew check                           # tests and lint
./gradlew :shared:compileKotlinIosArm64   # check iOS code compiles (works on Linux)
```

Building the iOS app itself needs macOS and Xcode; see
[iosApp/README.md](iosApp/README.md).

## Map data

The app downloads region packages listed in a catalog. To build your own from
an OpenStreetMap extract, see [tools/region-builder](tools/region-builder) and
[docs/REGION_PACKAGES.md](docs/REGION_PACKAGES.md).

Map data © [OpenStreetMap contributors](https://www.openstreetmap.org/copyright),
available under the ODbL. The map style is [OSM Liberty](https://github.com/maputnik/osm-liberty)
(BSD / CC-BY, © [OpenMapTiles](https://openmaptiles.org/)) with Maki icons (CC0) and
Roboto glyphs (Apache 2.0); details in [core/map/NOTICE.md](core/map/NOTICE.md).
The app shows "© OpenMapTiles © OpenStreetMap contributors" on the map.

## Contributing

See [CONTRIBUTING.md](CONTRIBUTING.md) and
[docs/ARCHITECTURE.md](docs/ARCHITECTURE.md).

## License

[GPL-3.0-or-later](LICENSE).
