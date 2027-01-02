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

private fun readTable(context:Context,uri:Uri):String {
    val input=context.contentResolver.openInputStream(uri)?:error("파일을 열 수 없습니다.")
    return input.bufferedReader(Charsets.UTF_8).use{reader->
        val data=StringBuilder();val chunk=CharArray(4096)
        while(true){
            val n=reader.read(chunk)
            if(n<0)break
            require(data.length+n<=200000){"표의 크기가 제한을 초과했습니다."}
            data.append(chunk,0,n)
        }
        data.toString()
    }
}

@Composable internal fun BizNumbersPanel(task:BizTask,data:BizLocalData,busy:Boolean,
    update:(BizLocalData)->Unit,save:()->Unit,profile:BizBusiness?=null){
    val mode=BizNumbers.mode(task)?:return
    val context=LocalContext.current
    var notice by remember{mutableStateOf("")}
    var report by remember(data){mutableStateOf("")}
    val sourceValid=BizNumbersIntake.valid(task,profile,data)
    var detach by remember{mutableStateOf(false)}
    val header=when(mode){"tax"->BizNumbers.taxHeader;"insurance"->BizNumbers.insuranceHeader;else->BizNumbers.payHeader}
    val importRows=rememberLauncherForActivityResult(ActivityResultContracts.GetContent()){uri->
        if(uri!=null)runCatching{readTable(context,uri)}.onSuccess{update(data.copy(rows=it));notice="표를 가져왔습니다. 검증 전에 열 이름과 값을 확인해 주세요."}
            .onFailure{notice="표를 읽지 못했습니다. UTF-8 탭 구분 텍스트(최대 200,000자)를 사용해 주세요."}
    }
    val importMatches=rememberLauncherForActivityResult(ActivityResultContracts.GetContent()){uri->
        if(uri!=null)runCatching{readTable(context,uri)}.onSuccess{update(data.copy(matches=it));notice="대조표를 가져왔습니다."}
            .onFailure{notice="대조표를 읽지 못했습니다."}
    }
    val export=rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("text/plain")){uri->
        if(uri!=null && report.isNotBlank() && sourceValid)runCatching{context.contentResolver.openOutputStream(uri)?.use{it.write(report.toByteArray(Charsets.UTF_8))}
            ?:error("출력 없음")}.onSuccess{notice="내부 검토용 자료를 저장했습니다."}.onFailure{notice="내보내지 못했습니다."}
    }
    Section(when(mode){"tax"->"거래 장부 및 대사";"insurance"->"보험료 고지 및 급여·사업주 부담 대사";else->"급여 집계 및 대사"})
    Hint("이 표는 기기 내부에서 계산합니다. AI 도구에는 합계·건수와 일치 여부만 반환됩니다. 실제 주민번호, 계좌번호, 이름 대신 내부 ID를 사용해 주세요.")
    if(data.importProof!=null){
        Hint(if(sourceValid)"연결된 사업장 원본과 계산표 일치" else "연결된 원본 또는 계산표 변경 · 재가져오기 필요")
        Secondary("원본 연결 해제 후 수동 입력",!busy){detach=true}
        if(detach)Confirm("원본 연결 해제","현재 계산표를 사용자 수동 자료로 전환합니다. 원본 대조 상태를 유지하지 않습니다.",{detach=false}){update(data.copy(importProof=null));save()}
    }
    Input("집계 대상 월",data.period,{if(!busy)update(data.copy(period=it.take(7)))},placeholder="2027-01")
    Hint(if(mode=="tax")"열: ID, 거래일, 매출/매입, 공급가액(원), 기록된 세액(원). 취소·환불·가감정산은 별도 검토해야 합니다."
        else if(mode=="insurance")"열: 고유 내부 행 ID(직원×보험), 보험, 급여 근로자 부담액, 장부 사업주 부담액, 고지 근로자 부담액, 고지 사업주 부담액. 보험료율 산정은 하지 않습니다."
        else "열: 내부 직원 ID, 확정 기본급, 확정 수당, 확정 공제액(원). 시급·법정수당·보험료·세금 산출이 아니라 입력 금액의 합산입니다.")
    Hint("첫 줄은 다음 열 이름을 그대로 사용합니다(탭 구분): "+header)
    Secondary("빈 표 양식 넣기",!busy&&data.rows.isBlank()){update(data.copy(rows=header+"\n"))}
    Input("기초 자료 표",data.rows,{if(!busy)update(data.copy(rows=it.take(200000)))},multi=true,placeholder="엑셀에서 탭 구분으로 복사")
    Secondary("기초 표 파일 가져오기",!busy){importRows.launch("*/*")}
    if(mode!="insurance"){
    Hint("대조표(선택): ID, 실제 거래 합계 또는 실제 차인지급액. 첫 줄은 id와 amount를 탭으로 구분합니다. 미입력 시 대조 미확인으로 표시됩니다.")
    Secondary("빈 대조표 양식 넣기",!busy&&data.matches.isBlank()){update(data.copy(matches=BizNumbers.matchHeader+"\n"))}
    Input("대조 자료 표",data.matches,{if(!busy)update(data.copy(matches=it.take(200000)))},multi=true)
    Secondary("대조표 파일 가져오기",!busy){importMatches.launch("*/*")}
    } else if(data.matches.isNotBlank())Secondary("이전 대조표 지우기",!busy){update(data.copy(matches=""))}
    Primary("기초 자료 저장",!busy){save()}
    Primary("검증 및 내부 집계",!busy&&sourceValid){
        runCatching{BizNumbers.report(task,data)}.onSuccess{report=it;notice="집계 완료 — 법정 요건·원본증빙은 미검증입니다.";save()}
            .onFailure{report="";notice=it.message?:"자료 형식을 확인해 주세요."}
    }
    if(report.isNotBlank()){
        CardBlock{SelectionContainer{Text(report.take(6000)+(if(report.length>6000)"\n… 전체는 파일로 내보낼 수 있습니다." else ""))}}
        Secondary("내부 집계표 파일 내보내기",!busy&&sourceValid){export.launch(task.id+"_"+data.period+"_내부집계.txt")}
    }
    if(notice.isNotBlank())Hint(notice)
}

