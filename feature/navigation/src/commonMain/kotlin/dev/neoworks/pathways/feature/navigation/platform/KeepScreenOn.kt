package dev.neoworks.pathways.feature.navigation.platform

import androidx.compose.runtime.Composable

/**
 * Keeps the screen from turning off for as long as this is in the composition, so guidance stays
 * visible without touching the phone. Android sets `keepScreenOn` on the view, iOS disables the idle timer.
 */
@Composable
internal expect fun KeepScreenOn()
