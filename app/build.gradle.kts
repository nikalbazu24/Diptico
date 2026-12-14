import java.security.MessageDigest

plugins {
    id("com.android.application")
    id("org.jetbrains.kotlin.android")
    id("org.jetbrains.kotlin.plugin.compose")
}

val numero = System.getenv("GITHUB_RUN_NUMBER")?.toIntOrNull() ?: 1
val rutaFirma = System.getenv("DIPTICO_KEYSTORE")
val versionBase = if (rutaFirma.isNullOrBlank()) "1.0" else "1.1"
val nombrePublicacion = System.getenv("DIPTICO_VERSION_NAME")?.trim().orEmpty()
require(nombrePublicacion.isEmpty() || Regex("""[0-9]+[.][0-9]+([.][0-9]+)?(-[a-z]+[.][0-9]+)?""").matches(nombrePublicacion)) {
    "DIPTICO_VERSION_NAME no tiene un formato válido."
}
// Receptor de reportes de Nicolás (Apps Script, solo escribe en su carpeta privada de Drive).
// Una variable DIPTICO_REPORTES_URL en GitHub, si existe, lo reemplaza.
val reportesUrl = providers.environmentVariable("DIPTICO_REPORTES_URL").orNull.orEmpty().trim()
    .ifEmpty { "https://script.google.com/macros/s/AKfycbwGhiuCtOLOTclmEU8f3hukrAMOtHAFw4Y2MJnOdu5bKXPfEGegImctiuI-qpPhCCE/exec" }
// App de Discord de Díptico (Application ID del portal de Discord, con «Public Client» activado).
// Por defecto, la app «Díptico» de Nicolás. Si la variable está, manda ella.
val discordApp = providers.environmentVariable("DIPTICO_DISCORD_APP").orNull.orEmpty().trim()
    .ifEmpty { "1569677228269117580" }
require(discordApp.isEmpty() || Regex("""[0-9]{15,22}""").matches(discordApp)) { "DIPTICO_DISCORD_APP debe ser el Application ID (solo números)." }
// Kit oficial de Discord (Social SDK): su licencia no deja subirlo al repositorio público, así que GitHub Actions
// lo descifra en app/discord/ antes de compilar. Sin el kit, Díptico compila igual (sin amigos ni «Jugando a…»).
val kitDiscord = file("discord/discord_partner_sdk.aar")
val conKitDiscord = kitDiscord.exists()
val carpetaKitDiscord = layout.buildDirectory.dir("kit-discord").get().asFile
if (conKitDiscord) copy { from(zipTree(kitDiscord)) { include("prefab/**") }; into(carpetaKitDiscord) }
// Motor de la IA local (2.2): la librería nativa de MediaPipe (12,8 MB) no va en el APK. Va un «puente» vacío con su
// nombre (src/main/ia-puente) y el motor de verdad se baja desde recursos/motor-ia junto con el modelo (MotorIA.kt).
// La huella SHA-256 queda en BuildConfig para comprobar lo que se baja.
val versionMediapipe = "0.10.27"
val motorIA = rootProject.file("recursos/motor-ia/libllm_inference_engine_jni-$versionMediapipe.so")
require(motorIA.isFile) { "Falta recursos/motor-ia/${motorIA.name}: el motor de la IA local debe ser de la misma versión que tasks-genai." }
val motorIASha = MessageDigest.getInstance("SHA-256").digest(motorIA.readBytes()).joinToString("") { "%02x".format(it) }
val puenteIA = file("src/main/ia-puente/libllm_inference_engine_jni.so")
// Díptico ORIGAMI (rama experimental/origami): la nueva generación visual como OTRA app, que se instala al lado de la
// oficial sin reemplazarla (otro identificador y otro nombre). Se activa con -Porigami=true o DIPTICO_ORIGAMI=true.
val origami = providers.gradleProperty("origami").orNull == "true" || providers.environmentVariable("DIPTICO_ORIGAMI").orNull == "true"
require(reportesUrl.isEmpty() || Regex("""https://script[.]google[.]com/macros/s/[A-Za-z0-9_-]+/exec""").matches(reportesUrl)) {
    "DIPTICO_REPORTES_URL debe ser el enlace /exec de la aplicación web de Apps Script."
}

