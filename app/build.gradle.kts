import java.util.Properties

val localProps = Properties().apply {
    val f = rootProject.file("local.properties")
    if (f.exists()) f.inputStream().use { load(it) }
}
val smartcarClientId: String = localProps.getProperty("SMARTCAR_CLIENT_ID", "")
val smartcarClientSecret: String = localProps.getProperty("SMARTCAR_CLIENT_SECRET", "")
val smartcarApplicationId: String = localProps.getProperty("SMARTCAR_APPLICATION_ID", "")

// Release signing: passwords live in keystore.properties (git-ignored), never in this file.
val keystoreProps = Properties().apply {
    val f = rootProject.file("keystore.properties")
    if (f.exists()) f.inputStream().use { load(it) }
}

plugins {
    alias(libs.plugins.android.application)
    alias(libs.plugins.kotlin.compose)
    alias(libs.plugins.ksp)
}

android {
    namespace = "com.tanusha.topoff"
    compileSdk {
        version = release(37)
    }

    defaultConfig {
        applicationId = "com.tanusha.topoff"
        minSdk = 26
        targetSdk = 37
        versionCode = 1
        versionName = "1.0.0"

        testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"

        // Keys come from local.properties (git-ignored) so they never reach GitHub.
        buildConfigField("String", "SMARTCAR_CLIENT_ID", "\"$smartcarClientId\"")
        buildConfigField("String", "SMARTCAR_CLIENT_SECRET", "\"$smartcarClientSecret\"")
        buildConfigField("String", "SMARTCAR_APPLICATION_ID", "\"$smartcarApplicationId\"")
        manifestPlaceholders["smartcarScheme"] = "sc$smartcarApplicationId"
    }

    signingConfigs {
        if (keystoreProps.getProperty("storeFile") != null) {
            create("release") {
                storeFile = file(keystoreProps.getProperty("storeFile"))
                storePassword = keystoreProps.getProperty("storePassword")
                keyAlias = keystoreProps.getProperty("keyAlias")
                keyPassword = keystoreProps.getProperty("keyPassword")
            }
        }
    }

    buildTypes {
        release {
            // Signed with the upload key when keystore.properties exists (unsigned otherwise, e.g. on a fresh clone).
            signingConfigs.findByName("release")?.let { signingConfig = it }
            // Shrink and optimize the whole app. (Optimizing only androidx/kotlin via packageScope
            // made a Kotlin class unreachable and crashed the release build on start.)
            optimization {
                enable = true
            }
        }
    }
    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_11
        targetCompatibility = JavaVersion.VERSION_11
    }
    buildFeatures {
        compose = true
        buildConfig = true
    }
}

dependencies {
    implementation(platform(libs.androidx.compose.bom))
    implementation(libs.androidx.activity.compose)
    implementation(libs.androidx.compose.material3)
    implementation(libs.androidx.compose.material.icons.core)
    implementation(libs.androidx.compose.ui)
    implementation(libs.androidx.compose.ui.graphics)
    implementation(libs.androidx.compose.ui.tooling.preview)
    implementation(libs.androidx.core.ktx)
    implementation(libs.androidx.lifecycle.runtime.ktx)
    implementation(libs.androidx.lifecycle.viewmodel.compose)
    implementation(libs.androidx.lifecycle.runtime.compose)
    implementation(libs.androidx.room.runtime)
    ksp(libs.androidx.room.compiler)
    implementation(libs.androidx.work.runtime.ktx)
    testImplementation(libs.junit)
    androidTestImplementation(platform(libs.androidx.compose.bom))
    androidTestImplementation(libs.androidx.compose.ui.test.junit4)
    androidTestImplementation(libs.androidx.espresso.core)
    androidTestImplementation(libs.androidx.junit)
    debugImplementation(libs.androidx.compose.ui.test.manifest)
    debugImplementation(libs.androidx.compose.ui.tooling)
}