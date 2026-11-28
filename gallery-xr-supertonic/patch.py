from pathlib import Path
import json, sys, shutil
root=Path(sys.argv[1])
base=root/"Android/src/app/src/main/java/com/google/ai/edge/gallery"
here=Path(__file__).resolve().parent
def replace(path, old, new):
    p=base/path
    s=p.read_text()
    assert s.count(old)==1,(str(p),s.count(old),old)
    p.write_text(s.replace(old,new,1))
def insert(path, marker, addition):
    replace(path,marker,addition+marker)
# ASR must stay byte-identical to pinned Google upstream. Do not set a global Korean default.
assert 'const val LANGUAGE_CODE = "en-US"' in (base/"services/asr/AsrModelMetadata.kt").read_text()
insert("data/ModelEnums.kt",'  @SerializedName("mlkit_asr")','''  @SerializedName("sherpa_onnx")
  SHERPA_ONNX(
    downloadsViaRepository = false,
    autoDownloadsOnStartup = false,
    supportsTopLevelDownload = true,
    supportsDelete = true,
    installsLanguagePacks = false,
  ),
''')
replace("services/tts/TtsEngineType.kt","  MEDIAPIPE,","  MEDIAPIPE,\n  SUPERTONIC,")
insert("services/tts/TtsConstants.kt","  /** Backward-compatible legacy alias.",'  const val SHERPA_SUPERTONIC_3 = "sherpa_supertonic_3"\n\n')
insert("services/tts/TtsModule.kt","  companion object {",'''  @Binds
  @IntoMap
  @RuntimeTypeKey(RuntimeType.SHERPA_ONNX)
  abstract fun bindSupertonicDownloader(downloader: MlKitTtsModelDownloader): ModelDownloader

''')
insert("services/tts/TtsModule.kt","    /** Provides the central",'''    @Provides
    @Singleton
    @IntoMap
    @TtsEngineKey(TtsEngineType.SUPERTONIC)
    fun provideSupertonicTtsEngine(@ApplicationContext context: Context): TtsService =
      SupertonicTtsEngine(context)

''')
replace("services/tts/TtsModelRegistry.kt","it.modelType == ModelType.TTS && it.backendSpec.runtimeType == RuntimeType.LITERT_LM","it.modelType == ModelType.TTS && it.backendSpec.runtimeType in setOf(RuntimeType.LITERT_LM, RuntimeType.SHERPA_ONNX)")
langs="ko-KR en-US ja-JP fr-FR es-ES de-DE pt-BR it-IT hi-IN id-ID ar-SA ru-RU nl-NL pl-PL tr-TR da-DK sv-SE fi-FI cs-CZ bg-BG el-GR et-EE hr-HR hu-HU lt-LT lv-LV ro-RO sk-SK sl-SI uk-UA vi-VN".split()
model=dict(name="Supertonic 3 (TTS)",modelId="hitel/supertonic-3-int8",modelFile="sherpa-onnx-supertonic-3-tts-int8-2026-05-11.tar.bz2",commitHash="2026-05-11",description="Offline multilingual Supertonic 3 INT8 (Sherpa-ONNX).",sizeInBytes=128774318,minDeviceMemoryInGb=4,modelType="tts",runtimeType="sherpa_onnx",taskTypes=[],url="https://github.com/k2-fsa/sherpa-onnx/releases/download/tts-models/sherpa-onnx-supertonic-3-tts-int8-2026-05-11.tar.bz2",ttsConfig=dict(engineModelId="sherpa_supertonic_3",defaultVoice="0",languages=langs))
# Overlay only; do not replace Google's remote allowlist or modify existing device gates.
replace("ui/modelmanager/ModelManagerViewModel.kt","for (allowedModel in modelAllowlist.models) {",'''val supertonic = Gson().fromJson(
          """'''+json.dumps(model,ensure_ascii=False,separators=(",",":"))+'''""",
          com.google.ai.edge.gallery.data.AllowedModel::class.java,
        )
        for (allowedModel in modelAllowlist.models.filterNot { it.name == supertonic.name } + supertonic) {''')
insert("data/supplementary/SupplementarySpeechModelRepository.kt","    // File-backed LiteRT models.",'''    if (model.backendSpec.runtimeType == RuntimeType.SHERPA_ONNX) {
      return if (com.google.ai.edge.gallery.services.tts.SupertonicTtsEngine.installed(context)) {
        SpeechModelState.Ready(voices = extractVoicesForModel(model))
      } else {
        SpeechModelState.Downloadable(totalBytes = model.downloadInfo.totalBytes)
      }
    }

''')
# Existing generic HUD uses a neutral label until new engine icon/enum is added;
# don't mislabel it as Kokoro or platform. Voice IDs are explicit, provisional.
insert("customtasks/xrlanguageteacher/models/XrLanguageTeacherPersonaVoices.kt","      TtsModelIdentifier.MEDIAPIPE_POCKET_TTS_100M to POCKET_TTS,",'''      TtsModelIdentifier.SHERPA_SUPERTONIC_3 to PersonaVoiceTable(
        defaultVoices = mapOf(
          CharacterPersona.BUDDY to "0",
          CharacterPersona.NERDY to "1",
          CharacterPersona.SECRET_AGENT to "2",
          CharacterPersona.WIZARD to "3",
        ),
      ),
''')
shutil.copy2(here/"SupertonicTtsEngine.kt",base/"services/tts/SupertonicTtsEngine.kt")
# Only add dependency; do not replace upstream libraries.
gradle=root/"Android/src/app/build.gradle.kts"
s=gradle.read_text()
assert s.count("dependencies {")==1
gradle.write_text(s.replace("dependencies {",'''dependencies {
  implementation(files("libs/sherpa-onnx-2.0.3.aar"))
  implementation("org.apache.commons:commons-compress:1.27.1")
''',1))
# Add a real instrumentation test (runs the very same engine used by XR).
test=root/"Android/src/app/src/androidTest/java/com/google/ai/edge/gallery/services/tts/SupertonicDeviceTest.kt"
test.parent.mkdir(parents=True,exist_ok=True)
test.write_text('''package com.google.ai.edge.gallery.services.tts

import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.flow.collect
import org.junit.Test
import org.junit.runner.RunWith
import org.junit.Assert.*
import java.io.File

@RunWith(AndroidJUnit4::class)
class SupertonicDeviceTest {
  @Test fun koreanAndEnglish() = runBlocking {
    val context=InstrumentationRegistry.getInstrumentation().targetContext
    val engine=SupertonicTtsEngine(context)
    try {
      engine.downloadModel(SupertonicTtsEngine.ID,SupertonicTtsEngine.SIZE).collect {}
      assertTrue(SupertonicTtsEngine.installed(context))
      for ((locale,text) in listOf("ko-KR" to "안녕하세요. 한국어 음성 합성 시험입니다.", "en-US" to "Hello. This is an English speech synthesis test.")) {
        val cfg=TtsConfig(modelId=SupertonicTtsEngine.ID,languageCode=locale,voiceId="0")
        engine.prepare(cfg)
        val file=File(context.filesDir,"supertonic-test-"+locale+".pcm")
        file.outputStream().use { output ->
          (engine.synthesize(text,cfg) as TtsOutput.AudioStream).flow.collect { output.write(it) }
        }
        assertTrue("PCM length",file.length()>24000)
        assertTrue("PCM nonzero",file.readBytes().any { it.toInt()!=0 })
      }
    } finally { engine.release() }
  }
}
''')

# Add the actual XR HUD engine label instead of inheriting the previous selected engine's label.
replace("customtasks/xrlanguageteacher/models/XrLanguageTeacherEducationalCards.kt","  POCKET_TTS;","  POCKET_TTS,\n  SUPERTONIC_TTS;")
insert("customtasks/xrlanguageteacher/services/XrLanguageTeacherTtsEngineManager.kt","    TtsModelIdentifier.isSystemEngine(modelId) -> SpeechEngine.PLATFORM_TTS",'    modelId == TtsModelIdentifier.SHERPA_SUPERTONIC_3 -> SpeechEngine.SUPERTONIC_TTS\n')
insert("customtasks/xrlanguageteacher/views/cameraview/XrLanguageTeacherSettingsButton.kt","      SpeechEngine.POCKET_TTS -> stringResource(R.string.xrteacher_engine_pocket_tts)",'      SpeechEngine.SUPERTONIC_TTS -> "Supertonic 3"\n')
# A status query must not reset a live Supertonic download to NOT_DOWNLOADED.
# Keep the progress path for the new engine isolated from Google's ML Kit engine.
insert("services/tts/TtsModelDownloader.kt","    val availability =\n      try {\n        ttsServiceProvider.service(forModelId = engineId).checkModelAvailability(engineId)",'''    if (engineId == SupertonicTtsEngine.ID &&
      activeDownloadJobs[engineId]?.isActive == true &&
      ttsServiceProvider.serviceOrNull(engineId)?.checkModelAvailability(engineId) != TtsModelAvailability.Downloaded) {
      return ModelDownloadStatus(
        status = ModelDownloadStatusType.IN_PROGRESS,
        totalBytes = model.downloadInfo.totalBytes,
      )
    }

''')
# Actual application component access, debug/test only; no extra release UI.
entry=root/"Android/src/app/src/debug/java/com/google/ai/edge/gallery/services/tts/SupertonicQaEntryPoint.kt"
entry.parent.mkdir(parents=True,exist_ok=True)
entry.write_text('''package com.google.ai.edge.gallery.services.tts

import dagger.hilt.EntryPoint
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import com.google.ai.edge.gallery.data.ModelDownloader
import com.google.ai.edge.gallery.data.RuntimeType

@EntryPoint
@InstallIn(SingletonComponent::class)
interface SupertonicQaEntryPoint {
  fun ttsServiceProvider(): TtsServiceProvider
  fun modelDownloaders(): Map<RuntimeType, @JvmSuppressWildcards ModelDownloader>
}
''')
s=test.read_text()
s=s.replace("import kotlinx.coroutines.runBlocking",'''import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.withTimeout
import com.google.ai.edge.gallery.data.AllowedModel
import com.google.ai.edge.gallery.data.RuntimeType
import com.google.ai.edge.gallery.data.ModelDownloadStatusType
import com.google.ai.edge.gallery.customtasks.xrlanguageteacher.models.XR_LANGUAGE_TEACHER_MODEL_SELECTION_CONFIG
import com.google.ai.edge.gallery.data.ModelSelectionTarget
import com.google.gson.Gson
import dagger.hilt.android.EntryPointAccessors''')
s=s.replace("    val engine=SupertonicTtsEngine(context)",'''    val qa=EntryPointAccessors.fromApplication(context.applicationContext,SupertonicQaEntryPoint::class.java)
    val provider=qa.ttsServiceProvider()
    val engine=provider.serviceOrNull(SupertonicTtsEngine.ID) as SupertonicTtsEngine
    assertTrue(provider.availableModels.any { it.modelId==TtsModelIdentifier.MEDIAPIPE_KOKORO_82M })
    assertTrue(provider.availableModels.any { it.modelId==TtsModelIdentifier.MEDIAPIPE_POCKET_TTS_100M })
    val model=checkNotNull(Gson().fromJson("""'''+json.dumps(model,separators=(",",":"))+'''""",AllowedModel::class.java).toModel())
    val xr=XR_LANGUAGE_TEACHER_MODEL_SELECTION_CONFIG
    assertTrue(xr.sections.single { it.target==ModelSelectionTarget.TTS_MODEL }.modelFilter(model))
    assertTrue(xr.speechLanguageOverlap!!.invoke(listOf("ko-KR","en-US"),model.ttsProfile!!.languages).shared.contains("ko-KR"))
    val downloader=qa.modelDownloaders().getValue(RuntimeType.SHERPA_ONNX)''')
