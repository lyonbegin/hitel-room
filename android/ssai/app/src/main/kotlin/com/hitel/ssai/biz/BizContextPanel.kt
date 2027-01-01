package com.hitel.ssai.biz

import android.provider.OpenableColumns
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.*
import androidx.compose.runtime.*
import androidx.compose.ui.platform.LocalContext
import com.hitel.ssai.*
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

@Composable internal fun BizBusinessPanel(profiles:List<BizBusiness>,selected:String,onSelect:(String)->Unit,
    onSave:(BizBusiness)->Unit,onRemove:(String)->Unit){
    var editing by remember{mutableStateOf<BizBusiness?>(null)}
    Section("사업장 공통정보")
    Hint("여러 사업장의 기본정보를 저장하고 업무에 연결합니다. 사업자번호·개인 연락처·인증정보는 입력하지 마세요.")
    profiles.forEach{p->
        Row{
            Pill(p.name,selected==p.id){onSelect(p.id)}
            Secondary("편집"){editing=p}
        }
    }
    if(selected.isNotBlank())Secondary("사업장 미지정"){onSelect("")}
    Secondary("사업장 추가"){editing=BizBusiness()}
    BizNtsStatusPanel()
    BizNtsValidationPanel()
    val p=editing
    if(p!=null){
        CardBlock{
            Input("사업장 표시명",p.name,{editing=p.copy(name=it.take(200))})
            Input("업종",p.industry,{editing=p.copy(industry=it.take(200))})
            Input("지역(시·군·구)",p.region,{editing=p.copy(region=it.take(200))})
            Input("사업 형태",p.entityKind,{editing=p.copy(entityKind=it.take(200))},placeholder="개인/법인 등")
            Input("근로자 규모",p.staffBand,{editing=p.copy(staffBand=it.take(200))},placeholder="사용자가 확인한 인원 또는 범위")
            Primary("사업장 저장",p.name.isNotBlank()){onSave(p);editing=null}
            if(profiles.any{it.id==p.id})Secondary("사업장 삭제"){onRemove(p.id);editing=null}
            Secondary("취소"){editing=null}
        }
    }
}

@Composable internal fun BizEvidencePanel(database:BizDatabase,caseId:String,enabled:Boolean,onChange:(List<BizEvidence>)->Unit){
    val context=LocalContext.current
    val scope=rememberCoroutineScope()
    var list by remember(caseId){mutableStateOf(runCatching{database.evidence(caseId)}.getOrDefault(emptyList()))}
    var kind by remember{mutableStateOf(BizCommon.kinds.first())}
    var notice by remember{mutableStateOf("")}
    var working by remember{mutableStateOf(false)}
    var chosen by remember{mutableStateOf<BizEvidence?>(null)}
    var remove by remember{mutableStateOf<BizEvidence?>(null)}
    fun refresh(){list=database.evidence(caseId);onChange(list)}
    val importFile=rememberLauncherForActivityResult(ActivityResultContracts.GetContent()){uri->
        if(uri!=null){
            val selectedKind=kind;working=true
            scope.launch{
                try{
                    withContext(Dispatchers.IO){
                        val name=context.contentResolver.query(uri,arrayOf(OpenableColumns.DISPLAY_NAME),null,null,null)?.use{c->
                            if(c.moveToFirst())c.getString(0) else null
                        }.orEmpty().replace(Regex("[\\p{Cntrl}]")," ").take(160).ifBlank{"첨부파일"}
                        context.contentResolver.openInputStream(uri)?.use{database.addEvidence(caseId,name,selectedKind,it)}
                            ?:error("파일 열기 실패")
                    }
                    refresh();notice="첨부파일을 암호화하여 저장했습니다."
                }catch(e:kotlinx.coroutines.CancellationException){throw e}
                catch(e:Exception){notice="첨부 실패: 파일 크기·개수 또는 저장공간을 확인해 주세요."}
                finally{working=false}
            }
        }
    }
    val export=rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("application/octet-stream")){uri->
        val item=chosen;chosen=null
        if(uri!=null&&item!=null){
            working=true
            scope.launch{
                try{withContext(Dispatchers.IO){
                    val bytes=database.readEvidence(caseId,item.id)
                    context.contentResolver.openOutputStream(uri)?.use{it.write(bytes)}?:error("파일 출력 실패")
                };notice="원본과 해시를 대조하여 파일을 내보냈습니다."}
                catch(e:kotlinx.coroutines.CancellationException){throw e}
                catch(e:Exception){notice="파일 내보내기에 실패했습니다."}
                finally{working=false}
            }
        }
    }
    Section("증빙파일 보관")
    Hint("업무당 최대 5개, 각 8MiB 이하. 파일 원문은 기기 안에 암호화 저장하며 AI에 전송하지 않습니다.")
    BizCommon.kinds.chunked(3).forEach{row->Row{row.forEach{k->Pill(k,k==kind){if(!working&&enabled)kind=k}}}}
    Primary(if(working)"파일 처리 중…" else "증빙 첨부",enabled&&!working&&list.size<5){importFile.launch("*/*")}
    list.forEach{e->
        CardBlock{
            Label(e.label,14f,700);Hint(e.kind+" · "+e.size+" bytes")
            Hint("SHA-256 "+e.sha256)
            Secondary("원본 내보내기",enabled&&!working){chosen=e;export.launch(e.label.replace('/','_').replace('\\','_'))}
            Secondary("첨부 삭제",enabled&&!working){remove=e}
        }
    }
    remove?.let{item->Confirm("증빙 삭제","현재 업무에 보관된 이 파일을 삭제합니다.",{remove=null}){
        runCatching{database.removeEvidence(caseId,item.id);refresh()}.onFailure{notice="삭제 실패"}
    }}
    if(notice.isNotBlank())Hint(notice)
}

@Composable internal fun BizDeadlinePanel(deadlines:List<BizDeadline>,enabled:Boolean,update:(List<BizDeadline>)->Unit){
    var title by remember{mutableStateOf("")}
    var date by remember{mutableStateOf("")}
    var source by remember{mutableStateOf("")}
    Section("확인한 업무 일정")
    Hint("사용자가 직접 확인한 기한을 기록합니다. 법정기한 자동 계산 및 알림은 아직 연결되지 않았습니다.")
    deadlines.sortedBy{it.date}.forEach{d->
        CardBlock{Label(d.title,14f,700);Hint(d.date+" · "+d.source)
            Secondary("일정 삭제",enabled){update(deadlines.filter{it.id!=d.id})}}
    }
    Input("일정 이름",title,{title=it.take(120)})
    Input("확인된 기한",date,{date=it.take(10)},placeholder="YYYY-MM-DD")
    Input("확인 출처",source,{source=it.take(200)},placeholder="공식 공문 또는 본인 확인")
    Primary("일정 추가",enabled&&title.isNotBlank()&&BizCommon.validDate(date)&&source.isNotBlank()&&deadlines.size<30){
        update(deadlines+BizDeadline(title=title,date=date,source=source));title="";date="";source=""
    }
}
