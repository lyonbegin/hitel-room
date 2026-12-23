package com.hitel.ssam

// 글자 정보가 없는 스캔 쪽을 기기 안에서 읽는다. 쪽 그림은 밖으로 나가지 않는다
import android.graphics.Bitmap
import android.graphics.pdf.PdfRenderer
import android.os.ParcelFileDescriptor
import com.google.mlkit.vision.common.InputImage
import com.google.mlkit.vision.text.TextRecognition
import com.google.mlkit.vision.text.korean.KoreanTextRecognizerOptions
import kotlinx.coroutines.*
import java.io.File
import kotlin.coroutines.*

object Ocr {
    private val reader by lazy{TextRecognition.getClient(KoreanTextRecognizerOptions.Builder().build())}
    suspend fun read(file:File,page:Int):List<Phrase>{
        val image=withContext(Dispatchers.IO){
            ParcelFileDescriptor.open(file,ParcelFileDescriptor.MODE_READ_ONLY).use{fd->PdfRenderer(fd).use{r->r.openPage(page).use{p->
                val w=1700;val h=(w*p.height/p.width.toFloat()).toInt().coerceIn(1,4200)
                Bitmap.createBitmap(w,h,Bitmap.Config.ARGB_8888).also{it.eraseColor(android.graphics.Color.WHITE);p.render(it,null,null,PdfRenderer.Page.RENDER_MODE_FOR_DISPLAY)}
            }}}
        }
        try{
            val found=suspendCoroutine{c->reader.process(InputImage.fromBitmap(image,0)).addOnSuccessListener{c.resume(it)}.addOnFailureListener{c.resumeWithException(it)}}
            val w=image.width.toFloat();val h=image.height.toFloat()
            val rows=mutableListOf<List<PdfGlyph>>()
            for(b in found.textBlocks){
                for(l in b.lines)rows.add(l.elements.flatMap{e->
                    val q=e.boundingBox
                    if(q==null)emptyList() else listOf(PdfGlyph(e.text,q.left/w,q.top/h,q.right/w,q.bottom/h),PdfGlyph(" ",0f,0f,0f,0f))
                })
                rows.add(listOf(PdfGlyph("\n",0f,0f,0f,0f)))
            }
            return phrases(rows)
        }finally{image.recycle()}
    }
}
