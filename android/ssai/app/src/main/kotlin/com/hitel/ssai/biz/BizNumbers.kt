package com.hitel.ssai.biz

import com.google.gson.JsonObject
import java.time.LocalDate
import java.time.YearMonth

/** The raw tables remain in the encrypted case record. Only aggregate tool results go to AI. */
internal data class BizLocalData(val period:String="",val rows:String="",val matches:String="",val importProof:BizLocalImportProof?=null)
internal object BizNumbers {
    val handlers=setOf("tax_import","tax_classify","tax_reconcile","tax_ledger",
        "worker_record","payroll_compute","payroll_reconcile","payroll_docs","insurance_reconcile")
    const val taxHeader="id\tdate\ttype\tnet\tvat"
    const val payHeader="id\tbase\tallowance\tdeduction"
    const val insuranceHeader="id\tinsurance\tpayroll_employee\tledger_employer\tbill_employee\tbill_employer"
    const val matchHeader="id\tamount"
    private const val maxChars=200000
    private const val maxRows=2000
    private const val maxWon=1000000000000L
    fun mode(task:BizTask):String?=when {
        task.id=="B038"&&"insurance_reconcile" in task.allowed_tools -> "insurance"
        "tax_import" in task.allowed_tools || "tax_ledger" in task.allowed_tools || (task.id=="B013"&&"tax_reconcile" in task.allowed_tools) -> "tax"
        "payroll_compute" in task.allowed_tools || "payroll_docs" in task.allowed_tools || "payroll_reconcile" in task.allowed_tools -> "payroll"
        else -> null
    }
    fun supports(task:BizTask,name:String)=when{
        name=="insurance_reconcile"->mode(task)=="insurance"
        name.startsWith("tax_")->mode(task)=="tax"
        name=="worker_record"||name.startsWith("payroll_")->mode(task)=="payroll"
        else->false
    }
    private fun period(data:BizLocalData):YearMonth {
        require(data.period.matches(Regex("[0-9]{4}-(0[1-9]|1[0-2])"))){"기간은 YYYY-MM으로 입력해 주세요."}
        return YearMonth.parse(data.period)
    }
    private fun lines(text:String,header:String):List<List<String>> {
        require(text.length<=maxChars){"표의 크기가 제한을 초과했습니다."}
        val rows=text.removePrefix("\uFEFF").lineSequence().filter{it.isNotBlank()}.toList()
        require(rows.firstOrNull()==header){"표의 첫 줄(열 이름)을 확인해 주세요."}
        require(rows.size in 2..maxRows+1){"데이터는 1~2000행까지 입력해 주세요."}
        val seen=mutableSetOf<String>()
        return rows.drop(1).mapIndexed{i,line->
            val fields=line.split('\t').map{it.trim()}
            require(fields.size==header.split('\t').size){"행 ${i+2}: 열 개수가 맞지 않습니다."}
            require(fields[0].matches(Regex("[A-Za-z0-9_-]{1,64}"))){"행 ${i+2}: 내부 ID 형식이 올바르지 않습니다."}
            require(seen.add(fields[0])){"행 ${i+2}: 중복 ID가 있습니다."}
            fields
        }
    }
    private fun won(text:String):Long {
        // Integer KRW only; no implicit rounding, negative credits, decimal or currency conversion.
        require(text.matches(Regex("[0-9]{1,13}"))){"금액은 쉼표 없는 0 이상의 원 단위 정수여야 합니다."}
        return text.toLong().also{require(it<=maxWon){"금액이 허용 범위를 초과했습니다."}}
    }
    internal data class Trade(val id:String,val date:LocalDate,val type:String,val net:Long,val vat:Long){
        val gross get()=net+vat
    }
    internal data class Pay(val id:String,val base:Long,val allowance:Long,val deduction:Long){
        val gross get()=base+allowance
        val net get()=gross-deduction
    }
    internal data class Match(val matched:Int,val missing:Int,val extra:Int,val different:Int){
        val clean get()=missing==0&&extra==0&&different==0
        fun summary()=mapOf("matched" to matched,"missing" to missing,"extra" to extra,"different" to different,"all_match" to clean)
    }
    fun trades(data:BizLocalData):List<Trade>{
        val month=period(data)
        return lines(data.rows,taxHeader).map{f->
            require(f[1].matches(Regex("[0-9]{4}-[0-9]{2}-[0-9]{2}"))){"거래일은 YYYY-MM-DD 형식이어야 합니다."}
            val date=runCatching{LocalDate.parse(f[1])}.getOrElse{throw IllegalArgumentException("유효하지 않은 거래일입니다.")}
            require(YearMonth.from(date)==month){"선택한 월 이외의 거래가 있습니다."}
            require(f[2] in setOf("매출","매입")){"type은 매출 또는 매입이어야 합니다."}
            val trade=Trade(f[0],date,f[2],won(f[3]),won(f[4]))
            require(trade.gross>0){"0원 거래는 별도로 확인해 주세요."}
            trade
        }
    }
    fun payroll(data:BizLocalData):List<Pay>{
        period(data)
        return lines(data.rows,payHeader).map{f->
            val p=Pay(f[0],won(f[1]),won(f[2]),won(f[3]))
            require(p.net>=0){"공제액이 지급 총액보다 큰 행이 있습니다."}
            p
        }
    }
    fun compare(expected:Map<String,Long>,data:BizLocalData):Match{
        val actual=lines(data.matches,matchHeader).associate{it[0] to won(it[1])}
        return Match(expected.count{(id,amount)->actual[id]==amount},
            expected.keys.count{it !in actual},actual.keys.count{it !in expected},
            expected.count{(id,amount)->id in actual&&actual[id]!=amount})
    }
    fun tradeTotals(rows:List<Trade>):Map<String,Any>{
        val sale=rows.filter{it.type=="매출"};val buy=rows.filter{it.type=="매입"}
        return mapOf("rows" to rows.size,"sales_count" to sale.size,"purchase_count" to buy.size,
            "sales_net" to sale.sumOf{it.net},"sales_vat_recorded" to sale.sumOf{it.vat},"sales_gross" to sale.sumOf{it.gross},
            "purchase_net" to buy.sumOf{it.net},"purchase_vat_recorded" to buy.sumOf{it.vat},"purchase_gross" to buy.sumOf{it.gross})
    }
    internal data class InsuranceRow(val id:String,val insurance:String,val employee:Long,val employer:Long,val billEmployee:Long,val billEmployer:Long){
        val consistent get()=employee==billEmployee&&employer==billEmployer
    }
    fun insurance(data:BizLocalData):List<InsuranceRow>{
        period(data)
        require(data.matches.isBlank()){"보험료 대조는 기초 표의 양쪽 금액을 사용합니다. 별도 대조표는 비워 주세요."}
        return lines(data.rows,insuranceHeader).map{f->
            require(f[1] in listOf("국민연금","건강보험","장기요양보험","고용보험","산재보험")){"보험 종류를 확인해 주세요."}
            InsuranceRow(f[0],f[1],won(f[2]),won(f[3]),won(f[4]),won(f[5]))
        }
    }
    fun insuranceTotals(rows:List<InsuranceRow>):Map<String,Any> = mapOf(
        "rows" to rows.size,"matched" to rows.count{it.consistent},"different" to rows.count{!it.consistent},
        "by_insurance" to rows.groupBy{it.insurance}.mapValues{(_,items)->mapOf(
            "payroll_employee" to items.sumOf{it.employee},"ledger_employer" to items.sumOf{it.employer},
            "bill_employee" to items.sumOf{it.billEmployee},"bill_employer" to items.sumOf{it.billEmployer},
            "employee_difference" to items.sumOf{it.billEmployee-it.employee},"employer_difference" to items.sumOf{it.billEmployer-it.employer},
            "different_rows" to items.count{!it.consistent})})
    fun payTotals(rows:List<Pay>):Map<String,Any> = mapOf("workers" to rows.size,
        "base_total" to rows.sumOf{it.base},"allowance_total" to rows.sumOf{it.allowance},
        "gross_total" to rows.sumOf{it.gross},"deduction_total" to rows.sumOf{it.deduction},"net_total" to rows.sumOf{it.net})

