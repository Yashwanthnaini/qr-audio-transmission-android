plugins {
    alias(libs.plugins.android.application)
}

android {
    namespace = "com.example.moviesync"
    compileSdk = 34

    defaultConfig {
        applicationId = "com.example.moviesync"
        minSdk = 24
        targetSdk = 34
        versionCode = 1
        versionName = "1.0"

        testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"
    }

    buildTypes {
        release {
            isMinifyEnabled = false
            proguardFiles(
                getDefaultProguardFile("proguard-android-optimize.txt"),
                "proguard-rules.pro"
            )
        }
    }
    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_1_8
        targetCompatibility = JavaVersion.VERSION_1_8
    }
}

dependencies {
    implementation(libs.appcompat)
    implementation(libs.material)
    implementation(libs.activity.ktx)
    implementation(libs.constraintlayout)

    // WebRTC Dependency
    implementation(libs.webrtc)

    // Java-WebSocket Dependency
    implementation(libs.java.websocket)

    // ZXing Dependency for QR Codes
    implementation(libs.zxing)

    // NanoHTTPD Dependency for WebServer
    implementation(libs.nanohttpd)

    androidTestImplementation(libs.ext.junit)
    androidTestImplementation(libs.espresso.core)
    testImplementation(libs.junit)
}