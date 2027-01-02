package com.hitel.ssai.biz

import androidx.compose.runtime.*
import com.hitel.ssai.*
import java.time.LocalDate
import java.time.ZoneId

@Composable internal fun BizHumanEventsPanel(t:BizTask,r:BizRecord,c:BizContext,enabled:Boolean,save:(BizRecord)->Boolean){
    val kinds=BizHumanEvents.kinds(t.id)
    if(kinds.isEmpty())return
    val business=c.profile?.id.orEmpty()
    fun blank()=BizHumanEvent(businessRef=business,kind=kinds.first(),date=LocalDate.now(ZoneId.of("Asia/Seoul")).toString())
    var d by remember(r.id,business){mutableStateOf(blank())}
    var expanded by remember(r.id,business){mutableStateOf(false)}
    var confirm by remember(r.id,business){mutableStateOf(false)}
    var deleting by remember(r.id,business){mutableStateOf<String?>(null)}
    var notice by remember(r.id,business){mutableStateOf("")}
    Section("업무 현장·처리 기록")
    Hint("사용자가 실제 수행하거나 확인한 일을 기록합니다. 개인 식별 정보와 평가 내용은 입력하지 마십시오. 기관 접수·적법성·채용 결정은 인증하지 않습니다.")
    if(business.isBlank()||business!=r.businessRef){Hint("사업장을 먼저 연결하십시오.");return}
    val all=r.humanEvents.orEmpty()
    val rows=all.filter{it.businessRef==business}
    Hint("현재 사업장 기록 ${rows.size}건")
    rows.sortedByDescending{it.date}.forEach{e->
        val valid=runCatching{BizHumanEvents.validate(t,r,c,e);true}.getOrDefault(false)
        Hint("${e.date} · ${e.kind} · 증빙 ${e.evidence.size}개 · "+if(valid)"사용자 기록" else "재확인 필요")
        Secondary("기록 보기·수정",enabled){d=e;expanded=true}
        Secondary("기록 삭제",enabled){deleting=e.id}
    }
    deleting?.let{id->Confirm("기록 삭제","선택 기록만 삭제합니다. 첨부 원본은 유지됩니다.",{deleting=null}){
        if(save(r.copy(humanEvents=all.filterNot{it.id==id}))){if(d.id==id)d=blank();notice="기록 삭제 완료"}
    }}
    Secondary(if(expanded)"기록 닫기" else "새 기록 작성",enabled){expanded=!expanded;if(expanded)d=blank()}
    if(expanded){
        kinds.forEach{k->Pill(k,d.kind==k){if(enabled)d=d.copy(kind=k)}}
        Input("실제 기록일 (YYYY-MM-DD)",d.date,{if(enabled)d=d.copy(date=it.take(10))})
        Input("기록자 내부 표시명",d.actor,{if(enabled)d=d.copy(actor=it.take(80))})
        Input("사실 요약 (개인정보 제외)",d.note,{if(enabled)d=d.copy(note=it.take(500))},multi=true)
        Hint("증빙 첨부는 선택이며 진위는 별도로 확인해야 합니다.")
        c.evidence.filter{it.caseId==r.id}.forEach{e->Pill(e.label,d.evidence[e.id]==e.sha256){if(enabled)d=d.copy(evidence=if(e.id in d.evidence)d.evidence-e.id else d.evidence+(e.id to e.sha256))}}
        if(d.evidence.any{(id,hash)->c.evidence.none{it.caseId==r.id&&it.id==id&&it.sha256==hash}})Secondary("변경된 증빙 연결 제거",enabled){d=d.copy(evidence=d.evidence.filter{(id,hash)->c.evidence.any{it.caseId==r.id&&it.id==id&&it.sha256==hash}})}
        Primary("사용자 확인 및 기록 저장",enabled){confirm=true}
        if(confirm)Confirm("실제 수행 기록 확인","위 내용은 이미 수행한 사실에 대한 본인 기록입니까? 기관이나 제3자의 인증은 아닙니다.",{confirm=false}){
            runCatching{
                BizHumanEvents.validate(t,r,c,d)
                val next=all.filterNot{it.id==d.id}+d
                require(next.size<=100){"업무당 최대 100건"}
                check(save(r.copy(humanEvents=next))){"저장 실패"}
            }.onSuccess{d=blank();expanded=false;notice="기록 저장 완료"}.onFailure{notice=it.message?:"기록 확인 필요"}
        }
    }
    if(notice.isNotBlank())Hint(notice)
}
