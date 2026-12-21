import java.util.Properties

plugins {
    id("com.android.application")
}

// Navbar shares Splotch's Google Play upload key. Pass -Pnavbar.uploadKey=<path to its keystore.properties>.
// The storeFile in that file is relative to its own folder. Without the property, the release is unsigned.
val uploadKeyFile = providers.gradleProperty("navbar.uploadKey").orNull?.let(::file)
val uploadKey = Properties().apply { uploadKeyFile?.inputStream()?.use(::load) }

android {
    namespace = "io.github.kylemit.navbar"
    compileSdk = 37

    defaultConfig {
        applicationId = "io.github.kylemit.navbar"
        minSdk = 36
        targetSdk = 37
        versionCode = 2
        versionName = "0.1.1"

        buildConfigField("String", "TARGET_PACKAGE", "\"com.nianticlabs.pokemongo\"")
        buildConfigField("boolean", "PLAY_STORE", "true")
        resValue("string", "target_name", "Pokémon GO")
    }

    signingConfigs {
        if (uploadKeyFile != null) {
            create("upload") {
                storeFile = uploadKeyFile.resolveSibling(uploadKey.getProperty("storeFile"))
                storePassword = uploadKey.getProperty("storePassword")
                keyAlias = uploadKey.getProperty("keyAlias")
                keyPassword = uploadKey.getProperty("keyPassword")
            }
        }
    }

    buildFeatures {
        buildConfig = true
        resValues = true
    }

    buildTypes {
        debug {
            applicationIdSuffix = ".debug"
            buildConfigField("String", "TARGET_PACKAGE", "\"io.github.kylemit.navbar.fixture\"")
            buildConfigField("boolean", "PLAY_STORE", "false")
            resValue("string", "target_name", "the Navbar fullscreen fixture")
            resValue("string", "app_name", "Navbar Fixture Test")
        }
        create("owner") {
            isDebuggable = true
            signingConfig = signingConfigs.getByName("debug")
            applicationIdSuffix = ".owner"
            buildConfigField("boolean", "PLAY_STORE", "false")
            resValue("string", "app_name", "Navbar Owner Test")
        }
        release {
            isMinifyEnabled = true
            isShrinkResources = true
            proguardFiles(getDefaultProguardFile("proguard-android-optimize.txt"))
            signingConfig = signingConfigs.findByName("upload")
        }
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }
}

dependencies {
    testImplementation("junit:junit:4.13.2")
}
