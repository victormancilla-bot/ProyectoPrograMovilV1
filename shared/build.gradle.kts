import java.util.Properties
import java.net.HttpURLConnection
import java.net.URI
import org.jetbrains.kotlin.gradle.dsl.JvmTarget

plugins {
    alias(libs.plugins.kotlinMultiplatform)
    alias(libs.plugins.androidMultiplatformLibrary)
    alias(libs.plugins.composeMultiplatform)
    alias(libs.plugins.composeCompiler)
    alias(libs.plugins.kotlinSerialization)
    alias(libs.plugins.ksp)
    alias(libs.plugins.androidx.room3)
    alias(libs.plugins.wire)
    alias(libs.plugins.detekt)
}

// Secrets.kt se genera desde local.properties (nunca se sube a git).
// Para agregar una clave nueva: añádela aquí y en local.properties.
val secretKeys = listOf("MAPS_API_KEY", "SENTRY_DSN", "VISION_API_KEY", "GRPC_LOGS_URL")
val localProperties = Properties().apply {
    rootProject.file("local.properties").takeIf { it.exists() }?.inputStream()?.use { load(it) }
}
val generateSecrets = tasks.register("generateSecrets") {
    val values = secretKeys.associateWith { localProperties.getProperty(it, "") }
    val outputDir = layout.buildDirectory.dir("generated/secrets/kotlin")
    inputs.properties(values)
    outputs.dir(outputDir)
    doLast {
        val file = outputDir.get().file("bo/edu/ucb/encuentra/core/config/Secrets.kt").asFile
        file.parentFile.mkdirs()
        file.writeText(
            buildString {
                appendLine("// Archivo generado por :shared:generateSecrets. No editar.")
                appendLine("package bo.edu.ucb.encuentra.core.config")
                appendLine()
                appendLine("object Secrets {")
                values.forEach { (key, value) ->
                    val escaped = value.replace("\\", "\\\\").replace("\"", "\\\"").replace("$", "\\$")
                    appendLine("    const val $key: String = \"$escaped\"")
                }
                appendLine("}")
            }
        )
    }
}

kotlin {
    listOf(
        iosArm64(),
        iosSimulatorArm64()
    ).forEach { iosTarget ->
        iosTarget.binaries.framework {
            baseName = "Shared"
            isStatic = true
        }
    }

    android {
       namespace = "bo.edu.ucb.encuentra.shared"
       compileSdk = libs.versions.android.compileSdk.get().toInt()
       minSdk = libs.versions.android.minSdk.get().toInt()

       compilerOptions {
           jvmTarget = JvmTarget.JVM_17
       }
       androidResources {
           enable = true
       }
       withHostTest {
           isIncludeAndroidResources = true
       }
       withDeviceTestBuilder {
           sourceSetTreeName = "test"
       }.configure {
           instrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"
       }
    }

    sourceSets {
        androidMain.dependencies {
            implementation(libs.compose.uiToolingPreview)
            implementation(libs.compose.uiTooling)
            implementation(libs.koin.android)
            // Photo Picker del sistema (foto de referencia, L03)
            implementation(libs.androidx.activity.compose)
            implementation(libs.ktor.client.okhttp)
            implementation(libs.androidx.work.runtime)
            // H02: etiquetas de la foto · S06: texto sensible en la foto (ML Kit, en el teléfono)
            implementation(libs.mlkit.image.labeling)
            implementation(libs.mlkit.text.recognition)
            // H04: mapa del campus y "Mi ubicación"
            implementation(libs.maps.compose)
            implementation(libs.play.services.location)

            // S02: Google Sign-In (Credential Manager)

            implementation(libs.androidx.credentials)
            implementation(libs.androidx.credentials.play.services)
            implementation(libs.googleid)
        }
        commonMain {
            kotlin.srcDir(generateSecrets)
        }
        commonMain.dependencies {
            implementation(libs.compose.runtime)
            implementation(libs.compose.foundation)
            implementation(libs.compose.material3)
            implementation(libs.compose.materialIconsExtended)
            implementation(libs.compose.ui)
            implementation(libs.compose.components.resources)
            implementation(libs.compose.uiToolingPreview)
            implementation(libs.androidx.lifecycle.viewmodelCompose)
            implementation(libs.androidx.lifecycle.runtimeCompose)

            implementation(project.dependencies.platform(libs.koin.bom))
            implementation(libs.koin.core)
            implementation(libs.koin.compose)
            implementation(libs.koin.compose.viewmodel)

            implementation(libs.navigation.compose)
            implementation(libs.kotlinx.coroutines.core)
            implementation(libs.kotlinx.serialization.json)
            implementation(libs.kotlinx.datetime)

            implementation(libs.ktor.client.core)
            implementation(libs.ktor.client.content.negotiation)
            implementation(libs.ktor.client.logging)
            implementation(libs.ktor.serialization.kotlinx.json)

            implementation(libs.coil.compose)
            implementation(libs.coil.network.ktor3)

            implementation(libs.androidx.room3.runtime)
            implementation(libs.androidx.datastore.preferences)
            implementation(libs.androidx.sqlite.bundled)

            implementation(libs.firebase.auth)
            implementation(libs.firebase.firestore)
            implementation(libs.firebase.storage)
            implementation(libs.firebase.messaging)
            implementation(libs.firebase.config)
            implementation(libs.firebase.database)

            implementation(libs.ucb.designsystem)

            implementation(libs.wire.runtime)
            implementation(libs.wire.grpc.client)
        }
        iosMain.dependencies {
            implementation(libs.ktor.client.darwin)
        }
        commonTest.dependencies {
            implementation(libs.kotlin.test)
            implementation(libs.kotlinx.coroutines.test)
        }
    }
}

