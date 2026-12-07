plugins {
    alias(libs.plugins.android.library)
    alias(libs.plugins.kotlin.android)
}

android {
    namespace = "com.indxff.core"
    compileSdk = 34

    defaultConfig {
        minSdk = 24
        consumerProguardFiles("consumer-rules.pro")
        val useCf = (project.findProperty("useCloudFunctions") as String?) ?: "true"
        buildConfigField("boolean", "USE_CLOUD_FUNCTIONS", useCf)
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
    api(platform(libs.compose.bom))
    api(libs.compose.ui)
    api(libs.compose.ui.tooling.preview)
    api(libs.compose.material3)
    api(libs.compose.material.icons)
    api(libs.androidx.core.ktx)
    api(libs.androidx.activity.compose)
    api(libs.androidx.navigation.compose)
    api(libs.androidx.lifecycle.runtime)
    api(libs.androidx.lifecycle.viewmodel.compose)
    api(libs.androidx.lifecycle.runtime.compose)
    api(libs.kotlinx.coroutines.android)
    api(libs.kotlinx.coroutines.play)

    api(platform(libs.firebase.bom))
    api(libs.firebase.auth)
    api(libs.firebase.database)
    api(libs.firebase.storage)
    api(libs.firebase.messaging)
    api(libs.firebase.functions)

    api(libs.coil.compose)
    api(libs.media3.exoplayer)
    api(libs.media3.ui)

    debugApi(libs.compose.ui.tooling)
}
