package com.hitel.ssai.biz
import java.math.BigDecimal
import java.math.RoundingMode

/** 2027 general employee reference, using separately confirmed assessed bases and applicable rates. */
internal data class BizInsuranceReviewData(val month:String="",val pensionBase:String="",val healthBase:String="",val careApplies:String="",
    val unemploymentBase:String="",val stabilityBase:String="",val stabilityRate:String="",val accidentBase:String="",val accidentRate:String="",
    val confirmed:Boolean=false)
internal object BizInsuranceReview{
    const val task="B038"
    const val pensionSource="https://www.nps.or.kr/pnsinfo/ntpsklg/getOHAF0016M0.do?menuId=MN24001108"
    const val healthSource="https://edi.nhis.or.kr/portal/images/popup/20261208_pop01longdesc.html"
    const val employmentSource="https://www.law.go.kr/lsLinkCommonInfo.do?lsJoLnkSeq=1031431095"
    const val accidentSource="https://total.comwel.or.kr/"
    val stabilityRates=listOf("0","0.25","0.45","0.65","0.85")
    data class Row(val label:String,val employee:Long,val employer:Long)
    data class Result(val rows:List<Row>){val employeeTotal get()=rows.sumOf{it.employee};val employerTotal get()=rows.sumOf{it.employer}}
    private fun base(s:String):BigDecimal{
        require(s.matches(Regex("[0-9]{1,10}"))){"각 확인 기준액을 원 단위 정수로 입력하십시오. 미적용 확인 항목은 0입니다."}
        return BigDecimal(s).also{require(it<=BigDecimal("1000000000")){"기준액 범위를 확인하십시오."}}
    }
    private fun rate(s:String):BigDecimal{
        require(s.matches(Regex("[0-9]{1,2}(\\.[0-9]{1,5})?"))){"보험료율은 % 단위 소수 다섯 자리까지 입력하십시오."}
        return BigDecimal(s).also{require(it<=BigDecimal("100")){"보험료율 범위 초과"}}
    }
    private fun raw(base:BigDecimal,percent:String)=base.multiply(BigDecimal(percent)).movePointLeft(2)
    private fun rounded(value:BigDecimal)=value.setScale(0,RoundingMode.HALF_UP).longValueExact()
    fun compute(d:BizInsuranceReviewData):Result{
        require(d.confirmed&&d.month.matches(Regex("2027-(0[1-9]|1[0-2])"))){"2027년 귀속월과 각 보험 적용·산정 기준을 먼저 확인하십시오."}
        require(d.careApplies in listOf("적용","미적용"))
        val p=base(d.pensionBase);val h=base(d.healthBase);val u=base(d.unemploymentBase)
        val st=base(d.stabilityBase);val a=base(d.accidentBase)
        require(d.stabilityRate in stabilityRates){"고용안정·직업능력개발 적용 보험료율을 확인하십시오."}
        val ar=rate(d.accidentRate)
        require((st.signum()==0)==(d.stabilityRate=="0")&&(a.signum()==0)==(ar.signum()==0)){"미적용 또는 적용 기준액·보험료율이 불일치합니다."}
        require(h.signum()>0||d.careApplies=="미적용"){"건강보험 미적용이면 장기요양 적용 여부를 확인하십시오."}
        val pension=rounded(raw(p,"5"))
        val healthRaw=raw(h,"3.595");val health=rounded(healthRaw)
        val care=if(d.careApplies=="적용")rounded(healthRaw.multiply(BigDecimal("0.9994")).divide(BigDecimal("7.19"),12,RoundingMode.HALF_UP)) else 0L
        val unemployment=rounded(raw(u,"1"))
        val stability=rounded(raw(st,d.stabilityRate))
        val accident=rounded(raw(a,d.accidentRate))
        return Result(listOf(Row("국민연금",pension,pension),Row("건강보험",health,health),Row("장기요양보험",care,care),
            Row("고용보험 실업급여",unemployment,unemployment),Row("고용안정·직업능력개발",0,stability),Row("산재보험",0,accident)))
    }
    fun render(d:BizInsuranceReviewData):String=buildString{
        val r=compute(d)
        appendLine("[2027년 일반 근로자 보험료 참고 추계 — 공단 고지액 아님] "+d.month)
        appendLine("확인 기준액: 국민연금 "+d.pensionBase+" / 건강 "+d.healthBase+" / 실업급여 "+d.unemploymentBase+" / 고용안정 "+d.stabilityBase+" / 산재 "+d.accidentBase+"원")
        appendLine("고용안정 확인율 "+d.stabilityRate+"% / 산재 확인율 "+d.accidentRate+"% / 장기요양 "+d.careApplies)
        r.rows.forEach{appendLine(it.label+": 근로자 "+it.employee+"원 / 사업주 "+it.employer+"원")}
        appendLine("근로자 합계 "+r.employeeTotal+"원 / 사업주 합계 "+r.employerTotal+"원")
        appendLine("항목별 원 미만 반올림한 참고값. 실제 고지액의 절사·정산·상하한·지원·예외와 별도 대조 필요.")
    }
}
