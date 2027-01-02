package com.hitel.ssai.biz

/** Deterministic navigation over saved preparation evidence. This is not an agency execution engine. */
internal object BizPreparationFlow {
    enum class Step(val label:String) {
        BUSINESS("사업장 연결"), INPUT("업무 입력"), COLLECTION("준비자료 확인"), SPECIALIZED("광고 세부 설정"), REGISTRY("법인 변경 자료 대조"), PROCEDURE("업무별 대조 및 증빙 확인"), PERMIT("개별 인허가 자료 확인"), DRAFT("내부 초안 작성"),
        REVIEW("사용자 내부 검토"), PORTAL("공식 화면 직접 대조"), MARK("내부 준비 확인"),
        ROUTE_MISSING("공식 경로 별도 확인"), READY("현재 준비 범위 확인"), INVALID("업무 데이터 확인")
    }
    data class State(
        val next:Step, val details:List<String>, val missingInputs:List<String> = emptyList(),
        val missingSources:List<String> = emptyList(), val internalPrepared:Boolean=false,
        val reviewedRouteKeys:List<String> = emptyList(), val currentReceiptCount:Int=0,
        val historicalReceiptCount:Int=0
    )
    fun state(t:BizTask,r:BizRecord,c:BizContext,forms:BizLocalPreparationForms?,now:Long=System.currentTimeMillis()):State {
        if(t.id!=r.taskId)return State(Step.INVALID,listOf("업무 종류와 기록이 일치하지 않습니다."))
        if(r.businessRef==null||r.businessRef!=c.profile?.id)return State(Step.BUSINESS,listOf("현재 업무의 사업장을 연결하십시오."))
        val receipts=r.receipts.orEmpty()
        val currentReceipts=receipts.count{row->
            row.businessRef==r.businessRef&&row.draftSha256==BizReceipts.draftHash(r.draft)&&
            c.evidence.any{it.caseId==r.id&&it.id==row.evidenceId&&it.sha256==row.evidenceSha256}
        }
        val missing=BizTools.missing(t,r)
        val stale=BizCaseInputLinks.stale(r,t,c.profile)
        val items=c.collectionItems.filter{it.taskId==t.id}
        val sources=BizCollection.missing(items,r,c.profile,c.evidence,c.relatedRecords)
        val routes=BizPermitCase.routeLabels(t,r)
        val local=forms!=null&&BizLocalPreparation.current(t,r,c,forms)
        val routeKeys=if(forms!=null&&BizLocalPreparation.baseMissing(t,r,c).isEmpty())
            routes.keys.filter{BizLocalPreparation.routeDigest(t,r,c,it,forms)!=null} else emptyList()
        fun result(step:Step,detail:List<String>)=State(step,detail,missing,sources.map{it.name},local,routeKeys,currentReceipts,receipts.size-currentReceipts)
        val permitMissing=BizPermitCase.missing(r,c.profile)
        if(permitMissing.isNotEmpty())return result(Step.PERMIT,permitMissing)
        if(missing.isNotEmpty()||stale.isNotEmpty())return result(Step.INPUT,
            missing.map{"미기재: "+it}+stale.map{"연결 원본 변경: "+it})
        if(items.isEmpty())return result(Step.COLLECTION,listOf("준비자료 목록을 불러오지 못했습니다. 다시 확인하십시오."))
        if(sources.isNotEmpty())return result(Step.COLLECTION,sources.map{"미확인 또는 변경: "+it.name})
        if(!BizProcedureOps.current(t,r,c))return result(Step.PROCEDURE,listOf("업무별 대조 자료와 연결 증빙을 먼저 확인하십시오."))
        if(!BizRegistryReconcile.current(t,r,c))return result(Step.REGISTRY,listOf("법인 업무 변경 전후 자료 및 증빙을 확인하십시오."))
        if(!BizAdOperationalPlan.ready(t,r.adData))return result(Step.SPECIALIZED,listOf("업무별 세부 광고 설정과 계산 검토를 먼저 기록하십시오."))
        if(r.draft.isBlank())return result(Step.DRAFT,listOf("현재 입력값을 바탕으로 내부 검토 초안을 작성하십시오."))
        if(forms==null)return result(Step.INVALID,listOf("서식 자료를 불러오지 못했습니다. 준비 상태를 확인할 수 없습니다."))
        // A durable mark may survive review expiry, but it cannot bypass a missing route review.
        val routeMarked=local&&(r.localPreparation?.routeKey?.let{it in routeKeys}==true)
        if(local&&(routes.isEmpty()||routeMarked)){
            if(routes.isEmpty()&&"portal_prepare" in t.allowed_tools)return result(Step.ROUTE_MISSING,
                listOf("내부 준비 기록은 유효하지만 등록된 공식 경로가 없습니다. 실제 관할과 신청 경로를 별도 확인하십시오."))
            return result(Step.READY,listOf(if(routeMarked)
                "사용자가 확인한 현재 공식 화면 대조와 내부 준비 기록이 유효합니다. 기관 처리 여부는 미확인입니다."
                else "현재 내부 준비 기록이 유효합니다. 전문 처리의 적정성, 현장 수행 및 기관 처리를 인증하지 않습니다."))
        }
        if(BizReview.status(r,c,now)!="local_reviewed")return result(Step.REVIEW,listOf("현재 초안과 연결 자료를 직접 검토하십시오."))
        if(routes.isNotEmpty()&&routeKeys.isEmpty())return result(Step.PORTAL,listOf("실제 적용되는 공식 경로에서 사용자 직접 대조가 필요합니다."))
        return result(Step.MARK,listOf(if(routeKeys.isNotEmpty())
            "대조가 끝난 실제 경로를 선택하고 현재 준비 범위를 사용자 확인으로 기록하십시오."
            else "업무의 내부 준비 범위를 직접 확인하고 기록하십시오."))
    }
}
