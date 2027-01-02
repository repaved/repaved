// The build for the whole repo. The app's own build is in app/.

plugins {
    alias(libs.plugins.android.application) apply false

    // The Android plugin brings its own, older Kotlin. Loading this one
    // here, without applying it, makes the build use the Kotlin version
    // from gradle/libs.versions.toml.
    alias(libs.plugins.kotlin.android) apply false

    alias(libs.plugins.kotlin.compose) apply false

    alias(libs.plugins.spotless)
}

// The formatter. The 80-column limit comes from .editorconfig.
spotless {
    kotlin {
        target("app/src/**/*.kt")
        ktlint(libs.versions.ktlint.get())
    }

    kotlinGradle {
        target("*.gradle.kts", "app/*.gradle.kts")
        ktlint(libs.versions.ktlint.get())
    }
}
