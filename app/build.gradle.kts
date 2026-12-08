plugins {
    alias(libs.plugins.android.application)
    // Compose needs its compiler plugin; kotlinx.serialization needs its own.
    // Both are versioned by `kotlin` in the catalog, which also pins the
    // Kotlin Gradle plugin version used by AGP's built-in Kotlin support.
    alias(libs.plugins.kotlin.compose)
    alias(libs.plugins.kotlin.serialization)
}

android {
    namespace = "com.example.repobrowser"

    // 37.1 = Android 17 QPR1. `release(...)` with a minor level is the DSL for
    // SDK 36.1+. The androidx libraries used here are built against 37.1, so
    // compiling against 37.0 would fail with an AAR metadata error.
    compileSdk {
        version = release(37) {
            minorApiLevel = 1
        }
    }

    defaultConfig {
        applicationId = "com.example.repobrowser"
        // minSdk is the closest analogue of an iOS deployment target: 24 covers
        // effectively every active Android device.
        minSdk = 24
        targetSdk = 37
        versionCode = 1
        versionName = "1.0"
    }

    buildTypes {
        release {
            isMinifyEnabled = false
            proguardFiles(
                getDefaultProguardFile("proguard-android-optimize.txt"),
                "proguard-rules.pro",
            )
        }
    }

    buildFeatures {
        compose = true
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }
}

dependencies {
    // The Kotlin Multiplatform module. Right now it is empty, so this line
    // only proves the two modules link; the data layer moves into it next.
    implementation(project(":shared"))

    implementation(libs.androidx.core.ktx)
    implementation(libs.androidx.activity.compose)
    implementation(libs.androidx.lifecycle.viewmodel.compose)
    implementation(libs.androidx.lifecycle.runtime.compose)

    implementation(platform(libs.androidx.compose.bom))
    implementation(libs.androidx.compose.ui)
    implementation(libs.androidx.compose.material3)
    implementation(libs.androidx.compose.ui.tooling.preview)
    debugImplementation(libs.androidx.compose.ui.tooling)

    implementation(libs.androidx.navigation.compose)

    // Typed navigation routes are @Serializable, so the JSON runtime stays;
    // Retrofit itself is gone now that the network layer lives in :shared.
    implementation(libs.kotlinx.serialization.json)
    implementation(libs.kotlinx.coroutines.android)
}
