package com.hitel.ssai.biz

import android.provider.OpenableColumns
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.runtime.*
import androidx.compose.ui.platform.LocalContext
import com.hitel.ssai.*
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlinx.coroutines.CancellationException

@Composable internal fun BizWorkerRecordsPanel(task:BizTask,profile:BizBusiness?,table:BizWorkerTable?,enabled:Boolean,apply:(BizWorkerTable?)->Boolean){
    val cols=BizWorkerRecords.columns(task.id)
    if(cols.isEmpty())return
    val ctx=LocalContext.current;val scope=rememberCoroutineScope()
    val business=profile?.id.orEmpty()
    var current by remember(task.id,business){mutableStateOf(table?.takeIf{it.businessRef==business})}
    var source by remember(task.id,business){mutableStateOf(current?.source.orEmpty())}
    var rowInput by remember(task.id,business){mutableStateOf(List(cols.size){""})}
    var index by remember(task.id,business){mutableIntStateOf(0)}
    var notice by remember(task.id,business){mutableStateOf("")}
    var working by remember(task.id,business){mutableStateOf(false)}
    var confirm by remember(task.id,business){mutableStateOf(false)}
    var clear by remember(task.id,business){mutableStateOf(false)}
    var expanded by remember(task.id,business){mutableStateOf(false)}
    val import=rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()){u->
        if(u!=null&&business.isNotBlank()){
            working=true
            scope.launch{try{
                current=withContext(Dispatchers.IO){
                    val name=ctx.contentResolver.query(u,arrayOf(OpenableColumns.DISPLAY_NAME),null,null,null)?.use{if(it.moveToFirst())it.getString(0) else null}.orEmpty()
                    val bytes=ctx.contentResolver.openInputStream(u)?.use(BizSpreadsheet::read)?:error("파일 열기 실패")
                    BizWorkerRecords.fromDataset(task.id,BizSpreadsheet.parse(bytes,name,"노무"),business)
                }
                source=current?.source.orEmpty();index=0;notice="가져온 자료를 확인하십시오."
            }catch(e:CancellationException){throw e}catch(e:Exception){notice=e.message?:"자료 가져오기 실패"}finally{working=false}}
        }
    }
    val exportTemplate=rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("text/csv")){u->if(u!=null)runCatching{
        ctx.contentResolver.openOutputStream(u)?.use{it.write(BizSpreadsheet.csv(cols))}?:error("출력 실패")
    }.onSuccess{notice="표준 양식을 저장했습니다."}.onFailure{notice="양식 저장 실패"}}
    var pendingExport by remember(task.id,business){mutableStateOf<BizWorkerTable?>(null)}
    val exportRows=rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("text/csv")){u->
        val p=pendingExport;pendingExport=null
        if(u!=null&&p!=null)runCatching{ctx.contentResolver.openOutputStream(u)?.use{it.write(BizSpreadsheet.csv(p.columns,p.rows))}?:error("출력 실패")}
            .onSuccess{notice="내부 검토표를 내보냈습니다."}.onFailure{notice="내보내기 실패"}
    }
    Section("근로자 업무별 자료표")
    Hint("이름, 주민번호, 연락처 대신 영문으로 시작하는 내부 ID를 사용하십시오. 아래는 업무별 검토 후보 항목이며 공식 신고서·법정 필드 확정판이 아닙니다.")
    if(business.isBlank()){Hint("사업장을 연결하십시오.");return}
    if(table?.businessRef!=business&&table!=null)Hint("다른 사업장 자료는 표시하지 않습니다.")
    Secondary(if(expanded)"근로자 자료표 닫기" else "근로자 자료표 열기"){expanded=!expanded}
    val stored=table?.takeIf{it.businessRef==business&&it.confirmed}
    if(stored!=null)Hint("저장된 확인표 "+stored.rows.size+"행"+if(current!=stored)" · 화면 변경분 미저장" else "")
    if(!expanded){if(stored==null)Hint("자료 확인 필요");return}
    if(stored!=null)Secondary("저장된 근로자 확인표 삭제",enabled&&!working){clear=true}
    if(clear)Confirm("저장 자료 삭제","현재 업무의 저장된 근로자 자료표를 삭제합니다.",{clear=false}){
        if(apply(null)){current=null;source="";index=0;notice="삭제했습니다."}else notice="삭제 실패"
    }
    Secondary("표준 엑셀용 CSV 양식",enabled&&!working){exportTemplate.launch(task.id+"_근로자_양식.csv")}
    Secondary("엑셀·CSV·TSV 가져오기",enabled&&!working){import.launch(arrayOf("application/vnd.openxmlformats-officedocument.spreadsheetml.sheet","text/*","application/octet-stream"))}
    profile?.ops?.datasets.orEmpty().filter{d->cols.all{it in d.columns}}.forEach{d->
        Secondary("사업장 자료표: "+d.name,enabled&&!working){runCatching{BizWorkerRecords.fromDataset(task.id,d,business)}.onSuccess{current=it;source=it.source;index=0}.onFailure{notice=it.message?:"형식 확인 필요"}}
    }
    Input("확인 자료 출처",source,{if(enabled&&!working){source=it.take(300);current=current?.copy(confirmed=false)}})
    cols.forEachIndexed{i,label->Input(label,rowInput[i],{v->if(enabled&&!working)rowInput=rowInput.toMutableList().also{it[i]=v.take(300)}})}
    Secondary("작성 행 추가",enabled&&!working&&source.isNotBlank()&&rowInput.all{it.isNotBlank()}){
        runCatching{
            val x=BizWorkerTable(cols,current?.rows.orEmpty()+listOf(rowInput.map{it.trim()}),source,business)
            BizWorkerRecords.validate(task.id,x);x
        }.onSuccess{current=it;index=it.rows.lastIndex;rowInput=List(cols.size){""}}.onFailure{notice=it.message?:"값 확인 필요"}
    }
    current?.let{x->
        val safeIndex=index.coerceIn(0,x.rows.lastIndex)
        Hint("확인 대상 "+x.rows.size+"행 / 현재 "+(safeIndex+1)+"행")
        x.rows[safeIndex].forEachIndexed{i,v->Hint(cols[i]+": "+v)}
        Secondary("이전 행",enabled&&safeIndex>0){index=safeIndex-1}
        Secondary("다음 행",enabled&&safeIndex<x.rows.lastIndex){index=safeIndex+1}
        Secondary("현재 행 삭제",enabled&&!working){val rows=x.rows.filterIndexed{i,_->i!=safeIndex};current=if(rows.isEmpty())null else x.copy(rows=rows,confirmed=false);index=0}
        Primary("표 전체 확인·저장",enabled&&!working&&source.isNotBlank()){confirm=true}
        if(confirm)Confirm("근로자 자료 대조","사업장과 모든 행, 입력 자료 출처를 직접 확인하셨습니까? 법적 요건 확인 또는 접수는 하지 않습니다.",{confirm=false}){
            val checked=x.copy(source=source,confirmed=true)
            runCatching{BizWorkerRecords.validate(task.id,checked);check(apply(checked));checked}
                .onSuccess{current=it;notice="현재 사업장 업무에 자료표를 저장했습니다."}.onFailure{notice=it.message?:"저장 실패"}
        }
        if(x.confirmed){
            val result=runCatching{BizWorkerRecords.summary(task,x)}.getOrNull()
            result?.get("employee_amount_mismatch_rows")?.let{Hint("근로자 부담액 불일치: "+it+"행")}
            result?.get("employer_amount_mismatch_rows")?.let{Hint("사업주 부담액 불일치: "+it+"행")}
            result?.get("unchanged_wage_rows")?.let{Hint("변경 전후 보수 동일: "+it+"행")}
            Secondary("확인한 내부 표 내보내기",enabled&&!working&&pendingExport==null){pendingExport=x;exportRows.launch(task.id+"_검토자료.csv")}
            Hint("내보낸 파일은 기기의 암호화된 앱 저장 영역 밖에 저장됩니다.")
        }
    }
    if(notice.isNotBlank())Hint(notice)
}
