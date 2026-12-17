package dev.neoworks.pathways.tools.regionbuilder.search

import dev.neoworks.pathways.core.model.BoundingBox
import dev.neoworks.pathways.core.model.RegionId
import dev.neoworks.pathways.tools.regionbuilder.BuilderLog
import dev.neoworks.pathways.tools.regionbuilder.ensureDirectory
import kotlinx.datetime.LocalDate
import java.io.File

/** Builds `search.sqlite` from an OSM extract. */
internal object SearchIndexStep {
    /** Indexes [osmFile] into [output] and returns the extent of the extract (null if it has no nodes). */
    fun build(osmFile: File, regionId: RegionId, osmDate: LocalDate, output: File): BoundingBox? {
        output.parentFile.ensureDirectory()
        val extraction = SearchExtractor(osmFile).extract()
        BuilderLog.info("Writing ${output.name}")
        SearchIndexWriter.write(output, regionId, osmDate, extraction.rows)
        return extraction.bounds
    }
}
