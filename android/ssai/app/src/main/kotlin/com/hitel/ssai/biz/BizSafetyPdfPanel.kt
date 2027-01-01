package com.hitel.ssai.biz

import androidx.compose.runtime.*
import androidx.compose.ui.platform.LocalContext
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.material3.Text
import com.hitel.ssai.*
import kotlinx.coroutines.launch
import kotlinx.coroutines.CancellationException

@Composable internal fun BizSafetyPdfPanel(database:BizDatabase,caseId:String,evidence:List<BizEvidence>,enabled:Boolean,onCompared:(String,String,BizPdfTextDiff)->Unit={_,_,_->}){
    val ctx=LocalContext.current;val scope=rememberCoroutineScope()
    var oldId by remember(caseId){mutableStateOf("")}
    var newId by remember(caseId){mutableStateOf("")}
    var result by remember(caseId,evidence){mutableStateOf<BizPdfTextDiff?>(null)}
    var busy by remember{mutableStateOf(false)}
    var notice by remember{mutableStateOf("")}
    Section("MSDS 공급자 PDF 개정본 비교")
    Hint("현재 업무에 첨부된 이전·신규 PDF의 텍스트 레이어를 기기에서 비교합니다. 이미지·표 배치·법정 위험 변경 여부는 자동 확인하지 않습니다.")
    val rows=evidence.filter{it.caseId==caseId}
    if(rows.size<2)Hint("비교할 공급자 PDF 원본 2개를 첨부하십시오.")
    rows.forEach{e->CardBlock{
        Label(e.label,14f,650)
        Pill("이전 원문",e.id==oldId){if(enabled&&!busy&&e.id!=newId){oldId=e.id;result=null}}
        Pill("신규 원문",e.id==newId){if(enabled&&!busy&&e.id!=oldId){newId=e.id;result=null}}
    }}
    Primary("PDF 텍스트 변경 검출",enabled&&!busy&&oldId!=newId&&rows.any{it.id==oldId}&&rows.any{it.id==newId}){
        val a=oldId;val b=newId;busy=true;notice="";result=null
        scope.launch{
            try{val compared=BizSafetyPdf.compareEvidence(ctx,database,caseId,a,b);result=compared;onCompared(a,b,compared)}
            catch(e:CancellationException){throw e}
            catch(e:Exception){notice="PDF 텍스트 추출 또는 대조 실패. 스캔본·암호화·형식·크기를 확인하십시오."}
            finally{busy=false}
        }
    }
    result?.let{d->CardBlock{
        Label("삭제 후보 "+d.removed.size+"줄 / 추가 후보 "+d.added.size+"줄",16f,700)
        if(d.orderChanged)Hint("줄 위치 또는 순서가 바뀌었습니다.")
        if(d.removed.isEmpty()&&d.added.isEmpty())Hint("정규화된 텍스트 줄의 차이 없음. 원문 전체 동일 또는 안전성 동일을 의미하지 않습니다.")
        SelectionContainer{Text("이전 원문에서 삭제 후보:\n"+d.removed.take(30).joinToString("\n"){it.take(300)}+"\n\n신규 원문에서 추가 후보:\n"+d.added.take(30).joinToString("\n"){it.take(300)})}
        if(d.removed.size>30||d.added.size>30)Hint("각 최대 30줄만 표시합니다. 전체 원문 확인이 필요합니다.")
    }}
    if(notice.isNotBlank())Hint(notice)
}
