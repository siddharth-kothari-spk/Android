import org.jetbrains.kotlin.gradle.dsl.JvmTarget

plugins {
    alias(libs.plugins.kotlin.multiplatform)
    alias(libs.plugins.kotlin.serialization)
    alias(libs.plugins.android.kmp.library)
}

// Nothing lives in this module yet. The point of this file right now is to
// prove the Gradle side works (AGP 9 + KMP library plugin + a Kotlin 2.4
// compiler that compiles the same sources twice) before any app code moves in.
kotlin {
    android {
        namespace = "com.example.repobrowser.shared"
        // Must match :app (37.1 = Android 17 QPR1) or the AndroidX artifacts
        // this module pulls in fail their AAR metadata check.
        compileSdk {
            version = release(37) {
                minorApiLevel = 1
            }
        }
        minSdk = 24
        // Heavyweight tests are opt-in for a KMP Android target; without this
        // commonTest sources have no Android host test compilation to run in.
        withHostTest {}
        compilerOptions {
            jvmTarget.set(JvmTarget.JVM_17)
        }
    }

    // Two iOS targets: a real device (arm64) and the arm64 simulator. Each
    // produces Shared.framework -- the artifact Xcode links against.
    listOf(iosArm64(), iosSimulatorArm64()).forEach { target ->
        target.binaries.framework {
            baseName = "Shared"
            // Static linking means Xcode embeds no dylib and there is nothing
            // to code-sign separately; the Swift side just imports Shared.
            isStatic = true
        }
    }

    sourceSets {
        commonMain.dependencies {
            // `api`: HomeStore's constructor takes a CoroutineScope and its state
            // property is a StateFlow, so these types are part of the public
            // surface the Android app and the iOS framework both see.
            api(libs.kotlinx.coroutines.core)
            implementation(libs.kotlinx.serialization.json)
            // `api`, not `implementation`: HttpClient is a parameter of
            // GitHubApi's public constructor, so Ktor is part of this module's
            // public surface and :app needs its types to compile -- the catch
            // clause in HomeViewModel names ResponseException.
            api(libs.ktor.client.core)
            implementation(libs.ktor.client.content.negotiation)
            implementation(libs.ktor.serialization.kotlinx.json)
        }
        // No engine is named in common code; each platform supplies its own:
        // OkHttp here, NSURLSession on iOS.
        androidMain.dependencies {
            implementation(libs.ktor.client.okhttp)
        }
        iosMain.dependencies {
            implementation(libs.ktor.client.darwin)
        }
        commonTest.dependencies {
            implementation(kotlin("test"))
            implementation(libs.ktor.client.mock)
            implementation(libs.kotlinx.coroutines.test)
        }
    }
}
