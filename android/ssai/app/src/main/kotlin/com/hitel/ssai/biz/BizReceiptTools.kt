package com.hitel.ssai.biz

import com.google.gson.JsonObject

/** Read user-reported receipts only. Never turns evidence metadata into verified agency status. */
internal object BizReceiptTools {
    val handlers=setOf("portal_status","payment_status")
    fun invoke(record:BizRecord,name:String,args:JsonObject,context:BizContext):Triple<String,String,Any?>{
        fun blocked(s:String)=Triple<String,String,Any?>("blocked",s,null)
        if(record.businessRef==null||record.businessRef!=context.profile?.id)return blocked("현재 업무의 연결 사업장을 먼저 확인해 주세요.")
        val valid=when(name){
            "portal_status"->args.get("external_action_ref")?.asString==record.id&&args.get("portal_id")?.asString=="local_receipts"
            "payment_status"->args.get("payment_ref")?.asString==record.id
            else->false
        }
        if(args.get("case_ref")?.asString!=record.id||!valid)return blocked("현재 업무의 사용자 확인 기록만 조회할 수 있습니다.")
        val rows=record.receipts.orEmpty().filter{it.businessRef==record.businessRef&&
            (if(name=="payment_status")it.status=="납부 영수증 확인" else it.status!="납부 영수증 확인")}
        val attached=rows.filter{row->context.evidence.any{it.caseId==record.id&&it.id==row.evidenceId&&it.sha256==row.evidenceSha256}}
        val current=attached.filter{it.draftSha256==BizReceipts.draftHash(record.draft)}
        // No receipt numbers, file bytes, names or portal free text are sent to the AI.
        val data=mapOf("record_count" to rows.size,"matching_attachment_count" to attached.size,
            "matching_draft_count" to current.size,"missing_or_changed_attachment_count" to rows.size-attached.size,
            "user_reported_counts" to BizReceipts.states.associateWith{s->current.count{it.status==s}},
            "agency_verified" to false,"payment_verified" to false,"external_status" to "unknown")
        return Triple(if(rows.isEmpty())"needs_input" else "needs_review",
            "사용자가 기록한 처리·납부 증빙의 연결 상태입니다. 기관 접수·수리·납부 여부는 실제 조회하지 않았고 금액도 대조하지 않았습니다.",data)
    }
}
