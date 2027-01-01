package com.hitel.ssai.biz

import com.google.gson.JsonParser
import okhttp3.OkHttpClient
import okhttp3.Request
import java.util.concurrent.TimeUnit
import java.util.Base64
import javax.crypto.Mac
import javax.crypto.spec.SecretKeySpec
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/** Read-only, fixed-host adapter. Credentials remain in this screen's volatile state. */
internal data class BizNaverCampaign(val id:String,val name:String,val status:String,val type:String)
internal object BizNaverSearchAds {
    const val path="/ncc/campaigns"
    const val endpoint="https://api.searchad.naver.com"
    fun signature(timestamp:Long,secret:String):String{
        val mac=Mac.getInstance("HmacSHA256")
        mac.init(SecretKeySpec(secret.toByteArray(Charsets.UTF_8),"HmacSHA256"))
        return Base64.getEncoder().encodeToString(mac.doFinal("$timestamp.GET.$path".toByteArray(Charsets.UTF_8)))
    }
    fun request(customer:String,license:String,secret:String,now:Long=System.currentTimeMillis()):Request {
        require(customer.matches(Regex("[0-9]{1,20}"))){"광고 계정 번호를 확인해 주세요."}
        require(license.length in 1..512&&license.all{it.code in 33..126}&&secret.length in 1..512&&secret.all{it.code in 33..126}){"API 인증값을 확인해 주세요."}
        return Request.Builder().url(endpoint+path).get()
            .header("X-Timestamp",now.toString()).header("X-Customer",customer)
            .header("X-API-KEY",license).header("X-Signature",signature(now,secret))
            .header("Accept","application/json").build()
    }
    fun parse(raw:String):List<BizNaverCampaign>{
        val array=JsonParser.parseString(raw).asJsonArray
        require(array.size()<=10000)
        return array.map{e->
            val obj=e.asJsonObject
            fun string(k:String)=obj.get(k)?.takeIf{it.isJsonPrimitive}?.asString.orEmpty().take(300)
            val id=string("nccCampaignId");require(id.isNotBlank())
            BizNaverCampaign(id,string("name"),string("status"),string("campaignTp"))
        }
    }
    suspend fun list(customer:String,license:String,secret:String):List<BizNaverCampaign> = withContext(Dispatchers.IO){
        val client=OkHttpClient.Builder().connectTimeout(10,TimeUnit.SECONDS).readTimeout(15,TimeUnit.SECONDS).callTimeout(20,TimeUnit.SECONDS)
            .followRedirects(false).followSslRedirects(false).retryOnConnectionFailure(false).build()
        client.newCall(request(customer,license,secret)).execute().use{r->
            if(!r.isSuccessful)error("네이버 검색광고 조회 실패 (HTTP ${r.code})")
            val source=r.body?.source()?:error("응답 누락")
            // Bound accepted decoded response; never display raw errors or credentials.
            if(source.request(2L*1024*1024+1))error("조회 결과가 허용 크기를 넘었습니다.")
            parse(source.readUtf8())
        }
    }
}
