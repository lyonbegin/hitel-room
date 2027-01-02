package com.hitel.ssai.biz
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.runtime.*
import androidx.compose.ui.platform.LocalContext
import com.hitel.ssai.*

@Composable internal fun BizDossierPanel(task:BizTask,record:BizRecord,ctx:BizContext,data:BizDossierData,busy:Boolean,update:(BizDossierData)->Unit,save:()->Boolean){
    val app=LocalContext.current
    var notice by remember{mutableStateOf("")}
    var confirm by remember{mutableStateOf(false)}
    var pending by remember{mutableStateOf<String?>(null)}
    val exporter=rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("application/json")){uri->
        val json=pending;pending=null
        if(uri!=null&&json!=null)runCatching{app.contentResolver.openOutputStream(uri,"w")?.use{it.write(json.toByteArray(Charsets.UTF_8))}?:error("출력 없음")}
            .onSuccess{notice="검토 자료 JSON을 저장했습니다. 외부 제출은 하지 않았습니다."}.onFailure{notice="저장 실패. 불완전한 파일은 사용하지 마십시오."}
    }
    Section(if(task.id=="B119")"협찬 계약·게시 검토 자료" else "법인 등기 사건 검토 자료")
    Hint("확인된 사실과 미확정 사유를 구분해 기록하십시오. 공식 제출 양식이나 적법성 검증 결과가 아닙니다.")
    BizDossier.fields(task).forEach{field->
        Input(field,data.fields[field].orEmpty(),{if(!busy)update(data.copy(fields=data.fields+(field to it.take(4000)),confirmedDigest=""))},multi=true)
    }
    if(task.id in BizRegistryReconcile.tasks){
        val sp=BizRegistryReconcile.spec(task.id)
        val plan=data.registryPlan?.takeIf{it.caseRef==record.id&&it.businessRef==record.businessRef}?:BizRegistryPlan(record.id,record.businessRef.orEmpty())
        Hint("한 줄에 두 항목을 | 또는 탭으로 구분: "+sp.format+". 실제 개인정보 대신 내부 표시명을 쓰십시오. 금액은 쉼표 없이 원 단위 정수.")
        Input(sp.beforeLabel,plan.before,{if(!busy)update(data.copy(registryPlan=plan.copy(before=it.take(20000)),confirmedDigest=""))},multi=true)
        Input(sp.afterLabel,plan.after,{if(!busy)update(data.copy(registryPlan=plan.copy(after=it.take(20000)),confirmedDigest=""))},multi=true)
        runCatching{BizRegistryReconcile.compute(task,record,ctx,plan)}.onSuccess{result->
            CardBlock{Label("현재 대조 결과",16f,700);result.filterKeys{it !in setOf("task_id","submitted","registry_verified","legal_requirements_verified")}.forEach{(k,v)->Hint(k+": "+v)}}
        }.onFailure{Hint(it.message?:"변경 자료 확인 필요")}
    }
    ctx.evidence.filter{it.caseId==record.id}.forEach{e->
        Pill(e.label,e.id in data.evidence){if(!busy)update(data.copy(evidence=if(e.id in data.evidence)data.evidence-e.id else data.evidence+(e.id to e.sha256),confirmedDigest=""))}
    }
    Primary("입력 내용 및 증빙 연결 확인",!busy){
        runCatching{BizDossier.validate(task,record,ctx,data);data.copy(confirmedDigest=BizDossier.digest(data))}
            .onSuccess{update(it);notice=if(save())"검토 자료를 기기 안에 저장했습니다." else "저장 실패. 다시 저장하십시오."}
            .onFailure{notice=it.message?:"입력 자료 확인 필요"}
    }
    val ready=runCatching{BizDossier.confirmed(task,record,ctx,data)}.isSuccess
    Secondary("검토 자료 JSON 내보내기",enabled=ready&&!busy){confirm=true}
    if(confirm)Confirm("검토 자료 내보내기","입력한 사실과 증빙 목록이 암호화되지 않은 JSON에 포함됩니다. 안전한 저장 위치를 지정하십시오. 외부에 전송하지 않습니다.",{confirm=false}){
        runCatching{BizDossier.export(task,record,ctx,data)}.onSuccess{pending=it;exporter.launch(task.id+"_검토자료.json")}.onFailure{notice=it.message?:"자료 확인 필요"}
    }
    if(notice.isNotBlank())Hint(notice)
}
