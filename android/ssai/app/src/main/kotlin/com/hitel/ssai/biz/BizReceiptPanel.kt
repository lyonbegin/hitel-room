package com.hitel.ssai.biz

import androidx.compose.foundation.layout.Row
import androidx.compose.runtime.*
import com.hitel.ssai.*

@Composable internal fun BizReceiptPanel(record:BizRecord,context:BizContext,enabled:Boolean,onSave:(BizRecord)->Boolean){
    var status by remember(record.id){mutableStateOf(BizReceipts.states.first())}
    var portal by remember(record.id){mutableStateOf("")}
    var ref by remember(record.id){mutableStateOf("")}
    var date by remember(record.id){mutableStateOf("")}
    var evidenceId by remember(record.id){mutableStateOf("")}
    var notice by remember(record.id){mutableStateOf("")}
    var confirm by remember(record.id){mutableStateOf(false)}
    Section("실제 외부 처리 증빙")
    Hint("공식 사이트에 로그인해 직접 처리하신 뒤 접수증·결과 통지·영수증을 첨부하고 확인 기록을 남겨 주세요. 이 기록은 자동 접수 또는 기관의 인증이 아닙니다.")
    record.receipts.orEmpty().asReversed().forEach{r->CardBlock{
        Label(r.status+" · "+r.portal,15f,700)
        Hint(r.date+" / "+r.receiptRef)
        Hint(BizReceipts.integrity(r,record,context.evidence))
        Hint("증빙 SHA-256 "+r.evidenceSha256)
    }}
    if(context.profile==null){Hint("업무에 사업장을 연결하시면 기록을 남길 수 있습니다.");return}
    if(context.evidence.isEmpty()){Hint("증빙파일 보관에서 접수증 또는 결과 파일을 먼저 첨부해 주세요.");return}
    BizReceipts.states.chunked(2).forEach{row->Row{row.forEach{s->Pill(s,status==s){if(enabled)status=s}}}}
    Input("직접 확인한 기관·서비스",portal,{if(enabled)portal=it.take(160)})
    Input("접수·결과 확인 번호",ref,{if(enabled)ref=it.take(120)},placeholder="주민번호·인증정보 제외")
    Input("확인 날짜",date,{if(enabled)date=it.take(10)},placeholder="YYYY-MM-DD")
    context.evidence.forEach{e->Pill(e.label,e.id==evidenceId){if(enabled)evidenceId=e.id}}
    val possible=enabled&&portal.isNotBlank()&&ref.isNotBlank()&&BizCommon.validDate(date)&&context.evidence.any{it.id==evidenceId}&&record.receipts.orEmpty().size<30
    Primary("확인 기록 추가",possible){confirm=true}
    if(confirm)Confirm("외부 처리 결과 기록","현재 연결 사업장과 증빙을 바탕으로 사용자가 직접 확인한 결과를 기기에 기록합니다. 기관에 제출하거나 납부하지 않습니다.",{confirm=false}){
        runCatching{BizReceipts.append(record,context,status,portal.trim(),ref.trim(),date,evidenceId)}.onSuccess{
            if(onSave(it)){notice="기기에 사용자 확인 기록을 추가했습니다.";portal="";ref="";date="";evidenceId=""}else notice="기기 저장 실패"
        }.onFailure{notice=it.message.orEmpty()}
    }
    if(notice.isNotBlank())Hint(notice)
}
