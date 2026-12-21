plugins {
    id("com.android.application")
    id("org.jetbrains.kotlin.android")
}

android {
    namespace = "com.abhinav.koreanwords"
    compileSdk = 35

    defaultConfig {
        applicationId = "com.abhinav.koreanwords"
        minSdk = 23
        targetSdk = 35
        versionCode = 4
        versionName = "1.5"
    }
}


dependencies {
    implementation("androidx.core:core-ktx:1.15.0")
}
