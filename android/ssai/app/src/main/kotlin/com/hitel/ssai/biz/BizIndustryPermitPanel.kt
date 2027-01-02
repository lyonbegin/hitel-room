package com.hitel.ssai.biz

import androidx.compose.runtime.*
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.platform.LocalContext
import com.hitel.ssai.*
import java.time.LocalDate
import java.time.ZoneId

@Composable internal fun BizIndustryPermitPanel(profile:BizBusiness,onSave:(BizBusinessOps)->Boolean,openTask:(BizIndustryPermitRule,String)->Unit){
    val ops=profile.ops?:BizBusinessOps()
    val uri=LocalUriHandler.current
    var filter by remember(profile.id){mutableStateOf("")}
    var selected by remember(profile.id){mutableStateOf<BizIndustryPermitRule?>(null)}
    var check by remember(profile.id,selected,ops.permitChecks){mutableStateOf(selected?.let{ops.permitChecks.orEmpty()[it.id]}?:BizIndustryPermitCheck())}
    var date by remember(profile.id,selected){mutableStateOf("")}
    var dateNote by remember(profile.id,selected){mutableStateOf("")}
    var confirm by remember(profile.id){mutableStateOf(false)}
    var calendarConfirm by remember(profile.id){mutableStateOf(false)}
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
                    if(item.scopeKind!="worker"){
                        Secondary("국세청 사업자등록·인허가 서류 안내"){runCatching{uri.openUri("https://www.nts.go.kr/nts/cm/cntnts/cntntsView.do?cntntsId=7778&mi=2444")}.onFailure{notice="국세청 안내 열기 실패"}}
                    }
                    Hint("개별 인허가가 불필요하다는 판정은 아닙니다. 실제 사업 범위 및 관할의 추가 확인이 필요합니다.")
                }else if(item.candidates.isEmpty())Hint("공식 민원 연결 미확인. 인허가 불필요라는 의미가 아닙니다.")
                item.candidates.forEach{candidate->
                    val rule=BizIndustryPermit.rule(candidate.ruleId)
                    if(rule!=null){
                        Label(rule.title,14f,600);Hint(candidate.condition)
                        Secondary("공식 조사 근거"){runCatching{uri.openUri(candidate.source)}.onFailure{notice="공식 근거 열기 실패"}}
                        Secondary("해당 민원 자료 준비"){selected=rule}
                    }
                }
            }
        }
    }else Hint("개별 업종 자료를 불러오지 못했습니다.")
    Section("공통 인허가 민원 전체 목록")
    Input("영업 유형·민원명 검색",filter,{filter=it.take(80)})
    BizIndustryPermit.rules.filter{filter.isBlank()||(it.title+" "+it.activity).contains(filter,true)}.forEach{r->
        val saved=ops.permitChecks.orEmpty()[r.id]
        CardBlock{
            Label(r.title,15f,700)
            Hint(r.activity+" · "+BizIndustryPermit.status(r,saved))
            Secondary("자료 확인·준비"){selected=r}
        }
    }
    selected?.let{r->
        CardBlock{
            Label(r.title,18f,700);Hint("관할 후보: "+r.authority);Hint(r.route)
            Secondary(if(r.officialUrl==null)"공식 민원 안내 열기" else "공식 기관 안내·서식 열기"){runCatching{uri.openUri(r.url)}.onFailure{notice="공식 안내 열기 실패"}}
            Hint("사업자의 실제 활동");BizIndustryPermit.activityStates.forEach{s->Pill(s,check.activity==s){check=check.copy(activity=s,checks=if(s=="실제 영업 해당")check.checks else emptyMap())}}
            if(check.activity=="실제 영업 해당")r.fields.forEach{f->
                Label(f,14f,600)
                BizIndustryPermit.fieldStates.forEach{s->Pill(s,(check.checks[f]?:"미확인")==s){check=check.copy(checks=check.checks+(f to s))}}
            }
            Input("확인 근거·조건·예외 메모",check.notes,{check=check.copy(notes=it.take(300))},multi=true)
            Primary("확인한 자료 저장"){confirm=true}
            if(confirm)Confirm("영업 및 자료 확인","공식 안내와 실제 사업 활동을 대조한 기록을 저장합니다. 법적 판정 또는 접수가 아닙니다.",{confirm=false}){
                confirm=false
                runCatching{val c=check.copy(checkedOn=LocalDate.now(ZoneId.of("Asia/Seoul")).toString());kotlin.check(BizIndustryPermit.update(ops,r.id,c,true).let(onSave))}
                    .onSuccess{notice="사업장에 검토 기록을 저장했습니다."}.onFailure{notice=it.message?:"저장 실패"}
            }
            val saved=ops.permitChecks.orEmpty()[r.id]
            if(saved!=null&&saved.activity=="실제 영업 해당"){
                Secondary("저장 기록으로 인허가 준비 업무 생성"){openTask(r,BizIndustryPermit.draft(r,saved))}
                Input("확인한 준비 날짜",date,{date=it.take(10)},placeholder="YYYY-MM-DD")
                Input("일정 확인 근거",dateNote,{dateNote=it.take(140)})
                Secondary("준비 일정 등록",BizCommon.validDate(date)&&dateNote.isNotBlank()){calendarConfirm=true}
                if(calendarConfirm)Confirm("일정 등록","직접 확인한 준비 날짜만 등록하며 법정 접수기한으로 확정하지 않습니다.",{calendarConfirm=false}){
                    calendarConfirm=false
                    runCatching{val e=BizIndustryPermit.event(r,date,dateNote,true);require(ops.events.none{it.id==e.id}){"동일 일정이 있습니다."};kotlin.check(onSave(ops.copy(events=ops.events+e)))}
                        .onSuccess{notice="준비 일정 등록 완료"}.onFailure{notice=it.message?:"일정 등록 실패"}
                }
            }
            Secondary("상세 닫기"){selected=null}
        }
    }
    if(notice.isNotBlank())Hint(notice)
}
