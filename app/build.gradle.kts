import java.security.KeyStore

plugins {
    id("com.android.application")
    id("org.jetbrains.kotlin.android")
    id("org.jetbrains.kotlin.plugin.compose")
}

// GitHub Actions sætter GITHUB_RUN_NUMBER, så hver ny build får et højere versionsnummer
// og kan installeres oven i den gamle uden at miste data.
val buildNumber = (System.getenv("GITHUB_RUN_NUMBER") ?: "1").toInt()

android {
    namespace = "dk.appzillo"
    compileSdk = 35

    defaultConfig {
        applicationId = "dk.appzillo"
        minSdk = 26
        targetSdk = 35
        versionCode = buildNumber
        versionName = "0.1.$buildNumber"
    }

    signingConfigs {
        // Fælles nøgle, så alle builds (lokalt og på GitHub) er signeret ens.
        // Det er en simpel hobby-nøgle – skal udskiftes inden appen kommer i Play Store.
        create("appzillo") {
            val keystoreFile = file("appzillo-debug.p12")
            storeFile = keystoreFile
            storeType = "pkcs12"
            storePassword = "appzillo"
            keyPassword = "appzillo"
            // Nøglen er lavet uden for Java, så vi læser dens navn (alias) direkte fra filen.
            keyAlias = KeyStore.getInstance("PKCS12").run {
                keystoreFile.inputStream().use { load(it, "appzillo".toCharArray()) }
                aliases().nextElement()
            }
        }
    }

    buildTypes {
        debug {
            signingConfig = signingConfigs.getByName("appzillo")
        }
        release {
            isMinifyEnabled = false
            signingConfig = signingConfigs.getByName("appzillo")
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
    }
}

dependencies {
    val composeBom = platform("androidx.compose:compose-bom:2024.12.01")
    implementation(composeBom)
    implementation("androidx.compose.ui:ui")
    implementation("androidx.compose.material3:material3")
    implementation("androidx.compose.material:material-icons-core")
    implementation("androidx.compose.ui:ui-tooling-preview")
    debugImplementation("androidx.compose.ui:ui-tooling")

    implementation("androidx.core:core-ktx:1.15.0")
    implementation("androidx.activity:activity-compose:1.9.3")
    implementation("androidx.lifecycle:lifecycle-viewmodel-compose:2.8.7")
    implementation("androidx.lifecycle:lifecycle-runtime-compose:2.8.7")
}
