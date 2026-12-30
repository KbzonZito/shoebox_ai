plugins {
    alias(libs.plugins.android.application)
    alias(libs.plugins.kotlin.compose)
    alias(libs.plugins.kotlin.serialization)
}

val appVersion = providers.gradleProperty("appVersion").get()
val versionSuffix = providers.environmentVariable("VERSION_SUFFIX").getOrElse("")

/** 1.2.3 → 1020399 y 1.2.3-rc.4 → 1020304: la versión final siempre es mayor que sus pruebas. */
fun codeOf(version: String): Int {
    val (major, minor, patch) = version.substringBefore('-').split(".").map { it.toInt() }
    val candidate = version.substringAfter('-', "").substringAfterLast('.').toIntOrNull() ?: 99
    return (major * 10_000 + minor * 100 + patch) * 100 + candidate
}

android {
    namespace = "dev.martinvergara.shoebox.ai"
    compileSdk {
        version = release(37) { minorApiLevel = 1 }
    }

    defaultConfig {
        applicationId = "dev.martinvergara.shoebox.ai"
        minSdk = 31
        targetSdk = 37
        versionCode = codeOf(appVersion)
        versionName = appVersion + versionSuffix
        resValue("string", "app_name", "Shoebox AI")
        manifestPlaceholders["cleartext"] = "false"
        // Solo los builds de prueba pueden hablar con otro servidor que no sea el de Anthropic
        buildConfigField("boolean", "TESTABLE", "false")
    }

    // La misma clave que Shoebox: es lo que permite que las dos apps se reconozcan
    val keystorePath = System.getenv("KEYSTORE_PATH")
    signingConfigs {
        create("release") {
            if (keystorePath != null) {
                storeFile = file(keystorePath)
                storeType = "pkcs12"
                storePassword = System.getenv("KEYSTORE_PASSWORD")
                keyAlias = System.getenv("KEY_ALIAS")
                keyPassword = System.getenv("KEYSTORE_PASSWORD")
            }
        }
    }

    buildTypes {
        debug {
            applicationIdSuffix = ".debug"
            resValue("string", "app_name", "Shoebox AI Dev")
            manifestPlaceholders["cleartext"] = "true"
            buildConfigField("boolean", "TESTABLE", "true")
        }
        release {
            signingConfig = signingConfigs.getByName(if (keystorePath != null) "release" else "debug")
            isMinifyEnabled = true
            isShrinkResources = true
            proguardFiles(getDefaultProguardFile("proguard-android-optimize.txt"), "proguard-rules.pro")
        }
        // Reducida como la de release, pero contra un servidor de prueba: R8 podría quitar algo que el SDK usa por reflexión
        create("shrunk") {
            initWith(getByName("release"))
            signingConfig = signingConfigs.getByName("debug")
            applicationIdSuffix = ".debug"
            resValue("string", "app_name", "Shoebox AI Dev")
            manifestPlaceholders["cleartext"] = "true"
            buildConfigField("boolean", "TESTABLE", "true")
        }
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }

    buildFeatures {
        compose = true
        resValues = true
        buildConfig = true
    }

    androidResources {
        generateLocaleConfig = true
        localeFilters += listOf("en", "es")
    }

    packaging.resources.excludes += setOf("META-INF/{AL2.0,LGPL2.1,LICENSE*,NOTICE*,DEPENDENCIES,INDEX.LIST}", "META-INF/versions/**", "META-INF/native-image/**")
}

dependencies {
    implementation(libs.androidx.appcompat)
    implementation(libs.androidx.activity.compose)
    implementation(platform(libs.compose.bom))
    implementation(libs.compose.ui)
    implementation(libs.compose.material3)
    implementation(libs.compose.icons.extended)
    implementation(libs.kotlinx.serialization.json)
    implementation(libs.anthropic)
    testImplementation(libs.junit)
}

tasks.withType<Test>().configureEach {
    testLogging { events("failed") }
}