android {
    namespace = "cl.nikalbazu.diptico"
    compileSdk = 35

    defaultConfig {
        applicationId = if (origami) "cl.nikalbazu.diptico.origami" else "cl.nikalbazu.diptico"
        minSdk = 29
        targetSdk = 35
        versionCode = numero
        versionName = nombrePublicacion.ifEmpty { "$versionBase-beta.$numero" }
        buildConfigField("String", "REPORTES_URL", "\"$reportesUrl\"")
        // Desde el 14 dic 2026 la app oficial ES Origami: la versión publicada (release) siempre dibuja Origami.
        // La de depuración sigue con la interfaz de siempre solo para que las pruebas viejas sigan valiendo.
        buildConfigField("boolean", "ORIGAMI", "$origami")
        // APARTE = la app experimental que se instala al lado (otro identificador y sus propias versiones alfa).
        buildConfigField("boolean", "APARTE", "$origami")
        manifestPlaceholders["etiqueta"] = "Origami"
        manifestPlaceholders["etiquetaActualizaciones"] = "Revisión de actualizaciones de Origami"
        manifestPlaceholders["etiquetaMusica"] = "Origami · widget de música"
        buildConfigField("String", "DISCORD_APP", "\"$discordApp\"")
        buildConfigField("boolean", "DISCORD_KIT", "$conKitDiscord")
        buildConfigField("String", "MOTOR_IA_VERSION", "\"$versionMediapipe\"")
        buildConfigField("String", "MOTOR_IA_SHA256", "\"$motorIASha\"")
        buildConfigField("long", "MOTOR_IA_TAMANO", "${motorIA.length()}L")
        // Para volver de «Autorizar» en Discord a Díptico (discord-<Application ID>:/authorize/callback).
        manifestPlaceholders["discordEsquema"] = "discord-$discordApp"
        if (conKitDiscord) externalNativeBuild { cmake { arguments += "-DKIT=${carpetaKitDiscord.absolutePath}" } }
        // La Thor (y casi todas las consolas Android) es arm64: así el APK no carga librerías que no usa.
        ndk { abiFilters += "arm64-v8a" }
    }

    signingConfigs {
        if (!rutaFirma.isNullOrBlank()) create("publica") {
            storeFile = file(rutaFirma)
            storePassword = requireNotNull(System.getenv("DIPTICO_STORE_PASSWORD"))
            keyAlias = requireNotNull(System.getenv("DIPTICO_KEY_ALIAS"))
            keyPassword = requireNotNull(System.getenv("DIPTICO_KEY_PASSWORD"))
        }
    }

    buildTypes {
        getByName("release") {
            // Versión optimizada: Compose corre mucho más fluido que en la de depuración.
            isMinifyEnabled = true
            isShrinkResources = true
            proguardFiles(getDefaultProguardFile("proguard-android-optimize.txt"), "proguard-rules.pro")
            signingConfig = signingConfigs.findByName("publica") ?: signingConfigs.getByName("debug")
            buildConfigField("boolean", "ORIGAMI", "true")
        }
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }

    kotlinOptions {
        jvmTarget = "17"
    }

    if (conKitDiscord) externalNativeBuild { cmake { path = file("src/main/cpp/CMakeLists.txt") } }

    buildFeatures {
        buildConfig = true
        compose = true
    }

    // Dos versiones del mismo Díptico:
    // "completa" (consolas) y "movil" (teléfonos): sin el acceso a notificaciones, que Google Play Protect
    // bloquea en teléfonos cuando la app no viene de Play Store. En la móvil no hay widget de música ni notificaciones.
    flavorDimensions += "tipo"
    productFlavors {
        create("completa") { dimension = "tipo" }
        create("movil") { dimension = "tipo" }
    }

    lint {
        checkReleaseBuilds = false
        abortOnError = false
    }

    testOptions {
        unitTests {
            isIncludeAndroidResources = true
            all {
                it.systemProperty("roborazzi.test.record", "true")
                // Robolectric baja su Android de pruebas: desde el espejo de Google de Maven Central (Maven Central
                // corta con «429, demasiados pedidos» cuando varias compilaciones corren a la vez).
                it.systemProperty("robolectric.dependency.repo.url", "https://maven-central.storage-download.googleapis.com/maven2")
                it.systemProperty("robolectric.dependency.repo.id", "google-mirror")
                it.maxHeapSize = "3g"
                it.testLogging.exceptionFormat = org.gradle.api.tasks.testing.logging.TestExceptionFormat.FULL
                // Que se vea qué pruebas pasaron y el resumen del recorrido automático.
                it.testLogging.events("passed", "failed", "skipped")
                it.testLogging.showStandardStreams = true
            }
        }
    }
}

