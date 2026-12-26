import java.util.Properties

plugins {
    id("com.android.application")
    id("org.jetbrains.kotlin.android")
    id("org.jetbrains.kotlin.plugin.compose")
    id("org.jetbrains.kotlin.plugin.serialization")
    id("com.google.devtools.ksp")
}

// Load optional local.properties cleanly without committing secrets
val localProps = Properties().apply {
    val file = rootProject.file("local.properties")
    if (file.exists()) {
        file.inputStream().use { load(it) }
    }
}

fun resolveConfigValue(
    localKey: String,
    gradlePropKey: String,
    envKey: String,
    defaultValue: String = "",
): String {
    val fromLocal = localProps.getProperty(localKey)?.trim().orEmpty()
    if (fromLocal.isNotEmpty()) return fromLocal
    val fromGradle = (project.findProperty(gradlePropKey) as? String)?.trim().orEmpty()
    if (fromGradle.isNotEmpty()) return fromGradle
    val fromEnv = System.getenv(envKey)?.trim().orEmpty()
    if (fromEnv.isNotEmpty()) return fromEnv
    return defaultValue
}

fun quoteForBuildConfig(value: String): String =
    "\"${value.replace("\\", "\\\\").replace("\"", "\\\"")}\""

val supabaseUrl = resolveConfigValue(
    localKey = "SUPABASE_URL",
    gradlePropKey = "disha.supabaseUrl",
    envKey = "SUPABASE_URL",
    defaultValue = "",
)
val supabaseAnonKey = resolveConfigValue(
    localKey = "SUPABASE_ANON_KEY",
    gradlePropKey = "disha.supabaseAnonKey",
    envKey = "SUPABASE_ANON_KEY",
    defaultValue = "",
)
val r2ManifestBaseUrl = resolveConfigValue(
    localKey = "R2_MANIFEST_BASE_URL",
    gradlePropKey = "disha.r2BaseUrl",
    envKey = "R2_MANIFEST_BASE_URL",
    defaultValue = "https://packs.disha.app/v1",
)
val adminApiBaseUrl = resolveConfigValue(
    localKey = "ADMIN_API_BASE_URL",
    gradlePropKey = "disha.adminApiBaseUrl",
    envKey = "ADMIN_API_BASE_URL",
    defaultValue = "https://admin-api.disha.app/v1",
)

// Load optional keystore.properties for release signing (gitignored)
val keystoreProps = Properties().apply {
    val file = rootProject.file("keystore.properties")
    if (file.exists()) {
        file.inputStream().use { load(it) }
    }
}

fun resolveReleaseSigningValue(propKey: String, envKey: String): String {
    val fromFile = keystoreProps.getProperty(propKey)?.trim().orEmpty()
    if (fromFile.isNotEmpty()) return fromFile
    return System.getenv(envKey)?.trim().orEmpty()
}

val releaseStoreFilePath = resolveReleaseSigningValue("storeFile", "RELEASE_STORE_FILE")
val releaseStorePassword = resolveReleaseSigningValue("storePassword", "RELEASE_STORE_PASSWORD")
val releaseKeyAlias = resolveReleaseSigningValue("keyAlias", "RELEASE_KEY_ALIAS")
val releaseKeyPassword = resolveReleaseSigningValue("keyPassword", "RELEASE_KEY_PASSWORD")
val releaseKeystoreFile = releaseStoreFilePath.takeIf { it.isNotEmpty() }?.let { path ->
    val candidate = file(path)
    if (candidate.exists()) candidate else rootProject.file(path)
}
val hasReleaseSigningConfig = releaseKeystoreFile?.exists() == true &&
    releaseStorePassword.isNotEmpty() &&
    releaseKeyAlias.isNotEmpty() &&
    releaseKeyPassword.isNotEmpty()

