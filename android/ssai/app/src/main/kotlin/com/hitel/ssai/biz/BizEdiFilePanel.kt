package com.hitel.ssai.biz

import android.content.Context
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.runtime.*
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalUriHandler
import com.hitel.ssai.*
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlinx.coroutines.CancellationException

private fun ediRead(ctx:Context,uri:Uri,max:Int):ByteArray=ctx.contentResolver.openInputStream(uri)?.use{input->
    val out=java.io.ByteArrayOutputStream();val buffer=ByteArray(8192)
    while(true){val n=input.read(buffer);if(n<0)break;require(out.size()+n<=max){"파일 크기 초과"};out.write(buffer,0,n)}
    out.toByteArray()
}?:error("파일 읽기 실패")
@Composable internal fun BizEdiFilePanel(taskId:String,enabled:Boolean){
    if(taskId !in listOf("B036","B037"))return
    val context=LocalContext.current;val uri=LocalUriHandler.current;val scope=rememberCoroutineScope()
    val fields=BizEdiFile.fields(taskId)
    var workbook by remember(taskId){mutableStateOf<ByteArray?>(null)}
    var tsv by remember(taskId){mutableStateOf<String?>(null)}
    var prepared by remember(taskId){mutableStateOf<ByteArray?>(null)}
    var first by remember(taskId){mutableStateOf("2")}
    var notice by remember(taskId){mutableStateOf("")}
    var busy by remember(taskId){mutableStateOf(false)}
    var confirm by remember(taskId){mutableStateOf(false)}
    var showSchema by remember(taskId){mutableStateOf(false)}
    val openBook=rememberLauncherForActivityResult(ActivityResultContracts.GetContent()){u->
        if(u!=null){busy=true;prepared=null;workbook=null
            scope.launch{try{workbook=withContext(Dispatchers.IO){ediRead(context,u,8*1024*1024)};notice="서식을 읽었습니다."}
                catch(e:CancellationException){throw e}catch(e:Exception){notice="서식을 읽지 못했습니다."}finally{busy=false}}
        }
    }
    val openRows=rememberLauncherForActivityResult(ActivityResultContracts.GetContent()){u->
        if(u!=null){busy=true;prepared=null;tsv=null
            scope.launch{try{val raw=withContext(Dispatchers.IO){ediRead(context,u,2*1024*1024).toString(Charsets.UTF_8)}
                val count=BizEdiFile.parse(taskId,raw).size;tsv=raw;notice="입력 자료 "+count+"행 형식 검증 완료"}
                catch(e:CancellationException){throw e}catch(e:Exception){notice=e.message?.takeIf{it.contains("행:")||it.contains("이내")||it.contains("1~500행")}?.take(150)?:"자료 형식 확인"}finally{busy=false}}
        }
    }
    val saveFile=rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("application/vnd.openxmlformats-officedocument.spreadsheetml.sheet")){u->
        if(u!=null&&prepared!=null){val bytes=prepared!!;busy=true
            scope.launch{try{withContext(Dispatchers.IO){context.contentResolver.openOutputStream(u)?.use{it.write(bytes)}?:error("출력 실패")};notice="XLSX 저장 완료. 공단 자료검증 및 신고는 별도입니다.";workbook=null;tsv=null;prepared=null}
                catch(e:CancellationException){throw e}catch(e:Exception){notice="저장 실패"}finally{busy=false}}
        }
    }
    Section("4대보험 EDI 신고용 서식 작성")
    Hint("공단 공식 예제 XLS를 XLSX로 저장한 빈 단일 시트 서식과 확인된 신고자료 파일을 선택합니다. 개인정보는 기기 메모리에서만 처리하며 AI·업무 DB에 전달하지 않습니다. 생성 파일에는 개인정보가 포함됩니다.")
    Secondary("공단 공식 필드·예제 서식 보기",!busy){uri.openUri(if(taskId=="B036")"https://edi.nhis.or.kr/webedi/file_sy/all_chuiduk.html" else "https://edi.nhis.or.kr/webedi/file_sy/all_sangsil.html")}
    Secondary(if(showSchema)"필드 순서 숨기기" else "공식 필드 순서 보기 ("+fields.size+"열)",!busy){showSchema=!showSchema}
    if(showSchema)fields.forEachIndexed{i,f->Hint((i+1).toString()+". "+f.name+" / 최대 "+f.length+"자리"+if(f.numeric)" 숫자" else "")}
    Secondary("빈 공식 XLSX 선택"+if(workbook!=null)" · 선택됨" else "",enabled&&!busy){openBook.launch("application/vnd.openxmlformats-officedocument.spreadsheetml.sheet")}
    Secondary("신고자료 UTF-8 TSV 선택"+if(tsv!=null)" · 검증됨" else "",enabled&&!busy){openRows.launch("*/*")}
    Hint("제목 행 없이 한 직원당 한 행, 공단 필드 순서대로 탭으로 구분합니다. 주민번호 및 코드는 선행 0을 유지하십시오.")
    Input("원본 서식의 첫 데이터 행 번호",first,{if(!busy){first=it.take(2);prepared=null}},placeholder="2")
    Primary("공식 서식에 신고자료 채우기",enabled&&!busy&&workbook!=null&&tsv!=null&&first.toIntOrNull()?.let{it in 1..30}==true){confirm=true}
    if(confirm)Confirm("신고서 작성 확인","공단 서식의 시트·열 순서·첫 자료 행을 직접 대조하셨습니까? 기존 값이 없는 부분만 채우며 해당 값의 법적 적합성이나 공단 수신은 확인하지 않습니다.",{confirm=false}){
        val b=workbook;val r=tsv;val i=first.toIntOrNull();prepared=null;busy=true
        scope.launch{try{prepared=withContext(Dispatchers.IO){BizEdiFile.fill(taskId,b?:error("missing"),i?:error("missing"),r?:error("missing"))};notice="서식 채우기 완료. 공단 자료검증 필요."}
            catch(e:CancellationException){throw e}catch(e:Exception){notice="공식 서식 형식 또는 기존 데이터 확인 필요. 서식 변경 없이 다시 선택하십시오."}finally{busy=false}}
    }
    if(prepared!=null)Primary("작성된 XLSX 기기에 저장",enabled&&!busy){saveFile.launch(if(taskId=="B036")"EDI_acquisition.xlsx" else "EDI_loss.xlsx")}
    Secondary("개인정보 자료 지우기",!busy){workbook=null;tsv=null;prepared=null;notice="화면의 자료를 지웠습니다."}
    if(notice.isNotBlank())Hint(notice)
}