s=s.replace("      engine.downloadModel(SupertonicTtsEngine.ID,SupertonicTtsEngine.SIZE).collect {}",'''      val completed=CompletableDeferred<com.google.ai.edge.gallery.data.ModelDownloadStatus>()
      downloader.download(null,model,false) { _,status ->
        if(status.status==ModelDownloadStatusType.SUCCEEDED || status.status==ModelDownloadStatusType.FAILED) {
          completed.complete(status)
        }
      }
      val terminal=withTimeout(480000) { completed.await() }
      assertEquals(terminal.errorMessage,ModelDownloadStatusType.SUCCEEDED,terminal.status)
      assertEquals(ModelDownloadStatusType.SUCCEEDED,downloader.queryStatus(model).status)
      android.util.Log.i("HITEL_SUPERTONIC","XR_FILTER_KO_AND_HILT_DOWNLOADER_PASS")''')
test.write_text(s)

# Only augment the selected Basic ASR card. Keep Google ASR gates and service byte-identical.
card = "ui/common/modelitem/ModelRadioItem.kt"
insert(card, "import androidx.compose.animation.AnimatedContent", """import android.content.Context
import android.content.Intent
import android.net.Uri
import android.provider.DocumentsContract
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import android.net.ConnectivityManager
import android.net.NetworkCapabilities
import android.provider.Settings
import android.util.Log
import androidx.compose.material3.TextButton
import androidx.compose.material3.Checkbox
import kotlinx.coroutines.ensureActive
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.google.ai.edge.gallery.services.asr.AsrEngineType
import com.google.ai.edge.gallery.services.asr.AsrModelRegistry
import com.google.ai.edge.gallery.ui.modelmanager.downloadLanguagePack
import com.google.ai.edge.gallery.ui.modelmanager.refreshLanguagePackStatuses
""")
insert(card, "      // Explain why the model can't be used.", """      if (selected && selectable && modelManagerViewModel != null &&
        AsrModelRegistry.engineTypeForModelId(model.modelId) == AsrEngineType.MLKIT_BASIC) {
        HitelBasicPackPanel(model, modelManagerViewModel)
      }
      if (selected && model.modelId == "hitel_soda_local") {
        val context = LocalContext.current
        val prefs = remember(context) { context.getSharedPreferences("hitel_soda_source", Context.MODE_PRIVATE) }
        HitelSodaLocalPanel(prefs)
      }

""")
p = base/card
p.write_text(p.read_text() + """
private data class HitelSodaPack(val locale: String, val version: String, val name: String, val uri: Uri)
private data class HitelSodaExpected(val bytes: Long, val sha1: String)
private val hitelSodaKnown = mapOf(
  "soda-ko-KR-v5072.zip" to HitelSodaExpected(93639000L, "58DEECE081FD89EE928BA6BD705B6878BE6BD395"),
  "soda-en-US-v3072.zip" to HitelSodaExpected(62065000L, "F8745C8DBBDAE1E77A9A9E7BAF378CBC78B7BB2A"),
)
private val hitelSodaName = Regex("soda-([A-Za-z]{2,3}(?:-[A-Za-z0-9]{2,8})+)-v([0-9]+)[.]zip", RegexOption.IGNORE_CASE)

private fun hitelListSodaPacks(context: Context, tree: Uri): List<HitelSodaPack> {
  val resolver = context.contentResolver
  val children = DocumentsContract.buildChildDocumentsUriUsingTree(tree, DocumentsContract.getTreeDocumentId(tree))
  val columns = arrayOf(DocumentsContract.Document.COLUMN_DOCUMENT_ID, DocumentsContract.Document.COLUMN_DISPLAY_NAME)
  val result = mutableListOf<HitelSodaPack>()
  resolver.query(children, columns, null, null, null)?.use { cursor ->
    while (cursor.moveToNext()) {
      val name = cursor.getString(1) ?: continue
      val match = hitelSodaName.matchEntire(name) ?: continue
      val locale = Locale.forLanguageTag(match.groupValues[1]).toLanguageTag()
      if (locale == "und") continue
      result.add(HitelSodaPack(locale, match.groupValues[2], name,
        DocumentsContract.buildDocumentUriUsingTree(tree, cursor.getString(0))))
    }
  } ?: error("Cannot read selected folder")
  return result.sortedWith(compareBy({ it.locale }, { it.name }))
}

@Composable
private fun HitelSodaLocalPanel(prefs: android.content.SharedPreferences) {
  val context = LocalContext.current
  var folder by remember { mutableStateOf(prefs.getString("folder", null)) }
  var refresh by remember { mutableStateOf(0) }
  var verify by remember { mutableStateOf(0) }
  var error by remember { mutableStateOf("") }
  var scanning by remember { mutableStateOf(false) }
  var packs by remember { mutableStateOf<List<HitelSodaPack>>(emptyList()) }
  var checked by remember { mutableStateOf(prefs.getStringSet("checked_models", emptySet())?.toSet() ?: emptySet()) }
  var results by remember { mutableStateOf<Map<String, String>>(emptyMap()) }
  val picker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocumentTree()) { uri ->
    if (uri != null) {
      try {
        context.contentResolver.takePersistableUriPermission(uri, Intent.FLAG_GRANT_READ_URI_PERMISSION)
        val old = folder
        folder = uri.toString()
        if (old != folder) {
          checked = emptySet()
          prefs.edit().remove("checked_models").apply()
        }
        prefs.edit().putString("folder", folder).apply()
        if (old != null && old != folder) {
          try {
            context.contentResolver.releasePersistableUriPermission(Uri.parse(old), Intent.FLAG_GRANT_READ_URI_PERMISSION)
          } catch (_: Exception) { }
        }
        error = ""
        refresh++
        Log.i("HITEL_SODA_LOCAL", "FOLDER_SELECTED")
      } catch (e: Exception) {
        error = "Folder permission failed: " + (e.message ?: e.javaClass.simpleName)
        Log.w("HITEL_SODA_LOCAL", "FOLDER_PERMISSION_FAILED", e)
      }
    }
  }
  LaunchedEffect(folder, refresh) {
    scanning = true
    results = emptyMap()
    packs = emptyList()
    error = ""
    try {
      val selected = folder
      if (selected != null) {
        packs = kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.IO) {
          hitelListSodaPacks(context, Uri.parse(selected))
        }
        checked = checked.intersect(packs.map { it.name }.toSet())
        prefs.edit().putStringSet("checked_models", checked).apply()
        Log.i("HITEL_SODA_LOCAL", "SCAN_COMPLETE packs=" + packs.size)
      }
    } catch (e: kotlinx.coroutines.CancellationException) {
      throw e
    } catch (e: Exception) {
      error = "Folder scan failed: " + (e.message ?: e.javaClass.simpleName)
      Log.w("HITEL_SODA_LOCAL", "SCAN_FAILED", e)
    } finally {
      scanning = false
    }
  }
  LaunchedEffect(folder, refresh, verify, checked, packs) {
    results = emptyMap()
    if (verify > 0 && !scanning) {
      for (pack in packs.filter { it.name in checked }) {
        results = results + (pack.name to "Checking ZIP...")
        val state = try {
          kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.IO) {
            hitelVerifySodaPack(context, pack)
          }
        } catch (e: kotlinx.coroutines.CancellationException) {
          throw e
        } catch (e: Exception) {
          Log.w("HITEL_SODA_LOCAL", "VERIFY_FAILED " + pack.locale, e)
          "Verification failed: " + (e.message ?: e.javaClass.simpleName)
        }
        results = results + (pack.name to state)
      }
    }
  }
  Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
    Text("SODA Local model folder", style = MaterialTheme.typography.titleSmall)
    Text("Select one folder containing SODA ZIP language packs. Check the languages you want to use.",
      style = MaterialTheme.typography.bodySmall)
    Text(folder ?: "No folder selected", style = MaterialTheme.typography.bodySmall)
    Row {
      TextButton(onClick = { picker.launch(null) }) { Text("Select model folder") }
      TextButton(enabled = folder != null && !scanning, onClick = { refresh++ }) { Text("Rescan") }
    }
    if (scanning) Text("Scanning folder...")
    if (!scanning && folder != null && packs.isEmpty()) Text("No SODA language ZIP files found.")
    if (packs.isNotEmpty()) {
      Text("Local languages: " + checked.size + " / " + packs.size, style = MaterialTheme.typography.titleSmall)
      Row {
        TextButton(onClick = {
          checked = packs.map { it.name }.toSet()
          prefs.edit().putStringSet("checked_models", checked).apply()
        }) { Text("Select all") }
        TextButton(onClick = {
          checked = emptySet()
          prefs.edit().putStringSet("checked_models", checked).apply()
        }) { Text("Clear all") }
      }
    }
    for (pack in packs) {
      Row(verticalAlignment = Alignment.CenterVertically) {
        Checkbox(checked = pack.name in checked, onCheckedChange = { enabled ->
          checked = if (enabled) checked + pack.name else checked - pack.name
          prefs.edit().putStringSet("checked_models", checked).apply()
          Log.i("HITEL_SODA_LOCAL", "LANGUAGE_SELECTION " + pack.locale + " v" + pack.version + " checked=" + enabled)
        })
        Column(modifier = Modifier.weight(1f)) {
          val language = Locale.forLanguageTag(pack.locale)
          Text(language.getDisplayName(Locale.getDefault()) + " (" + pack.locale + ")")
          Text(pack.name, style = MaterialTheme.typography.bodySmall)
          Text(results[pack.name] ?: "Not verified", style = MaterialTheme.typography.bodySmall)
        }
      }
    }
    TextButton(enabled = checked.isNotEmpty() && !scanning, onClick = { verify++ }) { Text("Verify selected models") }
    if (error.isNotEmpty()) Text(error, color = MaterialTheme.colorScheme.error,
      style = MaterialTheme.typography.bodySmall)
    Text("Native SODA runtime is not connected. Local recognition cannot start yet; no ML Kit fallback.",
      color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall)
  }
}

private suspend fun hitelVerifySodaPack(context: Context, pack: HitelSodaPack): String {
  val expected = hitelSodaKnown[pack.name]
  val digest = java.security.MessageDigest.getInstance("SHA-1")
  var bytes = 0L
  val input = context.contentResolver.openInputStream(pack.uri) ?: error("Cannot read ZIP")
  input.use {
    val buffer = ByteArray(65536)
    while (true) {
      kotlinx.coroutines.currentCoroutineContext().ensureActive()
      val count = it.read(buffer)
      if (count < 0) break
      bytes += count
      if (expected != null) check(bytes <= expected.bytes) { "ZIP exceeds expected size" }
      digest.update(buffer, 0, count)
    }
  }
  val hash = digest.digest().joinToString("") { "%02X".format(it.toInt() and 255) }
  if (expected != null) {
    check(bytes == expected.bytes) { "ZIP size mismatch: " + bytes }
    check(hash.equals(expected.sha1, ignoreCase = true)) { "ZIP SHA-1 mismatch" }
    Log.i("HITEL_SODA_LOCAL", "ZIP_VERIFIED " + pack.locale + " bytes=" + bytes + " sha1=" + hash)
    return "ZIP verified (runtime not connected)"
  }
  Log.i("HITEL_SODA_LOCAL", "ZIP_HASH_ONLY " + pack.locale + " bytes=" + bytes + " sha1=" + hash)
  return "Hash calculated; official checksum unknown (not verified)"
}

/** User-triggered language downloads and public settings, never a private Google Activity. */
@Composable
private fun HitelBasicPackPanel(model: Model, manager: ModelManagerViewModel) {
  val context = LocalContext.current
  val ui by manager.uiState.collectAsStateWithLifecycle()
  val tags = listOf("en-US", "ko-KR")
  var network by remember { mutableStateOf(hitelNetworkDescription(context)) }
  LaunchedEffect(model.name) {
    manager.refreshLanguagePackStatuses(model, tags)
  }
  Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
    Text("ML Kit Basic language packs", style = MaterialTheme.typography.titleSmall)
    Text(network, style = MaterialTheme.typography.bodySmall)
    for (tag in tags) {
      val status = ui.languagePackStatus[model.name]?.get(tag)
      Row(verticalAlignment = Alignment.CenterVertically) {
        Text(
          text = tag + ": " + (status?.status?.name ?: "Checking"),
          modifier = Modifier.weight(1f),
          style = MaterialTheme.typography.bodySmall,
        )
        TextButton(
          enabled = status?.status != ModelDownloadStatusType.IN_PROGRESS &&
            status?.status != ModelDownloadStatusType.SUCCEEDED &&
            status?.status != ModelDownloadStatusType.UNAVAILABLE,
          onClick = {
            network = hitelNetworkDescription(context)
            Log.i("HITEL_ASR_PACK", "DOWNLOAD_REQUEST " + tag + " " + network)
            manager.downloadLanguagePack(model, tag)
          },
        ) { Text("Download") }
      }
      if (status?.status == ModelDownloadStatusType.FAILED) {
        Text(status.errorMessage.orEmpty(), color = MaterialTheme.colorScheme.error,
          style = MaterialTheme.typography.bodySmall)
      }
    }
    if (network.contains("VPN") && network.contains("metered=true")) {
      Text("Google Speech Services may pause language downloads on this metered VPN. " +
        "Open Google app > Settings > Voice > Offline speech recognition and allow all networks, if offered.",
        style = MaterialTheme.typography.bodySmall)
    }
    Row {
      TextButton(onClick = {
        network = hitelNetworkDescription(context)
        manager.refreshLanguagePackStatuses(model, tags)
        Log.i("HITEL_ASR_PACK", "REFRESH " + network)
      }) { Text("Refresh status") }
      TextButton(onClick = {
        try {
          context.startActivity(Intent(Settings.ACTION_VOICE_INPUT_SETTINGS))
        } catch (e: Exception) {
          Log.w("HITEL_ASR_PACK", "Voice settings unavailable", e)
          context.startActivity(Intent(Settings.ACTION_SETTINGS))
        }
      }) { Text("Voice settings") }
    }
    TextButton(onClick = {
      try {
        context.startActivity(Intent(Intent.ACTION_MAIN)
          .addCategory(Intent.CATEGORY_LAUNCHER)
          .setPackage("com.google.android.googlequicksearchbox"))
      } catch (e: Exception) {
        Log.w("HITEL_ASR_PACK", "Google app unavailable", e)
        context.startActivity(Intent(Settings.ACTION_SETTINGS))
      }
    }) { Text("Open Google app") }
  }
}

private fun hitelNetworkDescription(context: Context): String {
  return try {
    val cm = context.getSystemService(ConnectivityManager::class.java)
    val caps = cm.getNetworkCapabilities(cm.activeNetwork)
    if (caps == null) "Network: disconnected"
    else {
      val transport = when {
        caps.hasTransport(NetworkCapabilities.TRANSPORT_VPN) -> "VPN"
        caps.hasTransport(NetworkCapabilities.TRANSPORT_WIFI) -> "Wi-Fi"
        caps.hasTransport(NetworkCapabilities.TRANSPORT_ETHERNET) -> "Ethernet"
        caps.hasTransport(NetworkCapabilities.TRANSPORT_CELLULAR) -> "Cellular"
        else -> "Other"
      }
      "Network: " + transport + ", metered=" + cm.isActiveNetworkMetered +
        ", validated=" + caps.hasCapability(NetworkCapabilities.NET_CAPABILITY_VALIDATED) +
        ", reported downstream=" + caps.linkDownstreamBandwidthKbps + " kbps"
    }
  } catch (e: Exception) {
    Log.w("HITEL_ASR_PACK", "Network query failed", e)
    "Network: unknown"
  }
}
""")

