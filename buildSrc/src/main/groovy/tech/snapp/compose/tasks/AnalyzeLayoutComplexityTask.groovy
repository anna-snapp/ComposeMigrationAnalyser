package tech.snapp.compose.tasks

import groovy.json.JsonOutput
import org.gradle.api.DefaultTask
import org.gradle.api.provider.Property
import org.gradle.api.tasks.Input
import org.gradle.api.tasks.TaskAction

/**
 * Task that analyzes Android XML layouts and estimates migration complexity.
 */
abstract class AnalyzeLayoutComplexityTask extends DefaultTask {

    @Input
    abstract Property<Integer> getMaxNestingDepth()

    @Input
    abstract Property<Integer> getMinViewCountForComplex()

    @Input
    abstract Property<Boolean> getGenerateHtmlReport()

    enum ComplexityLevel {
        TRIVIAL,    // ≤2 depth, ≤5 views
        SIMPLE,     // ≤3 depth, ≤10 views, no data binding
        MEDIUM,     // ≤5 depth, ≤20 views, no custom views
        COMPLEX,    // >5 depth or >20 views
        VERY_COMPLEX // Has custom views, data binding, or >30 views
    }

    static class LayoutAnalysis {
        String fileName
        String filePath
        int viewCount
        int nestingDepth
        ComplexityLevel complexity
        double estimatedHours
        Map<String, Integer> viewTypes = [:]
        boolean hasDataBinding
        boolean hasIncludes
        int includeCount
        List<String> issues = []
    }

    @TaskAction
    void analyze() {
        def layoutDirs = findLayoutDirectories()
        if (layoutDirs.isEmpty()) {
            println "⚠️  No layout directories found in ${project.projectDir}"
            return
        }

        // Collect all XML files first
        def allXmlFiles = []
        layoutDirs.each { layoutDir ->
            def xmlFiles = layoutDir.listFiles({ file -> file.name.endsWith('.xml') } as java.io.FileFilter)
            if (xmlFiles) {
                allXmlFiles.addAll(xmlFiles as List)
            }
        }

        if (allXmlFiles.isEmpty()) {
            println "⚠️  No XML layouts found to analyze"
            return
        }

        // Analyze each file
        def allAnalyses = []
        for (File file : allXmlFiles) {
            try {
                def analysis = analyzeLayout(file)
                allAnalyses << analysis
            } catch (Exception e) {
                println "⚠️  Failed to analyze ${file.name}: ${e.message}"
                // e.printStackTrace()
            }
        }

        if (allAnalyses.isEmpty()) {
            println "⚠️  All layouts failed to analyze"
            return
        }

        // Generate reports
        generateConsoleReport(allAnalyses)
        generateJsonReport(allAnalyses)

        if (generateHtmlReport.get()) {
            generateHtmlReportFile(allAnalyses)
        }
    }

    private List<File> findLayoutDirectories() {
        def layoutDirs = []
        def resDir = new File(project.projectDir, 'src/main/res')

        if (resDir.exists()) {
            resDir.eachDir { dir ->
                if (dir.name.startsWith('layout')) {
                    layoutDirs << dir
                }
            }
        }

        return layoutDirs
    }

    private LayoutAnalysis analyzeLayout(File layoutFile) {
        def analysis = new LayoutAnalysis(
            fileName: layoutFile.name,
            filePath: layoutFile.absolutePath
        )

        def xml = new XmlSlurper().parse(layoutFile)

        // Analyze structure
        analysis.nestingDepth = calculateDepth(xml, 0)
        analysis.viewCount = countViews(xml)
        analysis.viewTypes = collectViewTypes(xml, [:])
        analysis.hasDataBinding = layoutFile.text.contains('<layout')
        analysis.hasIncludes = layoutFile.text.contains('<include')
        analysis.includeCount = layoutFile.text.findAll('<include').size()

        // Determine complexity
        analysis.complexity = determineComplexity(analysis)
        analysis.estimatedHours = estimateEffort(analysis)

        // Find potential issues
        detectIssues(analysis, layoutFile.text)

        return analysis
    }

