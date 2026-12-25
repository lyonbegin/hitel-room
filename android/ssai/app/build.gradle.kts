import java.net.URI
import java.security.MessageDigest
plugins {
    id("com.android.application")
    id("org.jetbrains.kotlin.plugin.compose")
    id("com.openui")
}
android {
    namespace = "com.hitel.ssai"
    compileSdk { version = release(37) { minorApiLevel = 0 } }
    defaultConfig {
        applicationId = "com.hitel.ssai"
        minSdk = 31
        targetSdk = 36
        versionCode = 22
        versionName = "0.9.8-native"
        testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"
    }
    testOptions { unitTests.isReturnDefaultValues = true }
    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }
    packaging {
        jniLibs {
            // The recording follower is a program that is run from the native library folder.
            useLegacyPackaging = true
            pickFirsts += "**/libc++_shared.so"
            // Google ships this library already stripped.
            keepDebugSymbols += "**/liblitertlm_jni.so"
            // A Go program, not a library: it is run, never loaded.
            keepDebugSymbols += "**/libssaiface.so"
        }
    }
    sourceSets["main"].assets.srcDir(layout.buildDirectory.dir("generated/ssai-media").get().asFile)
    sourceSets["main"].assets.srcDir(layout.buildDirectory.dir("generated/ssai-connection").get().asFile)
    sourceSets["main"].jniLibs.srcDir(layout.buildDirectory.dir("generated/voice-engine/jni").get().asFile)
    sourceSets["main"].jniLibs.srcDir(layout.buildDirectory.dir("generated/face-engine/jni").get().asFile)
}
// Speech synthesis, renamed so that it cannot collide with the call-recording recogniser.
val voiceEngine by tasks.registering(Exec::class) {
    val script = rootProject.file("tools/voice_engine.py")
    val output = layout.buildDirectory.dir("generated/voice-engine")
    inputs.file(script)
    outputs.dir(output)
    commandLine("python3", script.absolutePath, File(gradle.gradleUserHomeDir, "ssai-downloads").absolutePath, output.get().asFile.absolutePath)
}
// The WebRTC part (Pion), taken from hitel-phone/engine. It runs as a program of its own; see face/README.md.
val faceEngine by tasks.registering(Exec::class) {
    val source = rootProject.file("face/engine")
    val output = layout.buildDirectory.dir("generated/face-engine/jni")
    inputs.dir(source)
    outputs.dir(output)
    commandLine("bash", rootProject.file("face/build.sh").absolutePath, output.get().asFile.absolutePath)
}
val copyMedia by tasks.registering(Sync::class) {
    from(rootProject.file("../../tools/education-ssam-a2ui/home-review/ssai/media")) {
        include("*.jpg", "*.jpeg", "*.png", "*.webp", "*.txt", "*LICENSE*")
    }
    into(layout.buildDirectory.dir("generated/ssai-media/media"))
}
val preparePhotos by tasks.registering(Exec::class) {
    dependsOn(copyMedia)
    val script = rootProject.file("../../tools/education-ssam-a2ui/home-review/ssai/photos.py")
    val output = layout.buildDirectory.dir("generated/ssai-media")
    onlyIf { script.exists() }
    commandLine("python3", script.absolutePath, output.get().asFile.absolutePath)
}
// Developer preview: the owner authorized a bundled credential for direct API use.
val apiCredential = providers.environmentVariable("HITEL_PHOTO_OPENAI_API_KEY")
val generateConnection by tasks.registering {
    val destination = layout.buildDirectory.dir("generated/ssai-connection")
    outputs.dir(destination)
    outputs.upToDateWhen { false }
    outputs.cacheIf { false }
    doLast {
        val key = apiCredential.orNull?.trim().orEmpty()
        check(key.isNotBlank() && key.none { it.isWhitespace() }) {
            "HITEL_PHOTO_OPENAI_API_KEY is unavailable in the build environment"
        }
        destination.get().file("ssai-api-key.txt").asFile.apply {
            parentFile.mkdirs()
            writeText(key)
        }
    }
}
val prepareCharacter by tasks.registering {
    val dest=layout.buildDirectory.file("generated/ssai-media/ssam-v5.riv")
    val checksum="e421c0e77e85db94e0c2e181d9f803f86b33a3cd3d1ccb3df5fd617337fa8fe5"
    outputs.file(dest)
    inputs.property("sha256",checksum)
    doLast {
        val file=dest.get().asFile
        file.parentFile.mkdirs()
        val url=URI("https://lyonbegin.github.io/hitel-room/education/ssam-demo/ssam-assets/ssam-v5.riv")
        val bytes=url.toURL().openConnection().apply{connectTimeout=15000; readTimeout=30000}.getInputStream().use{it.readBytes()}
        check(MessageDigest.getInstance("SHA-256").digest(bytes).joinToString(""){"%02x".format(it)}==checksum)
        file.writeBytes(bytes)
    }
}
tasks.named("preBuild").configure { dependsOn(preparePhotos, generateConnection, prepareCharacter, voiceEngine, faceEngine) }
dependencies {
    implementation(platform("androidx.compose:compose-bom:2026.09.00"))
    implementation("androidx.compose.material3:material3")
    implementation("androidx.compose.material:material-icons-extended:1.7.8")
    implementation("androidx.activity:activity-compose:1.13.0")
    implementation("androidx.lifecycle:lifecycle-viewmodel-compose:2.11.1")
    implementation("androidx.lifecycle:lifecycle-runtime-compose:2.11.1")
    implementation("app.rive:rive-android:10.4.1")
    implementation("com.openui:openui-intelligent-ui:1.3.1")
    implementation("com.google.ai.edge.litertlm:litertlm-android:0.18.0")
    implementation(files(layout.buildDirectory.file("generated/voice-engine/voice.jar")).builtBy(voiceEngine))
    implementation("com.google.mediapipe:tasks-audio:1.2.0")
    implementation("com.google.mlkit:genai-common:1.0.0-beta5")
    implementation("com.google.mlkit:genai-speech-recognition:1.0.0-alpha2")
    implementation("com.google.mlkit:genai-text-to-speech:1.0.0-alpha1")
    implementation("org.apache.commons:commons-compress:1.27.1")
    implementation("androidx.documentfile:documentfile:1.0.1")
    // Face mesh for the mask; optional on the phone.
    implementation("com.google.ar:core:1.46.0")
    // Link calls: picture and sound both ways, the signals over a web socket, and the push that makes the phone ring.
    implementation("io.github.webrtc-sdk:android:150.7871.10")
    implementation("com.squareup.okhttp3:okhttp:4.12.0")
    implementation("com.google.firebase:firebase-messaging:25.0.1")
    implementation("androidx.credentials:credentials:1.5.0")
    implementation("androidx.credentials:credentials-play-services-auth:1.5.0")
    implementation("com.google.android.libraries.identity.googleid:googleid:1.1.1")
    implementation("com.google.zxing:core:3.5.3")
    implementation("com.google.code.gson:gson:2.13.2")
    implementation("com.tom-roush:pdfbox-android:2.0.27.0")
    testImplementation("junit:junit:4.13.2")
    testImplementation("org.jetbrains.kotlinx:kotlinx-coroutines-core:1.10.2")
    androidTestImplementation(platform("androidx.compose:compose-bom:2026.09.00"))
    androidTestImplementation("androidx.compose.ui:ui-test-junit4")
    androidTestImplementation("androidx.test.ext:junit:1.3.0")
    androidTestImplementation("androidx.test:runner:1.7.0")
    debugImplementation("androidx.compose.ui:ui-test-manifest")
}
