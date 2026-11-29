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

# Diagnostic-only PCM trace; original statements remain byte-for-byte unchanged.
_PCM_TRACE_SPECS = [
  [
    "ui/llmchat/LlmChatModelHelper.kt",
    "resultListener(text, false, thinking)",
    "B",
    "LLM_PARTIAL",
    "chars=${text.length}",
    0
  ],
  [
    "ui/llmchat/LlmChatModelHelper.kt",
    "resultListener(\"\", true, null)",
    "B",
    "LLM_DONE",
    "",
    1
  ],
  [
    "ui/llmchat/LlmChatModelHelper.kt",
    "resultListener(\"\", true, null)",
    "B",
    "LLM_CANCEL_DONE",
    "",
    2
  ],
  [
    "customtasks/xrlanguageteacher/viewmodels/XrLanguageTeacherLessonController.kt",
    "startStreamingTts(persona)",
    "B",
    "TURN_START",
    "turn=$turnEpoch",
    0
  ],
  [
    "customtasks/xrlanguageteacher/viewmodels/XrLanguageTeacherLessonController.kt",
    "resultListener = { partialResult, done, _ ->",
    "A",
    "XR_CALLBACK",
    "turn=$turnEpoch chars=${partialResult.length} done=$done",
    0
  ],
  [
    "customtasks/xrlanguageteacher/viewmodels/XrLanguageTeacherLessonController.kt",
    "if (streamingState.isReplyComplete && !sawReplyClose) {",
    "B",
    "XR_REPLY_STATE",
    "turn=$turnEpoch complete=${streamingState.isReplyComplete} sawClose=$sawReplyClose",
    0
  ],
  [
    "customtasks/xrlanguageteacher/viewmodels/XrLanguageTeacherLessonController.kt",
    "if (done) {",
    "B",
    "XR_DONE_CHECK",
    "turn=$turnEpoch done=$done",
    0
  ],
  [
    "customtasks/xrlanguageteacher/viewmodels/XrLanguageTeacherLessonController.kt",
    "enqueueMixedReply(streamingState.replyWithTargetTags.ifEmpty { parsed.replyWithTargetTags }, true)",
    "B",
    "FINAL_SEND",
    "turn=$turnEpoch",
    0
  ],
  [
    "customtasks/xrlanguageteacher/viewmodels/XrLanguageTeacherLessonController.kt",
    "finishStreamingTts()",
    "B",
    "FINISH_REQUEST",
    "turn=$turnEpoch",
    1
  ],
  [
    "customtasks/xrlanguageteacher/viewmodels/XrLanguageTeacherLessonController.kt",
    "val sent = ttsChannel?.trySend(MultilingualTtsSegment(text = part, languageCode = \"na\", isTargetLanguage = false))",
    "B",
    "TEXT_SEND_BEGIN",
    "turn=$turnEpoch q=${System.identityHashCode(ttsChannel)} chars=${part.length} hash=${part.hashCode()} done=$done",
    0
  ],
  [
    "customtasks/xrlanguageteacher/viewmodels/XrLanguageTeacherLessonController.kt",
    "val sent = ttsChannel?.trySend(MultilingualTtsSegment(text = part, languageCode = \"na\", isTargetLanguage = false))",
    "A",
    "TEXT_SEND_RETURN",
    "q=${System.identityHashCode(ttsChannel)} ok=${sent?.isSuccess} hash=${part.hashCode()}",
    0
  ],
  [
    "customtasks/xrlanguageteacher/models/XrMixedSpeechBuffer.kt",
    "if (end < 0 && !done) break",
    "B",
    "BOUNDARY",
    "done=$done end=$end chars=${rest.length}",
    0
  ],
  [
    "customtasks/xrlanguageteacher/models/XrMixedSpeechBuffer.kt",
    "return out",
    "B",
    "BUFFER_RETURN",
    "done=$done parts=${out.size} committed=${committed.length}",
    0
  ],
  [
    "customtasks/xrlanguageteacher/services/XrLanguageTeacherTtsCoordinator.kt",
    "ttsChannel?.close()",
    "B",
    "TEXT_CLOSE_BEGIN",
    "q=${System.identityHashCode(ttsChannel)}",
    1
  ],
  [
    "customtasks/xrlanguageteacher/services/XrLanguageTeacherTtsCoordinator.kt",
    "ttsChannel?.close()",
    "A",
    "TEXT_CLOSE_RETURN",
    "q=${System.identityHashCode(ttsChannel)}",
    1
  ],
  [
    "customtasks/xrlanguageteacher/services/XrLanguageTeacherTtsCoordinator.kt",
    "ttsChannel = channel",
    "A",
    "TEXT_CHANNEL_CREATED",
    "q=${System.identityHashCode(channel)} epoch=$playbackEpoch",
    0
  ],
  [
    "customtasks/xrlanguageteacher/services/XrLanguageTeacherTtsCoordinator.kt",
    "previousPlaybackJob?.cancelAndJoin()",
    "B",
    "SETUP_WAIT_BEGIN",
    "epoch=$playbackEpoch",
    1
  ],
  [
    "customtasks/xrlanguageteacher/services/XrLanguageTeacherTtsCoordinator.kt",
    "pendingStopJob?.join()",
    "A",
    "SETUP_WAIT_RETURN",
    "epoch=$playbackEpoch",
    1
  ],
  [
    "customtasks/xrlanguageteacher/services/XrLanguageTeacherTtsCoordinator.kt",
    "prepareTtsJob?.join()",
    "A",
    "PREPARE_RETURN",
    "epoch=$playbackEpoch",
    2
  ],
  [
    "customtasks/xrlanguageteacher/services/XrLanguageTeacherTtsCoordinator.kt",
    "block()",
    "B",
    "PLAYBACK_BLOCK_ENTER",
    "epoch=$playbackEpoch",
    0
  ],
  [
    "customtasks/xrlanguageteacher/services/XrLanguageTeacherTtsCoordinator.kt",
    "val preparedQueue = Channel<PreparedTtsSegment>(capacity = Channel.UNLIMITED)",
    "A",
    "PREPARED_CREATED",
    "q=${System.identityHashCode(preparedQueue)}",
    0
  ],
  [
    "customtasks/xrlanguageteacher/services/XrLanguageTeacherTtsCoordinator.kt",
    "val producerJob =",
    "B",
    "PRODUCER_LAUNCH",
    "q=${System.identityHashCode(preparedQueue)}",
    0
  ],
  [
    "customtasks/xrlanguageteacher/services/XrLanguageTeacherTtsCoordinator.kt",
    "segmentsFlow.collect { segment ->",
    "A",
    "TEXT_RECEIVE",
    "q=${System.identityHashCode(preparedQueue)} chars=${segment.text.length} hash=${segment.text.hashCode()} filler=${segment.isFiller}",
    0
  ],
  [
    "customtasks/xrlanguageteacher/services/XrLanguageTeacherTtsCoordinator.kt",
    "val unusedSend = pcmChannel.trySend(slice)",
    "A",
    "FILLER_PCM_SEND",
    "pcmQ=${System.identityHashCode(pcmChannel)} chunk=${System.identityHashCode(slice)} bytes=${slice.size} ok=${unusedSend.isSuccess}",
    0
  ],
  [
    "customtasks/xrlanguageteacher/services/XrLanguageTeacherTtsCoordinator.kt",
    "return@collect",
    "B",
    "FILLER_PREPARED",
    "q=${System.identityHashCode(preparedQueue)} pcmQ=${System.identityHashCode(pcmChannel)} ok=${unused.isSuccess}",
    1
  ],
  [
    "customtasks/xrlanguageteacher/services/XrLanguageTeacherTtsCoordinator.kt",
    "val streamJob =",
    "B",
    "PREPARED_SEND",
    "q=${System.identityHashCode(preparedQueue)} pcmQ=${System.identityHashCode(pcmChannel)} ok=${unused.isSuccess} chars=${segment.text.length} filler=${segment.isFiller}",
    0
  ],
  [
    "customtasks/xrlanguageteacher/services/XrLanguageTeacherTtsCoordinator.kt",
    "stream.flow.collect { chunk ->",
    "A",
    "ENGINE_PCM_RECEIVE",
    "pcmQ=${System.identityHashCode(pcmChannel)} chunk=${System.identityHashCode(chunk)} bytes=${chunk.size}",
    0
  ],
  [
    "customtasks/xrlanguageteacher/services/XrLanguageTeacherTtsCoordinator.kt",
    "val unusedSend = pcmChannel.trySend(chunk)",
    "A",
    "PCM_QUEUE_SEND",
    "pcmQ=${System.identityHashCode(pcmChannel)} chunk=${System.identityHashCode(chunk)} bytes=${chunk.size} ok=${unusedSend.isSuccess}",
    0
  ],
  [
    "customtasks/xrlanguageteacher/services/XrLanguageTeacherTtsCoordinator.kt",
    "pcmChannel.close()",
    "B",
    "PCM_CLOSE_BEGIN",
    "pcmQ=${System.identityHashCode(pcmChannel)}",
    2
  ],
  [
    "customtasks/xrlanguageteacher/services/XrLanguageTeacherTtsCoordinator.kt",
    "pcmChannel.close()",
    "A",
    "PCM_CLOSE_RETURN",
    "pcmQ=${System.identityHashCode(pcmChannel)}",
    2
  ],
  [
    "customtasks/xrlanguageteacher/services/XrLanguageTeacherTtsCoordinator.kt",
    "preparedQueue.close()",
    "B",
    "PREPARED_CLOSE_BEGIN",
    "q=${System.identityHashCode(preparedQueue)}",
    0
  ],
  [
    "customtasks/xrlanguageteacher/services/XrLanguageTeacherTtsCoordinator.kt",
    "preparedQueue.close()",
    "A",
    "PREPARED_CLOSE_RETURN",
    "q=${System.identityHashCode(preparedQueue)}",
    0
  ],
  [
    "customtasks/xrlanguageteacher/services/XrLanguageTeacherTtsCoordinator.kt",
    "var usedStreamingTrack = false",
    "B",
    "PRODUCER_LAUNCH_RETURN",
    "q=${System.identityHashCode(preparedQueue)}",
    0
  ],
  [
    "customtasks/xrlanguageteacher/services/XrLanguageTeacherTtsCoordinator.kt",
    "for (prepared in preparedQueue) {",
    "B",
    "CONSUMER_ENTER",
    "q=${System.identityHashCode(preparedQueue)}",
    0
  ],
  [
    "customtasks/xrlanguageteacher/services/XrLanguageTeacherTtsCoordinator.kt",
    "for (prepared in preparedQueue) {",
    "A",
    "PREPARED_RECEIVE",
    "q=${System.identityHashCode(preparedQueue)} chars=${prepared.rawText.length} hash=${prepared.rawText.hashCode()} filler=${prepared.isFiller}",
    0
  ],
  [
    "customtasks/xrlanguageteacher/services/XrLanguageTeacherTtsCoordinator.kt",
    "val wroteAudio =",
    "B",
    "PLAYSTREAM_CALL",
    "pcmQ=${System.identityHashCode(prepared.pcmChannel)} filler=${prepared.isFiller}",
    0
  ],
  [
    "customtasks/xrlanguageteacher/services/XrLanguageTeacherTtsCoordinator.kt",
    "if (wroteAudio) {",
    "B",
    "PLAYSTREAM_RETURN",
    "pcmQ=${System.identityHashCode(prepared.pcmChannel)} wrote=$wroteAudio",
    0
  ],
  [
    "customtasks/xrlanguageteacher/services/XrLanguageTeacherTtsCoordinator.kt",
    "prepared.playbackDone.complete(Unit)",
    "B",
    "PLAYBACK_DONE",
    "pcmQ=${System.identityHashCode(prepared.pcmChannel)}",
    0
  ],
  [
    "customtasks/xrlanguageteacher/services/XrLanguageTeacherTtsCoordinator.kt",
    "producerJob.join()",
    "B",
    "CONSUMER_EXIT",
    "q=${System.identityHashCode(preparedQueue)}",
    0
  ],
  [
    "customtasks/xrlanguageteacher/services/XrLanguageTeacherTtsCoordinator.kt",
    "producerJob.join()",
    "A",
    "PRODUCER_JOIN_RETURN",
    "q=${System.identityHashCode(preparedQueue)}",
    0
  ],
  [
    "services/tts/SupertonicTtsEngine.kt",
    "val pcm=resampler.convert(samples)",
    "B",
    "NATIVE_PCM_CALLBACK",
    "samples=${samples.size} hash=${text.hashCode()} epoch=$jobEpoch",
    0
  ],
  [
    "services/tts/SupertonicTtsEngine.kt",
    "val pcm=resampler.convert(samples)",
    "A",
    "RESAMPLE_RETURN",
    "chunk=${System.identityHashCode(pcm)} bytes=${pcm.size} hash=${text.hashCode()}",
    0
  ],
  [
    "services/tts/SupertonicTtsEngine.kt",
    "val sent=runBlocking { runCatching { producer.send(pcm) }.isSuccess }",
    "B",
    "ENGINE_SEND_BEGIN",
    "chunk=${System.identityHashCode(pcm)} bytes=${pcm.size}",
    0
  ],
  [
    "services/tts/SupertonicTtsEngine.kt",
    "val sent=runBlocking { runCatching { producer.send(pcm) }.isSuccess }",
    "A",
    "ENGINE_SEND_RETURN",
    "chunk=${System.identityHashCode(pcm)} ok=$sent",
    0
  ],
  [
    "services/tts/SupertonicTtsEngine.kt",
    "if(epoch.get()==jobEpoch && producer.isActive) {",
    "B",
    "NATIVE_RETURN",
    "hash=${text.hashCode()} samples24k=$samplesOut epoch=$jobEpoch",
    0
  ],
  [
    "customtasks/xrlanguageteacher/services/PcmAudioStreamPlayer.kt",
    "val (track, initialFrames) = getOrCreateTrackWithFrameOffset()",
    "B",
    "TRACK_ACQUIRE_BEGIN",
    "",
    0
  ],
  [
    "customtasks/xrlanguageteacher/services/PcmAudioStreamPlayer.kt",
    "val (track, initialFrames) = getOrCreateTrackWithFrameOffset()",
    "A",
    "TRACK_ACQUIRE_RETURN",
    "track=${System.identityHashCode(track)} initialFrames=$initialFrames",
    0
  ],
  [
    "customtasks/xrlanguageteacher/services/PcmAudioStreamPlayer.kt",
    "pcmFlow.collect { pcmChunk ->",
    "A",
    "PLAYER_PCM_RECEIVE",
    "track=${System.identityHashCode(track)} chunk=${System.identityHashCode(pcmChunk)} bytes=${pcmChunk.size}",
    0
  ],
  [
    "customtasks/xrlanguageteacher/services/PcmAudioStreamPlayer.kt",
    "val written = writeChunk(track, pcmChunk)",
    "B",
    "PLAYER_WRITE_CALL",
    "chunk=${System.identityHashCode(pcmChunk)} bytes=${pcmChunk.size}",
    0
  ],
  [
    "customtasks/xrlanguageteacher/services/PcmAudioStreamPlayer.kt",
    "val written = writeChunk(track, pcmChunk)",
    "A",
    "PLAYER_WRITE_RETURN",
    "chunk=${System.identityHashCode(pcmChunk)} written=$written",
    0
  ],
  [
    "customtasks/xrlanguageteacher/services/PcmAudioStreamPlayer.kt",
    "if (totalBytesWritten <= 0L) {",
    "B",
    "PCM_FLOW_END",
    "bytes=$totalBytesWritten",
    0
  ],
  [
    "customtasks/xrlanguageteacher/services/PcmAudioStreamPlayer.kt",
    "awaitDrain(track = track, initialFrames = initialFrames, totalBytesWritten = totalBytesWritten)",
    "B",
    "DRAIN_CALL",
    "bytes=$totalBytesWritten",
    0
  ],
  [
    "customtasks/xrlanguageteacher/services/PcmAudioStreamPlayer.kt",
    "awaitDrain(track = track, initialFrames = initialFrames, totalBytesWritten = totalBytesWritten)",
    "A",
    "DRAIN_RETURN",
    "bytes=$totalBytesWritten",
    0
  ],
  [
    "customtasks/xrlanguageteacher/services/PcmAudioStreamPlayer.kt",
    "existing.play()",
    "B",
    "TRACK_REUSE_PLAY_BEGIN",
    "track=${System.identityHashCode(existing)}",
    0
  ],
  [
    "customtasks/xrlanguageteacher/services/PcmAudioStreamPlayer.kt",
    "existing.play()",
    "A",
    "TRACK_REUSE_PLAY_RETURN",
    "track=${System.identityHashCode(existing)}",
    0
  ],
  [
    "customtasks/xrlanguageteacher/services/PcmAudioStreamPlayer.kt",
    "track.play()",
    "B",
    "TRACK_NEW_PLAY_BEGIN",
    "track=${System.identityHashCode(track)}",
    0
  ],
  [
    "customtasks/xrlanguageteacher/services/PcmAudioStreamPlayer.kt",
    "track.play()",
    "A",
    "TRACK_NEW_PLAY_RETURN",
    "track=${System.identityHashCode(track)}",
    0
  ],
  [
    "customtasks/xrlanguageteacher/services/PcmAudioStreamPlayer.kt",
    "val written = track.write(pcmChunk, 0, pcmChunk.size)",
    "B",
    "AUDIO_WRITE_BEGIN",
    "track=${System.identityHashCode(track)} chunk=${System.identityHashCode(pcmChunk)} bytes=${pcmChunk.size} head=${runCatching { track.playbackHeadPosition }.getOrDefault(-1)}",
    0
  ],
  [
    "customtasks/xrlanguageteacher/services/PcmAudioStreamPlayer.kt",
    "val written = track.write(pcmChunk, 0, pcmChunk.size)",
    "A",
    "AUDIO_WRITE_RETURN",
    "track=${System.identityHashCode(track)} chunk=${System.identityHashCode(pcmChunk)} written=$written head=${runCatching { track.playbackHeadPosition }.getOrDefault(-1)}",
    0
  ],
  [
    "customtasks/xrlanguageteacher/services/PcmAudioStreamPlayer.kt",
    "if (currentHead >= targetHead) return",
    "B",
    "DRAIN_CHECK",
    "head=$currentHead target=$targetHead",
    0
  ],
  [
    "customtasks/xrlanguageteacher/services/PcmAudioStreamPlayer.kt",
    "override fun onMarkerReached(t: AudioTrack?) {",
    "A",
    "DRAIN_MARKER",
    "target=$targetHead",
    0
  ],
  [
    "customtasks/xrlanguageteacher/services/PcmAudioStreamPlayer.kt",
    "cont.resume(Unit)",
    "B",
    "DRAIN_RESUME_MARKER",
    "target=$targetHead",
    1
  ],
  [
    "customtasks/xrlanguageteacher/services/PcmAudioStreamPlayer.kt",
    "cont.resume(Unit)",
    "B",
    "DRAIN_RESUME_FALLBACK",
    "target=$targetHead",
    2
  ],
  [
    "customtasks/xrlanguageteacher/services/PcmAudioStreamPlayer.kt",
    "track.pause()",
    "B",
    "TRACK_PAUSE",
    "track=${System.identityHashCode(track)}",
    1
  ],
  [
    "customtasks/xrlanguageteacher/services/PcmAudioStreamPlayer.kt",
    "track.flush()",
    "B",
    "TRACK_FLUSH",
    "track=${System.identityHashCode(track)}",
    1
  ],
  [
    "customtasks/xrlanguageteacher/services/PcmAudioStreamPlayer.kt",
    "track.stop()",
    "B",
    "TRACK_STOP",
    "track=${System.identityHashCode(track)}",
    1
  ],
  [
    "services/tts/TtsAudioStreamFormat.kt",
    "setStartThresholdInFrames(1)",
    "B",
    "TRACK_THRESHOLD_SET",
    "requested=1",
    0
  ],
  [
    "services/tts/TtsAudioStreamFormat.kt",
    "setStartThresholdInFrames(1)",
    "A",
    "TRACK_THRESHOLD_RETURN",
    "actual=${startThresholdInFrames}",
    0
  ]
]
for _trace_path in dict.fromkeys(item[0] for item in _PCM_TRACE_SPECS):
    _trace_file = base / _trace_path
    _trace_original = _trace_file.read_text()
    _trace_lines = _trace_original.splitlines(keepends=True)
    _trace_inserts = {}
    for _, anchor, side, event, fields, occurrence in (item for item in _PCM_TRACE_SPECS if item[0] == _trace_path):
        hits = [i for i, line in enumerate(_trace_lines) if line.strip() == anchor]
        assert hits and (len(hits) == 1 if not occurrence else len(hits) >= occurrence), (_trace_path, event, hits)
        i = hits[(occurrence or 1) - 1]
        original = _trace_lines[i]
        indent = original[:len(original)-len(original.lstrip())]
        if side == "A" and original.rstrip().endswith("{"):
            indent += "  "
        statement = indent + 'android.util.Log.i("HITEL_PCM_TRACE", "' + event + ' tNs=${android.os.SystemClock.elapsedRealtimeNanos()} th=${Thread.currentThread().name}' + (' ' + fields if fields else '') + '")\n'
        _trace_inserts.setdefault(i + (side == "A"), []).append(statement)
    _trace_out = []
    for i in range(len(_trace_lines)+1):
        _trace_out.extend(_trace_inserts.get(i, []))
        if i < len(_trace_lines):
            _trace_out.append(_trace_lines[i])
    _trace_result = ''.join(_trace_out)
    assert ''.join(line for line in _trace_result.splitlines(keepends=True) if 'android.util.Log.i("HITEL_PCM_TRACE", ' not in line) == _trace_original
    _trace_file.write_text(_trace_result)
print("HITEL_PCM_TRACE_LOG_ONLY_APPLIED", len(_PCM_TRACE_SPECS))