    private int calculateDepth(node, int currentDepth) {
        if (node == null || node.children().isEmpty()) {
            return currentDepth
        }

        def maxChildDepth = currentDepth
        def children = node.children()
        for (def child : children) {
            def childDepth = calculateDepth(child, currentDepth + 1)
            if (childDepth > maxChildDepth) {
                maxChildDepth = childDepth
            }
        }

        return maxChildDepth
    }

    private int countViews(node) {
        if (node == null) return 0

        int count = 1 // Current node
        def children = node.children()
        for (def child : children) {
            count += countViews(child)
        }

        return count
    }

    private Map<String, Integer> collectViewTypes(node, Map<String, Integer> types) {
        if (node == null) return types

        def nodeName = node.name()
        types[nodeName] = (types[nodeName] ?: 0) + 1

        def children = node.children()
        for (def child : children) {
            collectViewTypes(child, types)
        }

        return types
    }

    private ComplexityLevel determineComplexity(LayoutAnalysis analysis) {
        // VERY_COMPLEX: Data binding, many views, or has custom views
        if (analysis.hasDataBinding || analysis.viewCount > 30) {
            return ComplexityLevel.VERY_COMPLEX
        }

        // Check for custom views (non-android namespace)
        def hasCustomViews = analysis.viewTypes.keySet().any { viewType ->
            viewType.contains('.') && !viewType.startsWith('android.')
        }
        if (hasCustomViews) {
            return ComplexityLevel.VERY_COMPLEX
        }

        // COMPLEX: Deep nesting or many views
        if (analysis.nestingDepth > maxNestingDepth.get() || analysis.viewCount > 20) {
            return ComplexityLevel.COMPLEX
        }

        // MEDIUM: Moderate complexity
        if (analysis.nestingDepth <= 5 && analysis.viewCount <= 20 && analysis.viewCount > 10) {
            return ComplexityLevel.MEDIUM
        }

        // SIMPLE: Basic layouts
        if (analysis.nestingDepth <= 3 && analysis.viewCount <= 10 && analysis.viewCount > 5) {
            return ComplexityLevel.SIMPLE
        }

        // TRIVIAL: Very simple layouts
        return ComplexityLevel.TRIVIAL
    }

    private double estimateEffort(LayoutAnalysis analysis) {
        switch (analysis.complexity) {
            case ComplexityLevel.TRIVIAL:
                return 0.5
            case ComplexityLevel.SIMPLE:
                return 1.5
            case ComplexityLevel.MEDIUM:
                return 4.0
            case ComplexityLevel.COMPLEX:
                return 8.0
            case ComplexityLevel.VERY_COMPLEX:
                return 16.0
            default:
                return 4.0
        }
    }

    private void detectIssues(LayoutAnalysis analysis, String xmlContent) {
        // Hardcoded strings
        if (xmlContent.contains('android:text="') && !xmlContent.contains('@string/')) {
            analysis.issues << 'Contains hardcoded strings'
        }

        // Missing content descriptions
        if (xmlContent.contains('ImageView') && !xmlContent.contains('contentDescription')) {
            analysis.issues << 'ImageView missing contentDescription'
        }

        // Deep nesting
        if (analysis.nestingDepth > 7) {
            analysis.issues << "Very deep nesting (${analysis.nestingDepth} levels)"
        }

        // Many includes
        if (analysis.includeCount > 3) {
            analysis.issues << "Multiple includes (${analysis.includeCount})"
        }
    }

