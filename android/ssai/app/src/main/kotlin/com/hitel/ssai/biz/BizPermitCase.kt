package com.hitel.ssai.biz

/** Identity and source snapshot of a single, user-selected industry permit. */
internal data class BizPermitCaseLink(val businessRef:String,val industryId:String,val ruleId:String,val scopeHash:String)
internal data class BizPermitCaseRouteReview(val routeKey:String,val note:String,val digest:String)
internal object BizPermitCase {
    fun bind(profile:BizBusiness,scope:BizScopedPermitCheck,taskId:String):BizPermitCaseLink {
        require(BizScopedPermit.current(profile,scope)&&scope.check.activity=="실제 영업 해당")
        require(BizScopedPermit.saved(profile,scope.industryId,scope.ruleId)==scope)
        require(BizIndustryPermit.rule(scope.ruleId)?.taskId==taskId)
        return BizPermitCaseLink(profile.id,scope.industryId,scope.ruleId,BizCollection.hash(scope))
    }
    fun validate(r:BizRecord) {
        val link=r.permitCaseLink
        if(link==null){require(r.permitCaseRouteReview==null);return}
        require(link.businessRef==r.businessRef&&link.businessRef.isNotBlank())
        require(BizIndustryPermitMapping.candidate(link.industryId,link.ruleId)!=null)
        require(BizIndustryPermit.rule(link.ruleId)?.taskId==r.taskId&&link.scopeHash.matches(Regex("[0-9a-f]{64}")))
        r.permitCaseRouteReview?.let{require(it.routeKey.matches(Regex("[0-9a-f]{64}"))&&it.digest.matches(Regex("[0-9a-f]{64}"))&&it.note.isNotBlank()&&it.note.length<=500)}
    }
    fun resolve(r:BizRecord,p:BizBusiness?):BizScopedPermitCheck?=runCatching{
        validate(r)
        val link=requireNotNull(r.permitCaseLink)
        require(p!=null&&p.id==link.businessRef)
        val s=requireNotNull(BizScopedPermit.saved(p,link.industryId,link.ruleId))
        require(bind(p,s,r.taskId)==link)
        s
    }.getOrNull()
    fun missing(r:BizRecord,p:BizBusiness?):List<String>{
        if(r.permitCaseLink==null)return emptyList()
        val s=resolve(r,p)?:return listOf("업종·인허가 원본 검토 변경 또는 미확인 — 현재 사업장 검토에서 새 업무를 생성하십시오.")
        val rule=requireNotNull(BizIndustryPermit.rule(s.ruleId))
        val guide=BizPermitDocuments.guide(s.ruleId)
        return buildList{
            rule.fields.filter{s.check.checks[it] !in BizIndustryPermit.fieldStates.drop(1)}.forEach{add("인허가 조건 미확인: "+it)}
            if(guide==null)add("공식 구비자료 목록 미확인")
            else guide.documents.filter{s.check.documentChecks.orEmpty()[it.id] !in it.states.drop(1)}.forEach{add("인허가 구비자료 미확인: "+it.title)}
        }
    }
    fun draft(t:BizTask,r:BizRecord,p:BizBusiness?):String {
        require(t.id==r.taskId)
        val scope=requireNotNull(resolve(r,p)){"개별 인허가 검토를 다시 확인하십시오."}
        val rule=requireNotNull(BizIndustryPermit.rule(scope.ruleId))
        val candidate=requireNotNull(BizIndustryPermitMapping.candidate(scope.industryId,scope.ruleId))
        return buildString{
            appendLine("업종 ID: "+scope.industryId)
            appendLine("적용 조건: "+candidate.condition)
            appendLine("조사 근거: "+candidate.source)
            appendLine(BizIndustryPermit.draft(rule,scope.check))
            appendLine("추가 업무 참고 기록 (공식 입력 필드 아님):")
            t.inputs.forEach{appendLine(it+": "+r.values[it].orEmpty().ifBlank{"미확인"})}
        }
    }
    fun routes(r:BizRecord):Map<String,BizPermitRouteOption> = r.permitCaseLink?.let{link->
        BizPermitRoutes.options(link.ruleId).associateBy{BizCollection.hash(listOf(link.ruleId,it))}
    }.orEmpty()
    fun routeLabels(t:BizTask,r:BizRecord):Map<String,String> = if(r.permitCaseLink!=null)routes(r).mapValues{it.value.label}
        else BizPortalVariants.choices(t.id).mapValues{it.value.name}
    private fun digest(r:BizRecord,c:BizContext,key:String,note:String):String?{
        if(resolve(r,c.profile)==null||missing(r,c.profile).isNotEmpty()||key !in routes(r))return null
        return BizCollection.hash(listOf(r.permitCaseLink,key,note,BizReview.digest(r,c)))
    }
    fun review(r:BizRecord,c:BizContext,key:String,note:String,confirmed:Boolean):BizPermitCaseRouteReview{
        require(confirmed&&note.isNotBlank()&&note.length<=500)
        require(r.draft.isNotBlank())
        val clean=note.trim()
        return BizPermitCaseRouteReview(key,clean,requireNotNull(digest(r,c,key,clean)))
    }
    fun routeDigest(r:BizRecord,c:BizContext,key:String):String?{
        val mark=r.permitCaseRouteReview?:return null
        if(mark.routeKey!=key)return null
        return digest(r,c,key,mark.note)?.takeIf{it==mark.digest}
    }
}
