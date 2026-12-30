package com.hitel.ssam

import android.graphics.*
import android.graphics.pdf.PdfDocument
import android.net.Uri
import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.test.platform.app.InstrumentationRegistry
import org.junit.*
import org.junit.Assert.*
import org.junit.rules.ExternalResource
import java.io.File
import java.net.*
import kotlin.concurrent.thread

// 쌤 책방: 과정 고르기 → 상황 → 책 → 찜 → 과목 → 검색 → 내 PDF 잇기 → 새 책, 그리고 서버에서 받아 화면이 바뀌는지
class StoreTest {
    private val app get()=InstrumentationRegistry.getInstrumentation().targetContext
    @get:Rule(order=0) val cleanup=object:ExternalResource(){
        fun clear(){listOf("ssam","ssam_village","ssam_extra","ssam_reader","ssam_remake","ssam_store").forEach{app.getSharedPreferences(it,0).edit().clear().commit()};File(app.filesDir,"books").deleteRecursively();File(app.filesDir,"store").deleteRecursively()}
        private val base=Cloud.base
        override fun before(){clear();Cloud.base=""}
        override fun after(){clear();Cloud.base=base}
    }
    @get:Rule(order=1) val ui=createAndroidComposeRule<MainActivity>()
    private fun sample()=InstrumentationRegistry.getInstrumentation().context.assets.open("sample-shelf.json").use{it.readBytes()}.decodeToString()
    private fun capture(name:String){
        ui.waitForIdle();Thread.sleep(1000)
        val b=InstrumentationRegistry.getInstrumentation().uiAutomation.takeScreenshot()
        File(ui.activity.getExternalFilesDir(null),"$name.png").outputStream().use{b.compress(Bitmap.CompressFormat.PNG,100,it)}
    }
    private fun at()=ui.activity.model.explore.pages.last()
    private fun page()=ui.onNodeWithTag("store-page")
    private fun to(tag:String){page().performScrollToNode(hasTestTag(tag))}
    @Test fun browseTheStoreAndMakeMyBook(){
        val vm=ui.activity.model;val s=vm.explore.store
        val door=serve{sample()};s.server=door to "k";var ok=false;ui.runOnUiThread{s.refresh(true){ok=true}};ui.waitUntil(15000){ok};assertFalse(s.offline)
        ui.runOnUiThread{ui.activity.model.page("books")};ui.onNodeWithTag("store").assertExists();ui.runOnUiThread{s.stand("m21")}
        ui.onNodeWithText("일차함수 롤러코스터").assertExists();capture("st-home1")
        page().performScrollToIndex(2);capture("st-home2");page().performScrollToIndex(4);capture("st-home3");page().performScrollToIndex(6);capture("st-home4");page().performScrollToIndex(7);capture("st-home5")
        // 고등은 학기 대신 과목으로 고른다
        ui.onNodeWithTag("level-h").performClick();ui.onNodeWithTag("lane").performScrollToNode(hasTestTag("course-halg"));ui.onNodeWithTag("course-halg").performClick();ui.onNodeWithText("로그인 실패").assertExists();assertEquals("halg",s.course);capture("st-high")
        for((c,name) in listOf("hcal1" to "limit","hprob" to "dice","hgeo" to "arrow","m11" to "x","m31" to "root","m12" to "pizza","m22" to "twins","e4" to "angle","hsci" to "flask","heng" to "talk")){ui.runOnUiThread{s.stand(c)};capture("st-art-$name")}
        ui.runOnUiThread{s.stand("m21")}
        // 상황 → 목록 → 거르기
        to("mood-type");ui.onNodeWithTag("mood-type").performClick();assertEquals("store-list:;m21;;type;",at());ui.onNodeWithText("알았는데 왜 틀려").assertExists();capture("st-list")
        ui.onNodeWithTag("filter-m").performScrollToNode(hasTestTag("m-top"));ui.onNodeWithTag("m-top").performClick();assertEquals("store-list:;m21;;top;",at())
        ui.onAllNodesWithTag("srow").onFirst().performClick();assertTrue(at().startsWith("store-book:"));val b=s.data.book.getValue(at().substringAfter(':').toInt());assertEquals("m21",b.course);assertEquals("top",b.mood);capture("st-detail")
        ui.onNodeWithTag("like${b.id}").performClick();assertTrue(b.key in s.likes)
        ui.onNodeWithTag("store-back").performClick();ui.onNodeWithTag("store-back").performClick();assertEquals("books",at())
        ui.onNodeWithTag("store-bag").performClick();ui.onAllNodesWithTag("srow").assertCountEquals(1);ui.onNodeWithTag("store-back").performClick()
        // 과목 전부, 정체불명 택배
        to("subject-math");for(x in s.data.subjects)to("subject-${x.code}");ui.onNodeWithTag("subject-box").performClick();ui.onAllNodesWithTag("srow").onFirst().performClick();to("label");capture("st-box");ui.onNodeWithTag("label").performClick();capture("st-label");ui.runOnUiThread{vm.back()};ui.waitForIdle()
        ui.runOnUiThread{vm.explore.pages.clear();vm.page("books")};ui.waitForIdle()
        // 검색
        ui.onNodeWithTag("store-query").performTextInput("중2 심화");ui.onNodeWithTag("store-search").performClick();assertTrue(ui.onAllNodesWithTag("srow").fetchSemanticsNodes().isNotEmpty());capture("st-search")
        to("wide-search");ui.onNodeWithTag("wide-search").performClick();assertEquals("results",at());ui.runOnUiThread{vm.back()};ui.waitForIdle();page().performScrollToIndex(1)
        // 내 PDF를 이으면 단추가 바뀌고, 누르면 그 책에서 만들기가 열린다
        ui.onAllNodesWithTag("srow").onFirst().performClick();val own=s.data.book.getValue(at().substringAfter(':').toInt())
        ui.onNodeWithTag("make-mine").performClick();ui.onNodeWithText("아직 준비 중인 책이에요").assertExists();ui.onNodeWithTag("not-yet").performClick()
        val f=File(app.cacheDir,"내 문제집.pdf").also{f->val doc=PdfDocument();val p=doc.startPage(PdfDocument.PageInfo.Builder(420,594,1).create());p.canvas.drawText("1. x + 3 = 5를 풀어라.",40f,80f,Paint().apply{textSize=15f});doc.finishPage(p);f.outputStream().use(doc::writeTo);doc.close()}
        var row:MyBook?=null;ui.runOnUiThread{vm.reader.import(Uri.fromFile(f)){row=it;s.link(own,it.id)}};ui.waitUntil(20000){row!=null}
        // 보기는 만들기 창 없이 같은 리더에서 원본을 연다
        ui.onNodeWithTag("view-book").performClick();ui.waitUntil(5000){vm.screen==Screen.Reader}
        assertEquals(row!!.id,vm.reader.book?.id);assertEquals("book",vm.reader.view);assertFalse(vm.makeSheet);capture("st-view")
        ui.runOnUiThread{vm.leaveBook()};ui.onNodeWithTag("store-detail").assertExists()
        ui.onNodeWithText("새 책 열기").assertExists();ui.onNodeWithTag("make-mine").performClick()
        ui.waitUntil(5000){vm.screen==Screen.Reader};assertEquals("made",vm.reader.view);ui.onNodeWithTag("make-go").assertExists()
        ui.runOnUiThread{vm.makeSheet=false;vm.leaveBook()};ui.onNodeWithTag("store-detail").assertExists()
        ui.runOnUiThread{vm.reader.remove(row!!.id)};ui.onNodeWithText("새 책 만들기").assertExists()
        assertTrue(s.shopUrl(own).startsWith("https://search.kyobobook.co.kr/search?keyword="));assertEquals("https://a.b/c",s.shopUrl(own.copy(buy="https://a.b/c")))
    }
    /** 용돈미션 만들기: 학년 → 학교 → 과목 → 상황 → 책을 하나씩 묻고, 말로도 고른다. 학교와 학년은 한 번만 묻는다 */
    @Test fun pickABookStepByStep(){
        val vm=ui.activity.model;val s=vm.explore.store;val m=Making
        s.server=serve{sample()} to "k";var ok=false;ui.runOnUiThread{s.refresh(true){ok=true}};ui.waitUntil(15000){ok}
        fun mo(x:String){ui.waitUntil(8000){vm.mo==x};ui.waitForIdle()}
        fun press(t:String){ui.onNodeWithTag(t).performScrollTo().performClick();ui.waitForIdle()}
        fun say(t:String){ui.onNodeWithTag("say").performTextReplacement(t);ui.onNodeWithTag("say-send").performClick();ui.waitForIdle()}
        ui.runOnUiThread{vm.configure("","");vm.navigate(Screen.Home);vm.mo="make"};ui.waitForIdle();ui.onNodeWithTag("make-grade").assertExists();capture("mk-grade")
        press("grade-중2");mo("make:school");capture("mk-school")
        ui.onNodeWithTag("say").performTextReplacement("한빛중학교");ui.waitUntil(15000){ui.onAllNodesWithTag("school-own").fetchSemanticsNodes().isNotEmpty()};press("school-own");mo("make:subject");assertEquals("중2",vm.book.grade);assertEquals("한빛중학교",vm.book.school);capture("mk-subject")
        press("pick-math");ui.waitUntil(8000){vm.mo=="make:mood"||vm.mo=="make:book"};capture("mk-mood");if(vm.mo=="make:mood")press("mood-any")
        mo("make:book");ui.onNodeWithTag("make-book").assertExists();ui.onNodeWithTag("kind-books").assertExists();capture("mk-book")
        press("kind-mine");capture("mk-mine");press("kind-books")
        // 말로 찾기. 앞에서 고른 학년은 그대로다
        val title=s.data.books.first{it.series.length>1}.series;say("$title 찾아 줘");mo("make:book");assertTrue(m.found.isNotEmpty());capture("mk-said");assertEquals("중2",vm.book.grade)
        ui.onNodeWithTag("mo-close").performClick();ui.waitForIdle();assertEquals("",vm.mo)
        // 다시 열면 학년과 학교는 묻지 않는다
        ui.runOnUiThread{vm.mo="make"};ui.waitForIdle();ui.onNodeWithTag("make-subject").assertExists()
        // 고등 수학은 과정을 묻는다
        say("고2야");ui.waitUntil(8000){vm.book.grade=="고2"};ui.runOnUiThread{vm.configure("한빛고등학교","고2");vm.mo="make:subject"};ui.waitForIdle();capture("mk-subject-h");press("pick-math");mo("make:math");capture("mk-math")
        ui.onNodeWithTag("mo-close").performClick()
    }
    private fun serve(shelf:()->String):String{
        val door=ServerSocket(0,20,InetAddress.getByName("127.0.0.1"))
        thread(isDaemon=true){while(true)runCatching{door.accept().use{k->val r=k.getInputStream().bufferedReader();while(r.readLine().orEmpty().isNotEmpty()){};val b=shelf().encodeToByteArray();k.getOutputStream().let{o->o.write("HTTP/1.1 200 OK\r\nETag: \"s\"\r\nContent-Length: ${b.size}\r\nConnection: close\r\n\r\n".encodeToByteArray());o.write(b);o.flush()}}}}
        return "http://127.0.0.1:${door.localPort}"
    }
    /** 가짜 서버: 처음엔 비어 있고, 관리자가 자료를 넣은 뒤에는 그 내용이 보인다 */
    @Test fun serverDecidesTheScreen(){
        val vm=ui.activity.model;val s=vm.explore.store;var shelf="";var tag=1;val seen=java.util.Collections.synchronizedList(mutableListOf<String>())
        val door=ServerSocket(0,20,InetAddress.getByName("127.0.0.1"))
        thread(isDaemon=true){while(!door.isClosed)runCatching{door.accept().use{k->
            val i=k.getInputStream().buffered();fun line():String{val b=StringBuilder();while(true){val c=i.read();if(c<0||c==10)break;if(c!=13)b.append(c.toChar())};return b.toString()}
            val first=line();val head=generateSequence{line()}.takeWhile{it.isNotEmpty()}.associate{it.substringBefore(':').lowercase() to it.substringAfter(':').trim()}
            val body=ByteArray(head["content-length"]?.toInt()?:0).also{b->var n=0;while(n<b.size){val r=i.read(b,n,b.size-n);if(r<0)break;n+=r}};seen+=first.substringBeforeLast(' ')
            fun say(code:String,t:String)=k.getOutputStream().let{o->val b=t.encodeToByteArray();o.write("HTTP/1.1 $code\r\nETag: \"$tag\"\r\nContent-Length: ${b.size}\r\nConnection: close\r\n\r\n".encodeToByteArray());o.write(b);o.flush()}
            when{head["authorization"]!="Bearer k"->say("401 No","{}")
                first.startsWith("POST /v1/label")->{tag++;say("200 OK","{\"ok\":true}")}
                shelf.isEmpty()->say("409 Empty","{\"empty\":true}")
                head["if-none-match"]=="\"$tag\""->k.getOutputStream().write("HTTP/1.1 304 Not Modified\r\nETag: \"$tag\"\r\nConnection: close\r\n\r\n".encodeToByteArray())
                else->say("200 OK",shelf)}
        }}}
        fun ask(){var ok=false;ui.runOnUiThread{s.refresh(true){ok=true}};ui.waitUntil(15000){ok}}
        ui.runOnUiThread{s.stand("m21");vm.page("books")};ui.onNodeWithTag("store-empty").assertExists();ui.onNodeWithText("일차함수 롤러코스터").assertDoesNotExist();capture("st-empty")
        s.server="http://127.0.0.1:${door.localPort}" to "k";ask()
        assertEquals(listOf("GET /v1/shelf"),seen.toList());assertFalse(s.offline);ui.onNodeWithTag("store-empty").assertExists();assertTrue(s.data.books.isEmpty())
        shelf=sample();tag++;ask();ui.onNodeWithText("일차함수 롤러코스터").assertExists()
        val liked=s.data.books.first{it.course=="m21"};ui.runOnUiThread{s.like(liked)}
        tag++;shelf=sample().replace("일차함수 롤러코스터","서버가 바꾼 이름").replace("[\"moods\",","[\"note\",\"시험 끝나면 떡볶이\",\"SQL에서 온 말\",{},\"\"],[\"moods\",");ask()
        assertTrue(s.data.books.first{it.title==liked.title&&it.course=="m21"}.key in s.likes)
        ui.onNodeWithText("서버가 바꾼 이름").assertExists();page().performScrollToNode(hasText("시험 끝나면 떡볶이"));capture("st-server")
        seen.clear();ask();assertEquals(listOf("GET /v1/shelf"),seen.toList());assertFalse(s.offline)
        val box=s.data.list(Pick(subject="box")).first();var said:String?=null;ui.runOnUiThread{s.label(box,"중2 함수","math","m21"){said=it}};ui.waitUntil(15000){said!=null};assertEquals("",said)
        // 폰에 남은 것으로 다시 켜도 서버의 내용이 보이고, 서버가 없으면 알려 준다
        assertEquals("서버가 바꾼 이름",Store(app).data.course.getValue("m21").nick)
        door.close();ask();assertTrue(s.offline);page().performScrollToNode(hasTestTag("offline"));ui.onNodeWithTag("offline").assertExists();capture("st-offline")
    }
}
