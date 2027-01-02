package com.hitel.ssai.biz

import com.google.gson.JsonObject

internal data class BizPaymentPlan(val evidenceId:String="",val payeeAlias:String="",val amount:String="",val due:String="",val confirmed:Boolean=false)
internal data class BizMessagePlan(val channel:String="sms",val recipientAlias:String="",val purpose:String="",val content:String="",val confirmed:Boolean=false)
internal data class BizAppointmentPlan(val title:String="",val date:String="",val start:String="",val end:String="",val location:String="",val participants:Int=1,val confirmed:Boolean=false)
internal data class BizActionPlans(val payment:BizPaymentPlan=BizPaymentPlan(),val message:BizMessagePlan=BizMessagePlan(),val appointment:BizAppointmentPlan=BizAppointmentPlan())
internal object BizActionPreparation{
    val handlers=setOf("payment_prepare","message_prepare","appointment_prepare","portal_prepare")
    fun supports(t:BizTask,n:String)=n in t.allowed_tools&&n in handlers&&(n!="portal_prepare"||BizPortals.route(t.id)!=null)
    fun enabled(t:BizTask)=handlers.any{supports(t,it)}
    fun paymentKind(t:BizTask)=if(t.domain=="세무")"tax" else "payroll"
    fun payment(t:BizTask,r:BizRecord,c:BizContext,p:BizPaymentPlan):Map<String,Any>{
        require(supports(t,"payment_prepare")&&p.confirmed){"사용자의 납부안 확인이 필요합니다."}
        require(r.businessRef!=null&&r.businessRef==c.profile?.id){"사업장 확인 필요"}
        require(p.payeeAlias.isNotBlank()&&p.payeeAlias.length<=120&&BizCommon.validDate(p.due)){"수취처 표시명과 기한을 확인하십시오."}
        require(p.amount.matches(Regex("[0-9]{1,13}"))){"원 단위 정수 금액이 필요합니다."}
        val amount=p.amount.toLong();require(amount in 1..1000000000000L){"금액 범위 초과"}
        val e=c.evidence.singleOrNull{it.id==p.evidenceId&&it.caseId==r.id}?:error("현재 업무에 고지 또는 확정 지급 증빙을 첨부하십시오.")
        require(e.kind in setOf("고지·영수증","신고서","증빙")){"고지 또는 지급 증빙 종류 확인 필요"}
        return mapOf("amount_krw" to amount,"due_date" to p.due,"payment_kind" to paymentKind(t),
            "source_attachment_present" to true,"user_confirmed" to true,"bank_or_agency_verified" to false,"paid" to false)
    }
    fun message(t:BizTask,p:BizMessagePlan):Map<String,Any>{
        require(supports(t,"message_prepare")&&p.confirmed){"사용자 확인된 발송안 필요"}
        require(p.channel in setOf("sms","email")&&p.recipientAlias.isNotBlank()&&p.recipientAlias.length<=120&&p.purpose.isNotBlank()&&p.purpose.length<=120)
        require(p.content.isNotBlank()&&p.content.length<=(if(p.channel=="sms")1200 else 8000)){"발송 내용 길이를 확인하십시오."}
        return mapOf("channel" to p.channel,"recipient_count" to 1,"content_length" to p.content.length,
            "user_confirmed" to true,"sent" to false,"recipient_address_verified" to false)
    }
    fun appointment(t:BizTask,p:BizAppointmentPlan):Map<String,Any>{
        require(supports(t,"appointment_prepare")&&p.confirmed){"사용자가 예약안을 확인해야 합니다."}
        require(p.title.isNotBlank()&&p.title.length<=120&&p.location.length<=200&&p.participants in 1..100)
        val (a,b)=BizHiringHandoff.times(p.date,p.start,p.end)
        return mapOf("date" to p.date,"start" to p.start,"end" to p.end,"timezone" to "Asia/Seoul","duration_minutes" to (b-a)/60000,
            "participant_count" to p.participants,"user_confirmed" to true,"slot_availability_verified" to false,"booked" to false)
    }
    fun portal(t:BizTask,r:BizRecord,c:BizContext):Map<String,Any>{
        val route=BizPortals.route(t.id)?:error("확인된 공식 경로 없음")
        val missing=BizTools.missing(t,r)
        val review=BizReview.status(r,c)
        val business=r.businessRef!=null&&r.businessRef==c.profile?.id
        val items=c.collectionItems.filter{it.taskId==t.id}
        val missingCollection=BizCollection.missing(items,r,c.profile,c.evidence,c.relatedRecords)
        val collectionReady=items.isNotEmpty()&&missingCollection.isEmpty()
        val specializedReady=BizAdOperationalPlan.ready(t,r.adData)&&BizPermitCase.missing(r,c.profile).isEmpty()&&BizRegistryReconcile.current(t,r,c)&&BizProcedureOps.current(t,r,c)
        val scoped=r.permitCaseLink
        val scopedRoutes=BizPermitCase.routes(r)
        return mapOf("portal_id" to t.id,"portal_name" to (scoped?.let{BizIndustryPermit.rule(it.ruleId)?.title}?:route.name),"portal_mode" to (if(scoped!=null)"scoped_user_review" else route.mode),
            "scoped_permit" to (scoped!=null),"scoped_route_count" to scopedRoutes.size,"scoped_route_review_current" to scopedRoutes.keys.any{BizPermitCase.routeDigest(r,c,it)!=null},"business_selected" to business,
            "missing_candidate_fields" to missing,"draft_saved" to r.draft.isNotBlank(),"review_state" to review,
            "attachment_count" to c.evidence.count{it.caseId==r.id},
            "collection_candidates" to items.size,"collection_user_confirmed" to (items.size-missingCollection.size),
            "collection_unconfirmed" to missingCollection.map{it.name},"collection_mapping_loaded" to items.isNotEmpty(),
            "specialized_preparation_ready" to specializedReady,
            "manual_preparation_ready" to (business&&r.draft.isNotBlank()&&review=="local_reviewed"&&missing.isEmpty()&&collectionReady&&specializedReady),
            "official_screen_review_required" to true,"official_screen_review_verified" to false,
            "official_payload_generated" to false,"authentication_verified" to false,"submitted" to false)
    }
    fun invoke(t:BizTask,r:BizRecord,n:String,a:JsonObject,c:BizContext):Triple<String,String,Any?>{
        fun blocked()=Triple<String,String,Any?>("blocked","현재 업무에서 사용자 확인된 로컬 참조만 허용합니다.",null)
        fun ref(k:String)=a.get(k)?.asString==r.id
        fun refs(k:String)=a.getAsJsonArray(k).map{it.asString}==listOf(r.id)
        if(t.id!=r.taskId||!supports(t,n)||!ref("case_ref"))return blocked()
        val p=r.actionPlans?:BizActionPlans()
        return runCatching{
            val data=when(n){
                "payment_prepare"->{if(a.get("bill_ref")?.asString!=p.payment.evidenceId||a.get("payment_kind")?.asString!=paymentKind(t))return blocked();payment(t,r,c,p.payment)}
                "message_prepare"->{if(!ref("content_ref")||!refs("recipient_refs")||a.get("channel")?.asString!=p.message.channel)return blocked();message(t,p.message)}
                "appointment_prepare"->{if(!ref("slot_ref")||!refs("participant_refs")||a.get("appointment_kind")?.asString!=t.id)return blocked();appointment(t,p.appointment)}
                "portal_prepare"->{if(a.get("portal_id")?.asString!=t.id||a.get("action_kind")?.asString!="manual_submission"||!refs("document_refs"))return blocked();portal(t,r,c)}
                else->return blocked()
            }
            Triple<String,String,Any?>("needs_review","사용자 확인 자료의 준비 결과이며 송금·발송·예약·신고를 실행하지 않았습니다.",data)
        }.getOrElse{Triple("needs_input",it.message?:"실행안 입력 확인 필요",null)}
    }
}

