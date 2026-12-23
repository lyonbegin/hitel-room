package com.hitel.ssai

import android.app.UiAutomation
import android.content.Context
import android.graphics.Bitmap
import android.os.SystemClock
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.aicallagent.app.CallAccessibilityService
import java.io.File
import java.net.URL
import java.util.concurrent.CountDownLatch
import java.util.concurrent.TimeUnit
import org.junit.After
import org.junit.Assert.*
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith

/** Works in the emulator's real Settings app through the real accessibility service. Only the model is scripted. */
@RunWith(AndroidJUnit4::class)
class AppControlTest {
    private val inst=InstrumentationRegistry.getInstrumentation()
    private val c:Context=inst.targetContext
    // Without this flag the test framework would switch accessibility services off.
    private val ui by lazy{inst.getUiAutomation(UiAutomation.FLAG_DONT_SUPPRESS_ACCESSIBILITY_SERVICES)}
    private fun sh(line:String)=ui.executeShellCommand(line).let{android.os.ParcelFileDescriptor.AutoCloseInputStream(it).bufferedReader().use{r->r.readText()}}
    private fun until(what:String,ms:Long=20000,test:()->Boolean){val end=SystemClock.elapsedRealtime()+ms;while(!test()){assertTrue(what,SystemClock.elapsedRealtime()<end);Thread.sleep(100)}}
    private fun shot(name:String){ui.takeScreenshot()?.let{b->File(c.getExternalFilesDir(null),"$name.png").outputStream().use{b.compress(Bitmap.CompressFormat.PNG,90,it)}}}
    private val store get()=SsaiStore.get(c)
    private fun main(run:()->Unit)=inst.runOnMainSync(run)

    @Before fun setUp(){
        sh("settings put secure enabled_accessibility_services com.hitel.ssai/com.aicallagent.app.CallAccessibilityService")
        sh("settings put secure accessibility_enabled 1")
        sh("input keyevent KEYCODE_WAKEUP");sh("wm dismiss-keyguard")
        DeviceKey.save(c,"sk-test-"+"0".repeat(24))
        main{AppCenter.start(c);AppPrefs.setEnabled(c,true);AppCenter.scripted=true}
        until("accessibility service"){CallAccessibilityService.isServiceConnected()}
    }
    @After fun tidy(){DeviceKey.clear(c);AppPrefs.setEnabled(c,false);AppCenter.scripted=false;SkillBook.skills.forEach{SkillBook.forget(it.id)}}

    /** Answers each question with the first rule whose words are on the screen it is shown. */
    private fun plan(vararg rules:Pair<String,(String)->String>)=object:Brain{
        var at=0;val seen=mutableListOf<String>()
        override suspend fun think(system:String,user:String):String{seen.add(user);assertTrue("too many questions:\n$user",at<rules.size);val (words,make)=rules[at++]
            val line=user.lines().firstOrNull{it.trim().startsWith("[n")&&it.contains(words)}.orEmpty();return make(Regex("n\\d+").find(line)?.value.orEmpty())}
    }
    private fun run(said:String,job:AppJob,brain:Brain):AppJob {
        val chat=Chat(title=said,turns=listOf(Turn("user",said),Turn("assistant","할게요.")))
        AppCenter.brain={brain}
        main{store.update{it.putChat(AppCenter.offer(chat,said,job))};AppCenter.begin(chat.id)}
        until("job to end",60000){store.state.chats.first{it.id==chat.id}.job!!.status.let{!it.active}}
        val now=store.state.chats.first{it.id==chat.id}
        android.util.Log.i("AppControlTest",now.job.toString()+" / "+now.turns.last().text)
        return now.job!!
    }
    private val silent=object:Brain{override suspend fun think(system:String,user:String):String{throw AssertionError("no AI expected\n$user")}}

