package com.hitel.ssai.biz

import android.Manifest
import android.content.Intent
import android.provider.CalendarContract
import android.provider.OpenableColumns
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import android.os.Build
import android.content.pm.PackageManager
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material3.TextButton
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.unit.dp
import com.hitel.ssai.*
import java.time.LocalDate
import java.time.YearMonth
import java.time.ZoneId

@Composable internal fun BizBusinessCalendar(profile:BizBusiness,records:List<BizRecord>,catalog:BizCatalog,
    onSave:(BizBusinessOps)->Boolean,openCase:(String)->Unit,createCase:(BizScheduleEvent,LocalDate)->Unit){
    val ops=profile.ops?:BizBusinessOps()
    val context=LocalContext.current;val uri=LocalUriHandler.current
    val today=LocalDate.now(ZoneId.of("Asia/Seoul"))
    var selected by remember(profile.id){mutableStateOf(today)}
    var month by remember(profile.id){mutableStateOf(YearMonth.from(today))}
    var view by remember(profile.id){mutableStateOf("월간")}
    var category by remember(profile.id){mutableStateOf("전체")}
    var editing by remember(profile.id){mutableStateOf<BizScheduleEvent?>(null)}
    var remove by remember(profile.id){mutableStateOf<BizScheduleEvent?>(null)}
    var notice by remember(profile.id){mutableStateOf("")}
    var seed by remember(profile.id){mutableStateOf<BizScheduleEvent?>(null)}
    var imported by remember(profile.id){mutableStateOf<List<BizScheduleEvent>?>(null)}
    var exportConfirm by remember(profile.id){mutableStateOf(false)}
    var officialCandidates by remember(profile.id){mutableStateOf(emptyList<BizScheduleEvent>())}
    var fetching by remember(profile.id){mutableStateOf(false)}
    var showQueue by remember(profile.id){mutableStateOf(false)}
    var candidateDataset by remember(profile.id){mutableStateOf("")}
    var candidatePage by remember(profile.id){mutableStateOf(0)}
    val knownTasks=remember(catalog.tasks){catalog.tasks.map{it.id}.toSet()}
    val sector=remember{runCatching{BizSectorDutyCatalog.read(context)}.getOrNull()}
    val staleIds=remember(profile,knownTasks,sector){BizCalendarIntake.staleIds(ops.events,ops.datasets,knownTasks)+ops.events.filter{!BizSectorDutyReview.eventCurrent(profile,it,sector)||!BizScopedPermit.eventCurrent(profile,it)}.map{it.id}}
    val exportable=ops.events.filter{it.id !in staleIds}
    val scope=rememberCoroutineScope()
    val scheduleFile=rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()){file->
        if(file!=null)scope.launch{
            try{imported=withContext(Dispatchers.IO){
                val n=context.contentResolver.query(file,arrayOf(OpenableColumns.DISPLAY_NAME),null,null,null)?.use{c->if(c.moveToFirst())c.getString(0) else null}.orEmpty()
                val b=context.contentResolver.openInputStream(file)?.use(BizSpreadsheet::read)?:error("파일 열기 실패")
                BizCalendarFiles.import(BizSpreadsheet.parse(b,n.ifBlank{"일정.csv"},"공통"),catalog.tasks.map{it.id}.toSet())
            };notice="가져올 일정을 확인하십시오."}catch(e:kotlinx.coroutines.CancellationException){throw e}catch(e:Exception){notice=e.message?:"일정 파일 오류"}
        }
    }
    val template=rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("text/csv")){file->
        if(file!=null)runCatching{context.contentResolver.openOutputStream(file)?.use{it.write(BizSpreadsheet.csv(BizCalendarFiles.columns))}?:error("저장 실패")}.onSuccess{notice="일정 양식을 저장했습니다."}.onFailure{notice="양식 저장 실패"}
    }
    val ics=rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("text/calendar")){file->
        if(file!=null)runCatching{context.contentResolver.openOutputStream(file)?.use{it.write(BizCalendarFiles.ics(exportable))}?:error("저장 실패")}.onSuccess{notice="확인 가능한 사업장 등록 일정을 ICS 파일로 저장했습니다."}.onFailure{notice="일정 파일 저장 실패"}
    }

    val permission=rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()){granted->
        if(granted){if(onSave(ops.copy(remindersEnabled=true)))notice="일일 업무 알림을 설정했습니다."}
        else notice="알림 권한이 거부되었습니다. 캘린더에서 직접 확인할 수 있습니다."
    }
    fun changeMonth(n:Long){month=month.plusMonths(n);selected=month.atDay(1)}
    fun put(e:BizScheduleEvent):Boolean{
        return runCatching{BizOperations.validateEvent(e);require(e.taskId.isBlank()||catalog.tasks.any{it.id==e.taskId}){"알 수 없는 업무 ID입니다."}
            check(onSave(ops.copy(events=ops.events.filter{it.id!=e.id}+e)));true}.getOrElse{notice=it.message?:"저장 실패";false}
    }
    fun filtered(from:LocalDate,to:LocalDate)=BizOperations.calendar(profile,records,catalog,from,to).filter{category=="전체"||it.event.category==category}
    val visible=filtered(month.atDay(1),month.atEndOfMonth())
    val weekStart=selected.minusDays((selected.dayOfWeek.value%7).toLong())
    val monthStart=month.atDay(1).minusDays((month.atDay(1).dayOfWeek.value%7).toLong())
    val gridOccurrences=when(view){"주간"->filtered(weekStart,weekStart.plusDays(6));"월간"->filtered(monthStart,monthStart.plusDays(41));else->visible}
    val queue=BizCalendarIntake.queue(filtered(today.minusDays(90),today.plusDays(90)).filter{it.event.id !in staleIds},today)
    Section("사업자 캘린더")
    Hint("사업장별 사용자 일정과 연결된 업무 기한을 함께 표시합니다. 완료 표시는 내부 업무 확인이며 기관 접수·납부 확인이 아닙니다.")
    Hint(listOf("기한 경과","오늘","준비 시작","예정").joinToString(" · "){it+" "+queue[it].orEmpty().size+"건"})
    Secondary(if(showQueue)"업무 준비 목록 닫기" else "업무 준비 목록 열기"){showQueue=!showQueue}
    if(showQueue){
        Hint("오늘 기준 앞뒤 90일의 미완료 일정입니다. 등록된 날짜와 준비 전 일수 기준이며 법정기한 판단이 아닙니다.")
        listOf("기한 경과","오늘","준비 시작","예정").forEach{group->
            val items=queue[group].orEmpty()
            if(items.isNotEmpty()){
                Label(group+" · "+items.size+"건",14f,700)
                items.take(10).forEach{o->Secondary(o.date.toString()+" "+o.event.title.take(70)){selected=o.date;month=YearMonth.from(o.date);view="월간";category=o.event.category;showQueue=false}}
                if(items.size>10)Hint("그 외 "+(items.size-10)+"건은 해당 월 목록에서 확인하십시오.")
            }
        }
    }
    Row(horizontalArrangement=Arrangement.spacedBy(6.dp)){Secondary("이전 달"){changeMonth(-1)};Label(month.toString(),18f,700);Secondary("다음 달"){changeMonth(1)}}
    Row(horizontalArrangement=Arrangement.spacedBy(6.dp)){
        listOf("월간","주간","목록").forEach{v->Pill(v,view==v){view=v}}
        Secondary("오늘"){selected=today;month=YearMonth.from(today)}
    }
    Row(Modifier.horizontalScroll(rememberScrollState()),horizontalArrangement=Arrangement.spacedBy(6.dp)){
        (listOf("전체")+BizOperations.categories).forEach{c->Pill(c,category==c){category=c}}
    }
    if(view!="목록"){
        Row(Modifier.fillMaxWidth()){listOf("일","월","화","수","목","금","토").forEach{d->Box(Modifier.weight(1f)){Text(d)}}}
        val first=month.atDay(1);val start=first.minusDays((first.dayOfWeek.value%7).toLong())
        val dates=if(view=="월간")List(42){start.plusDays(it.toLong())} else {
            val week=selected.minusDays((selected.dayOfWeek.value%7).toLong());List(7){week.plusDays(it.toLong())}
        }
        dates.chunked(7).forEach{week->
            Row(Modifier.fillMaxWidth()){
                week.forEach{d->
                    val count=gridOccurrences.count{it.date==d}
                    Box(Modifier.weight(1f)){
                        TextButton(onClick={selected=d;month=YearMonth.from(d)},contentPadding=PaddingValues(0.dp)){
                            Column{Text((if(d==selected)"●" else "")+d.dayOfMonth);if(count>0)Text(count.toString()+"건")}
                        }
                    }
                }
            }
        }
        if(view=="주간")Row{Secondary("이전 주"){selected=selected.minusWeeks(1);month=YearMonth.from(selected)};Secondary("다음 주"){selected=selected.plusWeeks(1);month=YearMonth.from(selected)}}
    }
    Row(horizontalArrangement=Arrangement.spacedBy(6.dp)){
        Primary("일정 추가"){editing=BizScheduleEvent(title="",category=category.takeIf{it in BizOperations.categories}?:"공통",date=selected.toString())}
        Secondary(if(ops.remindersEnabled)"알림 끄기" else "일일 알림 켜기"){
            if(ops.remindersEnabled){if(onSave(ops.copy(remindersEnabled=false)))notice="일일 알림을 껐습니다."}
            else if(Build.VERSION.SDK_INT>=33&&context.checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS)!=PackageManager.PERMISSION_GRANTED)permission.launch(Manifest.permission.POST_NOTIFICATIONS)
            else if(onSave(ops.copy(remindersEnabled=true)))notice="일일 업무 알림을 설정했습니다."
        }
    }
    Secondary("일정 CSV 양식"){template.launch("사업장_일정.csv")}
    Secondary("엑셀·CSV 일정 가져오기"){scheduleFile.launch(arrayOf("application/vnd.openxmlformats-officedocument.spreadsheetml.sheet","text/*","application/octet-stream"))}
    if(staleIds.isNotEmpty())Hint("원본 재확인이 필요한 일정 "+staleIds.size+"건은 ICS 내보내기에서 제외합니다.")
    Secondary("ICS 내보내기",exportable.isNotEmpty()){exportConfirm=true}
    if(exportConfirm)Confirm("외부 캘린더 파일 저장","원본 재확인 대상은 제외하고 사업장 등록 일정 제목과 날짜를 ICS 파일로 저장합니다. 이후 외부 캘린더에 직접 가져올 수 있습니다. 29~31일 월간 반복은 12회, 윤일 연간 반복은 5회까지 명시적 날짜로 출력합니다.",{exportConfirm=false}){exportConfirm=false;ics.launch("사업장_일정.ics")}
    imported?.let{items->
        val fresh=items.filter{e->ops.events.none{it.title==e.title&&it.date==e.date&&it.category==e.category&&it.recurrence==e.recurrence&&it.taskId==e.taskId}}
        CardBlock{
            Hint("신규 "+fresh.size+"건 / 중복 "+(items.size-fresh.size)+"건")
            fresh.take(10).forEach{e->Hint(e.date+" · "+e.title+" · "+e.category)}
            Primary("검토한 일정 일괄 저장",fresh.isNotEmpty()&&ops.events.size+fresh.size<=500){
                if(onSave(ops.copy(events=ops.events+fresh))){imported=null;notice="일정을 저장했습니다."}
            }
            Secondary("가져오기 취소"){imported=null}
        }
    }
    Hint("알림: 마감 30·14·7·3·1일 전, 당일 및 기한 초과 7일 이내의 미완료 일정을 오전 9시 전후로 확인합니다. 기기의 배터리 정책에 따라 지연될 수 있습니다.")
    val shown=when(view){"목록"->visible;"주간"->gridOccurrences;else->gridOccurrences.filter{it.date==selected}}
    Label(if(view=="목록")"이번 달 일정" else if(view=="주간")"이번 주 일정" else selected.toString()+" 일정",16f,700)
    if(shown.isEmpty())Hint("선택한 기간에 등록된 일정이 없습니다.")
    shown.forEach{o->
        val e=o.event
        CardBlock{
            Label(e.title,16f,700);Hint(o.date.toString()+" · "+e.category+" · "+if(o.completed)"내부 완료" else if(o.date.isBefore(today))"기한 경과" else "준비 중")
            Hint("출처: "+e.source)
            val sourceCurrent=e.id !in staleIds
            if(!sourceCurrent)Hint("원본 자료 또는 사업장 확인 조건이 변경되었거나 삭제되었습니다. 날짜를 다시 대조한 뒤 수정·재등록하십시오.")
            Secondary("기기 캘린더로 전달",sourceCurrent){
                runCatching{
                    val begin=o.date.atStartOfDay(java.time.ZoneOffset.UTC).toInstant().toEpochMilli()
                    val end=o.date.plusDays(1).atStartOfDay(java.time.ZoneOffset.UTC).toInstant().toEpochMilli()
                    context.startActivity(Intent(Intent.ACTION_INSERT,CalendarContract.Events.CONTENT_URI)
                        .putExtra(CalendarContract.EXTRA_EVENT_ALL_DAY,true)
                        .putExtra(CalendarContract.EXTRA_EVENT_BEGIN_TIME,begin)
                        .putExtra(CalendarContract.EXTRA_EVENT_END_TIME,end)
                        .putExtra(CalendarContract.Events.TITLE,e.title))
                }.onSuccess{notice="기기 캘린더에서 직접 확인하고 저장하십시오."}.onFailure{notice="캘린더 앱을 열 수 없습니다."}
            }

            if(e.preparationDays>0)Hint("준비 시작 권장일: "+o.date.minusDays(e.preparationDays.toLong()))
            if(BizOfficialCalendar.isOfficial(e.sourceUrl)||BizObligationCalendar.officialSource(e.sourceUrl)||BizDuty.source(e.sourceUrl)||BizIndustryPermit.source(e.sourceUrl))Secondary("공식 근거 열기"){runCatching{uri.openUri(e.sourceUrl)}}
            if(BizScopeReview.source(e)&&BizReferences.safeUrl(e.sourceUrl))Secondary("업무범위 확인 근거 열기"){runCatching{uri.openUri(e.sourceUrl)}}
            if(e.id.startsWith("sector-")&&sector?.entries?.any{it.source==e.sourceUrl}==true&&BizReferences.safeUrl(e.sourceUrl))Secondary("조사 근거 열기"){runCatching{uri.openUri(e.sourceUrl)}}
            val linkedId=e.occurrenceCases[o.date.toString()]?:e.caseId
            val case=records.firstOrNull{it.id==linkedId&&it.businessRef==profile.id}
            if(case!=null)Secondary("연결 업무 열기"){openCase(case.id)}
            else if(!o.caseDeadline&&e.taskId.isNotBlank())Secondary("연결 업무 시작",sourceCurrent){createCase(e,o.date)}
            if(!o.caseDeadline){
                Secondary(if(o.completed)"내부 완료 취소" else "내부 업무 완료 표시"){put(BizOperations.complete(e,o.date,!o.completed))}
                if(e.id.startsWith("grant-"))Hint("지원사업 메뉴에서 공고 일정 수정·삭제를 관리하십시오.") else if(e.id.startsWith("provider-review-"))Hint("기관 연결 메뉴에서 재확인 일정 수정·삭제를 관리하십시오.") else if(e.id.startsWith(BizDutyPlan.prefix))Hint("법정 의무 메뉴에서 자동 준비 알림을 갱신하십시오. 실제 신고기한과는 별도입니다.") else {
                    Secondary("일정 수정"){editing=if(e.sourceUrl.isNotBlank()||BizCalendarIntake.isDatasetEvent(e))e.copy(source="사용자 수정 일정",sourceUrl="",datasetFingerprint=null,sectorFingerprint=null,permitScopeKey=null,permitScopeFingerprint=null,scopeReviewId=null,scopeReviewFingerprint=null) else e}
                    Secondary("일정 삭제"){remove=e}
                }
            }else Hint("업무 화면에서 기존 기한을 관리하십시오.")
        }
    }
    Section("등록 자료에서 일정 찾기")
    Hint("저장된 세금 고지·급여 예정·보험료·직원별 계약/연차/퇴직/검진/교육·세무 불복/노동분쟁·계약·인허가·외국인 체류·방문·채용·광고·지원사업·안전 표에서 명시된 날짜를 읽습니다. 지원되는 엑셀 날짜 서식은 가져올 때 변환됩니다. 후보는 직접 확인 후 추가하며 자동 등록하지 않습니다.")
    val eligible=ops.datasets.filter{it.category in BizCalendarIntake.eligibleCategories}
    if(eligible.isEmpty())Hint("사업장 자료 관리에서 해당 분야의 엑셀·CSV를 먼저 등록하십시오.")
    eligible.forEach{d->Pill(d.name,candidateDataset==d.id){candidateDataset=d.id;candidatePage=0}}
    val candidates=eligible.firstOrNull{it.id==candidateDataset}?.let{d->
        runCatching{BizCalendarIntake.candidates(d,catalog.tasks.map{it.id}.toSet(),month.atDay(1),month.atEndOfMonth())}.getOrDefault(emptyList())
    }.orEmpty().filter{d->ops.events.none{it.id==d.id}}
    if(candidateDataset.isNotBlank()){
        Hint("선택 월 미등록 후보 "+candidates.size+"건")
        val lastPage=(candidates.size-1).coerceAtLeast(0)/10
        val page=candidatePage.coerceIn(0,lastPage)
        candidates.drop(page*10).take(10).forEach{e->
            CardBlock{Hint(e.date+" · "+e.title);Hint(e.source);Secondary("자료 확인 후 일정 추가"){seed=e}}
        }
        if(lastPage>0)Row{Secondary("이전",page>0){candidatePage=page-1};Hint((page+1).toString()+" / "+(lastPage+1));Secondary("다음",page<lastPage){candidatePage=page+1}}
    }
    BizObligationCalendarPanel(profile,month,catalog,::put)
    Section("공식 일정 등록")
    Hint("국세청 공개 월별 세무일정을 조회할 수 있습니다. 실제 사업장에 해당하는 신고인지, 기한·대상기간이 맞는지 확인한 다음 선택해 등록하십시오. 로그인 및 신고는 직접 수행합니다.")
    Secondary("선택 월 공식 세무일정 열기"){runCatching{uri.openUri(BizOfficialCalendar.url(month))}}
    Primary(if(fetching)"공식 일정 조회 중…" else "선택 월 공개 세무일정 가져오기",!fetching){
        val target=month;fetching=true;officialCandidates=emptyList()
        scope.launch{
            try{officialCandidates=withContext(Dispatchers.IO){BizOfficialCalendar.fetch(target)};notice="공개 일정 후보를 확인하십시오."}
            catch(e:kotlinx.coroutines.CancellationException){throw e}
            catch(e:Exception){notice=e.message?:"공식 조회 실패. 공식 페이지에서 직접 확인하십시오."}
            finally{fetching=false}
        }
    }
    officialCandidates.filter{s->s.date.startsWith(month.toString())}.filter{s->ops.events.none{it.id==s.id||(it.date==s.date&&it.title==s.title&&it.category==s.category)}}.forEach{s->
        CardBlock{Label(s.date+" · "+s.title,14f,600);Hint(s.source);Secondary("적용 대상 확인 후 추가"){seed=s}}
    }
    BizOperations.officialJanuary2027().filter{month==YearMonth.of(2027,1)}.filter{s->ops.events.none{it.id==s.id}}.forEach{s->Secondary(s.date+" "+s.title+" 추가"){seed=s}}
    seed?.let{s->Confirm("일정 확인",if(s.id.startsWith("dataset-"))"사업장 자료의 해당 날짜를 확인하셨습니까? 법정기한 또는 실제 이행을 인증하지 않습니다." else "사업장이 해당 신고 대상이고 공식 기한이 적용됨을 확인하셨습니까?",{seed=null}){if(put(s))seed=null}}
    editing?.let{e->
        Section("일정 작성")
        Input("업무명",e.title,{editing=e.copy(title=it.take(120))})
        Input("날짜",e.date,{editing=e.copy(date=it.take(10))},placeholder="YYYY-MM-DD")
        Row(Modifier.horizontalScroll(rememberScrollState())){BizOperations.categories.forEach{c->Pill(c,e.category==c){editing=e.copy(category=c)}}}
        Row(Modifier.horizontalScroll(rememberScrollState())){listOf("none" to "한 번","weekly" to "매주","monthly" to "매월","annual" to "매년").forEach{(r,label)->Pill(label,e.recurrence==r){editing=e.copy(recurrence=r)}}}
        Input("연결 업무 ID (선택)",e.taskId,{editing=e.copy(taskId=it.uppercase().take(4))},placeholder="예: B003")
        Input("준비 시작 전 일수",e.preparationDays.toString(),{v->v.toIntOrNull()?.takeIf{it in 0..90}?.let{editing=e.copy(preparationDays=it)}})
        Input("확인 출처",e.source,{editing=e.copy(source=it.take(300))})
        Primary("일정 저장",e.title.isNotBlank()&&BizCommon.validDate(e.date)){if(put(e))editing=null}
        Secondary("취소"){editing=null}
    }
    remove?.let{e->Confirm("일정 삭제","해당 일정과 반복 일정을 삭제합니다. 연결 업무 기록은 유지됩니다.",{remove=null}){
        if(onSave(ops.copy(events=ops.events.filter{it.id!=e.id})))remove=null
    }}
    if(notice.isNotBlank())Hint(notice)
}
