plugins {
    id("com.android.application")
    id("org.jetbrains.kotlin.android")
    id("org.jetbrains.kotlin.plugin.compose")
}
android {
    namespace = "id.sakuverse.yakitsuke"
    compileSdk = 35
    defaultConfig {
        applicationId = "id.sakuverse.yakitsuke"
        minSdk = 24
        targetSdk = 35
        versionCode = 1
        versionName = "0.1.0"
        ndk { abiFilters += listOf("armeabi-v7a", "arm64-v8a") }
    }
    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }
    buildFeatures { compose = true }
    // ass-kt dan ffmpeg-kit sama-sama membawa libc++_shared.so
    packaging { jniLibs { pickFirsts += "**/libc++_shared.so" } }
}
kotlin { compilerOptions { jvmTarget.set(org.jetbrains.kotlin.gradle.dsl.JvmTarget.JVM_17) } }
dependencies {
    implementation(project(":encode"))
    implementation("androidx.activity:activity-compose:1.9.3")
    implementation(platform("androidx.compose:compose-bom:2024.12.01"))
    implementation("androidx.compose.ui:ui")
    implementation("androidx.compose.material3:material3")
    // Dipasang sejak awal untuk tes akur dengan FFmpeg (dipakai SakuToolbox)
    implementation("io.github.peerless2012:ass-kt:0.6.0-rc01")
}
