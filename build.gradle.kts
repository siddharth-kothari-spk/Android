// Plugin versions are resolved here; each module applies what it needs.
// There is no `org.jetbrains.kotlin.android` plugin: AGP 9 compiles Kotlin
// itself (built-in Kotlin), and declaring the Compose and serialization
// plugins pins the Kotlin Gradle plugin version for the whole build.
// :app is Gradle's Android application plugin; :shared is the Kotlin
// Multiplatform pair -- one Kotlin source set compiled for Android and iOS.
plugins {
    alias(libs.plugins.android.application) apply false
    alias(libs.plugins.android.kmp.library) apply false
    alias(libs.plugins.kotlin.multiplatform) apply false
    alias(libs.plugins.kotlin.compose) apply false
    alias(libs.plugins.kotlin.serialization) apply false
}