# SODA Local has its own selection identity; no SDK call or readiness claim.
vm = "ui/modelmanager/TaskModelSelectionViewModel.kt"
insert(vm, "/** Returns the models [section] offers, in display order. */", '''private const val HITEL_SODA_LOCAL_ID = "hitel_soda_local"
private val hitelSodaLocalModel = Model(
  name = "SODA Local",
  modelId = HITEL_SODA_LOCAL_ID,
  displayName = "SODA Local",
  info = "Local language ZIPs. Native SODA runtime not connected.",
  downloadInfo = com.google.ai.edge.gallery.data.ModelDownloadInfo(localRelativeDirPathOverride = "soda-local"),
  declaredModelType = ModelType.ASR,
)

''')
replace(vm, '''    ModelSelectionTarget.ASR_MODEL,
    ModelSelectionTarget.TTS_MODEL ->
      modelManagerUiState.supplementaryModels.filter(section.modelFilter)''', '''    ModelSelectionTarget.ASR_MODEL ->
      modelManagerUiState.supplementaryModels.filter(section.modelFilter) + hitelSodaLocalModel
    ModelSelectionTarget.TTS_MODEL ->
      modelManagerUiState.supplementaryModels.filter(section.modelFilter)''')
insert(vm, "    val statuses = currentBinding.host.uiState.value.modelDownloadStatus\n    val mainModel =", '''    if (selectedModels.any { it.modelId == HITEL_SODA_LOCAL_ID }) {
      Log.i(TAG, "HITEL_SODA_LOCAL: launch blocked; native runtime not connected; no SDK download")
      update(state.value.copy(
        launchPhase = ModelSelectionLaunchPhase.IDLE,
        gateRequest = null,
        startedDownloads = emptySet(),
        downloadErrorMessage = "SODA Local: native recognition engine is not connected. Local ZIP selection is saved. No ML Kit download was started.",
      ))
      return
    }
''')
insert(vm, "    val sectionByModelName =\n", '''    if (hitelSodaLocalModel.name in current.selections.values) {
      Log.i(TAG, "HITEL_SODA_LOCAL: rejected download gate")
      update(current.copy(launchPhase = ModelSelectionLaunchPhase.IDLE, gateRequest = null,
        startedDownloads = emptySet(), mobileDataConfirmation = null))
      return
    }
''')
# Explicitly exclude the local candidate from legacy automatic saved-engine checks.
replace(vm, '''          isSavedSelection(section.target, it) && isDownloaded(it) && !isMemoryLow(it)''', '''          it.modelId != HITEL_SODA_LOCAL_ID &&
            isSavedSelection(section.target, it) && isDownloaded(it) && !isMemoryLow(it)''')
replace(vm, '''  when (status?.status) {
    ModelDownloadStatusType.SUCCEEDED,''', '''  if (model.modelId == HITEL_SODA_LOCAL_ID) false
  else when (status?.status) {
    ModelDownloadStatusType.SUCCEEDED,''')
insert(vm, "  val asrLanguages = selectedLanguages(ModelSelectionTarget.ASR_MODEL) ?: return null", '''  if (sections.any { it.selectedModel?.modelId == HITEL_SODA_LOCAL_ID }) return null
''')
print("SODA_LOCAL_INDEPENDENT_SELECTION_NO_SDK_DOWNLOAD")

# Fail closed if any original ASR service or ML Kit ASR gate was modified.
import subprocess
asr_paths = [
    str((base/"services/asr").relative_to(root)),
    str((base/"data/supplementary/gates/MlKitAsrBasicGate.kt").relative_to(root)),
    str((base/"data/supplementary/gates/MlKitAsrAdvancedGate.kt").relative_to(root)),
    str((base/"customtasks/xrlanguageteacher/services/XrLanguageTeacherAsrCoordinator.kt").relative_to(root)),
    str((base/"customtasks/xrlanguageteacher/models/LanguageUtils.kt").relative_to(root)),
]
subprocess.run(["git","-C",str(root),"diff","--exit-code","HEAD","--",*asr_paths],check=True)
print("ASR_UPSTREAM_UNCHANGED en-US")
print("PATCH_APPLIED",len(langs),"languages")

# Route the existing XR incremental inference callback into its existing FIFO player.
shutil.copy2(here/"XrMixedSpeechBuffer.kt",base/"customtasks/xrlanguageteacher/models/XrMixedSpeechBuffer.kt")
replace("customtasks/xrlanguageteacher/viewmodels/XrLanguageTeacherLessonController.kt","import com.google.ai.edge.gallery.customtasks.xrlanguageteacher.models.XrLanguageTeacherDialogueFormatter","import com.google.ai.edge.gallery.customtasks.xrlanguageteacher.models.XrMixedSpeechBuffer\nimport com.google.ai.edge.gallery.customtasks.xrlanguageteacher.models.MultilingualTtsSegment\nimport com.google.ai.edge.gallery.services.tts.TtsModelIdentifier\nimport com.google.ai.edge.gallery.customtasks.xrlanguageteacher.models.XrLanguageTeacherDialogueFormatter")
replace("customtasks/xrlanguageteacher/viewmodels/XrLanguageTeacherLessonController.kt","      var pendingSentenceLength = 0","      var pendingSentenceLength = 0\n      val mixedSpeech = if (selectedTtsModelID.value == TtsModelIdentifier.SHERPA_SUPERTONIC_3) XrMixedSpeechBuffer() else null\n      fun enqueueMixedReply(raw: String, done: Boolean) {\n        val buffer = mixedSpeech ?: return\n        for (part in buffer.offer(raw, done, android.os.SystemClock.elapsedRealtime())) {\n          val sent = ttsChannel?.trySend(MultilingualTtsSegment(text = part, languageCode = \"na\", isTargetLanguage = false))\n          if (sent?.isSuccess == true) Log.i(TAG, \"XR_MIXED_DELTA chars=${part.length} done=$done t=${android.os.SystemClock.elapsedRealtime()}\")\n          else Log.w(TAG, \"XR_MIXED_DELTA_CHANNEL_CLOSED\")\n        }\n      }")
replace("customtasks/xrlanguageteacher/viewmodels/XrLanguageTeacherLessonController.kt","        pendingSentenceLength =\n          flushRemainingTtsSentence(","        if (mixedSpeech != null) {\n          enqueueMixedReply(streamingState.replyWithTargetTags.ifEmpty { parsed.replyWithTargetTags }, true)\n          Log.i(TAG, \"XR_HUD_INPUT_CLOSED t=${android.os.SystemClock.elapsedRealtime()}\")\n          finishStreamingTts()\n          ttsFinishedForReply = true\n          return\n        }\n        pendingSentenceLength =\n          flushRemainingTtsSentence(")
replace("customtasks/xrlanguageteacher/viewmodels/XrLanguageTeacherLessonController.kt","            if (!ttsFinishedForReply) {\n              if (streamingState.hasReplyOpenTag && !sawReplyOpenTag) {","            if (!ttsFinishedForReply && mixedSpeech != null) {\n              Log.i(TAG, \"XR_HUD_INPUT chars=${streamingState.replyWithTargetTags.length} done=$done t=${android.os.SystemClock.elapsedRealtime()}\")\n              enqueueMixedReply(streamingState.replyWithTargetTags, false)\n            } else if (!ttsFinishedForReply) {\n              if (streamingState.hasReplyOpenTag && !sawReplyOpenTag) {")
replace("customtasks/xrlanguageteacher/services/XrLanguageTeacherTtsEngineManager.kt","    languageCode = resolvedTag,\n    voiceId = PersonaVoices.voiceIdFor(modelId, persona, resolvedTag),","    languageCode = if (modelId == TtsModelIdentifier.SHERPA_SUPERTONIC_3) \"na\" else resolvedTag,\n    voiceId = PersonaVoices.voiceIdFor(modelId, persona, resolvedTag),")
replace("customtasks/xrlanguageteacher/services/XrLanguageTeacherTtsCoordinator.kt","  val channel = Channel<MultilingualTtsSegment>(capacity = 64)","  val channel = Channel<MultilingualTtsSegment>(capacity =\n    if (selectedTtsModelID.value == TtsModelIdentifier.SHERPA_SUPERTONIC_3) Channel.UNLIMITED else 64)")
s=test.read_text()
old='for ((locale,text) in listOf("ko-KR" to "안녕하세요. 한국어 음성 합성 시험입니다.", "en-US" to "Hello. This is an English speech synthesis test."))'
new='for ((locale,text) in listOf("ko-KR" to "안녕하세요. 한국어 음성 합성 시험입니다.", "en-US" to "Hello. This is an English speech synthesis test.", "na" to "안녕하세요. Hello world. 한국어와 English 혼합 시험입니다."))'
assert s.count(old)==1
test.write_text(s.replace(old,new,1))
print("XR_MIXED_INCREMENTAL_SOURCE_PATCH_APPLIED")

