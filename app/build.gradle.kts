plugins {
    alias(libs.plugins.android.application)
    alias(libs.plugins.kotlin.compose)
}

// Fixed signing key supplied by CI secrets; without it the default debug key is used.
val signingPath = System.getenv("SIGNING_KEYSTORE_PATH")
val signingPassword = System.getenv("SIGNING_PASSWORD")

android {
    namespace = "com.stickerlauncher.app"
    compileSdk {
        version = release(37) { minorApiLevel = 1 }
    }

    defaultConfig {
        applicationId = "com.stickerlauncher.app"
        minSdk = 29
        targetSdk = 37
        versionCode = 1
        versionName = "0.1.0-foundation"

        testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"
    }

    signingConfigs {
        if (!signingPath.isNullOrBlank() && !signingPassword.isNullOrBlank()) {
            getByName("debug") {
                storeFile = file(signingPath)
                storePassword = signingPassword
                keyAlias = "stickerlauncher"
                keyPassword = signingPassword
                storeType = "PKCS12"
            }
        }
    }

    buildFeatures {
        compose = true
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }
}

dependencies {
    implementation(project(":core:designsystem"))
    implementation(project(":feature:home"))
    implementation(project(":feature:appdrawer"))
    implementation(project(":feature:editor"))
    implementation(project(":feature:worlds"))
    implementation(project(":core:database"))
    implementation(project(":engine:theme"))
    implementation(libs.androidx.room.ktx)
    implementation(libs.androidx.activity.compose)
    implementation(libs.androidx.compose.ui)
    implementation(libs.androidx.compose.foundation)
    implementation(libs.androidx.compose.material3)
    debugImplementation(libs.androidx.compose.ui.tooling)
}
