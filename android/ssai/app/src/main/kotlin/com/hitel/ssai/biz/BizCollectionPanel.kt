package com.hitel.ssai.biz

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.runtime.*
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.ui.platform.LocalContext
import com.hitel.ssai.*

@Composable internal fun BizCollectionPanel(task:BizTask,record:BizRecord,profile:BizBusiness?,evidence:List<BizEvidence>,records:List<BizRecord>,enabled:Boolean,save:(BizRecord)->Boolean){
    val context=LocalContext.current
    val items=remember(task.id){runCatching{BizPrepSources.read(context).filter{it.taskId==task.id}}.getOrDefault(emptyList())}
    if(items.isEmpty())return
    Section("준비자료 확인 및 연결")
    if(profile==null||profile.id!=record.businessRef){Hint("사업장을 먼저 연결하십시오.");return}
    val missing=BizCollection.missing(items,record,profile,evidence,records)
    Hint("사용자 확인 "+(items.size-missing.size)+"/"+items.size+"건 · 미확인 또는 변경 "+missing.size+"건")
    var expanded by remember(record.id){mutableStateOf(false)}
    var chosen by remember(record.id,profile.id){mutableStateOf("")}
    var notice by remember(record.id,profile.id){mutableStateOf("")}
    Secondary(if(expanded)"자료 확인 닫기" else "자료 확인·연결",enabled){expanded=!expanded}
    if(expanded){
        Hint("공식 자료는 위 수집처에서 직접 조회·다운로드한 후 증빙 첨부 또는 사업장 자료함에 저장하십시오. 직접 확인은 사용자가 원문을 대조했다는 기록입니다. 로그인 성공이나 법정 요건 충족을 자동 확인하지 않습니다.")
        items.forEach{i->CardBlock{
            val valid=i !in missing
            val old=record.collection?.get(i.inputId)
            RowItem(i.name,if(valid)"사용자 확인 · "+old?.kind else if(old!=null)"자료 변경 또는 재확인 필요" else "미확인"){chosen=if(chosen==i.inputId)"" else i.inputId}
            if(chosen==i.inputId)key(i.inputId,profile.id){
                var kind by remember{mutableStateOf(BizCollection.kinds.first())}
                var ref by remember(kind){mutableStateOf("")}
                var note by remember{mutableStateOf("")}
                var confirm by remember{mutableStateOf(false)}
                Hint(i.provider+" · "+i.menu)
                if(valid)Hint("기존 확인: "+old?.note)
                BizCollection.kinds.filter{it!="관련 업무"||i.relatedTaskIds.orEmpty().isNotEmpty()}.forEach{k->
                    Pill(k,kind==k){if(enabled)kind=k}
                }
                when(kind){
                    "증빙파일"->{
                        if(evidence.isEmpty())Hint("위 증빙파일 보관에서 먼저 첨부하십시오.")
                        evidence.filter{it.caseId==record.id}.forEach{e->Pill(e.label,ref==e.id){if(enabled)ref=e.id}}
                    }
                    "사업장 자료표"->{
                        if(profile.ops?.datasets.orEmpty().isEmpty())Hint("자료 관리에서 엑셀·CSV 또는 직접 입력자료를 먼저 저장하십시오.")
                        profile.ops?.datasets.orEmpty().forEach{d->Pill(d.name,ref==d.id){if(enabled)ref=d.id}}
                    }
                    "관련 업무"->{
                        val related=records.filter{BizCollection.related(i,record,it)}
                        if(related.isEmpty())Hint("같은 사업장의 관련 업무에 검토용 초안을 먼저 작성하십시오.")
                        related.forEach{r->Pill(r.title,ref==r.id){if(enabled)ref=r.id};if(ref==r.id)SelectionContainer{Hint(r.draft.take(3000))}}
                    }
                }
                Input(if(kind=="해당 없음")"해당하지 않는 사유" else "확인 범위·기간·자료 출처",note,{note=it.take(500)},multi=true,placeholder="개인정보·인증정보 제외")
                val can=BizCollection.fingerprint(i,record,profile,evidence,records,kind,ref)!=null&&note.isNotBlank()
                Primary("사용자 확인 기록",enabled&&can){confirm=true}
                if(confirm)Confirm("자료 확인","이 사업장의 해당 자료 또는 미적용 사유를 직접 확인하셨습니까? 자동 인증·법적 확인은 아닙니다.",{confirm=false}){
                    runCatching{val m=BizCollection.mark(i,record,profile,evidence,records,kind,ref,note)
                        check(save(record.copy(collection=record.collection.orEmpty()+(i.inputId to m))))}
                        .onSuccess{notice="자료 확인 기록을 저장했습니다.";chosen=""}.onFailure{notice=it.message?:"저장 실패"}
                }
                if(old!=null)Secondary("확인 기록 취소",enabled){if(save(record.copy(collection=record.collection.orEmpty()-i.inputId)))chosen=""}
            }
        }}
    }
    if(notice.isNotBlank())Hint(notice)
}

