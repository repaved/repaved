// The Android app, app.repaved.launcher.

plugins {
    alias(libs.plugins.android.application)
    alias(libs.plugins.kotlin.compose)
}

// The key that signs both test builds. It lives in the repo so that one
// agent's build can update another's. It protects nothing. The release
// key is Niko's and is never near this repo.
val testKeyFile = file("test-builds.keystore")
val testKeyPassword = "repaved"
val testKeyAlias = "test"

// Both test builds wear the orange icon, which is kept in one place.
val testBuildsResources = "src/test-builds/res"

// Files that the unit tests read straight from their folders: the
// map's style, pictures and letter files, and the country shapes.
val mapFilesForTests = "src/main/assets/map"
val mapShapesForTests = "map/regions.json"

// Both test builds carry the made-up drives, so that one can be
// replayed on the map. They stay in scenarios/, where the tests read
// them. The release build carries none.
val testBuildsDrives = "../scenarios/drives"

// The numbers come from gradle/libs.versions.toml, like every other
// version in the build.
val sdk = libs.versions.sdk
val sdkToCompile = sdk.compile
val appVersion = libs.versions.app
val javaLevel = JavaVersion.toVersion(libs.versions.java.get())

android {
    namespace = "app.repaved.launcher"

    compileSdk {
        version =
            release(sdkToCompile.major.get().toInt()) {
                minorApiLevel = sdkToCompile.minor.get().toInt()
            }
    }

    defaultConfig {
        applicationId = "app.repaved.launcher"
        minSdk = sdk.min.get().toInt()
        targetSdk = sdk.target.get().toInt()
        versionCode = appVersion.code.get().toInt()
        versionName = appVersion.name.get()
    }

    signingConfigs {
        create("testBuilds") {
            storeFile = testKeyFile
            storePassword = testKeyPassword
            keyAlias = testKeyAlias
            keyPassword = testKeyPassword
        }
    }

    buildTypes {
        // For the emulator. It is slow, so never judge speed with it.
        debug {
            applicationIdSuffix = ".debug"
            signingConfig = signingConfigs.getByName("testBuilds")
            buildConfigField("boolean", "TEST_BUILD", "true")
        }

        // The real app. It is left unsigned. Niko signs it himself.
        release {
            isMinifyEnabled = true
            isShrinkResources = true
            proguardFiles(
                getDefaultProguardFile("proguard-android-optimize.txt"),
            )
            buildConfigField("boolean", "TEST_BUILD", "false")
        }

        // The test build that goes in the car. It is built like the
        // release, so it is as fast, but it keeps the test ID, key and
        // icon, and can sit beside the real app.
        create("car") {
            initWith(getByName("release"))
            applicationIdSuffix = ".debug"
            signingConfig = signingConfigs.getByName("testBuilds")
            matchingFallbacks += "release"
            buildConfigField("boolean", "TEST_BUILD", "true")
        }
    }

    sourceSets {
        getByName("debug") {
            res.directories += testBuildsResources
            assets.directories += testBuildsDrives
        }

        getByName("car") {
            res.directories += testBuildsResources
            assets.directories += testBuildsDrives
        }
    }

    buildFeatures {
        buildConfig = true
        compose = true
    }

    compileOptions {
        sourceCompatibility = javaLevel
        targetCompatibility = javaLevel
    }
}

dependencies {
    implementation(platform(libs.compose.bom))
    implementation(libs.activity.compose)
    implementation(libs.compose.foundation)
    implementation(libs.compose.ui)
    implementation(libs.maplibre)

    // The map engine ships this already. Our code reads the map's
    // style with it, in the app and in the tests.
    implementation(libs.gson)

    // One version of coroutines for every part of the build. Without
    // this, our code compiled against the version that Compose brings
    // and shipped with the newer one that the map brings.
    implementation(platform(libs.kotlinx.coroutines.bom))
    implementation(libs.kotlinx.coroutines.core)

    testImplementation(libs.junit)
    testImplementation(libs.kotlinx.coroutines.test)
}

// Gradle runs a test again only when something it knows the test
// uses has changed. Some tests read files that are not code, so
// Gradle has to be told. Without this, a broken style file or drive
// passed as "up to date", and a fresh clone took a pass from the
// build cache. Every folder that a test reads is named here. The
// drives are the only ones outside app/.
tasks.withType<Test>().configureEach {
    inputs
        .dir(testBuildsDrives)
        .withPropertyName("drives")
        .withPathSensitivity(PathSensitivity.RELATIVE)

    inputs
        .dir(mapFilesForTests)
        .withPropertyName("mapFiles")
        .withPathSensitivity(PathSensitivity.RELATIVE)

    inputs
        .file(mapShapesForTests)
        .withPropertyName("mapShapes")
        .withPathSensitivity(PathSensitivity.RELATIVE)
}