dependencies {
    val bom = platform("androidx.compose:compose-bom:2025.06.01")
    implementation(bom)
    implementation("androidx.compose.ui:ui")
    implementation("androidx.compose.foundation:foundation")
    implementation("androidx.compose.animation:animation")
    implementation("androidx.compose.material3:material3")
    implementation("androidx.compose.material:material-icons-core")
    implementation("androidx.activity:activity-compose:1.10.1")
    implementation("androidx.core:core-ktx:1.15.0")
    // Colección viva: las consolas en 3D de verdad (Filament de Google, sin internet): se giran libres y fluidas.
    // Aplica los perfiles de arranque (de Compose y de Díptico) aunque el APK no venga de Play Store: arranque y listas más fluidos.
    implementation("androidx.profileinstaller:profileinstaller:1.3.1")
    implementation("androidx.lifecycle:lifecycle-runtime-ktx:2.8.7")
    implementation("org.jetbrains.kotlinx:kotlinx-coroutines-android:1.8.1")
    // IA local (Bisa sin internet ni créditos): modelos .task de MediaPipe
    implementation("com.google.mediapipe:tasks-genai:$versionMediapipe")
    // Códigos QR (para abrir en el teléfono las páginas de las claves)
    implementation("com.google.zxing:core:3.5.3")
    // Kit de Discord: amigos, inicio de sesión y «Jugando a…». El kit usa androidx.browser para «Autorizar».
    if (conKitDiscord) implementation(files(kitDiscord))
    implementation("androidx.browser:browser:1.8.0")

    // Capturas automáticas de las pantallas (solo para revisar el diseño, no van en la app)
    testImplementation("junit:junit:4.13.2")
    testImplementation("org.robolectric:robolectric:4.14.1")
    testImplementation("androidx.test.ext:junit:1.2.1")
    testImplementation("androidx.compose.ui:ui-test-junit4")
    testImplementation("io.github.takahirom.roborazzi:roborazzi:1.26.0")
    testImplementation("io.github.takahirom.roborazzi:roborazzi-compose:1.26.0")
    testImplementation("io.github.takahirom.roborazzi:roborazzi-junit-rule:1.26.0")
    debugImplementation("androidx.compose.ui:ui-test-manifest")
}

// El motor de la IA local se cambia por el puente vacío justo después de juntar las librerías nativas (antes de
// armar el APK). Así MediaPipe encuentra «su» librería al cargar, y la de verdad la carga antes MotorIA.kt.
tasks.matching { it.name.startsWith("merge") && it.name.endsWith("NativeLibs") }.configureEach {
    val puente = puenteIA
    doLast {
        var cambiados = 0
        outputs.files.forEach { salida ->
            salida.walkTopDown().filter { it.isFile && it.name == "libllm_inference_engine_jni.so" && it.length() != puente.length() }.forEach {
                puente.copyTo(it, overwrite = true)
                cambiados++
            }
        }
        logger.lifecycle("IA local: motor cambiado por el puente en $cambiados archivo(s) de $name")
    }
}
