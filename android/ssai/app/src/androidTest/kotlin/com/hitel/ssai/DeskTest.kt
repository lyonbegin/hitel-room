package com.hitel.ssai

import android.content.Context
import android.graphics.Bitmap
import android.os.SystemClock
import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.test.platform.app.InstrumentationRegistry
import java.io.File
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.*
import org.junit.Assume.assumeTrue
import org.junit.Rule
import org.junit.Test

/** The app and the real server's desk. relay/desk.mjs plays the administrator. */
class DeskTest {
    @get:Rule val compose=createAndroidComposeRule<MainActivity>()
    @get:Rule val failed=object:org.junit.rules.TestWatcher(){override fun failed(e:Throwable,d:org.junit.runner.Description){runCatching{inst.uiAutomation.takeScreenshot()?.let{b->File(c.getExternalFilesDir(null),"desk-failed.png").outputStream().use{b.compress(Bitmap.CompressFormat.PNG,90,it)}}}}}
    private val inst=InstrumentationRegistry.getInstrumentation()
    private val c:Context=inst.targetContext
    private val store get()=SsaiStore.get(c)
    private val home=LinkCenter.relay
    private fun main(run:()->Unit)=inst.runOnMainSync(run)
    private fun shot(name:String){compose.waitForIdle();Thread.sleep(700);inst.uiAutomation.takeScreenshot()?.let{b->File(c.getExternalFilesDir(null),"$name.png").outputStream().use{b.compress(Bitmap.CompressFormat.PNG,90,it)}}}
    /** Asks the desk again and again, as opening the app does, until it has said so. */
    private fun until(what:String,again:Boolean=true,test:()->Boolean){val end=SystemClock.elapsedRealtime()+40000;while(!test()){assertTrue(what,SystemClock.elapsedRealtime()<end);if(again)Desk.hello(c,true);Thread.sleep(500)}}
    private fun tap(text:String){val n=compose.onAllNodesWithText(text).onFirst();runCatching{n.performScrollTo()};n.performClick()}
    private fun keys(){compose.runOnUiThread{(compose.activity.getSystemService(Context.INPUT_METHOD_SERVICE) as android.view.inputmethod.InputMethodManager).hideSoftInputFromWindow(compose.activity.window.decorView.windowToken,0)};compose.waitForIdle();Thread.sleep(900);until("not busy",false){!Desk.busy}}
    /** Messages at the bottom would take a tap meant for a button under them. */
    private fun quiet()=compose.waitUntil(40000){listOf("로그인했습니다.","서버에 보관했습니다.","가져왔습니다.","보냈습니다.").all{compose.onAllNodesWithText(it).fetchSemanticsNodes().isEmpty()}}
    private fun back()=compose.onNodeWithContentDescription("뒤로").performClick()
    private fun clear(){main{HomeFeed.reset(c)};Desk.forget(c);SkillBook.skills.forEach{SkillBook.forget(it.id)};c.getSharedPreferences("ssai-native-v1",Context.MODE_PRIVATE).edit().clear().commit()}
    @After fun tidy(){GoogleSign.fake=null;LinkCenter.relay=home;main{clearLater()}}
    private fun clearLater(){Desk.forget(c)}

