plugins {
    id("com.android.application")
}

// Upload key details stay outside the repository, in ~/.gradle/gradle.properties.
val uploadKeystore = providers.gradleProperty("navbar.upload.storeFile").orNull

android {
    namespace = "io.github.kylemit.navbar"
    compileSdk = 37

    defaultConfig {
        applicationId = "io.github.kylemit.navbar"
        minSdk = 36
        targetSdk = 37
        versionCode = 1
        versionName = "0.1.0"

        buildConfigField("String", "TARGET_PACKAGE", "\"com.nianticlabs.pokemongo\"")
        buildConfigField("boolean", "PLAY_STORE", "true")
        resValue("string", "target_name", "Pokémon GO")
    }

    signingConfigs {
        if (uploadKeystore != null) {
            create("upload") {
                storeFile = file(uploadKeystore)
                storePassword = providers.gradleProperty("navbar.upload.storePassword").get()
                keyAlias = providers.gradleProperty("navbar.upload.keyAlias").get()
                keyPassword = providers.gradleProperty("navbar.upload.keyPassword").get()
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
