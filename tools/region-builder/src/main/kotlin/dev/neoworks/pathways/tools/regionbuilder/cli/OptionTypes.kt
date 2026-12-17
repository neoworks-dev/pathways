package dev.neoworks.pathways.tools.regionbuilder.cli

import com.github.ajalt.clikt.parameters.options.NullableOption
import com.github.ajalt.clikt.parameters.options.RawOption
import com.github.ajalt.clikt.parameters.options.convert
import dev.neoworks.pathways.core.model.BoundingBox
import dev.neoworks.pathways.core.model.RegionId
import dev.neoworks.pathways.tools.regionbuilder.pack.BuildStep
import kotlinx.datetime.LocalDate

/** A region id option; rejects ids the app would reject. */
internal fun RawOption.regionId(): NullableOption<RegionId, RegionId> = convert("REGION-ID") { text ->
    try {
        RegionId(text)
    } catch (_: IllegalArgumentException) {
        fail("'$text' is not a region id: use lowercase letters, digits and dashes, joined by / (europe/germany/bremen)")
    }
}

internal fun RawOption.localDate(): NullableOption<LocalDate, LocalDate> = convert("YYYY-MM-DD") { text ->
    try {
        LocalDate.parse(text)
    } catch (_: IllegalArgumentException) {
        fail("'$text' is not a date; write it as 2026-12-01")
    }
}

internal fun RawOption.boundingBox(): NullableOption<BoundingBox, BoundingBox> = convert("W,S,E,N") { text ->
    val numbers = text.split(',').map { it.trim().toDoubleOrNull() }
    if (numbers.size != BOUNDING_BOX_VALUES ||
        numbers.any { it == null }
    ) {
        fail("'$text' is not four comma separated numbers: west,south,east,north")
    }
    val (west, south, east, north) = numbers.filterNotNull()
    if (west >= east || south >= north) fail("'$text' is empty: west must be less than east and south less than north")
    BoundingBox(west, south, east, north)
}

internal fun RawOption.buildSteps(): NullableOption<Set<BuildStep>, Set<BuildStep>> = convert("LIST") { text ->
    text.split(',').map { part ->
        BuildStep.entries.firstOrNull { it.name.equals(part.trim(), ignoreCase = true) }
            ?: fail("'$part' is not a step; use map, search or routing")
    }.toSet()
}

private const val BOUNDING_BOX_VALUES = 4
