import java.util.Properties

plugins {
    alias(libs.plugins.android.application)
}

// Load local properties
val localProperties = Properties()
val localPropertiesFile = rootProject.file("local.properties")

if (localPropertiesFile.exists()) {
    localPropertiesFile.inputStream().use {
        localProperties.load(it)
    }
}

android {
    namespace = "com.ict602.pawsmap"
    compileSdk {
        version = release(37)
    }

    defaultConfig {
        applicationId = "com.ict602.pawsmap"
        minSdk = 24
        targetSdk = 37
        versionCode = 1
        versionName = "1.0"

        testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"

        // Google Maps API Key
        manifestPlaceholders["MAPS_API_KEY"] =
            localProperties.getProperty("MAPS_API_KEY", "")
    }

    buildTypes {
        release {
            optimization {
                enable = true
                packageScope = setOf("androidx.**", "kotlin.**", "kotlinx.**")
            }
        }
    }
    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_11
        targetCompatibility = JavaVersion.VERSION_11
    }
}

dependencies {

    implementation(libs.activity.ktx)
    implementation(libs.appcompat)
    implementation(libs.constraintlayout)
    implementation(libs.material)

    // Splash Screen
    implementation("androidx.core:core-splashscreen:1.2.0")

    // Google Maps SDK
    implementation(libs.play.services.maps)

    // GPS and Location Services
    implementation("com.google.android.gms:play-services-location:21.4.0")

    testImplementation(libs.junit)
    androidTestImplementation(libs.espresso.core)
    androidTestImplementation(libs.ext.junit)
    // Nearby Reports RecyclerView
    implementation("androidx.recyclerview:recyclerview:1.4.0")

    // Retrofit REST API
    implementation("com.squareup.retrofit2:retrofit:3.0.0")

// JSON Converter
    implementation("com.squareup.retrofit2:converter-gson:3.0.0")
}