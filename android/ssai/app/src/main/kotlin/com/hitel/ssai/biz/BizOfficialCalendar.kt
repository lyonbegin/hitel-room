package com.hitel.ssai.biz

import okhttp3.OkHttpClient
import okhttp3.Request
import java.time.LocalDate
import java.time.YearMonth
import java.util.UUID
import java.util.concurrent.TimeUnit

/** Public calendar only. No login, cookies, business data, or government submission. */
internal object BizOfficialCalendar {
    private val tr=Regex("<tr\\b[^>]*>(.*?)</tr>",setOf(RegexOption.IGNORE_CASE,RegexOption.DOT_MATCHES_ALL))
    private val td=Regex("<td\\b[^>]*>(.*?)</td>",setOf(RegexOption.IGNORE_CASE,RegexOption.DOT_MATCHES_ALL))
    private val table=Regex("<table\\b[^>]*>(.*?)</table>",setOf(RegexOption.IGNORE_CASE,RegexOption.DOT_MATCHES_ALL))
    private fun plain(s:String)=s.replace(Regex("<[^>]+>")," ").replace("&nbsp;"," ").replace("&amp;","&").replace("&#160;"," ").replace(Regex("\\s+")," ").trim()
    fun url(month:YearMonth)="https://nts.go.kr/nts/ad/taxSchdul/selectList.do?mi=135747&taxMonth="+month.monthValue.toString().padStart(2,'0')+"&taxYear="+month.year
    fun isOfficial(url:String)=runCatching{
        val u=java.net.URI(url)
        u.scheme=="https"&&u.host=="nts.go.kr"&&u.path=="/nts/ad/taxSchdul/selectList.do"&&u.userInfo==null&&u.port in listOf(-1,443)&&
            u.query?.matches(Regex("mi=135747&taxMonth=(0[1-9]|1[0-2])&taxYear=20[0-9]{2}"))==true
    }.getOrDefault(false)
    fun parse(html:String,month:YearMonth):List<BizScheduleEvent>{
        require(html.length<=1_500_000)
        val block=table.findAll(html).map{it.groupValues[1]}.firstOrNull{plain(it).let{s->s.contains("일정")&&s.contains("비고")&&s.contains("월")}}?:error("국세청 일정 표 구조 확인 필요")
        val rows=tr.findAll(block).map{m->td.findAll(m.groupValues[1]).map{plain(it.groupValues[1])}.toList()}.filter{it.size>=3}.toList()
        val result=rows.mapNotNull{r->
            val mm=r[0].toIntOrNull();val dd=r[1].toIntOrNull()
            if(mm!=month.monthValue||dd==null||dd !in 1..month.lengthOfMonth())return@mapNotNull null
            val title=r[2].take(120);if(title.isBlank())return@mapNotNull null
            val date=LocalDate.of(month.year,mm,dd)
            val task=when{
                title.contains("원천세")->"B003"
                title.contains("부가가치세")&&title.contains("확정")->"B007"
                title.contains("종합소득세")->"B008"
                title.contains("법인세")->"B009"
                title.contains("지급명세서")->"B004"
                else->""
            }
            val period=r.getOrElse(3){""}.take(120)
            val source="국세청 공개 일정 후보 / 대상기간: "+period+" / 실제 사업장 적용 여부 확인"
            BizScheduleEvent(id="nts-"+UUID.nameUUIDFromBytes((date.toString()+":"+title+":"+period).toByteArray()),
                title=title,category="세무",date=date.toString(),taskId=task,source=source,sourceUrl=url(month))
        }.distinctBy{it.id}
        require(result.isNotEmpty()&&result.size<=100){"해당 월 공식 일정 행을 확인하지 못했습니다."}
        return result
    }
    fun fetch(month:YearMonth):List<BizScheduleEvent>{
        require(month.year in 2000..2099)
        val http=OkHttpClient.Builder().connectTimeout(10,TimeUnit.SECONDS).readTimeout(15,TimeUnit.SECONDS).callTimeout(20,TimeUnit.SECONDS).followRedirects(false).followSslRedirects(false).retryOnConnectionFailure(false).build()
        return http.newCall(Request.Builder().url(url(month)).header("Accept","text/html").build()).execute().use{response->
            require(response.isSuccessful){"국세청 공개 일정 조회 실패 (HTTP "+response.code+")"}
            val body=response.body?:error("응답 없음")
            val src=body.source();require(!src.request(1_500_001L)){"응답 크기 초과"}
            parse(src.readUtf8(),month)
        }
    }
}
