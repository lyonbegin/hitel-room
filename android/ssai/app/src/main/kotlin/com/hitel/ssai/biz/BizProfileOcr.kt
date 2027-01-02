package com.hitel.ssai.biz

import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Color
import android.graphics.pdf.PdfRenderer
import android.content.Context
import android.net.Uri
import android.os.ParcelFileDescriptor
import android.system.Os
import android.system.OsConstants
import android.media.ExifInterface
import com.google.mlkit.vision.common.InputImage
import com.google.mlkit.vision.text.TextRecognition
import com.google.mlkit.vision.text.korean.KoreanTextRecognizerOptions
import java.io.ByteArrayInputStream
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlin.coroutines.resume
import kotlin.coroutines.resumeWithException
import kotlin.coroutines.suspendCoroutine

/** On-device Korean OCR; model downloaded by Google Play services; no app-side upload. */
internal object BizProfileOcr {
    private const val maxSide=2400
    private fun rotation(bytes:ByteArray):Int=runCatching{
        when(ExifInterface(ByteArrayInputStream(bytes)).getAttributeInt(ExifInterface.TAG_ORIENTATION,ExifInterface.ORIENTATION_NORMAL)){
            ExifInterface.ORIENTATION_ROTATE_90->90
            ExifInterface.ORIENTATION_ROTATE_180->180
            ExifInterface.ORIENTATION_ROTATE_270->270
            else->0
        }
    }.getOrDefault(0)
    private fun decode(bytes:ByteArray):Bitmap{
        require(bytes.size in 1..8*1024*1024)
        val bounds=BitmapFactory.Options().apply{inJustDecodeBounds=true}
        BitmapFactory.decodeByteArray(bytes,0,bytes.size,bounds)
        require(bounds.outWidth in 1..20000&&bounds.outHeight in 1..20000){"이미지 형식 또는 크기를 확인하십시오."}
        var sample=1
        while(maxOf(bounds.outWidth,bounds.outHeight)/sample>maxSide)sample*=2
        val options=BitmapFactory.Options().apply{inSampleSize=sample;inPreferredConfig=Bitmap.Config.ARGB_8888}
        return BitmapFactory.decodeByteArray(bytes,0,bytes.size,options)?:error("이미지를 읽을 수 없습니다.")
    }
    suspend fun recognize(bytes:ByteArray):String{
        val bitmap=decode(bytes)
        return try{recognizeBitmap(bitmap,rotation(bytes))}finally{bitmap.recycle()}
    }
    /** Read the same seekable descriptor used for rendering; no plaintext temp copy. */
    suspend fun recognizePdf(context:Context,uri:Uri):Pair<ByteArray,String>{
        val fd=context.contentResolver.openFileDescriptor(uri,"r")?:error("PDF 열기 실패")
        var owned=false
        try{
            val bytes=ParcelFileDescriptor.AutoCloseInputStream(ParcelFileDescriptor.dup(fd.fileDescriptor)).use(BizSpreadsheet::read)
            require(bytes.size>=5&&String(bytes.copyOfRange(0,5),Charsets.US_ASCII)=="%PDF-")
            Os.lseek(fd.fileDescriptor,0,OsConstants.SEEK_SET)
            val renderer=PdfRenderer(fd);owned=true
            return renderer.use{pdf->
                require(pdf.pageCount in 1..5){"스캔 PDF는 최대 5쪽입니다."}
                val out=StringBuilder()
                for(index in 0 until pdf.pageCount){
                    currentCoroutineContext().ensureActive()
                    val bitmap=pdf.openPage(index).use{page->
                        require(page.width>0&&page.height>0)
                        val scale=maxSide.toDouble()/maxOf(page.width,page.height)
                        Bitmap.createBitmap((page.width*scale).toInt().coerceAtLeast(1),(page.height*scale).toInt().coerceAtLeast(1),Bitmap.Config.ARGB_8888).also{b->
                            try{b.eraseColor(Color.WHITE);page.render(b,null,null,PdfRenderer.Page.RENDER_MODE_FOR_DISPLAY)}catch(e:Exception){b.recycle();throw e}
                        }
                    }
                    val text=try{recognizeBitmap(bitmap,0)}finally{bitmap.recycle()}
                    require(out.length+text.length+1<=250000)
                    out.appendLine(text)
                }
                bytes to out.toString()
            }
        }finally{if(!owned)fd.close()}
    }
    private suspend fun recognizeBitmap(bitmap:Bitmap,rotation:Int):String{
            val recognizer=TextRecognition.getClient(KoreanTextRecognizerOptions.Builder().build())
            try{
                val image=InputImage.fromBitmap(bitmap,rotation)
                // Wait for the task even if the UI is closed; bitmap is not freed while OCR is using it.
                return suspendCoroutine { continuation->
                    recognizer.process(image).addOnCompleteListener { task->
                        if(task.isSuccessful){
                            val text=task.result.text
                            if(text.length<=250000)continuation.resume(text)
                            else continuation.resumeWithException(IllegalArgumentException("인식 글자 수 초과"))
                        }else continuation.resumeWithException(task.exception?:IllegalStateException("OCR 모델 또는 인식 실패"))
                    }
                }
            }finally{recognizer.close()}
    }
}
