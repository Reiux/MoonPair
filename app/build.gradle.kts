import java.io.File
import java.time.LocalDate
import java.time.ZoneOffset
import java.time.format.DateTimeFormatter
import java.util.Properties
import org.gradle.api.GradleException

plugins {
    id("com.android.application")
    id("org.jetbrains.kotlin.plugin.compose")
}

val keystorePropertiesFile = listOf(
    rootProject.file("keystore.properties"),
    File(System.getProperty("user.home"), ".gradle/moonpair-keystore.properties")
).firstOrNull { it.exists() }
val keystoreProperties = Properties().apply {
    keystorePropertiesFile?.inputStream()?.use { load(it) }
}

val releaseStoreFilePath = keystoreProperties.getProperty("storeFile").takeIf { !it.isNullOrBlank() }
    ?: System.getenv("MOONPAIR_STORE_FILE").takeIf { !it.isNullOrBlank() }
val releaseStorePassword = keystoreProperties.getProperty("storePassword").takeIf { !it.isNullOrBlank() }
    ?: System.getenv("MOONPAIR_STORE_PASSWORD").takeIf { !it.isNullOrBlank() }
val releaseKeyAlias = keystoreProperties.getProperty("keyAlias").takeIf { !it.isNullOrBlank() }
    ?: System.getenv("MOONPAIR_KEY_ALIAS").takeIf { !it.isNullOrBlank() }
val releaseKeyPassword = keystoreProperties.getProperty("keyPassword").takeIf { !it.isNullOrBlank() }
    ?: System.getenv("MOONPAIR_KEY_PASSWORD").takeIf { !it.isNullOrBlank() }

val hasReleaseSigning = !releaseStoreFilePath.isNullOrBlank() &&
    !releaseStorePassword.isNullOrBlank() &&
    !releaseKeyAlias.isNullOrBlank() &&
    !releaseKeyPassword.isNullOrBlank() &&
    rootProject.file(releaseStoreFilePath).exists()

val releaseTaskRequested = gradle.startParameter.taskNames.any {
    it.contains("Release", ignoreCase = true)
}
if (releaseTaskRequested && !hasReleaseSigning && !project.hasProperty("allowUnsignedRelease")) {
    throw GradleException(
        "Release signing is not configured. Provide keystore.properties, " +
            "~/.gradle/moonpair-keystore.properties, MOONPAIR_* env vars, or pass -PallowUnsignedRelease."
    )
}

android {
    namespace = "com.reiux.moonpair"
    compileSdk = 37

    defaultConfig {
        applicationId = "com.reiux.moonpair"
        minSdk = 26
        targetSdk = 37
        versionCode = 10100 // MAJOR*10000 + MINOR*100 + PATCH (matches 1.1.0)
        versionName = "1.1.0"
    }

    signingConfigs {
        getByName("debug") {
            storeFile = file("debug.keystore")
            storePassword = "android"
            keyAlias = "androiddebugkey"
            keyPassword = "android"
        }
        if (hasReleaseSigning) {
            create("release") {
                storeFile = rootProject.file(releaseStoreFilePath!!)
                storePassword = releaseStorePassword
                keyAlias = releaseKeyAlias
                keyPassword = releaseKeyPassword
            }
        }
    }

    buildTypes {
        debug {
            val gitSha = try {
                providers.exec {
                    workingDir(rootProject.projectDir)
                    commandLine("git", "rev-parse", "--short", "HEAD")
                    isIgnoreExitValue = true
                }.standardOutput.asText.orNull?.trim()
            } catch (_: Throwable) {
                null
            }
            val devBuildTag = gitSha
                ?.takeIf { it.matches(Regex("[0-9a-fA-F]{6,12}")) }
                ?: LocalDate.now(ZoneOffset.UTC)
                    .format(DateTimeFormatter.BASIC_ISO_DATE)
            applicationIdSuffix = ".dev"
            versionNameSuffix = "-dev.$devBuildTag"
            manifestPlaceholders["appLabel"] = "MoonPair (Dev)"
            signingConfig = signingConfigs.getByName("debug")
        }
        release {
            isMinifyEnabled = true
            isShrinkResources = true
            manifestPlaceholders["appLabel"] = "@string/app_name"
            if (hasReleaseSigning) {
                signingConfig = signingConfigs.getByName("release")
            }
            proguardFiles(
                getDefaultProguardFile("proguard-android-optimize.txt"),
                "proguard-rules.pro"
            )
        }
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_21
        targetCompatibility = JavaVersion.VERSION_21
    }

    buildFeatures {
        compose = true
        buildConfig = true
    }

    packaging {
        resources {
            excludes += setOf("DebugProbesKt.bin", "META-INF/*.version")
        }
    }
}

base {
    archivesName.set("MoonPair-v${android.defaultConfig.versionName}")
}

kotlin {
    compilerOptions {
        jvmTarget.set(org.jetbrains.kotlin.gradle.dsl.JvmTarget.JVM_21)
    }
}

dependencies {
    implementation("androidx.core:core-ktx:1.17.0")
    implementation("androidx.lifecycle:lifecycle-runtime-ktx:2.11.0")
    implementation("androidx.lifecycle:lifecycle-runtime-compose:2.11.0")
    implementation("androidx.activity:activity-compose:1.13.0")

    implementation("androidx.compose.ui:ui:1.12.1")
    implementation("androidx.compose.ui:ui-graphics:1.12.1")
    implementation("androidx.compose.ui:ui-tooling-preview:1.12.1")
    implementation("androidx.compose.foundation:foundation:1.12.1")
    implementation("androidx.compose.material:material-icons-extended:1.7.8")
    implementation("androidx.compose.material3:material3:1.5.0-alpha15")
    implementation("androidx.graphics:graphics-shapes:1.0.1")
    implementation("androidx.window:window:1.5.0")

    // Miuix — Apache-2.0 HyperOS Compose UI, 1:1 MIUIX predictive-back NavDisplay, and AGSL Liquid Glass Backdrop Blur
    implementation("top.yukonga.miuix.kmp:miuix-android:0.8.8")
    implementation("top.yukonga.miuix.kmp:miuix-nav-android:0.9.4")
    implementation("top.yukonga.miuix.kmp:miuix-blur-android:0.9.4")
    implementation("com.materialkolor:material-color-utilities:4.1.1")

    debugImplementation("androidx.compose.ui:ui-tooling:1.12.1")
    testImplementation("junit:junit:4.13.2")
}
