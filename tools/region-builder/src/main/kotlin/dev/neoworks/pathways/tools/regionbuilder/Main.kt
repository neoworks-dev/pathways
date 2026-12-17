package dev.neoworks.pathways.tools.regionbuilder

import com.github.ajalt.clikt.core.main
import com.github.ajalt.clikt.core.subcommands
import dev.neoworks.pathways.tools.regionbuilder.cli.BuildCommand
import dev.neoworks.pathways.tools.regionbuilder.cli.CatalogCommand
import dev.neoworks.pathways.tools.regionbuilder.cli.RegionBuilderCommand

/** Entry point of `region-builder`; see tools/region-builder/README.md. */
fun main(args: Array<String>) {
    RegionBuilderCommand().subcommands(BuildCommand(), CatalogCommand()).main(args)
}
