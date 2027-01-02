package com.hitel.ssai.biz

import androidx.compose.runtime.*
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.platform.LocalContext
import com.hitel.ssai.*
import java.time.LocalDate
import java.time.ZoneId

@Composable internal fun BizIndustryPermitPanel(profile:BizBusiness,onSave:(BizBusinessOps)->Boolean,openTask:(BizIndustryPermitRule,String,BizPermitCaseLink?)->Unit){
    val ops=profile.ops?:BizBusinessOps()
    val uri=LocalUriHandler.current
    var filter by remember(profile.id){mutableStateOf("")}
    var selected by remember(profile.id){mutableStateOf<BizIndustryPermitRule?>(null)}
    var selectedEntry by remember(profile.id){mutableStateOf<BizIndustryEntry?>(null)}
    val scopedRecord=selectedEntry?.let{entry->selected?.let{BizScopedPermit.saved(profile,entry.id,it.id)}}
    val scopedCurrent=scopedRecord?.let{BizScopedPermit.current(profile,it)}==true
    var check by remember(profile.id,selected,selectedEntry,ops.permitChecks,scopedRecord,scopedCurrent){
        mutableStateOf(if(selectedEntry==null)selected?.let{ops.permitChecks.orEmpty()[it.id]}?:BizIndustryPermitCheck()
            else scopedRecord?.takeIf{scopedCurrent}?.check?:BizIndustryPermitCheck())
    }
    var date by remember(profile.id,selected,selectedEntry){mutableStateOf("")}
    var dateNote by remember(profile.id,selected,selectedEntry){mutableStateOf("")}
    var confirm by remember(profile.id,selected,selectedEntry){mutableStateOf(false)}
    var calendarConfirm by remember(profile.id,selected,selectedEntry){mutableStateOf(false)}
    var notice by remember(profile.id){mutableStateOf("")}
    Section("실제 영업별 인허가 검토")
    Hint("등록 업종: "+profile.industry+". 영업 방식에 따라 복수 인허가가 필요할 수 있으며, 현재 "+BizIndustryPermit.rules.size+"개 조사 유형만 제공합니다. 이름만으로 법적 의무를 확정하지 않습니다.")
    val context=LocalContext.current
    val catalog=remember{runCatching{BizIndustryCatalog.read(context)}.getOrNull()}
    if(catalog!=null){
        val reviews=remember(catalog){BizIndustryPermitMapping.reviews(catalog)}
        val mapped=reviews.count{it.candidates.isNotEmpty()}
        Hint("개별 조사 현황: 공식 민원·등록 안내 후보 연결 "+mapped+"개 · 종사자 역할 분류 "+reviews.count{it.scopeKind=="worker"}+"개 · 업무범위·구매 역할 등 검토 "+reviews.count{it.scopeKind in setOf("scope","customer","unresolved")}+"개 / 선택 가능 "+reviews.count{it.entry.selectable}+"개. 아직 조사 중이며 인허가 전수 완료가 아닙니다.")
        val actual=BizIndustryRules.actual(catalog,ops)
        if(actual.isEmpty())Hint("사업장 실제 업종을 먼저 선택하면 업종별 후보를 표시합니다.")
        actual.map(BizIndustryPermitMapping::review).forEach{item->
            CardBlock{
                Label(item.entry.name+" · "+item.entry.platform,15f,700)
                Hint(item.status)
                if(item.scopeNote!=null){
                    Hint(item.scopeNote)
                    item.scopeSource?.let{source->Secondary("업무 범위 근거 열기"){runCatching{uri.openUri(source)}.onFailure{notice="근거 열기 실패"}}}
                    item.scopeCommonSource?.takeIf{it!=item.scopeSource}?.let{source->Secondary("공통 업무 범위 근거 열기"){runCatching{uri.openUri(source)}.onFailure{notice="공통 근거 열기 실패"}}}
                    if(item.scopeKind!="worker"){
                        Secondary("국세청 사업자등록·인허가 서류 안내"){runCatching{uri.openUri("https://www.nts.go.kr/nts/cm/cntnts/cntntsView.do?cntntsId=7778&mi=2444")}.onFailure{notice="국세청 안내 열기 실패"}}
                    }
                    Hint("개별 인허가가 불필요하다는 판정은 아닙니다. 실제 사업 범위 및 관할의 추가 확인이 필요합니다.")
                    if(BizScopeReview.eligible(item.entry.id))key(item.entry.id){BizScopeReviewPanel(profile,item.entry,onSave)}
                }else if(item.candidates.isEmpty())Hint("공식 민원 연결 미확인. 인허가 불필요라는 의미가 아닙니다.")
                item.candidates.forEach{candidate->
                    val rule=BizIndustryPermit.rule(candidate.ruleId)
                    if(rule!=null){
                        Label(rule.title,14f,600);Hint("업무 구분: "+rule.authorizationKind);Hint(candidate.condition)
                        Secondary("공식 조사 근거"){runCatching{uri.openUri(candidate.source)}.onFailure{notice="공식 근거 열기 실패"}}
                        val prior=BizScopedPermit.saved(profile,item.entry.id,rule.id)
                        Hint(if(prior!=null&&!BizScopedPermit.current(profile,prior))"사업장 또는 조사 근거 변경 — 재확인 필요" else BizIndustryPermit.status(rule,prior?.check))
                        Secondary("해당 업종 민원 자료 준비"){selectedEntry=item.entry;selected=rule}
                    }
                }
            }
        }
    }else Hint("개별 업종 자료를 불러오지 못했습니다.")
    Section("공통 인허가 민원 전체 목록")
    Hint("공통 검토는 개별 업종 기록을 대신하지 않습니다. 기존 공통 기록도 자동 복사되지 않습니다.")
    Input("영업 유형·민원명 검색",filter,{filter=it.take(80)})
    BizIndustryPermit.rules.filter{filter.isBlank()||(it.title+" "+it.activity).contains(filter,true)}.forEach{r->
        val saved=ops.permitChecks.orEmpty()[r.id]
        CardBlock{
            Label(r.title,15f,700)
            Hint(r.activity+" · "+BizIndustryPermit.status(r,saved))
            Secondary("공통 자료 확인·준비"){selectedEntry=null;selected=r}
        }
    }
    selected?.let{r->
        CardBlock{
            val entry=selectedEntry
            Label(r.title,18f,700);Hint("관할 후보: "+r.authority);Hint(r.route)
            Hint(entry?.let{"개별 업종: "+it.name+" ("+it.id+")"}?:"공통 민원 검토")
            entry?.let{BizIndustryPermitMapping.candidate(it.id,r.id)}?.let{candidate->
                Hint("적용 조건·예외: "+candidate.condition)
                Secondary("조건 조사 근거"){runCatching{uri.openUri(candidate.source)}.onFailure{notice="근거 열기 실패"}}
            }
            if(scopedRecord!=null&&!scopedCurrent)Hint("기존 개별 기록은 사업장 또는 조사 근거가 변경되어 재확인이 필요합니다.")
            Section("신청 경로 및 접수 직전 준비")
            BizPermitRoutes.options(r.id).forEach{o->
                Label(o.label,15f,700)
                Hint(o.evidenceLevel+" · 조사 "+BizPermitRoutes.asOf)
                Hint("공개 신청방법: "+o.channels.joinToString(" · "))
                Hint("신청인: "+o.applicant)
                Hint("공개 처리기간(신청 마감 아님): "+o.processing)
                Hint("신청서: "+o.form)
                Hint(o.path)
                Secondary("공식 공개 안내·서식"){runCatching{uri.openUri(o.source)}.onFailure{notice="공식 안내 열기 실패"}}
                o.extraSource?.let{url->Secondary("추가 공식 조사 근거"){runCatching{uri.openUri(url)}.onFailure{notice="공식 근거 열기 실패"}}}
                if(o.onlineListed){
                    Hint(o.auth)
                    o.onlineUrl?.takeIf{it!=o.source}?.let{url->
                        Secondary("기관 전자민원 안내 열기"){runCatching{uri.openUri(url)}.onFailure{notice="기관 경로 열기 실패"}}
                    }
                    if(o.auth==BizPermitRoutes.governmentAuth){
                        Secondary("정부24 인증서 사용 안내"){runCatching{uri.openUri(BizPermitRoutes.govAuth)}.onFailure{notice="인증 안내 열기 실패"}}
                        Secondary("법인회원 인증 안내"){runCatching{uri.openUri(BizPermitRoutes.govCorporateAuth)}.onFailure{notice="인증 안내 열기 실패"}}
                    }
                    Hint("관할·신청 유형·신청인 및 첨부자료를 대조하고 제출 전 중단하십시오. 로그인 이후 작성 화면은 아직 직접 검증하지 않았습니다.")
                }else Hint(BizPermitRoutes.offline)
            }
            Hint("앱에서 인증정보를 받거나 제출·결제·접수를 대신하지 않습니다.")
            Secondary(if(r.officialUrl==null)"공식 민원 안내 열기" else "공식 기관 안내·서식 열기"){runCatching{uri.openUri(r.url)}.onFailure{notice="공식 안내 열기 실패"}}
            Hint("사업자의 실제 활동");BizIndustryPermit.activityStates.forEach{s->Pill(s,check.activity==s){check=check.copy(activity=s,checks=if(s=="실제 영업 해당")check.checks else emptyMap(),documentChecks=if(s=="실제 영업 해당")check.documentChecks else null)}}
            if(check.activity=="실제 영업 해당")r.fields.forEach{f->
                Label(f,14f,600)
                BizIndustryPermit.fieldStates.forEach{s->Pill(s,(check.checks[f]?:"미확인")==s){check=check.copy(checks=check.checks+(f to s))}}
            }
            if(check.activity=="실제 영업 해당"){
                val guide=BizPermitDocuments.guide(r.id)
                Section("공식 첨부자료 확인")
                if(guide==null)Hint("개별 공식 첨부자료 목록은 추가 조사 필요. 해당 민원의 최신 제출서류에서 확인하십시오.")
                else{
                    Hint(guide.note+" · 조사 "+guide.asOf)
                    guide.openQuestions?.let{Hint("추가 확인 필요: "+it)}
                    Secondary("공식 구비자료 안내"){runCatching{uri.openUri(guide.source)}.onFailure{notice="공식 구비자료 열기 실패"}}
                    guide.additionalSources.forEach{source->Secondary("추가 공식 근거 열기"){runCatching{uri.openUri(source)}.onFailure{notice="공식 근거 열기 실패"}}}
                    guide.documents.forEach{d->
                        Label(d.title,14f,600);Hint(d.label+" · "+d.condition)
                        d.states.forEach{s->Pill(s,(check.documentChecks.orEmpty()[d.id]?:"미확인")==s){check=check.copy(documentChecks=check.documentChecks.orEmpty()+(d.id to s))}}
                    }
                    Hint("공동이용은 실제 기관 동의 및 확인이 된 경우만 선택하십시오. 준비 확인은 접수 완료가 아닙니다.")
                }
            }
            Input("확인 근거·조건·예외 메모",check.notes,{check=check.copy(notes=it.take(300))},multi=true)
            Primary("확인한 자료 저장"){confirm=true}
            if(confirm)Confirm("영업 및 자료 확인","공식 안내와 실제 사업 활동을 대조한 기록을 저장합니다. 법적 판정 또는 접수가 아닙니다.",{confirm=false}){
                confirm=false
                runCatching{val c=check.copy(checkedOn=LocalDate.now(ZoneId.of("Asia/Seoul")).toString());kotlin.check((if(entry==null)BizIndustryPermit.update(ops,r.id,c,true) else BizScopedPermit.update(profile,entry.id,r.id,c,true)).let(onSave))}
                    .onSuccess{notice="사업장에 검토 기록을 저장했습니다."}.onFailure{notice=it.message?:"저장 실패"}
            }
            val saved=if(entry==null)ops.permitChecks.orEmpty()[r.id] else scopedRecord?.takeIf{scopedCurrent}?.check
            if(saved!=null&&saved.activity=="실제 영업 해당"){
                Secondary("저장 기록으로 인허가 준비 업무 생성"){openTask(r,if(entry==null)BizIndustryPermit.draft(r,saved) else BizScopedPermit.draft(profile,entry,r,requireNotNull(scopedRecord)),if(entry==null)null else BizPermitCase.bind(profile,requireNotNull(scopedRecord),r.taskId))}
                Input("확인한 준비 날짜",date,{date=it.take(10)},placeholder="YYYY-MM-DD")
                Input("일정 확인 근거",dateNote,{dateNote=it.take(140)})
                Secondary("준비 일정 등록",BizCommon.validDate(date)&&dateNote.isNotBlank()){calendarConfirm=true}
                if(calendarConfirm)Confirm("일정 등록","직접 확인한 준비 날짜만 등록하며 법정 접수기한으로 확정하지 않습니다.",{calendarConfirm=false}){
                    calendarConfirm=false
                    runCatching{val e=if(entry==null)BizIndustryPermit.event(r,date,dateNote,true) else BizScopedPermit.event(profile,entry,r,requireNotNull(scopedRecord),date,dateNote,true);val old=ops.events.firstOrNull{it.id==e.id};require(old==null||(entry!=null&&!BizScopedPermit.eventCurrent(profile,old)&&old.source!="사용자 수정 일정")){"동일 일정이 있습니다."};kotlin.check(onSave(ops.copy(events=ops.events.filterNot{it.id==e.id}+e)))}
                        .onSuccess{notice="준비 일정 등록 완료"}.onFailure{notice=it.message?:"일정 등록 실패"}
                }
            }
            Secondary("상세 닫기"){selected=null;selectedEntry=null}
        }
    }
    if(notice.isNotBlank())Hint(notice)
}
