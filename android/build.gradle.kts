plugins {
    id("com.android.application") version "8.13.0"
    id("org.jetbrains.kotlin.android") version "2.2.20"
}

val keystore: String? = System.getenv("ANDROID_KEYSTORE")

android {
    namespace = "io.github.ferrnd.pastr"
    compileSdk = 34
    defaultConfig {
        applicationId = "io.github.ferrnd.pastr"
        minSdk = 29
        targetSdk = 34
        versionName = System.getenv("VERSION_NAME") ?: "0.0.0"
        versionCode = (System.getenv("VERSION_CODE") ?: "1").toInt()
    }
    signingConfigs.create("release") {
        if (keystore != null) {
            storeFile = file(keystore)
            storePassword = System.getenv("ANDROID_KEYSTORE_PASSWORD")
            keyAlias = "pastr"
            keyPassword = storePassword
        }
    }
    // Without the release key (forks, local builds) the APK is signed with the debug key
    buildTypes.getByName("release") {
        signingConfig = signingConfigs.getByName(if (keystore != null) "release" else "debug")
    }
    splits.abi {
        isEnable = true
        reset()
        include("arm64-v8a", "armeabi-v7a", "x86_64")
    }
    // yt-dlp's Python and ffmpeg are executables, so they must be extracted to disk
    packaging.jniLibs.useLegacyPackaging = true
    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }
}

kotlin { jvmToolchain(17) }

dependencies {
    implementation("io.github.junkfood02.youtubedl-android:library:0.18.1")
    implementation("io.github.junkfood02.youtubedl-android:ffmpeg:0.18.1")
}
