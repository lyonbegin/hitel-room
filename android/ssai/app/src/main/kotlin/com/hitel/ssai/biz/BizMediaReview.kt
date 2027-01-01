package com.hitel.ssai.biz
import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.media.MediaDataSource
import android.media.MediaMetadataRetriever
import android.util.Base64
import com.google.gson.Gson
import com.google.gson.JsonObject
import com.google.gson.JsonParser
import com.hitel.ssai.CallAi
import com.hitel.ssai.PhoneProtocol
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.*
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.RequestBody.Companion.toRequestBody
import java.io.ByteArrayOutputStream
import java.util.concurrent.TimeUnit

internal data class BizMediaReviewData(val sourceId:String="",val sourceHash:String="",val kind:String="photo",val audioExtension:String="m4a",val output:String="",val reviewed:Boolean=false,val apiGenerated:Boolean=false)
internal object BizMediaReview{
    val handlers=setOf("media_review")
    val audioTypes=mapOf("m4a" to "audio/mp4","mp3" to "audio/mpeg","wav" to "audio/wav","ogg" to "audio/ogg","webm" to "audio/webm","flac" to "audio/flac")
    private val client=OkHttpClient.Builder().connectTimeout(15,TimeUnit.SECONDS).readTimeout(100,TimeUnit.SECONDS).callTimeout(120,TimeUnit.SECONDS).followRedirects(false).followSslRedirects(false).build()
    fun verify(t:BizTask,r:BizRecord,c:BizContext,d:BizMediaReviewData){
        require(t.id==r.taskId&&"media_review" in t.allowed_tools)
        require((t.id=="B149"&&d.kind in setOf("photo","video_frames"))||(t.id=="B151"&&d.kind=="audio"))
        require(c.evidence.any{it.caseId==r.id&&it.id==d.sourceId&&it.sha256==d.sourceHash}){"현재 업무의 원본 첨부를 선택하십시오."}
        if(d.kind=="audio")require(d.audioExtension in audioTypes)
    }
    fun sampleTimes(durationMs:Long):List<Long>{
        require(durationMs in 1..900000)
        return listOf(durationMs/6,durationMs/2,durationMs*5/6).distinct()
    }
    private fun jpeg(bitmap:Bitmap):String{
        val max=maxOf(bitmap.width,bitmap.height);require(max>0)
        val scaled=if(max>1024)Bitmap.createScaledBitmap(bitmap,(bitmap.width*1024L/max).toInt().coerceAtLeast(1),(bitmap.height*1024L/max).toInt().coerceAtLeast(1),true)else bitmap
        try{return ByteArrayOutputStream().use{out->require(scaled.compress(Bitmap.CompressFormat.JPEG,85,out));"data:image/jpeg;base64,"+Base64.encodeToString(out.toByteArray(),Base64.NO_WRAP)}}
        finally{if(scaled!==bitmap)scaled.recycle()}
    }
    private fun photo(bytes:ByteArray):String{
        val opts=BitmapFactory.Options().apply{inJustDecodeBounds=true}
        BitmapFactory.decodeByteArray(bytes,0,bytes.size,opts)
        require(opts.outWidth in 1..16000&&opts.outHeight in 1..16000){"지원되는 사진 파일이 아닙니다."}
        var sample=1
        while(maxOf(opts.outWidth,opts.outHeight)/sample>2048)sample*=2
        val img=BitmapFactory.decodeByteArray(bytes,0,bytes.size,BitmapFactory.Options().apply{inSampleSize=sample})?:error("사진 디코딩 실패")
        return try{jpeg(img)}finally{img.recycle()}
    }
    private fun video(bytes:ByteArray):List<Pair<Long,String>>{
        val media=MediaMetadataRetriever()
        val data=object:MediaDataSource(){
            override fun getSize()=bytes.size.toLong()
            override fun readAt(position:Long,buffer:ByteArray,offset:Int,size:Int):Int{
                if(position<0||position>=bytes.size)return -1
                val n=minOf(size,bytes.size-position.toInt());System.arraycopy(bytes,position.toInt(),buffer,offset,n);return n
            }
            override fun close(){}
        }
        try{
            media.setDataSource(data)
            val duration=media.extractMetadata(MediaMetadataRetriever.METADATA_KEY_DURATION)?.toLongOrNull()?:error("영상 길이 확인 실패")
            val width=media.extractMetadata(MediaMetadataRetriever.METADATA_KEY_VIDEO_WIDTH)?.toLongOrNull()?:0L
            val height=media.extractMetadata(MediaMetadataRetriever.METADATA_KEY_VIDEO_HEIGHT)?.toLongOrNull()?:0L
            require(width in 1..4096&&height in 1..4096&&width*height<=9000000){"영상 해상도 제한 초과"}
            return sampleTimes(duration).map{ms->
                val bitmap=media.getFrameAtTime(ms*1000,MediaMetadataRetriever.OPTION_CLOSEST)?:error("영상 프레임 읽기 실패")
                ms to try{jpeg(bitmap)}finally{bitmap.recycle()}
            }
        }finally{media.release();data.close()}
    }
    private fun body(req:Request):JsonObject=client.newCall(req).execute().use{r->
        if(!r.isSuccessful)error("미디어 API 요청 실패 (HTTP ${r.code})")
        val src=r.body?.source()?:error("응답 없음");require(!src.request(1024*1024L+1))
        JsonParser.parseString(src.readUtf8()).asJsonObject
    }
    suspend fun analyze(context:Context,model:String,d:BizMediaReviewData,bytes:ByteArray):String=withContext(Dispatchers.IO){
        require(bytes.size in 1..8*1024*1024&&model.matches(Regex("[A-Za-z0-9._-]{1,80}")))
        val key=CallAi.key(context.applicationContext);require(key.isNotBlank()&&key!="ssai-compile-only-placeholder"&&key.none{it.isWhitespace()}){"AI 연결 설정이 없습니다."}
        val text=if(d.kind=="audio"){
            val type=audioTypes[d.audioExtension]?:error("음성 형식 확인 필요")
            val form=MultipartBody.Builder().setType(MultipartBody.FORM).addFormDataPart("model","gpt-transcribe")
                .addFormDataPart("file","meeting."+d.audioExtension,bytes.toRequestBody(type.toMediaType())).build()
            body(Request.Builder().url("https://api.openai.com/v1/audio/transcriptions").header("Authorization","Bearer "+key).post(form).build()).get("text")?.asString.orEmpty()
        }else{
            val frames=when(d.kind){"photo"->listOf(0L to photo(bytes));"video_frames"->video(bytes);else->error("미지원 형식")}
            val content=mutableListOf<Map<String,Any>>()
            content.add(mapOf("type" to "input_text","text" to "현장 안전 검토 보조 초안. 실제로 보이는 객관적 특징과 담당자에게 확인할 후보만 구분해 한국어로 기록하세요. 인물 식별, 건강정보 추론, 법정 적합성·안전 보증·위험 판정은 금지합니다. 보이지 않는 부분은 미확인으로 표시하세요. 영상인 경우 전체 영상이 아닌 표본 프레임에 한정하고, 표시한 시간은 요청한 추출 시각입니다."))
            frames.forEach{(ms,data)->
                content.add(mapOf("type" to "input_text","text" to "요청한 표본 시각(ms): "+ms))
                content.add(mapOf("type" to "input_image","image_url" to data,"detail" to "auto"))
            }
            val payload=Gson().toJson(mapOf("model" to model,"store" to false,"max_output_tokens" to 2200,"input" to listOf(mapOf("role" to "user","content" to content))))
            val root=body(Request.Builder().url(PhoneProtocol.endpoint).header("Authorization","Bearer "+key).post(payload.toRequestBody("application/json".toMediaType())).build())
            require(root.get("status")?.asString=="completed"){"응답 미완료"}
            root.getAsJsonArray("output").filter{it.isJsonObject&&it.asJsonObject.get("type")?.asString=="message"}.flatMap{it.asJsonObject.getAsJsonArray("content").toList()}
                .filter{it.asJsonObject.get("type")?.asString=="output_text"}.joinToString("\n"){it.asJsonObject.get("text").asString}
        }
        require(text.isNotBlank()&&text.length<=24000){"분석 결과가 비어 있거나 길이 제한을 초과했습니다."};text
    }
    fun invoke(t:BizTask,r:BizRecord,a:JsonObject,c:BizContext):Triple<String,String,Any?>{
        val d=r.mediaReviewData?:return Triple("needs_input","원본을 선택하고 분석을 실행하십시오.",null)
        if(t.id!=r.taskId||a.get("case_ref")?.asString!=r.id||a.getAsJsonArray("media_refs").map{it.asString}!=listOf(d.sourceId)||a.get("media_kind")?.asString!=d.kind)
            return Triple("blocked","현재 업무의 선택한 원본만 허용합니다.",null)
        return runCatching{verify(t,r,c,d);Triple<String,String,Any?>("needs_review","원본 기반 미디어 분석·전사 및 검토 상태입니다. 현장 전체 위험성·교육 이수를 확인하지 않습니다.",
            mapOf("media_kind" to d.kind,"output_available" to d.output.isNotBlank(),"api_draft_received" to d.apiGenerated,"user_reviewed" to (d.reviewed&&d.output.isNotBlank()),"complete_site_assessed" to false,"attendance_verified" to false))}
            .getOrElse{Triple("needs_input",it.message?:"원본 확인 필요",null)}
    }
}