# Match supertonic-realtime's first-clause 4 steps / later 8 steps in XR only.
replace("services/tts/TtsConfig.kt", "  val queueMode: TtsQueueMode = TtsQueueMode.FLUSH,\n)", "  val queueMode: TtsQueueMode = TtsQueueMode.FLUSH,\n  val supertonicSteps: Int? = null,\n)")
replace("customtasks/xrlanguageteacher/services/XrLanguageTeacherTtsCoordinator.kt", "        val activeEngineJobs = CopyOnWriteArrayList<Job>()\n        segmentsFlow.collect", "        val activeEngineJobs = CopyOnWriteArrayList<Job>()\n        var supertonicReplyIndex = 0\n        segmentsFlow.collect")
replace("customtasks/xrlanguageteacher/services/XrLanguageTeacherTtsCoordinator.kt", "            resolveSegmentTtsConfig(segment.languageCode, persona, TtsQueueMode.FLUSH)\n          val canPipelineOnSameDirectEngine", """            resolveSegmentTtsConfig(segment.languageCode, persona, TtsQueueMode.FLUSH).let { cfg ->
              if (source == TtsPlaybackSource.DIALOGUE && cfg.modelId == TtsModelIdentifier.SHERPA_SUPERTONIC_3 && !segment.isFiller) {
                cfg.copy(supertonicSteps = if (supertonicReplyIndex++ == 0) 4 else 8)
              } else cfg
            }
          val canPipelineOnSameDirectEngine""")
s=test.read_text()
anchor="    val context=InstrumentationRegistry.getInstrumentation().targetContext"
assert s.count(anchor)==1
s=s.replace(anchor, '''    val buffer=com.google.ai.edge.gallery.customtasks.xrlanguageteacher.models.XrMixedSpeechBuffer()
    assertTrue(buffer.offer("안녕",false,0).isEmpty())
    assertEquals(listOf("안녕하세요."),buffer.offer("안녕하세요. Hello",false,1))
    assertTrue(buffer.offer("안녕하세요. Hello",false,2).isEmpty())
    assertEquals(listOf("Hello world."),buffer.offer("안녕하세요. Hello world.",true,3))
    assertTrue(buffer.offer("안녕하세요. Hello world.",true,4).isEmpty())
    android.util.Log.i("HITEL_SUPERTONIC","INCREMENTAL_CLAUSE_BUFFER_PASS")
'''+anchor,1)
test.write_text(s)
print("SUPERTONIC_REALTIME_CLAUSE_POLICY_APPLIED")

# Exercise actual native PCM on a simulated growing XR reply, not just a batch string.
s=test.read_text()
anchor="    } finally { engine.release() }"
assert s.count(anchor)==1
s=s.replace(anchor, '''      val live=com.google.ai.edge.gallery.customtasks.xrlanguageteacher.models.XrMixedSpeechBuffer()
      val mixedCfg=TtsConfig(modelId=SupertonicTtsEngine.ID,languageCode="na",voiceId="0")
      engine.prepare(mixedCfg)
      val first=live.offer("안녕하세요. Hello",false,0)
      assertEquals(listOf("안녕하세요."),first)
      val started=android.os.SystemClock.elapsedRealtime()
      var firstPcmAt=-1L
      val pcm=File(context.filesDir,"supertonic-test-incremental.pcm")
      pcm.outputStream().use { output ->
        (engine.synthesize(first.single(),mixedCfg.copy(supertonicSteps=4)) as TtsOutput.AudioStream).flow.collect { bytes ->
          if(bytes.isNotEmpty() && firstPcmAt<0) firstPcmAt=android.os.SystemClock.elapsedRealtime()
          output.write(bytes)
        }
        assertTrue("first native PCM before final snapshot",firstPcmAt>=started)
        assertTrue("first PCM bytes",pcm.length()>0)
        val finalAt=android.os.SystemClock.elapsedRealtime()
        android.util.Log.i("HITEL_SUPERTONIC","FIRST_PCM_BEFORE_FINAL_INPUT_PASS firstMs="+(firstPcmAt-started)+" finalMs="+(finalAt-started))
        val tail=live.offer("안녕하세요. Hello world. 한국어와 English 혼합 시험입니다.",true,finalAt)
        assertTrue(tail.isNotEmpty())
        for(part in tail) {
          (engine.synthesize(part,mixedCfg.copy(supertonicSteps=8)) as TtsOutput.AudioStream).flow.collect { output.write(it) }
        }
      }
      assertTrue("incremental PCM length",pcm.length()>24000)
'''+anchor,1)
test.write_text(s)

# Single mixed-mode preparation and replay; preserve other engines.
manager="customtasks/xrlanguageteacher/services/XrLanguageTeacherTtsEngineManager.kt"
replace(manager,"    for (tag in requiredTags) {\n      val config =",'''    val preparationTags = if (modelId == TtsModelIdentifier.SHERPA_SUPERTONIC_3) listOf("na") else requiredTags
    for (tag in preparationTags) {
      val config =''')
replace(manager,"    voiceId = PersonaVoices.voiceIdFor(modelId, persona, resolvedTag),",'''    voiceId = PersonaVoices.voiceIdFor(modelId, persona, if (modelId == TtsModelIdentifier.SHERPA_SUPERTONIC_3) "na" else resolvedTag),''')
coord="customtasks/xrlanguageteacher/services/XrLanguageTeacherTtsCoordinator.kt"
replace(coord,"  val segments =\n    XrLanguageTeacherDialogueFormatter.parseMultilingualSegments(\n      text = dialogueWithTargetTags,",'''  if (selectedTtsModelID.value == TtsModelIdentifier.SHERPA_SUPERTONIC_3) {
    val plain = XrLanguageTeacherDialogueFormatter.stripTargetAndHtmlTags(dialogueWithTargetTags)
    if (plain.isNotBlank()) speakSegments(listOf(MultilingualTtsSegment(text = plain, languageCode = "na", isTargetLanguage = false)), persona, source = TtsPlaybackSource.DIALOGUE)
    return
  }
  val segments =
    XrLanguageTeacherDialogueFormatter.parseMultilingualSegments(
      text = dialogueWithTargetTags,''')
replace(coord,"  val ttsSegments =\n    XrLanguageTeacherDialogueFormatter.dialogueSegmentsToMultilingualTtsSegments(",'''  if (selectedTtsModelID.value == TtsModelIdentifier.SHERPA_SUPERTONIC_3) {
    val plain = segments.joinToString("") { it.text }
    if (plain.isNotBlank()) speakSegments(listOf(MultilingualTtsSegment(text = plain, languageCode = "na", isTargetLanguage = false)), persona, source = TtsPlaybackSource.DIALOGUE)
    return
  }
  val ttsSegments =
    XrLanguageTeacherDialogueFormatter.dialogueSegmentsToMultilingualTtsSegments(''')
replace(coord,"          val config =\n            if (canPipelineOnSameDirectEngine)",'''          if (baseConfig.modelId == TtsModelIdentifier.SHERPA_SUPERTONIC_3) Log.i(TAG, "XR_SUPERTONIC_DEQUEUE lang="+baseConfig.languageCode+" sid="+baseConfig.voiceId+" chars="+cleanSpoken.length+" filler="+segment.isFiller+" t="+android.os.SystemClock.elapsedRealtime())
          val config =
            if (canPipelineOnSameDirectEngine)''')
replace(coord,"pcmAudioStreamPlayer.playStream(pcmFlow = prepared.pcmChannel.receiveAsFlow())",'''pcmAudioStreamPlayer.playStream(pcmFlow = prepared.pcmChannel.receiveAsFlow(), onFirstWrite = if (prepared.modelId == TtsModelIdentifier.SHERPA_SUPERTONIC_3) ({ Log.i(TAG, "XR_SUPERTONIC_AUDIO_WRITE filler="+prepared.isFiller+" t="+android.os.SystemClock.elapsedRealtime()) }) else null)''')
player="customtasks/xrlanguageteacher/services/PcmAudioStreamPlayer.kt"
replace(player,"suspend fun playStream(pcmFlow: Flow<ByteArray>): Boolean {","suspend fun playStream(pcmFlow: Flow<ByteArray>, onFirstWrite: (() -> Unit)? = null): Boolean {")
replace(player,"        totalBytesWritten += written.toLong()","        if (totalBytesWritten == 0L && written > 0) onFirstWrite?.invoke()\n        totalBytesWritten += written.toLong()")
s=test.read_text()
anchor='    android.util.Log.i("HITEL_SUPERTONIC","INCREMENTAL_CLAUSE_BUFFER_PASS")'
assert s.count(anchor)==1
s=s.replace(anchor,'''    val hud=com.google.ai.edge.gallery.customtasks.xrlanguageteacher.models.XrMixedSpeechBuffer()
    val formatter=com.google.ai.edge.gallery.customtasks.xrlanguageteacher.models.XrLanguageTeacherDialogueFormatter
    fun hudText(raw:String)=formatter.extractStreamingReply(raw).replyWithTargetTags
    assertTrue(hud.offer(hudText("점심 은요, <target>lunch</target>"),false,0).isEmpty())
    assertEquals(listOf("점심 은요, lunch 를 먹을까요?"),hud.offer(hudText("점심 은요, <target>lunch</target> 를 먹을까요?"),false,1))
    assertEquals(listOf("What should we eat?"),hud.offer(hudText("점심 은요, <target>lunch</target> 를 먹을까요? What should we eat?"),false,2))
    assertTrue(hud.offer(hudText("점심 은요, <target>lunch</target> 를 먹을까요? What should we eat?"),true,3).isEmpty())
    android.util.Log.i("HITEL_SUPERTONIC","HUD_NO_TAG_NO_LENGTH_GATE_PASS")
'''+anchor,1)
test.write_text(s)

# Port the stable phone-call speaker monitor's immediate, lossless PCM writes.
# 32ms at Gallery's existing 24kHz mono PCM16 is 1536 bytes, not 1024.
# No resampling change, new framer, artificial sleep, or change to synthesis.
replace(player,"suspend fun playStream(pcmFlow: Flow<ByteArray>, onFirstWrite: (() -> Unit)? = null): Boolean {",'''suspend fun playStream(
    pcmFlow: Flow<ByteArray>,
    onFirstWrite: (() -> Unit)? = null,
    continuousPcm: Boolean = false,
    onHeadAdvanced: (() -> Unit)? = null,
  ): Boolean {
    if (continuousPcm) return playContinuousPcm(pcmFlow, onFirstWrite, onHeadAdvanced)''')
