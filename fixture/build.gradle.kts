plugins {
    id("com.android.application")
}

android {
    namespace = "io.github.kylemit.navbar.fixture"
    compileSdk = 37

    defaultConfig {
        applicationId = "io.github.kylemit.navbar.fixture"
        minSdk = 37
        targetSdk = 37
        versionCode = 1
        versionName = "0.1.0"
    }

    buildFeatures {
        resValues = true
    }

    buildTypes {
        create("control") {
            initWith(getByName("debug"))
            applicationIdSuffix = ".control"
            resValue("string", "app_name", "Other Fullscreen App")
        }
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }
}

androidComponents {
    beforeVariants(selector().withBuildType("release")) { it.enable = false }
}
