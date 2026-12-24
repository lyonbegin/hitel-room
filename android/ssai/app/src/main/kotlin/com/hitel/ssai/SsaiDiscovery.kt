package com.hitel.ssai

import java.text.NumberFormat
import java.util.Locale

fun won(n:Int)=NumberFormat.getIntegerInstance(Locale.KOREA).format(n)+"원"
data class Offer(val name:String,val detail:String,val price:Int,val other:Double,val from:String="")
data class ServiceTask(
    val key:String="", val first:String="", val second:String="", val period:String="",val hours:Int=0,
    val other:Boolean=false, val sources:List<String> = emptyList(),val target:String="",val context:String="",
    val consent:Boolean=false,val version:Int=0,val record:String="",val followUp:Boolean=false
) {
    val comparison get()=key in listOf("work","shop","rent","meal","taxi","table")
    val action get()=when(key){"work"->"채용 문의";"rent"->"매물 문의";"meal"->"주문";"taxi"->"호출";"table"->"예약 요청";else->"구매 검토"}
    val missing get()=when {
        key=="taxi"&&first.isBlank()->"어디에서 출발하시나요?"
        key=="taxi"&&second.isBlank()->"어디까지 가시나요?"
        key=="meal"&&second.isBlank()->"무슨 음식을 주문할까요?"
        key=="table"&&second.isBlank()->"몇 분이 방문하시나요?"
        key=="table"&&first.isBlank()->"언제 방문하실 예정인가요?"
        key=="call"&&first.isBlank()->"어디로 전화할까요? 업체 이름이나 전화번호를 알려 주세요."
        else->""
    }
    val conditions get()=listOf(first,when(key) {
        "work"->second.toIntOrNull()?.let{won(it)+" 이상"}.orEmpty()
        "table"->if(second.isEmpty())"" else second+"명"
        else->second
    },period,if(hours>0)"${hours}시간" else "").filter{it.isNotEmpty()}.joinToString(" · ")
}

object SsaiDiscovery {
    private val sources=mapOf(
        "work" to listOf("잡코리아","사람인","알바몬","알바천국","당근","고용24"),
        "meal" to listOf("배달의민족","요기요","쿠팡이츠"),
        "taxi" to listOf("카카오 T","일반 콜택시","택시 승강장"),
        "shop" to listOf("쿠팡","네이버쇼핑","11번가"),
        "rent" to listOf("직방","다방","네이버 부동산"),
        "table" to listOf("강남점 예약 AI","매장 ARS","전화 문의")
    )
    private val matchers=listOf("shop" to "헤드폰","rent" to "마곡역.*원룸",
        "work" to "일할|구직|일자리|알바|채용|잡코리아|사람인|근무|취업|아르바이트|공고",
        "meal" to "배달|배민|치킨|피자|요기요|쿠팡이츠|음식 주문","taxi" to "택시|카카오\\s*[티tT]|배차|공항까지",
        "table" to "식당|단체석|맛집|회식|저녁 예약|식사|레스토랑","call" to "전화|통화|상담원")
    fun kind(q:String)=matchers.firstOrNull{Regex(it.second).containsMatchIn(q)}?.first.orEmpty()
    fun new(key:String,q:String,area:String):ServiceTask {
        val t=ServiceTask(key,when(key){"work","meal"->area;"shop"->"무선 헤드폰";"rent"->"마곡역 원룸";else->""},
            when(key){"shop"->"배송비 포함";"rent"->"관리비 포함 월세";else->""},sources=sources[key].orEmpty())
        return change(t,q,true)?:t
    }
    fun change(t:ServiceTask,q:String,initial:Boolean=false):ServiceTask? {
        val area=Regex("[가-힣]+구(?=에서|에|의|\\s|$)").find(q.removePrefix("서울").trim())?.value
        val next=when(t.key){
            "work"->{
                val wage=Regex("([\\d,]+)\\s*원").find(q)?.groupValues?.get(1)?.replace(",","")
                val hours=Regex("(\\d+)\\s*시간").find(q)?.groupValues?.get(1)?.toIntOrNull()
                val src=sources.getValue("work")
                val filter=src.filter{q.contains(it)}
                t.copy(first=area?:t.first,second=wage?:if(q.contains("시급 제한 없이"))"" else t.second,
                    hours=hours?:if(q.contains("시간 무관"))0 else t.hours,
                    period=when{"오후" in q->"오후";"오전" in q->"오전";"전체" in q->"";else->t.period},
                    sources=when{filter.isNotEmpty()&&"만" in q->filter;"전체" in q->src;else->t.sources})
            }
            "taxi"->{
                val route=Regex("(.+?)에서\\s*(.+?)까지").find(q)
                when{
                    route!=null->t.copy(first=route.groupValues[1].trim(),second=route.groupValues[2].trim())
                    initial->t.copy(first=q.substringBefore("에서","").trim(),second=q.substringBefore("까지","").trim().substringAfterLast(" "))
                    t.first.isBlank()->t.copy(first=q.removeSuffix("에서"))
                    t.second.isBlank()->t.copy(second=q.removeSuffix("까지"))
                    else->t
                }
            }
            "meal"->t.copy(first=area?:t.first,second=when{"치킨" in q->"치킨 한 마리";"피자" in q->"피자 한 판";!initial&&t.second.isBlank()->q;else->t.second})
            "table"->{
                val p=Academy.parse(q)
                val whenText=listOf(p.day.takeIf{it.isNotBlank()}?.plus("요일"),Regex("오늘|내일|모레|주말").find(q)?.value,
                    p.at.ifBlank{Regex("저녁|점심|아침").find(q)?.value.orEmpty()}).filterNotNull().filter{it.isNotBlank()}.joinToString(" ")
                t.copy(first=whenText.ifBlank{t.first},second=p.count.takeIf{it>0}?.toString()?:t.second)
            }
            "call"->t.copy(first=Regex("^(.+?)(?:에|로)\\s*(?:전화|연락)").find(q)?.groupValues?.get(1)?:if(!initial&&t.first.isBlank())q else t.first)
            else->t
        }
        return next.takeIf{it!=t}
    }

