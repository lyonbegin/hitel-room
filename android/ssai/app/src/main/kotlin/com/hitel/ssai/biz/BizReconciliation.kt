package com.hitel.ssai.biz

import com.google.gson.JsonObject

/** User-confirmed source tables only. Raw IDs and clauses remain in encrypted local storage. */
internal data class BizReconcileData(
    val period:String="", val taxComparison:String="", val taxBills:String="",
    val oldClauses:String="", val newClauses:String=""
)
internal object BizReconciliation {
    val handlers=setOf("tax_compare","tax_bill_match","contract_compare")
    const val compareHeader="id\toriginal\tcorrected"
    const val billHeader="id\tfiled\tbilled\tpaid"
    const val clauseHeader="id\tclause"
    private const val limit=200000
    fun enabled(t:BizTask)=t.allowed_tools.any{it in handlers}
    private fun period(d:BizReconcileData):String {
        require(d.period.matches(Regex("20[0-9]{2}-(0[1-9]|1[0-2]|H[12])|20[0-9]{2}"))){"기간은 YYYY, YYYY-MM 또는 YYYY-H1/H2로 입력하십시오."}
        return d.period
    }
    private fun rows(text:String,header:String):List<List<String>> {
        require(text.length<=limit){"표가 너무 큽니다."}
        val lines=text.removePrefix("\uFEFF").lineSequence().filter{it.isNotBlank()}.toList()
        require(lines.firstOrNull()==header){"첫 줄의 열 이름을 확인하십시오."}
        require(lines.size in 2..1001){"자료는 1~1000행까지 입력하십시오."}
        val seen=mutableSetOf<String>()
        return lines.drop(1).mapIndexed{i,line->
            val parts=line.split('\t')
            require(parts.size==header.split('\t').size){"행 "+(i+2)+": 열 개수 오류"}
            require(parts[0].matches(Regex("[A-Za-z0-9_.-]{1,64}"))){"행 "+(i+2)+": 식별자 오류"}
            require(seen.add(parts[0])){"행 "+(i+2)+": 중복 식별자"}
            parts
        }
    }
    private fun amount(s:String,signed:Boolean=false):Long {
        require(s.matches(Regex(if(signed)"-?[0-9]{1,13}" else "[0-9]{1,13}"))){"금액은 원 단위 정수로 입력하십시오."}
        return s.toLong().also{require(it in (if(signed)-1000000000000L else 0L)..1000000000000L){"금액 범위 초과"}}
    }
    data class CompareRow(val id:String,val original:Long,val corrected:Long){val difference get()=corrected-original}
    data class BillRow(val id:String,val filed:Long,val billed:Long,val paid:Long?){
        val filingDifference get()=billed-filed
        val paymentDifference get()=paid?.let{it-billed}
        val matched get()=filingDifference==0L&&paymentDifference==0L
    }
    data class ClauseRow(val id:String,val before:String?,val after:String?){
        val state get()=when { before==null->"추가";after==null->"삭제";before!=after->"변경";else->"동일" }
    }
    fun compare(d:BizReconcileData):List<CompareRow>{
        period(d)
        return rows(d.taxComparison,compareHeader).map{CompareRow(it[0],amount(it[1],true),amount(it[2],true))}
    }
    fun bills(d:BizReconcileData):List<BillRow>{
        period(d)
        return rows(d.taxBills,billHeader).map{BillRow(it[0],amount(it[1]),amount(it[2]),it[3].takeIf{v->v.isNotBlank()}?.let{v->amount(v)})}
    }
    fun clauses(d:BizReconcileData):List<ClauseRow>{
        fun parse(s:String)=rows(s,clauseHeader).associate{r->
            require(r[1].isNotBlank()&&r[1].length<=10000){"빈 조항 또는 조항 길이 초과"}
            r[0] to r[1]
        }
        val before=parse(d.oldClauses);val after=parse(d.newClauses)
        return (before.keys+after.keys).map{ClauseRow(it,before[it],after[it])}
    }
    fun comparisonSummary(d:BizReconcileData):Map<String,Any>{
        val r=compare(d)
        return mapOf("period" to d.period,"rows" to r.size,"original_total" to r.sumOf{it.original},
            "corrected_total" to r.sumOf{it.corrected},"net_difference" to r.sumOf{it.difference},
            "increase_rows" to r.count{it.difference>0},"decrease_rows" to r.count{it.difference<0},
            "unchanged_rows" to r.count{it.difference==0L},"tax_legality_verified" to false)
    }
    fun billSummary(d:BizReconcileData):Map<String,Any>{
        val r=bills(d);val known=r.filter{it.paid!=null}
        return mapOf("period" to d.period,"rows" to r.size,"filed_total" to r.sumOf{it.filed},"billed_total" to r.sumOf{it.billed},
            "known_paid_total" to known.sumOf{it.paid!!},"unknown_payment_rows" to r.size-known.size,
            "filing_mismatch_rows" to r.count{it.filingDifference!=0L},
            "payment_mismatch_rows" to known.count{it.paymentDifference!=0L},
            "matched_rows" to r.count{it.matched},"all_match" to r.all{it.matched},
            "agency_verified" to false,"payment_verified" to false)
    }
    fun clauseSummary(d:BizReconcileData):Map<String,Any>{
        val r=clauses(d);return mapOf("rows" to r.size,"added" to r.count{it.state=="추가"},"removed" to r.count{it.state=="삭제"},
            "changed" to r.count{it.state=="변경"},"unchanged" to r.count{it.state=="동일"},"legal_compliance_verified" to false)
    }
    fun report(name:String,d:BizReconcileData):String=buildString{
        appendLine("[사용자 입력 자료 대조 — 기관 확인·법률 판단 아님]")
        when(name){
            "tax_compare"->{
                appendLine("기간: "+period(d));appendLine("ID\t원신고\t정정안\t정정안-원신고")
                compare(d).forEach{appendLine("${it.id}\t${it.original}\t${it.corrected}\t${it.difference}")}
                comparisonSummary(d).forEach{(k,v)->appendLine("$k: $v")}
                appendLine("차액은 산술 비교이며 실제 환급·추가납부 결정이 아닙니다.")
            }
            "tax_bill_match"->{
                appendLine("기간: "+period(d));appendLine("ID\t신고\t고지\t납부확인 기록\t고지-신고\t납부-고지")
                bills(d).forEach{appendLine("${it.id}\t${it.filed}\t${it.billed}\t${it.paid?:"미확인"}\t${it.filingDifference}\t${it.paymentDifference?:"미확인"}")}
                billSummary(d).forEach{(k,v)->appendLine("$k: $v")}
                appendLine("납부 미확인 값은 0으로 간주하지 않습니다.")
            }
            "contract_compare"->{
                clauses(d).filter{it.state!="동일"}.forEach{appendLine("[${it.id}] ${it.state}\n이전: ${it.before?:"없음"}\n신규: ${it.after?:"없음"}")}
                clauseSummary(d).forEach{(k,v)->appendLine("$k: $v")}
                appendLine("같은 사용자 지정 조항 ID의 문자 비교입니다. 재번호·이동·법적 의미는 별도 검토하십시오.")
            }
            else->error("지원하지 않는 대조")
        }
    }
    fun invoke(t:BizTask,r:BizRecord,n:String,a:JsonObject):Triple<String,String,Any?>{
        fun block()=Triple<String,String,Any?>("blocked","현재 업무의 저장 대조표만 허용합니다.",null)
        fun ref(k:String)=a.get(k)?.asString==r.id
        if(t.id!=r.taskId||n !in handlers||n !in t.allowed_tools||!ref("case_ref"))return block()
        val valid=when(n){
            "tax_compare"->ref("original_return_ref")&&ref("revised_calc_ref")
            "tax_bill_match"->ref("return_ref")&&ref("bill_ref")
            "contract_compare"->a.getAsJsonArray("contract_refs").map{it.asString}==listOf(r.id)&&a.get("criteria_ref")?.asString=="exact_clause_id"
            else->false
        }
        if(!valid)return block()
        val d=r.reconcileData?:return Triple("needs_input","대조 자료를 먼저 입력하십시오.",null)
        return try{
            val data=when(n){"tax_compare"->comparisonSummary(d);"tax_bill_match"->billSummary(d);else->clauseSummary(d)}
            Triple("needs_review","저장된 사용자 입력 자료의 대조 완료. 기관·법적 적합성·실제 납부/환급은 미확인입니다.",data)
        }catch(e:IllegalArgumentException){Triple("needs_input",e.message?:"자료를 확인하십시오.",null)}
    }
}
