package com.hitel.ssai.biz

import java.util.UUID

/** User-confirmed scope record, never a legal exemption or registered permit. */
internal data class BizScopeReviewRecord(val industryId:String,val state:String,val actualActivity:String,val note:String,
    val checkedOn:String,val sourceHash:String,val profileHash:String)

internal object BizScopeReview {
    val states=listOf("추가 조사 필요","현재 업무범위만 확인","별도 영업 확인 필요")
    private data class Evidence(val detail:BizScopeDetail,val common:BizPermitScope?,val role:String)
    private fun evidence(id:String):Evidence? {
        val base=BizIndustryScopeMapping.base(id)
        val detail=BizScopeDetailMapping.detail(id)
        if(base!=null&&detail!=null)return Evidence(detail,base,base.kind)
        val worker=BizNonBusinessRoleMapping.worker(id)?:return null
        return Evidence(worker,null,"worker")
    }
    fun eligible(id:String)=evidence(id)!=null
    private fun hash(id:String)=BizCollection.hash(requireNotNull(evidence(id)))
    private fun profileHash(p:BizBusiness)=BizSectorDutyReview.profileHash(p)
    fun validate(id:String,r:BizScopeReviewRecord){
        require(id==r.industryId&&BizIndustryRules.validId(id)&&r.state in states&&r.actualActivity.isNotBlank()&&r.actualActivity.length<=300&&r.note.isNotBlank()&&r.note.length<=500)
        require(BizCommon.validDate(r.checkedOn)&&listOf(r.sourceHash,r.profileHash).all{it.matches(Regex("[0-9a-f]{64}"))})
    }
    fun saved(p:BizBusiness,id:String)=p.ops?.scopeReviewRecords.orEmpty()[id]
    fun current(p:BizBusiness,r:BizScopeReviewRecord):Boolean=runCatching{
        validate(r.industryId,r)
        r.industryId in p.ops?.industrySourceIds.orEmpty()&&r.sourceHash==hash(r.industryId)&&r.profileHash==profileHash(p)
    }.getOrDefault(false)
    fun status(p:BizBusiness,id:String):String{
        val r=saved(p,id)?:return "업무범위 확인 기록 없음"
        return if(current(p,r))r.state else "사업장 또는 조사 근거 변경 — 재확인 필요"
    }
    fun save(p:BizBusiness,id:String,state:String,actual:String,note:String,date:String,confirmed:Boolean):BizBusinessOps{
        require(confirmed&&id in p.ops?.industrySourceIds.orEmpty()&&eligible(id))
        val r=BizScopeReviewRecord(id,state,actual.trim(),note.trim(),date,hash(id),profileHash(p))
        validate(id,r)
        val ops=p.ops?:BizBusinessOps()
        return ops.copy(scopeReviewRecords=ops.scopeReviewRecords.orEmpty()+(id to r))
    }
    fun event(p:BizBusiness,entry:BizIndustryEntry,date:String,note:String,confirmed:Boolean):BizScheduleEvent{
        val r=requireNotNull(saved(p,entry.id))
        require(confirmed&&current(p,r)&&BizCommon.validDate(date)&&note.isNotBlank()&&note.length<=140)
        val source=requireNotNull(evidence(entry.id)).detail.evidence
        return BizScheduleEvent(id="scope-review-"+UUID.nameUUIDFromBytes((entry.id+"|"+date).toByteArray(Charsets.UTF_8)),
            title=(entry.name+" · 업무범위 재확인").take(120),category="행정",date=date,source="사용자 확인 일정(법정 기한 아님): "+note,
            sourceUrl=source,preparationDays=7,scopeReviewId=entry.id,scopeReviewFingerprint=BizCollection.hash(r))
    }
    fun eventCurrent(p:BizBusiness,e:BizScheduleEvent):Boolean{
        val id=e.scopeReviewId?:return e.scopeReviewFingerprint==null
        val r=saved(p,id)?:return false
        return current(p,r)&&e.scopeReviewFingerprint==BizCollection.hash(r)&&e.sourceUrl==evidence(id)?.detail?.evidence
    }
    fun source(e:BizScheduleEvent)=e.scopeReviewId?.let{evidence(it)?.detail?.evidence==e.sourceUrl}==true
}