    @Test fun learnsAMenuOnceAndOpensAnotherWithoutAi(){
        val said="설정에서 Network & internet 열어 줘"
        val first=run(said,AppJob(app="설정",goal="{메뉴} 열기",values=mapOf("메뉴" to "Network & internet")),
            plan("" to {"""{"action":"open"}"""},"\"Network & internet" to {"""{"action":"tap","node":"$it"}"""},"" to {"""{"action":"done","result":"열었어요."}"""}))
        assertEquals(JobStatus.DONE,first.status);shot("app-learned")
        val skill=SkillBook.find(first.skill)!!
        assertEquals(listOf("open","tap"),skill.steps.map{it.kind})
        var again:AppJob?=null
        main{again=AppCenter.recall("설정에서 Connected devices 열어줘")}
        assertEquals("Connected devices",again!!.values["메뉴"])
        val second=run("설정에서 Connected devices 열어줘",again!!,silent)
        assertEquals(second.toString(),JobStatus.DONE,second.status);assertTrue(second.replay);assertEquals(0,second.thinks)
        Thread.sleep(700);shot("app-replayed")
        until("connected devices page"){ui.rootInActiveWindow?.findAccessibilityNodeInfosByText("Pair new device")?.isNotEmpty()==true||ui.rootInActiveWindow?.findAccessibilityNodeInfosByText("Connection preferences")?.isNotEmpty()==true}
        assertTrue("replay ${second.ms}ms, learning ${first.ms}ms",second.ms<first.ms+1500)
    }
    @Test fun typesANewWordWhenRepeating(){
        val job=AppJob(app="설정",goal="{검색어} 검색",values=mapOf("검색어" to "battery"))
        val first=run("설정에서 battery 검색해 줘",job,plan("" to {"""{"action":"open"}"""},"Search" to {"""{"action":"tap","node":"$it"}"""},"입력칸" to {"""{"action":"type","node":"$it","text":"battery"}"""},"" to {"""{"action":"done"}"""}))
        assertEquals(first.toString(),JobStatus.DONE,first.status)
        var again:AppJob?=null
        main{again=AppCenter.recall("설정에서 display 검색해 줘")}
        val second=run("설정에서 display 검색해 줘",again!!,silent)
        assertEquals(second.toString(),JobStatus.DONE,second.status);shot("app-search")
        until("typed word"){ui.rootInActiveWindow?.findAccessibilityNodeInfosByText("display")?.any{it.isEditable}==true}
    }
    /** Walks through the real Settings app, makes skills, practises them, and runs one. No model: names fall back to plain ones. */
    @Test fun learnsAWholeApp(){
        val facts=AppReader.read(c,"com.android.settings","Settings")
        android.util.Log.i("AppControlTest","facts links=${facts.links.size} ${facts.links.take(4)} shortcuts=${facts.shortcuts} search=${facts.search} layouts=${facts.layouts} words=${facts.words.take(12)}")
        AppCenter.brain={object:Brain{override suspend fun think(system:String,user:String)="모르겠습니다"}}
        main{AppCenter.learn("com.android.settings")}
        until("learning to end",1_500_000){AppCenter.learning?.running==false}
        val l=AppCenter.learning!!
        android.util.Log.i("AppControlTest","learned pages=${l.map?.pages?.size} taps=${l.map?.taps} tried=${l.tried} kept=${l.kept.size} note=${l.detail}")
        l.map?.outline()?.lines()?.forEach{android.util.Log.i("AppControlTest",it.take(300))}
        l.kept.forEach{android.util.Log.i("AppControlTest","skill "+it.goal+" / "+it.phrases+" / "+it.steps.map{s->AppRunner.label(s,emptyMap())})}
        shot("app-learn-done")
        assertTrue("pages ${l.map?.pages?.size}",(l.map?.pages?.size?:0)>=5)
        assertTrue("kept ${l.kept.size} of ${l.tried}",l.kept.size>=3)
        val file=File(c.filesDir,"skills").walk().first{it.name=="SKILL.md"}
        assertNotNull(SkillFile.read(file.readText()))
        val s=l.kept.first{it.slots.isEmpty()}
        var j:AppJob?=null
        main{j=AppCenter.recall(s.phrases[0])}
        assertNotNull(s.phrases.toString(),j)
        assertEquals(JobStatus.DONE,run(s.phrases[0],j!!,silent).status)
    }
    @Test fun aMissingAppIsOfferedForInstalling(){
        val chat=Chat(title="택시",turns=listOf(Turn("user","택시 불러 줘")))
        main{store.update{it.putChat(AppCenter.offer(chat,"택시 불러 줘",listOf(AppJob(app="카카오 T",goal="{도착지}까지 택시 부르기",values=mapOf("도착지" to "수원역")))))};AppCenter.begin(chat.id)}
        val j=store.state.chats.first{it.id==chat.id}.job!!
        assertEquals(JobStatus.INSTALL,j.status);assertEquals("com.kakao.taxi",j.pkg);assertNull(AppCenter.live)
        assertTrue(AppCenter.asked("지금 광화문에서 수원역까지 가는데 가장 빠른 방법을 알아봐 주고 택시도 좀 잡아 줘"))
    }
    @Test fun outsideAJobOtherAppsAreNotWatched(){
        assertNotNull(CallAccessibilityService.live().serviceInfo.packageNames)
        assertEquals(2,CallAccessibilityService.live().serviceInfo.packageNames.size)
    }
    @Test fun supertonicSpeaksKorean(){
        val f=Tts.SUPERTONIC.file!!
        if(VoiceFiles.path(c,f)==null){
            val part=File(c.cacheDir,"voice.part")
            URL(f.url).openStream().use{i->part.outputStream().use{i.copyTo(it,65536)}}
            VoiceFiles.settle(c,f,part)
        }
        assertNotNull(VoiceFiles.path(c,f))
        var samples=0L;var peak=0f;var rate=0;var why:String?=null;val done=CountDownLatch(1)
        lateinit var mouth:SupertonicMouth
        main{mouth=SupertonicMouth(c);mouth.tap={s,r->samples+=s.size;rate=r;s.forEach{peak=maxOf(peak,kotlin.math.abs(it))}};mouth.speak("안녕하세요. 싸이입니다.","ko-KR"){why=it;done.countDown()}}
        assertTrue("speech did not finish",done.await(120,TimeUnit.SECONDS));assertEquals("",why)
        assertTrue("$samples samples at $rate, peak $peak",samples>rate/2&&peak>.05f)
        main{mouth.close()}
    }
}
