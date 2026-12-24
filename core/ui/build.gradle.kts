plugins {
    alias(libs.plugins.pekseries.android.library)
    alias(libs.plugins.pekseries.android.library.compose)
}

android {
    namespace = "az.pekstudios.pekseries.core.ui"
}

dependencies {
    implementation(projects.core.domain)

    implementation(libs.androidx.core.ktx)

    testImplementation(projects.core.testing)
}
