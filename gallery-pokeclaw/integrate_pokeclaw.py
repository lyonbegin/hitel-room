#!/usr/bin/env python3
"""M1-M3: import pinned PokeClaw source into the current Gallery host."""
import sys, shutil, re, xml.etree.ElementTree as ET
from pathlib import Path
gallery,poke=map(lambda s:Path(s).resolve(),sys.argv[1:3])
root=gallery/"Android/src"
app=root/"app"
mod=root/"pokeclaw"
shutil.copytree(poke/"app",mod,ignore=shutil.ignore_patterns("build",".gradle","*.jks","*.keystore"))
cat=mod/"gradle/poke.versions.toml"
cat.parent.mkdir(exist_ok=True)
shutil.copy2(poke/"gradle/libs.versions.toml",cat)
for name in ("LICENSE","NOTICE"):
    if (poke/name).exists(): shutil.copy2(poke/name,mod/name)
def edit(p,old,new):
    s=p.read_text()
    assert s.count(old)==1,(str(p),old,s.count(old))
    p.write_text(s.replace(old,new,1))
settings=root/"settings.gradle.kts"
edit(settings,"dependencyResolutionManagement {",'dependencyResolutionManagement {\n  versionCatalogs { create("pokeLibs") { from(files("pokeclaw/gradle/poke.versions.toml")) } }')
edit(settings,"    //        mavenLocal()",'    maven(url = "https://jitpack.io")\n    //        mavenLocal()')
with settings.open("a") as f: f.write('\ninclude(":pokeclaw")\n')
assert 'id("com.android.library")' in (root/"build.gradle.kts").read_text(), "Existing Gallery library plugin missing"
old=(mod/"build.gradle.kts").read_text()
deps=old[old.index("dependencies {"):old.index('tasks.register("injectBuildFingerprint")')].strip().replace("libs.","pokeLibs.").replace("litertlm-android:0.10.0","litertlm-android:0.18.1")
(mod/"build.gradle.kts").write_text('''import org.jetbrains.kotlin.gradle.dsl.JvmTarget
plugins {
    id("com.android.library")
    alias(libs.plugins.kotlin.compose)
}
android {
    namespace = "io.agents.pokeclaw"
    compileSdk { version = release(37) { minorApiLevel = 0 } }
    defaultConfig {
        minSdk = 31
        buildConfigField("String", "APPLICATION_ID", "\\\"com.google.aiedge.gallery\\\"")
        buildConfigField("String", "VERSION_NAME", "\\\"0.7.1\\\"")
        buildConfigField("int", "VERSION_CODE", "29")
        buildConfigField("String", "VERSION_INFO", "\\\"3e3641e80faa66b58c84afaef6425c33c43e032a\\\"")
        buildConfigField("String", "APP_ORIGIN", "\\\"PokeClaw by agents.io | github.com/agents-io/PokeClaw\\\"")
        buildConfigField("String", "BUILD_FINGERPRINT", "\\\"3e3641e80faa66b58c84afaef6425c33c43e032a\\\"")
        testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"
    }
    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }
    buildFeatures { buildConfig = true; compose = true }
}
kotlin {
    compilerOptions {
        jvmTarget.set(JvmTarget.JVM_17)
        freeCompilerArgs.add("-Xskip-metadata-version-check")
    }
}
'''+deps+"\n")
# AGP enables record global synthetics based on the final APK module Java language level.
# PokeClaw / LangChain4j uses Java 17; match the host Java and Kotlin targets without changing minSdk.
edit(app/"build.gradle.kts","sourceCompatibility = JavaVersion.VERSION_11","sourceCompatibility = JavaVersion.VERSION_17")
edit(app/"build.gradle.kts","targetCompatibility = JavaVersion.VERSION_11","targetCompatibility = JavaVersion.VERSION_17")
edit(app/"build.gradle.kts","JvmTarget.JVM_11","JvmTarget.JVM_17")
# Avoid observed Kotlin incremental compiler assertion while compiling the imported module.
with (root/"gradle.properties").open("a") as f:
    f.write("\nkotlin.incremental=false\n")
