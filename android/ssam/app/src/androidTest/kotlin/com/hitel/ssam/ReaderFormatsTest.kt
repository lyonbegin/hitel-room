package com.hitel.ssam

import android.app.NotificationManager
import android.graphics.*
import android.graphics.pdf.PdfDocument
import android.net.Uri
import android.os.ParcelFileDescriptor
import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.test.platform.app.InstrumentationRegistry
import kotlinx.coroutines.runBlocking
import org.junit.*
import org.junit.Assert.*
import org.junit.rules.ExternalResource
import java.io.File
import java.util.zip.*

// EPUB, 스캔본, 두 단 편집, 화면을 끈 재생, Supertonic 합성
class ReaderFormatsTest {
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
    private fun capture(name:String){
        ui.waitForIdle();Thread.sleep(1200)
        val b=InstrumentationRegistry.getInstrumentation().uiAutomation.takeScreenshot()
        File(ui.activity.getExternalFilesDir(null),"$name.png").outputStream().use{b.compress(Bitmap.CompressFormat.PNG,100,it)}
    }
    private fun shell(c:String)=ParcelFileDescriptor.AutoCloseInputStream(InstrumentationRegistry.getInstrumentation().uiAutomation.executeShellCommand(c)).bufferedReader().use{it.readText()}
    private fun load(f:File):MyBook{
        val vm=ui.activity.model
        var row:MyBook?=null
        ui.runOnUiThread{vm.reader.import(Uri.fromFile(f)){row=it}}
        ui.waitUntil(30000){row!=null}
        return row!!
    }
    private fun pdf(name:String,w:Int=420,h:Int=594,pages:Int=1,draw:(Canvas,Int)->Unit)=File(app.cacheDir,name).also{f->
        val doc=PdfDocument()
        repeat(pages){n->val p=doc.startPage(PdfDocument.PageInfo.Builder(w,h,n+1).create());draw(p.canvas,n);doc.finishPage(p)}
        f.outputStream().use(doc::writeTo);doc.close()
    }
    private val ink=Paint(Paint.ANTI_ALIAS_FLAG).apply{color=Color.BLACK}
    private fun epub(name:String,locked:Boolean=false)=File(app.cacheDir,name).also{f->ZipOutputStream(f.outputStream()).use{z->
        fun put(path:String,data:ByteArray){z.putNextEntry(ZipEntry(path));z.write(data);z.closeEntry()}
        put("mimetype","application/epub+zip".toByteArray())
        put("META-INF/container.xml","""<container xmlns="urn:oasis:names:tc:opendocument:xmlns:container"><rootfiles><rootfile full-path="OEBPS/content.opf"/></rootfiles></container>""".toByteArray())
        if(locked)put("META-INF/encryption.xml","""<encryption xmlns:enc="http://www.w3.org/2001/04/xmlenc#"><enc:EncryptedData><enc:EncryptionMethod Algorithm="http://www.w3.org/2001/04/xmlenc#aes128-cbc"/></enc:EncryptedData></encryption>""".toByteArray())
        put("OEBPS/content.opf","""<package xmlns="http://www.idpf.org/2007/opf"><metadata xmlns:dc="http://purl.org/dc/elements/1.1/"><dc:title>시골 가게 이야기</dc:title></metadata><manifest>
            <item id="a" href="text/one.xhtml" media-type="application/xhtml+xml"/><item id="b" href="text/two.xhtml" media-type="application/xhtml+xml"/><item id="n" href="nav.xhtml" properties="nav" media-type="application/xhtml+xml"/><item id="i" href="img/store.png" media-type="image/png"/></manifest>
            <spine><itemref idref="a"/><itemref idref="b"/></spine></package>""".toByteArray())
        put("OEBPS/nav.xhtml","""<html xmlns="http://www.w3.org/1999/xhtml" xmlns:epub="http://www.idpf.org/2007/ops"><body><nav epub:type="toc"><ol><li><a href="text/one.xhtml">첫째 장</a></li><li><a href="text/two.xhtml#mid">둘째 장</a></li></ol></nav></body></html>""".toByteArray())
        val pic=Bitmap.createBitmap(600,300,Bitmap.Config.ARGB_8888).apply{eraseColor(Color.rgb(190,222,210));Canvas(this).drawRect(200f,110f,400f,300f,Paint().apply{color=Color.rgb(60,130,110)})}
        put("OEBPS/img/store.png",java.io.ByteArrayOutputStream().also{pic.compress(Bitmap.CompressFormat.PNG,100,it)}.toByteArray())
        val long=(1..40).joinToString(" "){"그날 $it 번째 손님이 가게 문을 열고 들어왔습니다."}
        put("OEBPS/text/one.xhtml","""<html><head><title>x</title><style>p{}</style></head><body><h1>첫째 장&nbsp;가게</h1><p>We ran <b>out of milk</b>.&#160;우유가 다 떨어졌어요.</p><img src="../img/store.png" alt=""/><ul><li>빵</li><li>우유</li></ul><p>$long</p></body></html>""".toByteArray())
        put("OEBPS/text/two.xhtml","""<html><body><p>앞부분입니다.</p><h2 id="mid">둘째 장</h2><p>그들은 저녁 전에 돌아왔습니다.</p></body></html>""".toByteArray())
    }}
    @Test fun epubReadsLikeABook(){
        val vm=ui.activity.model
        val b=load(epub("store.epub"))
        assertEquals("시골 가게 이야기",b.title);assertEquals("epub",b.kind);assertTrue(b.pages>=4)
        ui.waitUntil(10000){vm.reader.search("저녁").isNotEmpty()}
        val hit=vm.reader.search("milk").first()
        assertEquals("We ran out of milk.",hit.text)
        ui.runOnUiThread{vm.openBook(BookCard(b.id,hit.spot.page+1,hit.text))}
        ui.waitUntil(10000){vm.reader.focus==hit.spot&&vm.reader.toc.size==2};capture("rd-epub")
        // 글자 위치가 실제 그림과 맞는지 눌러서 확인한다
        val at=vm.reader.phrasesNow(0).indexOfFirst{it.text.contains("다 떨어졌어요")}
        val q=vm.reader.phrasesNow(0)[at].boxes.first()
        ui.runOnUiThread{vm.reader.dismiss()}
        ui.onNodeWithTag("page0").performTouchInput{click(androidx.compose.ui.geometry.Offset(width*(q[0]+q[2])/2,height*(q[1]+q[3])/2))}
        ui.runOnIdle{assertEquals(at,vm.reader.focus?.at)}
        ui.runOnUiThread{vm.reader.dismiss()}
        ui.onNodeWithContentDescription("목차와 쪽 이동").performClick();capture("rd-toc")
        ui.onNodeWithText("둘째 장").performClick()
        val target=vm.reader.toc[1].page
        ui.waitUntil(10000){vm.reader.page==target};capture("rd-epub2")
        assertTrue(vm.reader.phrasesNow(target).any{it.text=="둘째 장"})
    }
    @Test fun protectedEpubIsRefused(){
        val vm=ui.activity.model
        ui.runOnUiThread{vm.reader.import(Uri.fromFile(epub("locked.epub",true)))}
        ui.waitUntil(10000){vm.notice.contains("DRM")}
        assertTrue(vm.reader.books.isEmpty())
    }
    @Test fun scannedPageBecomesText(){
        val vm=ui.activity.model
        val shot=Bitmap.createBitmap(1260,1782,Bitmap.Config.ARGB_8888).apply{eraseColor(Color.rgb(250,249,244))}
        Canvas(shot).apply{rotate(.4f);ink.textSize=44f;listOf("Unit 3  A Trip to the Store","We ran out of milk, so we had to buy some.","우리는 우유를 사러 다시 가게에 갔습니다.","동생은 지갑을 집에 두고 왔습니다.").forEachIndexed{i,t->drawText(t,110f,220f+i*110,ink)}}
        val b=load(pdf("scan.pdf"){c,_->c.drawBitmap(shot,null,Rect(0,0,420,594),Paint(Paint.FILTER_BITMAP_FLAG))})
        ui.waitUntil(60000){vm.reader.search("milk").isNotEmpty()}
        val hit=vm.reader.search("milk").first()
        assertTrue(hit.text,hit.text.contains("ran out of milk"))
        assertTrue(vm.reader.search("가게에").toString(),vm.reader.search("가게에").any{it.text.contains("우유를")})
        ui.runOnUiThread{vm.openBook(BookCard(b.id,1,hit.text))}
        ui.waitUntil(10000){vm.reader.focus!=null};capture("rd-scan")
    }
    @Test fun twoColumnsStayInOrder(){
        val vm=ui.activity.model
        ink.textSize=11f
        val b=load(pdf("columns.pdf"){c,_->
            c.drawText("Reading Practice for the Final Examination of This Semester",40f,50f,ink)
            repeat(12){i->c.drawText("Left sentence number $i ends.",40f,90f+i*20,ink);c.drawText("Right sentence number $i ends.",230f,90f+i*20,ink)}
        })
        val rows=runBlocking(kotlinx.coroutines.Dispatchers.Main){vm.reader.phrasesOf(b,0)}.map{it.text}
        assertTrue(rows.toString(),rows.indexOf("Left sentence number 11 ends.") in 0 until rows.indexOf("Right sentence number 0 ends."))
    }
    @Test fun keepsPlayingWithScreenOff(){
        val vm=ui.activity.model
        ink.textSize=14f
        val b=load(pdf("long.pdf",pages=6){c,n->repeat(12){i->c.drawText("Page ${n+1} sentence ${i+1} is here.",40f,60f+i*30,ink)}})
        ui.runOnUiThread{vm.openBook(BookCard(b.id,1))}
        ui.waitUntil(10000){vm.reader.phrasesNow(0).isNotEmpty()}
        ui.runOnUiThread{vm.reader.read(Spot(0,0))}
        ui.waitUntil(20000){vm.reader.focus!=null&&vm.reader.playing}
        try{
            shell("input keyevent KEYCODE_HOME");Thread.sleep(1500);shell("input keyevent KEYCODE_SLEEP");Thread.sleep(2000)
            fun spot()=vm.reader.focus!!.let{it.page*100+it.at}
            val before=spot()
            assertTrue(shell("dumpsys activity services com.hitel.ssam").contains("isForeground=true"))
            Thread.sleep(16000)
            assertTrue("stopped at $before",vm.reader.playing&&spot()>before)
            // 알림의 단추로 멈추고 다시 잇는다
            val note=app.getSystemService(NotificationManager::class.java).activeNotifications.first{it.id==7}.notification
            note.actions[1].actionIntent.send();Thread.sleep(1500)
            assertFalse(vm.reader.playing);val held=spot()
            app.getSystemService(NotificationManager::class.java).activeNotifications.first{it.id==7}.notification.actions[1].actionIntent.send();Thread.sleep(2000)
            assertTrue(vm.reader.playing);assertTrue(spot()>=held)
        }finally{
            shell("input keyevent KEYCODE_WAKEUP");shell("wm dismiss-keyguard");Thread.sleep(1000)
            shell("am start -n com.hitel.ssam/.MainActivity");Thread.sleep(1500)
        }
        InstrumentationRegistry.getInstrumentation().runOnMainSync{vm.reader.pause()}
    }
    @Test fun guideLeadsToLocalSpeech(){
        val vm=ui.activity.model
        val speech=app.getSharedPreferences("ssam_speech",0)
        speech.edit().clear().commit()
        try{
            ui.runOnUiThread{vm.open()}
            ui.waitUntil(10000){vm.voiceGuide}
            ui.onNodeWithText("음성을 골라 주세요").assertExists();capture("rd-guide")
            ui.onNodeWithTag("voice-guide-go").performClick();capture("rd-setup")
            // 고르기만 하고 파일이 없으면 준비된 것으로 치지 않는다
            ui.onNodeWithTag("stt-sense").performScrollTo().performClick()
            ui.runOnIdle{assertEquals(Stt.SENSE,Speech.stt);assertNull(Speech.ear);assertFalse(Speech.settled)}
            ui.onNodeWithTag("sense-fetch",useUnmergedTree=true).performScrollTo().performClick()
            ui.onNodeWithTag("voice-fetch",useUnmergedTree=true).performScrollTo().performClick();capture("rd-setup2")
            ui.waitUntil(600000){(Speech.sense.ready||Speech.sense.problem.isNotEmpty())&&(SuperVoice.ready||SuperVoice.pack.problem.isNotEmpty())}
            assertEquals("",Speech.sense.problem);assertEquals("",SuperVoice.pack.problem)
            ui.runOnIdle{assertEquals(Stt.SENSE,Speech.ear);assertEquals(Tts.SUPER,Speech.mouth);assertTrue(Speech.settled)};capture("rd-setup3")
            // Supertonic이 만든 말을 SenseVoice가 다시 알아듣는지 기기 안에서 확인한다
            val log=StringBuilder()
            for((text,who,lang) in listOf(Triple("왜 가게에 갔을까요?",0,"ko-KR"),Triple("우유가 다 떨어져서 다시 사러 갔어요.",6,"ko-KR"),Triple("We ran out of milk, so we had to buy some.",0,"en-US"))){
                val (pcm,rate)=runBlocking{SuperVoice.make(app,text,who,1f)}
                val t=System.nanoTime()
                val back=runBlocking{Ears.text(app,pcm,rate,lang)}
                log.append("$text => $back (${(System.nanoTime()-t)/1_000_000}ms)\n")
                fun n(s:String)=s.lowercase().filter{it.isLetterOrDigit()}
                assertEquals(log.toString(),n(text),n(back))
            }
            val t=System.nanoTime()
            runBlocking{SuperVoice.play(app,"왜 가게에 갔을까요?","쌤",1f)}
            log.append("play ${(System.nanoTime()-t)/1e9}s\n");File(ui.activity.getExternalFilesDir(null),"voice.txt").writeText(log.toString())
            ui.onNodeWithTag("voice-done").performScrollTo().performClick()
            ui.runOnIdle{assertFalse(vm.voiceSetup)}
        }finally{
            speech.edit().putString("stt","PHONE").putString("tts","PHONE").putBoolean("asked",true).commit()
            ui.runOnUiThread{Speech.check(app)}
        }
    }
    @Test fun wrongSodaFileIsRefused(){
        val vm=ui.activity.model
        val f=File(app.cacheDir,"fake.zip").apply{writeText("not a model")}
        ui.runOnUiThread{Speech.loadSoda(app,Uri.fromFile(f))}
        ui.waitUntil(20000){!Speech.importing&&Speech.problem.isNotEmpty()}
        assertTrue(Speech.problem,Speech.problem.contains("SODA 파일이 아니에요"));assertFalse(Speech.sodaKo)
        ui.runOnUiThread{Speech.problem="";vm.notice=""}
    }
    @Test fun keyIsSavedOnlyOnThisPhone(){
        val vm=ui.activity.model
        ui.runOnUiThread{DeviceKey.clear(app);Ai.choose(app,AiKind.BASE)}
        ui.runOnUiThread{vm.open();vm.edit("안녕하세요");vm.send()}
        ui.waitUntil(10000){vm.session.issue.contains("AI 설정")}
        ui.onNodeWithText("AI 설정").performClick()
        ui.onNodeWithTag("ai-openai").performScrollTo().performClick()
        ui.onNodeWithTag("key-input").performScrollTo().performTextInput("sk-test-not-a-real-key-000000");capture("rd-key")
        ui.onNodeWithTag("key-save").performScrollTo().performClick()
        ui.waitUntil(10000){DeviceKey.load(app).isNotEmpty()}
        assertEquals("sk-test-not-a-real-key-000000",DeviceKey.load(app));ui.runOnIdle{assertEquals(AiKind.OPENAI,Ai.kind)}
        assertFalse(app.getSharedPreferences("ssam_secret",0).all.toString().contains("not-a-real"))
        ui.onNodeWithTag("key-clear").performScrollTo().performClick();ui.waitUntil(10000){Ai.kind==AiKind.BASE}
        assertEquals("",DeviceKey.load(app))
    }
}
