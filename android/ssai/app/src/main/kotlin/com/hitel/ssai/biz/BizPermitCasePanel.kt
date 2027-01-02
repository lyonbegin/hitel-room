package com.hitel.ssai.biz

import androidx.compose.runtime.*
import androidx.compose.ui.platform.LocalUriHandler
import com.hitel.ssai.*

@Composable internal fun BizPermitCasePanel(t:BizTask,r:BizRecord,c:BizContext,enabled:Boolean,save:(BizRecord)->Boolean){
    val link=r.permitCaseLink?:return
    val rule=BizIndustryPermit.rule(link.ruleId)?:return
    val uri=LocalUriHandler.current
    val scope=BizPermitCase.resolve(r,c.profile)
    val missing=BizPermitCase.missing(r,c.profile)
    val routes=BizPermitCase.routes(r)
    var key by remember(r.id){mutableStateOf(r.permitCaseRouteReview?.routeKey.orEmpty())}
    var note by remember(r.id){mutableStateOf(r.permitCaseRouteReview?.note.orEmpty())}
    var confirm by remember(r.id){mutableStateOf(false)}
    var notice by remember(r.id){mutableStateOf("")}
    Section("개별 업종 인허가 · "+rule.title)
    Hint("업종 ID: "+link.industryId+" · 사업장: "+(c.profile?.name?:"미확인"))
    BizIndustryPermitMapping.candidate(link.industryId,link.ruleId)?.let{Hint(it.condition)}
    Hint("관할 후보: "+rule.authority)
    if(scope==null){Hint("원본 검토가 변경되었습니다. 업종 인허가 메뉴에서 재검토 후 새 업무를 만드십시오.");return}
    rule.fields.forEach{Hint(it+": "+(scope.check.checks[it]?:"미확인"))}
    BizPermitDocuments.guide(rule.id)?.let{g->
        Hint("공개 자료 근거: "+g.asOf)
        Secondary("구비자료 공식 안내"){runCatching{uri.openUri(g.source)}.onFailure{notice="안내 열기 실패"}}
        g.documents.forEach{d->Hint(d.title+" · "+d.condition+" · "+(scope.check.documentChecks.orEmpty()[d.id]?:"미확인"))}
        g.openQuestions?.let{Hint("추가 조사 필요: "+it)}
    }
    if(routes.isEmpty())Hint("개별 공개 경로 미등록 — 실제 기관에서 확인해야 합니다.")
    routes.forEach{(id,route)->
        CardBlock{
            Label(route.label,15f,700)
            Hint(route.channels.joinToString(" · ")+" / "+route.applicant)
            Hint("신청서: "+route.form);Hint(route.path)
            Secondary("공식 공개 안내"){runCatching{uri.openUri(route.source)}.onFailure{notice="안내 열기 실패"}}
            route.onlineUrl?.takeIf{it!=route.source}?.let{url->Secondary("기관 전자민원 안내"){runCatching{uri.openUri(url)}.onFailure{notice="안내 열기 실패"}}}
            Pill("이 경로 직접 대조",key==id){if(enabled)key=id}
        }
    }
    Hint("공개 안내 기반입니다. 신청 가능 여부, 로그인 이후 화면, 최종 접수는 앱에서 검증하지 않았습니다.")
    if(r.permitCaseRouteReview!=null)Hint(if(BizPermitCase.routeDigest(r,c,r.permitCaseRouteReview.routeKey)!=null)"사용자 직접 대조 기록 유효" else "이전 대조 기록 재확인 필요")
    missing.take(8).forEach{Hint(it)}
    Input("실제 관할·신청 유형·첨부자료·추가 조사 확인 근거",note,{note=it.take(500)},multi=true)
    Primary("이 인허가 경로 직접 대조 기록",enabled&&t.id==r.taskId&&missing.isEmpty()&&key in routes&&note.isNotBlank()&&r.draft.isNotBlank()){confirm=true}
    if(confirm)Confirm("개별 인허가 경로 대조","직접 확인한 경로 및 자료만 기록합니다. 허가 적합성, 인증 또는 접수 완료를 뜻하지 않습니다.", {confirm=false}){
        confirm=false
        runCatching{check(save(r.copy(permitCaseRouteReview=BizPermitCase.review(r,c,key,note,true))))}
            .onSuccess{notice="사용자 확인 기록 저장"}.onFailure{notice=it.message?:"기록 저장 실패"}
    }
    if(notice.isNotBlank())Hint(notice)
}
