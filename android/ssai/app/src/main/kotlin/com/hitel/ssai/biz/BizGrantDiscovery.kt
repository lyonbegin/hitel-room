package com.hitel.ssai.biz

import com.google.gson.JsonParser
import okhttp3.HttpUrl.Companion.toHttpUrl
import okhttp3.OkHttpClient
import okhttp3.Request
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.util.concurrent.TimeUnit
import java.util.UUID

internal data class BizGrantNotice(val id:String,val title:String,val organization:String,val category:String,val target:String,
    val period:String,val start:LocalDate?,val end:LocalDate?,val tags:Set<String>,val summary:String){
    val url get()="https://www.bizinfo.go.kr/web/lay1/bbs/S1T122C128/AS/74/view.do?pblancId="+id
}
internal object BizGrantDiscovery{
    const val guide="https://www.bizinfo.go.kr/apiDetail.do?id=bizinfoApi"
    val regions=listOf("서울","부산","대구","인천","전남광주","대전","울산","세종","경기","강원","충북","충남","전북","경북","경남","제주")
    val audiences=listOf("소상공인","중소기업","창업기업","예비창업자","기타")
    private val client=OkHttpClient.Builder().connectTimeout(10,TimeUnit.SECONDS).readTimeout(15,TimeUnit.SECONDS)
        .callTimeout(20,TimeUnit.SECONDS).followRedirects(false).followSslRedirects(false).retryOnConnectionFailure(false).build()
    fun parse(body:String):List<BizGrantNotice>{
        require(body.length<=2_000_000)
        val root=JsonParser.parseString(body).asJsonObject
        val items=root.getAsJsonObject("jsonArray")?.getAsJsonArray("item")?:error("공식 응답 형식을 확인할 수 없습니다.")
        require(items.size()<=100)
        return items.mapNotNull{element->
            if(!element.isJsonObject)return@mapNotNull null
            val o=element.asJsonObject
            fun text(vararg keys:String):String=keys.firstNotNullOfOrNull{k->o.get(k)?.takeIf{it.isJsonPrimitive&&it.asJsonPrimitive.isString}?.asString?.trim()?.takeIf{it.isNotEmpty()}}.orEmpty()
            val id=text("pblancId","seq")
            val title=text("pblancNm","title").take(120)
            if(!id.matches(Regex("PBLN_[0-9]{8,30}"))||title.isBlank())return@mapNotNull null
            val period=text("reqstBeginEndDe","reqstDt").take(120)
            val match=Regex("([0-9]{8})\\s*~\\s*([0-9]{8})").matchEntire(period)
            fun day(i:Int)=match?.groupValues?.get(i)?.let{runCatching{LocalDate.parse(it,DateTimeFormatter.BASIC_ISO_DATE)}.getOrNull()}
            val start=day(1);val end=day(2)?.takeIf{start!=null&&!it.isBefore(start)}
            BizGrantNotice(id,title,text("jrsdInsttNm","author").take(120),text("pldirSportRealmLclasCodeNm","lcategory").take(80),text("trgetNm").take(160),
                period,start,end,text("hashTags").split(',').map{it.trim()}.filter{it.isNotBlank()}.take(50).toSet(),text("bsnsSumryCn","description").replace(Regex("<[^>]*>")," ").replace(Regex("\\s+")," ").take(1000))
        }.distinctBy{it.id}
    }
    fun hints(n:BizGrantNotice,region:String,audience:String,today:LocalDate):List<String>{
        val tags=n.tags.intersect(regions.toSet())
        return listOf(
            when{n.end==null->"기간 원문 확인";n.end.isBefore(today)->"표시 기간 경과";n.start?.isAfter(today)==true->"표시 접수 시작 전";else->"표시 신청기간 중"},
            when{region.isBlank()->"지역 미선택";tags.isEmpty()->"지역 태그 없음";region in tags->"선택 지역 태그 일치";else->"지역 태그 불일치(원문 확인)"},
            when{audience.isBlank()->"사업자 대상 미선택";n.target.contains(audience)->"대상 문구 일치";else->"대상 문구 추가 확인"}
        )
    }
    fun draft(n:BizGrantNotice)=BizGrantProject(id=UUID.nameUUIDFromBytes(("bizinfo:"+n.id).toByteArray(Charsets.UTF_8)).toString(),
        title=n.title,provider="기업마당",noticeUrl=n.url,closingDate=n.end?.toString().orEmpty())
    fun fetch(key:String):List<BizGrantNotice>{
        require(key.length in 8..200&&key.none{it.isWhitespace()})
        val url="https://www.bizinfo.go.kr/uss/rss/bizinfoApi.do".toHttpUrl().newBuilder().addQueryParameter("crtfcKey",key)
            .addQueryParameter("dataType","json").addQueryParameter("searchCnt","100").build()
        // Only the explicit API key goes to the official API. No business profile, cookie, or application content.
        return client.newCall(Request.Builder().url(url).header("Accept","application/json").build()).execute().use{r->
            require(r.isSuccessful){"공식 API 응답 확인 필요"}
            val src=r.body?.source()?:error("응답 없음");require(!src.request(2_000_001L));parse(src.readUtf8())
        }
    }
}
