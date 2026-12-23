package com.hitel.ssam

import android.graphics.*
import android.graphics.pdf.PdfDocument
import android.net.Uri
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.test.platform.app.InstrumentationRegistry
import org.junit.*
import org.junit.Assert.*
import java.io.File

/** 실제 Gemma 파일이 있을 때만 돈다: 앱 안의 엔진이 사진을 보고 문제 하나와 설명 한 쪽을 새로 쓰는지 본다 */
class RealGemmaTest {
    private val app get()=InstrumentationRegistry.getInstrumentation().targetContext
    @get:Rule val ui=createAndroidComposeRule<MainActivity>()
    @Test fun writesWithTheRealModel(){
        // 시험을 부른 쪽이 모델을 넣어 두었다고 알려 줄 때만 한다
        Assume.assumeTrue("no model",InstrumentationRegistry.getArguments().getString("gemma")=="yes")
        val offer=Gemma.offers[0]
        val pipe=InstrumentationRegistry.getInstrumentation().uiAutomation.executeShellCommand("cat /data/local/tmp/"+offer.file)
        android.os.ParcelFileDescriptor.AutoCloseInputStream(pipe).use{i->Gemma.file(app,offer).outputStream().use{i.copyTo(it,1 shl 20)}}
        assertEquals(offer.bytes,Gemma.file(app,offer).length())
        val vm=ui.activity.model
        ui.runOnUiThread{Remake.init(app);Gemma.check(app)};assertEquals(offer,Gemma.now())
        val f=File(app.cacheDir,"real.pdf");val doc=PdfDocument();val paint=Paint(Paint.ANTI_ALIAS_FLAG).apply{textSize=14f;color=Color.BLACK}
        listOf(listOf("1. 이차방정식 x² + 6x = 16을 만족하는","양수 x의 값을 구하시오."),listOf("광합성","식물은 잎의 엽록체에서 빛에너지로 양분을 만든다.","뿌리에서 올라온 물과 공기 중의 이산화 탄소가 쓰인다.","만들어진 산소는 밖으로 나간다.")).forEachIndexed{n,r->val p=doc.startPage(PdfDocument.PageInfo.Builder(420,594,n+1).create());r.forEachIndexed{i,t->p.canvas.drawText(t,36f,80f+i*36,paint)};doc.finishPage(p)}
        f.outputStream().use(doc::writeTo);doc.close()
        var row:MyBook?=null
        ui.runOnUiThread{vm.reader.import(Uri.fromFile(f)){row=it}};ui.waitUntil(20000){row!=null}
        ui.runOnUiThread{vm.openBook(BookCard(row!!.id,1));Remake.add(app,row!!,0..1);vm.reader.showMade()}
        ui.waitUntil(1500000){Remake.queue.none{it.state!="fail"}||Remake.paused}
        val made=Remake.made[row!!.id].orEmpty();val out=ui.activity.getExternalFilesDir(null)
        File(out,"real.txt").writeText("gpu=${GemmaEngine.gpu} problem=${Remake.problem} queue=${Remake.queue}\n"+made.joinToString("\n\n"){m->"[${m.page} ${m.at}] ${m.kind} ${m.topic} / ${m.principle} / ${m.answer} ${m.proof} ${m.source} ${m.seconds}s doubt=${m.doubt}\n"+m.parts.joinToString("\n"){"# "+it.title+"\n"+it.text+(it.fig?.let{"\n<$it>"}?:"")}})
        Thread.sleep(1500);InstrumentationRegistry.getInstrumentation().uiAutomation.takeScreenshot().let{b->File(out,"real.png").outputStream().use{b.compress(Bitmap.CompressFormat.PNG,100,it)}}
        assertEquals(2,made.size);assertEquals("ok",made[0].proof)
    }
}
