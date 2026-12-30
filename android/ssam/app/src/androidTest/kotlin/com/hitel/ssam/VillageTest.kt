package com.hitel.ssam

import android.graphics.*
import android.graphics.pdf.PdfDocument
import android.net.Uri
import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.test.platform.app.InstrumentationRegistry
import kotlinx.coroutines.launch
import org.junit.*
import org.junit.Assert.*
import org.junit.rules.ExternalResource
import java.io.File
import java.util.concurrent.atomic.AtomicInteger

/** 굴러가는 화면 안이면 굴려서 보이게 한 뒤 누른다 */
private fun SemanticsNodeInteraction.press(){try{performScrollTo()}catch(e:AssertionError){if("Scroll" !in e.message.orEmpty())throw e};performClick()}
/** 교재로 용돈미션을 만들고, 마을 쌤과 문답으로 풀고, 맞혀 얻은 몬을 마을로 보내고, 하루를 마쳐 길이 이어지고, 7일을 해내 용돈을 받는 것까지. Gemma와 쌤은 시험용 답이다 */
class VillageTest {
    private val app get()=InstrumentationRegistry.getInstrumentation().targetContext
    @get:Rule(order=0) val cleanup=object:ExternalResource(){
        fun clear(){listOf("ssam","ssam_extra","ssam_reader","ssam_village","ssam_ai").forEach{app.getSharedPreferences(it,0).edit().clear().commit()};File(app.filesDir,"books").deleteRecursively();File(app.filesDir,"village").deleteRecursively()}
        override fun before(){clear();InstrumentationRegistry.getInstrumentation().runOnMainSync{Village.close()}}
        override fun after(){GemmaEngine.stand=null;InstrumentationRegistry.getInstrumentation().runOnMainSync{Village.close()};clear()}
    }
    @get:Rule(order=1) val ui=createAndroidComposeRule<MainActivity>()
    private fun capture(name:String){ui.waitForIdle();Thread.sleep(1200);val b=InstrumentationRegistry.getInstrumentation().uiAutomation.takeScreenshot();File(ui.activity.getExternalFilesDir(null),"$name.png").outputStream().use{b.compress(Bitmap.CompressFormat.PNG,100,it)}}
    /** 화면 높이에서 차지하는 만큼 */
    private fun share(tag:String)=ui.onNodeWithTag(tag).fetchSemanticsNode().boundsInRoot.height/ui.activity.window.decorView.height
    private fun sample():File{
        val doc=PdfDocument()
        listOf(listOf("1. 다음 일차방정식을 푸시오.","2x + 3 = 11","","2. y = 3x + 2의 기울기를 구하시오.","","3. 넓이가 25인 정사각형의 한 변의 길이를 구하시오.","","4. 5 - 9의 값을 구하시오."),listOf("일차함수의 기울기","기울기는 x가 1 커질 때 y가 변하는 양이다.")).forEachIndexed{n,rows->
            val p=doc.startPage(PdfDocument.PageInfo.Builder(420,594,n+1).create());val paint=Paint(Paint.ANTI_ALIAS_FLAG).apply{textSize=15f;color=Color.BLACK}
            rows.forEachIndexed{i,t->p.canvas.drawText(t,52f,90f+i*52,paint)};doc.finishPage(p)}
        return File(app.cacheDir,"중2 일차함수 문제집.pdf").also{f->f.outputStream().use(doc::writeTo);doc.close()}
    }
    @Test fun studyBringsMonsToTheVillage(){
        // 오래 멈추면 어디에서 멈췄는지 남긴다
        val watched=ui.activity.model;kotlin.concurrent.thread(isDaemon=true){repeat(12){Thread.sleep(60000);android.util.Log.w("SSAM","mo=${watched.mo} screen=${watched.screen} main: "+android.os.Looper.getMainLooper().thread.stackTrace.take(45).joinToString("\n"){"  at $it"});Thread.getAllStackTraces().filter{"Instr" in it.key.name}.forEach{(k,v)->android.util.Log.w("SSAM","${k.name} main: "+v.take(40).joinToString("\n"){"  at $it"})}}}
        val vm=ui.activity.model;val graded=AtomicInteger();val asked=AtomicInteger();var row:MyBook?=null
        GemmaEngine.stand={q->val n=Regex("(?m)^(\\d+)\\. ").findAll(q.text).count();"${asked.incrementAndGet()%n+1}"}
        ui.runOnUiThread{
            vm.injected=object:TutorBackend{
                override fun respond(query:Request,emit:(String)->Unit):Output{
                    Thread.sleep(120)
                    val t=query.turns.last().text
                    val body=if(query.system.startsWith("SSAM_GRADE")){graded.incrementAndGet();if("학생의 설명" in t||listOf("x=4","3이에요","한 변은 5","-4").any{it in t})"{\"ok\":true,\"why\":\"차근차근 잘 풀었어요.\"}" else "{\"ok\":false,\"why\":\"3을 어느 쪽으로 옮기는지 다시 볼까요?\"}"}
                        else "root = Col([Text(\"먼저 3을 오른쪽으로 옮겨 볼까요?\")])"
                    return TutorStream.finish(body,true)
                }
            }
            vm.reader.import(Uri.fromFile(sample())){row=it}
        }
        ui.waitUntil(30000){row!=null}
        // 서재의 책에서 새 마을을 만들고 쌤을 고르면 마을이 생기고 첫 몬과 배터리를 받는다
        ui.runOnUiThread{vm.openBook(BookCard(row!!.id,1))}
        ui.waitUntil(20000){vm.reader.phrasesNow(0).isNotEmpty()&&vm.reader.code!=null}
        ui.onNodeWithTag("bind").performClick();capture("vl-bind");ui.onNodeWithTag("bind-new").press()
        // 쌤 → 금액 → 이 폰에서 승인
        ui.waitUntil(10000){vm.mo.startsWith("coach:")&&vm.reader.problemsIn(row!!)==4};ui.onNodeWithTag("coach-concept").press();capture("vl-coach");ui.onNodeWithTag("coach-go").assertIsDisplayed();ui.onNodeWithTag("coach-go").performClick();ui.waitUntil(5000){vm.mo.startsWith("meet:")};capture("vl-meet");ui.onNodeWithTag("meet-go").assertIsDisplayed();ui.onNodeWithTag("meet-go").performClick()
        ui.onNodeWithTag("more").press();capture("vl-terms");ui.onNodeWithTag("terms-go").assertIsDisplayed();ui.onNodeWithTag("terms-go").performClick()
        ui.waitUntil(20000){vm.mo.startsWith("sent:")};capture("vl-sent");val id=vm.book.classes[0].course.id
        ui.runOnIdle{assertEquals("ask",Quests.now(id)!!.state);assertEquals(6000,Quests.now(id)!!.amount);assertEquals(4,Quests.now(id)!!.count);assertEquals(1,Town.book.villages.size);assertEquals(1,Town.book.mons.size);assertEquals(TownBook.GIFT,Town.book.hearts)}
        ui.onNodeWithTag("approve-here").press();ui.runOnIdle{assertEquals("run",Quests.now(id)!!.state)};ui.onNodeWithTag("mo-close").performClick()
        // 내 세계에 마을이 서 있고, 누르면 문답 수업이 열린다. 교재가 아니라 대화가 먼저다
        ui.waitUntil(60000){Village.ready};Thread.sleep(5000);capture("vl-all");vm.meter=true
        ui.runOnUiThread{kotlinx.coroutines.MainScope().launch{Village.call("document.querySelector('.v9').click()")}}
        ui.waitUntil(20000){vm.screen==Screen.Tutor&&vm.lessonNow()!=null};ui.waitUntil(30000){vm.reader.solving!=null&&!vm.busy&&vm.session.turns.size==2}
        ui.runOnIdle{assertEquals(LEAD,vm.session.turns[0].text);assertEquals(1,vm.session.turns[0].photos.size);assertEquals("concept",vm.lessonNow()!!.first.coach);assertEquals(TownBook.FREE-1,Town.book.free);assertFalse(vm.window)}
        Thread.sleep(3000);capture("vl-lesson");listOf("lesson","talk","open-book","draft","send","today").forEach{ui.onNodeWithTag(it).assertIsDisplayed()};ui.onNodeWithTag("problem").assertExists();assertTrue("대화 ${share("talk")}",share("talk")>.6f)
        // 문답: 답하면 다음 질문이 온다
        fun answer(t:String){ui.onNodeWithTag("draft").performTextReplacement("답은 $t");ui.waitForIdle()}
        fun type(t:String){ui.onNodeWithTag("draft").performTextReplacement(t);ui.waitForIdle()}
        type("3을 옮겨요");ui.onNodeWithTag("send").performClick();ui.waitUntil(20000){!vm.busy&&vm.session.turns.size==4};ui.runOnIdle{assertNotNull(vm.reader.solving)};capture("vl-talk")
        // 교재는 대화 위의 창이다. 닫으면 하던 대화 그대로다
        ui.onNodeWithTag("talk").performScrollToNode(hasTestTag("open-book"));ui.onNodeWithTag("open-book").performClick();ui.waitUntil(10000){vm.window};Thread.sleep(2500);capture("vl-window");ui.onNodeWithTag("book-window").assertIsDisplayed()
        ui.onNodeWithTag("book-close").performClick();ui.waitUntil(5000){vm.screen==Screen.Tutor};ui.runOnIdle{assertNotNull(vm.reader.solving);assertEquals(4,vm.session.turns.size)}
        ui.onNodeWithTag("talk").performScrollToNode(hasTestTag("open-book"));ui.onNodeWithTag("open-book").performClick();ui.waitUntil(10000){vm.window&&vm.reader.focus!=null};ui.runOnUiThread{vm.reader.tap(Spot(0,0))};ui.waitForIdle();ui.onNodeWithTag("ask-here").press()
        ui.waitUntil(20000){vm.screen==Screen.Tutor&&!vm.busy&&vm.session.turns.size==6};capture("vl-asked")
        // 틀리면 몬은 없고 쌤이 다른 질문을 한다
        answer("x=7");ui.onNodeWithTag("send").performClick();ui.waitUntil(20000){!vm.busy&&!vm.reader.grading&&vm.session.turns.size==8};capture("vl-wrong")
        ui.runOnIdle{assertEquals("x=7",vm.session.turns[6].text);assertTrue("틀림" in vm.session.turns[6].hidden);assertEquals(1,Town.book.mons.size);assertEquals(1,Town.book.missed.size);assertTrue(Town.book.offers.isEmpty())}
        // 맞히면 셋 가운데 하나를 고르고, 고른 몬이 마을로 날아간다
        answer("x=4");ui.onNodeWithTag("send").performClick();ui.waitUntil(20000){vm.picking!=null&&!vm.reader.grading};Thread.sleep(3000);ui.onNodeWithTag("party").assertExists();capture("vl-pick");val three=vm.picking!!.picks;assertEquals(3,three.map{it.trait}.distinct().size);assertEquals(3,three.map{it.kind}.distinct().size)
        fun choose(n:Int){ui.onNodeWithTag("talk").performScrollToNode(hasTestTag("pick-row"));ui.onNodeWithTag("mon-pick$n").performClick()}
        // 마을이 계속 그려지는 동안 시계를 세우면 시험이 끝없이 기다린다. 날아갔는지는 결과로 본다
        choose(1)
        ui.waitUntil(10000){Town.book.mons.size==2&&vm.flying==null};capture("vl-landed");ui.runOnIdle{assertEquals(three[1].trait,Town.book.mons.last().trait);assertEquals(three[1].kind,Town.book.mons.last().kind%24);assertEquals(id,Town.book.mons.last().village);assertEquals(1,vm.lessonNow()!!.second.report.progress);assertTrue(Town.book.missed.isEmpty())}
        ui.waitUntil(8000){ui.onAllNodesWithTag("party").fetchSemanticsNodes().isEmpty()}
        // 수업 중에 마을을 크게 보고 하던 대화로 돌아온다
        ui.onNodeWithTag("menu").performClick();ui.onNodeWithTag("nest").performClick();ui.waitUntil(5000){vm.villageOpen};Thread.sleep(5000);capture("vl-village");ui.onNodeWithTag("talk-bubble").performClick();ui.waitUntil(5000){!vm.villageOpen};val said=vm.session.turns.size
        for((i,a) in listOf(1 to "기울기는 3이에요",2 to "한 변은 5",3 to "답은 -4")){
            ui.onNodeWithTag("talk").performScrollToNode(hasTestTag("next"));ui.onNodeWithTag("next").performClick();ui.waitUntil(30000){vm.reader.solving!=null&&!vm.busy&&!vm.finding}
            answer(a);ui.onNodeWithTag("send").performClick();ui.waitUntil(20000){vm.picking!=null&&!vm.reader.grading};choose(i%3);ui.waitUntil(15000){Town.book.mons.size==i+2&&vm.flying==null}
        }
        assertTrue(vm.session.turns.size>said)
        // 오늘 분량을 풀면 길이 한 칸 이어진다. 설명하기는 하고 싶을 때 한다
        ui.runOnIdle{assertEquals(5,Town.book.mons.size);assertEquals(4,vm.lessonNow()!!.second.report.progress);assertEquals(1,Quests.now(id)!!.days);assertEquals(5,Town.book.mons.map{it.kind}.distinct().size)}
        ui.onNodeWithTag("talk").performScrollToNode(hasTestTag("day-end"));capture("vl-day");ui.onNodeWithTag("explain-open").performClick();ui.onNodeWithTag("explain").performTextInput("기울기는 x가 1 커질 때 y가 변하는 양이에요. 3x면 3씩 커져요.");capture("vl-explain")
        ui.onNodeWithTag("explain-go").performClick();ui.waitUntil(10000){vm.finished.isNotEmpty()};capture("vl-finish");ui.runOnIdle{assertTrue(vm.lessonNow()!!.second.done);assertEquals(1,Town.book.lands.size)}
        ui.onNodeWithTag("see-village").press()
        // 마을에서 몬 다섯이 폰 안의 두뇌로 움직인다
        ui.waitUntil(60000){Village.ready&&vm.visit==id};ui.waitUntil(90000){VillageMind.count>=8};Thread.sleep(6000);capture("vl-world");ui.onNodeWithTag("to-world").performClick();ui.waitUntil(5000){vm.visit.isEmpty()};Thread.sleep(4000);capture("vl-all-2")
        val seen=VillageMind.count
        ui.onNodeWithTag("my-mons").performClick();capture("vl-mons");assertEquals(5,ui.onAllNodesWithTag("mon").fetchSemanticsNodes().size);ui.onNodeWithTag("mo-close").performClick()
        ui.onNodeWithTag("hearts").performClick();ui.waitUntil(10000){Village.heartSheet&&ui.onAllNodesWithTag("heart-count").fetchSemanticsNodes().size==1};capture("vl-hearts")
        // 세금을 걷어 팩으로 바꾼다
        val packs=Town.book.hearts;ui.runOnIdle{Town.change{it.copy(since=System.currentTimeMillis()-86_400_000)}};ui.runOnUiThread{Village.collect()};ui.waitUntil(10000){Town.book.coins>=TownBook.PACK};capture("vl-tax")
        ui.onNodeWithTag("swap").press();ui.waitUntil(5000){Town.book.hearts==packs+1}
        ui.runOnUiThread{Village.heartSheet=false};ui.waitForIdle()
        // 7일을 다 해내면 용돈을 받고 다음 미션이 이어진다
        ui.runOnIdle{vm.updateClass(id){e->val d=e.days.last();e.copy(days=(1..6).map{n->d.copy(date=java.time.LocalDate.parse(today()).minusDays(n.toLong()).toString(),thread="old$n")}+d)};Quests.backdate(id,6)}
        ui.runOnIdle{assertEquals(listOf("won","ask"),Quests.of(id).map{it.state})};ui.onNodeWithTag("my-money").performClick();capture("vl-money");ui.onNodeWithTag("pay-here").press();ui.onNodeWithTag("got").press()
        ui.runOnIdle{assertEquals(listOf("got","run"),Quests.of(id).map{it.state});assertEquals(6000,Quests.received);vm.mo="quests"};capture("vl-quests");ui.onNodeWithTag("quest-past").assertExists();ui.runOnIdle{vm.mo=""}
        // 다른 화면을 보는 동안에도 산다
        ui.runOnUiThread{vm.openClasses()};ui.waitUntil(60000){VillageMind.count>seen+3};capture("vl-classes")
        ui.waitUntil(40000){Town.notes.values.any{"마을" in it}}
        // 껐다 켜도 이어진다
        ui.onNodeWithTag("to-world").performClick();Thread.sleep(3000);ui.runOnUiThread{Village.sleep()};Thread.sleep(2500)
        val world=File(app.filesDir,"village/world.json");assertTrue(world.length()>20000)
        ui.runOnUiThread{Village.close();vm.navigate(Screen.Classes)};ui.waitForIdle();ui.onNodeWithTag("to-world").performClick()
        ui.waitUntil(60000){Village.ready};Thread.sleep(5000);ui.runOnIdle{assertEquals("",Village.problem);assertEquals(row!!.title,Town.name(Village.at.ifEmpty{Town.book.villages[0].id}))};capture("vl-again")
        File(ui.activity.getExternalFilesDir(null),"village.txt").writeText("물음 ${VillageMind.count}\n"+VillageMind.log.joinToString("\n")+"\n"+Town.notes)
    }
}
