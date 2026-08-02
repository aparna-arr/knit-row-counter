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
    }

    buildFeatures {
        buildConfig = true
    }

    buildTypes {
        // Dev-only proof-of-life credentials (see comment above) are wired into debug builds
        // only - baking them unconditionally into defaultConfig would land the plaintext
        // personal-key username/password in a release APK's BuildConfig class (trivially
        // recovered with apktool/jadx, no root needed) if local.properties still had real values
        // set at release-build time. Found in a 2026-08-02 security re-review; release always
        // gets empty strings regardless of local.properties.
        debug {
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
        release {
            isMinifyEnabled = false
            buildConfigField("String", "RAVELRY_USERNAME", "\"\"")
            buildConfigField("String", "RAVELRY_PASSWORD", "\"\"")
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
