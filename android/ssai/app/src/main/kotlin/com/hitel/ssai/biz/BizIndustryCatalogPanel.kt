package com.hitel.ssai.biz

import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.unit.dp
import com.hitel.ssai.*
import java.time.LocalDate
import java.time.ZoneId

@Composable private fun IndustryFilters(labels:List<String>,selected:String,change:(String)->Unit){
    Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),horizontalArrangement=Arrangement.spacedBy(6.dp)){
        labels.forEach{Pill(it,selected==it){change(it)}}
    }
}
@Composable private fun IndustryPages(size:Int,page:Int,change:(Int)->Unit){
    val last=(size-1).coerceAtLeast(0)/12
    Row(Modifier.fillMaxWidth(),horizontalArrangement=Arrangement.spacedBy(6.dp)){
        Secondary("이전",page>0){change(page-1)}
        Hint("${page+1} / ${last+1} · ${size}건")
        Secondary("다음",page<last){change(page+1)}
    }
}
@Composable internal fun BizIndustryProfilePanel(profile:BizBusiness,onSave:(BizBusinessOps)->Boolean){
    val context=LocalContext.current;val uri=LocalUriHandler.current
    val catalog=remember{runCatching{BizIndustryCatalog.read(context)}.getOrNull()}
    Section("사업장 실제 업종·서비스")
    if(catalog==null){Hint("업종 조사 자료를 불러오지 못했습니다.");return}
    val ops=profile.ops?:BizBusinessOps()
    var selected by remember(profile.id,ops.industrySourceIds){mutableStateOf(ops.industrySourceIds.orEmpty().toSet())}
    var search by remember(profile.id){mutableStateOf("")}
    var platform by remember(profile.id){mutableStateOf("전체")}
    var page by remember(profile.id){mutableStateOf(0)}
    var confirm by remember(profile.id){mutableStateOf(false)}
    var notice by remember(profile.id){mutableStateOf("")}
    var showReservations by remember(profile.id){mutableStateOf(false)}
    Hint("원본 ${catalog.index.count}개 · 선택 가능 ${catalog.entries.count{it.selectable}}개 · 최대 20개. 조사 플랫폼 분류이며 표준산업분류·법정 등록 업종이 아닙니다. 실제 영업 내용을 복수 선택하십시오.")
    Hint("사업장 설정 업종: "+profile.industry+" / 선택 ${selected.size}개")
    val registered=BizProfileSources.registrationFields.filter{BizProfileSources.field(ops.identity,it).isNotBlank()}
    if(registered.isNotEmpty())registered.forEach{f->Hint(f+": "+BizProfileSources.field(ops.identity,f)+" · "+if(BizProfileSources.valid(ops,f))"등록 자료 사용자 대조" else "직접 입력 또는 재확인 필요")}
    else Hint("등록업태·종목은 자료 관리 또는 기관 연결에서 따로 확인하십시오.")
    Secondary("사업자등록 정정 공식 안내"){runCatching{uri.openUri("https://www.nts.go.kr/taxpayer_advocate/na/ntt/selectNttInfo.do?nttSn=1302766")}.onFailure{notice="공식 안내 열기 실패"}}
    BizIndustrySupplementPanel(profile,onSave,selected.size)
    catalog.selected(selected.toList()).forEach{e->Secondary(e.name+" · "+e.platform+" 선택 해제"){selected=selected-e.id;page=0}}
    Input("업종·서비스 검색",search,{search=it.take(80);page=0})
    IndustryFilters(listOf("전체","크몽","숨고","네이버 플레이스","당근"),platform){platform=it;page=0}
    val filtered=remember(catalog,search,platform){catalog.entries.filter{e->e.selectable&&(platform=="전체"||e.platform==platform)&&(search.isBlank()||listOf(e.name,e.major,e.middle,e.group).any{it.contains(search,true)})}}
    // Show only a small page at a time; the surrounding business page already scrolls.
    val currentPage=page.coerceAtMost((filtered.size-1).coerceAtLeast(0)/12)
    IndustryPages(filtered.size,currentPage){page=it}
    filtered.drop(currentPage*12).take(12).forEach{e->
        CardBlock{
            Label(e.name,15f,700);Hint(listOf(e.platform,e.major,e.middle).filter{it.isNotBlank()}.joinToString(" · "))
            Hint("조사 분류: "+e.group+" · "+e.verification+" ("+e.checked+")")
            Pill(if(e.id in selected)"선택됨 · 해제" else "내 영업에 해당",e.id in selected){
                if(e.id in selected)selected=selected-e.id else if(selected.size+BizIndustrySupplement.selected(ops)<20)selected=selected+e.id else notice="최대 20개까지 선택 가능합니다."
            }
            if(BizReferences.safeUrl(e.source))Secondary("원본 분류 출처"){runCatching{uri.openUri(e.source)}.onFailure{notice="출처 열기 실패"}}
        }
    }
    Secondary(if(showReservations)"예약 분류 8종 접기" else "영업 분류가 아닌 예약 방식 8종 보기"){showReservations=!showReservations}
    if(showReservations)catalog.entries.filter{!it.selectable}.forEach{e->
        val review=BizIndustryPermitMapping.review(e)
        CardBlock{
            Label(e.name+" · 예약 형식",15f,700)
            Hint(review.scopeNote.orEmpty())
            review.scopeSource?.let{source->Secondary("공식 예약 방식 안내"){runCatching{uri.openUri(source)}.onFailure{notice="예약 안내 열기 실패"}}}
        }
    }
    Primary("사업장 업종 선택 저장",selected!=ops.industrySourceIds.orEmpty().toSet()){confirm=true}
    if(confirm)Confirm("실제 영업 확인","선택한 서비스가 실제 사업 내용과 일치하는지 확인하십시오. 기존 업종 의무 검토는 조건 변경 시 재확인 대상으로 표시합니다.",{confirm=false}){
        confirm=false
        runCatching{kotlin.check(onSave(BizIndustryRules.select(catalog,ops,selected.toList(),true)))}
            .onSuccess{notice="업종 선택을 저장했습니다. 업종 의무 메뉴에서 검토하십시오."}.onFailure{notice=it.message?:"저장 실패"}
    }
    if(notice.isNotBlank())Hint(notice)
}
@Composable internal fun BizSectorDutyPanel(profile:BizBusiness,onSave:(BizBusinessOps)->Boolean){
    val context=LocalContext.current;val uri=LocalUriHandler.current
    val catalog=remember{runCatching{BizSectorDutyCatalog.read(context)}.getOrNull()}
    val industries=remember{runCatching{BizIndustryCatalog.read(context)}.getOrNull()}
    Section("업종·시설별 의무 검토")
    if(catalog==null||industries==null){Hint("업종 의무 조사 자료를 열지 못했습니다.");return}
    val ops=profile.ops?:BizBusinessOps()
    val chosen=BizIndustryRules.actual(industries,ops)
    val suggested=BizIndustryRules.suggested(chosen)
    var mode by remember(profile.id){mutableStateOf(if(suggested.isEmpty())"전체" else "추천 후보")}
    var group by remember(profile.id){mutableStateOf("전체 분야")}
    var search by remember(profile.id){mutableStateOf("")}
    var page by remember(profile.id){mutableStateOf(0)}
    var selected by remember(profile.id){mutableStateOf("")}
    val entry=catalog.entries.firstOrNull{it.id==selected}
    var state by remember(profile.id,selected,ops.sectorReviews){mutableStateOf(entry?.let{ops.sectorReviews.orEmpty()[it.id]?.state}?:"추가 확인 필요")}
    var note by remember(profile.id,selected,ops.sectorReviews){mutableStateOf(entry?.let{ops.sectorReviews.orEmpty()[it.id]?.note}.orEmpty())}
    var date by remember(profile.id,selected){mutableStateOf("")}
    var dateNote by remember(profile.id,selected){mutableStateOf("")}
    var confirm by remember(profile.id,selected){mutableStateOf(false)}
    var calConfirm by remember(profile.id,selected){mutableStateOf(false)}
    var notice by remember(profile.id){mutableStateOf("")}
    Hint("기존 조사표 ${catalog.asOf} 기준 · 법정·행정 검토 118건 및 현장 점검 4건. 자동 추천은 검색 범위를 좁히는 보조 기능입니다. 누락·예외·개정 여부 및 관할 기준을 직접 확인해야 합니다.")
    Hint(if(chosen.isEmpty())"업종 인허가 메뉴에서 실제 영업을 선택하면 추천 후보를 확인할 수 있습니다." else "선택: "+chosen.joinToString(" · "){it.name})
    val statuses=remember(profile,catalog){catalog.entries.groupingBy{BizSectorDutyReview.status(profile,it)}.eachCount()}
    Hint(statuses.entries.joinToString(" · "){it.key+" "+it.value+"건"})
    IndustryFilters(if(suggested.isEmpty())listOf("전체") else listOf("전체","추천 후보"),mode){mode=it;group="전체 분야";page=0}
    val base=catalog.entries.filter{mode!="추천 후보"||it.group in suggested||suggested.isEmpty()}
    IndustryFilters(listOf("전체 분야")+base.map{it.group}.distinct().sorted(),group){group=it;page=0}
    Input("의무·조건 검색",search,{search=it.take(80);page=0})
    val filtered=base.filter{(group=="전체 분야"||it.group==group)&&(search.isBlank()||listOf(it.title,it.condition,it.provider).any{v->v.contains(search,true)})}
    val currentPage=page.coerceAtMost((filtered.size-1).coerceAtLeast(0)/12)
    if(entry==null){
        IndustryPages(filtered.size,currentPage){page=it}
        filtered.drop(currentPage*12).take(12).forEach{e->
            CardBlock{
                Label(e.title,15f,700)
                Hint(e.group+" · "+e.type+" · "+BizSectorDutyReview.status(profile,e))
                Secondary("조건·근거·검토 기록"){selected=e.id}
            }
        }
    }
    entry?.let{e->
        CardBlock{
            Label(e.title,18f,700);Hint(e.type+" · "+e.provider+" · 조사일 "+e.asOf)
            Label("조사 당시 적용 조건",14f,700);Hint(e.condition)
            Label("확인 자료",14f,700);Hint(e.evidence)
            Label("준비자료 예시",14f,700);Hint(e.preparation)
            Hint(e.warning+" · 현재 법령·기관 안내에서 다시 확인하십시오.")
            if(BizReferences.safeUrl(e.source))Secondary("조사 근거 사이트 열기"){runCatching{uri.openUri(e.source)}.onFailure{notice="출처 열기 실패"}}
            Hint("저장 상태: "+BizSectorDutyReview.status(profile,e))
            BizSectorDutyReview.states.forEach{s->Pill(s,state==s){state=s}}
            Input("적용·미적용 확인 근거, 예외 또는 추가 확인 사항",note,{note=it.take(500)},multi=true)
            Primary("검토 기록 저장",note.isNotBlank()){confirm=true}
            if(confirm)Confirm("검토 기록 저장","실제 사업 조건과 조사 근거를 비교하여 직접 판단한 기록을 보존합니다. 법적 판정이나 접수 완료를 의미하지 않습니다.",{confirm=false}){
                confirm=false
                runCatching{kotlin.check(onSave(BizSectorDutyReview.save(profile,e,state,LocalDate.now(ZoneId.of("Asia/Seoul")).toString(),note,true)))}
                    .onSuccess{notice="검토 기록을 저장했습니다."}.onFailure{notice=it.message?:"저장 실패"}
            }
            if(BizSectorDutyReview.status(profile,e)=="사용자가 적용 확인"){
                Input("직접 확인한 준비 날짜",date,{date=it.take(10)},placeholder="YYYY-MM-DD")
                Input("날짜 확인 근거",dateNote,{dateNote=it.take(140)})
                Secondary("사업장 캘린더에 등록",BizCommon.validDate(date)&&dateNote.isNotBlank()){calConfirm=true}
                if(calConfirm)Confirm("준비 일정 등록","사용자가 확인한 날짜만 준비 일정으로 저장합니다. 같은 날짜의 재확인 필요 일정은 새 근거로 갱신하며 이전 완료 표시는 이어받지 않습니다. 신고·검사 기한을 자동 확정하지 않습니다.",{calConfirm=false}){
                    calConfirm=false
                    runCatching{kotlin.check(onSave(BizSectorDutyReview.register(profile,e,date,dateNote,catalog,true)))}
                        .onSuccess{notice="사업장 캘린더 일정 등록 완료"}.onFailure{notice=it.message?:"등록 실패"}
                }
            }
            Secondary("목록으로"){selected=""}
        }
    }
    if(notice.isNotBlank())Hint(notice)
}
