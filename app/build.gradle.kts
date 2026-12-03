import java.util.Properties

plugins {
    alias(libs.plugins.android.application)
    alias(libs.plugins.kotlin.compose)
    alias(libs.plugins.ksp)
}

// Firma de la versión de tienda. Las claves viven en keystore.properties (fuera de git):
//   storeFile=C:/ruta/fileshifter-upload.jks
//   storePassword=...
//   keyAlias=upload
//   keyPassword=...
val firma = Properties().apply {
    val archivo = rootProject.file("keystore.properties")
    if (archivo.exists()) archivo.inputStream().use { load(it) }
}

android {
    namespace = "com.example.fileshifter"
    compileSdk {
        version = release(37) { minorApiLevel = 1 }
    }

    defaultConfig {
        applicationId = "com.carlos.fileshifter"
        minSdk = 26
        targetSdk = 36
        // Versionado: versionCode sube en 1 con cada versión publicada;
        // versionName usa el formato AA.M.m de la política del curso (ver CHANGELOG.md).
        versionCode = 10
        versionName = "26.2.1"

        testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"
    }

    signingConfigs {
        if (firma.getProperty("storeFile") != null) {
            create("tienda") {
                storeFile = file(firma.getProperty("storeFile"))
                storePassword = firma.getProperty("storePassword")
                keyAlias = firma.getProperty("keyAlias")
                keyPassword = firma.getProperty("keyPassword")
            }
        }
    }

    buildTypes {
        release {
            // R8: quita código sin usar y reduce el tamaño del APK/AAB.
            isMinifyEnabled = true
            isShrinkResources = true
            signingConfigs.findByName("tienda")?.let { signingConfig = it }
        }
        debug {
            versionNameSuffix = "-debug"
        }
    }
    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }
    buildFeatures {
        compose = true
        buildConfig = true
    }
    packaging {
        resources {
            excludes += setOf(
                "META-INF/{AL2.0,LGPL2.1}",
                "META-INF/versions/9/OSGI-INF/MANIFEST.MF",
                "META-INF/DEPENDENCIES",
                // Tablas de criptografía post-cuántica de BouncyCastle (~8 MB): PDFBox no las usa.
                "org/bouncycastle/pqc/**"
            )
        }
    }
    lint {
        // Avisos de versiones nuevas: se revisan a mano en cada versión.
        disable += setOf("GradleDependency", "NewerVersionAvailable", "AndroidGradlePluginVersion")
    }
}

kotlin {
    jvmToolchain(17)
}

dependencies {
    implementation(platform(libs.androidx.compose.bom))
    implementation(libs.androidx.activity.compose)
    implementation(libs.androidx.compose.material3)
    implementation(libs.androidx.compose.material.icons)
    implementation(libs.androidx.compose.ui)
    implementation(libs.androidx.compose.ui.graphics)
    implementation(libs.androidx.compose.ui.tooling.preview)
    implementation(libs.androidx.core.ktx)
    implementation(libs.androidx.lifecycle.runtime.ktx)
    implementation(libs.androidx.navigation.compose)
    implementation(libs.androidx.lifecycle.runtime.compose)
    implementation(libs.androidx.lifecycle.viewmodel.compose)
    implementation(libs.androidx.room.runtime)
    implementation(libs.androidx.room.ktx)
    ksp(libs.androidx.room.compiler)
    implementation(libs.androidx.datastore.preferences)
    implementation(libs.zxing.core)
    implementation(libs.androidx.camera.camera2)
    implementation(libs.androidx.camera.lifecycle)
    implementation(libs.androidx.camera.view)
    implementation(libs.google.mlkit.barcode.scanning)
    implementation(libs.google.mlkit.text.recognition)
    implementation(libs.tomroush.pdfbox.android)
    implementation(libs.retrofit)
    implementation(libs.retrofit.gson)
    implementation(libs.androidx.exifinterface)
    // Instala los perfiles de arranque que traen Compose y AndroidX (arranque más rápido).
    implementation(libs.androidx.profileinstaller)
    // Desenfoque de fondo para las superficies de vidrio (Android 12+; respaldo translúcido antes).
    implementation(libs.haze)
    // Pantalla de carga oficial (Android 12+ y respaldo en 8-11).
    implementation(libs.androidx.splashscreen)
    // Actualizaciones dentro de la app a través de Google Play (permitido por sus políticas).
    implementation(libs.play.app.update)
    testImplementation(libs.junit)
    androidTestImplementation(platform(libs.androidx.compose.bom))
    androidTestImplementation(libs.androidx.compose.ui.test.junit4)
    androidTestImplementation(libs.androidx.compose.ui.test.accesibilidad)
    androidTestImplementation(libs.androidx.espresso.core)
    androidTestImplementation(libs.androidx.junit)
    debugImplementation(libs.androidx.compose.ui.test.manifest)
    debugImplementation(libs.androidx.compose.ui.tooling)
}
