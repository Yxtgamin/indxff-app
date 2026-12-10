import java.util.Properties

plugins {
    alias(libs.plugins.android.application)
    alias(libs.plugins.kotlin.android)
    alias(libs.plugins.google.services)
}

val localProps = Properties().apply {
    val file = rootProject.file("local.properties")
    if (file.exists()) {
        file.inputStream().use { load(it) }
    }
}

fun configProp(name: String): String =
    System.getenv(name)?.takeIf { it.isNotBlank() }
        ?: localProps.getProperty(name)?.takeIf { it.isNotBlank() }
        ?: (project.findProperty(name) as String?)?.takeIf { it.isNotBlank() }
        ?: ""

android {
    namespace = "com.indxff.user"
    compileSdk = 35

    defaultConfig {
        applicationId = project.property("userAppId") as String
        minSdk = 24
        targetSdk = 35
        versionCode = (project.property("appVersionCode") as String).toInt()
        versionName = project.property("appVersionName") as String

        // Release builds resolve production AdMob IDs from local.properties or CI environment variables.
        // Debug builds override these explicitly with Google's official sample test AdMob IDs.
        val releaseAdMobId = configProp("ADMOB_APP_ID")
        val releaseHighUnit = configProp("ADMOB_REWARDED_HIGH_ID")
        val releaseLowUnit = configProp("ADMOB_REWARDED_INTERSTITIAL_LOW_ID")
        manifestPlaceholders["admobAppId"] = releaseAdMobId.ifBlank { "ca-app-pub-3940256099942544~3347511713" }
        buildConfigField("String", "ADMOB_REWARDED_HIGH_ID", "\"${releaseHighUnit.ifBlank { "ca-app-pub-3940256099942544/5224354917" }}\"")
        buildConfigField("String", "ADMOB_REWARDED_INTERSTITIAL_LOW_ID", "\"${releaseLowUnit.ifBlank { "ca-app-pub-3940256099942544/5354046379" }}\"")
    }

    val testPubPrefix = "ca-app-pub-3940256099942544"
    gradle.taskGraph.whenReady {
        val buildingUserRelease = allTasks.any {
            it.project == project && (it.name == "assembleRelease" || it.name == "bundleRelease")
        }
        if (buildingUserRelease) {
            val appId = configProp("ADMOB_APP_ID")
            val highId = configProp("ADMOB_REWARDED_HIGH_ID")
            val lowId = configProp("ADMOB_REWARDED_INTERSTITIAL_LOW_ID")
            require(appId.isNotBlank() && !appId.startsWith(testPubPrefix)) {
                "Production ADMOB_APP_ID is required for release builds (cannot use Google test IDs)."
            }
            require(highId.isNotBlank() && !highId.startsWith(testPubPrefix)) {
                "Production ADMOB_REWARDED_HIGH_ID is required for release builds."
            }
            require(lowId.isNotBlank() && !lowId.startsWith(testPubPrefix)) {
                "Production ADMOB_REWARDED_INTERSTITIAL_LOW_ID is required for release builds."
            }
        }
    }

    signingConfigs {
        create("release") {
            val keystorePath = configProp("ANDROID_KEYSTORE_PATH")
            if (keystorePath.isNotBlank() && file(keystorePath).exists()) {
                storeFile = file(keystorePath)
                storePassword = configProp("ANDROID_KEYSTORE_PASSWORD")
                keyAlias = configProp("ANDROID_KEY_ALIAS")
                keyPassword = configProp("ANDROID_KEY_PASSWORD")
            }
        }
    }

    buildTypes {
        debug {
            manifestPlaceholders["admobAppId"] = "ca-app-pub-3940256099942544~3347511713"
            buildConfigField("String", "ADMOB_REWARDED_HIGH_ID", "\"ca-app-pub-3940256099942544/5224354917\"")
            buildConfigField("String", "ADMOB_REWARDED_INTERSTITIAL_LOW_ID", "\"ca-app-pub-3940256099942544/5354046379\"")
        }
        release {
            val relConfig = signingConfigs.getByName("release")
            if (relConfig.storeFile != null) {
                signingConfig = relConfig
            }
            isMinifyEnabled = true
            isShrinkResources = true
            proguardFiles(
                getDefaultProguardFile("proguard-android-optimize.txt"),
                "proguard-rules.pro",
            )
        }
    }

    buildFeatures {
        compose = true
        buildConfig = true
    }

    composeOptions {
        kotlinCompilerExtensionVersion = libs.versions.composeCompiler.get()
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }

    kotlinOptions {
        jvmTarget = "17"
    }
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
}