    private data class Vacancy(val src:Int,val name:String,val start:Int,val end:Int,val wage:Int,val km:Double,val area:String="강서구",val closed:Boolean=false)
    private val jobs=listOf(
        Vacancy(0,"마곡 문구점",9,12,14500,1.2),Vacancy(1,"마곡 문구점",9,12,14500,1.2),
        Vacancy(2,"발산 베이커리",8,11,13500,0.6),Vacancy(3,"가양 물류센터",9,12,15500,2.8),
        Vacancy(4,"화곡 꽃집",8,11,12000,0.4),Vacancy(5,"등촌 자료실",9,12,14000,1.7),
        Vacancy(0,"공항동 마트",14,17,14200,1.1),Vacancy(2,"발산 사무실",9,12,16000,1.4,closed=true),
        Vacancy(5,"상암 스튜디오",9,12,16000,3.2,"마포구"),Vacancy(1,"마곡 카페",7,11,13000,1.8))
    data class Results(val rows:List<Offer>,val removed:Int=0,val closed:Int=0)
    fun results(t:ServiceTask):Results {
        val src=sources[t.key].orEmpty()
        var removed=0;var closed=0
        val rows=when(t.key){
            "work"->jobs.filter{j->
                if(src[j.src] !in t.sources)false
                else if(j.closed){closed++;false}
                else (j.area+j.name).contains(t.first.removePrefix("서울").trim())&&j.wage>=(t.second.toIntOrNull()?:0)&&
                    (t.hours==0||j.end-j.start==t.hours)&&(t.period!="오전"||j.end<=12)&&(t.period!="오후"||j.start>=12)
            }.groupBy{Triple(it.name,it.wage,it.start)}.values.map{group->
                removed+=group.size-1
                with(group.first()){Offer(name,"$area · $start~"+end+"시 · "+km+"km",wage,km,group.joinToString(" · "){src[it.src]})}
            }
            "shop"->listOf(Offer(src[0],"92,000원 + 배송비 0원 · 1일 후 도착",92000,1.0),Offer(src[1],"87,000원 + 배송비 3,000원 · 3일 후 도착",90000,3.0),Offer(src[2],"89,500원 + 배송비 0원 · 2일 후 도착",89500,2.0))
            "rent"->listOf(Offer(src[0],"보증금 1천만 원 · 도보 5분 · 월세 620,000원 + 관리비 80,000원",700000,5.0),Offer(src[1],"보증금 1천만 원 · 도보 8분 · 월세 580,000원 + 관리비 90,000원",670000,8.0),Offer(src[2],"보증금 1천만 원 · 도보 3분 · 월세 700,000원 + 관리비 50,000원",750000,3.0))
            "meal"->listOf(Offer(src[0],"18,500원 + 배달비 2,000원 − 할인 1,500원 · 30분",19000,30.0),Offer(src[1],"18,900원 + 배달비 0원 − 할인 1,000원 · 42분",17900,42.0),Offer(src[2],"17,700원 + 배달비 2,500원 − 할인 0원 · 26분",20200,26.0))
            "taxi"->listOf(Offer(src[0],"4분 후 탑승 예상",17300,4.0),Offer(src[1],"8분 후 탑승 예상",16500,8.0),Offer(src[2],"6분 후 탑승 예상",17000,6.0))
            "table"->listOf(Offer("강남점 · 한식","8인석 · 룸",24000,8.0),Offer("푸른정원 · 양식","4인석 · 일반석",19000,4.0),Offer("가온채 · 한정식","12인석 · 단체석",28000,12.0)).filter{it.other>=(t.second.toIntOrNull()?:0)}
            else->emptyList()
        }
        return Results(when{t.other->rows.sortedBy{it.other};t.key=="work"->rows.sortedByDescending{it.price};else->rows.sortedBy{it.price}},removed,closed)
    }
}