    @Test fun thePhoneFollowsTheDesk(){
        val desk=InstrumentationRegistry.getArguments().getString("desk");assumeTrue(desk!=null)
        clear();main{store.reload()};LinkCenter.relay=desk!!
        // The administrator registers a version and writes a notice; the phone shows both.
        until("an update"){Desk.update!=null};assertFalse(Desk.update!!.required);compose.waitForIdle();shot("desk-1-update")
        compose.onNodeWithText("나중에").performClick();compose.onNodeWithText("나중에").assertDoesNotExist()
        until("the notice"){store.state.notices.any{it.title=="연말 안내"}}
        // An account, made on the phone.
        compose.onNodeWithContentDescription("메뉴").performClick();shot("desk-2-menu");tap("로그인");shot("desk-3-sign")
        // A Google of our own signs for this phone; the server checks it like the real one.
        GoogleSign.fake={n->kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.IO){java.net.URL(desk.replace("4802","4803")+"/token?nonce="+n).readText()}}
        tap("Google로 계속하기");until("signed in",false){Desk.account?.login=="sajang@gmail.com"&&Desk.account!!.google}
        // The shop is kept on the server and brought back.
        main{store.update{it.copy(shop=it.shop.copy(name="하늘미용실",edited=1),contacts=listOf(Contact(name="단골",number="010-1234-5678")))}}
        tap("지금 내용 보관하기");until("kept",false){compose.onAllNodesWithText("보관한 것 가져오기").fetchSemanticsNodes().isNotEmpty()};shot("desk-4-account")
        main{store.update{it.copy(shop=it.shop.copy(name="다른 이름"))}};tap("보관한 것 가져오기");compose.onNodeWithText("확인").performClick()
        until("brought",false){store.state.shop.name=="하늘미용실"};assertEquals(1,store.state.contacts.size);back()
        // A question and its answer.
        quiet();tap("도움말과 문의");compose.onNodeWithTag("문의 내용").performScrollTo().performTextInput("택시 부르기가 도착지에서 멈춰요");keys();quiet();tap("보내기");until("sent",false){compose.onAllNodesWithText("답변을 기다리는 중",substring=true).fetchSemanticsNodes().isNotEmpty()}
        until("the answer"){store.state.notices.any{it.text=="고쳤습니다. 다시 해 보세요."}};back();quiet();tap("알림");shot("desk-5-notices");tap("문의에 답이 왔어요");compose.onNodeWithText("고쳤습니다. 다시 해 보세요.").assertExists();back();back();compose.onNodeWithContentDescription("닫기").performClick()
        // A skill that worked here is shared, checked by the administrator, and comes to every phone.
        val goal="{출발지}에서 {도착지}까지 택시 부르기"
        val s=Skill(app="카카오 T",pkg="com.kakao.taxi",goal=goal,phrases=listOf("마곡역에서 김포공항까지 택시 불러 줘","{출발지}에서 {도착지}까지 택시 불러 줘"),slots=listOf("출발지","도착지"),steps=listOf(SkillStep("open",text="카카오 T"),SkillStep("tap",Mark(label="어디로 갈까요?"))))
        main{SkillBook.learned(s,1000)};compose.onNodeWithTag("nav-chatList").performClick();tap("스킬");quiet();tap(goal);tap("다른 사람과 공유하기");shot("desk-6-share");compose.onNodeWithText("공유 신청").performClick()
        val end=SystemClock.elapsedRealtime()+40000
        while(HomeFeed.doc.skills.none{it.id=="taxi"&&it.shared=="shared"}){assertTrue("published",SystemClock.elapsedRealtime()<end);main{runBlocking{}};runBlocking(kotlinx.coroutines.Dispatchers.Main){HomeFeed.refresh(c,true)};Thread.sleep(500)}
        main{SkillBook.forget(s.id)};runBlocking(kotlinx.coroutines.Dispatchers.Main){assertTrue(HomeFeed.take(HomeFeed.doc.skills.first{it.id=="taxi"}))}
        val got=SkillBook.skills.single();assertEquals(Origin.TAKEN,SkillBook.note(got.id).origin);assertFalse("no sentence that was said",got.phrases.any{it.contains("마곡역")})
        // Only a phone that agreed tells how it went.
        Desk.result(c,got,false,2);Desk.setTells(c,true);Desk.result(c,got,true,2)
        // The administrator's own phone opens the desk without a word being typed.
        until("an administrator"){Desk.account?.admin==true};var url:String?=null;main{Desk.desk(c){u,_->url=u}};until("the address",false){url!=null}
        val h=(java.net.URL(desk+"/admin/api/enter").openConnection() as java.net.HttpURLConnection).apply{requestMethod="POST";doOutput=true;setRequestProperty("x-ssai-admin","1");outputStream.use{it.write("""{"code":"${url!!.substringAfter("#in=")}"}""".toByteArray())}};assertEquals(200,h.responseCode)
        // Stopped by the administrator, it stops here too.
        val stop=SystemClock.elapsedRealtime()+40000
        while(!SkillBook.note(got.id).off){assertTrue("stopped",SystemClock.elapsedRealtime()<stop);runBlocking(kotlinx.coroutines.Dispatchers.Main){HomeFeed.refresh(c,true)};Thread.sleep(500)}
        assertNull(HomeFeed.jobs("마곡역에서 김포공항까지 택시 잡아줘"))
        // A blocked account is signed out; what the phone holds stays.
        until("signed out"){Desk.account==null};assertEquals("하늘미용실",store.state.shop.name)
        until("the update that has to be made"){Desk.update?.required==true};until("closed"){Desk.closed.isNotEmpty()};shot("desk-7-required");compose.onNodeWithText("나중에").assertDoesNotExist()
    }
}
