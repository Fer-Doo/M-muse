import java.util.Properties

plugins {
    id("com.android.application")
    id("org.jetbrains.kotlin.android")
    id("org.jetbrains.kotlin.plugin.compose")
}

val keystorePropertiesFile = rootProject.file("keystore.properties")
val keystoreProperties = Properties().apply {
    if (keystorePropertiesFile.exists()) {
        keystorePropertiesFile.inputStream().use(::load)
    }
}

android {
    namespace = "com.multimuse.ai"
    compileSdk = 34

    defaultConfig {
        applicationId = "com.multimuse.ai"
        minSdk = 26
        targetSdk = 34
        versionCode = 246
        versionName = "1.9.207"
    }

    signingConfigs {
        if (keystorePropertiesFile.exists()) {
            create("release") {
                storeFile = rootProject.file(keystoreProperties.getProperty("storeFile"))
                storePassword = keystoreProperties.getProperty("storePassword")
                keyAlias = keystoreProperties.getProperty("keyAlias")
                keyPassword = keystoreProperties.getProperty("keyPassword")
            }
        }
    }

    buildTypes {
        release {
            isMinifyEnabled = true
            isShrinkResources = true
            if (keystorePropertiesFile.exists()) {
                signingConfig = signingConfigs.getByName("release")
            }
            proguardFiles(
                getDefaultProguardFile("proguard-android-optimize.txt"),
                "proguard-rules.pro"
            )
        }
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }

    kotlinOptions {
        jvmTarget = "17"
    }

    // v1.9.155: flavor Pandora (@Paduka: "Package dengan nama
    // Pandora") — app terpisah com.pandora.multi, bisa install
    // berdampingan; flavor muse tetap com.multimuse.ai.
    flavorDimensions += "app"
    productFlavors {
        create("muse") {
            dimension = "app"
            applicationId = "com.multimuse.ai"
            resValue("string", "app_name", "Muse Multi")
        }
        create("mus") {
            dimension = "app"
            applicationId = "com.mus.multi"
            resValue("string", "app_name", "M US")
        }
        create("pandora") {
            dimension = "app"
            applicationId = "com.pandora.multi"
            resValue("string", "app_name", "Pandora")
        }
        // v1.9.203: flavor Velix dengan package sendiri supaya bisa
        // dipasang berdampingan dengan Muse Multi/Pandora/M US yang
        // sudah ada, tanpa bentrok package/signature.
        create("velix") {
            dimension = "app"
            applicationId = "com.ferdo.muse.velix"
            resValue("string", "app_name", "M-muse Velix")
        }
    }

    buildFeatures {
        compose = true
        buildConfig = true
    }
}

dependencies {
    implementation("androidx.core:core-ktx:1.13.1")
    implementation("androidx.lifecycle:lifecycle-runtime-ktx:2.8.7")
    implementation("androidx.activity:activity-compose:1.9.3")
    implementation("androidx.webkit:webkit:1.12.1")
    // v1.9.182: WebSocket Supabase Realtime (backend punya Bos).
    implementation("com.squareup.okhttp3:okhttp:4.12.0")

    implementation(platform("androidx.compose:compose-bom:2024.10.01"))
    implementation("androidx.compose.ui:ui")
    implementation("androidx.compose.ui:ui-graphics")
    implementation("androidx.compose.material3:material3")
    implementation("androidx.compose.material:material-icons-extended")
}