insert(player,"  /**\n   * Flushes any trailing buffered frames",'''  // Same immediate small-write FIFO principle as stable PcmSpeakerMonitor.
  // 512 samples at 16kHz become 768 samples at the unchanged 24kHz output rate.
  private suspend fun playContinuousPcm(
    pcmFlow: Flow<ByteArray>,
    onFirstWrite: (() -> Unit)?,
    onHeadAdvanced: (() -> Unit)?,
  ): Boolean {
    var stream: Pair<AudioTrack, Long>? = null
    var totalBytesWritten = 0L
    var headReported = false
    pcmFlow.collect { pcm ->
      if (pcm.isEmpty()) return@collect
      check(pcm.size % 2 == 0) { "Odd PCM16 byte count" }
      val (track, initialFrames) = stream ?: getOrCreateTrackWithFrameOffset().also { stream = it }
      var offset = 0
      while (offset < pcm.size) {
        kotlinx.coroutines.currentCoroutineContext().ensureActive()
        val count = minOf(1536, pcm.size - offset)
        if (totalBytesWritten == 0L) {
          Log.i(TAG, "XR_PCM_FIRST_WRITE_BEGIN bytes=" + count + " t=" + android.os.SystemClock.elapsedRealtime())
        }
        val written = writeChunk(track, pcm, offset, count)
        check(written > 0 && written % 2 == 0 && written <= count) { "AudioTrack.write=" + written }
        offset += written
        if (totalBytesWritten == 0L) {
          Log.i(TAG, "XR_PCM_FIRST_WRITE bytes=" + written + " head=" + track.playbackHeadPosition + " t=" + android.os.SystemClock.elapsedRealtime())
          onFirstWrite?.invoke()
        }
        totalBytesWritten += written
        val head = track.playbackHeadPosition.toLong() and 0xFFFFFFFFL
        if (!headReported && head > initialFrames) {
          headReported = true
          Log.i(TAG, "XR_PCM_HEAD_ADVANCED frames=" + (head - initialFrames) + " t=" + android.os.SystemClock.elapsedRealtime())
          onHeadAdvanced?.invoke()
        }
      }
    }
    // Keep the same track and write the next queued segment immediately.
    // The coordinator calls finishStream() once after all segments.
    return totalBytesWritten > 0L
  }

''')
insert(player,"import kotlinx.coroutines.flow.Flow","import kotlinx.coroutines.ensureActive\n")
replace(player,"private suspend fun writeChunk(track: AudioTrack, pcmChunk: ByteArray): Int = mutex.withLock {","private suspend fun writeChunk(track: AudioTrack, pcmChunk: ByteArray, offset: Int = 0, count: Int = pcmChunk.size): Int = mutex.withLock {")
replace(player,"val written = track.write(pcmChunk, 0, pcmChunk.size)","val written = track.write(pcmChunk, offset, count, AudioTrack.WRITE_BLOCKING)")
replace(coord,"}) else null)\n          if (wroteAudio)", "}) else null, continuousPcm = prepared.modelId == TtsModelIdentifier.SHERPA_SUPERTONIC_3)\n          if (wroteAudio)")
print("STABLE_PCM_MONITOR_32MS_FIFO_PORT_APPLIED")

# Replace the prior sequential test: the final text arrives on its own timer,
# not after synthesis has completed. Exercise the production AudioTrack player.
s=test.read_text()
start=s.index("      val live=com.google.ai.edge.gallery.customtasks.xrlanguageteacher.models.XrMixedSpeechBuffer()")
end=s.index('      assertTrue("incremental PCM length",pcm.length()>24000)',start)+len('      assertTrue("incremental PCM length",pcm.length()>24000)')
s=s[:start]+'''      val live=com.google.ai.edge.gallery.customtasks.xrlanguageteacher.models.XrMixedSpeechBuffer()
      val mixedCfg=TtsConfig(modelId=SupertonicTtsEngine.ID,languageCode="na",voiceId="0")
      engine.prepare(mixedCfg)
      val player=com.google.ai.edge.gallery.customtasks.xrlanguageteacher.services.PcmAudioStreamPlayer(kotlinx.coroutines.Dispatchers.IO)
      val started=android.os.SystemClock.elapsedRealtime()
      val finalAt=java.util.concurrent.atomic.AtomicLong(-1)
      val firstWriteAt=java.util.concurrent.atomic.AtomicLong(-1)
      val firstHeadAt=java.util.concurrent.atomic.AtomicLong(-1)
      val firstPcmAt=java.util.concurrent.atomic.AtomicLong(-1)
      val pcm=File(context.filesDir,"supertonic-test-incremental.pcm")
      val queue=kotlinx.coroutines.channels.Channel<String>(kotlinx.coroutines.channels.Channel.UNLIMITED)
      try {
        kotlinx.coroutines.coroutineScope {
          launch(kotlinx.coroutines.Dispatchers.Default) {
            for(part in live.offer("안녕하세요. Hello",false,0)) queue.send(part)
            kotlinx.coroutines.delay(3000)
            finalAt.set(android.os.SystemClock.elapsedRealtime())
            for(part in live.offer("안녕하세요. Hello world. 한국어와 English 혼합 시험입니다.",true,finalAt.get())) queue.send(part)
            queue.close()
          }
          pcm.outputStream().use { output ->
            var i=0
            for(part in queue) {
              val cfg=mixedCfg.copy(supertonicSteps=if(i++==0)4 else 8)
              val flow=kotlinx.coroutines.flow.flow<ByteArray> {
                (engine.synthesize(part,cfg) as TtsOutput.AudioStream).flow.collect { bytes ->
                  if(bytes.isNotEmpty()) firstPcmAt.compareAndSet(-1,android.os.SystemClock.elapsedRealtime())
                  output.write(bytes)
                  emit(bytes)
                }
              }
              assertTrue(player.playStream(flow, onFirstWrite={firstWriteAt.compareAndSet(-1,android.os.SystemClock.elapsedRealtime())}, continuousPcm=true, onHeadAdvanced={firstHeadAt.compareAndSet(-1,android.os.SystemClock.elapsedRealtime())}))
            }
          }
          player.finishStream()
        }
        assertTrue("native PCM before independent final input",firstPcmAt.get()>=started && firstPcmAt.get()<finalAt.get())
        assertTrue("first AudioTrack write before independent final input",firstWriteAt.get()>=started && firstWriteAt.get()<finalAt.get())
        assertTrue("playback head before independent final input",firstHeadAt.get()>=started && firstHeadAt.get()<finalAt.get())
        android.util.Log.i("HITEL_SUPERTONIC","INDEPENDENT_INPUT_AUDIO_HEAD_PASS firstPcmMs="+(firstPcmAt.get()-started)+" firstWriteMs="+(firstWriteAt.get()-started)+" firstHeadMs="+(firstHeadAt.get()-started)+" finalMs="+(finalAt.get()-started))
        assertTrue("incremental PCM length",pcm.length()>24000)
      } finally { player.release() }'''+s[end:]
s=s.replace("import kotlinx.coroutines.runBlocking","import kotlinx.coroutines.runBlocking\nimport kotlinx.coroutines.launch",1)
test.write_text(s)

# Direct native PCM sink + single ordered dialogue FIFO; no per-sentence PCM queues.
# Preserve the existing text buffer, fillers, native model and quality settings.
insert(coord,"import com.google.ai.edge.gallery.services.tts.TtsModelIdentifier","import com.google.ai.edge.gallery.services.tts.SupertonicTtsEngine\n")
replace(coord,") = coroutineScope {\n  val trackPlaybackUiState = source != TtsPlaybackSource.GAME_PROMPT",''') = coroutineScope {
  if (source == TtsPlaybackSource.DIALOGUE && selectedTtsModelID.value == TtsModelIdentifier.SHERPA_SUPERTONIC_3) {
    streamSupertonicDialogue(segmentsFlow, persona)
    return@coroutineScope
  }
  val trackPlaybackUiState = source != TtsPlaybackSource.GAME_PROMPT''')
insert(coord,"/** Records the engine that spoke, for the HUD. */",'''/** One PCM FIFO for the entire dialogue. Native producer and speaker consumer run concurrently. */
internal suspend fun XrLanguageTeacherViewModel.streamSupertonicDialogue(
  segmentsFlow: Flow<MultilingualTtsSegment>,
  persona: CharacterPersona,
) {
  var replyIndex = 0
  var replySamples = 0L
  var firstFailure: Exception? = null
  streamSupertonicPcmFifo(pcmAudioStreamPlayer) { push ->
    segmentsFlow.collect { segment ->
      val text = TtsTextNormalizer.cleanMarkdownForSpeech(segment.text, stripEmojis = true)
      if (text.isBlank()) return@collect
      val baseConfig = resolveSegmentTtsConfig("na", persona, TtsQueueMode.FLUSH)
      val config = if (segment.isFiller) baseConfig else baseConfig.copy(supertonicSteps = if (replyIndex++ == 0) 4 else 8)
      var emitted = 0L
      val send: suspend (ByteArray) -> Unit = { bytes ->
        push(bytes)
        emitted += bytes.size / 2
        if (!segment.isFiller) replySamples += bytes.size / 2
      }
      updateUiState { it.copy(activeSpokenText = segment.text) }
      Log.i(TAG, "XR_DIRECT_PCM_SEGMENT filler="+segment.isFiller+" chars="+text.length+" t="+android.os.SystemClock.elapsedRealtime())
      try {
        val cached = segment.presynthesizedFiller
        if (cached != null) {
          // Cached PCM is already generated; slice only this legacy source.
          for (slice in cached.pcmSlices()) {
            var offset = 0
            while (offset < slice.size) {
              val end = minOf(offset + 1536, slice.size)
              send(slice.copyOfRange(offset, end))
              offset = end
            }
          }
        } else {
          val service = prepareTtsServiceForConfig(baseConfig) as SupertonicTtsEngine
          try {
            service.synthesizeToSink(text, config, send)
          } catch (e: CancellationException) { throw e }
          catch (e: Exception) {
            // Retry only before any PCM is emitted; never repeat already queued audio.
            if (emitted != 0L) throw e
            (prepareTtsServiceForConfig(baseConfig, forceReprepare = true) as SupertonicTtsEngine).synthesizeToSink(text, config, send)
          }
        }
      } catch (e: CancellationException) { throw e }
      catch (e: Exception) {
        Log.w(TAG, "XR direct PCM segment failed; emitted samples="+emitted, e)
        if (!segment.isFiller && firstFailure == null) firstFailure = e
      }
    }
  }
  if (replySamples > 0) publishActiveTtsEngine(TtsModelIdentifier.SHERPA_SUPERTONIC_3)
  else firstFailure?.let { throw it }
}

''')
# Reuse the same production FIFO in the device test. No second PCM staging queue.
insert(coord,"/** Records the engine that spoke, for the HUD. */",'''internal suspend fun streamSupertonicPcmFifo(
  player: PcmAudioStreamPlayer,
  onFirstWrite: (() -> Unit)? = null,
  onHeadAdvanced: (() -> Unit)? = null,
  produce: suspend (suspend (ByteArray) -> Unit) -> Unit,
) = coroutineScope {
  val fifo = Channel<ByteArray>(capacity = 64)
  var produced = 0L
  var consumed = 0L
  val producer = launch {
    try {
      produce { bytes ->
        check(bytes.isNotEmpty() && bytes.size <= 1536 && bytes.size % 2 == 0)
        fifo.send(bytes)
        produced += bytes.size
      }
      fifo.close()
    } catch (e: Throwable) {
      fifo.close(e)
      throw e
    }
  }
  try {
    val flow = kotlinx.coroutines.flow.flow<ByteArray> {
      for (bytes in fifo) {
        emit(bytes)
        consumed += bytes.size
      }
    }
    player.playStream(flow, onFirstWrite = onFirstWrite, continuousPcm = true, onHeadAdvanced = onHeadAdvanced)
    producer.join()
    check(produced == consumed) { "PCM FIFO byte mismatch" }
    player.finishStream()
    Log.i(TAG, "XR_SINGLE_PCM_FIFO_PASS produced="+produced+" consumed="+consumed+" t="+android.os.SystemClock.elapsedRealtime())
  } finally { fifo.cancel() }
}

''')
# Direct partial-write loop, exactly as stable PcmSpeakerMonitor.write.
replace(player,"        val count = minOf(1536, pcm.size - offset)","        val count = pcm.size - offset")
# Use stable buffer capacity only for Supertonic. Keep injected track factory and
# other engines' existing behavior; reset track on mode change.
replace(player,"  private var activeTrack: AudioTrack? = null","  private var activeTrack: AudioTrack? = null\n  private var activeContinuousMode = false")
replace(player,"stream ?: getOrCreateTrackWithFrameOffset().also { stream = it }","stream ?: getOrCreateTrackWithFrameOffset(continuous = true).also { stream = it }")
replace(player,"private suspend fun getOrCreateTrackWithFrameOffset(): Pair<AudioTrack, Long> = mutex.withLock {","private suspend fun getOrCreateTrackWithFrameOffset(continuous: Boolean = false): Pair<AudioTrack, Long> = mutex.withLock {")
replace(player,"if (existing.state == AudioTrack.STATE_INITIALIZED) {\n        if (existing.playState","if (existing.state == AudioTrack.STATE_INITIALIZED && activeContinuousMode == continuous) {\n        if (existing.playState")
replace(player,"    val track = createTrack()\n    track.play()","    val track = if (continuous) createStreamingTrack(continuous = true) else createTrack()\n    activeContinuousMode = continuous\n    track.play()")
replace(player,"private fun createStreamingTrack(): AudioTrack {","private fun createStreamingTrack(continuous: Boolean = false): AudioTrack {")
replace(player,") : this(ioDispatcher, ::createStreamingTrack)",") : this(ioDispatcher, { createStreamingTrack() })")
replace(player,"  val bufferSize = max(minBufSize, MIN_AUDIO_BUFFER_BYTES)","  check(minBufSize > 0) { \"AudioTrack sample rate unsupported: $minBufSize\" }\n  val bufferSize = max(minBufSize, if (continuous) SAMPLE_RATE_HZ * 2 / 4 else MIN_AUDIO_BUFFER_BYTES)")
# First actual head measurement, route and write accounting.
replace(player,"    // Keep the same track and write the next queued segment immediately.","    Log.i(TAG, \"XR_DIRECT_PCM_WRITTEN bytes=\"+totalBytesWritten+\" route=\"+stream?.first?.routedDevice?.type+\" head=\"+stream?.first?.playbackHeadPosition)\n    // Keep the same track and write the next queued segment immediately.")
# Test the exact production direct sink/FIFO; independently timed snapshots,
# plus bit-exact comparison against the old resampling calculation.
s=test.read_text()
anchor="    val context=InstrumentationRegistry.getInstrumentation().targetContext"
assert s.count(anchor)==1
s=s.replace(anchor,'''    val resampler=SupertonicTtsEngine.PcmResampler(44100)
    val source=FloatArray(16001) { kotlin.math.sin(it*0.013).toFloat() }
    val expected=java.io.ByteArrayOutputStream()
    var next=0.0
    var index=0L
    var last=0f
    for(sample in source) {
      while(next<=index.toDouble()) {
        val f=if(index==0L) sample else last+(sample-last)*(next-(index-1)).toFloat()
        val n=(f.coerceIn(-1f,1f)*32767).toInt()
        expected.write(n and 255); expected.write((n shr 8) and 255)
        next+=44100/24000.0
      }
      last=sample; index++
    }
    val actual=java.io.ByteArrayOutputStream()
    for(part in listOf(source.copyOfRange(0,123),source.copyOfRange(123,source.size))) {
      assertTrue(resampler.convertToSink(part) { bytes ->
        assertTrue(bytes.size in 2..1536 && bytes.size%2==0)
        actual.write(bytes)
        true
      })
    }
    assertArrayEquals(expected.toByteArray(),actual.toByteArray())
    android.util.Log.i("HITEL_SUPERTONIC","DIRECT_PCM_SINK_BIT_EXACT_PASS bytes="+actual.size())
'''+anchor)
start=s.index("          pcm.outputStream().use { output ->\n            var i=0")
end=s.index("          player.finishStream()",start)+len("          player.finishStream()")
s=s[:start]+'''          pcm.outputStream().use { output ->
            com.google.ai.edge.gallery.customtasks.xrlanguageteacher.services.streamSupertonicPcmFifo(
              player,
              onFirstWrite={firstWriteAt.compareAndSet(-1,android.os.SystemClock.elapsedRealtime())},
              onHeadAdvanced={firstHeadAt.compareAndSet(-1,android.os.SystemClock.elapsedRealtime())},
            ) { push ->
              var i=0
              for(part in queue) {
                val cfg=mixedCfg.copy(supertonicSteps=if(i++==0)4 else 8)
                engine.synthesizeToSink(part,cfg) { bytes ->
                  firstPcmAt.compareAndSet(-1,android.os.SystemClock.elapsedRealtime())
                  output.write(bytes)
                  push(bytes)
                }
              }
            }
          }'''+s[end:]
