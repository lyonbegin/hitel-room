package com.hitel.ssai.biz

import com.google.gson.Gson
import com.google.gson.JsonParser
import okhttp3.HttpUrl.Companion.toHttpUrl
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.RequestBody.Companion.toRequestBody
import okhttp3.OkHttpClient
import okhttp3.Request
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.util.concurrent.TimeUnit

internal data class BizNtsResult(val maskedNumber:String,val status:String,val taxType:String,val closedOn:String,val queriedAt:Long=System.currentTimeMillis())
internal object BizNtsStatus {
    const val endpoint="https://api.odcloud.kr/api/nts-businessman/v1/status"
    fun normalize(input:String):String=input.replace("-","").trim().also{require(it.matches(Regex("[0-9]{10}")))}
    fun request(number:String,key:String):Request {
        val n=normalize(number)
        require(key.length in 1..512&&key.all{it.code in 33..126})
        val url=endpoint.toHttpUrl().newBuilder().addQueryParameter("serviceKey",key).addQueryParameter("returnType","JSON").build()
        return Request.Builder().url(url).post(Gson().toJson(mapOf("b_no" to listOf(n))).toRequestBody("application/json".toMediaType())).header("Accept","application/json").build()
    }
    fun parse(raw:String,number:String):BizNtsResult{
        val n=normalize(number);val root=JsonParser.parseString(raw).asJsonObject
        require(root.get("status_code")?.asString=="OK"&&root.get("request_cnt")?.asInt==1)
        val rows=root.getAsJsonArray("data");require(rows.size()==1)
        val row=rows[0].asJsonObject
        fun field(k:String):String=row.get(k)?.let{require(it.isJsonPrimitive&&it.asJsonPrimitive.isString);it.asString}.orEmpty()
        require(field("b_no")==n)
        val code=field("b_stt_cd");val tax=field("tax_type")
        val status=when(code){
            "01"->"계속사업자";"02"->"휴업자";"03"->"폐업자"
            ""->{require(root.get("match_cnt")?.asInt==0&&tax=="국세청에 등록되지 않은 사업자등록번호입니다");"국세청 조회 결과 미등록 또는 삭제"}
            else->error("알 수 없는 상태 코드")
        }
        if(code.isNotEmpty())require(root.get("match_cnt")?.asInt==1)
        val end=field("end_dt")
        if(end.isNotBlank())java.time.LocalDate.parse(end,java.time.format.DateTimeFormatter.BASIC_ISO_DATE)
        return BizNtsResult("******"+n.takeLast(4),status,tax.take(200),end)
    }
    suspend fun get(number:String,key:String):BizNtsResult=withContext(Dispatchers.IO){
        val http=OkHttpClient.Builder().connectTimeout(10,TimeUnit.SECONDS).readTimeout(20,TimeUnit.SECONDS).callTimeout(30,TimeUnit.SECONDS)
            .followRedirects(false).followSslRedirects(false).retryOnConnectionFailure(false).build()
        http.newCall(request(number,key)).execute().use{r->
            if(!r.isSuccessful)error("국세청 조회 실패 (HTTP "+r.code+")")
            val s=r.body?.source()?:error("응답 없음")
            if(s.request(1024L*1024+1))error("응답 크기 초과")
            parse(s.readUtf8(),number)
        }
    }
}
