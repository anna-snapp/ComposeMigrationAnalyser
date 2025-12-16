package tech.snapp.composemigration

import android.os.Bundle
import androidx.appcompat.app.AppCompatActivity

/**
 * Simple MainActivity for the Compose Migration Analyser playground project.
 *
 * This project contains various XML layouts with different complexity levels
 * to serve as test cases for the Compose Migration Gradle plugin:
 *
 * - TRIVIAL: trivial_empty_state.xml, trivial_loading.xml
 * - SIMPLE: simple_login_form.xml, simple_list_item.xml, simple_dialog.xml
 * - MEDIUM: medium_settings_screen.xml, medium_profile_header.xml, medium_form_with_validation.xml
 * - COMPLEX: complex_product_detail.xml, complex_nested_tabs.xml
 * - VERY_COMPLEX: very_complex_dashboard.xml, very_complex_with_includes.xml
 */
class MainActivity : AppCompatActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_main)
    }
}