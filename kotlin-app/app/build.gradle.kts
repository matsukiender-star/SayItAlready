plugins {
    id("com.android.application")
    id("org.jetbrains.kotlin.android")
    id("org.jetbrains.kotlin.plugin.compose")
    id("io.github.takahirom.roborazzi")
}
android {
    namespace = "com.matsukiender.diloya"
    compileSdk = 35
    defaultConfig {
        applicationId = "com.matsukiender.diloya"
        minSdk = 24
        targetSdk = 35
        versionCode = 333
        versionName = "3.3.0-rc4"
    }
    // Llave privada de Dilo Ya (plan 3.2, punto 8). Solo existe en los secrets de
    // GitHub y en el respaldo de Matsuki; aquí solo se leen variables de entorno.
    val keystore = System.getenv("DILOYA_KEYSTORE")?.let { file(it) }?.takeIf { it.exists() }
    signingConfigs {
        if (keystore != null) create("diloya") {
            storeFile = keystore
            storePassword = System.getenv("DILOYA_KEYSTORE_PASSWORD")
            keyAlias = System.getenv("DILOYA_KEY_ALIAS")
            keyPassword = System.getenv("DILOYA_KEY_PASSWORD")
        }
    }
    buildTypes {
        // Artefactos privados de CI: firma de prueba del runner, conviven con todo.
        debug { applicationIdSuffix = ".debug"; versionNameSuffix = "-debug" }
        release {
            isMinifyEnabled = false
            signingConfig = signingConfigs.findByName("diloya")
        }
        // Versiones de prueba publicadas de la 3.0.0: misma llave privada que la
        // final, así se actualizan desde la app, y otro paquete para convivir con la 2.0.0.
        create("beta") {
            initWith(getByName("release"))
            applicationIdSuffix = ".beta"
            matchingFallbacks += "release"
        }
    }
    sourceSets { getByName("main") { assets.srcDir("../../packs") } }
    buildFeatures { compose = true }
    compileOptions { sourceCompatibility = JavaVersion.VERSION_17; targetCompatibility = JavaVersion.VERSION_17 }
    kotlinOptions { jvmTarget = "17" }
    // Capturas de pantalla en la JVM (Robolectric) para comparar con la 2.0.0.
    testOptions {
        unitTests {
            isIncludeAndroidResources = true
            all { it.testLogging { exceptionFormat = org.gradle.api.tasks.testing.logging.TestExceptionFormat.FULL } }
        }
    }
    packaging { resources.excludes += "/META-INF/{AL2.0,LGPL2.1}" }
}
dependencies {
    val composeBom = platform("androidx.compose:compose-bom:2024.12.01")
    implementation(composeBom)
    implementation("androidx.activity:activity-compose:1.9.3")
    implementation("androidx.compose.ui:ui")
    implementation("androidx.compose.material3:material3")
    implementation("androidx.compose.foundation:foundation")
    implementation("androidx.core:core-ktx:1.13.1")
    implementation("org.jetbrains.kotlinx:kotlinx-coroutines-android:1.9.0")
    // Código QR para compartir mazos: generarlo y leerlo (va dentro del APK, sin internet).
    implementation("com.google.zxing:core:3.5.3")
    // Cámara para escanear el QR dentro de la app (plan 3.1). Solo CameraX, sin
    // Google Play Services ni nada que se descargue después: el QR lo lee ZXing.
    val camerax = "1.4.1"
    implementation("androidx.camera:camera-camera2:$camerax")
    implementation("androidx.camera:camera-lifecycle:$camerax")
    implementation("androidx.camera:camera-view:$camerax")
    testImplementation("junit:junit:4.13.2")
}
// org.json solo para pruebas JVM; en Android viene con el sistema.
dependencies { testImplementation("org.json:json:20240303") }
// Solo para pruebas: no entran en el APK.
dependencies {
    testImplementation("org.robolectric:robolectric:4.14.1")
    testImplementation("io.github.takahirom.roborazzi:roborazzi:1.32.2")
    testImplementation("io.github.takahirom.roborazzi:roborazzi-compose:1.32.2")
    // Pruebas de toques en pantalla (mantener presionado, botones) con Robolectric.
    testImplementation(platform("androidx.compose:compose-bom:2024.12.01"))
    testImplementation("androidx.compose.ui:ui-test-junit4")
    debugImplementation("androidx.compose.ui:ui-test-manifest")
}
