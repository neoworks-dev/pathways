package dev.neoworks.pathways.feature.regions

import androidx.navigation.NavGraphBuilder
import androidx.navigation.compose.composable
import kotlinx.serialization.Serializable
import org.koin.core.module.Module
import org.koin.dsl.module

/** Browse the catalog, download regions, and manage downloaded ones. */
@Serializable
data object RegionsRoute

fun NavGraphBuilder.regionsScreen(onBack: () -> Unit) {
    composable<RegionsRoute> {
        RegionsScreen(onBack = onBack)
    }
}

val regionsFeatureModule: Module =
    module {
        // TODO(regions): viewModelOf(::RegionsViewModel)
    }
