package com.hitel.ssai

import android.app.UiAutomation
import android.graphics.Bitmap
import android.os.SystemClock
import android.util.Log
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.aicallagent.app.CallAccessibilityService
import com.aicallagent.app.local.LocalModelRuntime
import java.io.File
import org.junit.Assert.*
import org.junit.Assume.assumeTrue
import org.junit.Test
import org.junit.runner.RunWith

/** The real Gemma 4 E2B on the emulator's processor: slow, but the same model and the same path as on a phone. */
@RunWith(AndroidJUnit4::class)
class GemmaLearnTest {
    private val inst=InstrumentationRegistry.getInstrumentation()
    private val c=inst.targetContext
    private val ui by lazy{inst.getUiAutomation(UiAutomation.FLAG_DONT_SUPPRESS_ACCESSIBILITY_SERVICES)}
    private fun sh(line:String)=ui.executeShellCommand(line).let{android.os.ParcelFileDescriptor.AutoCloseInputStream(it).bufferedReader().use{r->r.readText()}}
    private fun until(what:String,ms:Long,test:()->Boolean){val end=SystemClock.elapsedRealtime()+ms;while(!test()){assertTrue(what,SystemClock.elapsedRealtime()<end);Thread.sleep(500)}}
    private fun main(run:()->Unit)=inst.runOnMainSync(run)
    private fun log(t:String)=t.lines().forEach{Log.i("GemmaTest",it.take(900))}
    private fun shot(name:String){ui.takeScreenshot()?.let{b->File(c.getExternalFilesDir(null),"$name.png").outputStream().use{b.compress(Bitmap.CompressFormat.PNG,90,it)}}}

    @Test fun gemmaLearnsOnTheDevice(){
        val file=File("/data/local/tmp/gemma.litertlm")
        assumeTrue(file.canRead())
        sh("settings put secure enabled_accessibility_services com.hitel.ssai/com.aicallagent.app.CallAccessibilityService")
        sh("settings put secure accessibility_enabled 1");sh("svc power stayon true");sh("wm dismiss-keyguard");sh("settings put global hide_error_dialogs 1")
        log("abi "+android.os.Build.SUPPORTED_ABIS.joinToString()+" memory "+ModelCatalog.memory(c)+"GB")
        val r=LocalModelRuntime.get(c)
        assertTrue(r.importSelectedModel({file.inputStream()},file.length(),"gemma-4-E2B-it.litertlm"))
        until("import",400_000){!r.snapshot().busy}
        log("import error=[${r.snapshot().error}] model="+Ai.name(c,AiUse.APPS))
        assertEquals("Gemma 4 E2B",Ai.name(c,AiUse.APPS))
        main{AppCenter.start(c);AppPrefs.setEnabled(c,true);AppCenter.scripted=false
            val real=object:Brain{
                private suspend fun timed(kind:String,user:String,run:suspend()->String):String{val t=SystemClock.elapsedRealtime();val a=runCatching{run()};log("$kind ${SystemClock.elapsedRealtime()-t}ms in=${user.length} out="+a.fold({it},{"ERROR "+it.message}));return a.getOrThrow()}
                override suspend fun think(system:String,user:String)=timed("think",user){log("PROMPT "+user);Ai.think(c,AiUse.APPS,system,user)}
                override suspend fun act(system:String,user:String,opened:Boolean)=timed("act",user){log("PROMPT "+user);Ai.think(c,AiUse.APPS,AppRunner.toolRules(opened),user,AppAction.offer(opened))}
            }
            AppCenter.brain={real}}
        until("service",20_000){CallAccessibilityService.isServiceConnected()}
        // One thing, worked out by Gemma from the screen.
        main{AppCenter.learn("com.android.settings","Network & internet 열기","Network & internet")}
        until("one task",1_500_000){AppCenter.learning?.running==false}
        val one=AppCenter.learning!!;shot("gemma-one")
        log("ONE kept=${one.kept.size} note=${one.detail} "+one.kept.map{it.goal+" "+it.phrases+" "+it.steps.map{s->AppRunner.label(s,emptyMap())}})
        // Two steps, and Gemma itself has to see that it is done.
        main{AppCenter.learn("com.android.settings","Display 설정에서 Dark theme 스위치가 있는 화면까지 가기")}
        until("two steps",1_500_000){AppCenter.learning?.running==false}
        val two=AppCenter.learning!!
        log("TWO kept=${two.kept.size} note=${two.detail} "+two.kept.map{it.goal+" "+it.steps.map{s->AppRunner.label(s,emptyMap())}})
        // A whole app: map, names by Gemma, practice.
        val pkg=listOf("com.google.android.deskclock","com.android.deskclock","com.google.android.contacts","com.android.settings").first{InstalledApps.has(c,it)}
        main{AppCenter.learn(pkg)}
        until("whole app",2_400_000){AppCenter.learning?.running==false}
        val all=AppCenter.learning!!;shot("gemma-all")
        log("ALL pkg=$pkg pages=${all.map?.pages?.size} tried=${all.tried} kept=${all.kept.size} named=${all.named} note=${all.detail}")
        all.map?.let{log(it.outline())}
        all.kept.forEach{log("SKILL "+it.goal+" | "+it.phrases+" | "+it.steps.map{s->AppRunner.label(s,emptyMap())})}
        all.kept.firstOrNull()?.let{log(SkillBook.text(it))}
        assertTrue("Gemma named nothing",all.named)
        assertTrue("kept ${all.kept.size}",all.kept.isNotEmpty())
        assertTrue("one task was not learned: ${one.detail}",one.kept.isNotEmpty())
    }
}
