plugins {
    alias(libs.plugins.android.library)
}

android {
    namespace = "com.stickerlauncher.feature.worlds"
    compileSdk {
        version = release(37) { minorApiLevel = 1 }
    }
    defaultConfig { minSdk = 29 }
    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }
}

dependencies {
    implementation(project(":core:database"))
    implementation(libs.kotlinx.coroutines.android)
    testImplementation(libs.junit)
}
