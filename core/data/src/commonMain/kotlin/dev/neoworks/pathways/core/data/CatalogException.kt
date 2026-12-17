package dev.neoworks.pathways.core.data

/** Why [RegionCatalogRepository.refresh] failed, so the UI can say something useful. */
sealed class CatalogException(message: String, cause: Throwable? = null) : Exception(message, cause) {
    /** The catalog could not be fetched: offline, timeout, or an HTTP error. */
    class Network(cause: Throwable) : CatalogException("Could not fetch the region catalog", cause)

    /** The catalog was written for a newer app; the user should update the app. */
    class UnsupportedSchema(val schemaVersion: Int) :
        CatalogException("Catalog schema version $schemaVersion is newer than this app understands")

    /** The server answered, but not with a valid catalog. */
    class Malformed(cause: Throwable) : CatalogException("The region catalog is invalid", cause)
}
