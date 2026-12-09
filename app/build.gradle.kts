import java.util.Properties

plugins {
    id("com.android.application")
    id("org.jetbrains.kotlin.android")
    id("org.jetbrains.kotlin.plugin.compose")
}

// Valores públicos (os mesmos que o site usa no navegador). Dá para trocar no local.properties.
val local = Properties().apply {
    val f = rootProject.file("local.properties")
    if (f.exists()) f.inputStream().use { load(it) }
}
fun cfg(nome: String, padrao: String) = (local.getProperty(nome) ?: padrao)

android {
    namespace = "es.minacionalidad.app"
    compileSdk = 35

    defaultConfig {
        applicationId = "es.minacionalidad.app"
        // Android 6.0: cobre os celulares antigos do nosso público
        minSdk = 23
        targetSdk = 35
        versionCode = 1
        versionName = "0.1.0"

        buildConfigField("String", "SUPABASE_URL", "\"${cfg("supabase.url", "https://qfnmjoxzxuojgqgqslxo.supabase.co")}\"")
        buildConfigField("String", "SUPABASE_KEY", "\"${cfg("supabase.key", "sb_publishable_8j69E1jDuDQkB2g4TdBj4A_JzDOvoA_")}\"")
        // ID do cliente "Web" do Google (o mesmo do site). O cliente Android só precisa existir no Google Cloud.
        buildConfigField("String", "GOOGLE_WEB_CLIENT_ID", "\"${cfg("google.webClientId", "539221300734-isrcou8nltbcnde17ph2keatp952q52r.apps.googleusercontent.com")}\"")
        buildConfigField("String", "SITE_URL", "\"https://minacionalidad.es\"")
    }

    buildTypes {
        release {
            isMinifyEnabled = true
            isShrinkResources = true
            proguardFiles(getDefaultProguardFile("proguard-android-optimize.txt"), "proguard-rules.pro")
        }
    }
    compileOptions {
        isCoreLibraryDesugaringEnabled = true
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }
    kotlinOptions { jvmTarget = "17" }
    buildFeatures {
        compose = true
        buildConfig = true
    }
    packaging { resources.excludes += "/META-INF/{AL2.0,LGPL2.1}" }
}

dependencies {
    val composeBom = platform("androidx.compose:compose-bom:2024.12.01")
    implementation(composeBom)
    implementation("androidx.compose.ui:ui")
    implementation("androidx.compose.foundation:foundation")
    implementation("androidx.compose.material3:material3")
    implementation("androidx.compose.ui:ui-tooling-preview")
    debugImplementation("androidx.compose.ui:ui-tooling")

    implementation("androidx.core:core-ktx:1.15.0")
    implementation("androidx.activity:activity-compose:1.9.3")
    implementation("androidx.lifecycle:lifecycle-viewmodel-compose:2.8.7")
    implementation("androidx.lifecycle:lifecycle-runtime-compose:2.8.7")
    implementation("org.jetbrains.kotlinx:kotlinx-coroutines-android:1.9.0")

    // Login com Google (Credential Manager)
    implementation("androidx.credentials:credentials:1.3.0")
    implementation("androidx.credentials:credentials-play-services-auth:1.3.0")
    implementation("com.google.android.libraries.identity.googleid:googleid:1.1.1")

    coreLibraryDesugaring("com.android.tools:desugar_jdk_libs:2.1.3")

    testImplementation("junit:junit:4.13.2")
    testImplementation("org.json:json:20240303")
}