test.write_text(s)
print("DIRECT_NATIVE_SINK_SINGLE_FIFO_APPLIED")

# Live word deltas: the UI formatter trims whitespace, so feed the RAW reply
# content to the existing adapter. The displayed HUD remains unchanged.
lesson="customtasks/xrlanguageteacher/viewmodels/XrLanguageTeacherLessonController.kt"
replace(lesson,"enqueueMixedReply(streamingState.replyWithTargetTags, false)","enqueueMixedReply(streamingState.rawReplyContent, streamingState.isReplyComplete)")
replace(lesson,"enqueueMixedReply(streamingState.replyWithTargetTags.ifEmpty { parsed.replyWithTargetTags }, true)","enqueueMixedReply(streamingState.rawReplyContent.ifEmpty { parsed.replyWithTargetTags }, true)")
replace(lesson,"XR_MIXED_DELTA chars=","XR_WORD_STREAM_ENQUEUE chars=")
# Live Supertonic must not put a synthetic thinking filler ahead of reply PCM.
# Other engines and explicitly requested phrase/replay playback are unchanged.
replace(lesson,"  buildThinkingFillerSegment(nativeLanguage = mainLang, persona = persona)?.let { filler ->\n    val unused = ttsChannel?.trySend(filler)\n  }",'''  if (selectedTtsModelID.value != TtsModelIdentifier.SHERPA_SUPERTONIC_3) {
    buildThinkingFillerSegment(nativeLanguage = mainLang, persona = persona)?.let { filler ->
      val unused = ttsChannel?.trySend(filler)
    }
  } else {
    Log.i(TAG, "XR_WORD_STREAM_NO_FILLER t="+android.os.SystemClock.elapsedRealtime())
  }''')
# The removed filler is never needed for a subsequent live Supertonic turn.
replace(coord,"  if (trackPlaybackUiState) {\n    ttsPlaybackJob?.invokeOnCompletion { schedulePresynthesizeFillers() }\n  }",'''  if (trackPlaybackUiState && selectedTtsModelID.value != TtsModelIdentifier.SHERPA_SUPERTONIC_3) {
    ttsPlaybackJob?.invokeOnCompletion { schedulePresynthesizeFillers() }
  }''')
# Replace the old sentence-only assertions with actual word-stream assertions.
s=test.read_text()
s=s.replace('    assertTrue(hud.offer(hudText("점심 은요, <target>lunch</target>"),false,0).isEmpty())','    assertEquals(listOf("점심 은요,"),hud.offer(hudText("점심 은요, <target>lunch</target>"),false,0))')
s=s.replace('listOf("점심 은요, lunch 를 먹을까요?"),hud.offer','listOf("lunch 를 먹을까요?"),hud.offer')
s=s.replace('fun hudText(raw:String)=formatter.extractStreamingReply(raw).replyWithTargetTags','fun hudText(raw:String)=formatter.extractStreamingReply(raw).rawReplyContent')
anchor='    android.util.Log.i("HITEL_SUPERTONIC","HUD_NO_TAG_NO_LENGTH_GATE_PASS")'
assert s.count(anchor)==1
s=s.replace(anchor,'''    val wordStream=com.google.ai.edge.gallery.customtasks.xrlanguageteacher.models.XrMixedSpeechBuffer()
    assertTrue(wordStream.offer("안녕",false,0).isEmpty())
    assertEquals(listOf("안녕하세요"),wordStream.offer("안녕하세요 ",false,1))
    assertEquals(listOf("Hello"),wordStream.offer("안녕하세요 Hello w",false,2))
    assertEquals(listOf("world"),wordStream.offer("안녕하세요 Hello world ",false,3))
    assertEquals(listOf("반갑습니다"),wordStream.offer("안녕하세요 Hello world 반갑습니다",true,4))
    assertTrue(wordStream.offer("안녕하세요 Hello world 반갑습니다",true,5).isEmpty())
    android.util.Log.i("HITEL_SUPERTONIC","WORD_STREAM_BEFORE_SENTENCE_PASS")
'''+anchor)
test.write_text(s)
print("XR_WORD_STREAM_WITHOUT_SENTENCE_GATE_APPLIED")

# Diagnostic-only: every actual handoff, no new buffering or timing policy.
shutil.copy2(here/"HitelRealtimeTrace.kt",base/"common/HitelRealtimeTrace.kt")
hud="customtasks/xrlanguageteacher/views/cameraview/XrLanguageTeacherCameraHudView.kt"
for path in [lesson,coord,player,hud]:
    file=base/path
    raw=file.read_text()
    import re
    raw=re.sub(r"(?m)^(package [^\n]+\n)",r"\1\nimport com.google.ai.edge.gallery.common.HitelRealtimeTrace\n",raw,count=1)
    file.write_text(raw)