@Composable internal fun BizPortalHandoffPanel(task:BizTask,record:BizRecord,profile:BizBusiness?,evidence:List<BizEvidence>,records:List<BizRecord>,enabled:Boolean,save:(BizRecord)->Boolean){
    val context=LocalContext.current
    val choices=remember(task.id){BizPortalVariants.choices(task.id)}
    if(choices.isEmpty())return
    var selectedRoute by remember(record.id){mutableStateOf(BizPortalVariants.primary)}
    val routeKey=selectedRoute.takeIf{it in choices}?:BizPortalVariants.primary
    val route=choices.getValue(routeKey)
    val items=remember(task.id){runCatching{BizPrepSources.read(context).filter{it.taskId==task.id}}.getOrDefault(emptyList())}
    val labels=remember(task.id){runCatching{BizFormDraft.read(context).values.flatten().associate{it.id to it.label}}.getOrDefault(emptyMap())}
    val prepared=runCatching{BizCollection.prepare(task,record,profile,items,evidence,records,labels,routeKey)}.getOrNull()
    val current=prepared?.let{BizReceipts.draftHash(it)}
    var approved by remember(record.id,routeKey){mutableStateOf<String?>(null)}
    var preview by remember(record.id,current){mutableStateOf(false)}
    var pending by remember(record.id){mutableStateOf<Pair<String,String>?>(null)}
    var confirm by remember(record.id,routeKey,current){mutableStateOf(false)}
    var notice by remember(record.id){mutableStateOf("")}
    val latest by rememberUpdatedState(current)
    val export=rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("text/plain")){uri->
        val p=pending;pending=null
        if(uri!=null&&p!=null){
            if(p.first!=latest){notice="자료가 변경되어 저장을 취소했습니다."}
            else runCatching{context.contentResolver.openOutputStream(uri)?.use{it.write(p.second.toByteArray(Charsets.UTF_8))}?:error("출력 실패")}
                .onSuccess{notice="내부 접수 준비표를 저장했습니다."}.onFailure{notice="파일 저장 실패"}
        }
    }
    Section(route.actionLabel+" 인계 준비")
    if(choices.size>1){
        Hint("필요한 처리 경로를 선택하십시오. 각 경로의 확인 기록은 독립적으로 유지됩니다.")
        choices.forEach{(key,option)->Pill(option.name,key==routeKey){if(enabled)selectedRoute=key}}
    }
    Hint(if(BizPortals.provider(route)?.publicLookup==true)"공개 자료 확인용입니다. 사업자 인증·자동 조회·제출은 수행하지 않습니다." else "공식 사이트는 별도로 직접 열어 로그인하십시오. 입력 준비표는 복사·대조용이며 사이트 필드 자동입력 및 제출은 하지 않습니다.")
    Hint("현재 선택: "+route.name+" · "+route.instruction)
    if(prepared==null){Hint("사업장 선택, 준비자료 전건 확인·미적용 사유 기록, 업무 입력 또는 초안 작성 후 준비표를 만들 수 있습니다.");return}
    Secondary(if(preview)"준비표 미리보기 닫기" else "현재 접수 준비표 미리보기",enabled){preview=!preview}
    if(preview){
        SelectionContainer{Hint(prepared)}
        Primary("미리 본 준비표 확인",enabled){confirm=true}
    }
    if(confirm){
        Confirm("접수 준비표 확인","현재 자료의 적용 여부와 입력 내용을 검토하고, 공식 사이트에서 직접 대조하실 것을 확인하십시오.",{confirm=false}){approved=current}
    }
    if(approved==current){
        Hint("현재 준비표를 사용자 확인하였습니다. 실제 접수 상태는 아닙니다.")
        if(!preview)SelectionContainer{Hint(prepared)}
        Secondary("접수 준비표 파일 저장",enabled&&pending==null){
            pending=current!! to prepared;export.launch(task.id+(if(routeKey==BizPortalVariants.primary)"" else "_별도_"+routeKey.take(8))+"_접수준비표.txt")
        }
        Hint("내보낸 파일은 암호화 보관 영역 밖에 저장됩니다. 개인·사업정보 노출에 유의하십시오.")
        key(routeKey){
            val projected=BizPortalVariants.view(record,routeKey)
            BizPortalTransferPanel(task,projected,BizContext(profile,evidence),prepared,route,enabled){updated->
                save(BizPortalVariants.store(record,routeKey,updated))
            }
        }
    }else if(approved!=null)Hint("자료가 변경되어 다시 확인해야 합니다.")
    if(notice.isNotBlank())Hint(notice)
}
