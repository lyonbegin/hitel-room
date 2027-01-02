package com.hitel.ssai.biz

/** Business-scoped status. A saved draft or receipt never means an agency verified completion. */
internal data class BizTaskProgressRow(val task:BizTask,val ownCases:List<BizRecord>,val preparationItems:Int,val registeredTools:Int,val localToolRoutes:Int,val officialRoute:BizPortalRoute?){
    val newest get()=ownCases.firstOrNull()
    val handling get()=BizTaskProgress.handling(task,officialRoute)
    val state get()=when{
        ownCases.isEmpty()->"미시작"
        ownCases.any{it.receipts.orEmpty().isNotEmpty()}->"처리 기록 있음"
        ownCases.any{it.localPreparation!=null}->"준비 마침 기록 있음"
        ownCases.any{it.draft.isNotBlank()}->"초안 있음"
        else->"작성 중"
    }
}
internal object BizTaskProgress{
    val states=listOf("전체","미시작","작성 중","초안 있음","준비 마침 기록 있음","처리 기록 있음")
    val handlingKinds=listOf("공식 공개 조회","공식 인증·절차 준비","내부 자료·작성","현장 관찰·기록","사용자 확인·실행 준비","본인·적격자 확인","별도 경로 조사 필요")
    val routeFilters=listOf("전체","공식 경로 있음","공식 경로 별도 확인")+handlingKinds
    /** Do not treat absence of an agency portal as missing implementation for internal or on-site work. */
    fun handling(task:BizTask,route:BizPortalRoute?):String=when{
        route!=null&&BizPortals.provider(route)?.publicLookup==true->"공식 공개 조회"
        route!=null&&BizPortals.provider(route)!=null->"공식 인증·절차 준비"
        route!=null||"portal_prepare" in task.allowed_tools->"별도 경로 조사 필요"
        task.scope=="내부 처리·작성/조회"->"내부 자료·작성"
        task.scope=="현장 기록 기반 내부처리"->"현장 관찰·기록"
        task.scope=="조건 충족시 외부 실행까지"->"사용자 확인·실행 준비"
        task.scope=="준비·본인/적격자·현장 수행 대기"->"본인·적격자 확인"
        else->"별도 경로 조사 필요"
    }
    fun handlingDetail(r:BizTaskProgressRow):String=when(r.handling){
        "공식 공개 조회"->"공개 자료 확인용이며 사업자 인증·실제 소유권·기관 처리 완료가 아닙니다."
        "공식 인증·절차 준비"->"실제 기관 권한과 현재 서식을 사용자 직접 확인합니다. 최종 제출을 하지 않습니다."
        "내부 자료·작성"->"업무에 필요한 내부 자료 및 초안 작업입니다. 해당 업무만으로 별도 법정 접수가 발생하지 않을 수 있습니다."
        "현장 관찰·기록"->"실제 현장의 기록과 증빙이 필요합니다. 자동으로 실측·검사·이수하지 않습니다."
        "사용자 확인·실행 준비"->"일정·메시지·지급 등 실제 실행은 해당 업무의 사용자 확인 또는 직접 처리 경로를 이용합니다."
        "본인·적격자 확인"->"사용자 본인 또는 해당 적격자·현장 기관의 확인이 필요합니다. 앱은 실제 수행을 대신 확인하지 않습니다."
        else->"현재 등록된 범위로는 경로를 확정할 수 없습니다. 실제 기관·업무 요건을 확인하십시오."
    }
    fun rows(profile:BizBusiness,catalog:BizCatalog,records:List<BizRecord>,prep:List<BizPrepSource>):List<BizTaskProgressRow>{
        val own=records.filter{it.businessRef==profile.id}.groupBy{it.taskId}
        val counts=prep.groupingBy{it.taskId}.eachCount()
        return catalog.tasks.map{t->
            val toolCount=BizTools.available(t,catalog).size()
            BizTaskProgressRow(t,own[t.id].orEmpty().sortedByDescending{it.updated},counts[t.id]?:0,t.allowed_tools.distinct().size,toolCount,BizPortals.route(t.id))
        }
    }
    fun filter(rows:List<BizTaskProgressRow>,domain:String,state:String,query:String,routeFilter:String):List<BizTaskProgressRow>{
        require(state in states&&routeFilter in routeFilters)
        return rows.filter{r->
            (domain=="전체"||r.task.domain==domain)&&(state=="전체"||r.state==state)&&
            (when(routeFilter){"전체"->true;"공식 경로 있음"->r.officialRoute!=null;"공식 경로 별도 확인"->r.officialRoute==null;else->r.handling==routeFilter})&&
            (query.isBlank()||listOf(r.task.id,r.task.name,r.task.variant).any{it.contains(query.trim(),true)})
        }
    }
}
