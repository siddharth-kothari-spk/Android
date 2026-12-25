plugins { id("com.android.application") }

android {
    namespace = "dev.learning.expenses"
    compileSdk { version = release(37) { minorApiLevel = 1 } }
    defaultConfig {
        applicationId = "dev.learning.expenses"
        minSdk = 24
        targetSdk = 37
        versionCode = 1
        versionName = "1.0"
    }
}
dependencies { testImplementation("junit:junit:4.13.2") }
