package com.hitel.ssai.biz

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.relocation.BringIntoViewRequester
import androidx.compose.foundation.relocation.bringIntoViewRequester
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.hitel.ssai.*
import kotlinx.coroutines.launch

@Composable internal fun BizScreen(nav:Navigation){
    val context=LocalContext.current
    val catalogResult=remember{runCatching{BizCatalog.read(context)}}
    val catalog=catalogResult.getOrNull()
    if(catalog==null){Page("비즈",nav){Hint("업무 목록을 불러오지 못했습니다.")};return}
    val database=remember{BizDatabase(context)}
    DisposableEffect(database){onDispose{database.close()}}
    var error by remember{mutableStateOf("")}
    var records by remember{mutableStateOf(runCatching{database.all()}.getOrElse{error="업무 기록을 열 수 없습니다.";emptyList()})}
    var profiles by remember{mutableStateOf(runCatching{database.businesses()}.getOrElse{error="사업장 정보를 열 수 없습니다.";emptyList()})}
    var businessSelected by rememberSaveable{mutableStateOf("")}
    var category by rememberSaveable{mutableStateOf("")}
    var section by rememberSaveable{mutableStateOf("업무")}
    var query by rememberSaveable{mutableStateOf("")}
    var selected by rememberSaveable{mutableStateOf("")}
    LaunchedEffect(profiles.map{it.id to (it.ops?.remindersEnabled==true)}){runCatching{BizBusinessReminder.schedule(context,profiles.any{it.ops?.remindersEnabled==true})}}
    val record=records.firstOrNull{it.id==selected}
    Page("비즈",nav){
        if(error.isNotBlank())Hint(error)
        if(record!=null){
            key(record.id){BizCaseScreen(catalog,record,database,profiles,records,save={next->
                runCatching{database.save(next)}.onSuccess{saved->records=listOf(saved)+records.filter{it.id!=saved.id};error=""}
                    .onFailure{error="저장하지 못했습니다. 기기 저장 상태를 확인해 주세요."}.isSuccess
            },close={selected=""},remove={
                runCatching{database.remove(record.id)}.onSuccess{records=records.filter{it.id!=record.id};selected="";error=""}
                    .onFailure{error="삭제하지 못했습니다. 미확인 외부 실행 기록이 남아 있다면 먼저 대사해 주세요."}
            })}
        }else{
            Label("사업 운영",24f,800)
            Hint("고객 응대 크루와 별도로 사업주님의 서류와 운영 업무를 준비합니다.")
            BizBusinessPanel(profiles,businessSelected,{businessSelected=it},{p->
                runCatching{database.saveBusiness(p)}.onSuccess{profiles=listOf(it)+profiles.filter{old->old.id!=it.id};businessSelected=it.id;error=""}.onFailure{error="사업장을 저장하지 못했습니다."}
            },{id->runCatching{database.removeBusiness(id)}.onSuccess{if(it){profiles=profiles.filter{p->p.id!=id};if(businessSelected==id)businessSelected="";error=""}else error="연결된 업무가 있어 삭제할 수 없습니다."}.onFailure{error="삭제하지 못했습니다."}})
            Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),horizontalArrangement=Arrangement.spacedBy(7.dp)){
                listOf("업무","업무 현황","캘린더","자료 관리","기관 연결","법정 의무","업종 의무","업종 인허가","지원사업").forEach{tab->Pill(tab,section==tab){section=tab}}
            }
            val profile=profiles.firstOrNull{it.id==businessSelected}
            fun saveOps(ops:BizBusinessOps):Boolean{
                if(profile==null)return false
                return runCatching{database.saveBusiness(profile.copy(ops=ops))}.onSuccess{saved->
                    profiles=profiles.map{if(it.id==saved.id)saved else it};error=""
                    runCatching{BizBusinessReminder.schedule(context,profiles.any{it.ops?.remindersEnabled==true})}
                }.onFailure{error=it.message?:"사업장 자료를 저장하지 못했습니다."}.isSuccess
            }
            when(section){
                "업무 현황"->if(profile==null)Hint("사업장을 먼저 선택하십시오.") else key(profile.id){
                    BizTaskProgressPanel(profile,catalog,records,{id->database.evidence(id)},{selected=it},{t->
                        runCatching{database.create(t,profile.id)}.onSuccess{created->records=listOf(created)+records;selected=created.id;error=""}.onFailure{error="새 업무를 생성하지 못했습니다."}
                    })
                }
                "법정 의무"->if(profile==null)Hint("사업장을 먼저 선택하십시오.") else key(profile.id){BizDutyPanel(profile,catalog,::saveOps)}
                "업종 의무"->if(profile==null)Hint("사업장을 먼저 선택하십시오.") else key(profile.id){BizSectorDutyPanel(profile,::saveOps)}
                "업종 인허가"->if(profile==null)Hint("사업장을 먼저 선택하십시오.") else key(profile.id){
                    BizIndustryProfilePanel(profile,::saveOps)
                    BizIndustryPermitPanel(profile,::saveOps){r,prepared,link->
                        catalog.tasks.firstOrNull{it.id==r.taskId}?.let{task->
                            runCatching{
                                database.create(task,profile.id,prepared,link)
                            }.onSuccess{created->records=listOf(created)+records;selected=created.id}
                                .onFailure{error="인허가 준비 업무 저장 실패"}
                        }
                    }
                }
                "지원사업"->if(profile==null)Hint("사업장을 먼저 선택하십시오.") else key(profile.id){BizGrantPanel(profile,::saveOps)}
                "기관 연결"->{
                    if(profile==null)Hint("기관 자료 연결은 사업장을 먼저 선택하십시오.")
                    else key(profile.id){BizProfileSourcesPanel(profile,::saveOps){id->
                        val existing=records.firstOrNull{it.businessRef==profile.id&&it.taskId==id}
                        if(existing!=null)selected=existing.id
                        else catalog.tasks.firstOrNull{it.id==id}?.let{task->
                            runCatching{database.create(task,profile.id)}.onSuccess{created->records=listOf(created)+records;selected=created.id}
                                .onFailure{error="연결 업무를 생성하지 못했습니다."}
                        }
                    }}
                    BizProviderPanel()
                }
                "자료 관리"->if(profile==null)Hint("사업장을 등록하고 선택해 주세요.") else key(profile.id){
                    BizBusinessIdentityPanel(profile,::saveOps,records.any{it.businessRef==profile.id})
                    BizBusinessDataPanel(profile,::saveOps)
                }
                "캘린더"->if(profile==null)Hint("사업장을 등록하고 선택해 주세요.") else key(profile.id){
                    BizBusinessCalendar(profile,records,catalog,::saveOps,{selected=it},{event,occurrenceDate->
                        val task=catalog.tasks.firstOrNull{it.id==event.taskId}
                        if(task!=null)runCatching{
                            val prepared=event.permitScopeKey?.let{k->
                                require(BizScopedPermit.eventCurrent(profile,event))
                                val c=requireNotNull(profile.ops?.scopedPermitChecks.orEmpty()[k])
                                val entry=BizIndustryCatalog.read(context).entries.single{it.id==c.industryId}
                                val rule=requireNotNull(BizIndustryPermit.rule(c.ruleId))
                                BizScopedPermit.draft(profile,entry,rule,c) to BizPermitCase.bind(profile,c,task.id)
                            }
                            database.create(task,profile.id,prepared?.first.orEmpty(),prepared?.second)
                        }.onSuccess{created->
                            records=listOf(created)+records
                            val ops=profile.ops?:BizBusinessOps()
                            if(saveOps(ops.copy(events=ops.events.map{if(it.id==event.id)it.copy(occurrenceCases=it.occurrenceCases+(occurrenceDate.toString() to created.id)) else it})))selected=created.id
                            else {
                                runCatching{database.remove(created.id)}.onSuccess{records=records.filterNot{it.id==created.id}}
                                .onFailure{error="일정 연결과 새 업무 정리가 실패했습니다. 업무 목록에서 새 업무를 확인하십시오."}
                            }
                        }.onFailure{error="연결 업무를 생성하지 못했습니다."}
                    })
                }
                else->{
            if(profile!=null){
                BizBusinessOverviewPanel(profile,catalog,records,{section="자료 관리"},{section="기관 연결"},{domain->category=domain;query=""},{section="업종 인허가"},{section="업종 의무"})
                val today=java.time.LocalDate.now(java.time.ZoneId.of("Asia/Seoul"))
                val upcoming=BizOperations.calendar(profile,records,catalog,today,today.plusDays(7)).filterNot{it.completed||!BizScopedPermit.eventCurrent(profile,it.event)}
                Section("다가오는 사업장 업무")
                Hint("앞으로 7일: "+upcoming.size+"건")
                upcoming.take(3).forEach{o->RowItem(o.event.title,o.date.toString()+" · "+o.event.category){section="캘린더"}}
                Secondary("사업자 캘린더 열기"){section="캘린더"}
            }
            val visibleRecords=if(profile==null)records else records.filter{it.businessRef==profile.id}
            if(visibleRecords.isNotEmpty()){
                Section(if(profile==null)"진행 중인 전체 업무" else "이 사업장의 진행 업무")
                visibleRecords.take(20).forEach{item->RowItem(item.title,catalog.task(item.taskId).domain+" · "+(if(item.receipts.orEmpty().isNotEmpty())"처리 확인 기록 있음" else "작성 중")){selected=item.id}}
            }
            Section("전문 업무")
            Input("업무 검색",query,{query=it},placeholder="부가세, 채용 공고, 안전점검")
            Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),horizontalArrangement=Arrangement.spacedBy(7.dp)){
                Pill("전체",category==""){category=""}
                catalog.tasks.map{it.domain}.distinct().forEach{d->Pill(d,category==d){category=d}}
            }
            val found=catalog.tasks.filter{(category.isEmpty()||it.domain==category)&&
                (query.isBlank()||listOf(it.name,it.domain,it.variant).any{s->s.contains(query.trim(),true)})}
            Label("${found.size}개 업무",13f,600,Muted)
            if(found.isEmpty())Hint("다른 검색어를 입력해 주세요.")
            else found.forEach{task->
                RowItem(task.name,task.domain+" · "+task.variant){
                    runCatching{database.create(task,businessSelected.takeIf{id->profiles.any{it.id==id}})}.onSuccess{created->records=listOf(created)+records;selected=created.id;error=""}
                        .onFailure{error="업무를 생성하지 못했습니다."}
                }
            }
                }
            }
        }
    }
}
@OptIn(ExperimentalFoundationApi::class)
@Composable private fun BizCaseScreen(catalog:BizCatalog,record:BizRecord,database:BizDatabase,profiles:List<BizBusiness>,records:List<BizRecord>,save:(BizRecord)->Boolean,close:()->Unit,remove:()->Unit){
    val context=LocalContext.current
    val task=catalog.task(record.taskId)
    val prepItems=remember(task.id){runCatching{BizPrepSources.read(context).filter{it.taskId==task.id}}.getOrDefault(emptyList())}
    val scope=rememberCoroutineScope()
    var values by remember(record.id){mutableStateOf(record.values)}
    var businessRef by remember(record.id){mutableStateOf(record.businessRef.orEmpty())}
    var deadlines by remember(record.id){mutableStateOf(record.deadlines.orEmpty())}
    var evidence by remember(record.id){mutableStateOf(runCatching{database.evidence(record.id)}.getOrDefault(emptyList()))}
    var hireData by remember(record.id){mutableStateOf(record.hireData?:BizHireData())}
    var adData by remember(record.id){mutableStateOf(record.adData?:BizAdData())}
    var safetyData by remember(record.id){mutableStateOf(record.safetyData?:BizSafetyData())}
    var localData by remember(record.id){mutableStateOf(record.localData?:BizLocalData())}
    var hireStatusData by remember(record.id){mutableStateOf(record.hireStatusData)}
    var paymentReconcileData by remember(record.id){mutableStateOf(record.paymentReconcileData?:BizPaymentReconcileData())}
    var mediaReviewData by remember(record.id){mutableStateOf(record.mediaReviewData?:BizMediaReviewData(kind=if(task.id=="B151")"audio" else "photo"))}
    var translationData by remember(record.id){mutableStateOf(record.translationData?:BizTranslationData())}
    var occupationalData by remember(record.id){mutableStateOf(record.occupationalData?:BizOccupationalData())}
    var safetyLabelData by remember(record.id){mutableStateOf(record.safetyLabelData?:BizSafetyLabelData())}
    var adAccessData by remember(record.id){mutableStateOf(record.adAccessData)}
    var calendarSlots by remember(record.id){mutableStateOf(record.calendarSlots?:BizCalendarSlotsData())}
    var dossierData by remember(record.id){mutableStateOf(record.dossierData?:BizDossierData())}
    var procedureData by remember(record.id){mutableStateOf(record.procedureData?:BizProcedureData())}
    var msdsData by remember(record.id){mutableStateOf(record.msdsData?:BizMsdsCaseData())}
    var storeData by remember(record.id){mutableStateOf(record.storeData?:BizStoreData())}
    var settlementData by remember(record.id){mutableStateOf(record.settlementData?:BizSettlementData())}
    var safetyRecords by remember(record.id){mutableStateOf(record.safetyRecords?:BizSafetyRecordsData())}
    var actionPlans by remember(record.id){mutableStateOf(record.actionPlans?:BizActionPlans())}
    var timelineData by remember(record.id){mutableStateOf(record.timelineData?:BizTimelineData())}
    var reconcileData by remember(record.id){mutableStateOf(record.reconcileData?:BizReconcileData())}
    var applicantData by remember(record.id){mutableStateOf(record.applicantData?:BizApplicantData())}
    var nationalTaxData by remember(record.id){mutableStateOf(record.nationalTaxData?:BizNationalTaxData())}
    var vatData by remember(record.id){mutableStateOf(record.vatData?:BizVatData())}
    var draft by remember(record.id){mutableStateOf(record.draft)}
    var formInputs by remember(record.id){mutableStateOf(record.formInputs.orEmpty())}
    val hireRequester=remember{BringIntoViewRequester()}
    val adRequester=remember{BringIntoViewRequester()}
    val actionRequester=remember{BringIntoViewRequester()}
    val portalRequester=remember{BringIntoViewRequester()}
    val businessRequester=remember{BringIntoViewRequester()}
    val inputRequester=remember{BringIntoViewRequester()}
    val collectionRequester=remember{BringIntoViewRequester()}
    val specializedRequester=remember{BringIntoViewRequester()}
    val registryRequester=remember{BringIntoViewRequester()}
    val procedureRequester=remember{BringIntoViewRequester()}
    val draftRequester=remember{BringIntoViewRequester()}
    val reviewRequester=remember{BringIntoViewRequester()}
    val markRequester=remember{BringIntoViewRequester()}
    val receiptRequester=remember{BringIntoViewRequester()}
    val flowForms=remember(task.id){runCatching{BizLocalPreparation.readForms(context,task)}.getOrNull()}
    var flowNow by remember(record.id){mutableLongStateOf(System.currentTimeMillis())}
    LaunchedEffect(record.draftReview){while(true){flowNow=System.currentTimeMillis();kotlinx.coroutines.delay(5000)}}
    var requestedRoutes by remember(record.id){mutableStateOf(setOf<String>())}
    var question by rememberSaveable(record.id){mutableStateOf("")}
    var history by remember(record.id){mutableStateOf(record.history.orEmpty())}
    var model by rememberSaveable(record.id){mutableStateOf(ActionProtocol.model)}
    var busy by remember{mutableStateOf(false)}
    var notice by remember{mutableStateOf("")}
    var confirmSend by remember{mutableStateOf(false)}
    var confirmRemove by remember{mutableStateOf(false)}
    var confirmReview by remember{mutableStateOf(false)}
    fun snapshot()=record.copy(values=values,inputLinks=BizCaseInputLinks.retained(record,values),draft=draft,history=history,localData=localData,businessRef=businessRef.takeIf{it.isNotBlank()},deadlines=deadlines,safetyData=safetyData,adData=adData,hireData=hireData,formInputs=formInputs,vatData=vatData,nationalTaxData=nationalTaxData,applicantData=applicantData,reconcileData=reconcileData,timelineData=timelineData,actionPlans=actionPlans,safetyRecords=safetyRecords,settlementData=settlementData,storeData=storeData,msdsData=msdsData,dossierData=dossierData,procedureData=procedureData.takeIf{task.id in BizProcedureOps.tasks},calendarSlots=calendarSlots,adAccessData=adAccessData,safetyLabelData=safetyLabelData,hireStatusData=hireStatusData,occupationalData=occupationalData,translationData=translationData,mediaReviewData=mediaReviewData,paymentReconcileData=paymentReconcileData)
    val export=rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("text/plain")){uri->
        if(uri!=null)runCatching{context.contentResolver.openOutputStream(uri)?.use{it.write(draft.toByteArray(Charsets.UTF_8))}
            ?:error("출력 없음")}.onSuccess{notice="검토용 문서를 내보냈습니다."}.onFailure{notice="파일 저장에 실패했습니다."}
    }
    Secondary("업무 목록",enabled=!busy){save(snapshot());close()}
    Label(task.name,23f,800)
    Badge("업무 준비·사용자 확인 실행")
    Hint("공식 기관 신고 및 은행 납부 API는 아직 연결되지 않았습니다. 문자·캘린더 및 지원되는 채용·광고는 기기 확인 후 실제 실행 화면에서 처리합니다. 조사 자료의 현행 요건은 별도로 확인하십시오.")
    val flowContext=BizContext(profiles.firstOrNull{it.id==businessRef},evidence,collectionItems=prepItems,relatedRecords=records)
    val currentSnapshot=snapshot()
    val flow=remember(currentSnapshot,flowContext,flowForms,flowNow){BizPreparationFlow.state(task,currentSnapshot,flowContext,flowForms,flowNow)}
    CardBlock{
        Label("다음 업무 단계: "+flow.next.label,17f,700)
        flow.details.take(3).forEach{Hint(it)}
        if(flow.details.size>3)Hint("외 "+(flow.details.size-3)+"건")
        Hint("미기재 입력 "+flow.missingInputs.size+"개 · 미확인 자료 "+flow.missingSources.size+"개")
        if(flow.internalPrepared)Hint("현재 내부 준비 기록 유효 · 실제 업무 처리와 별개")
        if(flow.currentReceiptCount>0||flow.historicalReceiptCount>0)Hint("현재 초안·증빙 일치 사용자 처리 기록 "+flow.currentReceiptCount+"건 / 과거 또는 재확인 기록 "+flow.historicalReceiptCount+"건")
        val requester=when(flow.next){
            BizPreparationFlow.Step.BUSINESS->businessRequester
            BizPreparationFlow.Step.INPUT->inputRequester
            BizPreparationFlow.Step.COLLECTION->collectionRequester
            BizPreparationFlow.Step.SPECIALIZED->specializedRequester
            BizPreparationFlow.Step.REGISTRY->registryRequester
            BizPreparationFlow.Step.PROCEDURE->procedureRequester
            BizPreparationFlow.Step.DRAFT->draftRequester
            BizPreparationFlow.Step.REVIEW->reviewRequester
            BizPreparationFlow.Step.PORTAL->portalRequester
            BizPreparationFlow.Step.PERMIT->portalRequester
            BizPreparationFlow.Step.MARK->markRequester
            else->null
        }
        if(requester!=null)Primary("다음 단계 열기",!busy){scope.launch{requester.bringIntoView()}}
        if(flow.next==BizPreparationFlow.Step.READY)Secondary("사용자 처리 결과 기록",!busy){scope.launch{receiptRequester.bringIntoView()}}
    }
    Column(Modifier.bringIntoViewRequester(businessRequester)){Section("연결 사업장")}
    var assignTarget by remember(record.id){mutableStateOf<BizBusiness?>(null)}
    if(businessRef.isBlank()){
        Hint("미지정 · 등록 사업장을 연결하면 이후 다른 사업장으로 변경할 수 없습니다.")
        profiles.forEach{p->Pill(p.name,false){if(!busy)assignTarget=p}}
        assignTarget?.let{p->Confirm("사업장 연결","현재 업무와 이미 입력한 자료를 "+p.name+" 사업장에 연결하시겠습니까? 이후 다른 사업장 업무는 새로 생성해야 합니다.",{assignTarget=null}){
            if(save(snapshot().copy(businessRef=p.id))){businessRef=p.id}else notice="사업장 연결 저장 실패"
        }}
    }else{
        Hint((profiles.firstOrNull{it.id==businessRef}?.name?:"연결된 사업장 확인 필요")+" · 사업장 고정")
        Hint("다른 사업장에 대한 업무는 업무 목록에서 새로 만드십시오.")
    }
    BizCaseDataPanel(profiles.firstOrNull{it.id==businessRef},task,snapshot(),!busy){next->
        if(save(next)){values=next.values;true}else false
    }
    BizPreparationSourcePanel(task)
    Column(Modifier.bringIntoViewRequester(inputRequester)){Section("준비할 자료")}
    task.inputs.forEach{field->
        Input(field,values[field].orEmpty(),{if(!busy)values=values+(field to it.take(4000))},multi=true,placeholder="확인된 내용 또는 미확인 사유")
    }
    Primary("기기 안에 기록 저장",!busy){save(snapshot())}
    BizWageReviewPanel(task,snapshot(),!busy,save)
    BizRetirementReviewPanel(task,snapshot(),!busy,save)
    BizLeaveReviewPanel(task,snapshot(),!busy,save)
    BizInsuranceReviewPanel(task,snapshot(),!busy,save)
    if(BizSettlement.enabled(task))BizSettlementPanel(task,settlementData,busy,{settlementData=it},{save(snapshot())})
    if(BizReconciliation.enabled(task))BizReconcilePanel(task,reconcileData,busy,{reconcileData=it},{save(snapshot())})
    if(BizNationalTax.supports(task,"tax_compute"))BizNationalTaxPanel(task,nationalTaxData,businessRef,!busy,{nationalTaxData=it},{save(snapshot())})
    if(BizVat.supports(task))BizVatPanel(vatData,!busy,{vatData=it},{save(snapshot())})
    if(BizNumbers.mode(task)!=null){
        val currentProfile=profiles.firstOrNull{it.id==businessRef}
        BizNumbersIntakePanel(task,currentProfile,localData,busy){next->
            if(save(snapshot().copy(localData=next))){localData=next;true}else false
        }
        BizNumbersPanel(task,localData,busy,{localData=it},{save(snapshot())},currentProfile)
    }
    if(task.id=="B110")BizApplicantPanel(applicantData,!busy,{applicantData=it},{save(snapshot())},{draft=it;save(snapshot())})
    if(BizWorkerRecords.columns(task.id).isNotEmpty())BizWorkerRecordsPanel(task,profiles.firstOrNull{it.id==businessRef},record.workerTable,!busy){table->save(snapshot().copy(workerTable=table))}
    if(record.permitCaseLink==null)BizFormPanel(task,formInputs,!busy,{formInputs=it},{save(snapshot())},{draft=it;save(snapshot())})
    else Hint("개별 인허가의 공식 서식은 해당 인허가 경로에서 확인하십시오. 공통 업무 서식은 사용하지 않습니다.")
    BizEvidencePanel(database,record.id,!busy){evidence=it}
    if(BizHumanEvents.supports(task,"field_record"))BizHumanEventsPanel(task,snapshot(),BizContext(profiles.firstOrNull{it.id==businessRef},evidence),!busy,save)
    if(BizLegalPreparation.spec(task.id)!=null)BizLegalPreparationPanel(task,snapshot(),BizContext(profiles.firstOrNull{it.id==businessRef},evidence),!busy,save,{draft=it;save(snapshot())})
    if(BizDeductionReview.supports(task,"tax_deduction"))BizDeductionReviewPanel(task,snapshot(),BizContext(profiles.firstOrNull{it.id==businessRef},evidence),!busy,save)
    Column(Modifier.bringIntoViewRequester(collectionRequester)){BizCollectionPanel(task,snapshot(),profiles.firstOrNull{it.id==businessRef},evidence,records,!busy,save)}
    if("media_review" in task.allowed_tools)BizMediaReviewPanel(task,snapshot(),BizContext(profiles.firstOrNull{it.id==businessRef},evidence),mediaReviewData,model,database,busy,{mediaReviewData=it},{save(snapshot())})
    if("safety_translate" in task.allowed_tools)BizSafetyTranslatePanel(task,snapshot(),BizContext(profiles.firstOrNull{it.id==businessRef},evidence),translationData,model,busy,{translationData=it},{save(snapshot())})
    if(BizOccupationalRecords.enabled(task))BizOccupationalPanel(task,snapshot(),BizContext(profiles.firstOrNull{it.id==businessRef},evidence),occupationalData,busy,{occupationalData=it},{save(snapshot())})
    if("safety_label" in task.allowed_tools)BizSafetyLabelPanel(task,snapshot(),BizContext(profiles.firstOrNull{it.id==businessRef},evidence),safetyLabelData,busy,{safetyLabelData=it},{save(snapshot())})
    if(task.id in BizProcedureOps.tasks)Column(Modifier.bringIntoViewRequester(procedureRequester)){BizProcedurePanel(task,snapshot(),flowContext,!busy,{procedureData=it},{save(snapshot())})}
    if(BizDossier.enabled(task))Column(Modifier.bringIntoViewRequester(registryRequester)){BizDossierPanel(task,snapshot(),BizContext(profiles.firstOrNull{it.id==businessRef},evidence),dossierData,busy,{dossierData=it},{save(snapshot())})}
    if(BizTimeline.enabled(task))BizTimelinePanel(task,snapshot(),BizContext(profiles.firstOrNull{it.id==businessRef},evidence),timelineData,busy,{timelineData=it},{save(snapshot())})
    BizEvidenceBundlePanel(task,snapshot(),BizContext(profiles.firstOrNull{it.id==businessRef},evidence),database,!busy)
    BizEdiFilePanel(task.id,!busy)
    if("msds_index" in task.allowed_tools){
        BizKoshaMsdsPanel(!busy){entry->msdsData=msdsData.copy(index=msdsData.index.copy(cas=entry.cas,publicEntry=entry,confirmed=false));save(snapshot())}
        BizMsdsIndexPanel(snapshot(),BizContext(profiles.firstOrNull{it.id==businessRef},evidence),msdsData.index,busy,{msdsData=msdsData.copy(index=it)},{save(snapshot())})
    }
    if("msds_compare" in task.allowed_tools)BizSafetyPdfPanel(database,record.id,evidence,!busy){a,b,d->
        runCatching{BizMsdsTools.recordDiff(snapshot(),BizContext(profiles.firstOrNull{it.id==businessRef},evidence),a,b,d)}.onSuccess{msdsData=msdsData.copy(diff=it);save(snapshot())}
    }
    if(BizSafetyRecords.enabled(task))BizSafetyRecordsPanel(task,snapshot(),BizContext(profiles.firstOrNull{it.id==businessRef},evidence),safetyRecords,busy,{safetyRecords=it},{save(snapshot())})
    if(BizSafety.enabled(task))BizSafetyPanel(task,record.id,safetyData,evidence,!busy,{safetyData=it},{save(snapshot())})
    if(BizStoreAudit.enabled(task))BizStoreAuditPanel(task,snapshot(),BizContext(profiles.firstOrNull{it.id==businessRef},evidence),storeData,busy,{storeData=it},{save(snapshot())})
    if(BizAds.enabled(task))Column(Modifier.bringIntoViewRequester(specializedRequester)){BizAdsPanel(task,adData,!busy,{adData=it},{save(snapshot())})}
    if(task.domain=="광고"){
        if("ad_access_prepare" in task.allowed_tools){
            Hint("사업장을 연결하고 공식 API 읽기 조회에 성공하면 10분간 조회 성공 상태를 확인할 수 있습니다. 인증값은 저장하지 않습니다.")
            key(businessRef){BizNaverSearchAdsPanel(!busy&&businessRef.isNotBlank()){count->
                adAccessData=if(count!=null&&businessRef.isNotBlank())BizAdAccessData(businessRef,System.currentTimeMillis(),count) else null
                save(snapshot())
            }}
        }else BizNaverSearchAdsPanel(!busy)
        if("campaign_status" in task.allowed_tools||"conversion_check" in task.allowed_tools)BizNaverStatsPanel(adData,!busy){adData=it;save(snapshot())}
        if("campaign_apply" in task.allowed_tools||"campaign_prepare" in task.allowed_tools){
            Column(Modifier.bringIntoViewRequester(adRequester),verticalArrangement=Arrangement.spacedBy(8.dp)){
            BizNaverAdOpsPanel(record.id,profiles.firstOrNull{it.id==businessRef},database,!busy)
            BizNaverDeliveryPanel(record.id,profiles.firstOrNull{it.id==businessRef},database,!busy)
            }
        }
    }
    if(task.domain=="구인"&&task.id!="B110")BizWork24Panel(!busy)
    if(task.domain=="구인"&&task.id!="B110"&&("hire_post_apply" in task.allowed_tools||"candidate_intake" in task.allowed_tools||"hire_post_prepare" in task.allowed_tools))Column(Modifier.bringIntoViewRequester(hireRequester)){key(businessRef){BizDirectHirePanel(record.id,profiles.firstOrNull{it.id==businessRef},hireData,!busy){state->
        if("hire_post_status" in task.allowed_tools){hireStatusData=state;save(snapshot())}
    }}}
    BizHiringHandoffPanel(task,!busy)
    if(BizHiring.enabled(task))BizHiringPanel(task,hireData,!busy,{hireData=it},{save(snapshot())})
    BizDeadlinePanel(deadlines,!busy){deadlines=it;save(snapshot())}
    Section("업무 절차")
    Hint(task.workflow)
    Section("작성할 서류")
    Hint(task.output)
    Section("AI에게 맡기기")
    Hint("아래 요청과 입력한 자료, 이전 대화 최대 12개 메시지가 OpenAI API로 전송됩니다. 로컬 금액표는 집계 결과만 전달될 수 있습니다. 주민번호, 계좌번호, 고객·근로자 개인정보, 비밀키는 입력하지 마세요.")
    history.takeLast(12).forEach{turn->CardBlock{Label(if(turn.role=="user")"나" else "AI",13f,650);SelectionContainer{Text(turn.text)}}}
    if(history.isNotEmpty())Secondary("대화 기록 지우기",!busy){history=emptyList();save(snapshot())}
    Input("모델",model,{if(!busy)model=it.take(80)})
    Input("AI에게 요청",question,{question=it.take(3000)},multi=true,placeholder="준비 자료를 확인하고 서류 초안을 작성해 주세요.")
    Primary(if(busy)"AI 처리 중…" else "AI에게 요청",!busy&&question.isNotBlank()&&BizCaseInputLinks.stale(snapshot(),task,profiles.firstOrNull{it.id==businessRef}).isEmpty()){confirmSend=true}
    if(confirmSend)Confirm("AI 자료 전송","현재 입력한 일반 자료, 이전 대화, 선택 사업장의 기본정보, 증빙 종류·크기 및 확인한 일정 날짜, 금액표·현장기록 집계와 광고 소재·설정·성과·채용 진행 건수 및 직무별 면접 준비 내용를 API에 보낼 수 있습니다. 첨부 원문은 전송하지 않습니다. 민감정보가 없는지 확인해 주세요. 실제 외부 접수는 하지 않습니다.",{confirmSend=false}){
        val current=snapshot();val sent=question;val chosen=model
        busy=true;notice=""
        scope.launch{
            try{val routes=mutableSetOf<String>();val answer=BizResponses(context).ask(task,current,catalog,sent,chosen,BizContext(profiles.firstOrNull{it.id==current.businessRef},database.evidence(current.id),collectionItems=prepItems,relatedRecords=records),routes);requestedRoutes=routes.toSet();history=(history+BizTurn("user",sent)+BizTurn("assistant",answer)).takeLast(12);save(snapshot());question=""}
            catch(e:kotlinx.coroutines.CancellationException){throw e}
            catch(e:Exception){notice=e.message?.takeIf{it.startsWith("AI 요청 실패")||it.contains("연결 설정")||it.contains("모델 이름")}?: "AI 응답을 받지 못했습니다. 연결을 확인해 주세요."}
            finally{busy=false}
        }
    }
    requestedRoutes.forEach{route->
        val label=when(route){"hire_provider"->"채용 게시 실행 화면";"ad_provider"->"광고 실제 실행 화면";"message_device"->"문자 발송 확인 화면";"calendar_device"->"캘린더 등록 확인 화면";"official_portal"->"공식 처리 사이트";"payment_review"->"납부 준비·대사 화면";else->"업무 실행 화면"}
        Secondary(label+"으로 이동",!busy){
            scope.launch{when(route){"hire_provider"->hireRequester.bringIntoView();"ad_provider"->adRequester.bringIntoView();"official_portal"->portalRequester.bringIntoView();else->actionRequester.bringIntoView()}}
        }
    }
    val lastAnswer=history.lastOrNull{it.role=="assistant"}?.text.orEmpty()
    if(lastAnswer.isNotBlank())Secondary("최근 AI 응답을 초안으로 사용",!busy){draft="[AI 생성 검토용 초안 — 공식 서류/접수증 아님]\n"+lastAnswer;save(snapshot())}
    Column(Modifier.bringIntoViewRequester(draftRequester)){Section("검토용 문서")}
    Secondary("입력 자료로 준비 문서 만들기",!busy){
        runCatching{if(record.permitCaseLink!=null)BizPermitCase.draft(task,snapshot(),flowContext.profile) else if(task.id in BizProcedureOps.tasks)BizProcedureOps.render(task,snapshot(),flowContext) else if(task.id in BizRegistryReconcile.tasks){val snap=snapshot();val data=requireNotNull(snap.dossierData);BizDossier.confirmed(task,snap,flowContext,data);BizRegistryReconcile.render(task,snap,flowContext,data)} else BizTools.draft(task,snapshot())}
            .onSuccess{draft=it;save(snapshot())}.onFailure{notice=it.message?:"초안 생성 실패"}
    }
    if(draft.isNotBlank()){
        Input("문서 초안",draft,{if(!busy)draft=it.take(150000)},multi=true)
        Primary("초안 저장",!busy){save(snapshot())}
        Secondary("텍스트 파일 내보내기",!busy){save(snapshot());export.launch(task.id+"_검토용.txt")}
    }
    if(draft.isNotBlank()){
        Column(Modifier.bringIntoViewRequester(reviewRequester)){Section("제출 전 내부 검토")}
        val reviewContext=BizContext(profiles.firstOrNull{it.id==businessRef},evidence)
        var reviewNow by remember{mutableLongStateOf(System.currentTimeMillis())}
        LaunchedEffect(record.draftReview){while(true){reviewNow=System.currentTimeMillis();kotlinx.coroutines.delay(1000)}}
        val reviewStatus=BizReview.status(snapshot(),reviewContext,reviewNow)
        Hint(when(reviewStatus){
            "local_reviewed"->"현재 초안 검토 기록이 유효합니다. 외부 제출·결제 권한은 없습니다."
            "changed"->"초안·자료·사업장 정보가 변경되어 다시 검토해야 합니다."
            "expired"->"검토 유효기간이 지났습니다."
            else->"아직 내부 검토 기록이 없습니다."
        })
        Primary("현재 초안 검토 확인",!busy&&reviewStatus!="local_reviewed"){confirmReview=true}
        if(confirmReview)Confirm("내부 초안 검토 확인","현재 사업장, 입력 자료, 첨부 목록 및 문서 초안을 확인하셨나요? 이 기록은 1시간 동안 유효하며 변경하면 무효입니다. 법적 확인이나 외부 전송 승인으로 사용되지 않습니다.",{confirmReview=false}){
            runCatching{
                val current=snapshot()
                val ctx=BizContext(profiles.firstOrNull{it.id==current.businessRef},database.evidence(current.id))
                current.copy(draftReview=BizReview.acknowledge(task,current,ctx))
            }.onSuccess{save(it)}.onFailure{notice=it.message.orEmpty()}
        }
        if(record.draftReview!=null)Secondary("내부 검토 기록 취소",!busy){save(snapshot().copy(draftReview=null))}
    }
    if(notice.isNotBlank())Hint(notice)
    if("appointment_slots" in task.allowed_tools)BizCalendarSlotsPanel(snapshot(),calendarSlots,busy,{calendarSlots=it},{save(snapshot())})
    if(BizActionPreparation.enabled(task))Column(Modifier.bringIntoViewRequester(actionRequester)){
        BizActionPreparationPanel(task,snapshot(),BizContext(profiles.firstOrNull{it.id==businessRef},evidence,collectionItems=prepItems,relatedRecords=records),actionPlans,busy,{actionPlans=it},{save(snapshot())})
        if("payment_execute" in task.allowed_tools)BizPaymentReconcilePanel(task,snapshot(),BizContext(profiles.firstOrNull{it.id==businessRef},evidence),paymentReconcileData,busy,{paymentReconcileData=it},{save(snapshot())})
    }
    Column(Modifier.bringIntoViewRequester(portalRequester)){
        if(record.permitCaseLink!=null)BizPermitCasePanel(task,snapshot(),flowContext,!busy,save)
        else{
            BizPortalHandoffPanel(task,snapshot(),profiles.firstOrNull{it.id==businessRef},evidence,records,!busy,save)
            BizPortalPanel(task,!busy,profiles.firstOrNull{it.id==businessRef})
        }
    }
    Column(Modifier.bringIntoViewRequester(markRequester)){BizLocalPreparationPanel(task,snapshot(),flowContext,!busy,save)}
    Column(Modifier.bringIntoViewRequester(receiptRequester)){BizReceiptPanel(snapshot(),flowContext,!busy,save)}
    Section("확인해야 할 조건")
    Hint(task.guard)
    Hint("종결 증빙: "+task.closure_evidence)
    Hint("공식 처리 경로 후보: "+task.path)
    if(task.source_refs.isNotBlank())Hint("조사 근거 ID: "+task.source_refs)
    BizReferencePanel(task.id)
    var showTools by remember{mutableStateOf(false)}
    Secondary(if(showTools)"도구 목록 닫기" else "AI 도구 확인",!busy){showTools=!showTools}
    if(showTools){
        val available=BizTools.available(task,catalog).map{it.asJsonObject.get("name").asString}.toSet()
        task.steps.distinct().forEach{n->Hint(n+" · "+(if(n in available)"준비/내부 처리" else "미연동"))}
    }
    Secondary("업무 기록 삭제",!busy){confirmRemove=true}
    if(confirmRemove)Confirm("업무 기록 삭제","이 기기의 업무 기록, 첨부파일과 초안을 삭제합니다.",{confirmRemove=false},remove)
}
