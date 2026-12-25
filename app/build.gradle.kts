plugins { id("com.android.application") }
android {
    namespace = "com.hitel.space"
    compileSdk { version = release(37) { minorApiLevel = 0 } }
    defaultConfig {
        applicationId = "com.hitel.space"
        // The on-phone model needs Android 12.
        minSdk = 31
        targetSdk = 36
        versionCode = 1
        versionName = "0.1.0"
        ndk { abiFilters += (providers.gradleProperty("abi").orNull ?: "arm64-v8a") }
    }
    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }
    // The release APK leaves the build unsigned; the owner's key never goes near the repository.
    buildTypes { release { isMinifyEnabled = false } }
    // Google ships this library already stripped.
    packaging { jniLibs { keepDebugSymbols += "**/liblitertlm_jni.so" } }
    androidResources { noCompress += listOf("woff2") }
    lint { checkReleaseBuilds = false }
}
dependencies { implementation("com.google.ai.edge.litertlm:litertlm-android:0.18.0") }
