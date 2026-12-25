package com.hitel.ssai

import android.app.UiAutomation
import android.content.Context
import android.graphics.Bitmap
import android.os.SystemClock
import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.test.platform.app.InstrumentationRegistry
import com.aicallagent.app.CallAccessibilityService
import com.google.gson.JsonParser
import java.io.File
import java.net.ServerSocket
import kotlin.concurrent.thread
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.*
import org.junit.Rule
import org.junit.Test

/** The server changes the home, the app follows, and a card runs a skill that somebody shared, in a real app. */
class HomeFeedTest {
    @get:Rule val compose=createAndroidComposeRule<MainActivity>()
    private val c:Context=InstrumentationRegistry.getInstrumentation().targetContext
    private val ui by lazy{InstrumentationRegistry.getInstrumentation().getUiAutomation(UiAutomation.FLAG_DONT_SUPPRESS_ACCESSIBILITY_SERVICES)}
    private fun sh(line:String)=ui.executeShellCommand(line).let{android.os.ParcelFileDescriptor.AutoCloseInputStream(it).bufferedReader().use{r->r.readText()}}
    private fun until(what:String,ms:Long=20000,test:()->Boolean){val end=SystemClock.elapsedRealtime()+ms;while(!test()){assertTrue(what,SystemClock.elapsedRealtime()<end);Thread.sleep(100)}}
    private fun shot(name:String){ui.takeScreenshot()?.let{b->File(c.getExternalFilesDir(null),"$name.png").outputStream().use{b.compress(Bitmap.CompressFormat.PNG,90,it)}}}
    private val asked=java.util.Collections.synchronizedList(mutableListOf<String>())
    private var body="";private var skill=""
    private val socket=ServerSocket(0)
    private val server=thread(isDaemon=true){runCatching{while(true)socket.accept().use{s->
        val r=s.getInputStream().bufferedReader();val head=generateSequence{r.readLine()?.takeIf{it.isNotEmpty()}}.toList();val path=head[0].split(" ")[1];asked.add(path)
        val same=head.any{it.equals("If-None-Match: \"${body.hashCode()}\"",true)}
        val (code,text)=when{path=="/ssai/home"&&same->"304 Not Modified" to "";path=="/ssai/home"->"200 OK" to body;path=="/ssai/skills/open-page"&&skill.isNotEmpty()->"200 OK" to skill;else->"404 Not Found" to "{}"}
        val b=text.toByteArray();s.getOutputStream().apply{write(("HTTP/1.1 $code\r\nETag: \"${body.hashCode()}\"\r\nContent-Length: ${b.size}\r\nConnection: close\r\n\r\n").toByteArray());write(b);flush()}
    }}}
    private val relay=LinkCenter.relay
    private fun fresh(){File(c.filesDir,"home.json").delete();c.getSharedPreferences("ssai-home",Context.MODE_PRIVATE).edit().clear().commit()}
    @After fun tidy(){LinkCenter.relay=relay;socket.close();fresh();DeviceKey.clear(c);AppPrefs.setEnabled(c,false);SkillBook.skills.forEach{SkillBook.forget(it.id)}
        c.getSharedPreferences("ssai-native-v1",Context.MODE_PRIVATE).edit().clear().commit()}

    @Test fun theServerDecidesTheHomeAndItsSkills(){
        sh("settings put secure enabled_accessibility_services com.hitel.ssai/com.aicallagent.app.CallAccessibilityService");sh("settings put secure accessibility_enabled 1")
        until("accessibility service"){CallAccessibilityService.isServiceConnected()}
        AppPrefs.setEnabled(c,true)
        val o=JsonParser.parseString(c.assets.open("home.json").bufferedReader().use{it.readText()}).asJsonObject
        o.getAsJsonArray("apps").add(JsonParser.parseString("""{"id":"set","name":"설정","package":"com.android.settings"}"""))
        o.getAsJsonArray("skills").add(JsonParser.parseString("""{"id":"open-page","category":"설정","app":"set","title":"설정 화면 열기","goal":"{메뉴} 열기","answer":false,"shared":"shared","edited":9}"""))
        val season=JsonParser.parseString("""{"id":"season","kind":"photos","title":"연말에 하면 좋은 일","items":[{"photo":"cafe","label":"인터넷 설정","do":{"say":"인터넷 설정을 열어 줘","use":[{"skill":"open-page","values":{"메뉴":"Network & internet"}}]}}]}""")
        val all=o.remove("sections").asJsonArray;val next=com.google.gson.JsonArray().apply{add(season);all.filter{it.asJsonObject["id"].asString!="day"&&it.asJsonObject["id"].asString!="night"}.sortedByDescending{it.asJsonObject["id"].asString=="shared"}.forEach{add(it)}}
        o.add("sections",next);body=o.toString()
        // What somebody else's phone learned, as the server hands it out.
        skill=SkillFile.write(Skill(app="설정",pkg="com.android.settings",goal="{메뉴} 열기",phrases=listOf("설정에서 {메뉴} 열어 줘"),slots=listOf("메뉴"),steps=listOf(SkillStep("open",text="설정"),SkillStep("tap",Mark(label="{메뉴}",slot=true)))))
        compose.onNodeWithText("연말에 하면 좋은 일").assertDoesNotExist()
        LinkCenter.relay="http://127.0.0.1:"+socket.localPort
        runBlocking{HomeFeed.refresh(c,true)}
        compose.waitForIdle();compose.onNodeWithText("연말에 하면 좋은 일").assertExists();compose.onNodeWithText("새로 공유된 스킬").assertExists();shot("home-from-server")
        // Asked again, nothing is sent again; and what came is there without a server.
        runBlocking{HomeFeed.refresh(c,true)};assertEquals(2,asked.count{it=="/ssai/home"});assertTrue(HomeDoc.read(File(c.filesDir,"home.json").readText()).sections.any{it.id=="season"})
        AppCenter.brain={object:Brain{override suspend fun think(system:String,user:String):String{throw AssertionError("no AI expected\n$user")}}}
        compose.onNodeWithText("인터넷 설정").performClick()
        val store=SsaiStore.get(c)
        until("the job to end",60000){store.state.chats.any{it.title=="인터넷 설정을 열어 줘"&&it.job?.status?.active==false&&it.job.status!=JobStatus.WAITING}}
        val job=store.state.chats.first{it.title=="인터넷 설정을 열어 줘"}.job!!
        assertEquals(job.toString(),JobStatus.DONE,job.status);assertTrue(job.replay);assertEquals(0,job.thinks);assertTrue("/ssai/skills/open-page" in asked)
        assertEquals(Origin.TAKEN,SkillBook.note(SkillBook.skills.single().id).origin);Thread.sleep(600);shot("home-skill-done")
        // A server that answers with nonsense changes nothing.
        body="<html>";runBlocking{HomeFeed.refresh(c,true)};assertTrue(HomeFeed.doc.sections.any{it.id=="season"})
    }
}
