package com.hitel.ssai.biz

import com.google.gson.Gson
import com.google.gson.JsonObject
import com.google.gson.JsonParser
import okhttp3.HttpUrl.Companion.toHttpUrl
import okhttp3.OkHttpClient
import okhttp3.Request
import java.time.YearMonth
import java.time.ZoneId
import java.util.concurrent.TimeUnit
import java.util.Base64
import javax.crypto.Mac
import javax.crypto.spec.SecretKeySpec
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

internal data class BizNaverStat(val campaign:String,val month:String,val since:String,val until:String,
    val amounts:Map<String,String?>,val retrievedAt:Long=System.currentTimeMillis())
internal object BizNaverStats {
    val fields=listOf("impCnt","clkCnt","salesAmt","ccnt","convAmt")
    fun month(value:String):YearMonth{
        require(value.matches(Regex("[0-9]{4}-(0[1-9]|1[0-2])")))
        val m=YearMonth.parse(value)
        val current=YearMonth.now(ZoneId.of("Asia/Seoul"))
        require(m<current&&m>=current.minusMonths(12)){"완료된 최근 12개월 중 한 달만 조회할 수 있습니다."}
        return m
    }
    fun sig(now:Long,secret:String):String{
        val mac=Mac.getInstance("HmacSHA256").apply{init(SecretKeySpec(secret.toByteArray(),"HmacSHA256"))}
        return Base64.getEncoder().encodeToString(mac.doFinal("$now.GET./stats".toByteArray()))
    }
    fun request(account:String,license:String,secret:String,campaign:String,period:String,now:Long=System.currentTimeMillis()):Request{
        require(account.matches(Regex("[0-9]{1,20}"))&&BizNaverAdOps.validId(campaign)&&campaign.startsWith("cmp-"))
        require(listOf(license,secret).all{it.length in 1..512&&it.all{c->c.code in 33..126}})
        val m=month(period)
        val dateRange=Gson().toJson(mapOf("since" to m.atDay(1).toString(),"until" to m.atEndOfMonth().toString()))
        val url=(BizNaverSearchAds.endpoint+"/stats").toHttpUrl().newBuilder()
            .addQueryParameter("id",campaign).addQueryParameter("fields",Gson().toJson(fields))
            .addQueryParameter("timeRange",dateRange).build()
        return Request.Builder().url(url).get().header("X-Customer",account).header("X-API-KEY",license)
            .header("X-Timestamp",now.toString()).header("X-Signature",sig(now,secret)).header("Accept","application/json").build()
    }
    fun parse(raw:String,campaign:String,period:String):BizNaverStat{
        val m=month(period);val since=m.atDay(1).toString();val until=m.atEndOfMonth().toString()
        val root=JsonParser.parseString(raw)
        require(root.isJsonObject)
        val r=root.asJsonObject
        // Single-id response has a period. Reject partial, multirow or error payloads.
        val row=if(r.has("data")){
            val data=r.getAsJsonArray("data");require(data.size()==1)
            data[0].asJsonObject
        }else r
        row.get("id")?.let{require(it.isJsonPrimitive&&it.asString==campaign)}
        require(row.get("dateStart")?.asString==since&&row.get("dateEnd")?.asString==until){"응답 기간을 확인하지 못했습니다."}
        val numbers=fields.associateWith{k->
            val x=row.get(k)
            if(x==null||x.isJsonNull)null else{
                require(x.isJsonPrimitive&&x.asJsonPrimitive.isNumber)
                val d=x.asBigDecimal
                require(d.signum()>=0&&d.precision()<=18&&d.scale() in -12..8)
                d.stripTrailingZeros().toPlainString()
            }
        }
        require(numbers.values.any{it!=null}){"지표가 없습니다."}
        return BizNaverStat(campaign,period,since,until,numbers)
    }
    fun importable(s:BizNaverStat):Boolean{
        val required=fields.take(4)
        return required.all{s.amounts[it]?.matches(Regex("[0-9]{1,12}"))==true}&&
            (s.amounts["convAmt"]==null||s.amounts["convAmt"]?.matches(Regex("[0-9]{1,12}"))==true)&&
            s.amounts.getValue("clkCnt")!!.toLong()<=s.amounts.getValue("impCnt")!!.toLong()
    }
    fun applyTo(s:BizNaverStat,d:BizAdData):BizAdData{
        require(importable(s))
        return d.copy(channel="네이버 검색광고",period=s.month,impressions=s.amounts.getValue("impCnt")!!,
            clicks=s.amounts.getValue("clkCnt")!!,spend=s.amounts.getValue("salesAmt")!!,
            conversions=s.amounts.getValue("ccnt")!!,revenue=s.amounts["convAmt"].orEmpty(),
            source="네이버 검색광고 API /stats · 캠페인 "+s.campaign+" · "+s.since+"~"+s.until+" · 조회 "+java.time.Instant.ofEpochMilli(s.retrievedAt).atZone(ZoneId.of("Asia/Seoul")).toLocalDateTime())
    }
    suspend fun get(account:String,license:String,secret:String,campaign:String,period:String):BizNaverStat=withContext(Dispatchers.IO){
        // Only a campaign returned from this account is accepted.
        require(BizNaverSearchAds.list(account,license,secret).any{it.id==campaign}){"현재 계정의 캠페인을 확인하지 못했습니다."}
        val http=OkHttpClient.Builder().connectTimeout(10,TimeUnit.SECONDS).readTimeout(20,TimeUnit.SECONDS).callTimeout(30,TimeUnit.SECONDS)
            .followRedirects(false).followSslRedirects(false).retryOnConnectionFailure(false).build()
        http.newCall(request(account,license,secret,campaign,period)).execute().use{r->
            if(!r.isSuccessful)error("네이버 통계 조회 실패 (HTTP "+r.code+")")
            val source=r.body?.source()?:error("응답 없음")
            if(source.request(2L*1024*1024+1))error("응답 크기 초과")
            parse(source.readUtf8(),campaign,period)
        }
    }
}
