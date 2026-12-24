plugins {
    alias(libs.plugins.pekseries.android.library)
}

android {
    namespace = "az.pekstudios.pekseries.core.model"
}

dependencies {
    testImplementation(libs.truth)
}
