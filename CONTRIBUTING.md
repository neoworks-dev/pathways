# Contributing to Pathways

Thanks for helping! Read [docs/ARCHITECTURE.md](docs/ARCHITECTURE.md) first:
it explains where code goes.

## Setup

See [Building](README.md#building) in the README.

## Before you open a pull request

```sh
./gradlew spotlessApply          # format (ktlint, IntelliJ style)
./gradlew check                  # lint, unit tests on all modules
./gradlew :androidApp:assembleDebug
```

## Code style

- **Names say what things are.** No abbreviations except well-known ones (`id`,
  `url`, `osm`). Units go in the name: `distanceMeters`, `durationSeconds`.
- **Small files.** One main class or screen per file; split when a file passes
  ~300 lines.
- **`internal` by default.** A module's public API is its interfaces, its Koin
  module, and (for features) its route and `NavGraphBuilder` extension.
- **KDoc on public declarations**, saying what it is for, not restating the
  signature. Comments inside code explain *why*, never *what*.
- **No `!!`.** Handle the null or make it impossible.
- **Errors are values** where callers must react (`Result`, sealed results like
  `RouteResult`); exceptions only for bugs.
- **Coroutines:** inject `AppDispatchers` instead of using `Dispatchers.*`;
  never block the main thread; scope work to a ViewModel or an injected scope.
- **Strings shown to users** go in Compose resources
  (`src/commonMain/composeResources/values/strings.xml` of the module), never
  hard-coded.
- **Tests:** logic in ViewModels, repositories and parsers gets unit tests in
  `commonTest`. Use fakes of the `core` interfaces, not mocking libraries.

## Commits

Short imperative subject (`Add region search`, `Fix download resume`), body
explaining why when it isn't obvious. One logical change per commit.

## License

By contributing you agree that your contributions are licensed under the
GPL-3.0-or-later, like the rest of the project.
