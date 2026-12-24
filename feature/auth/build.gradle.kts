plugins {
    alias(libs.plugins.pekseries.android.feature)
}

android {
    namespace = "az.pekstudios.pekseries.feature.auth"
}

dependencies {
    implementation(projects.core.domain)

    implementation(libs.androidx.credentials)
    // Lets Credential Manager ask Google Play services for Google accounts.
    runtimeOnly(libs.androidx.credentials.play.services)
    implementation(libs.google.id)
    implementation(libs.timber)

    testImplementation(libs.robolectric)
}
