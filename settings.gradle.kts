rootProject.name = "pathways"

pluginManagement {
    includeBuild("build-logic")
    repositories {
        google()
        mavenCentral()
        gradlePluginPortal()
    }
}

dependencyResolutionManagement {
    repositories {
        google()
        mavenCentral()
    }
}

enableFeaturePreview("TYPESAFE_PROJECT_ACCESSORS")

// The Neoworks design system (ui-compose) is not published yet, so it is built
// from a local checkout. Override the location in ~/.gradle/gradle.properties or
// local.properties-style with -Pneoworks.uiCompose.path=/path/to/ui-compose.
val uiComposePath = providers.gradleProperty("neoworks.uiCompose.path")
    .getOrElse("../neoworks.dev/packages/ui-compose")
check(file(uiComposePath).resolve("settings.gradle.kts").exists()) {
    "ui-compose not found at '$uiComposePath'. Set neoworks.uiCompose.path; see README.md#building."
}
includeBuild(uiComposePath) {
    dependencySubstitution {
        substitute(module("dev.neoworks:ui")).using(project(":ui"))
    }
}

include(":androidApp")
include(":shared")

include(":core:model")
include(":core:common")
include(":core:database")
include(":core:data")
include(":core:location")
include(":core:map")
include(":core:search")
include(":core:routing")

include(":feature:map")
include(":feature:regions")
include(":feature:search")
include(":feature:navigation")

include(":tools:region-builder")