    /** Local report includes input rows; it is not included in the API input or tool output. */
    fun report(task:BizTask,data:BizLocalData):String=buildString{
        appendLine("[내부 검토용 — 법정 신고서·임금명세서·납부확인서 아님]")
        appendLine("업무: "+task.name);appendLine("기간: "+period(data));appendLine("단위: KRW")
        if(mode(task)=="insurance"){
            val rows=insurance(data)
            appendLine("ID\t보험\t급여 근로자분\t장부 사업주분\t고지 근로자분\t고지 사업주분\t근로자 차이\t사업주 차이")
            rows.forEach{appendLine("${it.id}\t${it.insurance}\t${it.employee}\t${it.employer}\t${it.billEmployee}\t${it.billEmployer}\t${it.billEmployee-it.employee}\t${it.billEmployer-it.employer}")}
            insuranceTotals(rows).forEach{(k,v)->appendLine("$k: $v")}
            appendLine("사용자 입력 고지·장부 값 대사만 수행. 보험료율·부과 적정성·실제 고지서·납부는 확인하지 않았습니다.")
            return@buildString
        }
        val expected=when(mode(task)){
            "tax"->{
                val list=trades(data);appendLine("거래 ID\t거래일\t구분\t공급가액\t기록 세액\t합계")
                list.forEach{appendLine("${it.id}\t${it.date}\t${it.type}\t${it.net}\t${it.vat}\t${it.gross}")}
                tradeTotals(list).forEach{(k,v)->appendLine("$k: $v")}
                list.associate{it.id to it.gross}
            }
            "payroll"->{
                val list=payroll(data);appendLine("내부 직원 ID\t기본급\t수당\t총급여\t확정 공제\t차인지급액")
                list.forEach{appendLine("${it.id}\t${it.base}\t${it.allowance}\t${it.gross}\t${it.deduction}\t${it.net}")}
                payTotals(list).forEach{(k,v)->appendLine("$k: $v")}
                list.associate{it.id to it.net}
            }
            else->error("지원하지 않는 업무")
        }
        if(data.matches.isBlank())appendLine("대조: 별도 대조자료 없음(미확인)")
        else compare(expected,data).let{appendLine("대조: 일치 ${it.matched}, 누락 ${it.missing}, 추가 ${it.extra}, 금액불일치 ${it.different}")}
        appendLine("사용자 입력 금액의 산술 합계·ID 대조만 수행. 원천증빙·과세유형·공제·보험·근로조건·법정서식은 미검증. 실제 지급 또는 제출 없음.")
    }
    fun invoke(task:BizTask,record:BizRecord,name:String,args:JsonObject,context:BizContext=BizContext()):Triple<String,String,Any?> {
        val d=record.localData?:BizLocalData()
        fun blocked(message:String)=Triple<String,String,Any?>("blocked",message,null)
        fun needs(message:String)=Triple<String,String,Any?>("needs_input",message,null)
        fun out(message:String,value:Any)=Triple<String,String,Any?>("needs_review",message,value)
        fun arg(k:String)=args.get(k).asString
        fun refs(k:String)=args.getAsJsonArray(k).map{it.asString}==listOf(record.id)
        if(name !in task.allowed_tools || name !in handlers || !supports(task,name))return blocked("업무에서 허용되지 않은 도구")
        if(arg("case_ref")!=record.id)return blocked("업무 참조 불일치")
        val referenceOk=when(name){
            "tax_import"->refs("source_refs")&&arg("period")==d.period
            "tax_classify"->refs("transaction_refs")&&arg("rule_set_ref")=="user_provided"
            "tax_reconcile"->refs("record_refs")&&arg("period")==d.period
            "tax_ledger"->arg("classification_ref")==record.id&&arg("ledger_kind")=="monthly_internal"&&
                arg("reconciliation_ref")==(if(d.matches.isBlank())"none" else record.id)
            "worker_record"->refs("worker_refs")&&refs("source_refs")
            "payroll_compute"->arg("worker_data_ref")==record.id&&arg("period")==d.period&&
                arg("rule_set_ref")=="user_provided"&&arg("pay_kind")=="explicit_amounts"
            "payroll_reconcile"->arg("payroll_ref")==record.id&&refs("payment_refs")
            "insurance_reconcile"->arg("payroll_ref")==record.id&&refs("bill_refs")
            "payroll_docs"->arg("payroll_ref")==record.id&&arg("document_kind")=="internal_payroll"
            else->false
        }
        if(!referenceOk)return blocked("현재 업무의 저장 자료·기간·처리 유형만 허용됩니다.")
        if(d.importProof!=null&&(record.businessRef!=context.profile?.id||!BizNumbersIntake.valid(task,context.profile,d)))return needs("연결된 사업장 자료가 변경되었습니다. 다시 가져오거나 수동 자료로 직접 확인하십시오.")
        if(d.rows.isBlank()||d.period.isBlank())return needs("기기 안에 표와 기간을 먼저 입력해 주세요.")
        return try{
            val message="입력된 표의 산술 처리만 완료. 실제 원천증빙·법정 세액·급여 적정성·접수·납부는 미검증."
            when(name){
                "insurance_reconcile"->out("기록된 고지·급여·사업주 부담 금액을 보험별로 대조했습니다. 실제 고지 및 납부 확인은 아닙니다.",insuranceTotals(insurance(d))+mapOf("period" to d.period,"reconciliation_ref" to record.id))
                "tax_import","tax_classify","tax_ledger"->{
                    if(mode(task)!="tax")return blocked("세무 표가 아닙니다.")
                    val rows=trades(d)
                    val content=tradeTotals(rows)+mapOf("ledger_ref" to record.id,"period" to d.period)+
                        (if(name=="tax_ledger"&&d.matches.isNotBlank())mapOf("reconciliation" to compare(rows.associate{it.id to it.gross},d).summary())else emptyMap())
                    out(message,content)
                }
                "tax_reconcile"->if(d.matches.isBlank())needs("대조표를 먼저 입력해 주세요.") else
                    out(message,compare(trades(d).associate{it.id to it.gross},d).summary())
                "worker_record","payroll_compute","payroll_docs"->{
                    if(mode(task)!="payroll")return blocked("급여 표가 아닙니다.")
                    val rows=payroll(d)
                    out(message,payTotals(rows)+mapOf("payroll_ref" to record.id,"period" to d.period))
                }
                "payroll_reconcile"->if(d.matches.isBlank())needs("실제 지급 확인 금액을 입력해 주세요.") else
                    out(message,compare(payroll(d).associate{it.id to it.net},d).summary())
                else->blocked("미구현")
            }
        }catch(e:IllegalArgumentException){needs(e.message?:"표 형식을 확인해 주세요.")}
    }
}

