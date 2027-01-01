import java.io.File
import java.util.Properties

plugins {
    alias(libs.plugins.android.application)
    alias(libs.plugins.kotlin.compose)
}

android {
    namespace = "com.danish.opendial"
    compileSdk = 37

    defaultConfig {
        applicationId = "com.danish.opendial"
        minSdk = 24
        targetSdk = 37
        versionCode = 63
        versionName = "4.0.0-beta.2"
    }

    val keystorePropsFile = rootProject.file("keystore.properties")
    val keystoreProps = Properties().apply {
        if (keystorePropsFile.isFile) {
            keystorePropsFile.inputStream().use { load(it) }
        }
    }
    val releaseStorePath = System.getenv("OPENDIAL_KEYSTORE_PATH")
        ?.takeIf { it.isNotBlank() }
        ?: keystoreProps.getProperty("storeFile")?.takeIf { it.isNotBlank() }
    val releaseStorePassword = System.getenv("OPENDIAL_KEYSTORE_PASSWORD")
        ?.takeIf { it.isNotBlank() }
        ?: keystoreProps.getProperty("storePassword")?.takeIf { it.isNotBlank() }
    val releaseKeyAlias = System.getenv("OPENDIAL_KEY_ALIAS")
        ?.takeIf { it.isNotBlank() }
        ?: keystoreProps.getProperty("keyAlias")?.takeIf { it.isNotBlank() }
    val releaseKeyPassword = System.getenv("OPENDIAL_KEY_PASSWORD")
        ?.takeIf { it.isNotBlank() }
        ?: keystoreProps.getProperty("keyPassword")?.takeIf { it.isNotBlank() }
    val hasAnyReleaseSigningInput = keystorePropsFile.isFile ||
        releaseStorePath != null ||
        releaseStorePassword != null ||
        releaseKeyAlias != null ||
        releaseKeyPassword != null
    val resolvedReleaseStoreFile = releaseStorePath?.let { path ->
        val candidate = File(path)
        if (candidate.isAbsolute) candidate else rootProject.file(path)
    }
    val releaseStoreFile = resolvedReleaseStoreFile?.takeIf { it.isFile }
    val hasReleaseSigning = releaseStoreFile != null &&
        releaseStorePassword != null &&
        releaseKeyAlias != null &&
        releaseKeyPassword != null

    val releaseSigningError: String? = if (hasAnyReleaseSigningInput && !hasReleaseSigning) {
        val missing = buildList {
            if (releaseStorePath == null) add("storeFile / OPENDIAL_KEYSTORE_PATH")
            if (releaseStorePassword == null) add("storePassword / OPENDIAL_KEYSTORE_PASSWORD")
            if (releaseKeyAlias == null) add("keyAlias / OPENDIAL_KEY_ALIAS")
            if (releaseKeyPassword == null) add("keyPassword / OPENDIAL_KEY_PASSWORD")
        }
        when {
            missing.isNotEmpty() ->
                "Incomplete release signing configuration. Missing: ${missing.joinToString(", ")}"
            else ->
                "Release keystore file not found: ${resolvedReleaseStoreFile?.path ?: releaseStorePath}"
        }
    } else {
        null
    }

    if (hasReleaseSigning) {
        signingConfigs {
            create("release") {
                storeFile = releaseStoreFile
                storePassword = releaseStorePassword
                keyAlias = releaseKeyAlias
                keyPassword = releaseKeyPassword
            }
        }
    }

    if (releaseSigningError != null) {
        val errorMessage = releaseSigningError
        gradle.taskGraph.whenReady {
            val runsReleaseTask = allTasks.any { task ->
                task.project == project && task.name.contains("release", ignoreCase = true)
            }
            if (runsReleaseTask) {
                throw GradleException(errorMessage)
            }
        }
    }

    buildTypes {
        release {
            isMinifyEnabled = true
            isShrinkResources = true
            proguardFiles(
                getDefaultProguardFile("proguard-android-optimize.txt"),
                "proguard-rules.pro"
            )
            // Fallback to debug key only when zero release signing config is provided
            // so local offline builds keep working without silently masking bad configs.
            signingConfig = when {
                hasReleaseSigning -> signingConfigs.getByName("release")
                !hasAnyReleaseSigningInput -> signingConfigs.getByName("debug")
                else -> null
            }
        }
    }
    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }
    buildFeatures {
        compose = true
    }
}

dependencies {
    implementation(libs.androidx.core.ktx)
    implementation(libs.androidx.lifecycle.runtime.ktx)
    implementation(libs.androidx.lifecycle.viewmodel.ktx)
    implementation(libs.androidx.activity.compose)
    implementation(platform(libs.androidx.compose.bom))
    implementation(libs.androidx.compose.ui)
    implementation(libs.androidx.compose.ui.graphics)
    implementation(libs.androidx.compose.ui.tooling.preview)
    implementation(libs.androidx.compose.material3)
    debugImplementation(libs.androidx.compose.ui.tooling)

    // Local JVM unit tests (no Android device / emulator required).
    testImplementation(libs.junit)
    // Real org.json implementation so JSON parsing / serialisation can be tested on the JVM
    // (the android.jar stubs throw "not mocked" in local unit tests).
    testImplementation(libs.org.json)
}
