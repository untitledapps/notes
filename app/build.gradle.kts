plugins {
    alias(libs.plugins.android.application)
    alias(libs.plugins.kotlin.compose)
    alias(libs.plugins.kotlin.serialization)
    alias(libs.plugins.ksp)
    alias(libs.plugins.baselineprofile)
    alias(libs.plugins.roborazzi)
}

/**
 * Release signing, read from Gradle properties (~/.gradle/gradle.properties) or environment
 * variables of the same names, never from the repository:
 * UNTITLED_STORE_FILE, UNTITLED_STORE_PASSWORD, UNTITLED_KEY_ALIAS, UNTITLED_KEY_PASSWORD.
 * Without them (a fresh clone, CI), release builds are signed with the debug key.
 */
fun secret(name: String): String? =
    (findProperty(name) as String?)?.takeIf { it.isNotBlank() } ?: System.getenv(name)?.takeIf { it.isNotBlank() }

val releaseKey = secret("UNTITLED_STORE_FILE")?.let(::file)?.takeIf { it.exists() }

/** Bump here for every release: MAJOR = breaking change (e.g. backup format), MINOR = features, PATCH = fixes. */
object appVersion {
    const val major = 1
    const val minor = 5
    const val patch = 0
}

android {
    namespace = "app.untitlednotes"
    compileSdk {
        version = release(37) { minorApiLevel = 1 }
    }

    defaultConfig {
        applicationId = "io.github.untitledapps.notes"
        minSdk = 26
        targetSdk = 37
        // Semantic versioning: MAJOR.MINOR.PATCH (see CHANGELOG.md). versionCode follows it.
        versionCode = appVersion.major * 10_000 + appVersion.minor * 100 + appVersion.patch
        versionName = "${appVersion.major}.${appVersion.minor}.${appVersion.patch}"
        testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"
        // Other Untitled apps signed with the same key read the data with it (see NotesContract).
        manifestPlaceholders["dataPermission"] = "io.github.untitledapps.permission.ACCESS_DATA"
    }

    signingConfigs {
        if (releaseKey != null) create("release") {
            storeFile = releaseKey
            storePassword = secret("UNTITLED_STORE_PASSWORD")
            keyAlias = secret("UNTITLED_KEY_ALIAS")
            keyPassword = secret("UNTITLED_KEY_PASSWORD")
        }
    }

    // The map's native code, compressed in the APK: a much smaller download, unpacked on install.
    packaging { jniLibs.useLegacyPackaging = true }

    buildTypes {
        // Its own app next to the release one: the interface tests can install and run it on a
        // phone or emulator that has the real app, without touching that app's data.
        debug {
            applicationIdSuffix = ".debug"
            // Signed with the debug key: its own permission, shared with the other apps' debug builds.
            manifestPlaceholders["dataPermission"] = "io.github.untitledapps.permission.ACCESS_DATA_DEBUG"
        }
        release {
            isMinifyEnabled = true
            isShrinkResources = true
            proguardFiles(getDefaultProguardFile("proguard-android-optimize.txt"), "proguard-rules.pro")
            signingConfig = signingConfigs.getByName(if (releaseKey != null) "release" else "debug")
            // The map's engine is native code, ~10 MB per processor type. Phones are all ARM: the
            // x86 copies only serve emulators, and stay in debug builds.
            ndk { abiFilters += listOf("arm64-v8a", "armeabi-v7a") }
        }
    }

    // No Google-encrypted dependency list in the APK: only Google could read it, and the
    // dependencies are public in this repo anyway.
    dependenciesInfo {
        includeInApk = false
        includeInBundle = false
    }

    testOptions {
        // Plain JVM tests: Android framework calls return defaults instead of throwing.
        unitTests.isReturnDefaultValues = true
        // Screen tests run on the JVM (Robolectric) and need the app's resources.
        unitTests.isIncludeAndroidResources = true
        // Robolectric's Android copies go in the Gradle home (D:\.code\.tools\gradle), not in ~/.m2.
        unitTests.all { it.systemProperty("maven.repo.local", gradle.gradleUserHomeDir.resolve("robolectric").path) }
    }

    // The root CHANGELOG.md is shipped in the app (What's new screen).
    sourceSets.getByName("main").assets.directories.add(layout.buildDirectory.dir("generated/changelog").get().asFile.path)

    // Ship only the languages the app speaks (libraries bring ~90 translations otherwise).
    androidResources {
        localeFilters += listOf("en", "fr")
        // Lists the app's languages for Android's per-app language setting (from res/values-*).
        generateLocaleConfig = true
    }

    buildFeatures {
        compose = true
    }
}

dependencies {
    implementation(project(":kit-ui"))
    implementation(project(":kit-contract"))
    implementation(platform(libs.compose.bom))
    implementation(libs.compose.ui)
    implementation(libs.compose.foundation)
    implementation(libs.compose.material3)
    implementation(libs.compose.icons.extended)
    implementation(libs.activity.compose)
    implementation(libs.lifecycle.runtime.compose)
    implementation(libs.room.runtime)
    implementation(libs.room.ktx)
    ksp(libs.room.compiler)
    implementation(libs.datastore.preferences)
    implementation(libs.serialization.json)
    implementation(libs.work.runtime)
    implementation(libs.emoji.picker)
    implementation(libs.core.remoteviews)
    // The map of location reminders (vector, drawn in the app's colors).
    implementation(libs.maplibre)
    implementation(libs.okhttp)
    // Installs the startup profile below on phones that don't get it from the store.
    implementation(libs.profileinstaller)
    // The startup profile: the code compiled ahead at install (see the baselineprofile module).
    baselineProfile(project(":baselineprofile"))
    testImplementation(libs.junit)
    // The real org.json: Android's is only a stub in unit tests.
    testImplementation(libs.orgjson)
    // Screens drawn on the JVM (Robolectric) and compared with reference images (Roborazzi).
    testImplementation(platform(libs.compose.bom))
    testImplementation(libs.compose.ui.test.junit4)
    testImplementation(libs.androidx.test.ext.junit)
    testImplementation(libs.robolectric)
    testImplementation(libs.work.testing)
    testImplementation(libs.roborazzi)
    testImplementation(libs.roborazzi.compose)
    androidTestImplementation(platform(libs.compose.bom))
    androidTestImplementation(libs.compose.ui.test.junit4)
    androidTestImplementation(libs.androidx.test.ext.junit)
    androidTestImplementation(libs.androidx.test.runner)
    debugImplementation(libs.compose.ui.test.manifest)
}

val copyChangelog = tasks.register<Copy>("copyChangelog") {
    from(rootProject.file("CHANGELOG.md"))
    into(layout.buildDirectory.dir("generated/changelog"))
}
tasks.named("preBuild") { dependsOn(copyChangelog) }

// Every release build (the one installed on the phone) runs the unit tests first:
// a failing test stops the build, so a regression never reaches the phone.
tasks.matching { it.name == "assembleRelease" || it.name == "bundleRelease" }.configureEach {
    dependsOn("testDebugUnitTest")
}

// Reference images live with the tests; gradle.properties turns the comparison on (see the commands there).
roborazzi {
    outputDir.set(file("src/test/screenshots"))
}
