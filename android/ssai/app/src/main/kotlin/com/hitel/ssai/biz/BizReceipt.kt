package com.hitel.ssai.biz

import java.security.MessageDigest
import java.util.UUID

/** User-reported external receipt, never an API acknowledgement. */
internal data class BizReceipt(val id:String=UUID.randomUUID().toString(),val businessRef:String,val status:String,
    val portal:String,val receiptRef:String,val date:String,val evidenceId:String,val evidenceSha256:String,
    val draftSha256:String,val recordedAt:Long=System.currentTimeMillis())
internal object BizReceipts {
    val states=listOf("접수 확인","처리 결과 확인","보완 요청 확인","반려 확인","납부 영수증 확인")
    fun draftHash(draft:String)=MessageDigest.getInstance("SHA-256").digest(draft.toByteArray(Charsets.UTF_8)).joinToString(""){"%02x".format(it)}
    fun append(record:BizRecord,context:BizContext,status:String,portal:String,ref:String,date:String,evidenceId:String):BizRecord{
        val profile=context.profile
        require(record.businessRef!=null&&record.businessRef==profile?.id){"연결된 사업장이 필요합니다."}
        require(status in states&&portal.isNotBlank()&&portal.length<=160&&ref.isNotBlank()&&ref.length<=120)
        require(BizCommon.validDate(date)){"처리 확인 날짜를 확인해 주세요."}
        val e=context.evidence.singleOrNull{it.id==evidenceId&&it.caseId==record.id}?:error("현재 업무에 첨부된 증빙이 필요합니다.")
        require(e.sha256.matches(Regex("[0-9a-f]{64}")))
        val receipts=record.receipts.orEmpty()
        require(receipts.size<30){"업무당 기록은 최대 30건입니다."}
        require(receipts.none{it.businessRef==profile!!.id&&it.portal==portal&&it.receiptRef==ref&&it.status==status&&it.evidenceSha256==e.sha256}){"동일한 접수 기록이 있습니다."}
        val row=BizReceipt(businessRef=profile!!.id,status=status,portal=portal,receiptRef=ref,date=date,evidenceId=e.id,evidenceSha256=e.sha256,draftSha256=draftHash(record.draft))
        return record.copy(receipts=receipts+row)
    }
    fun integrity(row:BizReceipt,record:BizRecord,evidence:List<BizEvidence>):String{
        if(row.businessRef!=record.businessRef)return "다른 사업장 기록"
        if(evidence.none{it.caseId==record.id&&it.id==row.evidenceId&&it.sha256==row.evidenceSha256})return "연결 증빙 없음"
        if(row.draftSha256!=draftHash(record.draft))return "접수 기록 당시 초안과 현재 초안 다름"
        return "첨부 메타데이터 일치 · 사용자가 확인한 결과"
    }
}
