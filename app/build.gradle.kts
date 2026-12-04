plugins {
    id("com.android.application")
    id("org.jetbrains.kotlin.android")
}

// El workflow de GitHub pasa estos valores; en local usa los de por defecto.
val vc = (project.findProperty("vc") as String?)?.toIntOrNull() ?: 1
val vn = (project.findProperty("vn") as String?) ?: "1.0.0"

android {
    namespace = "com.example.simplepdf"
    compileSdk = 34
    defaultConfig {
        applicationId = "com.example.simplepdf"
        minSdk = 24
        targetSdk = 34
        versionCode = vc      // sube en cada build => Android lo acepta como actualización
        versionName = vn
    }
    signingConfigs {
        create("release") {
            storeFile = file("release.keystore")
            storePassword = "simplepdf123"
            keyAlias = "simplepdf"
            keyPassword = "simplepdf123"
        }
    }
    buildTypes {
        release {
            isMinifyEnabled = false
            signingConfig = signingConfigs.getByName("release")
        }
    }
    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }
    kotlinOptions { jvmTarget = "17" }
}
