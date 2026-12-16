import java.util.Properties

// Netflix-button bridge for QuickBars MJ (docs/NETFLIX_KEY_BRIDGE.md). Installed only on the
// Shields, where it replaces the (unused) Netflix app so the Netflix button opens QuickBars.
plugins {
    id("com.android.application")
}

android {
    namespace = "dev.megajarvis.netflixkeybridge"
    compileSdk = 36

    defaultConfig {
        // The Shield's NvNetflix handler sends the Netflix-button broadcast to this package only.
        applicationId = "com.netflix.ninja"
        minSdk = 28
        targetSdk = 35
        versionCode = 1
        versionName = "1.0-mj"
    }

    signingConfigs {
        create("megajarvis") {
            val propertiesFile = file(System.getProperty("user.home") + "/.config/quickbars-mj/signing.properties")
            require(propertiesFile.exists()) { "Missing MegaJarvis signing properties: $propertiesFile" }
            val properties = Properties().apply { propertiesFile.inputStream().use(::load) }
            storeFile = file(properties.getProperty("storeFile"))
            storePassword = properties.getProperty("storePassword")
            keyAlias = properties.getProperty("keyAlias")
            keyPassword = properties.getProperty("keyPassword")
        }
    }

    buildTypes {
        // Same signing key as QuickBars MJ: its REMOTE_KEY permission is signature-level.
        create("megajarvis") {
            initWith(getByName("debug"))
            isDebuggable = false
            signingConfig = signingConfigs.getByName("megajarvis")
        }
    }
    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_1_8
        targetCompatibility = JavaVersion.VERSION_1_8
    }
}