edit(app/"build.gradle.kts","dependencies {",'dependencies {\n  implementation(project(":pokeclaw"))')
edit(app/"build.gradle.kts","  buildFeatures {",'  packaging { resources { excludes += setOf("META-INF/DEPENDENCIES", "META-INF/LICENSE", "META-INF/LICENSE.txt", "META-INF/NOTICE", "META-INF/NOTICE.txt"); merges += "META-INF/services/**" } }\n  buildFeatures {')
# Explicitly retain the host Application, launcher and resource/provider identities.
manifest=mod/"src/main/AndroidManifest.xml"
A="{http://schemas.android.com/apk/res/android}"
ET.register_namespace("android",A[1:-1])
ET.register_namespace("tools","http://schemas.android.com/tools")
tree=ET.parse(manifest)
m=tree.getroot()
a=m.find("application")
a.attrib.clear()
for c in a:
    n=c.get(A+"name","")
    if n.startswith("."):
        n="io.agents.pokeclaw"+n
        c.set(A+"name",n)
    if c.tag=="activity":
        if not c.get(A+"theme"): c.set(A+"theme","@style/Theme.PokeClaw")
        if n.endswith(".SplashActivity"):
            for filt in list(c.findall("intent-filter")):
                if any(e.get(A+"name")=="android.intent.category.LAUNCHER" for e in filt.findall("category")): c.remove(filt)
            c.set(A+"exported","false")
    if n.endswith((".ExternalAutomationActivity",".ExternalAutomationReceiver",".DebugTaskReceiver",".TaskTriggerReceiver")):
        c.set(A+"permission","com.google.aiedge.gallery.permission.POKECLAW_AUTOMATION")
    if c.tag=="provider" and n=="androidx.core.content.FileProvider":
        c.set(A+"name","io.agents.pokeclaw.PokeClawFileProvider")
        for md in c.findall("meta-data"):
            if md.get(A+"resource")=="@xml/file_paths": md.set(A+"resource","@xml/pokeclaw_file_paths")
m.insert(0,ET.Element("permission",{A+"name":"com.google.aiedge.gallery.permission.POKECLAW_AUTOMATION",A+"protectionLevel":"signature"}))
res=mod/"src/main/res"
if (res/"xml/file_paths.xml").exists(): (res/"xml/file_paths.xml").rename(res/"xml/pokeclaw_file_paths.xml")
tree.write(manifest,encoding="utf-8",xml_declaration=True)
pk=mod/"src/main/java/io/agents/pokeclaw"
(pk/"PokeClawFileProvider.kt").write_text("package io.agents.pokeclaw\nclass PokeClawFileProvider : androidx.core.content.FileProvider()\n")
# Inheritance keeps the existing typed ClawApplication.instance and BaseApp ViewModelStore.
# Only GalleryApplication is registered in AndroidManifest, and initializes Claw after its own setup.
claw=pk/"ClawApplication.kt"
edit(claw,"class ClawApplication : BaseApp()","open class ClawApplication : BaseApp()")
edit(claw,"        super.onCreate()\n        AppCapabilityCoordinator.markProcessStart()",'''        super.onCreate()
    }
    private var pokeInitialized = false
    @Synchronized
    fun initializePokeClaw() {
        if (pokeInitialized) return
        AppCapabilityCoordinator.markProcessStart()''')
edit(claw,"        appViewModelInstance.initCommon()",'''        appViewModelInstance.initCommon()
        pokeInitialized = true
        android.util.Log.i("HITEL_POKECLAW", "POKECLAW_INIT_PASS")''')
gpk=app/"src/main/java/com/google/ai/edge/gallery"
ga=gpk/"GalleryApplication.kt"
edit(ga,"class GalleryApplication : Application()","class GalleryApplication : io.agents.pokeclaw.ClawApplication()")
edit(ga,"    firebaseAnalytics?.setAnalyticsCollectionEnabled(dataStoreRepository.readFirebaseAnalytics())",'''    firebaseAnalytics?.setAnalyticsCollectionEnabled(dataStoreRepository.readFirebaseAnalytics())
    runCatching { initializePokeClaw() }.onFailure {
      android.util.Log.e("HITEL_POKECLAW", "POKECLAW_INIT_FAIL", it)
    }''')
