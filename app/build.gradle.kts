plugins {
    id("com.android.application")
    id("org.jetbrains.kotlin.android")
}

android {
    namespace = "com.bkm.worldtv"
    compileSdk = 37

    defaultConfig {
        applicationId = "com.bkm.worldtv"
        minSdk = 23
        targetSdk = 35
        versionCode = 1
        versionName = "1.0"
    }
}
