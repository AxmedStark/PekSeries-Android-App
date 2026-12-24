package az.pekstudios.pekseries.buildlogic

import kotlinx.kover.gradle.plugin.dsl.KoverProjectExtension
import org.gradle.api.Project
import org.gradle.kotlin.dsl.configure

/** The report variant every module adds its debug build to. The root project merges them. */
private const val COVERAGE_VARIANT = "coverage"

/**
 * Measures test coverage of one build variant only. The unit tests are the same
 * in every variant, so measuring all of them would only repeat the work.
 */
internal fun Project.configureCoverage(androidVariant: String) {
    pluginManager.apply("org.jetbrains.kotlinx.kover")

    extensions.configure<KoverProjectExtension> {
        currentProject {
            createVariant(COVERAGE_VARIANT) {
                add(androidVariant)
            }
        }
    }
}
