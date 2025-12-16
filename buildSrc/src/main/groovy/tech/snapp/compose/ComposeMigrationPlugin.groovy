package tech.snapp.compose

import org.gradle.api.Plugin
import org.gradle.api.Project
import tech.snapp.compose.tasks.AnalyzeLayoutComplexityTask

/**
 * Gradle plugin for analyzing Android XML layouts and estimating
 * the complexity and effort required to migrate them to Jetpack Compose.
 */
class ComposeMigrationPlugin implements Plugin<Project> {

    @Override
    void apply(Project project) {
        // Create extension for configuration
        def extension = project.extensions.create('composeMigration', ComposeMigrationExtension)

        // Register the analysis task
        project.tasks.register('analyzeLayoutComplexity', AnalyzeLayoutComplexityTask) {
            group = 'compose migration'
            description = 'Analyze XML layouts and estimate Compose migration complexity'

            // Pass extension configuration to task
            maxNestingDepth.set(extension.maxNestingDepth)
            minViewCountForComplex.set(extension.minViewCountForComplex)
            generateHtmlReport.set(extension.generateHtmlReport)
        }

        // Register aggregate task for all modules
        project.tasks.register('analyzeAllLayouts') {
            group = 'compose migration'
            description = 'Analyze layouts in all modules'

            doLast {
                println "╔══════════════════════════════════════════════════════════╗"
                println "║     Compose Migration Analysis - All Modules            ║"
                println "╚══════════════════════════════════════════════════════════╝"
                println ""
                println "Run analyzeLayoutComplexity on individual modules for detailed reports."
            }
        }
    }
}
