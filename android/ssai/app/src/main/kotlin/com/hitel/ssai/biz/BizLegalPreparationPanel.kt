package com.hitel.ssai.biz

import androidx.compose.runtime.*
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.foundation.text.selection.SelectionContainer
import com.hitel.ssai.*

@Composable internal fun BizLegalPreparationPanel(t:BizTask,r:BizRecord,c:BizContext,enabled:Boolean,save:(BizRecord)->Boolean,useDraft:(String)->Unit){
    val s=BizLegalPreparation.spec(t.id)?:return
    val business=c.profile?.id.orEmpty()
    val uri=LocalUriHandler.current
    val stored=r.legalPreparation?.takeIf{it.businessRef==business}
    var d by remember(r.id,business){mutableStateOf(stored?:BizLegalPreparationData(businessRef=business))}
    var expanded by remember(r.id,business){mutableStateOf(false)}
    var confirm by remember(r.id,business){mutableStateOf(false)}
    var replace by remember(r.id,business){mutableStateOf(false)}
    var notice by remember(r.id,business){mutableStateOf("")}
    Section(s.title)
    Hint("공식 안내에 따른 내부 검토 항목입니다. 이름·주민번호·주소·계좌·인증정보를 입력하지 말고 내부 표시명과 확보 상태를 기록하십시오. 모르는 사실은 미확인 사유로 표시하십시오.")
    Secondary("공식 안내 확인"){runCatching{uri.openUri(s.source)}.onFailure{notice="공식 안내 페이지를 열지 못했습니다."}}
    if(business.isBlank()||business!=r.businessRef){Hint("사업장을 먼저 연결하십시오.");return}
    val valid=runCatching{BizLegalPreparation.verified(t,r,c,d);true}.getOrDefault(false)
    Hint(if(valid)"현재 입력·첨부 사용자 확인됨. 법적 적격성 미검증." else "미입력 "+BizLegalPreparation.missing(t,d).size+"개 · 현재 자료 확인 필요")
    Secondary(if(expanded)"검토안 닫기" else "검토안 작성"){expanded=!expanded}
    if(!expanded)return
    s.fields.forEach{f->Input(f,d.fields[f].orEmpty(),{v->if(enabled)d=d.copy(fields=d.fields+(f to v.take(3000)),confirmedDigest="")},multi=true)}
    Hint(if(s.evidenceRequired)"사실을 뒷받침하는 현재 업무 증빙을 최소 1개 연결하십시오." else "증빙 첨부는 선택입니다. 실제 기관 발급과 별개입니다.")
    c.evidence.filter{it.caseId==r.id}.forEach{e->Pill(e.label,d.evidence[e.id]==e.sha256){if(enabled)d=d.copy(evidence=if(e.id in d.evidence)d.evidence-e.id else d.evidence+(e.id to e.sha256),confirmedDigest="")}}
    if(d.evidence.keys.any{id->c.evidence.none{it.caseId==r.id&&it.id==id&&it.sha256==d.evidence[id]}}){
        Secondary("변경·삭제된 증빙 연결 제거",enabled){d=d.copy(evidence=d.evidence.filter{(id,hash)->c.evidence.any{it.caseId==r.id&&it.id==id&&it.sha256==hash}},confirmedDigest="")}
    }
    Secondary("작성 중인 검토안 저장",enabled){if(save(r.copy(legalPreparation=d.copy(confirmedDigest=""))))notice="작성 중 자료를 저장했습니다."}
    Primary("현재 입력 및 증빙 확인·저장",enabled){confirm=true}
    if(confirm)Confirm("현재 자료 확인","본인 또는 적법한 권한으로 사실 자료를 확인하셨습니까? 법률 판단·발급·접수는 이루어지지 않습니다.",{confirm=false}){
        runCatching{val checked=BizLegalPreparation.acknowledge(t,r,c,d);check(save(r.copy(legalPreparation=checked)));checked}
            .onSuccess{d=it;notice="확인 기록을 저장했습니다."}.onFailure{notice=it.message?:"자료 확인 필요"}
    }
    if(valid){
        val draft=BizLegalPreparation.draft(t,r,c,d)
        SelectionContainer{Hint(draft)}
        Secondary("검토용 문서로 사용",enabled){replace=true}
        if(replace)Confirm("검토용 문서 반영","현재 검토용 초안을 이 입력안으로 바꿉니다. 공식 사이트에 전송하지 않습니다.",{replace=false}){useDraft(draft)}
    }
    if(notice.isNotBlank())Hint(notice)
}