dependencies {
    androidRuntimeClasspath(libs.compose.uiTooling)

    // KSP de Room 3: uno por cada target del proyecto
    add("kspAndroid", libs.androidx.room3.compiler)
    add("kspIosArm64", libs.androidx.room3.compiler)
    add("kspIosSimulatorArm64", libs.androidx.room3.compiler)
}

room3 {
    schemaDirectory("$projectDir/schemas")
}

compose.resources {
    packageOfResClass = "bo.edu.ucb.encuentra.resources"
}

// Los .proto van en src/commonMain/proto (G01: logs remotos por gRPC)
wire {
    kotlin {
        rpcRole = "client"
    }
}

// F09 · Baja las traducciones de Localise.biz a composeResources (values = español, values-en = inglés).
// Usa la clave de exportación (solo lectura) LOCALISE_KEY de local.properties. Si Localise no tiene alguna clave
// del código, no escribe nada: primero hay que subir los strings.xml en Localise (Import).
val localiseProps = rootProject.file("local.properties")
val localiseResDir = file("src/commonMain/composeResources")
tasks.register("localisePull") {
    group = "localization"
    description = "Descarga es/en desde Localise.biz (necesita LOCALISE_KEY en local.properties)"
    doLast {
        val props = Properties()
        if (localiseProps.exists()) localiseProps.inputStream().use { props.load(it) }
        val key = props.getProperty("LOCALISE_KEY")?.trim().orEmpty()
        require(key.isNotEmpty()) { "Falta LOCALISE_KEY en local.properties" }
        val keyRegex = Regex("""<string name="([^"]+)">""")
        val downloads = mapOf("es" to "values", "en" to "values-en").mapValues { (locale, _) ->
            URI("https://localise.biz/api/export/locale/$locale.xml?format=android&key=$key").toURL().readText()
                .replace(Regex("<!--.*?-->\\s*", RegexOption.DOT_MATCHES_ALL), "")
                .replace(" xmlns:xliff=\"urn:oasis:names:tc:xliff:document:1.2\"", "")
        }
        downloads.forEach { (locale, xml) ->
            val dir = if (locale == "es") "values" else "values-en"
            val local = keyRegex.findAll(localiseResDir.resolve("$dir/strings.xml").readText()).map { it.groupValues[1] }.toSet()
            val remote = keyRegex.findAll(xml).map { it.groupValues[1] }.toSet()
            val missing = local - remote
            require(missing.isEmpty()) {
                "Localise ($locale) no tiene ${missing.size} claves (ej. ${missing.take(3)}). Sube primero values/strings.xml y values-en/strings.xml en Localise."
            }
        }
        downloads.forEach { (locale, xml) ->
            val dir = if (locale == "es") "values" else "values-en"
            localiseResDir.resolve("$dir/strings.xml").writeText(xml)
            println("Localise → $dir/strings.xml")
        }
    }
}

detekt {
    buildUponDefaultConfig = true
    config.setFrom(rootProject.file("config/detekt/detekt.yml"))
    source.setFrom(
        "src/commonMain/kotlin",
        "src/androidMain/kotlin",
        "src/iosMain/kotlin",
        "src/commonTest/kotlin"
    )
    // Solo reporta, no rompe el build. Quitar cuando el reporte esté limpio (F10).
    ignoreFailures = true
}

// F09 · Traducciones desde Localise.biz (idea de la rama feature/proyecto-base-localise, ahora hacia composeResources).
// Uso: poner `localize.api.key=...` en local.properties y correr `./gradlew :shared:downloadTranslations`.
// es-BO es la base (values) y en-US va a values-en. Sin clave no hace nada y se usan los archivos del repo.
tasks.register("downloadTranslations") {
    group = "localization"
    description = "Descarga strings.xml de Localise.biz a src/commonMain/composeResources"
    val apiKey = localProperties.getProperty("localize.api.key", "")
    val resDir = layout.projectDirectory.dir("src/commonMain/composeResources").asFile
    doLast {
        if (apiKey.isBlank()) {
            println("Falta localize.api.key en local.properties: se usan las traducciones del repo.")
            return@doLast
        }
        mapOf("es-BO" to "values", "en-US" to "values-en").forEach { (locale, folder) ->
            val url = URI("https://localise.biz/api/export/locale/$locale.xml?format=android&key=$apiKey").toURL()
            val connection = url.openConnection() as HttpURLConnection
            if (connection.responseCode == HttpURLConnection.HTTP_OK) {
                val target = resDir.resolve("$folder/strings.xml").apply { parentFile.mkdirs() }
                connection.inputStream.use { input -> target.outputStream().use { input.copyTo(it) } }
                println("Traducciones $locale → $folder/strings.xml")
            } else {
                println("No se pudo descargar $locale (HTTP ${connection.responseCode})")
            }
        }
    }
}
