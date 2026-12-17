package dev.neoworks.pathways.tools.regionbuilder

/**
 * A problem the user can fix (bad input, missing download, failed step). The command line prints
 * [message] and exits with status 1; anything else thrown is a bug and prints a stack trace.
 */
internal class BuildFailure(message: String, cause: Throwable? = null) : Exception(message, cause)
