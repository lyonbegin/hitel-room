package com.hitel.ssam

import android.app.NotificationManager
import android.graphics.*
import android.graphics.pdf.*
import android.net.Uri
import android.os.ParcelFileDescriptor
import androidx.compose.ui.semantics.*
import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.test.platform.app.InstrumentationRegistry
import org.junit.*
import org.junit.Assert.*
import org.junit.rules.ExternalResource
import java.io.File
import java.util.concurrent.CopyOnWriteArrayList

// 우리식 새 책: 모델 고르기 → 만들기 → 새 책 보기 → 움직이는 그림 → 원본의 주석 → PDF
class RemakeTest {
    private val app get()=InstrumentationRegistry.getInstrumentation().targetContext
    @get:Rule(order=0) val cleanup=object:ExternalResource(){
        fun clear(){
            listOf("ssam","ssam_village","ssam_extra","ssam_reader","ssam_remake").forEach{app.getSharedPreferences(it,0).edit().clear().commit()}
            File(app.filesDir,"books").deleteRecursively()
        }
        override fun before(){clear();ParcelFileDescriptor.AutoCloseInputStream(InstrumentationRegistry.getInstrumentation().uiAutomation.executeShellCommand("pm grant com.hitel.ssam android.permission.POST_NOTIFICATIONS")).use{it.readBytes()}}
        override fun after(){GemmaEngine.stand=null;InstrumentationRegistry.getInstrumentation().runOnMainSync{Remake.queue.map{it.book}.distinct().forEach{Remake.forget(it)}};clear()}
    }
    @get:Rule(order=1) val ui=createAndroidComposeRule<MainActivity>()
    private val asked=CopyOnWriteArrayList<GemmaAsk>()
    private val out get()=ui.activity.getExternalFilesDir(null)
    private fun capture(name:String){
        ui.waitForIdle();Thread.sleep(1000)
        val b=InstrumentationRegistry.getInstrumentation().uiAutomation.takeScreenshot()
        File(out,"$name.png").outputStream().use{b.compress(Bitmap.CompressFormat.PNG,100,it)}
    }
    private fun sample(pages:List<List<String>>)=File(app.cacheDir,"연습 문제집.pdf").also{f->
        val doc=PdfDocument();val paint=Paint(Paint.ANTI_ALIAS_FLAG).apply{textSize=14f;color=Color.BLACK}
        pages.forEachIndexed{n,rows->val p=doc.startPage(PdfDocument.PageInfo.Builder(420,594,n+1).create());rows.forEachIndexed{i,t->p.canvas.drawText(t,36f,70f+i*36,paint)};doc.finishPage(p)}
        f.outputStream().use(doc::writeTo);doc.close()
    }
    private fun answer(q:GemmaAsk):String{
        asked.add(q);Thread.sleep(250)
        return when{
            "그림을 고르는" in q.system->"흐름 | 빛을 받는다 | 물이 쪼개진다 | 양분이 생긴다"
            "푸는 도우미" in q.system->if("연필" in q.text)"주제: 일차방정식\n원리: 등식의 성질\n조건: 연필 3자루와 500원 지우개, 2300원\n구하는 것: 연필 값\n식: 3x + 500 = 2300\n답: ${if("다시 풀어라" in q.text)"600원" else "700원"}\n풀이:\n1. 3x = 1800\n2. x = 600"
                else "주제: 이차방정식\n원리: 완전제곱식\n조건: x^2 + 6x = 16\n구하는 것: 양수 x\n식: x^2 + 6x = 16\n답: 2\n풀이:\n1. 9를 더한다.\n2. (x+3)^2 = 25"
            "연습 과제 두 개" in q.system->"1. 숫자를 바꾸어 풀어 보세요.\n2. 답이 5가 되는 문제를 만들어 보세요."
            "정리하는 도우미" in q.system->if("차례" in q.text)"종류: 기타\n주제: 차례" else "종류: 설명\n주제: 광합성\n원리: 광합성\n핵심: 식물은 빛으로 양분을 만든다.\n문장: 2\n내용:\n- 엽록체에서 일어난다."
            else->"## 왜 중요할까\n모르는 값을 거꾸로 알아낼 수 있어요. 장을 볼 때도 쓰여요.\n## 무엇 때문에 시작됐을까\n1500년에 어떤 왕이 만들었어요. 이 고민은 지금 이 내용에도 그대로 있어요.\n## 바탕이 되는 원리\n양쪽을 똑같이 바꾸면 균형이 그대로예요.\n## 아주 쉽게 풀어 보기\n1. 양쪽에서 같은 것을 빼요. 2300 - 500 = 1800\n2. 똑같이 나누어요. 1800 ÷ 3 = 600\n## 처음으로 돌아오면\n처음 물음의 답이 보여요. x^2 + 6x = 16도 같은 생각이에요.\n## 멈추고 생각하기\n지우개가 800원이라면 어떻게 될까요?\n## 스스로 해 보기\n1. 공책 4권과 300원 스티커로 바꾸어 풀어 보세요.\n2. 답이 5가 되는 문제를 만들어 보세요."
        }
    }
    @Test fun workbookBecomesOurOwnBook(){
        val vm=ui.activity.model;var row:MyBook?=null
        GemmaEngine.stand=::answer
        vm.injected=object:TutorBackend{override fun respond(query:Request,emit:(String)->Unit)=Output(asUi("좋은 생각이에요."),null).also{turn=query}}
        val f=sample(listOf(
            listOf("방정식 연습","1. 이차방정식 x² + 6x = 16의 양수 해를 구하시오.","2. 연필 3자루와 500원짜리 지우개를 사고","2300원을 냈다. 연필 한 자루의 값은 얼마인가?"),
            listOf("광합성","식물은 잎의 엽록체에서 빛에너지로 양분을 만든다.","산소는 밖으로 나간다."),listOf("차례","방정식 1쪽","광합성 2쪽"),listOf("마지막 쪽입니다. 여기는 남겨 둡니다.")))
        ui.runOnUiThread{Remake.init(app);vm.reader.import(Uri.fromFile(f)){row=it}}
        ui.waitUntil(20000){row!=null};val id=row!!.id
        ui.waitUntil(20000){vm.reader.search("광합성").isNotEmpty()}
        ui.runOnUiThread{vm.openBook(BookCard(id,1))}
        ui.waitUntil(10000){vm.reader.phrasesNow(0).isNotEmpty()}
        ui.onNodeWithTag("make").performClick();capture("mk-sheet")
        ui.onNodeWithTag("span-5").assertExists();ui.onNodeWithTag("make-go").performScrollTo().performClick()
        // 문제집 쪽은 문제마다, 설명 쪽은 쪽마다 만든다
        ui.waitUntil(5000){vm.reader.view=="made"};capture("mk-running")
        ui.waitUntil(40000){Remake.queue.isEmpty()&&Remake.made[id].orEmpty().size>=5}
        val made=Remake.made[id]!!
        assertEquals(listOf(0,0,1,2,3),made.map{it.page});assertTrue(made[0].at>=0&&made[1].at>made[0].at)
        assertEquals("ok",made[0].proof);assertEquals("넓이",made[0].parts[3].fig?.kind)
        // 틀린 답(700원)은 식에 넣어 보고 다시 푼다
        assertEquals("ok",made[1].proof);assertEquals("600원",made[1].answer);assertEquals("저울",made[1].parts[3].fig?.kind)
        assertTrue(asked.any{"다시 풀어라" in it.text});assertTrue(asked.filter{it.think>0}.all{it.image!=null})
        assertTrue(made[0].parts[1].text.startsWith("약 3800년 전"));assertFalse(made.flatMap{it.parts}.any{"1500년" in it.text})
        assertTrue(made[0].parts[4].text.contains("x² + 6x = 16"));assertTrue(made[3].blank);assertEquals("흐름",made[2].parts[3].fig?.kind)
        ui.onNodeWithTag("paper0_${made[0].at}").assertExists();capture("mk-book1")
        // 손으로 그림을 움직인다
        ui.onNodeWithTag("made").performScrollToNode(hasTestTag("paper0_${made[0].at}"))
        ui.onAllNodesWithTag("knob-x").onFirst().performScrollTo().performSemanticsAction(SemanticsActions.SetProgress){it(4f)}
        ui.onAllNodesWithTag("figure").assertAny(hasAnyDescendant(hasContentDescription("넓이 그림",substring=true)));ui.onAllNodesWithTag("figure-say").onFirst().performScrollTo();capture("mk-area")
        ui.onAllNodesWithTag("knob-fill",useUnmergedTree=true).onFirst().performScrollTo().performClick();capture("mk-figure")
        ui.onAllNodesWithTag("figure-say").assertAny(hasText("한 변은 7이라서 x=4",substring=true))
        ui.onAllNodesWithTag("answer").onFirst().performScrollTo().performClick();capture("mk-answer")
        // 내 생각을 쌤에게 보이면 해설을 함께 보낸다
        ui.onNodeWithTag("mine0_${made[0].at}").performScrollTo().performTextInput("더 적어져요");ui.onAllNodesWithTag("check-mine",useUnmergedTree=true).onFirst().performScrollTo().performClick()
        ui.waitUntil(10000){!vm.busy&&vm.reader.bubble?.tutor=="좋은 생각이에요."};capture("mk-think")
        assertTrue(turn!!.system.contains("학생이 지금 보고 있는 해설"));assertTrue(turn!!.turns.last().text.contains("더 적어져요"))
        ui.runOnUiThread{vm.reader.dismiss()}
        // 읽어 주기
        ui.onNodeWithTag("read-made",useUnmergedTree=true).performClick();ui.waitUntil(10000){vm.reader.playing&&vm.reader.madeSpot!=null}
        ui.runOnUiThread{vm.reader.skip(1);vm.reader.pausePlay();assertTrue(vm.reader.madeSpot!!.third>=1)}
        // 원본에는 주석이 붙고 서로 오간다
        ui.onNodeWithTag("view-book").performClick();ui.waitUntil(10000){vm.reader.view=="book"};ui.runOnUiThread{vm.reader.go(0)};Thread.sleep(800);capture("mk-notes")
        ui.onNodeWithTag("note0_${made[1].at}",useUnmergedTree=true).performClick()
        ui.waitUntil(5000){vm.reader.view=="made"};capture("mk-book2")
        // 만든 새 책은 내 서재에 따로 있고, 누르면 새 책으로 열린다
        ui.runOnUiThread{vm.openLearning("library")};ui.waitUntil(10000){ui.onAllNodesWithTag("volume-Made").fetchSemanticsNodes().isNotEmpty()};capture("mk-library")
        ui.onNodeWithTag("shelf-Made").performClick();ui.onAllNodesWithTag("volume-Book").assertCountEquals(0);ui.onNodeWithTag("volume-Made").performClick()
        ui.waitUntil(10000){vm.screen==Screen.Reader&&vm.reader.view=="made"}
        // PDF
        val pdf=File(out,"mk-book.pdf");val n=RemakePdf.write(app,row!!.title,made,pdf);assertTrue("$n",n>=5)
        ParcelFileDescriptor.open(pdf,ParcelFileDescriptor.MODE_READ_ONLY).use{fd->PdfRenderer(fd).use{r->assertEquals(n,r.pageCount);repeat(minOf(3,n)){i->r.openPage(i).use{p->val b=Bitmap.createBitmap(p.width*2,p.height*2,Bitmap.Config.ARGB_8888);b.eraseColor(Color.WHITE);p.render(b,null,null,PdfRenderer.Page.RENDER_MODE_FOR_DISPLAY);File(out,"mk-pdf$i.png").outputStream().use{b.compress(Bitmap.CompressFormat.PNG,100,it)}}}}}
        // 원본은 그대로다
        assertArrayEquals(f.readBytes(),vm.reader.file(id).readBytes())
    }
    @Volatile private var turn:Request?=null
    @Test fun keepsWorkingInTheBackgroundAndCanPause(){
        val vm=ui.activity.model;var row:MyBook?=null
        GemmaEngine.stand={q->Thread.sleep(300);answer(q)}
        ui.runOnUiThread{Remake.init(app);vm.reader.import(Uri.fromFile(sample((1..6).map{n->listOf("식물 이야기 $n","식물은 잎의 엽록체에서 빛에너지로 양분을 만든다.","산소는 밖으로 나간다.")}))){row=it}}
        ui.waitUntil(20000){row!=null};val id=row!!.id
        ui.runOnUiThread{vm.openBook(BookCard(id,1));Remake.add(app,row!!,0 until 6)}
        ui.waitUntil(20000){Remake.made[id].orEmpty().isNotEmpty()}
        ui.runOnUiThread{Remake.pause()};Thread.sleep(1500);val held=Remake.made[id].orEmpty().size
        assertFalse(Remake.running);assertTrue(Remake.queue.isNotEmpty());assertTrue(Remake.queue.all{it.state=="wait"})
        fun shell(c:String)=ParcelFileDescriptor.AutoCloseInputStream(InstrumentationRegistry.getInstrumentation().uiAutomation.executeShellCommand(c)).bufferedReader().use{it.readText()}
        ui.runOnUiThread{Remake.resume(app)};Thread.sleep(800)
        try{
            shell("input keyevent KEYCODE_HOME");Thread.sleep(1500)
            assertTrue(shell("dumpsys activity services com.hitel.ssam").contains("RemakeService"))
            val end=System.currentTimeMillis()+40000;while(Remake.queue.isNotEmpty()&&System.currentTimeMillis()<end)Thread.sleep(500)
            assertEquals(6,Remake.made[id].orEmpty().size);assertTrue(held in 1..5)
            Thread.sleep(5000);assertTrue(app.getSystemService(NotificationManager::class.java).activeNotifications.any{it.notification.extras.getString("android.title")=="새 책이 준비됐어요"})
        }finally{shell("am start -n com.hitel.ssam/.MainActivity");Thread.sleep(1500)}
    }
    @Test fun twoGemmaModelsAreOffered(){
        val vm=ui.activity.model
        ui.runOnUiThread{vm.gemmaSheet=true}
        ui.onNodeWithTag("gemma-e2b").assertExists();ui.onNodeWithTag("gemma-e4b").assertExists()
        ui.onNodeWithTag("gemma-get-e2b",useUnmergedTree=true).assertExists();ui.onNodeWithTag("gemma-get-e4b",useUnmergedTree=true).assertExists();capture("mk-models")
        // 다른 파일은 받아들이지 않는다
        val bad=File(app.cacheDir,"bad.litertlm").apply{writeText("not a model")}
        ui.runOnUiThread{Gemma.load(app,Gemma.offers[0],Uri.fromFile(bad))}
        ui.waitUntil(20000){Gemma.problem["e2b"]!=null};assertTrue(Gemma.problem["e2b"]!!.contains("파일 크기가 달라요"));assertNotEquals(true,Gemma.ready["e2b"])
        // 실제 서버에서 받기 시작하고, 멈추면 받은 만큼 남는다
        ui.runOnUiThread{Gemma.delete(app,Gemma.offers[0])};Thread.sleep(500);ui.runOnUiThread{Gemma.fetch(app,Gemma.offers[0])}
        ui.waitUntil(60000){(Gemma.progress["e2b"]?:0f)>.01f||Gemma.problem["e2b"]!=null};capture("mk-fetch")
        assertNull(Gemma.problem["e2b"]);ui.runOnUiThread{Gemma.cancel("e2b")};Thread.sleep(1000)
        assertTrue(Gemma.held(app,Gemma.offers[0])>.005f);ui.runOnUiThread{Gemma.delete(app,Gemma.offers[0])};Thread.sleep(500)
    }
    @Test fun everyFigureDraws(){
        val rows=listOf("그래프 | x^2-4*x+3","그래프 | a*sin(x)+b","접선 | x^3-3x+1 | 2","넓이 | 2 | 6","저울 | 3 | 500 | 2300","직각삼각형 | 3 | 4","원 | 60","분수 | 3 | 4","수직선 | -3 | 0 | 5","점무늬 | 2 | 3","확률 | 3 | 25","막대 | 사과=3 | 배=5 | 오렌지 주스=12","흐름 | 햇빛을 받는다 | 물이 쪼개진다 | 당이 만들어진다","비교 | 동물 세포: 엽록체 없음, 세포벽 없음 | 식물 세포: 엽록체 있음, 세포벽 있음")
        val face=RemakePdf.face(app);val b=Bitmap.createBitmap(1440,2300,Bitmap.Config.ARGB_8888);b.eraseColor(Color.WHITE);val c=Canvas(b);val y=FloatArray(3)
        for(s in rows){val f=Figures.read(s);assertNotNull(s,f);val k=y.indices.minBy{y[it]};val h=Figures.height(f!!)*460/340
            c.save();c.translate(10+k*475f,y[k]+10);Figures.paint(c,f,if(f.kind=="흐름")mapOf("s" to 2f) else Figures.knobs(f).associate{it.name to it.start},460f,face);c.restore();y[k]+=h+24;Figures.caption(f,Figures.still(f));Figures.paint(Canvas(),f,Figures.still(f),340f,face)}
        File(out,"mk-figures.png").outputStream().use{b.compress(Bitmap.CompressFormat.PNG,100,it)}
    }
}
