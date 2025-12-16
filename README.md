# Compose Migration Analyser

Android playground project for testing and developing the Compose Migration Gradle plugin. This project contains **13 XML layouts** with varying complexity levels that mimic real-world patterns.

## 🚀 Quick Start

### Run the Analysis

```bash
cd ComposeMigrationAnalyser

# Analyze layouts
./gradlew :app:analyzeLayoutComplexity

# Clean and re-analyze
./gradlew clean :app:analyzeLayoutComplexity
```

### Expected Output

```
╔══════════════════════════════════════════════════════════╗
║     Compose Migration Analysis - app                    ║
╚══════════════════════════════════════════════════════════╝

📊 Overall Statistics:
├─ Total XML Layouts: 13
├─ Estimated Effort: 154.5 hours
└─ Easy Wins: 3 layouts

📈 Complexity Breakdown:
├─ TRIVIAL: 2
├─ SIMPLE: 1
├─ COMPLEX: 1
└─ VERY_COMPLEX: 9

📄 Reports Generated:
├─ JSON: app/build/reports/compose-migration/complexity.json
└─ HTML: app/build/reports/compose-migration/index.html
```

## Layout Inventory

### TRIVIAL (2 layouts)
**Criteria**: ≤2 depth, ≤5 views
**Estimated effort**: ~0.5h each

| File | Views | Depth | Description |
|------|-------|-------|-------------|
| `trivial_empty_state.xml` | 3 | 2 | Simple empty state with title and description |
| `trivial_loading.xml` | 4 | 2 | Loading spinner with text |

### SIMPLE (3 layouts)
**Criteria**: ≤3 depth, ≤10 views, no data binding
**Estimated effort**: ~1.5h each

| File | Views | Depth | Description |
|------|-------|-------|-------------|
| `simple_login_form.xml` | 8 | 3 | Login form with email, password, button |
| `simple_list_item.xml` | 6 | 3 | Card-based list item with icon, title, subtitle |
| `simple_dialog.xml` | 9 | 3 | Confirmation dialog with buttons |

### MEDIUM (3 layouts)
**Criteria**: ≤5 depth, ≤20 views, no custom views
**Estimated effort**: ~4h each

| File | Views | Depth | Description |
|------|-------|-------|-------------|
| `medium_settings_screen.xml` | 25 | 5 | Settings screen with sections and switches |
| `medium_profile_header.xml` | 12 | 4 | Profile header with stats (followers/following) |
| `medium_form_with_validation.xml` | 15 | 4 | Registration form with multiple inputs |

### COMPLEX (2 layouts)
**Criteria**: >5 depth or >20 views
**Estimated effort**: ~8h each

| File | Views | Depth | Description |
|------|-------|-------|-------------|
| `complex_product_detail.xml` | 35 | 6 | Product detail page with image, price, features |
| `complex_nested_tabs.xml` | 25 | 7 | Tab layout with toolbar, pager, bottom stats |

### VERY_COMPLEX (2 layouts)
**Criteria**: Has custom views or data binding or >30 views
**Estimated effort**: ~16h each

| File | Views | Depth | Description |
|------|-------|-------|-------------|
| `very_complex_dashboard.xml` | 59 | 8 | Dashboard with CoordinatorLayout, collapsing toolbar, cards |
| `very_complex_with_includes.xml` | 30 | 7 | Profile page with multiple `<include>` tags |

### Main Activity

| File | Views | Depth | Description |
|------|-------|-------|-------------|
| `activity_main.xml` | 3 | 2 | Simple main activity layout |

## 🔧 Plugin Configuration

The plugin is configured in `app/build.gradle`:

```groovy
plugins {
    id 'com.android.application'
    id 'org.jetbrains.kotlin.android'
    id 'compose-migration'
}

composeMigration {
    maxNestingDepth = 5              // Threshold for complex nesting
    minViewCountForComplex = 10      // Threshold for complex view count
    generateHtmlReport = true        // Generate interactive HTML report
}
```

## Analysis Features

The plugin analyzes each layout for:

✅ **View Count** - Total number of views in the hierarchy
✅ **Nesting Depth** - Maximum depth of nested ViewGroups
✅ **View Types** - Distribution of different view types
✅ **Data Binding** - Presence of data binding expressions
✅ **Includes** - Usage of `<include>` tags
✅ **Complexity Level** - TRIVIAL → VERY_COMPLEX classification
✅ **Effort Estimate** - Hours needed for migration
✅ **Issues** - Potential problems (hardcoded strings, missing content descriptions, etc.)

## 📄 Generated Reports

### 1. Console Output
Real-time analysis results with:
- Overall statistics
- Complexity breakdown
- Most complex layouts
- Easy wins to start with

### 2. JSON Report
Located at: `app/build/reports/compose-migration/complexity.json`
- Machine-readable format
- Detailed metrics for each layout
- Perfect for CI/CD integration

### 3. HTML Report
Located at: `app/build/reports/compose-migration/index.html`
- Interactive web dashboard
- Sortable tables
- Visual complexity distribution
- Color-coded complexity levels

## Modifying the Plugin

### Edit Plugin Code

The plugin source is in `buildSrc/src/main/groovy/tech/snapp/compose/`:

```
buildSrc/
└── src/main/groovy/tech/snapp/compose/
    ├── ComposeMigrationPlugin.groovy        # Plugin entry point
    ├── ComposeMigrationExtension.groovy     # Configuration DSL
    └── tasks/
        └── AnalyzeLayoutComplexityTask.groovy  # Main analysis logic
```

After editing plugin code:

```bash
# Rebuild buildSrc
./gradlew clean :buildSrc:build

# Run analysis with updated plugin
./gradlew :app:analyzeLayoutComplexity --rerun-tasks
```

### Adjust Complexity Thresholds

Edit `AnalyzeLayoutComplexityTask.groovy` method `determineComplexity()`:

```groovy
private ComplexityLevel determineComplexity(LayoutAnalysis analysis) {
    if (analysis.viewCount > 30) {
        return ComplexityLevel.VERY_COMPLEX
    }
    // ... customize other rules
}
```

### Add New Analysis Metrics

1. Add fields to `LayoutAnalysis` class
2. Populate them in `analyzeLayout()` method
3. Display in `generateConsoleReport()` or `generateHtmlReportFile()`

## Common Use Cases

### Test Complexity Algorithm Changes

```bash
# Edit determineComplexity() in AnalyzeLayoutComplexityTask.groovy
./gradlew :app:analyzeLayoutComplexity --rerun-tasks
# Compare results
```

### Add New Layout Samples

1. Create XML file in `app/src/main/res/layout/`
2. Add strings to `app/src/main/res/values/strings.xml`
3. Run analysis to verify classification

### Export Results for Analysis

```bash
./gradlew :app:analyzeLayoutComplexity
cat app/build/reports/compose-migration/complexity.json | jq '.'
```

## Layout Pattern Coverage

This playground includes:

✅ **Layout Types**: LinearLayout, ConstraintLayout, ScrollView, CoordinatorLayout, FrameLayout, CardView
✅ **Material Components**: TextInputLayout, AppBarLayout, CollapsingToolbarLayout, TabLayout, FloatingActionButton
✅ **Complex Scenarios**: Deep nesting (8 levels), many siblings (59 views), `<include>` tags, mixed orientations
✅ **Real-World Patterns**: Login forms, settings screens, product details, dashboards, profile pages

### View HTML report in browser

```bash
open app/build/reports/compose-migration/index.html
```
