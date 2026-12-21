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
        minSdk = 26
        targetSdk = 36
        versionCode = 4
        versionName = "0.1.3-native"
        testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"
    }
    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }
    sourceSets["main"].assets.srcDir(layout.buildDirectory.dir("generated/ssai-media").get().asFile)
    sourceSets["main"].assets.srcDir(layout.buildDirectory.dir("generated/ssai-connection").get().asFile)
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
tasks.named("preBuild").configure { dependsOn(preparePhotos, generateConnection) }
dependencies {
    implementation(platform("androidx.compose:compose-bom:2026.09.00"))
    implementation("androidx.compose.material3:material3")
    implementation("androidx.compose.material:material-icons-extended:1.7.8")
    implementation("androidx.activity:activity-compose:1.13.0")
    implementation("androidx.lifecycle:lifecycle-viewmodel-compose:2.11.1")
    implementation("androidx.lifecycle:lifecycle-runtime-compose:2.11.1")
    implementation("app.rive:rive-android:10.4.1")
    implementation("com.openui:openui-intelligent-ui:1.3.1")
    implementation("com.google.code.gson:gson:2.13.2")
    implementation("com.tom-roush:pdfbox-android:2.0.27.0")
    testImplementation("junit:junit:4.13.2")
    androidTestImplementation(platform("androidx.compose:compose-bom:2026.09.00"))
    androidTestImplementation("androidx.compose.ui:ui-test-junit4")
    androidTestImplementation("androidx.test.ext:junit:1.3.0")
    androidTestImplementation("androidx.test:runner:1.7.0")
    debugImplementation("androidx.compose.ui:ui-test-manifest")
}
