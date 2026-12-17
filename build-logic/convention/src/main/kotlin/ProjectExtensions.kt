import com.diffplug.gradle.spotless.SpotlessExtension
import org.gradle.api.Project
import org.gradle.api.artifacts.MinimalExternalModuleDependency
import org.gradle.api.artifacts.VersionCatalog
import org.gradle.api.artifacts.VersionCatalogsExtension
import org.gradle.api.provider.Provider
import org.gradle.kotlin.dsl.configure
import org.gradle.kotlin.dsl.getByType

internal val Project.libs: VersionCatalog
    get() = extensions.getByType<VersionCatalogsExtension>().named("libs")

internal fun Project.versionInt(alias: String): Int = libs.findVersion(alias).get().requiredVersion.toInt()

internal fun Project.library(alias: String): Provider<MinimalExternalModuleDependency> = libs.findLibrary(alias).get()

/** `:core:data` → `dev.neoworks.pathways.core.data` (dashes become underscores). */
internal fun Project.pathwaysNamespace(): String =
    "dev.neoworks.pathways" + path.replace(':', '.').replace('-', '_')

/** ktlint via Spotless: `./gradlew spotlessCheck` / `spotlessApply`. */
internal fun Project.applyFormatting() {
    pluginManager.apply("com.diffplug.spotless")
    extensions.configure<SpotlessExtension> {
        kotlin {
            target("src/**/*.kt")
            ktlint(libs.findVersion("ktlint").get().requiredVersion)
        }
        kotlinGradle {
            target("*.gradle.kts")
            ktlint(libs.findVersion("ktlint").get().requiredVersion)
        }
    }
}
