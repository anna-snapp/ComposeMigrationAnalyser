package tech.snapp.compose

/**
 * Extension for configuring the Compose Migration plugin.
 */
class ComposeMigrationExtension {

    /**
     * Maximum nesting depth before a layout is considered complex.
     * Default: 5
     */
    int maxNestingDepth = 5

    /**
     * Minimum view count before a layout is considered complex.
     * Default: 10
     */
    int minViewCountForComplex = 10

    /**
     * Whether to generate HTML reports in addition to JSON.
     * Default: true
     */
    boolean generateHtmlReport = true
}