taskdir=gpk/"customtasks/pokeclaw"
taskdir.mkdir(parents=True)
(taskdir/"PokeClawTask.kt").write_text('''package com.google.ai.edge.gallery.customtasks.pokeclaw
import android.content.Context
import android.content.Intent
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.TextFields
import androidx.compose.material3.Button
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.platform.LocalContext
import com.google.ai.edge.gallery.customtasks.common.CustomTask
import com.google.ai.edge.gallery.data.CategoryInfo
import com.google.ai.edge.gallery.data.Model
import com.google.ai.edge.gallery.data.Task
import com.google.ai.edge.litertlm.Contents
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import dagger.multibindings.IntoSet
import kotlinx.coroutines.CoroutineScope
import io.agents.pokeclaw.ui.chat.ComposeChatActivity
class PokeClawTask : CustomTask {
  override val task = Task(id = ID, label = "PokeClaw Agent",
    category = CategoryInfo(id = "pokeclaw", label = "PokeClaw"),
    icon = Icons.Outlined.TextFields, description = "On-device agent, tools, skills and chat",
    shortDescription = "Agent and phone actions", models = mutableListOf())
  override fun initializeModelFn(context: Context, coroutineScope: CoroutineScope, model: Model,
    systemInstruction: Contents?, onDone: (String) -> Unit) = onDone("")
  override fun cleanUpModelFn(context: Context, coroutineScope: CoroutineScope, model: Model,
    onDone: () -> Unit) = onDone()
  @Composable override fun MainScreen(data: Any) {
    val context = LocalContext.current
    Button(onClick = { open(context) }) { Text("Open PokeClaw") }
  }
  companion object {
    const val ID = "hitel_pokeclaw"
    fun open(context: Context) {
      runCatching {
        (context.applicationContext as io.agents.pokeclaw.ClawApplication).initializePokeClaw()
        context.startActivity(Intent(context, ComposeChatActivity::class.java))
        android.util.Log.i("HITEL_POKECLAW", "POKECLAW_ENTRY_REQUEST")
      }.onFailure {
        android.util.Log.e("HITEL_POKECLAW", "POKECLAW_ENTRY_FAIL", it)
        android.widget.Toast.makeText(context, it.message ?: "PokeClaw initialization failed", android.widget.Toast.LENGTH_LONG).show()
      }
    }
  }
}
@Module
@InstallIn(SingletonComponent::class)
object PokeClawTaskModule {
  @Provides @IntoSet fun providePokeClawTask(): CustomTask = PokeClawTask()
}
''')
nav=gpk/"ui/navigation/GalleryNavGraph.kt"
edit(nav,"  val lifecycleOwner = LocalLifecycleOwner.current","  val pokeContext = androidx.compose.ui.platform.LocalContext.current\n  val lifecycleOwner = LocalLifecycleOwner.current")
edit(nav,"          pickedTask = task\n          enableModelListAnimation = true\n          navController.navigate(ROUTE_MODEL_LIST)",'''          if (task.id == com.google.ai.edge.gallery.customtasks.pokeclaw.PokeClawTask.ID) {
            com.google.ai.edge.gallery.customtasks.pokeclaw.PokeClawTask.open(pokeContext)
          } else {
            pickedTask = task
            enableModelListAnimation = true
            navController.navigate(ROUTE_MODEL_LIST)
          }''')
home=gpk/"ui/home/HomeScreen.kt"
edit(home,"  val tasks = uiState.tasks",'''  val tasks = uiState.tasks.let { all ->
    if (all.any { it.id == com.google.ai.edge.gallery.customtasks.pokeclaw.PokeClawTask.ID }) all
    else all + modelManagerViewModel.getActiveCustomTasks()
      .filter { it.task.id == com.google.ai.edge.gallery.customtasks.pokeclaw.PokeClawTask.ID }.map { it.task }
  }''')
def resource_keys(base):
    keys=set()
    for p in base.glob("*/*"):
        if not p.is_file(): continue
        kind=p.parent.name.split("-")[0]
        if kind=="values":
            try:
                for e in ET.parse(p).getroot():
                    n=e.get("name")
                    if n: keys.add((e.get("type",e.tag),n))
            except ET.ParseError: pass
        else: keys.add((kind,p.name.split(".")[0]))
    return keys
collisions=sorted(resource_keys(app/"src/main/res") & resource_keys(res))
for kind,name in collisions:
    print("RESOURCE_COLLISION",kind,name)
    assert kind in ("mipmap","string","xml"), ("Unreviewed resource collision",kind,name)
    renamed="hitel_poke_"+name
    for p in list(res.glob("*/*")):
        if not p.is_file(): continue
        if p.parent.name.split("-")[0]==kind and kind!="string" and p.name.split(".")[0]==name:
            p=p.rename(p.with_name(renamed+p.name[len(name):]))
        if p.suffix==".xml":
            content=p.read_text()
            content=re.sub(r"(@"+kind+r"/)"+re.escape(name)+r"(?![\w.])",lambda m:m[1]+renamed,content)
            if kind=="string":
                content=re.sub(r'(<string\b[^>]*\bname\s*=\s*")'+re.escape(name)+r'"',lambda m:m[1]+renamed+'"',content)
            p.write_text(content)
    for p in (mod/"src").rglob("*"):
        if p.is_file() and p.suffix in (".kt",".java"):
            content=p.read_text()
            content=re.sub(r"\bR\."+kind+r"\."+re.escape(name)+r"(?!\w)","R."+kind+"."+renamed,content)
            p.write_text(content)
    content=manifest.read_text()
    content=re.sub(r"(@"+kind+r"/)"+re.escape(name)+r"(?![\w.])",lambda m:m[1]+renamed,content)
    manifest.write_text(content)
assert not (resource_keys(app/"src/main/res") & resource_keys(res)), "Remaining Gallery/PokeClaw resource collisions"
print("RESOURCE_COLLISIONS_RESOLVED",len(collisions))
print("POKECLAW_M1_M3_PATCH_APPLIED")
