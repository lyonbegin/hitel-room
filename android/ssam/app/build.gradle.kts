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
        versionCode = 12
        versionName = "0.4.0-reader"
        testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"
    }
    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }
    sourceSets["main"].assets.srcDir(layout.buildDirectory.dir("generated/education").get().asFile)
}
val educationAssets by tasks.registering(Exec::class) {
    workingDir(rootProject.projectDir)
    val dest=layout.buildDirectory.dir("generated/education")
    inputs.files(rootProject.file("prepare.mjs"), rootProject.file("covers"), rootProject.file("books.json"), rootProject.file("../../tools/education-photo-openui/official/tutor-questions.json"))
    inputs.dir(rootProject.file("../../tools/education-ssam-a2ui/home-review"))
    outputs.dir(dest)
    commandLine("node","prepare.mjs",dest.get().asFile.absolutePath)
}
tasks.named("preBuild").configure { dependsOn(educationAssets) }
dependencies {
    implementation(platform("androidx.compose:compose-bom:2026.09.00"))
    implementation("androidx.compose.material3:material3")
    implementation("androidx.compose.material:material-icons-extended:1.7.8")
    implementation("androidx.activity:activity-compose:1.13.0")
    implementation("androidx.lifecycle:lifecycle-viewmodel-compose:2.11.1")
    implementation("androidx.lifecycle:lifecycle-runtime-compose:2.11.1")
    implementation("com.openui:openui-intelligent-ui:1.3.1")
    implementation("com.google.code.gson:gson:2.13.2")
    implementation("com.tom-roush:pdfbox-android:2.0.27.0")
    implementation("app.rive:rive-android:11.17.2")
    testImplementation("junit:junit:4.13.2")
    androidTestImplementation(platform("androidx.compose:compose-bom:2026.09.00"))
    androidTestImplementation("androidx.compose.ui:ui-test-junit4")
    androidTestImplementation("androidx.test.ext:junit:1.3.0")
    androidTestImplementation("androidx.test:runner:1.7.0")
    debugImplementation("androidx.compose.ui:ui-test-manifest")
}
