plugins {
    alias(libs.plugins.android.application)
    alias(libs.plugins.kotlin.android)
    alias(libs.plugins.google.services)
}

android {
    namespace = "com.indxff.admin"
    compileSdk = 34

    defaultConfig {
        applicationId = project.property("adminAppId") as String
        minSdk = 24
        targetSdk = 34
        versionCode = (project.property("appVersionCode") as String).toInt()
        versionName = project.property("appVersionName") as String
        val adminEmail = (project.findProperty("ADMIN_LOGIN_EMAIL") as String?)?.trim().takeUnless { it.isNullOrEmpty() } ?: "admin@indxff.app"
        buildConfigField("String", "ADMIN_LOGIN_EMAIL", "\"$adminEmail\"")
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
}
