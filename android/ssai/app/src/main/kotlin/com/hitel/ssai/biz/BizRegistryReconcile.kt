package com.hitel.ssai.biz

/** User-entered registry working sheets. No registry queries, legal eligibility or filing. */
internal data class BizRegistryPlan(val caseRef:String="",val businessRef:String="",val before:String="",val after:String="")
internal object BizRegistryReconcile {
    val tasks=setOf("B056","B057","B058","B059","B060","B061","B062")
    data class Spec(val beforeLabel:String,val afterLabel:String,val format:String)
    fun spec(id:String)=when(id){
        "B056"->Spec("출자 약정","납입 확인","출자자 내부 표시명 + 탭 + 금액(원)")
        "B057"->Spec("기존 본점","새 본점","본점 + 탭 + 주소 내부 표시명")
        "B058"->Spec("현재 임원","변경 후 임원","임원 내부 표시명 + 탭 + 직위")
        "B059"->Spec("현재 상호·사업목적","변경 후 상호·사업목적","상호 또는 목적별 내부 키 + 탭 + 내용")
        "B060"->Spec("변경 전 자본","변경 후 자본","출자자 내부 표시명 + 탭 + 출자액(원)")
        "B061"->Spec("현재 지점","변경 후 지점","지점 내부 표시명 + 탭 + 소재지 내부 표시명")
        "B062"->Spec("확인 자산","확인 부채","자산·부채 항목별 내부 표시명 + 탭 + 금액(원)")
        else->error("지원 등기 업무 아님")
    }
    private fun rows(text:String):Map<String,String>{
        require(text.length<=20000){"자료가 너무 깁니다."}
        val list=text.lines().filter{it.isNotBlank()}.map{line->
            val a=if('\t' in line)line.split('\t') else line.split('|');require(a.size==2&&a.all{it.trim().isNotBlank()&&it.trim().length<=300}){"한 줄에 표시명과 값을 탭으로 구분하십시오."}
            a[0].trim() to a[1].trim()
        }
        require(list.size<=100&&list.map{it.first}.distinct().size==list.size){"항목이 중복되거나 100개를 초과합니다."}
        return list.toMap()
    }
    private fun amounts(m:Map<String,String>)=m.mapValues{(_,v)->
        require(v.matches(Regex("[0-9]{1,15}"))){"금액은 원 단위 0 이상의 정수로 입력하십시오."}
        v.toLong()
    }
    fun compute(t:BizTask,r:BizRecord,c:BizContext,p:BizRegistryPlan):Map<String,Any>{
        require(t.id in tasks&&t.id==r.taskId&&p.caseRef==r.id&&r.businessRef!=null&&p.businessRef==r.businessRef&&c.profile?.id==r.businessRef){"현재 법인·업무 연결을 확인하십시오."}
        val a=rows(p.before);val b=rows(p.after)
        require(a.isNotEmpty()||b.isNotEmpty()){"비교할 자료를 입력하십시오."}
        val common=a.keys.intersect(b.keys)
        val added=(b.keys-a.keys).sorted();val removed=(a.keys-b.keys).sorted()
        val changed=common.filter{a[it]!=b[it]}.sorted()
        val base=linkedMapOf<String,Any>("task_id" to t.id,"before_count" to a.size,"after_count" to b.size,
            "submitted" to false,"registry_verified" to false,"legal_requirements_verified" to false)
        when(t.id){
            "B056"->{
                require(a.isNotEmpty()&&a.keys.containsAll(b.keys)){"약정 출자자와 납입자 표시명을 대조하십시오."}
                val old=amounts(a);val next=amounts(b)
                require(old.values.all{it>0})
                val differences=old.mapValues{(k,v)->v-(next[k]?:0)}
                base.putAll(mapOf("subscribed_won" to old.values.sum(),"paid_won" to next.values.sum(),
                    "unpaid_won" to differences.values.filter{it>0}.sum(),"overpaid_won" to -differences.values.filter{it<0}.sum(),
                    "unmatched_count" to differences.count{it.value!=0L},"amounts_match" to differences.values.all{it==0L}))
            }
            "B060"->{
                val old=amounts(a);val next=amounts(b)
                require(old.isNotEmpty()&&next.isNotEmpty()&&old!=next){"변경 전후 자본 항목을 확인하십시오."}
                val delta=next.values.sum()-old.values.sum()
                require(delta!=0L){"자본 총액의 변경이 없습니다."}
                val diff=(old.keys+next.keys).associateWith{(next[it]?:0)-(old[it]?:0)}
                base.putAll(mapOf("before_won" to old.values.sum(),"after_won" to next.values.sum(),"change_won" to delta,
                    "increase_won" to diff.values.filter{it>0}.sum(),"decrease_won" to -diff.values.filter{it<0}.sum(),
                    "affected_count" to diff.count{it.value!=0L}))
            }
            "B062"->{
                require(a.isNotEmpty()&&b.isNotEmpty()){"자산과 부채를 모두 명시하십시오. 없는 경우 없음|0으로 기록하십시오."}
                val assets=amounts(a).values.sum();val debts=amounts(b).values.sum()
                base.putAll(mapOf("assets_won" to assets,"liabilities_won" to debts,"net_won" to assets-debts,
                    "shortfall_won" to maxOf(0L,debts-assets),"liquidation_completed" to false))
            }
            else->{
                if(t.id=="B057")require(a.keys==setOf("본점")&&b.keys==setOf("본점"))
                if(t.id=="B059")require("상호" in a&&"상호" in b)
                require(added.isNotEmpty()||removed.isNotEmpty()||changed.isNotEmpty()){"변경된 항목이 없습니다."}
                base.putAll(mapOf("added_count" to added.size,"removed_count" to removed.size,"changed_count" to changed.size,
                    "added_keys" to added,"removed_keys" to removed,"changed_keys" to changed))
            }
        }
        return base
    }
    fun current(t:BizTask,r:BizRecord,c:BizContext):Boolean = t.id !in tasks || runCatching{
        val d=requireNotNull(r.dossierData)
        BizDossier.confirmed(t,r,c,d)
        val result=compute(t,r,c,requireNotNull(d.registryPlan))
        // An unbalanced formation sheet is a useful result but is not ready for handoff.
        t.id!="B056"||result["amounts_match"]==true
    }.getOrDefault(false)
    fun render(t:BizTask,r:BizRecord,c:BizContext,d:BizDossierData):String{
        val p=requireNotNull(d.registryPlan)
        val result=compute(t,r,c,p)
        val s=spec(t.id)
        return buildString{
            appendLine("[법인 업무 내부 대조표 — 공식 등기 신청서 아님]")
            appendLine(t.name)
            appendLine(s.beforeLabel);appendLine(p.before)
            appendLine(s.afterLabel);appendLine(p.after)
            result.forEach{(key,value)->appendLine(key+": "+value)}
            appendLine("등기 완료·적법성·관할·신청 기한은 검증하지 않았습니다.")
        }
    }
}
