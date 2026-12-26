import com.google.firebase.crashlytics.buildtools.gradle.CrashlyticsExtension

plugins {
    alias(libs.plugins.pekseries.android.application)
    alias(libs.plugins.pekseries.android.application.compose)
    alias(libs.plugins.pekseries.android.hilt)
    alias(libs.plugins.pekseries.android.firebase)
    alias(libs.plugins.kotlin.serialization)
    alias(libs.plugins.google.services)
    alias(libs.plugins.firebase.crashlytics)
}

android {
    namespace = "az.pekstudios.pekseries"

    // With the merged manifest, so that a test can check it.
    testOptions.unitTests.isIncludeAndroidResources = true

    buildTypes {
        // Only release.yml turns this on. Any other minified build only checks or
        // measures, often with the placeholder Firebase config, and must not upload.
        matching { it.name in setOf("release", "benchmark") }.configureEach {
            configure<CrashlyticsExtension> {
                mappingFileUploadEnabled = providers
                    .gradleProperty("pekseries.uploadCrashMapping")
                    .map(String::toBoolean)
                    .getOrElse(false)
            }
        }
    }
}

dependencies {
    implementation(projects.core.data)
    implementation(projects.core.domain)
    implementation(projects.core.ui)
    implementation(projects.core.work)

    implementation(projects.feature.auth)
    implementation(projects.feature.detail)
    implementation(projects.feature.home)
    implementation(projects.feature.notifications)
    implementation(projects.feature.profile)
    implementation(projects.feature.search)
    implementation(projects.feature.watchlist)

    implementation(libs.androidx.core.ktx)
    implementation(libs.androidx.activity.compose)
    implementation(libs.androidx.lifecycle.runtime.compose)
    implementation(libs.androidx.navigation.compose)
    implementation(libs.androidx.work.runtime)
    implementation(libs.androidx.hilt.lifecycle.viewmodel.compose)
    implementation(libs.androidx.compose.material.icons.extended)

    // Collects by itself, no code calls it. It also adds the steps before a crash to the crash report.
    implementation(libs.firebase.analytics)
    implementation(libs.firebase.crashlytics)
    implementation(libs.firebase.messaging)

    implementation(libs.kotlinx.coroutines.android)
    implementation(libs.kotlinx.serialization.core)
    implementation(libs.timber)

    testImplementation(libs.junit)
    testImplementation(libs.androidx.test.core)
    testImplementation(libs.robolectric)
    testImplementation(libs.truth)
}
