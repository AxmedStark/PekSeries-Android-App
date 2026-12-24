import az.pekstudios.pekseries.buildlogic.FLAVOR_DIMENSION
import az.pekstudios.pekseries.buildlogic.PekBuildConfig
import az.pekstudios.pekseries.buildlogic.PekFlavor
import az.pekstudios.pekseries.buildlogic.configureKotlinAndroid
import com.android.build.api.dsl.TestExtension
import com.android.build.api.variant.TestAndroidComponentsExtension
import org.gradle.api.Plugin
import org.gradle.api.Project
import org.gradle.kotlin.dsl.configure

/** A module that measures the installed app from the outside, on a real device. */
class AndroidBenchmarkConventionPlugin : Plugin<Project> {
    override fun apply(target: Project) = with(target) {
        pluginManager.apply("com.android.test")

        extensions.configure<TestExtension> {
            configureKotlinAndroid(this)

            targetProjectPath = ":app"
            // The test starts and kills the app, so it cannot live in its process.
            experimentalProperties["android.experimental.self-instrumenting"] = true

            defaultConfig {
                targetSdk = PekBuildConfig.TARGET_SDK
                testInstrumentationRunner = PekBuildConfig.TEST_RUNNER
                missingDimensionStrategy(FLAVOR_DIMENSION, PekFlavor.Prod.flavorName)
            }

            buildTypes {
                create(PekBuildConfig.BENCHMARK_BUILD_TYPE) {
                    isDebuggable = true
                    signingConfig = signingConfigs.getByName("debug")
                    matchingFallbacks += "release"
                }
            }
        }

        // A debug app is several times slower, so its numbers mean nothing.
        extensions.configure<TestAndroidComponentsExtension> {
            beforeVariants { variant ->
                variant.enable = variant.buildType == PekBuildConfig.BENCHMARK_BUILD_TYPE
            }
        }
    }
}
