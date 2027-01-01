package com.hitel.ssai.biz

import android.provider.DocumentsContract
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.runtime.*
import androidx.compose.ui.platform.LocalContext
import com.hitel.ssai.*
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

@Composable internal fun BizEvidenceBundlePanel(task:BizTask,record:BizRecord,context:BizContext,database:BizDatabase,enabled:Boolean){
    val app=LocalContext.current
    val scope=rememberCoroutineScope()
    val rows=context.evidence.filter{it.caseId==record.id}
    if(rows.isEmpty())return
    var selected by remember(record.id){mutableStateOf(setOf<String>())}
    var pending by remember{mutableStateOf<BizEvidenceBundle.Plan?>(null)}
    var confirm by remember{mutableStateOf(false)}
    var working by remember{mutableStateOf(false)}
    var notice by remember{mutableStateOf("")}
    val chosen=rows.map{it.id}.filter{it in selected}
    val exporter=rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("application/zip")){uri->
        val plan=pending;pending=null
        if(uri!=null&&plan!=null){
            working=true
            scope.launch{
                try{
                    withContext(Dispatchers.IO){
                        BizEvidenceBundle.write(plan,{id->database.readEvidence(plan.caseId,id)}){
                            app.contentResolver.openOutputStream(uri,"w")?:error("파일을 만들 수 없습니다.")
                        }
                    }
                    notice="증빙 원본 해시를 대조하여 ZIP 묶음을 저장했습니다. 외부 접수는 하지 않았습니다."
                }catch(e:kotlinx.coroutines.CancellationException){throw e}
                catch(e:Exception){
                    val removed=withContext(Dispatchers.IO){runCatching{DocumentsContract.deleteDocument(app.contentResolver,uri)}.getOrDefault(false)}
                    notice=if(removed)"증빙 묶음 생성 실패. 불완전한 파일을 삭제했습니다." else "증빙 묶음 생성 실패. 선택 위치의 불완전한 ZIP은 사용하지 마십시오."
                }finally{working=false}
            }
        }
    }
    Section("제출 준비용 증빙 묶음")
    Hint("선택한 첨부 원본과 SHA-256 목록을 ZIP에 저장합니다. 내보낸 ZIP은 암호화되지 않으므로 안전한 저장 위치를 선택하십시오.")
    rows.forEach{e->
        Pill(e.label,e.id in selected){if(enabled&&!working)selected=if(e.id in selected)selected-e.id else selected+e.id}
    }
    Primary("선택한 "+chosen.size+"개 증빙 묶기",enabled&&!working&&chosen.isNotEmpty()&&record.businessRef==context.profile?.id&&record.businessRef!=null){confirm=true}
    if(confirm)Confirm("증빙 ZIP 저장","선택된 원본을 암호화되지 않은 ZIP으로 기기에 내보냅니다. 파일 내용 및 저장할 위치의 보안을 직접 확인하십시오. 외부 기관에 전송하지 않습니다.",{confirm=false}){
        runCatching{BizEvidenceBundle.plan(task,record,context,chosen)}.onSuccess{pending=it;exporter.launch(task.id+"_증빙묶음.zip")}.onFailure{notice=it.message?:"증빙 선택을 확인하십시오."}
    }
    if(notice.isNotBlank())Hint(notice)
}
