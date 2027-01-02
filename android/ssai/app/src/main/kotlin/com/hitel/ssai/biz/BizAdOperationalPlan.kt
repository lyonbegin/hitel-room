package com.hitel.ssai.biz

import java.math.BigDecimal
import java.math.RoundingMode
import java.time.LocalTime

/** Local planning only. No bid, group, targeting, budget or provider account is changed. */
internal data class BizAdPlanData(
    val targetRef:String="", val rows:String="", val allowedRows:String="", val targetCpa:String="",
    val source:String="", val confirmed:Boolean=false
)
internal object BizAdOperationalPlan {
    val tasks=setOf("B116","B121","B122","B123","B125","B126")
    data class Spec(val rowsLabel:String,val rowsHint:String,val allowedLabel:String="",val allowedHint:String="",val cpa:Boolean=false)
    fun spec(id:String):Spec?=when(id){
        "B116"->Spec("키워드·입찰가·배정 예산","키워드\t입찰가(원)\t예산(원), 한 줄에 한 키워드")
        "B121"->Spec("키워드 ID·기존 입찰가·변경 입찰가","키워드 ID\t기존 입찰가(원)\t변경 입찰가(원), 한 줄에 한 키워드")
        "B122"->Spec("광고 노출 희망 지역","지역명 한 줄에 하나","직접 확인한 서비스 가능 지역","지역명 한 줄에 하나")
        "B123"->Spec("희망 노출 시간","요일\t시작(HH:mm)\t종료(HH:mm)","허용 노출 시간 (영업·고객 조건 확인)","요일\t시작(HH:mm)\t종료(HH:mm)")
        "B125"->Spec("광고 대상별 실적","대상\t노출\t클릭\t전환\t광고비(원)",cpa=true)
        "B126"->Spec("기존 전략별 실적","전략\t노출\t클릭\t전환\t광고비(원)",cpa=true)
        else->null
    }
    private fun rows(text:String,width:Int):List<List<String>>{
        require(text.length<=30000){"계획 입력 한도 초과"}
        val out=text.lines().filter{it.isNotBlank()}.map{line->line.split('\t').map{it.trim()}}
        require(out.size in 1..100&&out.all{it.size==width&&it.all{v->v.isNotBlank()&&v.length<=160}}){"행 수 또는 탭 구분 필드를 확인하십시오."}
        return out
    }
    private fun unique(rows:List<List<String>>){require(rows.map{it[0].lowercase(java.util.Locale.ROOT)}.distinct().size==rows.size){"중복 항목을 정리하십시오."}}
    private fun number(s:String,positive:Boolean=false):Long{
        require(s.matches(Regex("[0-9]{1,12}"))){"금액 및 집계 건수는 정수로 입력하십시오."}
        return s.toLong().also{require(!positive||it>0){"0보다 큰 금액이 필요합니다."}}
    }
    private fun pct(n:Long,d:Long):String?=if(d==0L)null else BigDecimal.valueOf(n).multiply(BigDecimal(100)).divide(BigDecimal.valueOf(d),2,RoundingMode.HALF_UP).toPlainString()
    private fun cpa(n:Long,d:Long):String?=if(d==0L)null else BigDecimal.valueOf(n).divide(BigDecimal.valueOf(d),2,RoundingMode.HALF_UP).toPlainString()
    private val days=listOf("월","화","수","목","금","토","일")
    private data class Slot(val day:String,val start:Int,val end:Int)
    private fun minute(s:String):Int{
        require(s.matches(Regex("(?:[01][0-9]|2[0-3]):[0-5][0-9]"))){"시간은 HH:mm으로 입력하십시오."}
        val t=LocalTime.parse(s);return t.hour*60+t.minute
    }
    private fun time(s:Int)=String.format(java.util.Locale.ROOT,"%02d:%02d",s/60,s%60)
    private fun slots(text:String):List<Slot>{
        val out=rows(text,3).map{r->
            require(r[0] in days){"요일은 월~일 한 글자로 입력하십시오."}
            val start=minute(r[1]);val end=if(r[2]=="24:00")1440 else minute(r[2])
            require(start<end){"자정을 넘는 시간은 요일별로 나누십시오."};Slot(r[0],start,end)
        }.sortedWith(compareBy<Slot>{days.indexOf(it.day)}.thenBy{it.start})
        require(out.zipWithNext().none{(a,b)->a.day==b.day&&a.end>b.start}){"겹치는 시간대를 정리하십시오."}
        return out
    }
    fun ready(task:BizTask,data:BizAdData?):Boolean =
        task.id !in tasks || (data!=null&&runCatching{BizAds.campaign(task,data)}.isSuccess)
    fun render(task:BizTask,data:BizAdData):String{
        val result=evaluate(task.id,data)
        val labels=mapOf("task_id" to "업무 ID","target_ref" to "대상","budget_cap_krw" to "총 예산 상한(원)",
            "keyword_count" to "키워드 수","allocated_krw" to "배정 예산(원)","unallocated_krw" to "미배정 예산(원)",
            "keywords" to "키워드별 입찰·배정","changes" to "입찰 변경안","changed_count" to "변경 항목 수",
            "selected_regions" to "선택 지역","excluded_regions" to "제외 지역","selected_count" to "선택 지역 수",
            "slots" to "요일별 노출 시간","weekly_minutes" to "주간 노출 시간(분)","slot_count" to "시간 구간 수",
            "target_cpa_krw" to "목표 CPA(원)","history_spend_krw" to "과거 광고비(원)","history_conversions" to "과거 전환 수",
            "history_cpa_krw" to "과거 전체 CPA(원)","comparisons" to "대상·전략별 과거 실적 비교",
            "at_or_below_target_count" to "목표 이하 항목 수","insufficient_data_count" to "데이터 부족 항목 수",
            "budget_divided_by_target_cpa" to "예산÷목표 CPA (단순 산술값, 예측 아님)")
        return buildString{
            appendLine("[광고 업무별 내부 설정·계산 결과 — 집행 아님]")
            result.forEach{(k,v)->labels[k]?.let{label->appendLine(label+": "+(v?:"계산 불가"))}}
            appendLine("사용자 확인 출처: "+data.operationalPlan?.source.orEmpty())
            appendLine("플랫폼 규격·실시간 데이터·광고 성과 예측·집행 결과 미검증.")
        }
    }
    fun evaluate(taskId:String,data:BizAdData):Map<String,Any?>{
        require(taskId in tasks)
        val p=requireNotNull(data.operationalPlan){"업무별 세부 설정을 입력하십시오."}
        require(p.confirmed&&p.targetRef.isNotBlank()&&p.targetRef.length<=160&&p.source.isNotBlank()&&p.source.length<=300){"대상과 자료 출처를 직접 확인하십시오."}
        val budget=number(data.budget,true)
        val result:Map<String,Any?> = when(taskId){
            "B116"->{
                val r=rows(p.rows,3);unique(r)
                val plans=r.map{val bid=number(it[1],true);val cap=number(it[2],true)
                    require(bid<=cap){"입찰가는 배정 예산 이하여야 합니다."}
                    mapOf("keyword" to it[0],"bid_krw" to bid,"allocated_krw" to cap)}
                val total=plans.sumOf{it["allocated_krw"] as Long};require(total<=budget){"배정 합계가 총 예산을 초과합니다."}
                mapOf("keyword_count" to plans.size,"allocated_krw" to total,"unallocated_krw" to budget-total,"keywords" to plans)
            }
            "B121"->{
                val r=rows(p.rows,3);unique(r)
                val plans=r.map{val before=number(it[1],true);val after=number(it[2],true)
                    require(after<=budget){"변경 입찰가는 총 예산보다 클 수 없습니다."}
                    mapOf("keyword_ref" to it[0],"current_bid_krw" to before,"proposed_bid_krw" to after,"delta_krw" to after-before,
                        "delta_percent" to pct(after-before,before))}
                mapOf("keyword_count" to plans.size,"changes" to plans,"changed_count" to plans.count{it["delta_krw"]!=0L})
            }
            "B122"->{
                val allowed=rows(p.allowedRows,1);val chosen=rows(p.rows,1);unique(allowed);unique(chosen)
                val available=allowed.flatten().toSet();val proposed=chosen.flatten()
                require(proposed.all{it in available}){"서비스 가능 지역에 포함되지 않은 지역이 있습니다."}
                mapOf("selected_regions" to proposed,"excluded_regions" to (available-proposed.toSet()).sorted(),"selected_count" to proposed.size)
            }
            "B123"->{
                val allowed=slots(p.allowedRows);val proposed=slots(p.rows)
                require(proposed.all{v->allowed.any{it.day==v.day&&it.start<=v.start&&it.end>=v.end}}){"허용 시간대 밖의 노출 설정이 있습니다."}
                mapOf("slots" to proposed.map{mapOf("day" to it.day,"start" to time(it.start),"end" to time(it.end))},
                    "weekly_minutes" to proposed.sumOf{it.end-it.start},"slot_count" to proposed.size)
            }
            else->{
                val target=number(p.targetCpa,true);val r=rows(p.rows,5);unique(r)
                val items=r.map{v->
                    val impressions=number(v[1]);val clicks=number(v[2]);val conversions=number(v[3]);val spend=number(v[4])
                    require(clicks<=impressions){"클릭 수가 노출 수를 초과합니다."}
                    require(conversions==0L||clicks>0L){"클릭이 없는 전환은 귀속 범위를 다시 확인하십시오."}
                    // Conversion events may exceed clicks; this is not a unique-customer conversion rate.
                    val measured=cpa(spend,conversions)
                    val state=if(conversions==0L||spend==0L)"insufficient_data" else if(BigDecimal.valueOf(spend)<=BigDecimal.valueOf(target).multiply(BigDecimal.valueOf(conversions)))"at_or_below_target" else "above_target"
                    mapOf("label" to v[0],"impressions" to impressions,"clicks" to clicks,"conversions" to conversions,"spend_krw" to spend,"cpa_krw" to measured,"comparison" to state)
                }
                val totalSpend=items.sumOf{it["spend_krw"] as Long};val totalConversions=items.sumOf{it["conversions"] as Long}
                mapOf("target_cpa_krw" to target,"history_spend_krw" to totalSpend,"history_conversions" to totalConversions,
                    "history_cpa_krw" to cpa(totalSpend,totalConversions),"comparisons" to items,
                    "at_or_below_target_count" to items.count{it["comparison"]=="at_or_below_target"},
                    "insufficient_data_count" to items.count{it["comparison"]=="insufficient_data"},
                    "budget_divided_by_target_cpa" to budget/target,"forecast" to false,"automatic_optimization" to false)
            }
        }
        return result+mapOf("task_id" to taskId,"target_ref" to p.targetRef,"budget_cap_krw" to budget,"provider_validated" to false,"executed" to false)
    }
}
