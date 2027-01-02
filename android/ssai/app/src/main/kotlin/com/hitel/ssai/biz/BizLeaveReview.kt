package com.hitel.ssai.biz

import java.math.BigDecimal
import java.math.RoundingMode

/** One entitlement cohort, from confirmed facts. Not an automatic legal eligibility ruling. */
internal data class BizLeaveReviewData(val mode:String="",val completedYears:String="",val completeMonths:String="",
    val usedDays:String="",val payableDays:String="",val dailyPay:String="",val confirmed:Boolean=false,val period:String="")
internal object BizLeaveReview {
    const val task="B035"
    const val source="https://www.law.go.kr/lsLinkCommonInfo.do?chrClsCd=010202&lsJoLnkSeq=1034322531"
    val modes=listOf("1년 미만 월별 발생","1년 이상·출근율 80% 미만 월별 발생","1년 이상·출근율 80% 이상 연간 발생")
    data class Result(val granted:Int,val unused:BigDecimal,val payable:BigDecimal,val remainingNotSettled:BigDecimal,val grossWon:Long)
    private fun whole(s:String,max:Int):Int {
        require(s.matches(Regex("[0-9]{1,3}"))){"근속연수·개근월수는 확인된 정수로 입력하십시오."}
        return s.toInt().also{require(it in 0..max){"입력 범위를 확인하십시오."}}
    }
    private fun days(s:String):BigDecimal{
        require(s.matches(Regex("[0-9]{1,2}(\\.[0-9]{1,2})?"))){"일수는 소수 둘째 자리까지 입력하십시오."}
        return BigDecimal(s)
    }
    fun compute(d:BizLeaveReviewData):Result{
        require(d.period.isBlank()||d.period.matches(Regex("20[0-9]{2}-(0[1-9]|1[0-2])"))){"정산월은 YYYY-MM입니다."}
        require(d.confirmed&&d.mode in modes){"적용 조건과 휴가 발생·사용·정산 범위를 먼저 확인하십시오."}
        val years=whole(d.completedYears,100)
        val months=whole(d.completeMonths,12)
        val granted=when(d.mode){
            modes[0]->{require(years==0&&months<=11){"1년 미만에 발생한 확인 개근월만 입력하십시오."};months}
            modes[1]->{require(years>=1){"1년 이상 근속 확인이 필요합니다."};months}
            else->{require(years>=1&&months==0){"연간 발생 유형은 개근월수 0으로 입력하십시오."};minOf(25,15+(years-1)/2)}
        }
        val used=days(d.usedDays);val payable=days(d.payableDays)
        val unused=BigDecimal.valueOf(granted.toLong()).subtract(used)
        require(unused.signum()>=0&&payable<=unused){"사용일수 및 실제 수당 정산 대상일수를 확인하십시오."}
        require(d.dailyPay.matches(Regex("[0-9]{1,10}"))){"확인된 1일 임금 기준을 원 단위로 입력하십시오."}
        val pay=d.dailyPay.toLong()
        require(pay in 0..100_000_000 && (payable.signum()==0||pay>0)){"수당 대상일이 있으면 1일 임금 기준이 필요합니다."}
        return Result(granted,unused,payable,unused.subtract(payable),payable.multiply(BigDecimal.valueOf(pay)).setScale(0,RoundingMode.CEILING).longValueExact())
    }
    fun render(d:BizLeaveReviewData):String=buildString{
        val r=compute(d)
        appendLine("[연차 1개 발생분 내부 검토 — 법적 확정 또는 지급 증빙 아님]")
        appendLine("유형: "+d.mode+" / 확인 근속연수: "+d.completedYears+" / 개근월수: "+d.completeMonths)
        appendLine("발생 참고일수: "+r.granted+"일 / 사용일수: "+d.usedDays+"일 / 미사용: "+r.unused.toPlainString()+"일")
        appendLine("사용자 확인 정산대상: "+r.payable.toPlainString()+"일 / 나머지 미정산: "+r.remainingNotSettled.toPlainString()+"일")
        appendLine("1일 임금 기준: "+d.dailyPay+"원 / 세전 수당 참고액: "+r.grossWon+"원 (원 미만 올림)")
    }
}
