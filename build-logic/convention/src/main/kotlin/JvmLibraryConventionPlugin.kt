import az.pekstudios.pekseries.buildlogic.PekBuildConfig
import az.pekstudios.pekseries.buildlogic.configureCoverage
import az.pekstudios.pekseries.buildlogic.library
import az.pekstudios.pekseries.buildlogic.libs
import org.gradle.api.Plugin
import org.gradle.api.Project
import org.gradle.kotlin.dsl.configure
import org.gradle.kotlin.dsl.dependencies
import org.jetbrains.kotlin.gradle.dsl.KotlinJvmProjectExtension

/** A module of plain Kotlin. Android classes do not exist here, so nothing can start to depend on them. */
class JvmLibraryConventionPlugin : Plugin<Project> {
    override fun apply(target: Project) = with(target) {
        pluginManager.apply("org.jetbrains.kotlin.jvm")
        configureCoverage(variant = "jvm")

        extensions.configure<KotlinJvmProjectExtension> {
            jvmToolchain(PekBuildConfig.JVM_TOOLCHAIN)
        }

        dependencies {
            add("testImplementation", libs.library("junit"))
        }
    }
}
