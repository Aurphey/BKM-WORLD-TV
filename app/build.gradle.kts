plugins {
    id("com.android.application")
    id("com.google.gms.google-services")
}

android {
    namespace = "com.bkm.worldtv"
    compileSdk = 37

    defaultConfig {
        applicationId = "com.bkm.worldtv"
        minSdk = 24
        targetSdk = 35
        versionCode = 5
        versionName = "2.3"
    }
}

dependencies {
    implementation(platform("com.google.firebase:firebase-bom:35.3.0"))

    implementation("com.google.firebase:firebase-auth")
    implementation("com.google.firebase:firebase-firestore")

    // Lecteur vidéo BKM WORLD TV - AndroidX Media3
    implementation("androidx.media3:media3-exoplayer:1.11.1")
    implementation("androidx.media3:media3-exoplayer-hls:1.11.1")
    implementation("androidx.media3:media3-ui:1.11.1")
}
