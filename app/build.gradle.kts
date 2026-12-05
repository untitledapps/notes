plugins {
    alias(libs.plugins.android.application)
    alias(libs.plugins.kotlin.compose)
    alias(libs.plugins.kotlin.serialization)
    alias(libs.plugins.ksp)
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
    const val minor = 0
    const val patch = 0
}

android {
    namespace = "app.untitlednotes"
    compileSdk {
        version = release(37) { minorApiLevel = 1 }
    }

    defaultConfig {
        applicationId = "io.github.untitledapps.notes"
        minSdk = 31
        targetSdk = 37
        // Semantic versioning: MAJOR.MINOR.PATCH (see CHANGELOG.md). versionCode follows it.
        versionCode = appVersion.major * 10_000 + appVersion.minor * 100 + appVersion.patch
        versionName = "${appVersion.major}.${appVersion.minor}.${appVersion.patch}"
    }

    signingConfigs {
        if (releaseKey != null) create("release") {
            storeFile = releaseKey
            storePassword = secret("UNTITLED_STORE_PASSWORD")
            keyAlias = secret("UNTITLED_KEY_ALIAS")
            keyPassword = secret("UNTITLED_KEY_PASSWORD")
        }
    }

    buildTypes {
        release {
            isMinifyEnabled = true
            isShrinkResources = true
            proguardFiles(getDefaultProguardFile("proguard-android-optimize.txt"), "proguard-rules.pro")
            signingConfig = signingConfigs.getByName(if (releaseKey != null) "release" else "debug")
        }
    }

    // No Google-encrypted dependency list in the APK: only Google can read it, so F-Droid
    // style repositories (IzzyOnDroid) flag it. The dependencies are public in this repo anyway.
    dependenciesInfo {
        includeInApk = false
        includeInBundle = false
    }

    testOptions {
        // Plain JVM tests: Android framework calls return defaults instead of throwing.
        unitTests.isReturnDefaultValues = true
    }

    // The root CHANGELOG.md is shipped in the app (What's new screen).
    sourceSets.getByName("main").assets.directories.add(layout.buildDirectory.dir("generated/changelog").get().asFile.path)

    // Ship only the languages the app speaks (libraries bring ~90 translations otherwise).
    androidResources {
        localeFilters += listOf("en", "fr")
    }

    buildFeatures {
        compose = true
    }
}

dependencies {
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
    implementation(libs.materialkolor)
    implementation(libs.work.runtime)
    implementation(libs.emoji.picker)
    testImplementation(libs.junit)
}

val copyChangelog = tasks.register<Copy>("copyChangelog") {
    from(rootProject.file("CHANGELOG.md"))
    into(layout.buildDirectory.dir("generated/changelog"))
}
tasks.named("preBuild") { dependsOn(copyChangelog) }

// IzzyOnDroid shows the notes of each version from fastlane/…/changelogs/<versionCode>.txt.
// They are copied from this version's section of CHANGELOG.md, so the changelog is written once.
val fastlaneChangelog = tasks.register("fastlaneChangelog") {
    val source = rootProject.file("CHANGELOG.md")
    val version = "${appVersion.major}.${appVersion.minor}.${appVersion.patch}"
    val code = appVersion.major * 10_000 + appVersion.minor * 100 + appVersion.patch
    val target = rootProject.file("fastlane/metadata/android/en-US/changelogs/$code.txt")
    inputs.file(source)
    outputs.file(target)
    doLast {
        val section = source.readText().replace("\r\n", "\n")
            .substringAfter("\n## $version", "").substringAfter("\n").substringBefore("\n## ").trim()
        if (section.isNotEmpty()) target.writeText(section + "\n")
    }
}
tasks.named("preBuild") { dependsOn(fastlaneChangelog) }

// Every release build (the one installed on the phone) runs the unit tests first:
// a failing test stops the build, so a regression never reaches the phone.
tasks.matching { it.name == "assembleRelease" || it.name == "bundleRelease" }.configureEach {
    dependsOn("testDebugUnitTest")
}
