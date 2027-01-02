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

// What Git says when asked. It is empty when Git is missing or when
// the code is not in a checkout, such as an unpacked archive.
fun git(vararg words: String): String =
    runCatching {
        providers
            .exec {
                commandLine("git", *words)
                isIgnoreExitValue = true
            }.standardOutput
            .asText
            .get()
            .trim()
    }.getOrDefault("")

// The commit that a build is made from, for the app's log. A report
// from a car has to say exactly which build it came from. A crash in
// an optimized build can only be read line by line with a table that
// the same commit makes again. "+changes" means the build also held
// work that was in no commit.
val commitHash = git("rev-parse", "HEAD").ifEmpty { "unknown" }
val uncommitted = git("status", "--porcelain").isNotEmpty()
val commit = if (uncommitted) "$commitHash+changes" else commitHash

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
        buildConfigField("String", "COMMIT", "\"$commit\"")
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
                // Ours keep real names, for the crash record.
                "proguard-rules.pro",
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

    // One version of coroutines for every part of the build. Without
    // this, our code compiled against the version that Compose brings
    // and shipped with the newer one that the map brings.
    implementation(platform(libs.kotlinx.coroutines.bom))
    implementation(libs.kotlinx.coroutines.core)

    testImplementation(libs.junit)
    testImplementation(libs.kotlinx.coroutines.test)
}
