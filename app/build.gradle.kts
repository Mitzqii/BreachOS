plugins {
    id("com.android.application")
}

android {
    namespace = "com.mitzqii.breach"
    compileSdk = 34

    defaultConfig {
        applicationId = "com.mitzqii.breach"
        minSdk = 26
        targetSdk = 34
        versionCode = 3
        versionName = "1.2"
    }

    buildTypes {
        release {
            // Encolhe o APK ao máximo. Assinado com a chave de debug só pra dar pra instalar direto.
            isMinifyEnabled = true
            isShrinkResources = true
            proguardFiles(getDefaultProguardFile("proguard-android-optimize.txt"))
            signingConfig = signingConfigs.getByName("debug")
        }
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }
}

// Sem dependências. Nenhuma. Zero. É isso que deixa o launcher leve.
