plugins {
    id("com.android.application")
    id("org.jetbrains.kotlin.android")
}

android {
    namespace = "io.github.djeldes75.trazo"
    compileSdk = 35

    defaultConfig {
        applicationId = "io.github.djeldes75.trazo"
        minSdk = 26
        targetSdk = 35
        versionCode = 2
        versionName = "0.2.0"
    }

    // Siempre la misma firma: así cada versión nueva se instala encima de la anterior
    // sin tener que borrar la app (y sin perder lo escrito).
    signingConfigs {
        create("trazo") {
            storeFile = file("trazo.keystore")
            storePassword = "trazo-android"
            keyAlias = "trazo"
            keyPassword = "trazo-android"
        }
    }
    buildTypes {
        debug { signingConfig = signingConfigs.getByName("trazo") }
        release {
            isMinifyEnabled = false
            signingConfig = signingConfigs.getByName("trazo")
        }
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }
    kotlinOptions { jvmTarget = "17" }
}

dependencies {
    implementation("androidx.core:core-ktx:1.15.0")
    implementation("androidx.appcompat:appcompat:1.7.0")
    implementation("com.google.android.material:material:1.12.0")
    // Reconocimiento de letra de Google: gratis y funciona sin internet
    // (solo descarga una vez el idioma, unos 20 MB)
    implementation("com.google.mlkit:digital-ink-recognition:19.0.0")
}
