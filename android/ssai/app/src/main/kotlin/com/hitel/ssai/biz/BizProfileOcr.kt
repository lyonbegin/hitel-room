package com.hitel.ssai.biz

import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.media.ExifInterface
import com.google.mlkit.vision.common.InputImage
import com.google.mlkit.vision.text.TextRecognition
import com.google.mlkit.vision.text.korean.KoreanTextRecognizerOptions
import java.io.ByteArrayInputStream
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
        try{
            val recognizer=TextRecognition.getClient(KoreanTextRecognizerOptions.Builder().build())
            try{
                val image=InputImage.fromBitmap(bitmap,rotation(bytes))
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
        }finally{bitmap.recycle()}
    }
}