android {
    namespace = "com.disha.app"
    compileSdk = 35

    defaultConfig {
        applicationId = "com.disha.app"
        minSdk = 24
        targetSdk = 35
        versionCode = 4
        versionName = "1.0.0"

        testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"
        vectorDrawables {
            useSupportLibrary = true
        }

        // Configurable endpoints & keys — loaded from local.properties / env / CI secrets (no hardcoded secrets)
        buildConfigField("String", "SUPABASE_URL", quoteForBuildConfig(supabaseUrl))
        buildConfigField("String", "SUPABASE_ANON_KEY", quoteForBuildConfig(supabaseAnonKey))
        buildConfigField("String", "R2_MANIFEST_BASE_URL", quoteForBuildConfig(r2ManifestBaseUrl))
        buildConfigField("String", "ADMIN_API_BASE_URL", quoteForBuildConfig(adminApiBaseUrl))
    }

    signingConfigs {
        create("release") {
            if (hasReleaseSigningConfig) {
                storeFile = releaseKeystoreFile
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
            if (hasReleaseSigningConfig) {
                signingConfig = signingConfigs.getByName("release")
            }
            proguardFiles(
                getDefaultProguardFile("proguard-android-optimize.txt"),
                "proguard-rules.pro"
            )
        }
        debug {
            applicationIdSuffix = ".debug"
            versionNameSuffix = "-debug"
        }
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }

    kotlinOptions {
        jvmTarget = "17"
    }

    buildFeatures {
        compose = true
        buildConfig = true
    }

    packaging {
        resources {
            excludes += "/META-INF/{AL2.0,LGPL2.1}"
        }
    }

    testOptions {
        unitTests.isReturnDefaultValues = true
    }
}

ksp {
    arg("room.schemaLocation", "$projectDir/schemas")
    arg("room.incremental", "true")
}

dependencies {
    val composeBom = platform("androidx.compose:compose-bom:2024.10.01")
    implementation(composeBom)
    androidTestImplementation(composeBom)

    // Core Android & Lifecycle
    implementation("androidx.core:core-ktx:1.15.0")
    implementation("androidx.lifecycle:lifecycle-runtime-ktx:2.8.7")
    implementation("androidx.lifecycle:lifecycle-runtime-compose:2.8.7")
    implementation("androidx.lifecycle:lifecycle-viewmodel-compose:2.8.7")
    implementation("androidx.activity:activity-compose:1.9.3")

    // Jetpack Compose UI & Material 3
    implementation("androidx.compose.ui:ui")
    implementation("androidx.compose.ui:ui-graphics")
    implementation("androidx.compose.ui:ui-tooling-preview")
    implementation("androidx.compose.foundation:foundation")
    implementation("androidx.compose.material3:material3")
    implementation("androidx.compose.material:material-icons-extended")
    implementation("androidx.navigation:navigation-compose:2.8.4")

    // Room Offline-First Database
    implementation("androidx.room:room-runtime:2.6.1")
    implementation("androidx.room:room-ktx:2.6.1")
    ksp("androidx.room:room-compiler:2.6.1")

    // WorkManager for Background Sync
    implementation("androidx.work:work-runtime-ktx:2.9.1")

    // Serialization & Coroutines
    implementation("org.jetbrains.kotlinx:kotlinx-coroutines-android:1.9.0")
    implementation("org.jetbrains.kotlinx:kotlinx-serialization-json:1.7.3")

    // Ktor HTTP Client for Supabase Auth + PostgREST API
    val ktorVersion = "2.3.12"
    implementation("io.ktor:ktor-client-android:$ktorVersion")
    implementation("io.ktor:ktor-client-content-negotiation:$ktorVersion")
    implementation("io.ktor:ktor-serialization-kotlinx-json:$ktorVersion")

    // Testing
    testImplementation("junit:junit:4.13.2")
    testImplementation("org.jetbrains.kotlinx:kotlinx-coroutines-test:1.9.0")
    testImplementation("io.ktor:ktor-client-mock:$ktorVersion")
    debugImplementation("androidx.compose.ui:ui-tooling")
    debugImplementation("androidx.compose.ui:ui-test-manifest")
}
