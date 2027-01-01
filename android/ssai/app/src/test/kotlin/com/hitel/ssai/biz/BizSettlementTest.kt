package com.hitel.ssai.biz
import org.junit.Assert.*
import org.junit.Test
import java.math.BigDecimal

class BizSettlementTest{
    @Test fun leaveArithmeticRefusesOversettlement(){
        val d=BizSettlementData(period="2026",earned="15",carry="2",used="5",expired="1",compensated="10",dailyAmount="100000",source="테스트",confirmed=true)
        val m=BizSettlement.leave(d)
        assertEquals(BigDecimal("11"),m["remaining"]);assertEquals(BigDecimal("1000000"),m["amount_krw_unrounded"])
        assertTrue(runCatching{BizSettlement.leave(d.copy(compensated="12"))}.isFailure)
        assertTrue(runCatching{BizSettlement.leave(d.copy(confirmed=false))}.isFailure)
    }
    @Test fun severanceAndClaimAreArithmeticNotLegalDeterminations(){
        val d=BizSettlementData(dailyAverage="100000",serviceDays="365",multiplierDays="30",yearBasis="365",source="테스트",confirmed=true)
        assertEquals(0,BigDecimal("3000000").compareTo(BizSettlement.severance(d)["amount_krw_decimal"] as BigDecimal))
        val c=BizSettlementData(principal="1000000",repaid="100000",interestBase="900000",ratePercent="5",interestDays="365",interestYearBasis="365",source="테스트",confirmed=true)
        val m=BizSettlement.claim(c)
        assertEquals(0,BigDecimal("45000").compareTo(m["simple_interest_krw_decimal"] as BigDecimal))
        assertEquals(false,m["legal_rate_and_allocation_verified"])
        assertTrue(runCatching{BizSettlement.claim(c.copy(repaid="1000001"))}.isFailure)
    }
}
