plugins {
    alias(libs.plugins.android.test)
    alias(libs.plugins.baselineprofile)
}

/**
 * Makes the app's startup profile: the list of code Android compiles ahead, at install, so the
 * app opens and scrolls smoothly from the first launch. Run it on an emulator or a phone
 * (API 33+ or rooted) after big changes, then commit the result:
 *   ./gradlew :app:generateReleaseBaselineProfile
 * It lands in app/src/release/generated/baselineProfiles/.
 */
android {
    namespace = "app.untitlednotes.baselineprofile"
    compileSdk {
        version = release(37) { minorApiLevel = 1 }
    }

    defaultConfig {
        minSdk = 31
        targetSdk = 37
        testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"
    }

    targetProjectPath = ":app"
}

baselineProfile {
    // The device plugged in or the emulator running, not one Gradle starts.
    useConnectedDevices = true
}

dependencies {
    implementation(libs.androidx.test.ext.junit)
    implementation(libs.uiautomator)
    implementation(libs.benchmark.macro.junit4)
}
