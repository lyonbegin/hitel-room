package com.hitel.ssai.biz

import com.google.gson.Gson
import com.google.gson.JsonObject
import java.security.MessageDigest

/** A local draft acknowledgement, NEVER an authorization to submit, pay or send. */
internal data class BizDraftReview(val digest:String,val reviewedAt:Long,val expiresAt:Long)
internal object BizReview {
    const val scope = "internal_draft_review"
    const val lifetime = 60L*60*1000
    fun digest(record:BizRecord,context:BizContext):String {
        // Include all material case fields and sorted evidence metadata; exclude transcript,
        // save timestamp and the acknowledgement itself. No content is sent to a server.
        val material=record.copy(values=record.values.toSortedMap(), updated=0, history=null, draftReview=null, receipts=null, portalTransfer=null, portalTransfers=null, portalReviewPlan=null, portalVariants=null, localPreparation=null, permitCaseRouteReview=null, formInputs=record.formInputs?.toSortedMap())
        val profile=context.profile?.takeIf{it.id==record.businessRef}
        val evidence=context.evidence.filter{it.caseId==record.id}.sortedBy{it.id}
        val json=Gson().toJson(listOf(material,profile,evidence))
        return MessageDigest.getInstance("SHA-256").digest(json.toByteArray(Charsets.UTF_8)).joinToString(""){"%02x".format(it)}
    }
    fun acknowledge(task:BizTask,record:BizRecord,context:BizContext,now:Long=System.currentTimeMillis()):BizDraftReview {
        require(task.id==record.taskId)
        require(BizCaseInputLinks.stale(record,task,context.profile).isEmpty()){"연결 자료 원본이 변경되었습니다. 다시 불러오거나 직접 확인하십시오."}
        require(record.draft.isNotBlank()){"검토할 문서를 먼저 작성해 주세요."}
        require(BizTools.missing(task,record).isEmpty()){"준비 자료 후보의 미기재 항목을 먼저 확인해 주세요."}
        require(record.businessRef!=null && record.businessRef==context.profile?.id){"사업장을 먼저 연결해 주세요."}
        return BizDraftReview(digest(record,context),now,now+lifetime)
    }
    fun status(record:BizRecord,context:BizContext,now:Long=System.currentTimeMillis()):String {
        val review=record.draftReview?:return "not_reviewed"
        if(review.expiresAt-review.reviewedAt!=lifetime || now<review.reviewedAt || now>=review.expiresAt)return "expired"
        if(record.businessRef==null || record.businessRef!=context.profile?.id || review.digest!=digest(record,context))return "changed"
        return "local_reviewed"
    }
    fun invoke(record:BizRecord,name:String,args:JsonObject,context:BizContext):Triple<String,String,Any?>{
        fun block(message:String)=Triple<String,String,Any?>("blocked",message,null)
        if(args.get("case_ref").asString!=record.id)return block("업무 참조 불일치")
        when(name){
            "approval_request"->{
                if(args.get("action_ref").asString!=scope || args.getAsJsonArray("artifact_refs").map{it.asString}!=listOf(record.id))
                    return block("외부 실행 승인 및 다른 문서 접근은 허용하지 않습니다.")
            }
            "review_gate"->{
                if(args.get("review_kind").asString!=scope || args.get("artifact_ref").asString!=record.id)
                    return block("내부 문서 검토만 조회할 수 있습니다.")
            }
            else->return block("미등록 검토 도구")
        }
        return Triple("needs_review","사용자 기기에서 기록한 내부 초안 검토 상태입니다. 외부 실행 권한·법적 심사·신고 완료를 뜻하지 않습니다.",
            mapOf("local_review_state" to status(record,context),"external_approval" to false,"external_execution" to false))
    }
}
