plugins {
    // Utilisation des alias du catalogue de versions
    id("com.android.application")
    id("org.jetbrains.kotlin.android")
    alias(libs.plugins.compose.compiler)
}

android {
    namespace = "com.quvntvn.trackmycar"
    compileSdk = 34 // Utilisation d'une version stable et courante

    defaultConfig {
        applicationId = "com.quvntvn.trackmycar"
        minSdk = 26
        targetSdk = 34 // La cible doit correspondre au compileSdk
        versionCode = 1
        versionName = "1.0"

        testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"
        vectorDrawables {
            useSupportLibrary = true
        }
    }

    buildTypes {
        release {
            isMinifyEnabled = false
            proguardFiles(
                getDefaultProguardFile("proguard-android-optimize.txt"),
                "proguard-rules.pro"
            )
        }
    }
    compileOptions {
        // La version 1.8 est un standard très compatible, mais 17 est plus moderne.
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }
    kotlinOptions {
        jvmTarget = "17"
    }
    // Activation de Jetpack Compose
    buildFeatures {
        compose = true
    }
    // Configuration du compilateur Compose
    composeOptions {
        kotlinCompilerExtensionVersion = "1.5.3" // Version compatible avec les bibliothèques récentes
    }
    packaging {
        resources {
            excludes += "/META-INF/{AL2.0,LGPL2.1}"
        }
    }
}

dependencies {

    // --- Dépendances de base ---
    implementation("androidx.core:core-ktx:1.13.1")
    implementation("androidx.lifecycle:lifecycle-runtime-ktx:2.8.1")
    implementation("androidx.activity:activity-compose:1.9.0")

    // --- Jetpack Compose (pour l'interface utilisateur) ---
    // Bill of Materials (BoM) pour gérer les versions de Compose de manière cohérente
    implementation(platform("androidx.compose:compose-bom:2024.05.00"))
    implementation("androidx.compose.ui:ui")
    implementation("androidx.compose.ui:ui-graphics")
    implementation("androidx.compose.ui:ui-tooling-preview")
    implementation("androidx.compose.material3:material3")

    // --- Navigation Compose ---
    implementation("androidx.navigation:navigation-compose:2.7.7")

    // --- Services de localisation Google Play ---
    implementation("com.google.android.gms:play-services-location:21.2.0")

    // --- Gson pour la sauvegarde des données (sérialisation JSON) ---
    implementation("com.google.code.gson:gson:2.10.1")

    // --- Dépendances de test ---
    testImplementation("junit:junit:4.13.2")
    androidTestImplementation("androidx.test.ext:junit:1.1.5")
    androidTestImplementation("androidx.test.espresso:espresso-core:3.5.1")

    // --- Dépendances de test pour Compose ---
    androidTestImplementation(platform("androidx.compose:compose-bom:2024.05.00"))
    androidTestImplementation("androidx.compose.ui:ui-test-junit4")
    debugImplementation("androidx.compose.ui:ui-tooling")
    debugImplementation("androidx.compose.ui:ui-test-manifest")
}