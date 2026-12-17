# Architecture

Pathways is a Kotlin Multiplatform app for Android and iOS with a Compose
Multiplatform UI. Most code is shared; platform code is limited to what must
touch the OS (files, location, background work, the routing engine).

## Modules

```
androidApp/            Android shell: Application, Activity, manifest
iosApp/                iOS shell (Xcode project; see iosApp/README.md)
shared/                The app as a whole: Koin setup, navigation graph, App()

feature/map            Home screen: the map, my location, place card
feature/regions        Region browser, downloads, installed regions
feature/search         Place search
feature/navigation     Route planner and turn-by-turn guidance

core/model             Plain data types shared by everything (no dependencies)
core/common            AppConfig, AppDirectories, AppDispatchers
core/database          The app's own database (installed regions)
core/data              Catalog, downloads, installed regions (repositories)
core/location          LocationProvider (GPS)
core/map               PathwaysMap composable (MapLibre)
core/search            PlaceSearch over the regions' search indexes
core/routing           RoutingEngine (GraphHopper on Android)
core/routing-graphhopper  GraphHopper as plain JVM code (profiles, graph import, router),
                       shared by core:routing and tools/region-builder

tools/region-builder   JVM command line tool that builds region packages
build-logic/           Gradle convention plugins
```

### Dependency rules

- `feature:*` modules depend on `core:*` modules, **never on each other**. A
  feature exposes a route class and a `NavGraphBuilder` extension; `shared`
  wires features together in `App.kt` by passing callbacks.
- `core:*` modules depend only on `core:model`, `core:common` and, where
  needed, `core:data`. Nothing depends on `shared` or a `feature:*` module.
- Each `core:*` module exposes **interfaces** (`RegionCatalogRepository`,
  `PlaceSearch`, `RoutingEngine`, …) and binds the implementation in its Koin
  module. Implementations are `internal`.
- Libraries stay behind the module that uses them: only `core:map` knows
  MapLibre, only `core:routing` knows GraphHopper.

## Layers inside a feature (MVVM)

```
Screen (Composable)  ←  UiState (immutable data class)  ←  ViewModel  →  repositories (core:*)
        └─ user actions as ViewModel method calls ─┘
```

- A screen is split in two: `XScreen(viewModel)` collects the state, and
  `XContent(state, onAction…)` is stateless and previewable.
- ViewModels expose one `StateFlow<XUiState>` and plain methods for actions.
  They hold no Compose or platform types.
- One-off events (navigate, show a message) go through callbacks passed into
  the screen, not through state.

## Dependency injection

[Koin](https://insert-koin.io). Every module has one Koin module value
(`dataModule`, `searchModule`, `regionsFeatureModule`, …); `shared/di/Koin.kt`
lists them all. Platform specifics come from `androidPlatformModule(context)` /
`iosPlatformModule()` in `shared`, or from an `expect`/`actual` inside the
module that needs them.

## Data flow: from download to map

1. `RegionCatalogRepository` fetches `catalog.json` (see
   [REGION_PACKAGES.md](REGION_PACKAGES.md)) and caches it.
2. The user picks a region; `RegionDownloader` downloads its files (in the
   background on Android via WorkManager), verifies the hashes, and installs
   them into `AppDirectories.regions/<id>/`.
3. `InstalledRegionRepository.installed` emits the new list. `core:map` adds the
   region's `map.pmtiles` as a source, `core:search` opens its `search.sqlite`,
   `core:routing` loads its GraphHopper graph on first use.

## Data flow: from destination to guidance

1. The route planner (`RoutePlannerViewModel`) takes the position from
   `LocationProvider`, asks `RoutingEngine` for a route in the chosen travel
   mode and previews it on `PathwaysMap`. Each failing `RouteResult` has its own
   message (no downloaded region, no road nearby, no path, error).
2. **Start** puts the route into the `ActiveRouteHolder` singleton and opens
   guidance, a separate destination that cannot take a route as an argument.
3. `GuidanceViewModel` feeds every fix to a `GuidanceSession`, which is plain
   Kotlin without coroutines or platform types: `RouteProgressTracker` snaps the
   position onto the route (distance left, time left, next maneuver),
   `OffRouteDetector` decides with hysteresis when the traveller left it, and
   `AnnouncementPlanner` decides when to speak, scaled by speed. Off the route,
   the view model asks the engine for a new route and replaces the one in the
   holder. Announcements are words-free data; the UI turns them into the user's
   language (compose resources) and hands them to the platform `Speaker`
   (`TextToSpeech` / `AVSpeechSynthesizer`).

## UI

The Neoworks design system (`dev.neoworks.ui`, from
`neoworks.dev/packages/ui-compose`) provides the theme, typography and
components. Use its `Text`, `Button`, `Card`, `ListRow`, … instead of Material
components; build app-specific components from them.
