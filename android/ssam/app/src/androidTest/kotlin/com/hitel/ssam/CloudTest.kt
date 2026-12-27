package com.hitel.ssam

import android.graphics.Bitmap
import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.test.platform.app.InstrumentationRegistry
import org.junit.Assert.*
import org.junit.Assume
import org.junit.Rule
import org.junit.Test
import org.junit.rules.ExternalResource
import java.io.File
import java.util.concurrent.atomic.AtomicReference
import kotlin.concurrent.thread

// 진짜 관리 서버(backend/)와 PostgreSQL을 시험용으로 띄워 놓고 앱과 주고받는다. 자료는 backend/test/seed.ts가 넣는다
class CloudTest {
    private val app get()=InstrumentationRegistry.getInstrumentation().targetContext
    @get:Rule(order=0) val cleanup=object:ExternalResource(){
        fun clear(){
            listOf("ssam","ssam_village","ssam_extra","ssam_ai","ssam_secret","ssam_sync","ssam_store","ssam_account").forEach{app.getSharedPreferences(it,0).edit().clear().commit()}
            listOf("people","store","photos").forEach{File(app.filesDir,it).deleteRecursively()}
        }
        override fun before(){Assume.assumeTrue("no server",InstrumentationRegistry.getArguments().getString("server")?.startsWith("http://127.0.0.1")==true);clear()}
        override fun after(){clear()}
    }
    @get:Rule(order=1) val ui=createAndroidComposeRule<MainActivity>()
    private fun capture(name:String){
        ui.waitForIdle();Thread.sleep(1000)
        val b=InstrumentationRegistry.getInstrumentation().uiAutomation.takeScreenshot()
        File(app.getExternalFilesDir(null),"$name.png").outputStream().use{b.compress(Bitmap.CompressFormat.PNG,100,it)}
    }
    private fun vm()=ui.activity.model
    private fun run(block:TutorModel.()->Unit){ui.runOnUiThread{vm().block()};ui.waitForIdle()}
    private fun <T> net(go:()->T):T{val r=AtomicReference<Result<T>>();thread{r.set(runCatching(go))}.join();return r.get().getOrThrow()}
    private fun tap(tag:String){ui.onNodeWithTag(tag).performScrollTo().performClick();ui.waitForIdle()}
    private fun sync(){var ok:Boolean?=null;ui.waitUntil(20000){!Sync.busy};ui.runOnUiThread{Sync.now(vm()){ok=it}};ui.waitUntil(20000){ok!=null};assertTrue(Sync.problem,ok==true)}
    private fun fill(login:String,name:String=""){
        ui.waitUntil(15000){ui.onAllNodesWithTag("login-id").fetchSemanticsNodes().isNotEmpty()}
        if(name.isNotEmpty()){tap("login-mode");ui.onNodeWithTag("login-name").performTextInput(name)}
        ui.onNodeWithTag("login-id").performTextReplacement(login);ui.onNodeWithTag("login-pass").performTextInput("phone-test-1")
        tap("login-go")
    }
    private val fake=object:TutorBackend{override fun respond(query:Request,emit:(String)->Unit)=Output(asUi("연동 답변"),null)}

