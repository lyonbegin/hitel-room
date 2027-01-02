package com.hitel.ssai.biz

/** Business-scoped status. A saved draft or receipt never means an agency verified completion. */
internal data class BizTaskProgressRow(val task:BizTask,val ownCases:List<BizRecord>,val preparationItems:Int,val registeredTools:Int,val localToolRoutes:Int,val officialRoute:BizPortalRoute?){
    val newest get()=ownCases.firstOrNull()
    val state get()=when{
        ownCases.isEmpty()->"미시작"
        ownCases.any{it.receipts.orEmpty().isNotEmpty()}->"처리 기록 있음"
        ownCases.any{it.draft.isNotBlank()}->"초안 있음"
        else->"작성 중"
    }
}
internal object BizTaskProgress{
    val states=listOf("전체","미시작","작성 중","초안 있음","처리 기록 있음")
    fun rows(profile:BizBusiness,catalog:BizCatalog,records:List<BizRecord>,prep:List<BizPrepSource>):List<BizTaskProgressRow>{
        val own=records.filter{it.businessRef==profile.id}.groupBy{it.taskId}
        val counts=prep.groupingBy{it.taskId}.eachCount()
        return catalog.tasks.map{t->
            val toolCount=BizTools.available(t,catalog).size()
            BizTaskProgressRow(t,own[t.id].orEmpty().sortedByDescending{it.updated},counts[t.id]?:0,t.allowed_tools.distinct().size,toolCount,BizPortals.route(t.id))
        }
    }
    fun filter(rows:List<BizTaskProgressRow>,domain:String,state:String,query:String,routeFilter:String):List<BizTaskProgressRow>{
        require(state in states&&routeFilter in setOf("전체","공식 경로 있음","공식 경로 별도 확인"))
        return rows.filter{r->
            (domain=="전체"||r.task.domain==domain)&&(state=="전체"||r.state==state)&&
            (routeFilter=="전체"||(r.officialRoute!=null)==(routeFilter=="공식 경로 있음"))&&
            (query.isBlank()||listOf(r.task.id,r.task.name,r.task.variant).any{it.contains(query.trim(),true)})
        }
    }
}