    private void generateConsoleReport(List<LayoutAnalysis> analyses) {
        println ""
        println "╔══════════════════════════════════════════════════════════╗"
        println "║     Compose Migration Analysis - ${project.name.padRight(20)} ║"
        println "╚══════════════════════════════════════════════════════════╝"
        println ""

        // Overall statistics
        def totalHours = analyses.sum { it.estimatedHours }
        def easyWins = analyses.count { it.complexity in [ComplexityLevel.TRIVIAL, ComplexityLevel.SIMPLE] }

        println "📊 Overall Statistics:"
        println "├─ Total XML Layouts: ${analyses.size()}"
        println "├─ Estimated Effort: ${totalHours} hours"
        println "└─ Easy Wins: ${easyWins} layouts"
        println ""

        // Complexity breakdown
        def byComplexity = analyses.groupBy { it.complexity }
        println "📈 Complexity Breakdown:"
        ComplexityLevel.values().each { level ->
            def count = byComplexity[level]?.size() ?: 0
            if (count > 0) {
                println "├─ ${level}: ${count}"
            }
        }
        println ""

        // Top 5 most complex layouts
        def sorted = analyses.sort { -it.viewCount }
        println "🔴 Most Complex Layouts:"
        sorted.take(5).each { analysis ->
            println "├─ ${analysis.fileName} (${analysis.complexity})"
            println "│  ├─ Views: ${analysis.viewCount}, Depth: ${analysis.nestingDepth}"
            println "│  └─ Estimated: ${analysis.estimatedHours}h"
        }
        println ""

        // Easy wins
        def trivialAndSimple = analyses.findAll {
            it.complexity in [ComplexityLevel.TRIVIAL, ComplexityLevel.SIMPLE]
        }
        if (!trivialAndSimple.isEmpty()) {
            println "✅ Easy Wins (Start Here):"
            trivialAndSimple.take(5).each { analysis ->
                println "├─ ${analysis.fileName} (${analysis.complexity}) - ${analysis.estimatedHours}h"
            }
            println ""
        }

        def reportDir = new File(project.buildDir, 'reports/compose-migration')
        println "📄 Reports Generated:"
        println "├─ JSON: ${reportDir.absolutePath}/complexity.json"
        if (generateHtmlReport.get()) {
            println "└─ HTML: ${reportDir.absolutePath}/index.html"
        }
        println ""
    }

    private void generateJsonReport(List<LayoutAnalysis> analyses) {
        def reportDir = new File(project.buildDir, 'reports/compose-migration')
        reportDir.mkdirs()

        def report = [
            projectName: project.name,
            analysisDate: new Date().toString(),
            totalLayouts: analyses.size(),
            totalEstimatedHours: analyses.sum { it.estimatedHours },
            layouts: analyses.collect { analysis ->
                [
                    fileName: analysis.fileName,
                    filePath: analysis.filePath,
                    viewCount: analysis.viewCount,
                    nestingDepth: analysis.nestingDepth,
                    complexity: analysis.complexity.toString(),
                    estimatedHours: analysis.estimatedHours,
                    viewTypes: analysis.viewTypes,
                    hasDataBinding: analysis.hasDataBinding,
                    hasIncludes: analysis.hasIncludes,
                    includeCount: analysis.includeCount,
                    issues: analysis.issues
                ]
            }
        ]

        def jsonFile = new File(reportDir, 'complexity.json')
        jsonFile.text = JsonOutput.prettyPrint(JsonOutput.toJson(report))
    }

