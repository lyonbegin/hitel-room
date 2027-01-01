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
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.util.concurrent.TimeUnit

internal data class BizNtsValidationResult(val matched:Boolean,val maskedNumber:String,val queriedAt:Long=System.currentTimeMillis())
internal object BizNtsValidation {
    const val endpoint="https://api.odcloud.kr/api/nts-businessman/v1/validate"
    fun params(number:String,date:String,representative:String):Map<String,String>{
        val n=BizNtsStatus.normalize(number)
        require(date.matches(Regex("[0-9]{8}")))
        val d=LocalDate.parse(date,DateTimeFormatter.BASIC_ISO_DATE);require(d.year in 1900..2200)
        require(representative.isNotBlank()&&representative.length<=100&&representative.none{it.isISOControl()})
        return mapOf("b_no" to n,"start_dt" to date,"p_nm" to representative.trim())
    }
    fun request(input:Map<String,String>,key:String):Request{
        require(input.keys==setOf("b_no","start_dt","p_nm")&&params(input.getValue("b_no"),input.getValue("start_dt"),input.getValue("p_nm"))==input)
        require(key.length in 1..512&&key.all{it.code in 33..126})
        val url=endpoint.toHttpUrl().newBuilder().addQueryParameter("serviceKey",key).addQueryParameter("returnType","JSON").build()
        return Request.Builder().url(url).post(Gson().toJson(mapOf("businesses" to listOf(input))).toRequestBody("application/json".toMediaType())).header("Accept","application/json").build()
    }
    fun parse(raw:String,input:Map<String,String>):BizNtsValidationResult{
        val root=JsonParser.parseString(raw).asJsonObject
        require(root.get("status_code")?.asString=="OK"&&root.get("request_cnt")?.asInt==1)
        val rows=root.getAsJsonArray("data");require(rows.size()==1)
        val row=rows[0].asJsonObject
        require(row.get("b_no")?.asString==input.getValue("b_no"))
        val echo=row.getAsJsonObject("request_param")
        require(input.all{(k,v)->echo.get(k)?.asString==v})
        val valid=row.get("valid")?.asString
        val matched=when(valid){"01"->true;"02"->false;else->error("검증 상태 불명")}
        require(root.get("valid_cnt")?.asInt==if(matched)1 else 0)
        return BizNtsValidationResult(matched,"******"+input.getValue("b_no").takeLast(4))
    }
    suspend fun get(input:Map<String,String>,key:String):BizNtsValidationResult=withContext(Dispatchers.IO){
        val http=OkHttpClient.Builder().connectTimeout(10,TimeUnit.SECONDS).readTimeout(20,TimeUnit.SECONDS).callTimeout(30,TimeUnit.SECONDS)
            .followRedirects(false).followSslRedirects(false).retryOnConnectionFailure(false).build()
        http.newCall(request(input,key)).execute().use{r->
            if(!r.isSuccessful)error("국세청 진위확인 실패 (HTTP "+r.code+")")
            val s=r.body?.source()?:error("응답 없음")
            if(s.request(1024L*1024+1))error("응답 크기 초과")
            parse(s.readUtf8(),input)
        }
    }
}