    @Test fun appAndServerWorkTogether(){
        // 로그인 전: 쓰던 기록은 폰에만 있고, 기본 AI는 로그인하라고 알려 준다
        run{injected=fake;open();edit("가입 전 질문");send()};ui.waitUntil(10000){!vm().busy}
        run{injected=null;edit("두 번째");send()};ui.waitUntil(10000){"로그인" in vm().session.issue};capture("cl-need-login")
        // 관리 화면에서 끈 기능과 공지
        ui.waitUntil(20000){Cloud.info.notices.isNotEmpty()}
        assertEquals("연동 공지",Cloud.info.notices.first().title)
        run{navigate(Screen.Together)};ui.onNodeWithTag("resting").assertExists();capture("cl-off")
        // 가입: 쓰던 기록을 이어받고 서버에 올린다
        run{navigate(Screen.Home);page("settings-account")};tap("account-login");capture("cl-login")
        fill("phone1","폰학생");ui.waitUntil(20000){Cloud.signedIn};assertEquals("폰학생",Cloud.person?.name)
        run{configure("한빛중","중2")};sync();capture("cl-account")
        assertTrue(vm().book.sessions.any{it.turns.any{t->t.text=="가입 전 질문"}})
        // 기본 AI 키는 서버에서 온다
        net{Cloud.baseKey()}.let{assertEquals("sk-test-key-for-check-only-0001",it.key);assertEquals("gpt-6-luna",it.model)}
        assertFalse(app.getSharedPreferences("ssam_secret",0).all.toString().contains("sk-test"))
        // 책방은 서버의 자료를 보여 준다
        var got=false;run{explore.store.refresh(true){got=true}};ui.waitUntil(20000){got};assertFalse(vm().explore.store.offline);assertEquals("연동 책방",vm().explore.store.data.text("name"))
        run{navigate(Screen.Home);page("books")};ui.onNodeWithText("연동 책방").assertExists();capture("cl-store")
        // 올라온 PDF의 첫 페이지가 표지다
        val pic=vm().explore.store.data.let{d->d.books.first{b->b.cover.isNotEmpty()&&d.items[b.id].orEmpty().any{it.get}}}
        run{page("store-book:${pic.id}")};ui.waitUntil(20000){ui.onAllNodesWithTag("cover${pic.id}").fetchSemanticsNodes().isNotEmpty()};capture("cl-cover")
        // 서버에 올라온 파일을 받아 바로 새 책 만들기로 간다
        val doc=vm().explore.store.data.items[pic.id]!!.single{it.get}
        ui.onNodeWithTag("make-mine").performClick()
        ui.waitUntil(30000){vm().screen==Screen.Reader&&vm().makeSheet};ui.onNodeWithTag("make-go").assertExists();capture("cl-make")
        assertNotNull(vm().reader.books.find{it.id==vm().explore.store.copies[doc.doc]})
        run{makeSheet=false;leaveBook()};ui.onNodeWithTag("store-detail").assertExists();ui.onNodeWithText("새 책 열기").assertExists()
        // 보기는 받아 둔 파일을 다시 받지 않고 같은 리더에서 원본으로 연다
        ui.onNodeWithTag("view-book").performClick();ui.waitUntil(10000){vm().screen==Screen.Reader};assertEquals("book",vm().reader.view);assertFalse(vm().makeSheet);capture("cl-view")
        run{leaveBook()};ui.onNodeWithTag("store-detail").assertExists()
        // 받은 책은 나의 수업의 내 서재에 첫 페이지와 함께 있다
        run{openLearning("library")};ui.waitUntil(20000){ui.onAllNodesWithTag("first-page",true).fetchSemanticsNodes().isNotEmpty()};capture("cl-library")
        assertEquals("store",vm().reader.books.first().from);ui.onAllNodesWithTag("volume-Book").onFirst().performScrollTo().performClick();ui.waitUntil(10000){vm().screen==Screen.Reader};run{leaveBook()};ui.waitForIdle();assertEquals(Screen.Classes,vm().screen)
        // 학교 족보: 내 학교가 바로 열리고, 시험지를 서재에 넣어 푼다
        run{navigate(Screen.Home);page("school")};ui.waitUntil(20000){ui.onAllNodesWithTag("exam-paper").fetchSemanticsNodes().size==4};ui.waitUntil(30000){ui.onAllNodesWithTag("exam-cover",true).fetchSemanticsNodes().size>=3};capture("cl-exam-list")
        ui.onNodeWithTag("exam-subject-수학").performClick();ui.waitForIdle();ui.onAllNodesWithTag("exam-paper").assertCountEquals(3);ui.onAllNodesWithTag("exam-paper").onFirst().performClick()
        ui.waitUntil(20000){ui.onAllNodesWithTag("exam-cover",true).fetchSemanticsNodes().isNotEmpty()};capture("cl-exam");ui.onNodeWithTag("exam-keep").performScrollTo().performClick()
        ui.waitUntil(30000){ui.onAllNodesWithTag("exam-open").fetchSemanticsNodes().isNotEmpty()};assertEquals("exam",vm().reader.books.first().from);ui.onNodeWithTag("exam-open").performScrollTo().performClick()
        ui.waitUntil(10000){vm().screen==Screen.Reader};ui.onNodeWithTag("make",true).assertDoesNotExist();capture("cl-exam-solve");run{leaveBook()}
        run{openLearning("library")};ui.waitUntil(10000){ui.onAllNodesWithTag("volume-Exam").fetchSemanticsNodes().isNotEmpty()};capture("cl-exam-library")
        run{navigate(Screen.Home);page("school")};ui.waitUntil(20000){ui.onAllNodesWithTag("exam-other").fetchSemanticsNodes().isNotEmpty()};ui.onNodeWithTag("exam-other").performClick();ui.onNodeWithTag("exam-query").performTextInput("강서")
        ui.waitUntil(20000){ui.onAllNodesWithTag("exam-school").fetchSemanticsNodes().size==1};capture("cl-exam-search");ui.onNodeWithTag("exam-school").performClick();ui.waitUntil(20000){ui.onAllNodesWithTag("exam-paper").fetchSemanticsNodes().size==1}
        // 문의
        run{navigate(Screen.Home);page("settings-help")};ui.onNodeWithTag("ticket").performScrollTo().performTextInput("연동 문의예요");tap("ticket-go")
        ui.waitUntil(15000){ui.onAllNodesWithText("연동 문의예요").fetchSemanticsNodes().isNotEmpty()};capture("cl-help")
        // 로그아웃하면 앞사람의 기록이 보이지 않는다
        run{navigate(Screen.Home);page("settings-account")};tap("account-out");ui.onNodeWithTag("account-out-go").performClick()
        ui.waitUntil(30000){Cloud.person==null&&People.owner(app).isEmpty()};ui.waitForIdle();Thread.sleep(1500)
        assertTrue(vm().book.sessions.none{it.turns.isNotEmpty()});assertEquals("",vm().book.school)
        // 새 폰처럼 보관한 기록을 지우고 다시 로그인하면 서버에서 내려온다
        File(app.filesDir,"people").deleteRecursively()
        run{navigate(Screen.Home);page("settings-account")};tap("account-login");fill("phone1")
        ui.waitUntil(30000){Cloud.signedIn&&vm().book.school=="한빛중"}
        assertTrue(vm().book.sessions.any{it.turns.any{t->t.text=="가입 전 질문"}});capture("cl-back")
        // 다른 사람이 로그인하면 섞이지 않고, 돌아오면 그대로 있다
        run{navigate(Screen.Home);page("settings-account")};tap("account-out");ui.onNodeWithTag("account-out-go").performClick()
        ui.waitUntil(30000){Cloud.person==null&&People.owner(app).isEmpty()};ui.waitForIdle();Thread.sleep(1500)
        run{navigate(Screen.Home);page("settings-account")};tap("account-login");fill("phone2","둘째");ui.waitUntil(20000){Cloud.signedIn};sync()
        assertTrue(vm().book.sessions.none{it.turns.isNotEmpty()})
        // 서버에서 로그인을 끊으면 다시 로그인하라고 알려 준다
        net{Cloud.ask("POST","/v1/logout",emptyMap<String,String>())};net{runCatching{Cloud.ask("GET","/v1/me")}}
        ui.waitUntil(5000){Cloud.expired};run{navigate(Screen.Home);page("settings-account")};ui.onNodeWithText("다시 로그인").assertExists()
    }
}
