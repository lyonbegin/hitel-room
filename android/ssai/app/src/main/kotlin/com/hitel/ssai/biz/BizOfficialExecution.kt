package com.hitel.ssai.biz
import com.google.gson.JsonObject

internal data class BizPaymentReconcileData(val expectedEvidenceId:String="",val receiptEvidenceId:String="",val receiptEvidenceHash:String="",val confirmedPaidAmount:String="",val paidDate:String="",val confirmed:Boolean=false)
internal object BizOfficialExecution{
    val handlers=setOf("portal_execute","payment_execute")
    fun reconcile(expected:String,paid:String):Map<String,Any>{
        require(expected.matches(Regex("[0-9]{1,13}"))&&paid.matches(Regex("[0-9]{1,13}"))){"원 단위 금액을 입력하십시오."}
        val a=expected.toLong();val b=paid.toLong()
        require(a in 1..1000000000000L&&b in 0..1000000000000L)
        return mapOf("expected_krw" to a,"recorded_paid_krw" to b,"difference_krw" to b-a,"amount_matches" to (a==b),"bank_verified" to false)
    }
    fun payment(t:BizTask,r:BizRecord,c:BizContext,d:BizPaymentReconcileData):Map<String,Any>{
        val p=r.actionPlans?.payment?:error("납부안을 먼저 확인하십시오.")
        BizActionPreparation.payment(t,r,c,p)
        require(d.confirmed&&d.expectedEvidenceId==p.evidenceId&&d.receiptEvidenceId!=p.evidenceId&&BizCommon.validDate(d.paidDate)){"납부안과 별개인 영수증 및 확인 날짜가 필요합니다."}
        require(c.evidence.any{it.caseId==r.id&&it.id==d.receiptEvidenceId&&it.sha256==d.receiptEvidenceHash&&it.kind in setOf("고지·영수증","증빙")}){"현재 업무의 납부 영수증 첨부가 필요합니다."}
        return reconcile(p.amount,d.confirmedPaidAmount)
    }
    fun invoke(t:BizTask,r:BizRecord,n:String,a:JsonObject,c:BizContext):Triple<String,String,Any?>{
        if(t.id!=r.taskId||n !in handlers||n !in t.allowed_tools||a.get("case_ref")?.asString!=r.id||a.get("action_ref")?.asString!=r.id||a.get("approval_ref")?.asString!="device_user_confirmation")
            return Triple("blocked","현재 업무의 사용자 확인 화면만 연결할 수 있습니다.",null)
        if(r.businessRef==null||r.businessRef!=c.profile?.id)return Triple("needs_input","사업장을 연결하십시오.",null)
        return when(n){
            "portal_execute"->{
                val portal=BizPortals.route(t.id)?:return Triple("needs_input","공식 접수 경로 또는 인증된 제출 API가 확인되지 않았습니다.",mapOf("provider_api" to "not_connected","submitted" to false))
                val prepared=BizActionPreparation.portal(t,r,c)
                val receipts=r.receipts.orEmpty().filter{it.businessRef==r.businessRef&&it.status!="납부 영수증 확인"&&c.evidence.any{e->e.caseId==r.id&&e.id==it.evidenceId&&e.sha256==it.evidenceSha256}&&it.draftSha256==BizReceipts.draftHash(r.draft)}
                Triple("needs_review","공식 사이트에서 본인이 인증 및 접수해야 합니다. 기기 내 준비·증빙 상태이며 기관 API 제출을 수행하지 않았습니다.",
                    mapOf("route" to "official_portal","portal_name" to portal.name,"preparation" to prepared,"user_receipt_count" to receipts.size,"provider_api" to "not_connected","submitted_by_this_call" to false))
            }
            "payment_execute"->{
                val d=r.paymentReconcileData
                val result=d?.let{runCatching{payment(t,r,c,it)}.getOrNull()}
                Triple("needs_review","은행·기관의 인증된 이체 API는 연결되지 않았습니다. 실제 지급은 공식 납부 또는 이용 중인 은행에서 직접 처리하고 영수증을 대조하십시오.",
                    mapOf("route" to "payment_review","payment_plan_confirmed" to (r.actionPlans?.payment?.confirmed==true),"user_receipt_reconciliation" to result,"provider_api" to "not_connected","paid_by_this_call" to false))
            }
            else->Triple("blocked","미지원",null)
        }
    }
}