replace(lesson,"  startStreamingTts(persona)","  HitelRealtimeTrace.event(\"TURN_START\", \"turn=\"+turnEpoch)\n  startStreamingTts(persona)")
replace(lesson,"        resultListener = { partialResult, done, _ ->","        resultListener = { partialResult, done, _ ->\n          HitelRealtimeTrace.text(\"LLM_CALLBACK\", partialResult, \"turn=\"+turnEpoch+\" done=\"+done)")
replace(lesson,"            _uiState.update { current ->\n              current.copy(\n                isWaitingForFirstToken = false,","            HitelRealtimeTrace.text(\"REPLY_RAW\", streamingState.rawReplyContent, \"turn=\"+turnEpoch+\" done=\"+done)\n            HitelRealtimeTrace.text(\"HUD_STATE\", streamingState.replyWithTargetTags, \"turn=\"+turnEpoch+\" done=\"+done)\n            _uiState.update { current ->\n              current.copy(\n                isWaitingForFirstToken = false,")
replace(lesson,"          val sent = ttsChannel?.trySend(MultilingualTtsSegment(text = part, languageCode = \"na\", isTargetLanguage = false))","          HitelRealtimeTrace.text(\"TTS_ENQUEUE_BEGIN\", part, \"turn=\"+turnEpoch+\" done=\"+done)\n          val sent = ttsChannel?.trySend(MultilingualTtsSegment(text = part, languageCode = \"na\", isTargetLanguage = false))\n          HitelRealtimeTrace.event(\"TTS_ENQUEUE_END\", \"turn=\"+turnEpoch+\" success=\"+(sent?.isSuccess == true))")
replace(lesson,"          Log.i(TAG, \"XR_HUD_INPUT_CLOSED t=${android.os.SystemClock.elapsedRealtime()}\")","          HitelRealtimeTrace.event(\"TTS_TEXT_CLOSE\", \"turn=\"+turnEpoch)\n          Log.i(TAG, \"XR_HUD_INPUT_CLOSED t=${android.os.SystemClock.elapsedRealtime()}\")")
replace(hud,"  LaunchedEffect(dialogueText) { scrollState.animateScrollTo(scrollState.maxValue) }","  LaunchedEffect(dialogueText) {\n    HitelRealtimeTrace.text(\"HUD_RENDER\", dialogueText)\n    scrollState.animateScrollTo(scrollState.maxValue)\n  }")
replace(coord,"  streamSupertonicPcmFifo(pcmAudioStreamPlayer) { push ->","  HitelRealtimeTrace.event(\"DIALOGUE_FIFO_BEGIN\")\n  streamSupertonicPcmFifo(pcmAudioStreamPlayer) { push ->")
replace(coord,"      val text = TtsTextNormalizer.cleanMarkdownForSpeech(segment.text, stripEmojis = true)","      HitelRealtimeTrace.text(\"TTS_DEQUEUE\", segment.text, \"filler=\"+segment.isFiller)\n      val text = TtsTextNormalizer.cleanMarkdownForSpeech(segment.text, stripEmojis = true)\n      HitelRealtimeTrace.text(\"TTS_NORMALIZED\", text)")
replace(coord,"          val service = prepareTtsServiceForConfig(baseConfig) as SupertonicTtsEngine","          HitelRealtimeTrace.event(\"TTS_PREPARE_BEGIN\")\n          val service = prepareTtsServiceForConfig(baseConfig) as SupertonicTtsEngine\n          HitelRealtimeTrace.event(\"TTS_PREPARE_END\")")
replace(coord,"        fifo.send(bytes)\n        produced += bytes.size","        HitelRealtimeTrace.event(\"PCM_FIFO_PUSH_BEGIN\", \"offset=\"+produced+\" bytes=\"+bytes.size)\n        fifo.send(bytes)\n        produced += bytes.size\n        HitelRealtimeTrace.event(\"PCM_FIFO_PUSH_END\", \"total=\"+produced)")
replace(coord,"        emit(bytes)\n        consumed += bytes.size","        HitelRealtimeTrace.event(\"PCM_FIFO_POP\", \"offset=\"+consumed+\" bytes=\"+bytes.size)\n        emit(bytes)\n        consumed += bytes.size")
replace(coord,"    player.finishStream()\n    Log.i(TAG, \"XR_SINGLE_PCM_FIFO_PASS","    HitelRealtimeTrace.event(\"PCM_FINAL_DRAIN_BEGIN\", \"produced=\"+produced+\" consumed=\"+consumed)\n    player.finishStream()\n    HitelRealtimeTrace.event(\"PCM_FINAL_DRAIN_END\")\n    Log.i(TAG, \"XR_SINGLE_PCM_FIFO_PASS")
replace(player,"        val written = writeChunk(track, pcm, offset, count)","        HitelRealtimeTrace.event(\"TRACK_WRITE_BEGIN\", \"offset=\"+totalBytesWritten+\" bytes=\"+count+\" head=\"+track.playbackHeadPosition)\n        val written = writeChunk(track, pcm, offset, count)\n        HitelRealtimeTrace.event(\"TRACK_WRITE_END\", \"bytes=\"+written+\" head=\"+track.playbackHeadPosition+\" state=\"+track.playState+\" underruns=\"+track.underrunCount)")
replace(player,"    activeContinuousMode = continuous\n    track.play()","    activeContinuousMode = continuous\n    HitelRealtimeTrace.event(\"TRACK_PLAY_BEGIN\", \"continuous=\"+continuous+\" bufferFrames=\"+track.bufferSizeInFrames)\n    track.play()\n    HitelRealtimeTrace.event(\"TRACK_PLAY_END\", \"state=\"+track.playState+\" route=\"+track.routedDevice?.type)")
replace(player,"          onHeadAdvanced?.invoke()","          HitelRealtimeTrace.event(\"TRACK_HEAD_FIRST\", \"head=\"+head+\" initial=\"+initialFrames)\n          onHeadAdvanced?.invoke()")
print("FULL_REALTIME_TRACE_APPLIED")

# PCM-only change from FullTrace 1076269. Keep text/LLM/HUD/native synthesis unchanged.
# A dedicated consumer is not scheduled on the native synthesis dispatcher.
# Start the AudioTrack after the first accepted PCM packet, not on an empty buffer.
insert(coord,"import kotlinx.coroutines.CancellationException","import kotlinx.coroutines.asCoroutineDispatcher\n")
replace(coord,"    player.playStream(flow, onFirstWrite = onFirstWrite, continuousPcm = true, onHeadAdvanced = onHeadAdvanced)",'''    java.util.concurrent.Executors.newSingleThreadExecutor { runnable ->
      Thread(runnable, "HITEL-PCM-Writer")
    }.asCoroutineDispatcher().use { pcmWriter ->
      withContext(pcmWriter) {
        runCatching { android.os.Process.setThreadPriority(android.os.Process.THREAD_PRIORITY_AUDIO) }
        HitelRealtimeTrace.event("PCM_DEDICATED_WRITER_BEGIN")
        player.playStream(flow, onFirstWrite = onFirstWrite, continuousPcm = true, onHeadAdvanced = onHeadAdvanced)
        HitelRealtimeTrace.event("PCM_DEDICATED_WRITER_END")
      }
    }''')
# Explicitly reapply the first-frame threshold on reused tracks, not only new ones.
# On pre-31 Android there is no public start-threshold setter.
insert(player,"  private suspend fun getOrCreateTrackWithFrameOffset(",'''  private fun configureImmediatePcmStart(track: AudioTrack) {
    if (android.os.Build.VERSION.SDK_INT >= 31) {
      val actual = track.setStartThresholdInFrames(1)
      HitelRealtimeTrace.event("PCM_START_THRESHOLD", "requested=1 actual=$actual readback="+track.startThresholdInFrames+" capacity="+track.bufferCapacityInFrames)
    } else {
      HitelRealtimeTrace.event("PCM_START_THRESHOLD_LEGACY", "sdk="+android.os.Build.VERSION.SDK_INT+" bufferFrames="+track.bufferSizeInFrames)
    }
  }

''')
replace(player,"      if (existing.state == AudioTrack.STATE_INITIALIZED && activeContinuousMode == continuous) {\n        if (existing.playState != AudioTrack.PLAYSTATE_PLAYING) {","      if (existing.state == AudioTrack.STATE_INITIALIZED && activeContinuousMode == continuous) {\n        if (continuous) configureImmediatePcmStart(existing)\n        if (!continuous && existing.playState != AudioTrack.PLAYSTATE_PLAYING) {")
replace(player,'''    HitelRealtimeTrace.event("TRACK_PLAY_BEGIN", "continuous="+continuous+" bufferFrames="+track.bufferSizeInFrames)
    track.play()
    HitelRealtimeTrace.event("TRACK_PLAY_END", "state="+track.playState+" route="+track.routedDevice?.type)''','''    if (continuous) {
      configureImmediatePcmStart(track)
      HitelRealtimeTrace.event("PCM_TRACK_READY_FOR_FIRST_WRITE", "bufferFrames="+track.bufferSizeInFrames)
    } else {
      HitelRealtimeTrace.event("TRACK_PLAY_BEGIN", "continuous="+continuous+" bufferFrames="+track.bufferSizeInFrames)
      track.play()
      HitelRealtimeTrace.event("TRACK_PLAY_END", "state="+track.playState+" route="+track.routedDevice?.type)
    }''')
replace(player,"      val written = track.write(pcmChunk, offset, count, AudioTrack.WRITE_BLOCKING)",'''      // Only the continuous PCM path: prefill at most the current 32 ms packet.
      // Nonblocking prefill cannot deadlock when the track is not yet playing.
      // Start immediately on the first accepted bytes, never wait for FIFO close.
      val written = if (activeContinuousMode && track.playState != AudioTrack.PLAYSTATE_PLAYING) {
        configureImmediatePcmStart(track)
        val primed = track.write(pcmChunk, offset, count, AudioTrack.WRITE_NON_BLOCKING)
        HitelRealtimeTrace.event("PCM_FIRST_PREFILL", "requested=$count written=$primed head="+track.playbackHeadPosition)
        if (primed < 0) {
          primed
        } else {
          HitelRealtimeTrace.event("TRACK_PLAY_BEGIN", "prefilled=$primed continuous=true")
          track.play()
          HitelRealtimeTrace.event("TRACK_PLAY_END", "state="+track.playState+" route="+track.routedDevice?.type)
          if (primed > 0) primed else track.write(pcmChunk, offset, count, AudioTrack.WRITE_BLOCKING)
        }
      } else {
        track.write(pcmChunk, offset, count, AudioTrack.WRITE_BLOCKING)
      }''')
# Independently observe playback even when there is no second write yet.
# This is an observation only; no playback or native producer waits on it.
insert(player,"import kotlinx.coroutines.flow.Flow","import kotlinx.coroutines.coroutineScope\nimport kotlinx.coroutines.launch\nimport kotlinx.coroutines.cancelAndJoin\n")
replace(player,"    onHeadAdvanced: (() -> Unit)?,\n  ): Boolean {\n    var stream: Pair<AudioTrack, Long>? = null","    onHeadAdvanced: (() -> Unit)?,\n  ): Boolean = coroutineScope {\n    var stream: Pair<AudioTrack, Long>? = null")
replace(player,"    var headReported = false\n    pcmFlow.collect { pcm ->",'''    val headReported = java.util.concurrent.atomic.AtomicBoolean(false)
    var observer: kotlinx.coroutines.Job? = null
    fun reportHead(track: AudioTrack, initialFrames: Long) {
      val head = track.playbackHeadPosition.toLong() and 0xffffffffL
      if (head > initialFrames && headReported.compareAndSet(false, true)) {
        val ts = android.media.AudioTimestamp()
        val valid = track.getTimestamp(ts)
        HitelRealtimeTrace.event("TRACK_HEAD_FIRST", "head=$head initial=$initialFrames timestampValid=$valid frame="+ts.framePosition+" audioNanoTime="+ts.nanoTime+" observedNanoTime="+System.nanoTime()+" route="+track.routedDevice?.type)
        Log.i(TAG, "XR_PCM_HEAD_ADVANCED frames="+(head-initialFrames)+" t="+android.os.SystemClock.elapsedRealtime())
        onHeadAdvanced?.invoke()
      }
    }
    try {
      pcmFlow.collect { pcm ->''')
replace(player,"          onFirstWrite?.invoke()\n        }\n        totalBytesWritten += written",'''          onFirstWrite?.invoke()
          observer = launch(kotlinx.coroutines.Dispatchers.IO) {
            withTimeoutOrNull(2000L) {
              while (!headReported.get()) {
                reportHead(track, initialFrames)
                if (!headReported.get()) kotlinx.coroutines.delay(5)
              }
            }
          }
        }
        totalBytesWritten += written''')
replace(player,'''        val head = track.playbackHeadPosition.toLong() and 0xFFFFFFFFL
        if (!headReported && head > initialFrames) {
          headReported = true
          Log.i(TAG, "XR_PCM_HEAD_ADVANCED frames=" + (head - initialFrames) + " t=" + android.os.SystemClock.elapsedRealtime())
          HitelRealtimeTrace.event("TRACK_HEAD_FIRST", "head="+head+" initial="+initialFrames)
          onHeadAdvanced?.invoke()
        }''','''        reportHead(track, initialFrames)''')
replace(player,'''    return totalBytesWritten > 0L
  }

  /**
   * Flushes''','''      totalBytesWritten > 0L
    } finally {
      observer?.cancelAndJoin()
    }
  }

  /**
   * Flushes''')
# Real output-path test, independent of LLM/native synthesis:
# with a 32 ms PCM packet and the FIFO still open, the playback head must advance.
s=test.read_text()
anchor="class SupertonicDeviceTest {"
assert s.count(anchor)==1
s=s.replace(anchor,anchor+'''
  @Test fun firstPcmPlaysBeforeProducerCloses() = runBlocking {
    val player=com.google.ai.edge.gallery.customtasks.xrlanguageteacher.services.PcmAudioStreamPlayer(kotlinx.coroutines.Dispatchers.IO)
    val firstHead=kotlinx.coroutines.CompletableDeferred<Unit>()
    val pcm=ByteArray(1536)
    for(i in 0 until 768) {
      val sample=(kotlin.math.sin(i*2.0*kotlin.math.PI*440.0/24000.0)*3000).toInt()
      pcm[2*i]=(sample and 255).toByte()
      pcm[2*i+1]=((sample shr 8) and 255).toByte()
    }
    try {
      com.google.ai.edge.gallery.customtasks.xrlanguageteacher.services.streamSupertonicPcmFifo(
        player, onHeadAdvanced={firstHead.complete(Unit)},
      ) { push ->
        push(pcm)
        // Pre-31 does not expose the one-frame threshold setter; supply the device minimum.
        if(android.os.Build.VERSION.SDK_INT<31) {
          val min=android.media.AudioTrack.getMinBufferSize(24000,android.media.AudioFormat.CHANNEL_OUT_MONO,android.media.AudioFormat.ENCODING_PCM_16BIT)
          repeat(((maxOf(min,12000)+1535)/1536)-1) { push(pcm) }
        }
        // No further PCM is supplied and the producer is still open.
        kotlinx.coroutines.withTimeout(3000L) { firstHead.await() }
        android.util.Log.i("HITEL_SUPERTONIC","PCM_HEAD_BEFORE_FIFO_CLOSE_PASS")
      }
    } finally { player.release() }
  }
''',1)
test.write_text(s)
print("PCM_ONLY_IMMEDIATE_WRITER_APPLIED")

