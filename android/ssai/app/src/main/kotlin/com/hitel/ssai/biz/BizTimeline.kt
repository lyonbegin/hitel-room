package com.hitel.ssai.biz

import com.google.gson.JsonObject
import java.time.LocalDate
import java.util.UUID

internal data class BizFactEvent(val id:String=UUID.randomUUID().toString(),val date:String="",val kind:String="",val issue:String="",val description:String="",val evidenceIds:List<String> = emptyList())
internal data class BizTimelineData(val noticeId:String="",val events:List<BizFactEvent> = emptyList(),val incidentReportState:String="미확인")
internal object BizTimeline {
    val handlers=setOf("dispute_facts","incident_pack")
    val kinds=listOf("직접 관찰 기록","사용자 주장","상대방 주장","문서 기재사항","미확인 추정")
    val reportStates=listOf("미확인","사용자 기록: 보고 전","사용자 기록: 보고함")
    fun enabled(t:BizTask)=t.allowed_tools.any{it in handlers}
    fun checked(t:BizTask,r:BizRecord,ctx:BizContext,d:BizTimelineData):List<BizFactEvent>{
        require(t.id==r.taskId&&enabled(t)){"업무 유형 불일치"}
        require(r.businessRef!=null&&r.businessRef==ctx.profile?.id){"연결 사업장을 확인하십시오."}
        require(d.events.size in 1..100&&d.events.map{it.id}.distinct().size==d.events.size){"사실 기록은 1~100건이어야 합니다."}
        require(d.incidentReportState in reportStates){"보고 상태를 확인하십시오."}
        val refs=ctx.evidence.filter{it.caseId==r.id}.map{it.id}.toSet()
        require(d.noticeId.isEmpty()||d.noticeId in refs){"요청 증빙이 현재 업무에 속하지 않습니다."}
        d.events.forEach{e->
            require(e.id.isNotBlank()&&e.id.length<=100&&BizCommon.validDate(e.date)){"일자 또는 식별자 오류"}
            require(e.kind in kinds&&e.issue.isNotBlank()&&e.issue.length<=150&&e.description.isNotBlank()&&e.description.length<=3000){"기록 유형·쟁점·내용을 확인하십시오."}
            require(e.evidenceIds.size<=5&&e.evidenceIds.distinct().size==e.evidenceIds.size&&e.evidenceIds.all{it in refs}){"현재 업무에 첨부된 증빙만 연결하십시오."}
        }
        return d.events.sortedWith(compareBy<BizFactEvent>{LocalDate.parse(it.date)}.thenBy{it.id})
    }
    fun refs(d:BizTimelineData)=(listOf(d.noticeId).filter{it.isNotEmpty()}+d.events.flatMap{it.evidenceIds}).distinct()
    fun summary(t:BizTask,r:BizRecord,ctx:BizContext,d:BizTimelineData):Map<String,Any>{
        val rows=checked(t,r,ctx,d)
        return mapOf("event_count" to rows.size,"first_date" to rows.first().date,"last_date" to rows.last().date,
            "by_kind" to kinds.associateWith{k->rows.count{it.kind==k}},"without_evidence_count" to rows.count{it.evidenceIds.isEmpty()},
            "linked_attachment_count" to refs(d).size,"report_state_user_record" to d.incidentReportState,
            "facts_independently_verified" to false,"official_report_confirmed" to false)
    }
    fun report(t:BizTask,r:BizRecord,ctx:BizContext,d:BizTimelineData):String=buildString{
        val rows=checked(t,r,ctx,d)
        val evidence=ctx.evidence.filter{it.caseId==r.id}.associateBy{it.id}
        appendLine("[사실·주장·증빙 타임라인 — 실제 사실 및 법적 판단 미검증]")
        appendLine(t.name)
        if(d.noticeId.isNotEmpty())appendLine("요청/고지: "+evidence.getValue(d.noticeId).label)
        if("incident_pack" in t.allowed_tools)appendLine("보고 상태: "+d.incidentReportState)
        rows.forEach{e->
            appendLine("\n"+e.date+" ["+e.kind+"] "+e.issue)
            appendLine(e.description)
            if(e.evidenceIds.isEmpty())appendLine("연결 증빙 없음")
            else e.evidenceIds.forEach{id->val v=evidence.getValue(id);appendLine("증빙: "+v.label+" / SHA-256 "+v.sha256)}
        }
        appendLine("\n증빙과 사실 관계의 적합성, 사고 원인, 법적 책임 및 기관 접수 여부는 별도 확인이 필요합니다.")
    }
    fun invoke(t:BizTask,r:BizRecord,n:String,a:JsonObject,ctx:BizContext):Triple<String,String,Any?>{
        fun block(msg:String)=Triple<String,String,Any?>("blocked",msg,null)
        if(t.id!=r.taskId||n !in handlers||n !in t.allowed_tools||a.get("case_ref")?.asString!=r.id)return block("현재 업무만 허용합니다.")
        val d=r.timelineData?:return Triple("needs_input","기기에서 사실과 증빙을 기록하십시오.",null)
        val claimed=a.getAsJsonArray("evidence_refs").map{it.asString}
        if(claimed.distinct().size!=claimed.size||claimed.toSet()!=refs(d).toSet())return block("저장된 기록의 연결 증빙과 일치하지 않습니다.")
        val valid=when(n){
            "dispute_facts"->d.noticeId.isNotBlank()&&a.get("notice_ref")?.asString==d.noticeId&&a.get("dispute_kind")?.asString==t.id
            "incident_pack"->a.get("incident_ref")?.asString==r.id&&a.get("rule_set_ref")?.asString=="user_provided"
            else->false
        }
        if(!valid)return block("기록 참조 또는 업무 유형을 확인하십시오.")
        return runCatching{Triple<String,String,Any?>("needs_review","사용자 기록의 일자·주장·증빙 연결 집계입니다. 실제 사실·원인·책임·신고는 확인하지 않았습니다.",summary(t,r,ctx,d))}
            .getOrElse{Triple("needs_input",it.message?:"사실 기록을 확인하십시오.",null)}
    }
}
