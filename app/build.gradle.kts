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
        versionCode = 10
        versionName = "1.5.1"
    }

    // Chave fixa (a mesma do HexCore): cada versão nova instala POR CIMA, sem desinstalar.
    signingConfigs {
        create("hex") {
            storeFile = file("hexcore.keystore")
            storePassword = "hexcore7k"
            keyAlias = "hexcore"
            keyPassword = "hexcore7k"
        }
    }

    buildTypes {
        debug {
            signingConfig = signingConfigs.getByName("hex")
        }
        release {
            // Encolhe o APK ao máximo.
            isMinifyEnabled = true
            isShrinkResources = true
            proguardFiles(getDefaultProguardFile("proguard-android-optimize.txt"))
            signingConfig = signingConfigs.getByName("hex")
        }
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }
}

// Sem dependências. Nenhuma. Zero. É isso que deixa o launcher leve.
