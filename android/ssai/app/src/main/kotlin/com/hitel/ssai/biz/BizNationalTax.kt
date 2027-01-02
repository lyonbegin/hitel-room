package com.hitel.ssai.biz

import com.google.gson.JsonObject

/**
 * Verified rate tables scoped to 2026 and 2027. No automatic determination of residency,
 * taxable income, corporate classification, credits, penalties or local tax.
 * Money is KRW; fractions are truncated only for this internal estimate.
 */
internal data class BizNationalTaxData(
    val kind:String="",val period:String="",val basis:String="",val priorBasis:String="",
    val credit:String="",val penalty:String="",val prepaid:String="",val localAmount:String="",
    val withholdingRows:String="",val confirmed:Boolean=false,val sourceNote:String="",val businessRef:String="",val basisDetail:BizTaxBasisData?=null
)
internal object BizNationalTax {
    const val rule="kr_national_tax_2026_review_v1"
    const val rule2027="kr_national_tax_2027_review_v1"
    const val income2027="https://www.law.go.kr/LSW/lsLinkCommonInfo.do?lsJoLnkSeq=1029625599"
    const val corp2027="https://www.law.go.kr/LSW/lsLinkCommonInfo.do?chrClsCd=010202&lsJoLnkSeq=1029618501"
    const val localIncome2027="https://www.law.go.kr/LSW/lsLinkCommonInfo.do?lsJoLnkSeq=1021850161"
    const val localCorp2027="https://www.law.go.kr/LSW/lsLinkCommonInfo.do?chrClsCd=010202&lsJoLnkSeq=1031177393"
    fun ruleFor(d:BizNationalTaxData)=if(d.kind!=withholding&&d.period=="2027")rule2027 else rule
    const val incomeSource="https://www.law.go.kr/LSW/lsLinkCommonInfo.do?chrClsCd=010202&lsJoLnkSeq=1019372661"
    const val incomeNts="https://www.nts.go.kr/nts/cm/cntnts/cntntsView.do?cntntsId=7667&mi=2226"
    const val corpSource="https://www.nts.go.kr/nts/cm/cntnts/cntntsView.do?cntntsId=7746&mi=2220"
    const val personal="income_resident";const val corporate="corporate_ordinary";const val smallCorp="corporate_special_small"
    const val withholding="withholding_confirmed"
    val kinds=mapOf(personal to "거주자 종합소득 기본세율",corporate to "일반 영리법인 기본세율",smallCorp to "법정 소규모법인 세율",withholding to "원천세 확인금액 집계")
    val taxTasks=setOf("B003","B008","B009","B010","B017","B024","B025")
    fun allowed(t:BizTask)=when(t.id){
        "B003"->listOf(withholding)
        "B008","B017","B025"->listOf(personal)
        "B009"->listOf(corporate,smallCorp)
        "B010","B024"->listOf(personal,corporate,smallCorp)
        else->emptyList()
    }
    fun supports(t:BizTask,n:String)=n=="tax_compute"&&n in t.allowed_tools&&t.id in taxTasks
    private data class Tier(val ceiling:Long,val percent:Int)
    private val income=listOf(Tier(14_000_000,6),Tier(50_000_000,15),Tier(88_000_000,24),Tier(150_000_000,35),Tier(300_000_000,38),Tier(500_000_000,40),Tier(1_000_000_000,42),Tier(Long.MAX_VALUE,45))
    private val corp=listOf(Tier(200_000_000,10),Tier(20_000_000_000,20),Tier(300_000_000_000,22),Tier(Long.MAX_VALUE,25))
    private val small=listOf(Tier(20_000_000_000,20),Tier(300_000_000_000,22),Tier(Long.MAX_VALUE,25))
    fun source(kind:String,period:String="2026")=when(kind){personal->if(period=="2027")income2027 else incomeSource;corporate,smallCorp->if(period=="2027")corp2027 else corpSource;else->""}
    fun localSource(kind:String)=when(kind){personal->localIncome2027;corporate,smallCorp->localCorp2027;else->""}
    private fun won(s:String):Long {
        require(s.matches(Regex("[0-9]{1,13}"))){"금액은 쉼표 없는 0 이상의 원 단위 정수입니다."}
        return s.toLong().also{require(it<=1_000_000_000_000L){"금액 범위 초과"}}
    }
    fun basic(kind:String,base:Long):Long=rateNumerator(kind,base)/100
    fun localStandard(kind:String,base:Long):Long=rateNumerator(kind,base)/1000
    private fun rateNumerator(kind:String,base:Long):Long{
        require(base in 0..1_000_000_000_000L)
        val tiers=when(kind){personal->income;corporate->corp;smallCorp->small;else->error("지원 세목 아님")}
        var lower=0L;var numerator=0L
        for(t in tiers){
            val taxable=(minOf(base,t.ceiling)-lower).coerceAtLeast(0)
            numerator+=taxable*t.percent
            if(base<=t.ceiling)break
            lower=t.ceiling
        }
        return numerator
    }
    val withholdingHeader="소득구분\t지급액\t확인국세\t확인지방세"
    private val withholdingKinds=setOf("근로","일용","사업","기타","퇴직","연금","이자","배당","기타정산")
    fun withholdingTotals(raw:String):Map<String,Any>{
        require(raw.length<=16000)
        val lines=raw.removePrefix("\uFEFF").lineSequence().filter{it.isNotBlank()}.toList()
        require(lines.firstOrNull()==withholdingHeader&&lines.size in 2..10){"원천세 표의 열 이름과 행 수를 확인하십시오."}
        val seen=mutableSetOf<String>();var gross=0L;var national=0L;var local=0L
        lines.drop(1).forEach{line->
            val f=line.split('\t').map{it.trim()}
            require(f.size==4&&f[0] in withholdingKinds&&seen.add(f[0])){"소득구분을 중복 없이 입력하십시오."}
            val p=won(f[1]);val n=won(f[2]);val l=won(f[3]);require(n+l<=p){"확인 세액이 지급액을 초과합니다."}
            gross+=p;national+=n;local+=l
        }
        return mapOf("categories" to seen.size,"gross_paid" to gross,"confirmed_national_withheld" to national,"confirmed_local_withheld" to local,"sum_confirmed_withheld" to national+local,"withholding_rates_computed" to false)
    }
    fun compute(task:BizTask,d:BizNationalTaxData):Map<String,Any>{
        require(supports(task,"tax_compute")&&d.kind in allowed(task)&&d.confirmed){"세목·입력값을 직접 확인하십시오."}
        require(d.sourceNote.isNotBlank()&&d.sourceNote.length<=300){"자료 출처를 기록하십시오."}
        val common=mapOf("period" to d.period,"tax_kind" to d.kind,"rule" to ruleFor(d),"final_tax_calculated" to false,"filing_verified" to false)
        if(d.kind==withholding){
            require(d.period.matches(Regex("20[0-9]{2}-(0[1-9]|1[0-2])"))){"지급월은 YYYY-MM입니다."}
            return common+withholdingTotals(d.withholdingRows)
        }
        require(d.period in listOf("2026","2027")){"2026·2027년 귀속 또는 해당 연도 1.1 개시 12개월 사업연도만 지원합니다."}
        val base=won(d.basis);val computed=basic(d.kind,base)
        d.basisDetail?.let{require(it.kind==d.kind&&it.period==d.period&&BizTaxBasis.compute(it)==base){"과세표준 준비값이 변경되었습니다."}}
        val localPreview=if(d.period=="2027")mapOf("local_standard_basic_reference" to localStandard(d.kind,base),"local_ordinance_verified" to false) else emptyMap<String,Any>()
        if(task.id=="B010"){
            val prior=basic(d.kind,won(d.priorBasis))
            return common+localPreview+mapOf("original_basic_national_tax" to prior,"revised_basic_national_tax" to computed,"basic_tax_difference" to computed-prior,"refund_entitlement_verified" to false)
        }
        val credit=won(d.credit);val penalty=won(d.penalty);val prepaid=won(d.prepaid);val local=won(d.localAmount)
        require(credit<=computed){"공제·감면 합계가 기본 산출세액보다 큽니다. 환급성 공제 등의 특례는 별도 검토하십시오."}
        val after=computed-credit+penalty
        return common+localPreview+mapOf("taxable_base" to base,"basic_national_tax" to computed,"confirmed_credit" to credit,
            "confirmed_penalty" to penalty,"confirmed_prepaid" to prepaid,"national_balance_estimate" to after-prepaid,
            "user_entered_local_amount" to local,"combined_estimate" to after-prepaid+local,
            "credit_eligibility_verified" to false,"local_tax_computed" to false)
    }
    fun invoke(t:BizTask,r:BizRecord,a:JsonObject,c:BizContext):Triple<String,String,Any?>{
        if(t.id!=r.taskId||!supports(t,"tax_compute")||a.get("case_ref")?.asString!=r.id||a.get("ledger_ref")?.asString!=r.id||
            a.get("rule_set_ref")?.asString !in setOf(rule,rule2027))return Triple("blocked","현재 업무의 확인 자료 및 지원 연도 규칙만 허용합니다.",null)
        if(r.businessRef==null||r.businessRef!=c.profile?.id)return Triple("needs_input","사업장을 먼저 연결하십시오.",null)
        val d=r.nationalTaxData?:return Triple("needs_input","세액 계산표에 입력하고 확인하십시오.",null)
        if(d.businessRef!=r.businessRef)return Triple("needs_input","현재 사업장의 자료를 다시 확인하십시오.",null)
        if(a.get("rule_set_ref")?.asString!=ruleFor(d)||a.get("tax_kind")?.asString!=d.kind||a.get("period")?.asString!=d.period)return Triple("blocked","확인한 세목·기간과 일치하지 않습니다.",null)
        return runCatching{Triple<String,String,Any?>("needs_review","지원 연도 기본세율 또는 확인된 원천세의 내부 산술 결과입니다. 과세표준·공제·지방세·최종 신고는 별도 검토.",compute(t,d))}
            .getOrElse{Triple("needs_input",it.message?:"계산 입력 확인 필요",null)}
    }
}
