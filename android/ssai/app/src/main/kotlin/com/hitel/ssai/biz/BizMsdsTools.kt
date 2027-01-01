package com.hitel.ssai.biz
import com.google.gson.JsonObject

internal data class BizMsdsIndex(val product:String="",val cas:String="",val supplier:String="",val revision:String="",val evidenceId:String="",val evidenceHash:String="",val publicEntry:BizMsdsEntry?=null,val confirmed:Boolean=false)
internal data class BizMsdsDiffRecord(val oldId:String,val newId:String,val oldHash:String,val newHash:String,val removed:Int,val added:Int,val oldLines:Int,val newLines:Int,val orderChanged:Boolean)
internal data class BizMsdsCaseData(val index:BizMsdsIndex=BizMsdsIndex(),val diff:BizMsdsDiffRecord?=null)
internal object BizMsdsTools{
    val handlers=setOf("msds_index","msds_compare")
    fun index(r:BizRecord,c:BizContext,d:BizMsdsIndex):Map<String,Any>{
        require(d.confirmed&&d.product.isNotBlank()&&d.supplier.isNotBlank()&&BizKoshaMsds.validCas(d.cas)&&BizCommon.validDate(d.revision)){"제품·공급자·CAS·개정일을 확인하십시오."}
        val e=c.evidence.singleOrNull{it.caseId==r.id&&it.id==d.evidenceId&&it.sha256==d.evidenceHash}?:error("공급자 원본 증빙이 누락 또는 변경되었습니다.")
        val public=d.publicEntry?.takeIf{it.cas==d.cas}
        return mapOf("cas" to d.cas,"supplier_revision_date" to d.revision,"original_ref" to e.id,
            "public_reference_found" to (public!=null),"public_reference_id" to public?.chemId.orEmpty(),
            "supplier_authenticity_verified" to false,"hazard_assessment_verified" to false)
    }
    fun recordDiff(r:BizRecord,c:BizContext,oldId:String,newId:String,d:BizPdfTextDiff):BizMsdsDiffRecord{
        require(oldId!=newId)
        val old=c.evidence.single{it.caseId==r.id&&it.id==oldId};val new=c.evidence.single{it.caseId==r.id&&it.id==newId}
        return BizMsdsDiffRecord(oldId,newId,old.sha256,new.sha256,d.removed.size,d.added.size,d.oldLineCount,d.newLineCount,d.orderChanged)
    }
    fun summary(r:BizRecord,c:BizContext,d:BizMsdsDiffRecord):Map<String,Any>{
        require(d.oldId!=d.newId&&c.evidence.any{it.caseId==r.id&&it.id==d.oldId&&it.sha256==d.oldHash}&&c.evidence.any{it.caseId==r.id&&it.id==d.newId&&it.sha256==d.newHash}){"첨부 개정본이 삭제 또는 변경되었습니다. 다시 비교하십시오."}
        return mapOf("old_line_count" to d.oldLines,"new_line_count" to d.newLines,"removed_candidates" to d.removed,"added_candidates" to d.added,
            "order_changed" to d.orderChanged,"text_only" to true,"hazard_change_verified" to false)
    }
    fun invoke(t:BizTask,r:BizRecord,n:String,a:JsonObject,c:BizContext):Triple<String,String,Any?>{
        fun blocked()=Triple<String,String,Any?>("blocked","현재 업무의 확인된 공급자 원문만 허용합니다.",null)
        if(t.id!=r.taskId||n !in handlers||n !in t.allowed_tools||a.get("case_ref")?.asString!=r.id)return blocked()
        val d=r.msdsData?:return Triple("needs_input","MSDS 원본 연결 또는 PDF 비교를 먼저 수행하십시오.",null)
        return runCatching{
            val data=when(n){
                "msds_index"->{if(a.getAsJsonArray("product_refs").map{it.asString}!=listOf(r.id)||a.getAsJsonArray("source_refs").map{it.asString}!=listOf(d.index.evidenceId))return blocked();index(r,c,d.index)}
                "msds_compare"->{val diff=d.diff?:return Triple("needs_input","저장된 PDF 비교 결과가 없습니다.",null);if(a.getAsJsonArray("msds_refs").map{it.asString}!=listOf(diff.oldId,diff.newId))return blocked();summary(r,c,diff)}
                else->return blocked()
            }
            Triple<String,String,Any?>("needs_review","사용자 연결 공급자 자료 및 텍스트 대조 기록입니다. 실제 물질 위험성·안전 적합성은 확인하지 않았습니다.",data)
        }.getOrElse{Triple("needs_input",it.message?:"MSDS 자료 확인 필요",null)}
    }
}
