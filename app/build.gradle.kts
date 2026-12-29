// AGP 9 compiles Kotlin itself (built-in Kotlin), so no kotlin-android plugin here.
plugins {
    alias(libs.plugins.android.application)
    alias(libs.plugins.kotlin.compose)
}

// Release signing comes from %USERPROFILE%\.gradle\gradle.properties (outside the repo).
// Without it, assembleRelease still builds, just unsigned.
val keystorePath: String? = providers.gradleProperty("cozy.keystore.path").orNull

android {
    namespace = "com.rabuaysheh.tvcozyui"
    compileSdk = 37

    defaultConfig {
        applicationId = "com.rabuaysheh.tvcozyui"
        minSdk = 30
        targetSdk = 34
        versionCode = 20
        versionName = "0.10.3"

        // The TV is 32-bit only. We ship no native code; this guards against a library sneaking some in.
        ndk { abiFilters += "armeabi-v7a" }
    }

    androidResources {
        // English UI with Arabic touches: drop every other translation from dependencies.
        localeFilters += listOf("en", "ar")
    }

    signingConfigs {
        if (keystorePath != null) {
            create("release") {
                storeFile = file(keystorePath)
                storePassword = providers.gradleProperty("cozy.keystore.password").get()
                keyAlias = providers.gradleProperty("cozy.key.alias").get()
                keyPassword = providers.gradleProperty("cozy.key.password").get()
            }
        }
    }

    buildTypes {
        release {
            isMinifyEnabled = true
            isShrinkResources = true
            proguardFiles(
                getDefaultProguardFile("proguard-android-optimize.txt"),
                "proguard-rules.pro",
            )
            if (keystorePath != null) {
                signingConfig = signingConfigs.getByName("release")
            }
        }
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }

    buildFeatures {
        compose = true
    }
}

dependencies {
    implementation(project(":prayer"))
    implementation(project(":calendar"))

    implementation(libs.androidx.core.ktx)
    implementation(libs.androidx.activity.compose)
    implementation(libs.androidx.lifecycle.runtime.compose)
    implementation(libs.androidx.datastore.preferences)

    implementation(platform(libs.androidx.compose.bom))
    implementation(libs.androidx.compose.ui)
    implementation(libs.androidx.compose.foundation)
    implementation(libs.androidx.compose.ui.tooling.preview)
    implementation(libs.androidx.tv.material)

    debugImplementation(libs.androidx.compose.ui.tooling)

    testImplementation(libs.junit)
}
