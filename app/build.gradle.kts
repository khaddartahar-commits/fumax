plugins {
    id("com.android.application")
    id("org.jetbrains.kotlin.android")
}

android {
    namespace = "com.fumax.app"
    compileSdk = 34

    defaultConfig {
        applicationId = "com.fumax.app"
        minSdk = 24
        targetSdk = 34
        versionCode = 1
        versionName = "4.0"
    }

    signingConfigs {
        create("release") {
            val ksPath = System.getenv("FUMAX_KEYSTORE")
            if (!ksPath.isNullOrBlank()) {
                storeFile = file(ksPath)
            }
            storePassword = System.getenv("FUMAX_STORE_PASS") ?: "fumax123456"
            keyAlias = System.getenv("FUMAX_KEY_ALIAS") ?: "fumax"
            keyPassword = System.getenv("FUMAX_KEY_PASS") ?: "fumax123456"
        }
    }

    buildTypes {
        release {
            isMinifyEnabled = false
            signingConfig = signingConfigs.getByName("release")
            proguardFiles(
                getDefaultProguardFile("proguard-android-optimize.txt"),
                "proguard-rules.pro"
            )
        }
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }

    kotlinOptions {
        jvmTarget = "17"
    }

    buildFeatures {
        compose = true
    }

    composeOptions {
        kotlinCompilerExtensionVersion = "1.5.8"
    }
}

dependencies {
    implementation("androidx.core:core-ktx:1.12.0")
    implementation("androidx.activity:activity-compose:1.8.2")
    implementation(platform("androidx.compose:compose-bom:2024.02.00"))
    implementation("androidx.compose.ui:ui")
    implementation("androidx.compose.material3:material3")
    implementation("androidx.compose.ui:ui-tooling-preview")
}
