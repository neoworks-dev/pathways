package dev.neoworks.pathways.feature.search

import androidx.navigation.NavGraphBuilder
import androidx.navigation.compose.composable
import dev.neoworks.pathways.core.model.Place
import kotlinx.serialization.Serializable
import org.koin.core.module.Module
import org.koin.core.module.dsl.viewModel
import org.koin.dsl.module

/** Full-screen place search. */
@Serializable
data object SearchRoute

fun NavGraphBuilder.searchScreen(onBack: () -> Unit, onPlaceSelected: (Place) -> Unit) {
    composable<SearchRoute> {
        SearchScreen(onBack = onBack, onPlaceSelected = onPlaceSelected)
    }
}

val searchFeatureModule: Module = module {
    viewModel { SearchViewModel(placeSearch = get(), locationProvider = get(), installedRegions = get()) }
}
