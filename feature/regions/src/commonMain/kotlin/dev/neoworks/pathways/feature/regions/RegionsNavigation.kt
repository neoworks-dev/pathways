package dev.neoworks.pathways.feature.regions

import androidx.navigation.NavGraphBuilder
import androidx.navigation.compose.composable
import kotlinx.serialization.Serializable
import org.koin.core.module.Module
import org.koin.core.module.dsl.viewModelOf
import org.koin.dsl.module

/** Browse the catalog, download regions, and manage downloaded ones. */
@Serializable
data object RegionsRoute

fun NavGraphBuilder.regionsScreen(onBack: () -> Unit) {
    composable<RegionsRoute> {
        RegionsScreen(onBack = onBack)
    }
}

/** Binds the region browser's ViewModel; needs the repositories from `dataModule`. */
val regionsFeatureModule: Module =
    module {
        viewModelOf(::RegionsViewModel)
    }
