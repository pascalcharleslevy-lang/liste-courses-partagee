plugins {
    alias(libs.plugins.android.application)
    alias(libs.plugins.kotlin.android)
    alias(libs.plugins.kotlin.compose)
}

android {
    namespace = "fr.pascal.listecourses"
    compileSdk = 35

    defaultConfig {
        applicationId = "fr.pascal.listecourses"
        minSdk = 26
        targetSdk = 35
        // Les versions publiées passent -PversionName=1.2.3 -PversionCode=10203 (voir .github/workflows/release.yml)
        versionCode = (project.findProperty("versionCode") as String?)?.toInt() ?: 3
        versionName = (project.findProperty("versionName") as String?) ?: "0.3.0"
        buildConfigField("String", "REPO", "\"pascalcharleslevy-lang/liste-courses-partagee\"")
        // Téléphones 64 bits seulement (choix de Pascal, 2026-12-10) : les moteurs WebRTC et ML Kit
        // ne sont plus embarqués pour les ordinateurs (x86, x86_64) ni pour les vieux téléphones 32 bits.
        ndk { abiFilters += "arm64-v8a" }
    }

    signingConfigs {
        // Clé de test commune (pas secrète) : permet d'installer chaque nouvelle version par-dessus l'ancienne.
        getByName("debug") {
            storeFile = file("debug.keystore")
            storePassword = "android"
            keyAlias = "androiddebugkey"
            keyPassword = "android"
        }
        // Clé des versions publiées : jamais dans le dépôt, fournie par les secrets GitHub
        // KEYSTORE_B64 et KEYSTORE_PASSWORD (voir README, « Publier une version »).
        create("release") {
            storeFile = file(System.getenv("KEYSTORE_FILE") ?: "release.jks")
            storePassword = System.getenv("KEYSTORE_PASSWORD")
            keyAlias = "uncaddie"
            keyPassword = System.getenv("KEYSTORE_PASSWORD")
        }
    }

    buildTypes {
        debug {
            versionNameSuffix = "-dev"
        }
        release {
            signingConfig = signingConfigs.getByName("release")
            isMinifyEnabled = false
            proguardFiles(getDefaultProguardFile("proguard-android-optimize.txt"), "proguard-rules.pro")
        }
    }
    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }
    kotlinOptions {
        jvmTarget = "17"
    }
    buildFeatures {
        compose = true
        buildConfig = true
    }
}

dependencies {
    // Cœur commun Android + iPhone (listes, fusion, synchro) : voir le module shared
    implementation(project(":shared"))
    implementation(libs.androidx.core.ktx)
    implementation(libs.androidx.lifecycle.runtime.ktx)
    implementation(libs.androidx.activity.compose)
    // version récente imposée : les bibliothèques Google en tirent une ancienne (demandes d'autorisation)
    implementation(libs.androidx.fragment)
    implementation(platform(libs.androidx.compose.bom))
    implementation(libs.androidx.compose.ui)
    implementation(libs.androidx.compose.material3)
    implementation(libs.androidx.compose.material.icons)

    implementation(libs.kotlinx.coroutines.android)
    // Synchro directe entre téléphones proches (gratuit, sans serveur)
    implementation(libs.play.services.nearby)
    // Synchro à distance : WebRTC direct + rendez-vous par relais Nostr publics (gratuit)
    implementation(libs.webrtc)
    implementation(libs.okhttp)
    // Scan du code-barres dans l'appli : caméra (CameraX) + lecture du code par ZXing (libre, sans Google)
    implementation(libs.camera.camera2)
    implementation(libs.camera.lifecycle)
    implementation(libs.camera.view)
    implementation(libs.zxing.core)
    // Lecture du texte des cartes importées (numéro, enseigne) : modèle intégré à l'appli, tout se fait sur le téléphone
    implementation(libs.mlkit.text)

    debugImplementation(libs.androidx.compose.ui.tooling)
    testImplementation(libs.junit)
}
