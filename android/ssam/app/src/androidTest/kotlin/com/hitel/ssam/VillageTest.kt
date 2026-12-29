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

/** 교재로 마을을 만들고, 쌤을 고르고, 문제를 맞혀 몬을 고르고, 세금을 배터리로 바꾸고, 마을에서 그 몬이 사는 것까지. Gemma와 쌤은 시험용 답이다 */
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
    private fun share(tag:String)=ui.onNodeWithTag(tag).fetchSemanticsNode().boundsInRoot.height/ui.onRoot().fetchSemanticsNode().size.height
    private fun sample():File{
        val doc=PdfDocument()
        listOf(listOf("1. 다음 일차방정식을 푸시오.","2x + 3 = 11","","2. y = 3x + 2의 기울기를 구하시오.","","3. 넓이가 25인 정사각형의 한 변의 길이를 구하시오.","","4. 5 - 9의 값을 구하시오."),listOf("일차함수의 기울기","기울기는 x가 1 커질 때 y가 변하는 양이다.")).forEachIndexed{n,rows->
            val p=doc.startPage(PdfDocument.PageInfo.Builder(420,594,n+1).create());val paint=Paint(Paint.ANTI_ALIAS_FLAG).apply{textSize=15f;color=Color.BLACK}
            rows.forEachIndexed{i,t->p.canvas.drawText(t,52f,90f+i*52,paint)};doc.finishPage(p)}
        return File(app.cacheDir,"중2 일차함수 문제집.pdf").also{f->f.outputStream().use(doc::writeTo);doc.close()}
    }
    @Test fun studyBringsMonsToTheVillage(){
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
        capture("vl-band")
        ui.onNodeWithTag("bind").performClick();capture("vl-bind");ui.onNodeWithTag("bind-new").performScrollTo().performClick()
        ui.waitUntil(10000){vm.reader.problemsIn(row!!)==4};ui.onNodeWithTag("coach-solve").performScrollTo().performClick();capture("vl-coach");ui.onNodeWithTag("coach-go").assertIsDisplayed();ui.onNodeWithTag("coach-go").performClick()
        ui.waitUntil(20000){vm.explore.pages.lastOrNull()?.startsWith("mission:")==true};capture("vl-mission");ui.onNodeWithTag("mission-go").assertIsDisplayed();vm.meter=true;ui.onNodeWithTag("mission-go").performClick()
        ui.waitUntil(20000){vm.lessonNow()!=null&&vm.screen==Screen.Reader}
        ui.runOnIdle{assertEquals(1,Town.book.villages.size);assertEquals(1,Town.book.mons.size);assertEquals(TownBook.GIFT,Town.book.hearts);assertEquals(row!!.title,Town.book.villages[0].name);assertEquals(4,vm.lessonNow()!!.second.quantity);assertEquals("solve",vm.lessonNow()!!.first.coach)}
        ui.waitUntil(20000){vm.reader.chances(vm,0).size==4&&vm.reader.bubble!=null}
        val c=vm.reader.chances(vm,0);assertEquals(4,c.count{it.kind>=0});capture("vl-reader")
        // 몬을 눌러 답을 낸다. 틀리면 몬은 오지 않고 다시 풀 수 있다
        ui.onNodeWithTag("mon0_${c[0].at}").performClick();capture("vl-solve")
        // 푸는 자리: 책이 충분히 보이고 단추가 모두 화면 안에 있다
        listOf("solve-panel","answer-input","hint","hand","later","talk").forEach{ui.onNodeWithTag(it).assertIsDisplayed()}
        assertTrue("책 ${share("pages")}",share("pages")>.3f)
        ui.onNodeWithTag("answer-input").performTextInput("x=7");ui.onNodeWithTag("hand").performClick()
        ui.waitUntil(10000){vm.reader.note.isNotEmpty()&&!vm.reader.grading};capture("vl-wrong")
        ui.runOnIdle{assertEquals(1,Town.book.mons.size);assertEquals(1,Town.book.missed.size);assertTrue(Town.book.offers.isEmpty());assertEquals(TownBook.FREE-1,Town.book.free)}
        ui.onNodeWithTag("answer-input").performTextReplacement("2x=8, x=4");ui.onNodeWithTag("hand").performClick()
        // 맞히면 성향이 다른 셋 가운데 하나를 고른다. 닫아도 사라지지 않는다
        ui.waitUntil(10000){vm.pickOpen&&Town.book.offers.size==1};capture("vl-pick");repeat(3){ui.onNodeWithTag("mon-pick$it").assertIsDisplayed()};ui.onNodeWithTag("mon-take").assertIsDisplayed();val three=Town.book.offers[0].picks;assertEquals(3,three.map{it.trait}.distinct().size);assertEquals(3,three.map{it.kind}.distinct().size)
        fun choose(n:Int){ui.onNodeWithTag("mon-pick$n").performClick();ui.onNodeWithTag("mon-take").performScrollTo().performClick()}
        choose(1);ui.waitUntil(10000){Town.book.mons.size==2};capture("vl-met");ui.runOnIdle{assertEquals(three[1].trait,Town.book.mons.last().trait);assertEquals(three[1].kind,Town.book.mons.last().kind%24)}
        ui.runOnIdle{assertEquals(1,vm.lessonNow()!!.second.report.progress);assertTrue(Town.book.missed.isEmpty())}
        // 문제를 두고 물으면 문제 그림도 함께 간다
        ui.runOnUiThread{vm.reader.solve(vm.reader.chances(vm,0)[1])};ui.onNodeWithTag("hint").performClick()
        ui.waitUntil(20000){!vm.busy&&vm.session.turns.size==2};ui.runOnIdle{assertEquals(1,vm.session.turns[0].photos.size);assertNotNull(vm.reader.solving)};capture("vl-hint")
        for((i,a) in listOf(1 to "기울기는 3이에요",2 to "한 변은 5",3 to "답은 -4")){
            ui.runOnUiThread{vm.reader.solve(vm.reader.chances(vm,0)[i])};ui.onNodeWithTag("answer-input").performTextInput(a);ui.onNodeWithTag("hand").performClick()
            ui.waitUntil(10000){Town.book.offers.size==1&&vm.pickOpen&&!vm.reader.grading};choose(i%3);ui.waitUntil(10000){Town.book.mons.size==i+2}
        }
        ui.runOnIdle{assertEquals(5,Town.book.mons.size);assertEquals(4,vm.lessonNow()!!.second.report.progress);assertFalse(vm.lessonNow()!!.second.done);assertEquals(5,Town.book.mons.map{it.kind}.distinct().size)}
        // 배운 것을 설명해야 오늘 수업이 끝나고 땅이 넓어진다
        ui.onNodeWithTag("explain-open").performClick();ui.onNodeWithTag("explain").performTextInput("기울기는 x가 1 커질 때 y가 변하는 양이에요. 3x면 3씩 커져요.");capture("vl-explain")
        ui.onNodeWithTag("explain-go").performClick();ui.waitUntil(10000){vm.finished.isNotEmpty()};capture("vl-finish")
        ui.runOnIdle{assertTrue(vm.lessonNow()!!.second.done);assertEquals(1,Town.book.lands.size);assertEquals(5,Town.book.mons.size)}
        ui.onNodeWithTag("see-village").performScrollTo().performClick()
        // 마을에서 몬 다섯이 폰 안의 두뇌로 움직인다
        ui.waitUntil(60000){Village.ready};ui.waitUntil(90000){VillageMind.count>=8};Thread.sleep(6000);capture("vl-world")
        listOf("village","tax-now","collect","start-lesson","hearts").forEach{ui.onNodeWithTag(it).assertIsDisplayed()};assertTrue("마을 ${share("village")}",share("village")>.5f)
        val seen=VillageMind.count
        ui.onNodeWithTag("hearts").performClick()
        ui.waitUntil(10000){Village.heartSheet}
        ui.waitUntil(10000){ui.onAllNodesWithTag("heart-count").fetchSemanticsNodes().size==1};capture("vl-hearts")
        // 세금을 걷어 팩으로 바꾼다
        val packs=Town.book.hearts;ui.runOnIdle{Town.change{it.copy(since=System.currentTimeMillis()-86_400_000)}};ui.runOnUiThread{Village.collect()};ui.waitUntil(10000){Town.book.coins>=TownBook.PACK};capture("vl-tax")
        ui.onNodeWithTag("swap").performScrollTo().performClick();ui.waitUntil(5000){Town.book.hearts==packs+1}
        ui.runOnUiThread{Village.heartSheet=false};ui.waitForIdle()
        // 지도: 지은 곳은 색, 지을 곳은 흰 선
        ui.runOnUiThread{kotlinx.coroutines.MainScope().launch{Village.call("document.getElementById('mp').click()")}};Thread.sleep(5000);capture("vl-map");ui.runOnUiThread{kotlinx.coroutines.MainScope().launch{Village.call("document.getElementById('mp').click()")}};Thread.sleep(1500)
        // 다른 화면을 보는 동안에도 산다
        ui.onNodeWithTag("nav1").performClick();ui.waitUntil(60000){VillageMind.count>seen+3};capture("vl-classes")
        ui.waitUntil(40000){Town.notes.values.any{"마을" in it}}
        // 껐다 켜도 이어진다
        ui.onNodeWithTag("nav0").performClick();Thread.sleep(3000);ui.runOnUiThread{Village.sleep()};Thread.sleep(2500)
        val world=File(app.filesDir,"village/world.json");assertTrue(world.length()>20000)
        ui.runOnUiThread{Village.close();vm.navigate(Screen.Classes)};ui.waitForIdle();ui.onNodeWithTag("nav0").performClick()
        ui.waitUntil(60000){Village.ready};Thread.sleep(5000);ui.runOnIdle{assertEquals("",Village.problem);assertEquals(row!!.title,Town.name(Village.at.ifEmpty{Town.book.villages[0].id}))};capture("vl-again")
        File(ui.activity.getExternalFilesDir(null),"village.txt").writeText("물음 ${VillageMind.count}\n"+VillageMind.log.joinToString("\n")+"\n"+Town.notes)
    }
}
