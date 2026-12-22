import java.util.Properties

plugins {
    alias(libs.plugins.android.application)
    alias(libs.plugins.kotlin.compose)
}

/**
 * Lee una clave de Supabase desde local.properties (archivo NO versionado)
 * o, si no está, desde una variable de entorno con el mismo nombre.
 */
fun supabaseSetting(name: String): String {
    val localText = providers.fileContents(
        rootProject.layout.projectDirectory.file("local.properties")
    ).asText.orNull
    val fromLocal = localText
        ?.let { text -> Properties().apply { load(text.reader()) }.getProperty(name) }
        ?.trim()
        .orEmpty()
    if (fromLocal.isNotEmpty()) return fromLocal
    return providers.environmentVariable(name).orNull?.trim().orEmpty()
}

fun String.asBuildConfigString(): String =
    "\"" + replace("\\", "\\\\").replace("\"", "\\\"") + "\""

// Firma de producción: se lee de keystore.properties (archivo local, no
// versionado). Si no existe, la release se firma con la clave de debug solo
// para pruebas locales.
val keystoreText = providers.fileContents(
    rootProject.layout.projectDirectory.file("keystore.properties")
).asText.orNull
val keystoreProperties = Properties().apply {
    if (!keystoreText.isNullOrBlank()) load(keystoreText.reader())
}
val hasReleaseKeystore = keystoreProperties.getProperty("RELEASE_STORE_FILE") != null

android {
    namespace = "com.chuica.catalogo"
    compileSdk {
        version = release(37)
    }

    defaultConfig {
        applicationId = "com.chuica.catalogo"
        minSdk = 26
        targetSdk = 37
        versionCode = 6
        versionName = "1.3"

        testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"

        // Credenciales de Supabase. Se definen en local.properties:
        //   SUPABASE_URL=https://tu-proyecto.supabase.co
        //   SUPABASE_ANON_KEY=eyJ...
        buildConfigField("String", "SUPABASE_URL", supabaseSetting("SUPABASE_URL").asBuildConfigString())
        buildConfigField("String", "SUPABASE_ANON_KEY", supabaseSetting("SUPABASE_ANON_KEY").asBuildConfigString())
    }

    signingConfigs {
        if (hasReleaseKeystore) {
            create("release") {
                storeFile = rootProject.file(keystoreProperties.getProperty("RELEASE_STORE_FILE"))
                storePassword = keystoreProperties.getProperty("RELEASE_STORE_PASSWORD")
                keyAlias = keystoreProperties.getProperty("RELEASE_KEY_ALIAS")
                keyPassword = keystoreProperties.getProperty("RELEASE_KEY_PASSWORD")
            }
        }
    }

    buildTypes {
        release {
            // R8 + eliminacion de recursos no usados: imprescindible para que
            // Compose vaya fluido en tablets modestas como la Lenovo Tab M9.
            optimization {
                enable = true
            }
            // Firma de produccion (keystore propio). Si falta keystore.properties
            // se usa la clave de debug solo como respaldo para pruebas locales.
            signingConfig = if (hasReleaseKeystore) {
                signingConfigs.getByName("release")
            } else {
                signingConfigs.getByName("debug")
            }
            // Genera native-debug-symbols.zip para subirlo a Play Console y que
            // los fallos/ANR dentro de librerias nativas (p. ej. AndroidX) se
            // vean con nombres legibles en los informes.
            ndk {
                debugSymbolLevel = "SYMBOL_TABLE"
            }
        }
    }
    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_11
        targetCompatibility = JavaVersion.VERSION_11
    }
    buildFeatures {
        compose = true
        buildConfig = true
    }
}

dependencies {
    implementation(platform(libs.androidx.compose.bom))
    implementation(libs.androidx.activity.compose)
    implementation(libs.androidx.compose.material3)
    implementation(libs.androidx.compose.ui)
    implementation(libs.androidx.compose.ui.graphics)
    implementation(libs.androidx.compose.ui.tooling.preview)
    implementation(libs.androidx.core.ktx)
    implementation(libs.androidx.lifecycle.runtime.ktx)
    implementation(libs.androidx.lifecycle.runtime.compose)
    implementation(libs.androidx.lifecycle.viewmodel.compose)
    implementation(libs.androidx.profileinstaller)
    implementation(libs.androidx.paging.runtime)
    implementation(libs.androidx.paging.compose)
    implementation(libs.coil.compose)
    implementation(libs.okhttp)
    testImplementation(libs.junit)
    androidTestImplementation(platform(libs.androidx.compose.bom))
    androidTestImplementation(libs.androidx.compose.ui.test.junit4)
    androidTestImplementation(libs.androidx.espresso.core)
    androidTestImplementation(libs.androidx.junit)
    debugImplementation(libs.androidx.compose.ui.test.manifest)
    debugImplementation(libs.androidx.compose.ui.tooling)
}
