import java.net.URI
import java.security.MessageDigest
plugins {
    id("com.android.application")
    id("org.jetbrains.kotlin.plugin.compose")
    id("com.openui")
}
android {
    namespace = "com.hitel.ssam"
    compileSdk { version = release(37) { minorApiLevel = 0 } }
    defaultConfig {
        applicationId = "com.hitel.ssam"
        minSdk = 26
        targetSdk = 36
        versionCode = 19
        versionName = "0.10.0-reader"
        // -PssamSide=true이면 기존 쌤과 나란히 설치되는 앱으로 만든다
        val side = providers.gradleProperty("ssamSide").orNull == "true"
        if (side) applicationIdSuffix = ".reader"
        manifestPlaceholders["appLabel"] = if (side) "쌤 0.5" else "쌤"
        ndk { abiFilters += listOf("arm64-v8a","armeabi-v7a","x86_64") }
        testInstrumentationRunner = "com.hitel.ssam.SsamRunner"
    }
    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }
    packaging {
        jniLibs {
            pickFirsts += "**/libc++_shared.so"
            // Google이 이미 정리해 배포한 라이브러리라 그대로 넣는다
            keepDebugSymbols += "**/liblitertlm_jni.so"
        }
    }
    sourceSets["main"].assets.srcDir(layout.buildDirectory.dir("generated/education").get().asFile)
    sourceSets["main"].assets.srcDir(layout.buildDirectory.dir("generated/connection").get().asFile)
}
// Maven에 없는 공식 Sherpa-ONNX 라이브러리를 고정된 값과 대조해 받는다
val sherpa = file("libs/sherpa-onnx-2.0.3.aar").also { f ->
    fun sha() = MessageDigest.getInstance("SHA-256").digest(f.readBytes()).joinToString("") { "%02x".format(it) }
    val want = "4c766e2e74c9d33d595338c21fe3b305c73ba45d47e96a235675c33142a2ec50"
    if (!f.exists() || sha() != want) {
        f.parentFile.mkdirs()
        URI("https://github.com/k2-fsa/sherpa-onnx/releases/download/v2.0.3/sherpa-onnx-2.0.3.aar").toURL().openStream().use { input -> f.outputStream().use { input.copyTo(it) } }
        check(sha() == want) { "sherpa-onnx checksum mismatch" }
    }
}
val educationAssets by tasks.registering(Exec::class) {
    workingDir(rootProject.projectDir)
    val dest=layout.buildDirectory.dir("generated/education")
    inputs.files(rootProject.file("prepare.mjs"), rootProject.file("covers"), rootProject.file("books.json"), rootProject.file("../../tools/education-photo-openui/official/tutor-questions.json"))
    inputs.dir(rootProject.file("../../tools/education-ssam-a2ui/home-review"))
    outputs.dir(dest)
    commandLine("node","prepare.mjs",dest.get().asFile.absolutePath)
}
// 싸이와 같은 방식: 빌드 환경의 키를 기본값으로 넣는다. 없으면 빈 값으로 빌드하고 앱에서 직접 넣는다
val apiCredential = providers.environmentVariable("HITEL_PHOTO_OPENAI_API_KEY")
val generateConnection by tasks.registering {
    val destination = layout.buildDirectory.dir("generated/connection")
    outputs.dir(destination)
    outputs.upToDateWhen { false }
    outputs.cacheIf { false }
    doLast {
        destination.get().file("ssam-api-key.txt").asFile.apply { parentFile.mkdirs(); writeText(apiCredential.orNull?.trim().orEmpty()) }
    }
}
tasks.named("preBuild").configure { dependsOn(educationAssets, generateConnection) }
dependencies {
    implementation(platform("androidx.compose:compose-bom:2026.09.00"))
    implementation("androidx.compose.material3:material3")
    implementation("androidx.compose.material:material-icons-extended:1.7.8")
    implementation("androidx.activity:activity-compose:1.13.0")
    implementation("androidx.lifecycle:lifecycle-viewmodel-compose:2.11.1")
    implementation("androidx.lifecycle:lifecycle-runtime-compose:2.11.1")
    implementation("com.openui:openui-intelligent-ui:1.3.1")
    implementation("com.google.code.gson:gson:2.13.2")
    implementation(files(sherpa))
    implementation("com.google.ai.edge.litertlm:litertlm-android:0.18.0")
    implementation("org.apache.commons:commons-compress:1.27.1")
    implementation("org.jsoup:jsoup:1.18.3")
    implementation("com.google.mlkit:text-recognition-korean:16.0.1")
    implementation("com.tom-roush:pdfbox-android:2.0.27.0")
    implementation("app.rive:rive-android:11.17.2")
    testImplementation("junit:junit:4.13.2")
    androidTestImplementation(platform("androidx.compose:compose-bom:2026.09.00"))
    androidTestImplementation("androidx.compose.ui:ui-test-junit4")
    androidTestImplementation("androidx.test.ext:junit:1.3.0")
    androidTestImplementation("androidx.test:runner:1.7.0")
    debugImplementation("androidx.compose.ui:ui-test-manifest")
}
