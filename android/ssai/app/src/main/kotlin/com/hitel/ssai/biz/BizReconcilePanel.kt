package com.hitel.ssai.biz

import android.content.Context
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.runtime.*
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.material3.Text
import androidx.compose.ui.platform.LocalContext
import com.hitel.ssai.*

private fun readReconcileTable(context:Context,uri:Uri):String =
    (context.contentResolver.openInputStream(uri)?:error("파일을 열 수 없습니다.")).reader(Charsets.UTF_8).use{reader->
        val out=StringBuilder();val buf=CharArray(4096)
        while(true){val n=reader.read(buf);if(n<0)break;require(out.length+n<=200000){"표 크기 초과"};out.append(buf,0,n)}
        require('\uFFFD' !in out){"UTF-8 인코딩을 확인하십시오."}
        out.toString()
    }

@Composable internal fun BizReconcilePanel(task:BizTask,data:BizReconcileData,busy:Boolean,update:(BizReconcileData)->Unit,save:()->Unit){
    val choices=task.allowed_tools.filter{it in BizReconciliation.handlers}
    if(choices.isEmpty())return
    val context=LocalContext.current
    var mode by remember(task.id){mutableStateOf(choices.first())}
    var notice by remember{mutableStateOf("")}
    var report by remember(data,mode){mutableStateOf("")}
    var importTarget by remember{mutableStateOf("")}
    var exportContent by remember{mutableStateOf("")}
    fun label(n:String)=when(n){"tax_compare"->"원신고·정정안 비교";"tax_bill_match"->"신고·고지·납부 대사";else->"계약 조항 비교"}
    val input=rememberLauncherForActivityResult(ActivityResultContracts.GetContent()){uri->
        if(uri!=null)runCatching{readReconcileTable(context,uri)}.onSuccess{
            if(!busy){val next=when(importTarget){
                "tax_compare"->data.copy(taxComparison=it)
                "tax_bill_match"->data.copy(taxBills=it)
                "old"->data.copy(oldClauses=it)
                "new"->data.copy(newClauses=it)
                else->data
            };update(next);notice="표를 불러왔습니다. 대조 전에 확인하십시오."}
        }.onFailure{notice="표를 읽지 못했습니다. UTF-8 탭 구분 텍스트를 사용하십시오."}
    }
    val output=rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("text/plain")){uri->
        if(uri!=null&&exportContent.isNotBlank())runCatching{
            context.contentResolver.openOutputStream(uri)?.use{it.write(exportContent.toByteArray(Charsets.UTF_8))}?:error("출력 없음")
        }.onSuccess{notice="대조 결과를 저장했습니다."}.onFailure{notice="결과를 내보내지 못했습니다."}
        exportContent=""
    }
    Section("업무 자료 정밀 대조")
    Hint("원본 표는 암호화된 기기 기록에 보관되며 AI에는 집계값만 전달됩니다. 기관 또는 법적 적합성 확인을 대체하지 않습니다.")
    if(choices.size>1)choices.forEach{n->Pill(label(n),mode==n){if(!busy)mode=n}}
    Label(label(mode),16f,700)
    if(mode!="contract_compare")Input("신고 대상 기간",data.period,{if(!busy)update(data.copy(period=it.take(10)))},placeholder="2026-H2 또는 2026-12")
    when(mode){
        "tax_compare"->{
            Hint("열: 내부 ID, 원신고 금액, 정정안 금액. 확인된 원 단위 금액(음수 포함)을 입력하십시오. 차액은 환급 결정이 아닙니다.")
            Secondary("빈 입력표 넣기",!busy&&data.taxComparison.isBlank()){update(data.copy(taxComparison=BizReconciliation.compareHeader+"\n"))}
            Input("원신고·정정안 표",data.taxComparison,{if(!busy)update(data.copy(taxComparison=it.take(200000)))},multi=true)
            Secondary("TSV 파일 불러오기",!busy){importTarget=mode;input.launch("*/*")}
        }
        "tax_bill_match"->{
            Hint("열: 내부 ID, 신고액, 고지액, 확인한 납부액. 납부를 확인하지 못했다면 마지막 열은 빈 값으로 두십시오.")
            Secondary("빈 입력표 넣기",!busy&&data.taxBills.isBlank()){update(data.copy(taxBills=BizReconciliation.billHeader+"\n"))}
            Input("신고·고지·납부 대조표",data.taxBills,{if(!busy)update(data.copy(taxBills=it.take(200000)))},multi=true)
            Secondary("TSV 파일 불러오기",!busy){importTarget=mode;input.launch("*/*")}
        }
        else->{
            Hint("열: 동일한 조항 ID와 조항 내용. 각 조항은 한 줄에 입력하십시오. 원본과 수정본의 동일 조항 ID를 직접 지정해야 합니다.")
            Secondary("이전 조항 빈 표 넣기",!busy&&data.oldClauses.isBlank()){update(data.copy(oldClauses=BizReconciliation.clauseHeader+"\n"))}
            Input("이전 계약 조항 표",data.oldClauses,{if(!busy)update(data.copy(oldClauses=it.take(200000)))},multi=true)
            Secondary("이전 계약 TSV 가져오기",!busy){importTarget="old";input.launch("*/*")}
            Secondary("신규 조항 빈 표 넣기",!busy&&data.newClauses.isBlank()){update(data.copy(newClauses=BizReconciliation.clauseHeader+"\n"))}
            Input("신규 계약 조항 표",data.newClauses,{if(!busy)update(data.copy(newClauses=it.take(200000)))},multi=true)
            Secondary("신규 계약 TSV 가져오기",!busy){importTarget="new";input.launch("*/*")}
        }
    }
    Primary("대조 자료 저장",!busy){save()}
    Primary("대조 실행",!busy){
        runCatching{BizReconciliation.report(mode,data)}.onSuccess{report=it;save();notice="대조 처리를 완료했습니다."}.onFailure{report="";notice=it.message?:"자료를 확인하십시오."}
    }
    if(report.isNotBlank()){
        CardBlock{SelectionContainer{Text(report.take(6000)+(if(report.length>6000)"\n… 전체 결과는 파일로 저장할 수 있습니다." else ""))}}
        Secondary("대조 결과 파일 저장",!busy){exportContent=report;output.launch(task.id+"_"+mode+"_대조.txt")}
    }
    if(notice.isNotBlank())Hint(notice)
}
