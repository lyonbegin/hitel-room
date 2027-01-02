package com.hitel.ssai.biz

import java.math.BigDecimal
import java.math.RoundingMode

/** Reference amount only, for a confirmed statutory lump-sum retirement allowance case. */
internal data class BizRetirementReviewData(val serviceDays:String="",val averagePeriodDays:String="",
    val averagePeriodPay:String="",val dailyOrdinaryPay:String="",val confirmed:Boolean=false)
internal object BizRetirementReview{
    const val task="B045"
    const val source="https://1350.moel.go.kr/home/hp/retirementpaycal/retirementpaycal.jsp"
    data class Result(val averageDaily:BigDecimal,val basisDaily:BigDecimal,val estimateWon:Long)
    private fun value(s:String,max:Long):Long{
        require(s.matches(Regex("[0-9]{1,12}"))){"확인한 정수를 입력하십시오."}
        return s.toLong().also{require(it in 1..max){"입력 범위를 확인하십시오."}}
    }
    fun compute(d:BizRetirementReviewData):Result{
        require(d.confirmed){"퇴직금 제도 적용 및 산정 자료를 확인하십시오."}
        val service=value(d.serviceDays,36500)
        val days=value(d.averagePeriodDays,92)
        val pay=value(d.averagePeriodPay,999_999_999_999L)
        val ordinary=value(d.dailyOrdinaryPay,100_000_000)
        val p=BigDecimal.valueOf(pay)
        val period=BigDecimal.valueOf(days)
        val o=BigDecimal.valueOf(ordinary)
        // Use exact rational values for the final estimate; displayed averages are rounded separately.
        val floor=o.multiply(period)>p
        val numerator=if(floor)o else p
        val denominator=if(floor)BigDecimal.ONE else period
        val estimated=numerator.multiply(BigDecimal.valueOf(30L*service))
            .divide(denominator.multiply(BigDecimal.valueOf(365)),0,RoundingMode.CEILING).longValueExact()
        return Result(p.divide(period,2,RoundingMode.HALF_UP),
            numerator.divide(denominator,2,RoundingMode.HALF_UP),estimated)
    }
}
