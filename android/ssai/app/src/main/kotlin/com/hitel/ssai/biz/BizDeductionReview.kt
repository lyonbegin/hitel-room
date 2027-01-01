package com.hitel.ssai.biz
import com.google.gson.JsonObject
import java.util.UUID

internal data class BizDeductionItem(val id:String=UUID.randomUUID().toString(),val businessRef:String,val kind:String,val label:String,
    val amount:String,val disposition:String,val basis:String,val evidenceId:String="",val evidenceHash:String="")
internal object BizDeductionReview {
    const val rule="user_documented_deduction_review"
    val kinds=listOf("소득공제 후보","세액공제·감면 후보","부가세 매입세액 후보","필요경비 후보")
    val dispositions=listOf("미확인","사용자 적용 확인","사용자 제외 확인")
    val taskIds=setOf("B008","B017","B023","B025")
    fun supports(t:BizTask,n:String)=n=="tax_deduction"&&n in t.allowed_tools&&t.id in taskIds
    fun validate(t:BizTask,r:BizRecord,x:BizDeductionItem){
        require(supports(t,"tax_deduction")&&x.businessRef.isNotBlank()&&x.businessRef==r.businessRef)
        require(x.kind in kinds&&x.disposition in dispositions&&x.label.isNotBlank()&&x.label.length<=120&&x.basis.length<=500)
        if(t.id!="B023")require(x.kind!="부가세 매입세액 후보")
        require(x.amount.matches(Regex("[0-9]{1,13}"))&&x.amount.toLong()<=1_000_000_000_000L)
        if(x.disposition!="미확인")require(x.basis.isNotBlank()&&x.evidenceId.isNotBlank()&&x.evidenceHash.matches(Regex("[0-9a-f]{64}"))){"확인 근거와 현재 업무 증빙을 선택하십시오."}
    }
    fun current(r:BizRecord,x:BizDeductionItem,evidence:List<BizEvidence>)=x.businessRef==r.businessRef&&
        x.disposition!="미확인"&&evidence.any{it.caseId==r.id&&it.id==x.evidenceId&&it.sha256==x.evidenceHash}
    fun summary(t:BizTask,r:BizRecord,c:BizContext):Map<String,Any>{
        require(r.businessRef!=null&&r.businessRef==c.profile?.id)
        val items=r.deductionItems.orEmpty().filter{it.businessRef==r.businessRef}
        require(items.isNotEmpty()&&items.size<=100&&items.map{it.id}.distinct().size==items.size)
        items.forEach{validate(t,r,it)}
        val rows=kinds.map{k->
            val group=items.filter{it.kind==k}
            val accepted=group.filter{it.disposition=="사용자 적용 확인"&&current(r,it,c.evidence)}
            val excluded=group.filter{it.disposition=="사용자 제외 확인"&&current(r,it,c.evidence)}
            mapOf("kind" to k,"candidate_count" to group.size,"user_confirmed_amount" to accepted.sumOf{it.amount.toLong()},
                "user_excluded_amount" to excluded.sumOf{it.amount.toLong()},"unconfirmed_or_changed_count" to group.size-accepted.size-excluded.size)
        }
        return mapOf("by_kind" to rows,"deduction_legality_verified" to false,"final_tax_calculated" to false,"submitted" to false)
    }
    fun invoke(t:BizTask,r:BizRecord,a:JsonObject,c:BizContext):Triple<String,String,Any?>{
        if(!supports(t,"tax_deduction")||t.id!=r.taskId||a.get("case_ref")?.asString!=r.id||a.get("tax_kind")?.asString!=t.id||
            a.get("rule_set_ref")?.asString!=rule||a.getAsJsonArray("transaction_refs").map{it.asString}!=listOf(r.id))return Triple("blocked","현재 업무의 사용자가 확인한 증빙만 허용합니다.",null)
        return runCatching{Triple<String,String,Any?>("needs_review","사용자 판단과 연결 증빙의 일치 상태만 집계합니다. 법정 공제 대상·한도·중복 여부를 확인하지 않았습니다.",summary(t,r,c))}
            .getOrElse{Triple("needs_input",it.message?:"공제 후보를 확인하십시오.",null)}
    }
}
