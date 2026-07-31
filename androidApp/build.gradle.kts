import java.util.Properties

plugins {
    alias(libs.plugins.androidApplication)
    alias(libs.plugins.composeMultiplatform)
    alias(libs.plugins.composeCompiler)
}

// Dev-only: Ravelry personal-key credentials read from the gitignored local.properties, never
// committed. Proof-of-life wiring only — see docs/ravelry-api.md for the real (in-app settings
// screen) plan.
val localProperties = Properties().apply {
    val file = rootProject.file("local.properties")
    if (file.exists()) file.inputStream().use { load(it) }
}

android {
    namespace = "com.aparna.knitrowcounter"
    compileSdk = 37

    defaultConfig {
        applicationId = "com.aparna.knitrowcounter"
        minSdk = 26
        targetSdk = 36
        versionCode = 1
        versionName = "0.1"

        buildConfigField(
            "String",
            "RAVELRY_USERNAME",
            "\"${localProperties.getProperty("ravelry.personal.username", "")}\"",
        )
        buildConfigField(
            "String",
            "RAVELRY_PASSWORD",
            "\"${localProperties.getProperty("ravelry.personal.password", "")}\"",
        )
    }

    buildFeatures {
        buildConfig = true
    }

    buildTypes {
        release {
            isMinifyEnabled = false
        }
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }
}

dependencies {
    implementation(project(":composeApp"))
    implementation(libs.androidx.core.ktx)
    implementation(libs.androidx.activity.compose)
    debugImplementation("org.jetbrains.compose.ui:ui-tooling:${libs.versions.composeMultiplatform.get()}")
}
