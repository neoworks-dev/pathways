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
// from a local checkout. Set `neoworks.uiCompose.path` in local.properties (per
// checkout) or ~/.gradle/gradle.properties (per user); see README.md#building.
val uiComposePathKey = "neoworks.uiCompose.path"
val uiComposePath = file("local.properties")
    .takeIf { it.exists() }
    ?.let { file -> java.util.Properties().apply { file.inputStream().use(::load) }.getProperty(uiComposePathKey) }
    ?: providers.gradleProperty(uiComposePathKey).orNull
    ?: "../neoworks.dev/packages/ui-compose"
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
include(":core:routing-graphhopper")

include(":feature:map")
include(":feature:regions")
include(":feature:search")
include(":feature:navigation")

include(":tools:region-builder")
