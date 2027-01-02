package com.hitel.ssai.biz

import java.util.UUID

/** Historical type-wide checks are deliberately not copied to any particular industry. */
internal data class BizScopedPermitCheck(val industryId:String,val ruleId:String,val check:BizIndustryPermitCheck,
    val candidateHash:String,val profileHash:String)
internal object BizScopedPermit {
    fun key(industryId:String,ruleId:String)=industryId+"|"+ruleId
    private fun candidate(industryId:String,ruleId:String)=requireNotNull(BizIndustryPermitMapping.candidate(industryId,ruleId))
    private fun sourceHash(industryId:String,ruleId:String)=BizCollection.hash(listOf(candidate(industryId,ruleId),requireNotNull(BizIndustryPermit.rule(ruleId)),BizPermitRoutes.options(ruleId),BizPermitDocuments.guide(ruleId)))
    private fun profileHash(profile:BizBusiness)=BizSectorDutyReview.profileHash(profile)
    fun validate(key:String,c:BizScopedPermitCheck){
        require(key==this.key(c.industryId,c.ruleId)&&BizIndustryRules.validId(c.industryId))
        candidate(c.industryId,c.ruleId)
        BizIndustryPermit.validate(c.ruleId,c.check)
        require(listOf(c.candidateHash,c.profileHash).all{it.matches(Regex("[0-9a-f]{64}"))})
    }
    fun saved(profile:BizBusiness,industryId:String,ruleId:String)=profile.ops?.scopedPermitChecks.orEmpty()[key(industryId,ruleId)]
    fun current(profile:BizBusiness,record:BizScopedPermitCheck):Boolean=runCatching{
        validate(key(record.industryId,record.ruleId),record)
        record.industryId in profile.ops?.industrySourceIds.orEmpty()&&
            record.candidateHash==sourceHash(record.industryId,record.ruleId)&&record.profileHash==profileHash(profile)
    }.getOrDefault(false)
    fun update(profile:BizBusiness,industryId:String,ruleId:String,check:BizIndustryPermitCheck,confirmed:Boolean):BizBusinessOps{
        require(confirmed)
        val ops=profile.ops?:BizBusinessOps()
        require(industryId in ops.industrySourceIds.orEmpty()){"현재 사업장의 선택 업종을 확인하십시오."}
        BizIndustryPermit.validateNew(ruleId,check)
        val k=key(industryId,ruleId)
        val c=BizScopedPermitCheck(industryId,ruleId,check,sourceHash(industryId,ruleId),profileHash(profile))
        validate(k,c)
        return ops.copy(scopedPermitChecks=ops.scopedPermitChecks.orEmpty()+(k to c))
    }
    fun draft(profile:BizBusiness,entry:BizIndustryEntry,rule:BizIndustryPermitRule,c:BizScopedPermitCheck):String{
        require(entry.id==c.industryId&&rule.id==c.ruleId&&current(profile,c))
        val source=candidate(entry.id,rule.id)
        return "업종: "+entry.name+" ("+entry.id+")\n적용 조건: "+source.condition+"\n조사 근거: "+source.source+"\n"+BizIndustryPermit.draft(rule,c.check)
    }
    fun event(profile:BizBusiness,entry:BizIndustryEntry,rule:BizIndustryPermitRule,c:BizScopedPermitCheck,date:String,note:String,confirmed:Boolean):BizScheduleEvent{
        require(entry.id==c.industryId&&rule.id==c.ruleId&&current(profile,c)&&c.check.activity=="실제 영업 해당")
        val base=BizIndustryPermit.event(rule,date,note,confirmed)
        val k=key(entry.id,rule.id)
        return base.copy(id="permit-scope-"+UUID.nameUUIDFromBytes((k+"|"+date).toByteArray(Charsets.UTF_8)),
            title=(entry.name+" · "+base.title).take(120),permitScopeKey=k,permitScopeFingerprint=BizCollection.hash(c))
    }
    fun eventCurrent(profile:BizBusiness,event:BizScheduleEvent):Boolean{
        if(!BizScopeReview.eventCurrent(profile,event))return false
        if(event.permitScopeKey==null)return event.permitScopeFingerprint==null
        val record=profile.ops?.scopedPermitChecks.orEmpty()[event.permitScopeKey]?:return false
        return current(profile,record)&&event.permitScopeFingerprint==BizCollection.hash(record)&&record.check.activity=="실제 영업 해당"
    }
}
