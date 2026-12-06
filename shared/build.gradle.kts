import java.util.Properties

plugins {
    kotlin("multiplatform")
    kotlin("plugin.serialization")
    id("com.android.library")
    id("org.jetbrains.compose")
    id("org.jetbrains.kotlin.plugin.compose")
}

val localSecrets = Properties().apply {
    val file = rootProject.file("local.properties")
    if (file.exists()) file.inputStream().use { load(it) }
}
val supabaseUrl = localSecrets.getProperty("SUPABASE_URL", "https://hqnhtoonoyuvrdkxjrlo.supabase.co")
val supabasePublishableKey = localSecrets.getProperty("SUPABASE_PUBLISHABLE_KEY", "sb_publishable_iJc591NYapnIOEyKtYMmUQ_ZZ2Ew4Hk")

kotlin {
    androidTarget()
    wasmJs {
        browser()
        binaries.executable()
    }
    listOf(iosArm64(), iosSimulatorArm64()).forEach { target ->
        target.binaries.framework {
            baseName = "Shared"
            isStatic = true
        }
    }

    sourceSets {
        commonMain.dependencies {
            implementation(compose.runtime)
            implementation(compose.foundation)
            implementation(compose.material3)
            implementation(compose.ui)
            implementation(compose.components.resources)
            implementation("org.jetbrains.kotlinx:kotlinx-coroutines-core:1.11.0")
            implementation("io.github.jan-tennert.supabase:auth-kt:3.9.0")
            implementation("io.github.jan-tennert.supabase:postgrest-kt:3.9.0")
            implementation("io.github.jan-tennert.supabase:storage-kt:3.9.0")
            implementation("io.github.jan-tennert.supabase:functions-kt:3.9.0")
            implementation("io.github.vinceglb:filekit-dialogs-compose:0.17.1")
            implementation("io.ktor:ktor-client-core:3.6.1")
        }
        androidMain.dependencies {
            implementation("io.ktor:ktor-client-okhttp:3.6.1")
        }
        iosMain.dependencies {
            implementation("io.ktor:ktor-client-darwin:3.6.1")
        }
        wasmJsMain.dependencies {
            implementation("io.ktor:ktor-client-js:3.6.1")
        }
    }
}

android {
    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }
    namespace = "com.nossofinanceiro.shared"
    compileSdk = 37
    defaultConfig {
        minSdk = 26
        buildConfigField("String", "SUPABASE_URL", "\"$supabaseUrl\"")
        buildConfigField("String", "SUPABASE_PUBLISHABLE_KEY", "\"$supabasePublishableKey\"")
    }
    buildFeatures { buildConfig = true }
}
