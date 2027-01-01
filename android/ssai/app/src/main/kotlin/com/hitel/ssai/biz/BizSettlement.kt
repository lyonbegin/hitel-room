package com.hitel.ssai.biz
import com.google.gson.JsonObject
import java.math.BigDecimal
import java.math.RoundingMode

internal data class BizSettlementData(
    val period:String="",val earned:String="",val carry:String="",val used:String="",val expired:String="",val compensated:String="",val dailyAmount:String="",
    val dailyAverage:String="",val serviceDays:String="",val multiplierDays:String="",val yearBasis:String="",
    val principal:String="",val repaid:String="",val interestBase:String="",val ratePercent:String="",val interestDays:String="",val interestYearBasis:String="",
    val source:String="",val confirmed:Boolean=false
)
internal object BizSettlement{
    val handlers=setOf("leave_compute","severance_compute","claim_amount_compute")
    fun enabled(t:BizTask)=t.allowed_tools.any{it in handlers}
    private fun num(s:String,max:String):BigDecimal{
        require(s.matches(Regex("[0-9]{1,13}(\\.[0-9]{1,6})?"))){"0 이상의 숫자를 입력하십시오."}
        return s.toBigDecimal().also{require(it<=max.toBigDecimal()){"입력 범위 초과"}}
    }
    private fun day(s:String)=num(s,"100000")
    private fun money(s:String)=num(s,"1000000000000")
    private fun base(s:String)=num(s,"366").also{require(it==BigDecimal("365")||it==BigDecimal("366")){"연 기준일수는 확인된 365 또는 366으로 입력하십시오."}}
    private fun ready(d:BizSettlementData){require(d.confirmed&&d.source.isNotBlank()&&d.source.length<=250){"사용자가 적용한 자료와 산식 기준을 확인하십시오."}}
    fun leave(d:BizSettlementData):Map<String,Any>{
        ready(d);require(d.period.matches(Regex("20[0-9]{2}(-(0[1-9]|1[0-2]))?"))){"정산기간 확인 필요"}
        val earned=day(d.earned);val carry=day(d.carry);val used=day(d.used);val expired=day(d.expired);val comp=day(d.compensated)
        val remain=earned+carry-used-expired;require(remain.signum()>=0&&comp<=remain){"사용·소멸 또는 보상 일수가 보유 일수를 초과합니다."}
        return mapOf("period" to d.period,"confirmed_entitlement" to earned,"carry" to carry,"used" to used,"expired" to expired,
            "remaining" to remain,"confirmed_compensated_days" to comp,"uncompensated_balance" to remain-comp,
            "amount_krw_unrounded" to (comp*money(d.dailyAmount)),"legal_entitlement_verified" to false)
    }
    fun severance(d:BizSettlementData):Map<String,Any>{
        ready(d);val daily=money(d.dailyAverage);val days=day(d.serviceDays);val multiplier=day(d.multiplierDays);val basis=base(d.yearBasis)
        require(daily.signum()>0&&days.signum()>0&&multiplier.signum()>0)
        return mapOf("user_confirmed_daily_wage" to daily,"user_confirmed_service_days" to days,"user_confirmed_multiplier_days" to multiplier,
            "year_basis" to basis,"amount_krw_decimal" to (daily*days*multiplier).divide(basis,6,RoundingMode.HALF_UP),
            "eligibility_and_legal_wage_verified" to false)
    }
    fun claim(d:BizSettlementData):Map<String,Any>{
        ready(d);val principal=money(d.principal);val repaid=money(d.repaid);val interestBase=money(d.interestBase)
        require(repaid<=principal&&interestBase<=principal){"변제 또는 이자 계산 원금이 원채권을 초과했습니다."}
        val rate=num(d.ratePercent,"100");val days=day(d.interestDays);val basis=base(d.interestYearBasis)
        val interest=(interestBase*rate*days).divide(basis*BigDecimal("100"),6,RoundingMode.HALF_UP)
        return mapOf("confirmed_remaining_principal" to principal-repaid,"interest_base" to interestBase,"annual_rate_percent" to rate,
            "interest_days" to days,"year_basis" to basis,"simple_interest_krw_decimal" to interest,
            "principal_plus_interest_krw_decimal" to principal-repaid+interest,"legal_rate_and_allocation_verified" to false)
    }
    fun report(n:String,d:BizSettlementData)=buildString{
        appendLine("[사용자 확인 입력의 정산 계산 — 법정 권리·금액 확정 아님]")
        appendLine("사용자 확인 출처: "+d.source)
        val result=when(n){"leave_compute"->leave(d);"severance_compute"->severance(d);"claim_amount_compute"->claim(d);else->error("지원하지 않는 계산")}
        result.forEach{(k,v)->appendLine("$k: $v")}
        appendLine("입력값과 산식에 대한 법적 적격성, 평균임금·통상임금·연차 발생조건·변제충당·이율은 확정하지 않았습니다.")
    }
    fun invoke(t:BizTask,r:BizRecord,n:String,a:JsonObject):Triple<String,String,Any?>{
        fun block()=Triple<String,String,Any?>("blocked","현재 업무의 확인된 정산 입력만 허용합니다.",null)
        if(n !in handlers||n !in t.allowed_tools||t.id!=r.taskId||a.get("case_ref")?.asString!=r.id||a.get("rule_set_ref")?.asString!="user_provided")return block()
        val d=r.settlementData?:return Triple("needs_input","정산 입력값을 먼저 확인하십시오.",null)
        val valid=when(n){"leave_compute"->a.get("worker_data_ref")?.asString==r.id&&a.get("period")?.asString==d.period;"severance_compute"->a.get("worker_data_ref")?.asString==r.id&&a.getAsJsonArray("wage_refs").map{it.asString}==listOf(r.id);"claim_amount_compute"->a.get("claim_ref")?.asString==r.id;else->false}
        if(!valid)return block()
        return runCatching{Triple<String,String,Any?>("needs_review","사용자 확인 전제의 산술 정산입니다. 법정 지급액이나 채권액을 확정하지 않습니다.",when(n){"leave_compute"->leave(d);"severance_compute"->severance(d);else->claim(d)})}
            .getOrElse{Triple("needs_input",it.message?:"입력 확인 필요",null)}
    }
}
