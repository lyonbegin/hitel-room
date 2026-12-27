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
import java.util.concurrent.atomic.AtomicInteger

/** 책으로 수업을 만들고, 문제 옆의 몬을 만나고, 설명하고, 마을에서 그 몬이 사는 것까지. Gemma와 쌤은 시험용 답이다 */
class VillageTest {
    private val app get()=InstrumentationRegistry.getInstrumentation().targetContext
    @get:Rule(order=0) val cleanup=object:ExternalResource(){
        fun clear(){listOf("ssam","ssam_extra","ssam_reader","ssam_village","ssam_ai").forEach{app.getSharedPreferences(it,0).edit().clear().commit()};File(app.filesDir,"books").deleteRecursively();File(app.filesDir,"village").deleteRecursively()}
        override fun before(){clear();InstrumentationRegistry.getInstrumentation().runOnMainSync{Village.close()}}
        override fun after(){GemmaEngine.stand=null;InstrumentationRegistry.getInstrumentation().runOnMainSync{Village.close()};clear()}
    }
    @get:Rule(order=1) val ui=createAndroidComposeRule<MainActivity>()
    private fun capture(name:String){ui.waitForIdle();Thread.sleep(1200);val b=InstrumentationRegistry.getInstrumentation().uiAutomation.takeScreenshot();File(ui.activity.getExternalFilesDir(null),"$name.png").outputStream().use{b.compress(Bitmap.CompressFormat.PNG,100,it)}}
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
                    val body=if(query.system.startsWith("SSAM_GRADE")){graded.incrementAndGet();if("학생의 설명" in t||listOf("x=4","3이에요","한 변은 5").any{it in t})"{\"ok\":true,\"why\":\"차근차근 잘 풀었어요.\"}" else "{\"ok\":false,\"why\":\"3을 어느 쪽으로 옮기는지 다시 볼까요?\"}"}
                        else "root = Col([Text(\"먼저 3을 오른쪽으로 옮겨 볼까요?\")])"
                    return TutorStream.finish(body,true)
                }
            }
            vm.reader.import(Uri.fromFile(sample())){row=it}
        }
        ui.waitUntil(30000){row!=null}
        // 서재의 책을 펴고 수업에 묶으면 마을이 생기고 첫 몬과 하트 세 개를 받는다
        ui.runOnUiThread{vm.openBook(BookCard(row!!.id,1))}
        ui.waitUntil(20000){vm.reader.phrasesNow(0).isNotEmpty()&&vm.reader.code!=null}
        capture("vl-band")
        ui.onNodeWithTag("bind").performClick();capture("vl-bind");ui.onNodeWithTag("bind-new").performScrollTo().performClick()
        ui.waitUntil(20000){vm.lessonNow()!=null&&vm.screen==Screen.Reader}
        ui.runOnIdle{assertEquals(1,Town.book.villages.size);assertEquals(1,Town.book.mons.size);assertEquals(TownBook.GIFT,Town.book.hearts)}
        ui.waitUntil(20000){vm.reader.chances(vm,0).size==4&&vm.reader.bubble!=null}
        val c=vm.reader.chances(vm,0);assertEquals(3,c.count{it.kind>=0});capture("vl-reader")
        // 몬을 눌러 답을 낸다. 틀리면 몬은 오지 않고 다시 풀 수 있다
        ui.onNodeWithTag("mon0_${c[0].at}").performClick();capture("vl-solve")
        ui.onNodeWithTag("answer-input").performTextInput("x=7");ui.onNodeWithTag("hand").performClick()
        ui.waitUntil(10000){vm.reader.note.isNotEmpty()&&!vm.reader.grading};capture("vl-wrong")
        ui.runOnIdle{assertEquals(1,Town.book.mons.size);assertEquals(1,Town.book.missed.size)}
        ui.onNodeWithTag("answer-input").performTextReplacement("2x=8, x=4");ui.onNodeWithTag("hand").performClick()
        ui.waitUntil(10000){Town.book.mons.size==2};capture("vl-met")
        ui.runOnIdle{assertEquals(1,vm.lessonNow()!!.second.report.progress);assertTrue(Town.book.missed.isEmpty())}
        // 문제를 두고 물으면 문제 그림도 함께 간다
        ui.runOnUiThread{vm.reader.solve(vm.reader.chances(vm,0)[1])};ui.onNodeWithTag("hint").performClick()
        ui.waitUntil(20000){!vm.busy&&vm.session.turns.size==2};ui.runOnIdle{assertEquals(1,vm.session.turns[0].photos.size)};capture("vl-hint")
        for((i,a) in listOf(1 to "기울기는 3이에요",2 to "한 변은 5")){
            ui.runOnUiThread{vm.reader.solve(vm.reader.chances(vm,0)[i])};ui.onNodeWithTag("answer-input").performTextInput(a);ui.onNodeWithTag("hand").performClick()
            ui.waitUntil(10000){Town.book.solved.size==i+1&&!vm.reader.grading}
        }
        ui.runOnIdle{assertEquals(4,Town.book.mons.size);assertEquals(3,vm.lessonNow()!!.second.report.progress);assertFalse(vm.lessonNow()!!.second.done);assertEquals(4,Town.book.mons.map{it.kind}.distinct().size)}
        // 배운 것을 설명해야 오늘 수업이 끝나고 땅이 넓어진다
        ui.onNodeWithTag("explain-open").performClick();ui.onNodeWithTag("explain").performTextInput("기울기는 x가 1 커질 때 y가 변하는 양이에요. 3x면 3씩 커져요.");capture("vl-explain")
        ui.onNodeWithTag("explain-go").performClick();ui.waitUntil(10000){vm.finished.isNotEmpty()};capture("vl-finish")
        ui.runOnIdle{assertTrue(vm.lessonNow()!!.second.done);assertEquals(1,Town.book.lands.size)}
        ui.onNodeWithTag("see-village").performScrollTo().performClick()
        // 마을에서 몬 넷이 폰 안의 두뇌로 움직인다
        ui.waitUntil(60000){Village.ready};ui.waitUntil(90000){VillageMind.count>=8};Thread.sleep(6000);capture("vl-world")
        val seen=VillageMind.count
        ui.onNodeWithTag("hearts").performClick()
        ui.waitUntil(10000){Village.heartSheet}
        ui.waitUntil(10000){ui.onAllNodesWithTag("heart-count").fetchSemanticsNodes().size==1};capture("vl-hearts")
        ui.runOnUiThread{Village.heartSheet=false};ui.waitForIdle()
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
