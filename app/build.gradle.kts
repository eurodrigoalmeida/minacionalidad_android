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

// Chave de upload da Play: fica só no Mac (keystore.properties + arquivo .jks, fora do git).
val assinatura = Properties().apply {
    val f = rootProject.file("keystore.properties")
    if (f.exists()) f.inputStream().use { load(it) }
}

android {
    namespace = "es.minacionalidad.app"
    compileSdk = 36

    defaultConfig {
        applicationId = "es.minacionalidad.app"
        // Android 6.0: cobre os celulares antigos do nosso público
        minSdk = 23
        // A Play exige API 36 para apps novos desde 31/08/2026
        targetSdk = 36
        versionCode = 1
        versionName = "1.0.0"

        buildConfigField("String", "SUPABASE_URL", "\"${cfg("supabase.url", "https://qfnmjoxzxuojgqgqslxo.supabase.co")}\"")
        buildConfigField("String", "SUPABASE_KEY", "\"${cfg("supabase.key", "sb_publishable_8j69E1jDuDQkB2g4TdBj4A_JzDOvoA_")}\"")
        // ID do cliente "Web" do Google (o mesmo do site). O cliente Android só precisa existir no Google Cloud.
        buildConfigField("String", "GOOGLE_WEB_CLIENT_ID", "\"${cfg("google.webClientId", "539221300734-isrcou8nltbcnde17ph2keatp952q52r.apps.googleusercontent.com")}\"")
        buildConfigField("String", "SITE_URL", "\"https://minacionalidad.es\"")
        // Firebase (só entrega as notificações). Valores públicos do app registrado no Firebase;
        // vazio = notificações desligadas no app. Dá para trocar no local.properties.
        // Valores públicos do app no Firebase (os mesmos do google-services.json; não são segredo)
        buildConfigField("String", "FCM_APP_ID", "\"${cfg("fcm.appId", "1:539221300734:android:ea7b6ad85f48f66fce5caf")}\"")
        buildConfigField("String", "FCM_API_KEY", "\"${cfg("fcm.apiKey", "AIzaSyDPCrS_WtYX2RjREBxAqTxNVht51wSykks")}\"")
        buildConfigField("String", "FCM_PROJECT_ID", "\"${cfg("fcm.projectId", "mi-nacionalidad")}\"")
        buildConfigField("String", "FCM_SENDER_ID", "\"${cfg("fcm.senderId", "539221300734")}\"")
    }

    signingConfigs {
        if (assinatura.getProperty("storeFile") != null) create("upload") {
            storeFile = file(assinatura.getProperty("storeFile"))
            storePassword = assinatura.getProperty("storePassword")
            keyAlias = assinatura.getProperty("keyAlias")
            keyPassword = assinatura.getProperty("keyPassword")
        }
    }

    buildTypes {
        release {
            signingConfigs.findByName("upload")?.let { signingConfig = it }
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

    // Notificações (Firebase Cloud Messaging, sem o plugin google-services: o app inicia o Firebase sozinho)
    implementation(platform("com.google.firebase:firebase-bom:33.7.0"))
    implementation("com.google.firebase:firebase-messaging")

    coreLibraryDesugaring("com.android.tools:desugar_jdk_libs:2.1.3")

    testImplementation("junit:junit:4.13.2")
    testImplementation("org.json:json:20240303")
}
