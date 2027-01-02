package com.hitel.ssai.biz

import com.google.gson.JsonObject
import java.math.BigDecimal
import java.math.RoundingMode

internal data class BizAdData(
    val channel:String="",val product:String="",val offer:String="",val landing:String="",
    val format:String="",val rights:String="",val creative:String="",val goal:String="",
    val change:String="",val targeting:String="",val start:String="",val end:String="",val budget:String="",
    val period:String="",val impressions:String="",val clicks:String="",val conversions:String="",val spend:String="",val revenue:String="",val source:String="",val operationalPlan:BizAdPlanData?=null
)

/** Draft and arithmetic on user-provided facts, not a live advertising platform adapter. */
internal object BizAds {
    val handlers=setOf("creative_make","creative_check","campaign_prepare","campaign_status","conversion_check")
    fun supports(t:BizTask,n:String)=t.domain=="광고"&&n in handlers&&n in t.allowed_tools
    fun enabled(t:BizTask)=handlers.any{supports(t,it)}
    private fun amount(s:String):BigDecimal{
        require(s.matches(Regex("[0-9]{1,12}"))){"금액·건수는 0 이상의 정수로 입력해 주세요."}
        return s.toBigDecimal()
    }
    private fun ratio(n:BigDecimal,d:BigDecimal,scale:BigDecimal=BigDecimal.ONE):String?=
        if(d.signum()==0)null else n.multiply(scale).divide(d,2,RoundingMode.HALF_UP).toPlainString()
    fun metrics(d:BizAdData):Map<String,Any?>{
        require(d.channel.isNotBlank()&&d.period.matches(Regex("[0-9]{4}-(0[1-9]|1[0-2])"))&&d.source.isNotBlank()){"매체·집계월·수치 출처를 확인해 주세요."}
        val impressions=amount(d.impressions);val clicks=amount(d.clicks);val conversions=amount(d.conversions)
        val spend=amount(d.spend);val revenue=d.revenue.takeIf{it.isNotBlank()}?.let{amount(it)}
        require(clicks<=impressions){"클릭 수가 노출 수보다 큽니다. 집계 범위를 확인해 주세요."}
        return mapOf("period" to d.period,"impressions" to impressions,"clicks" to clicks,"conversions" to conversions,
            "spend_krw" to spend,"revenue_krw" to revenue,
            "ctr_percent" to ratio(clicks,impressions,BigDecimal(100)),
            "cpc_krw" to ratio(spend,clicks),"cpa_krw" to ratio(spend,conversions),
            "conversions_per_click_percent" to ratio(conversions,clicks,BigDecimal(100)),
            "roas_percent" to revenue?.let{ratio(it,spend,BigDecimal(100))})
    }
    private fun draftMissing(d:BizAdData)=listOf("상품·서비스" to d.product,"실제 가격·혜택" to d.offer,
        "랜딩 페이지" to d.landing,"소재 형식" to d.format,"사용 권리 확인" to d.rights).filter{it.second.isBlank()}.map{it.first}
    fun creative(d:BizAdData):String{
        require(draftMissing(d).isEmpty()){draftMissing(d).joinToString()+": 확인이 필요합니다."}
        return "검토용 광고 문구(게시 전 검토)\n"+d.product+"\n"+d.offer+"\n자세한 정보: "+d.landing+"\n소재 형식: "+d.format
    }
    fun campaign(d:BizAdData):Map<String,Any>{
        require(listOf(d.channel,d.goal,d.change,d.targeting,d.creative).all{it.isNotBlank()}){"매체·목표·변경 내용·노출 설정·소재가 필요합니다."}
        require(BizCommon.validDate(d.start)&&BizCommon.validDate(d.end)&&d.start<=d.end){"캠페인 기간을 확인해 주세요."}
        return mapOf("channel" to d.channel,"goal" to d.goal,"change" to d.change,"targeting" to d.targeting,
            "start" to d.start,"end" to d.end,"budget_cap_krw" to amount(d.budget),"creative" to d.creative)
    }
    fun campaign(t:BizTask,d:BizAdData):Map<String,Any> = campaign(d)+
        (if(t.id in BizAdOperationalPlan.tasks) mapOf("specialized_plan" to BizAdOperationalPlan.evaluate(t.id,d)) else emptyMap())
    fun invoke(t:BizTask,r:BizRecord,n:String,a:JsonObject):Triple<String,String,Any?>{
        fun block(s:String)=Triple<String,String,Any?>("blocked",s,null)
        fun need(s:String)=Triple<String,String,Any?>("needs_input",s,null)
        fun out(s:String,v:Any)=Triple<String,String,Any?>("needs_review",s,v)
        if(!supports(t,n)||a.get("case_ref").asString!=r.id)return block("현재 광고 업무만 허용")
        val d=r.adData?:return need("광고 자료를 먼저 입력해 주세요.")
        fun arg(k:String)=a.get(k).asString
        fun refs(k:String)=a.getAsJsonArray(k).map{it.asString}==listOf(r.id)
        return try{when(n){
            "creative_make"->if(!refs("product_refs")||arg("brief_ref")!=r.id||a.getAsJsonArray("formats").map{it.asString}!=listOf(d.format))block("현재 상품 및 사용자 입력 형식만 허용")
                else out("사용자가 입력한 사실만으로 조합한 문구 초안입니다. 권리·광고 표시·매체 심사는 미검증입니다.",creative(d))
            "creative_check"->if(!refs("creative_refs")||arg("rule_set_ref")!="user_provided")block("현재 소재와 내부 확인 항목만 허용")
                else out("입력 누락 확인이며 광고 적법성·매체 심사 검증은 아닙니다.",mapOf("missing" to (draftMissing(d)+if(d.creative.isBlank())listOf("소재 문구")else emptyList())))
            "campaign_prepare"->if(arg("config_ref")!=r.id||arg("channel_id")!=d.channel||arg("change_kind")!=d.change||arg("currency")!="KRW"||
                a.get("budget_cap").asBigDecimal.compareTo(amount(d.budget))!=0)block("사용자 확인 캠페인 설정·예산과 불일치")
                else out("집행 전 내부 설정안입니다. 광고 등록·비용 결제·변경은 실행하지 않았습니다.",campaign(t,d))
            "campaign_status"->if(arg("campaign_ref")!=r.id||arg("period")!=d.period)block("현재 업무·집계 기간만 허용")
                else out("사용자가 수동 기록한 성과이며 실시간 플랫폼 상태는 조회하지 않았습니다.",metrics(d))
            "conversion_check"->if(arg("channel_id")!=d.channel||!refs("event_refs"))block("현재 매체의 사용자 집계 자료만 허용")
                else out("수동 입력 산술 집계입니다. 태그 설치·귀속·중복 전환·추적 동의는 검증하지 않았습니다.",metrics(d))
            else->block("미연동")
        }}catch(e:IllegalArgumentException){need(e.message?:"광고 입력값을 확인해 주세요.")}
    }
}
