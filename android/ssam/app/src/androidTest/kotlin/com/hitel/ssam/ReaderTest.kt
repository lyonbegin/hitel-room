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
import java.util.concurrent.CopyOnWriteArrayList

// 대화 → 교재 카드 → 리더 → 풍선 대화 → 듣기 → 대화로 돌아오기
class ReaderTest {
    private val app get()=InstrumentationRegistry.getInstrumentation().targetContext
    @get:Rule(order=0) val cleanup=object:ExternalResource(){
        fun clear(){
            listOf("ssam","ssam_village","ssam_extra","ssam_reader").forEach{app.getSharedPreferences(it,0).edit().clear().commit()}
            File(app.filesDir,"books").deleteRecursively()
        }
        override fun before(){clear()}
        override fun after(){clear()}
    }
    @get:Rule(order=1) val ui=createAndroidComposeRule<MainActivity>()
    private val asked=CopyOnWriteArrayList<Request>()
    private fun capture(name:String){
        ui.waitForIdle();Thread.sleep(1200)
        val b=InstrumentationRegistry.getInstrumentation().uiAutomation.takeScreenshot()
        File(ui.activity.getExternalFilesDir(null),"$name.png").outputStream().use{b.compress(Bitmap.CompressFormat.PNG,100,it)}
    }
    private fun sample():File{
        val doc=PdfDocument()
        val pages=listOf(
            listOf("Unit 3  A Trip to the Store","","We went to the store on Sunday.","We ran out of milk, so we had to buy some.","My brother forgot his wallet at home.","우리는 우유를 사러 다시 가게에 갔습니다.","","1. We ___ out of milk.","2. My brother ___ his wallet."),
            listOf("Unit 3  Practice","","They came back home before dinner.","Nobody wanted to go out again."))
        pages.forEachIndexed{n,rows->
            val p=doc.startPage(PdfDocument.PageInfo.Builder(420,594,n+1).create())
            val paint=Paint(Paint.ANTI_ALIAS_FLAG).apply{textSize=15f;color=Color.BLACK}
            rows.forEachIndexed{i,t->p.canvas.drawText(t,40f,70f+i*34,paint)}
            doc.finishPage(p)
        }
        return File(app.cacheDir,"English Reading.pdf").also{f->f.outputStream().use(doc::writeTo);doc.close()}
    }
    @Test fun chatOpensReaderAndKeepsTheConversation(){
        val vm=ui.activity.model
        var row:MyBook?=null
        ui.runOnUiThread{
            vm.injected=object:TutorBackend{
                override fun respond(query:Request,emit:(String)->Unit):Output{
                    asked.add(query)
                    val text=when{
                        query.system.contains("SSAM_CAST")->"[3] 쌤: 왜 가게에 갔을까요?\n[4] 친구: 우유가 다 떨어져서요!\n[5] 쌤: 맞아요. 그런데 지갑을 두고 왔네요."
                        query.system.contains("PDF 리더에서")->"root = Col([Text(\"다 떨어졌다는 뜻이에요. 과거의 일이라서 ran을 썼어요.\")])"
                        else->"root = Col([Text(\"교재에 딱 맞는 문장이 있어요. 함께 펴 볼까요?\")])\nSSAM_BOOK "+json.toJson(BookCard(row!!.id,1,"We ran out of milk","read","과거형 문장"))
                    }
                    val sse=text.chunked(9).joinToString(""){"data: "+json.toJson(mapOf("choices" to listOf(mapOf("delta" to mapOf("content" to it)))))+"\n\n"}+"data: [DONE]\n\n"
                    Thread.sleep(150)
                    return TutorStream.read(sse.reader().buffered(),emit)
                }
            }
            vm.reader.import(Uri.fromFile(sample())){row=it}
        }
        ui.waitUntil(20000){row!=null}
        ui.waitUntil(30000){vm.reader.search("milk").size>=2}
        assertEquals(2,row!!.pages)

        // 평소처럼 쌤과 대화하다가 교재 카드를 받는다
        ui.onNodeWithText("1:1 쌤").performClick()
        ui.onNodeWithTag("draft").performTextInput("과거형 milk 문장이 헷갈려요")
        ui.onNodeWithTag("send").performClick()
        ui.waitUntil(10000){!vm.busy&&vm.session.turns.size==2}
        assertTrue(asked[0].system.contains("We ran out of milk, so we had to buy some."))
        ui.onNodeWithTag("bookcard").assertExists();capture("rd-card")
        val talk=vm.session.id

        // 카드를 누르면 그 문장에서 리더가 열린다
        ui.onNodeWithTag("card-open").performClick()
        ui.waitUntil(15000){vm.reader.focus!=null}
        ui.onNodeWithTag("reader").assertExists()
        assertTrue(vm.reader.phrase(vm.reader.focus)!!.text.startsWith("We ran out of milk"))
        assertEquals(talk,vm.session.id);capture("rd-open")

        // 문장을 두고 묻고, 답은 풍선에 뜬다
        ui.onNodeWithTag("meaning").performClick()
        ui.waitUntil(10000){!vm.busy&&vm.reader.bubble?.tutor?.contains("떨어졌다")==true}
        assertTrue(asked.last().turns.last().hidden.contains("We ran out of milk"))
        ui.onNodeWithTag("mine").assertExists();capture("rd-answer")
        ui.onNodeWithTag("ask").performTextInput("그럼 run은 언제 써요?")
        ui.onNodeWithTag("ask-send").performClick()
        ui.waitUntil(10000){!vm.busy&&vm.session.turns.size==6};capture("rd-ask")
        assertEquals("",vm.session.draft)
        ui.runOnUiThread{vm.reader.toggleSaved();vm.reader.judge("we run out of milk so we had to buy some")};capture("rd-practice")
        ui.runOnUiThread{vm.reader.dismiss()};capture("rd-marks")

        // 책의 글자를 직접 눌러도 문장이 골라진다
        val target=vm.reader.phrasesNow(0).indexOfFirst{it.text.startsWith("My brother forgot")}
        val q=vm.reader.phrasesNow(0)[target].boxes.first()
        // 쪽 아래가 가려져 있으면 width와 height는 보이는 만큼만 센다. 쪽 전체 크기로 자리를 잡는다
        val whole=ui.onNodeWithTag("page0").fetchSemanticsNode().size
        ui.onNodeWithTag("page0").performTouchInput{click(androidx.compose.ui.geometry.Offset(whole.width*(q[0]+q[2])/2,whole.height*(q[1]+q[3])/2))}
        ui.runOnIdle{assertEquals(Spot(0,target),vm.reader.focus)}
        ui.runOnUiThread{vm.reader.dismiss()}

        // 듣다가 끼어들어 묻고, 멈춘 자리부터 이어 듣는다
        ui.onNodeWithTag("listen").performClick()
        ui.waitUntil(15000){vm.reader.playing&&vm.reader.bubble?.kind==BubbleKind.Cast};capture("rd-listen")
        ui.waitUntil(20000){vm.reader.bubble?.who=="친구"}
        ui.onNodeWithTag("pause").performClick()
        val stopped=vm.reader.focus
        ui.runOnUiThread{vm.reader.ask("왜 우유가 떨어졌어요?")}
        ui.waitUntil(10000){!vm.busy&&vm.session.turns.size==8}
        ui.onNodeWithTag("resume").assertExists();capture("rd-interrupt")
        ui.onNodeWithTag("resume").performClick()
        ui.waitUntil(10000){vm.reader.playing}
        ui.runOnUiThread{assertEquals(stopped?.page,vm.reader.focus?.page);vm.reader.pause()}
        assertEquals(1,asked.count{it.system.contains("SSAM_CAST")&&it.turns.last().text.contains("Reading 1쪽")})

        // 돌아가면 하던 대화가 그대로 있다
        ui.onNodeWithContentDescription("뒤로").performClick()
        ui.onNodeWithTag("draft").assertExists()
        assertEquals(talk,vm.session.id);assertEquals(8,vm.session.turns.size);capture("rd-back")
        ui.onNodeWithText("왜 우유가 떨어졌어요?").assertIsDisplayed()
        ui.runOnUiThread{vm.page("my-books")};capture("rd-books")
        ui.onAllNodesWithTag("mybook").onFirst().assertExists()
        ui.onNodeWithText("쌤과 읽기").performClick()
        ui.onNodeWithTag("reader").assertExists()
        ui.runOnIdle{assertEquals("book-"+row!!.id,vm.session.id)}
    }
    @Test fun unknownPagesNeverBecomeCards(){
        val vm=ui.activity.model
        ui.runOnUiThread{
            vm.reader.add(MyBook("b1","책",3))
            assertNull(vm.reader.check(BookCard("b1",9)))
            assertNull(vm.reader.check(BookCard("none",1)))
            assertEquals("",vm.reader.check(BookCard("b1",2,"지어낸 문장"))?.quote)
            vm.reader.remove("b1")
        }
    }
}
