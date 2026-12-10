import java.io.File
import java.util.Properties
import org.jetbrains.kotlin.gradle.dsl.JvmTarget

plugins {
    alias(libs.plugins.android.application)
    alias(libs.plugins.kotlin.android)
    alias(libs.plugins.kotlin.compose)
    alias(libs.plugins.kotlin.serialization)
}

val keystorePropsFile = rootProject.file("keystore.properties")
val keystoreProps = Properties().apply {
    if (keystorePropsFile.isFile) {
        keystorePropsFile.inputStream().use(::load)
    }
}

fun resolveSigningValue(envKey: String, propKey: String): String? {
    val value = (System.getenv(envKey) ?: keystoreProps.getProperty(propKey))?.trim()
    return value?.takeIf { it.isNotEmpty() && it != "REPLACE_ME" }
}

fun resolveKeystoreFile(rawPath: String): File {
    val expanded = if (rawPath.startsWith("~/")) {
        File(System.getProperty("user.home"), rawPath.removePrefix("~/")).path
    } else {
        rawPath
    }
    val candidate = File(expanded)
    return if (candidate.isAbsolute) candidate else rootProject.file(expanded)
}

val releaseStoreFile = resolveKeystoreFile(
    resolveSigningValue("KEYSTORE_FILE", "storeFile") ?: "~/keystores/keystore.jks",
)
val releaseStorePassword = resolveSigningValue("KEYSTORE_PASSWORD", "storePassword")
val releaseKeyAlias = resolveSigningValue("KEY_ALIAS", "keyAlias")
val releaseKeyPassword = resolveSigningValue("KEY_PASSWORD", "keyPassword")
val hasReleaseSigning = releaseStoreFile.isFile &&
    releaseStorePassword != null &&
    releaseKeyAlias != null &&
    releaseKeyPassword != null

android {
    namespace = "com.wearos.arcanedungeon"
    compileSdk = 36

    defaultConfig {
        applicationId = "xyz.dariocast.arcanedungeon"
        minSdk = 30
        targetSdk = 35
        versionCode = 1
        versionName = "1.0"
    }

    signingConfigs {
        if (hasReleaseSigning) {
            create("release") {
                storeFile = releaseStoreFile
                storePassword = releaseStorePassword
                keyAlias = releaseKeyAlias
                keyPassword = releaseKeyPassword
            }
        }
    }

    buildTypes {
        release {
            isMinifyEnabled = true
            isShrinkResources = true
            signingConfig = when {
                hasReleaseSigning -> signingConfigs.getByName("release")
                providers.gradleProperty("localDebugSign").orNull == "true" -> signingConfigs.getByName("debug")
                else -> null
            }
            proguardFiles(
                getDefaultProguardFile("proguard-android-optimize.txt"),
                "proguard-rules.pro",
            )
        }
        debug {
            isMinifyEnabled = false
        }
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_21
        targetCompatibility = JavaVersion.VERSION_21
    }

    buildFeatures {
        compose = true
    }

    testOptions {
        unitTests.all {
            it.workingDir = projectDir
        }
    }
}

kotlin {
    compilerOptions {
        jvmTarget.set(JvmTarget.JVM_21)
    }
}

dependencies {
    implementation(platform(libs.compose.bom))
    implementation(libs.compose.ui)
    implementation(libs.compose.ui.tooling.preview)
    debugImplementation(libs.compose.ui.tooling)

    implementation(libs.wear.compose.foundation)
    implementation(libs.wear.compose.material3)
    implementation(libs.wear.compose.navigation)

    implementation(libs.activity.compose)
    implementation(libs.lifecycle.viewmodel.compose)

    implementation(libs.datastore.preferences)
    implementation(libs.kotlinx.serialization.json)

    implementation(libs.wear.tiles)
    implementation(libs.wear.protolayout.material3)

    testImplementation(libs.junit)
    testImplementation(libs.kotlinx.coroutines.test)
}
