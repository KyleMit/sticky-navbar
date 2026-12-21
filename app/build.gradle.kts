plugins {
    id("com.android.application")
}

android {
    namespace = "io.github.kylemit.navbar"
    compileSdk = 37

    defaultConfig {
        applicationId = "io.github.kylemit.navbar"
        minSdk = 37
        targetSdk = 37
        versionCode = 1
        versionName = "0.1.0"

        buildConfigField("String", "TARGET_PACKAGE", "\"com.nianticlabs.pokemongo\"")
        resValue("string", "target_name", "Pokémon GO")
    }

    buildFeatures {
        buildConfig = true
        resValues = true
    }

    buildTypes {
        debug {
            applicationIdSuffix = ".debug"
            buildConfigField("String", "TARGET_PACKAGE", "\"io.github.kylemit.navbar.fixture\"")
            resValue("string", "target_name", "the Navbar fullscreen fixture")
            resValue("string", "app_name", "Navbar Fixture Test")
        }
        create("owner") {
            isDebuggable = true
            signingConfig = signingConfigs.getByName("debug")
            applicationIdSuffix = ".owner"
            resValue("string", "app_name", "Navbar Owner Test")
        }
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }
}

androidComponents {
    beforeVariants(selector().withBuildType("owner")) { variant ->
        variant.minSdk = 36
    }
}

dependencies {
    testImplementation("junit:junit:4.13.2")
}
