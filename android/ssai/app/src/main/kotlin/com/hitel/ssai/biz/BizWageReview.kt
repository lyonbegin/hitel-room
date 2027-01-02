package com.hitel.ssai.biz

import java.math.BigDecimal
import java.math.RoundingMode

/** Internal estimate from user-classified work minutes, not a legal applicability determination. */
internal data class BizWageReviewData(val ordinaryHourly:String="",val regularMinutes:String="",
    val overtimeMinutes:String="",val holidayFirstMinutes:String="",val holidayExtraMinutes:String="",val nightMinutes:String="",
    val paidRestMinutes:String="",val otherPay:String="",val deduction:String="",val confirmed:Boolean=false,val period:String="")
internal object BizWageReview{
    const val source="https://www.law.go.kr/lsLinkCommonInfo.do?chrClsCd=010202&lsJoLnkSeq=1032123593"
    val tasks=setOf("B032","B034","B051")
    private fun number(s:String,max:Long):Long{
        require(s.matches(Regex("[0-9]{1,12}"))){"숫자를 입력하십시오. 해당 없음은 0으로 입력합니다."}
        return s.toLong().also{require(it<=max){"입력 범위 초과"}}
    }
    fun compute(d:BizWageReviewData):Map<String,Long>{
        require(d.period.isBlank()||d.period.matches(Regex("20[0-9]{2}-(0[1-9]|1[0-2])"))){"정산월은 YYYY-MM입니다."}
        require(d.confirmed){"법정 가산 적용 여부·통상시급 및 시간 분류를 먼저 확인하십시오."}
        val wage=number(d.ordinaryHourly,1_000_000)
        require(wage>0)
        fun minutes(s:String)=number(s,44_640)
        val core=minutes(d.regularMinutes);val overtime=minutes(d.overtimeMinutes)
        val first=minutes(d.holidayFirstMinutes);val extra=minutes(d.holidayExtraMinutes)
        val night=minutes(d.nightMinutes);val rest=minutes(d.paidRestMinutes)
        val actual=core+overtime+first+extra
        require(actual<=44_640&&night<=actual&&actual+rest<=44_640){"실근로 및 야간 중복·유급시간을 확인하십시오."}
        require(extra==0L||first>=480L){"8시간 초과 휴일근로가 있는 날의 8시간 이내 분류를 먼저 확인하십시오."}
        val other=number(d.otherPay,1_000_000_000);val deduction=number(d.deduction,1_000_000_000)
        fun amount(min:Long,percent:Long):Long=BigDecimal.valueOf(wage*min*percent).divide(BigDecimal.valueOf(6000L),0,RoundingMode.CEILING).longValueExact()
        val base=amount(actual,100);val paid=amount(rest,100);val o=amount(overtime,50);val h=amount(first,50)+amount(extra,100);val n=amount(night,50)
        val total=base+paid+o+h+n+other;require(deduction<=total){"공제액이 총액을 초과합니다."}
        return linkedMapOf("기본 근로금액" to base,"유급휴일 등 확인액" to paid,"연장 가산액" to o,"휴일 가산액" to h,"야간 가산액" to n,
            "기타 확인 지급액" to other,"총 지급 예정액" to total,"확인 공제액" to deduction,"차인지급 예정액" to total-deduction)
    }
    fun render(d:BizWageReviewData)=buildString{
        appendLine("[시급제 내부 급여 검토표 — 법적 적정성 및 실제 지급 미확인]")
        compute(d).forEach{(k,v)->appendLine(k+": "+v+"원")}
        appendLine("시급 및 근로시간 분류는 사용자가 확인했으며, 항목별 원 미만 올림을 적용한 참고 계산입니다.")
        appendLine("월급제의 기지급 기본급, 통상임금 산입 범위, 주휴 자격, 수습·감시단속 등 적용 예외는 별도 확인하십시오.")
    }
}
