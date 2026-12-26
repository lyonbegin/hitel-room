plugins {
    id("com.android.application")
    id("com.chaquo.python")
}
android {
    namespace = "com.hitel.space.mind"
    compileSdk { version = release(37) { minorApiLevel = 0 } }
    defaultConfig {
        // A separate app: the earlier game stays installed as it is.
        applicationId = "com.hitel.space.mind"
        minSdk = 31
        targetSdk = 36
        versionCode = (providers.gradleProperty("code").orNull ?: "1").toInt()
        versionName = "0.1.0"
        ndk { abiFilters += (providers.gradleProperty("abi").orNull ?: "arm64-v8a") }
    }
    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }
    // The release APK leaves the build unsigned; the owner's key never goes near the repository.
    buildTypes { release { isMinifyEnabled = false } }
    packaging { jniLibs { keepDebugSymbols += "**/liblitertlm_jni.so" } }
    androidResources { noCompress += listOf("zip") }
    lint { checkReleaseBuilds = false }
}
chaquopy {
    defaultConfig {
        version = "3.13"
        providers.gradleProperty("python").orNull?.let { buildPython(it) }
    }
}
dependencies { implementation("com.google.ai.edge.litertlm:litertlm-android:0.18.0") }
