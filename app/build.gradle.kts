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
        versionCode = 2
        versionName = "2.0"
    }
}

dependencies {
    implementation(platform("com.google.firebase:firebase-bom:35.3.0"))

    implementation("com.google.firebase:firebase-auth")
    implementation("com.google.firebase:firebase-firestore")
}
