plugins {
    id("com.android.application")
    kotlin("android")
}

android {
    namespace = "com.nossofinanceiro.android"
    compileSdk = 36

    defaultConfig {
        applicationId = "com.nossofinanceiro"
        minSdk = 26
        targetSdk = 36
        versionCode = 1
        versionName = "0.1.0"
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }
}

dependencies {
    implementation(project(":shared"))
    implementation("androidx.activity:activity-compose:1.12.2")
}
