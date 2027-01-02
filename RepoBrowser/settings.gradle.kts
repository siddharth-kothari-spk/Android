pluginManagement {
    repositories {
        google()
        mavenCentral()
        gradlePluginPortal()
    }
}

dependencyResolutionManagement {
    // All dependency versions live in gradle/libs.versions.toml; module build
    // files declare repositories nowhere and versions rarely.
    repositoriesMode.set(RepositoriesMode.FAIL_ON_PROJECT_REPOS)
    repositories {
        google()
        mavenCentral()
    }
}

rootProject.name = "RepoBrowser"
include(":app")
// The Kotlin Multiplatform module: one Kotlin source set compiled twice --
// once to Android bytecode, once to an iOS framework.
include(":shared")
