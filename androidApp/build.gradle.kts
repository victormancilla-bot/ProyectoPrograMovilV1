import java.util.Properties
import org.jetbrains.kotlin.gradle.dsl.JvmTarget

plugins {
    alias(libs.plugins.androidApplication)
    alias(libs.plugins.composeCompiler)
}

// Firebase: el plugin solo se aplica cuando existe androidApp/google-services.json
if (file("google-services.json").exists()) {
    apply(plugin = libs.plugins.googleServices.get().pluginId)
}

val localProperties = Properties().apply {
    rootProject.file("local.properties").takeIf { it.exists() }?.inputStream()?.use { load(it) }
}

/** F07: valor de local.properties (o [default] si no está). */
fun secret(name: String, default: String = ""): String = localProperties.getProperty(name, default).trim()

kotlin {

    compilerOptions {
        jvmTarget = JvmTarget.JVM_17
    }
}
dependencies {
    implementation(project(":shared"))

    implementation(libs.androidx.activity.compose)

    implementation(libs.compose.uiToolingPreview)
    debugImplementation(libs.compose.uiTooling)
    // F07: Sentry (errores y caídas), con DSN por flavor.
    implementation(libs.sentry.android)
}

android {
    namespace = "bo.edu.ucb.encuentra"
    compileSdk = libs.versions.android.compileSdk.get().toInt()

    defaultConfig {
        applicationId = "bo.edu.ucb.encuentra"
        minSdk = libs.versions.android.minSdk.get().toInt()
        targetSdk = libs.versions.android.targetSdk.get().toInt()
        versionCode = 1
        versionName = "1.0"
        manifestPlaceholders["MAPS_API_KEY"] = localProperties.getProperty("MAPS_API_KEY", "")
    }
    packaging {
        resources {
            excludes += "/META-INF/{AL2.0,LGPL2.1}"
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
    
    flavorDimensions += "environment"
    productFlavors {
        create("dev") {
            dimension = "environment"
            applicationIdSuffix = ".dev"
            resValue("string", "app_name", "UCB Encuentra (dev)")
            buildConfigField("String", "APP_NAME", "\"app-dev\"")
            buildConfigField("String", "BASE_URL", "\"https://dev.api.calyrsoft.com\"")
            // F07: DSN de Sentry y servidor de logs gRPC (G01) por flavor, desde local.properties (fuera de git).
            buildConfigField("String", "SENTRY_DSN", "\"${secret("SENTRY_DSN_DEV", secret("SENTRY_DSN"))}\"")
            buildConfigField("String", "LOGS_URL", "\"${secret("GRPC_LOGS_URL_DEV", "http://10.0.2.2:50051")}\"")
            buildConfigField("boolean", "DEBUG_HUB", "true")
        }
        create("prod") {
            dimension = "environment"
            applicationIdSuffix = ".app"
            resValue("string", "app_name", "UCB Encuentra")
            buildConfigField("String", "APP_NAME", "\"app-prod\"")
            buildConfigField("String", "BASE_URL", "\"https://prod.api.calyrsoft.com\"")
            buildConfigField("String", "SENTRY_DSN", "\"${secret("SENTRY_DSN_PROD", secret("SENTRY_DSN"))}\"")
            buildConfigField("String", "LOGS_URL", "\"${secret("GRPC_LOGS_URL", "")}\"")
            // El menú de desarrollo (DevMenu, demo del DS) no existe en producción.
            buildConfigField("boolean", "DEBUG_HUB", "false")
        }

    }
    
    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }
    buildFeatures {
        compose = true
        buildConfig = true
        resValues = true
    }
}