package dev.neoworks.pathways.core.data.catalog

import dev.neoworks.pathways.core.data.CatalogException
import dev.neoworks.pathways.core.model.RegionCatalog
import io.ktor.http.URLBuilder
import io.ktor.http.takeFrom
import kotlinx.serialization.SerializationException
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.int
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive

/** Turns the text of `catalog.json` into a [RegionCatalog] whose file URLs are absolute. */
internal class CatalogParser(private val json: Json = Json { ignoreUnknownKeys = true }) {
    /**
     * Fails with [CatalogException.UnsupportedSchema] for a newer schema (checked before the
     * rest is decoded, as a newer format may not decode at all) and [CatalogException.Malformed]
     * for anything else that is wrong with the text.
     */
    fun parse(text: String, catalogUrl: String): Result<RegionCatalog> = try {
        val schemaVersion = json.parseToJsonElement(text).jsonObject.getValue("schemaVersion").jsonPrimitive.int
        if (schemaVersion > RegionCatalog.SCHEMA_VERSION) {
            Result.failure(CatalogException.UnsupportedSchema(schemaVersion))
        } else {
            Result.success(json.decodeFromString<RegionCatalog>(text).withAbsoluteUrls(catalogUrl))
        }
    } catch (e: SerializationException) {
        Result.failure(CatalogException.Malformed(e))
    } catch (e: IllegalArgumentException) {
        // Thrown by the model's own validation (e.g. an invalid region id) and by missing JSON members.
        Result.failure(CatalogException.Malformed(e))
    } catch (e: NoSuchElementException) {
        Result.failure(CatalogException.Malformed(e))
    }

    private fun RegionCatalog.withAbsoluteUrls(catalogUrl: String): RegionCatalog = copy(
        regions = regions.map { region ->
            val regionPackage = region.regionPackage ?: return@map region
            region.copy(
                regionPackage = regionPackage.copy(
                    files = regionPackage.files.map { file -> file.copy(url = resolveUrl(catalogUrl, file.url)) },
                ),
            )
        },
    )
}

/** Resolves [reference] against [base] like a browser would: absolute URLs stay, relative ones are looked up next to [base]. */
internal fun resolveUrl(base: String, reference: String): String {
    val resolved = URLBuilder(base).takeFrom(reference)
    resolved.encodedPathSegments = withoutDotSegments(resolved.encodedPathSegments)
    return resolved.buildString()
}

/** Ktor joins paths but leaves `.` and `..` in them; browsers (and servers) fold them away. */
private fun withoutDotSegments(segments: List<String>): List<String> {
    val result = mutableListOf<String>()
    for (segment in segments) {
        when (segment) {
            "." -> Unit
            // The empty first segment stands for the root and stays.
            ".." -> if (result.lastOrNull()?.isNotEmpty() == true) result.removeAt(result.lastIndex)
            else -> result += segment
        }
    }
    return result
}
