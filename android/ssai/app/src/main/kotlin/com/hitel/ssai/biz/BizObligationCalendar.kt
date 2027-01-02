package com.hitel.ssai.biz

import java.time.DayOfWeek
import java.time.LocalDate
import java.time.YearMonth

/** General date rules from public agency guidance; no automatic applicability, holiday or extension determination. */
internal data class BizObligationRule(val id:String,val title:String,val category:String,val taskId:String,
    val condition:String,val sourceUrl:String,val pattern:String,val preparationDays:Int=14)
internal data class BizObligationCandidate(val rule:BizObligationRule,val period:String,val nominal:LocalDate){
    val id get()="obligation-2027-"+rule.id+"-"+period
    val weekend get()=nominal.dayOfWeek in setOf(DayOfWeek.SATURDAY,DayOfWeek.SUNDAY)
}
internal object BizObligationCalendar {
    const val rulesYear=2027
    private const val withholding="https://www.nts.go.kr/nts/cm/cntnts/cntntsView.do?cntntsId=7702&mi=2310"
    private const val vat="https://www.nts.go.kr/nts/cm/cntnts/cntntsView.do?cntntsId=7693&mi=2225"
    private const val income="https://www.nts.go.kr/nts/cm/cntnts/cntntsView.do?cntntsId=7665&mi=2225"
    private const val corporate="https://www.nts.go.kr/nts/cm/cntnts/cntntsView.do?cntntsId=7975&mi=2356"
    private const val incomeData="https://www.nts.go.kr/nts/cm/cntnts/cntntsView.do?cntntsId=8631&mi=12242"
    private const val employmentData="https://www.nts.go.kr/nts/cm/cntnts/cntntsView.do?cntntsId=239032&mi=40678"
    private const val health="https://www.nhis.or.kr/lm/lmxsrv/law/lawLinkContentView.do?LINKCODE=c007800000&SEQ=27"
    private const val healthGuide="https://www.nhis.or.kr/static/file/2025CompanyMinwon.pdf"
    val rules=listOf(
        BizObligationRule("withholding-month","원천세 월별 신고·납부","세무","B003","매월 원천징수 의무가 발생한 사업장. 반기 납부 승인 여부를 확인.",withholding,"month10",7),
        BizObligationRule("withholding-half","원천세 반기 신고·납부","세무","B003","반기납부 승인 등 적용 요건을 실제 확인한 원천징수의무자. 월별 일정과 중복 선택하지 마십시오.",withholding,"half10"),
        BizObligationRule("vat-general","일반과세자 부가세 확정","세무","B007","일반과세자 확정 신고 대상. 예정신고·예정고지·폐업 등의 별도 기한은 확인 필요.",vat,"half25"),
        BizObligationRule("vat-simple","간이과세자 부가세 확정","세무","B007","간이과세자 연간 확정 신고 대상. 유형 전환 등 예외는 별도 확인.",vat,"jan25"),
        BizObligationRule("income-ordinary","종합소득세 일반 확정 신고","세무","B008","해당 귀속연도 종합소득 신고 대상. 성실신고확인 대상은 별도 선택.",income,"mayEnd",30),
        BizObligationRule("income-faithful","종합소득세 성실신고확인","세무","B008","성실신고확인서 제출 대상이라고 확인한 경우. 일반 일정과 중복 선택하지 마십시오.",income,"junEnd",30),
        BizObligationRule("corporate","법인세 확정 신고","세무","B009","일반 법인세 확정 신고 대상. 실제 사업연도 종료월과 특례·연장 여부 확인.",corporate,"fiscal3",30),
        BizObligationRule("annual-wages","근로·퇴직·사업소득 지급명세서","세무","B004","전년 지급분 중 연간 지급명세서 제출이 필요한 소득을 지급한 사업장. 면제 여부 확인.",incomeData,"mar10"),
        BizObligationRule("annual-other","이자·배당 등 연간 지급명세서","세무","B004","전년 해당 소득을 지급한 사업장. 소득 분류 및 제출 면제 여부 확인.",incomeData,"febEnd"),
        BizObligationRule("daily-wages","일용근로소득 지급명세서","세무","B005","직전 달 일용근로소득 지급 내역이 있고 제출 대상인지 확인.",incomeData,"monthEnd",7),
        BizObligationRule("business-income","간이지급명세서(거주자 사업소득)","세무","B004","직전 달 해당 원천징수 대상 사업소득 지급 내역 확인.",incomeData,"monthEnd",7),
        BizObligationRule("employment-simple","간이지급명세서(근로소득)","세무","B004","2026년 하반기 지급분과 2027년 이후 지급분의 제출주기 변경 안내를 확인. 실제 지급·의제 시기 및 시행 여부 대조.",employmentData,"employment2027",7),
        BizObligationRule("health-premium","직장 건강보험료 납부·고지 대조","노무","B038","직장가입자 보험료 납부 사업장. 공단 고지서의 금액·실제 납부기한을 확인.",health,"month10",7),
        BizObligationRule("health-payroll","건강보험 보수총액 통보","노무","B044","직장 건강보험 전년도 보수총액 통보 대상 사업장. 공단 안내에서 제외·별도 처리 여부 확인.",healthGuide,"mar10")
    )
    fun candidates(month:YearMonth,fiscalCloseMonth:Int?=null):List<BizObligationCandidate>{
        if(month.year!=rulesYear)return emptyList()
        fun c(r:BizObligationRule,day:Int,period:String)=BizObligationCandidate(r,period,month.atDay(day))
        val prev=month.minusMonths(1)
        val prevYear=(month.year-1).toString()
        val halfPeriod=if(month.monthValue==1)"${month.year-1}-H2" else "${month.year}-H1"
        return rules.mapNotNull{r->
            when(r.pattern){
                "month10"->c(r,10,prev.toString())
                "monthEnd"->c(r,month.lengthOfMonth(),prev.toString())
                "half10"->if(month.monthValue in listOf(1,7))c(r,10,halfPeriod) else null
                "half25"->if(month.monthValue in listOf(1,7))c(r,25,halfPeriod) else null
                "jan25"->if(month.monthValue==1)c(r,25,prevYear) else null
                "mayEnd"->if(month.monthValue==5)c(r,month.lengthOfMonth(),prevYear) else null
                "junEnd"->if(month.monthValue==6)c(r,month.lengthOfMonth(),prevYear) else null
                "mar10"->if(month.monthValue==3)c(r,10,prevYear) else null
                "febEnd"->if(month.monthValue==2)c(r,month.lengthOfMonth(),prevYear) else null
                "fiscal3"->if(fiscalCloseMonth!=null&&fiscalCloseMonth in 1..12&&month.minusMonths(3).monthValue==fiscalCloseMonth)c(r,month.lengthOfMonth(),month.minusMonths(3).toString()) else null
                "employment2027"->c(r,month.lengthOfMonth(),if(month.monthValue==1)halfPeriod else prev.toString())
                else->error("알 수 없는 일정 기준")
            }
        }.sortedWith(compareBy<BizObligationCandidate>{it.nominal}.thenBy{it.rule.title})
    }
    fun officialSource(url:String)=rules.any{it.sourceUrl==url}
    fun register(candidate:BizObligationCandidate,actualDate:String,sourceNote:String,confirmed:Boolean):BizScheduleEvent{
        require(confirmed&&BizCommon.validDate(actualDate)&&sourceNote.isNotBlank()&&sourceNote.length<=140){"적용 여부와 공식 기한·근거를 직접 확인하십시오."}
        require(candidate.rule in rules&&candidate.nominal.year==rulesYear)
        val date=LocalDate.parse(actualDate)
        require(date.year in rulesYear-1..rulesYear+1){"등록 대상 연도 확인 필요"}
        return BizScheduleEvent(id=candidate.id,title=candidate.rule.title+" ("+candidate.period+")",category=candidate.rule.category,
            date=date.toString(),taskId=candidate.rule.taskId,source="2027 기준일 "+candidate.nominal+" / 대상 "+candidate.period+" / 사용자 확인: "+sourceNote.trim(),
            sourceUrl=candidate.rule.sourceUrl,preparationDays=candidate.rule.preparationDays).also(BizOperations::validateEvent)
    }
}
