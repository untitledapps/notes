pluginManagement {
    repositories {
        google()
        mavenCentral()
        gradlePluginPortal()
    }
}
dependencyResolutionManagement {
    repositoriesMode.set(RepositoriesMode.FAIL_ON_PROJECT_REPOS)
    repositories {
        google()
        mavenCentral()
    }
}
rootProject.name = "UntitledNotes"
include(":app")
include(":baselineprofile")

// Untitled Kit, shared by the Untitled apps: the `kit` submodule, or the kit's own folder next to this one.
val kitDir = file("../Untitled Kit").takeIf { it.resolve("settings.gradle.kts").exists() } ?: file("kit")
include(":kit-contract", ":kit-ui")
project(":kit-contract").projectDir = kitDir.resolve("contract")
project(":kit-ui").projectDir = kitDir.resolve("ui")