    private void generateHtmlReportFile(List<LayoutAnalysis> analyses) {
        def reportDir = new File(project.buildDir, 'reports/compose-migration')
        reportDir.mkdirs()

        def totalHours = analyses.sum { it.estimatedHours }
        def byComplexity = analyses.groupBy { it.complexity }

        def html = """<!DOCTYPE html>
<html lang="en">
<head>
    <meta charset="UTF-8">
    <meta name="viewport" content="width=device-width, initial-scale=1.0">
    <title>Compose Migration Analysis - ${project.name}</title>
    <style>
        body {
            font-family: -apple-system, BlinkMacSystemFont, 'Segoe UI', Roboto, Oxygen, Ubuntu, Cantarell, sans-serif;
            line-height: 1.6;
            max-width: 1200px;
            margin: 0 auto;
            padding: 20px;
            background: #f5f5f5;
        }
        h1 { color: #333; border-bottom: 3px solid #6200EE; padding-bottom: 10px; }
        .stats {
            display: grid;
            grid-template-columns: repeat(auto-fit, minmax(200px, 1fr));
            gap: 20px;
            margin: 20px 0;
        }
        .stat-card {
            background: white;
            padding: 20px;
            border-radius: 8px;
            box-shadow: 0 2px 4px rgba(0,0,0,0.1);
        }
        .stat-card h3 { margin: 0 0 10px 0; color: #666; font-size: 14px; }
        .stat-card .value { font-size: 32px; font-weight: bold; color: #6200EE; }
        table {
            width: 100%;
            background: white;
            border-collapse: collapse;
            border-radius: 8px;
            overflow: hidden;
            box-shadow: 0 2px 4px rgba(0,0,0,0.1);
            margin-top: 20px;
        }
        th {
            background: #6200EE;
            color: white;
            padding: 12px;
            text-align: left;
            font-weight: 600;
        }
        td {
            padding: 12px;
            border-bottom: 1px solid #eee;
        }
        tr:hover { background: #f9f9f9; }
        .complexity-TRIVIAL { color: #4CAF50; font-weight: bold; }
        .complexity-SIMPLE { color: #8BC34A; font-weight: bold; }
        .complexity-MEDIUM { color: #FF9800; font-weight: bold; }
        .complexity-COMPLEX { color: #FF5722; font-weight: bold; }
        .complexity-VERY_COMPLEX { color: #F44336; font-weight: bold; }
        .chart {
            background: white;
            padding: 20px;
            border-radius: 8px;
            box-shadow: 0 2px 4px rgba(0,0,0,0.1);
            margin: 20px 0;
        }
    </style>
</head>
<body>
    <h1>🎨 Compose Migration Analysis</h1>
    <p><strong>Project:</strong> ${project.name} | <strong>Date:</strong> ${new Date().format('yyyy-MM-dd HH:mm')}</p>

    <div class="stats">
        <div class="stat-card">
            <h3>Total Layouts</h3>
            <div class="value">${analyses.size()}</div>
        </div>
        <div class="stat-card">
            <h3>Estimated Effort</h3>
            <div class="value">${totalHours}h</div>
        </div>
        <div class="stat-card">
            <h3>Easy Wins</h3>
            <div class="value">${analyses.count { it.complexity in [ComplexityLevel.TRIVIAL, ComplexityLevel.SIMPLE] }}</div>
        </div>
    </div>

    <div class="chart">
        <h2>Complexity Distribution</h2>
        ${ComplexityLevel.values().collect { level ->
            def count = byComplexity[level]?.size() ?: 0
            def percentage = analyses.size() > 0 ? (count * 100 / analyses.size()) : 0
            """<div style="margin: 10px 0;">
                <strong class="complexity-${level}">${level}</strong>: ${count} layouts (${String.format('%.1f', percentage)}%)
                <div style="background: #eee; height: 20px; border-radius: 4px; overflow: hidden; margin-top: 5px;">
                    <div style="background: #6200EE; height: 100%; width: ${percentage}%;"></div>
                </div>
            </div>"""
        }.join('\n')}
    </div>

    <h2>Layout Details</h2>
    <table>
        <thead>
            <tr>
                <th>File Name</th>
                <th>Complexity</th>
                <th>Views</th>
                <th>Depth</th>
                <th>Effort (h)</th>
                <th>Issues</th>
            </tr>
        </thead>
        <tbody>
            ${analyses.sort { -it.viewCount }.collect { analysis ->
                """<tr>
                    <td><code>${analysis.fileName}</code></td>
                    <td class="complexity-${analysis.complexity}">${analysis.complexity}</td>
                    <td>${analysis.viewCount}</td>
                    <td>${analysis.nestingDepth}</td>
                    <td>${analysis.estimatedHours}</td>
                    <td>${analysis.issues.join(', ') ?: '-'}</td>
                </tr>"""
            }.join('\n')}
        </tbody>
    </table>

    <p style="margin-top: 40px; color: #666; text-align: center;">
        Generated by Compose Migration Analyzer Plugin
    </p>
</body>
</html>"""

        def htmlFile = new File(reportDir, 'index.html')
        htmlFile.text = html

        println "🌐 Open HTML report: file://${htmlFile.absolutePath}"
    }
}
