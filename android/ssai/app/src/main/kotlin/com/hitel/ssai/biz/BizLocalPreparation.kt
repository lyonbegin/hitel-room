package com.hitel.ssai.biz

/** Durable user acknowledgement of local preparation only, never agency execution or legal completion. */
internal data class BizLocalPreparationMark(val businessRef:String,val routeKey:String,val note:String,val digest:String,val confirmedAt:Long)
internal data class BizLocalPreparationForms(val labels:Map<String,String>,val eligible:Map<String,List<BizFormField>>)
internal object BizLocalPreparation {
    const val internalOnly="internal"
    fun validate(r:BizRecord,m:BizLocalPreparationMark){
        require(r.businessRef!=null&&m.businessRef==r.businessRef&&m.confirmedAt>0&&m.note.length<=500&&m.digest.matches(Regex("[0-9a-f]{64}")))
        require(m.routeKey==internalOnly||m.routeKey==BizPortalVariants.primary||m.routeKey.matches(Regex("[0-9a-f]{64}")))
    }
    fun baseMissing(t:BizTask,r:BizRecord,c:BizContext):List<String>{
        val items=c.collectionItems.filter{it.taskId==t.id}
        return buildList{
            if(t.id!=r.taskId||r.businessRef==null||r.businessRef!=c.profile?.id)add("현재 사업장 연결")
            addAll(BizPermitCase.missing(r,c.profile))
            if(!BizProcedureOps.current(t,r,c))add("업무별 대조표 및 첨부자료 재확인")
            if(!BizRegistryReconcile.current(t,r,c))add("법인 변경 대조표 및 증빙 재확인")
            if(r.draft.isBlank())add("내부 문서 저장")
            if(BizTools.missing(t,r).isNotEmpty())add("업무 입력 후보 확인")
            if(!BizAdOperationalPlan.ready(t,r.adData))add("광고 업무별 세부 설정 및 계산 확인")
            if(BizCaseInputLinks.stale(r,t,c.profile).isNotEmpty())add("업무 입력값의 연결 원본 재확인")
            if(items.isEmpty())add("준비자료 목록 확인")
            else if(BizCollection.missing(items,r,c.profile,c.evidence,c.relatedRecords).isNotEmpty())add("준비자료 수집·미적용 근거 재확인")
        }
    }
    fun routeDigest(t:BizTask,r:BizRecord,c:BizContext,key:String,forms:BizLocalPreparationForms):String?{
        if(r.permitCaseLink!=null)return BizPermitCase.routeDigest(r,c,key)
        return runCatching{
        val route=BizPortalVariants.select(t.id,key)
        val viewed=BizPortalVariants.view(r,key)
        val items=c.collectionItems.filter{it.taskId==t.id}
        val prepared=BizCollection.prepare(t,viewed,c.profile,items,c.evidence,c.relatedRecords,forms.labels,key)
        val fields=BizPortalTransfer.fields(t,viewed,c,route,forms.eligible)
        require(BizPortalTransfer.planCurrent(viewed,prepared,fields))
        requireNotNull(viewed.portalReviewPlan).digest
    }.getOrNull()
    }
    private fun fingerprint(t:BizTask,r:BizRecord,c:BizContext,key:String,note:String,forms:BizLocalPreparationForms):String?{
        if(baseMissing(t,r,c).isNotEmpty())return null
        if(key==internalOnly&&BizPermitCase.routeLabels(t,r).isNotEmpty()&&note.isBlank())return null
        val route=if(key==internalOnly)"internal" else routeDigest(t,r,c,key,forms)?:return null
        return BizCollection.hash(listOf(t.id,r.id,r.businessRef,BizReview.digest(r,c),key,route,note))
    }
    fun mark(t:BizTask,r:BizRecord,c:BizContext,key:String,note:String,forms:BizLocalPreparationForms,confirmed:Boolean,now:Long=System.currentTimeMillis()):BizLocalPreparationMark{
        require(confirmed&&note.length<=500&&now>0){"현재 준비 자료를 직접 확인하십시오."}
        require(BizReview.status(r,c,now)=="local_reviewed"){"현재 초안의 유효한 내부 검토 기록이 필요합니다."}
        val digest=fingerprint(t,r,c,key,note.trim(),forms)?:error("준비자료 또는 선택 기관의 화면 대조 기록을 확인하십시오.")
        return BizLocalPreparationMark(requireNotNull(r.businessRef),key,note.trim(),digest,now).also{validate(r,it)}
    }
    fun current(t:BizTask,r:BizRecord,c:BizContext,forms:BizLocalPreparationForms):Boolean{
        val mark=r.localPreparation?:return false
        return runCatching{validate(r,mark);mark.digest==fingerprint(t,r,c,mark.routeKey,mark.note,forms)}.getOrDefault(false)
    }
    fun summary(r:BizRecord):String=when(r.localPreparation?.routeKey){
        null->"없음"
        internalOnly->"내부 준비 마침 기록 있음"
        else->"공식 화면 대조를 포함한 준비 마침 기록 있음"
    }
    fun readForms(context:android.content.Context,t:BizTask):BizLocalPreparationForms{
        val refs=BizReferences.read(context)
        val forms=BizFormDraft.read(context)
        return BizLocalPreparationForms(forms.values.flatten().associate{it.id to it.label},
            BizFormDraft.eligible(t.id,refs,forms).associateWith{forms.getValue(it)})
    }
}
