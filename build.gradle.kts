// Plugin versions are resolved here; the app module applies them.
// There is no `org.jetbrains.kotlin.android` plugin: AGP 9 compiles Kotlin
// itself (built-in Kotlin), and declaring the Compose and serialization
// plugins pins the Kotlin Gradle plugin version for the whole build.
plugins {
    alias(libs.plugins.android.application) apply false
    alias(libs.plugins.kotlin.compose) apply false
    alias(libs.plugins.kotlin.serialization) apply false
}
