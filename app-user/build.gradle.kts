import java.util.Properties

plugins {
    alias(libs.plugins.android.application)
    alias(libs.plugins.kotlin.android)
    alias(libs.plugins.google.services)
}

val localProps = Properties().apply {
    val f = rootProject.file("local.properties")
    if (f.exists()) f.inputStream().use { load(it) }
}
fun prop(name: String): String =
    System.getenv(name)?.takeIf { it.isNotBlank() } ?: localProps.getProperty(name) ?: (project.findProperty(name) as String?) ?: ""

android {
    namespace = "com.indxff.user"
    compileSdk = 34

    defaultConfig {
        applicationId = project.property("userAppId") as String
        minSdk = 24
        targetSdk = 34
        versionCode = (project.property("appVersionCode") as String).toInt()
        versionName = project.property("appVersionName") as String

        // AdMob App ID must be inside the APK. Default = Google's sample id (test ads only).
        // Put your real one in local.properties (ADMOB_APP_ID=...) or, for cloud builds, in the GitHub variable ADMOB_APP_ID.
        // Ad UNIT ids are NOT here: the admin app sets them (config/admob), test mode is on by default.
        manifestPlaceholders["admobAppId"] = prop("ADMOB_APP_ID").ifBlank { "ca-app-pub-3940256099942544~3347511713" }
    }

    buildTypes {
        release {
            isMinifyEnabled = true
            isShrinkResources = true
            proguardFiles(getDefaultProguardFile("proguard-android-optimize.txt"), "proguard-rules.pro")
        }
    }
    buildFeatures {
        compose = true
        buildConfig = true
    }
    composeOptions { kotlinCompilerExtensionVersion = libs.versions.composeCompiler.get() }
    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }
    kotlinOptions { jvmTarget = "17" }
}

dependencies {
    implementation(project(":core"))
    implementation(libs.androidx.core.splashscreen)
    implementation(libs.play.services.ads)
    implementation(libs.ump)
    implementation(libs.androidx.credentials)
    implementation(libs.androidx.credentials.play)
    implementation(libs.googleid)
    implementation(libs.play.services.auth)
    implementation(libs.mlkit.text)
}