# Dispatch ready live speech before publishing HUD state. Keep the same segmentation.
replace(lesson,"            fullReplyBuilder.append(partialResult)\n            val accumulated = fullReplyBuilder.toString()",'''            HitelRealtimeTrace.text("LLM_APPEND_BEGIN", partialResult, "turn="+turnEpoch+" previousChars="+fullReplyBuilder.length)
            fullReplyBuilder.append(partialResult)
            val accumulated = fullReplyBuilder.toString()
            HitelRealtimeTrace.text("LLM_APPEND_END", accumulated, "turn="+turnEpoch+" done="+done)
            HitelRealtimeTrace.event("REPLY_PARSE_BEGIN", "turn="+turnEpoch)''')
replace(lesson,'            HitelRealtimeTrace.text("REPLY_RAW", streamingState.rawReplyContent, "turn="+turnEpoch+" done="+done)', '''            HitelRealtimeTrace.event("REPLY_PARSE_END", "turn="+turnEpoch+" replyComplete="+streamingState.isReplyComplete)
            HitelRealtimeTrace.text("REPLY_RAW", streamingState.rawReplyContent, "turn="+turnEpoch+" done="+done)
            if (!ttsFinishedForReply && mixedSpeech != null) {
              HitelRealtimeTrace.event("TTS_DISPATCH_BEFORE_UI_BEGIN", "turn="+turnEpoch)
              enqueueMixedReply(streamingState.rawReplyContent, streamingState.isReplyComplete)
              HitelRealtimeTrace.event("TTS_DISPATCH_BEFORE_UI_END", "turn="+turnEpoch)
            }''')
f=base/lesson
s=f.read_text()
a=s.index('            if (!ttsFinishedForReply && mixedSpeech != null) {\n              Log.i(TAG, "XR_HUD_INPUT')
b=s.index('            } else if (!ttsFinishedForReply) {',a)+len('            } else if (!ttsFinishedForReply) {')
assert 'enqueueMixedReply(streamingState.rawReplyContent, streamingState.isReplyComplete)' in s[a:b]
f.write_text(s[:a]+'''            HitelRealtimeTrace.text("HUD_STATE_WRITE_END", _uiState.value.teacherDialogue, "turn="+turnEpoch)
            if (!ttsFinishedForReply && mixedSpeech == null) {'''+s[b:])
replace(lesson,'            _uiState.update { current ->\n              current.copy(\n                isWaitingForFirstToken = false,','            HitelRealtimeTrace.event("HUD_STATE_WRITE_BEGIN", "turn="+turnEpoch)\n            _uiState.update { current ->\n              current.copy(\n                isWaitingForFirstToken = false,')
# Actual rendered string, without modifying layout or delaying display.
viewport="customtasks/xrlanguageteacher/views/XrLanguageTeacherCameraViewport.kt"
insert(viewport,"import androidx.compose.runtime.Composable","import com.google.ai.edge.gallery.common.HitelRealtimeTrace\n")
replace(viewport,'''  val hudDialogue =
    if (uiState.isSessionActive) uiState.teacherDialogue else uiState.sessionGreeting''','''  val hudDialogue =
    if (uiState.isSessionActive) uiState.teacherDialogue else uiState.sessionGreeting
  LaunchedEffect(hudDialogue) {
    HitelRealtimeTrace.text("HUD_VIEWPORT_TEXT", hudDialogue)
  }''')
insert(hud,"import androidx.compose.runtime.Composable","import androidx.compose.ui.draw.drawWithContent\n")
replace(hud,'''          )

        Column(modifier = Modifier.weight(1f)) {''','''          )
        val drawLogged = remember(annotatedDialogue.text) { java.util.concurrent.atomic.AtomicBoolean(false) }
        LaunchedEffect(annotatedDialogue.text) {
          HitelRealtimeTrace.text("HUD_FORMATTED_TEXT", annotatedDialogue.text)
        }

        Column(modifier = Modifier.weight(1f)) {''')
replace(hud,"modifier = Modifier.fillMaxWidth().heightIn(max = 232.dp).verticalScroll(scrollState)",'''modifier = Modifier.fillMaxWidth().heightIn(max = 232.dp).verticalScroll(scrollState)
              .drawWithContent {
                drawContent()
                if (drawLogged.compareAndSet(false, true)) {
                  HitelRealtimeTrace.text("HUD_DRAW_SUBMITTED", annotatedDialogue.text, "width="+size.width+" height="+size.height)
                }
              }''')
# Preserve predecessor cancellation barriers; measure each one individually.
replace(coord,'''      previousPlaybackJob?.cancelAndJoin()
      previousPrewarmJob?.cancelAndJoin()
      pendingStopJob?.join()
      stopTtsEnginesAndFlushAudio()''','''      HitelRealtimeTrace.event("WAIT_PREVIOUS_PLAYBACK_BEGIN", "active="+previousPlaybackJob?.isActive)
      previousPlaybackJob?.cancelAndJoin()
      HitelRealtimeTrace.event("WAIT_PREVIOUS_PLAYBACK_END")
      HitelRealtimeTrace.event("WAIT_PREVIOUS_PREWARM_BEGIN", "active="+previousPrewarmJob?.isActive)
      previousPrewarmJob?.cancelAndJoin()
      HitelRealtimeTrace.event("WAIT_PREVIOUS_PREWARM_END")
      HitelRealtimeTrace.event("WAIT_PENDING_STOP_BEGIN", "active="+pendingStopJob?.isActive)
      pendingStopJob?.join()
      HitelRealtimeTrace.event("WAIT_PENDING_STOP_END")
      HitelRealtimeTrace.event("WAIT_ENGINE_STOP_FLUSH_BEGIN")
      stopTtsEnginesAndFlushAudio()
      HitelRealtimeTrace.event("WAIT_ENGINE_STOP_FLUSH_END")''')
replace(coord,'''        prepareTtsJob?.join()
        if (uiState.value.ttsReadiness == SpeechEngineReadiness.ERROR) {''','''        HitelRealtimeTrace.event("WAIT_PREPARE_JOB_BEGIN", "active="+prepareTtsJob?.isActive)
        prepareTtsJob?.join()
        HitelRealtimeTrace.event("WAIT_PREPARE_JOB_END")
        if (uiState.value.ttsReadiness == SpeechEngineReadiness.ERROR) {''')
# Remove the remaining unnecessary filler preparation for the live engine.
manager="customtasks/xrlanguageteacher/services/XrLanguageTeacherTtsEngineManager.kt"
replace(manager,"      schedulePresynthesizeFillers()\n    } catch (e: CancellationException) {",'''      if (modelId != TtsModelIdentifier.SHERPA_SUPERTONIC_3) {
        schedulePresynthesizeFillers()
      }
    } catch (e: CancellationException) {''')
engine="services/tts/SupertonicTtsEngine.kt"
replace(engine,"                   sink(pcm)\n",'''                   sink(pcm)
                   HitelRealtimeTrace.event("NATIVE_PCM_EMIT_END", "bytes="+pcm.size+" offsetSamples="+samplesOut)
''')
replace(engine,"             val sent=resampler.convertToSink(samples) { pcm ->",'''             HitelRealtimeTrace.event("PCM_RESAMPLE_BEGIN", "nativeSamples="+samples.size)
             val sent=resampler.convertToSink(samples) { pcm ->''')
replace(engine,"             if(sent && owner.isActive && epoch.get()==jobEpoch) 1 else 0",'''             HitelRealtimeTrace.event("PCM_RESAMPLE_END", "outputSamples="+samplesOut+" accepted="+sent)
             if(sent && owner.isActive && epoch.get()==jobEpoch) 1 else 0''')
# Observe each accepted PCM write's first non-silent sample against the playback head.
# Only frame indices are retained, not audio bytes.
replace(player,"    var observer: kotlinx.coroutines.Job? = null",'''    var observer: kotlinx.coroutines.Job? = null
    val signalMarkers = java.util.concurrent.ConcurrentLinkedQueue<Long>()
    val headLock = Any()''')
replace(player,"      if (head > initialFrames && headReported.compareAndSet(false, true)) {",'''      synchronized(headLock) {
        while (true) {
          val frame = signalMarkers.peek() ?: break
          if (head < frame) break
          signalMarkers.poll()
          val timestamp = android.media.AudioTimestamp()
          val valid = track.getTimestamp(timestamp)
          HitelRealtimeTrace.event("TRACK_SIGNAL_FRAME_REACHED", "frame=$frame head=$head timestampValid=$valid timestampFrame="+timestamp.framePosition+" audioNanoTime="+timestamp.nanoTime+" observedNanoTime="+System.nanoTime())
        }
      }
      if (head > initialFrames && headReported.compareAndSet(false, true)) {''')
replace(player,'''        val written = writeChunk(track, pcm, offset, count)
        HitelRealtimeTrace.event("TRACK_WRITE_END"''','''        val written = writeChunk(track, pcm, offset, count)
        if (written > 0) {
          var sampleOffset = 0
          while (sampleOffset + 1 < written) {
            val sample = ((pcm[offset+sampleOffset].toInt() and 255) or (pcm[offset+sampleOffset+1].toInt() shl 8)).toShort().toInt()
            if (kotlin.math.abs(sample) >= 128) {
              val frame = initialFrames + (totalBytesWritten + sampleOffset)/2L + 1L
              signalMarkers.add(frame)
              HitelRealtimeTrace.event("TRACK_SIGNAL_FRAME_QUEUED", "frame=$frame offsetBytes="+(totalBytesWritten+sampleOffset)+" amplitude="+sample)
              break
            }
            sampleOffset += 2
          }
        }
        HitelRealtimeTrace.event("TRACK_WRITE_END"''')
replace(player,'''            withTimeoutOrNull(2000L) {
              while (!headReported.get()) {
                reportHead(track, initialFrames)
                if (!headReported.get()) kotlinx.coroutines.delay(5)
              }
            }''','''            while (kotlinx.coroutines.currentCoroutineContext().isActive) {
              reportHead(track, initialFrames)
              kotlinx.coroutines.delay(5)
            }''')
insert(player,"import kotlinx.coroutines.coroutineScope","import kotlinx.coroutines.isActive\n")
replace(player,'''      observer?.cancelAndJoin()
    }''','''      observer?.cancelAndJoin()
      stream?.let { (track, initial) -> reportHead(track, initial) }
      HitelRealtimeTrace.event("TRACK_INPUT_CLOSED", "bytes=$totalBytesWritten pendingSignalMarkers="+signalMarkers.size)
    }''')
replace(player,"    awaitDrain(track = track, initialFrames = 0L, totalBytesWritten = totalFrames * BYTES_PER_FRAME)",'''    HitelRealtimeTrace.event("TRACK_FINAL_DRAIN_BEGIN", "targetFrames=$totalFrames head="+track.playbackHeadPosition)
    awaitDrain(track = track, initialFrames = 0L, totalBytesWritten = totalFrames * BYTES_PER_FRAME)
    HitelRealtimeTrace.event("TRACK_FINAL_DRAIN_END", "targetFrames=$totalFrames head="+track.playbackHeadPosition)''')
print("FULLTRACE_STAGE_BOUNDARIES_APPLIED")
