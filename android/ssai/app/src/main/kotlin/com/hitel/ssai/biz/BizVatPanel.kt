package com.hitel.ssai.biz

import androidx.compose.runtime.*
import androidx.compose.ui.platform.LocalContext
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.coroutines.launch
import kotlinx.coroutines.CancellationException
import com.hitel.ssai.*

@Composable internal fun BizVatPanel(data:BizVatData,enabled:Boolean,update:(BizVatData)->Unit,save:()->Unit){
    val context=LocalContext.current;val scope=rememberCoroutineScope()
    var raw by remember{mutableStateOf("")}
    var localPreview by remember(data.period,raw){mutableStateOf<VatLedgerSummary?>(null)}
    var acceptLedger by remember{mutableStateOf(false)}
    var ioBusy by remember{mutableStateOf(false)}
    val importer=rememberLauncherForActivityResult(ActivityResultContracts.GetContent()){u->
        if(u!=null){ioBusy=true;scope.launch{
            try{raw=withContext(Dispatchers.IO){context.contentResolver.openInputStream(u)?.bufferedReader(Charsets.UTF_8)?.use{r->
                val out=StringBuilder();val b=CharArray(4096);while(true){val n=r.read(b);if(n<0)break;require(out.length+n<=200000);out.append(b,0,n)};out.toString()
            }?:error("read")}}
            catch(e:CancellationException){throw e}catch(e:Exception){raw=""}finally{ioBusy=false}
        }}
    }
    var exportData by remember{mutableStateOf("")}
    var confirm by remember{mutableStateOf(false)}
    var notice by remember{mutableStateOf("")}
    val exporter=rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("application/json")){u->
        if(u!=null&&exportData.isNotBlank()){val snapshot=exportData;ioBusy=true;scope.launch{
            try{withContext(Dispatchers.IO){context.contentResolver.openOutputStream(u)?.use{it.write(snapshot.toByteArray(Charsets.UTF_8))}?:error("write")};notice="내부 검토용 JSON 저장 완료 (홈택스 제출 파일 아님)"}
            catch(e:CancellationException){throw e}catch(e:Exception){notice="저장 실패"}finally{ioBusy=false;exportData=""}
        }}
    }
    Section("일반과세자 부가가치세 차액 계산")
    Hint("국세청 안내에 따른 매출세액−공제가능 매입세액의 중간 계산입니다. 간이과세, 공제 적격성, 가산세, 기타 공제·예정납부 등 최종 신고액 계산은 제외합니다.")
    Input("과세기간",data.period,{if(enabled)update(data.copy(period=it.take(7),confirmed=false,ledger=null))},placeholder="2026-H2")
    Input("확인된 매출세액 (원)",data.salesVat,{if(enabled)update(data.copy(salesVat=it.take(13),confirmed=false,ledger=null))})
    Input("기록된 매입세액 총액 (원)",data.totalPurchaseVat,{if(enabled)update(data.copy(totalPurchaseVat=it.take(13),confirmed=false,ledger=null))})
    Input("확인된 공제가능 매입세액 (원)",data.eligiblePurchaseVat,{if(enabled)update(data.copy(eligiblePurchaseVat=it.take(13),confirmed=false,ledger=null))})
    Primary("일반과세자 세액 확인 후 계산",enabled){confirm=true}
    if(confirm)Confirm("과세유형 및 세액 확인","일반과세자이며 입력 기간의 매출세액과 매입세액 합계, 공제가능 금액을 직접 확인하셨습니까? 최종 법정 신고세액이 아닙니다.",{confirm=false}){
        val checked=data.copy(confirmed=true)
        runCatching{BizVat.compute(checked)}.onSuccess{update(checked);save();notice="산술 차액 계산 완료."}.onFailure{notice=it.message?:"입력값 오류"}
    }
    Section("반기 장부 신고자료 대조")
    Hint("일반 국내 양수 과세 거래만 입력합니다. 영세·면세·취소·수정 거래는 별도 검토해야 합니다. 공제가능액은 사업주가 증빙에 따라 직접 확인하여 입력합니다.")
    Hint("TSV 첫 줄: "+BizVatLedger.header+" / 매출의 deductible_vat는 0")
    Secondary("빈 반기 표",enabled&&!ioBusy&&raw.isBlank()){raw=BizVatLedger.header+"\n"}
    Input("반기 거래 TSV",raw,{if(enabled&&!ioBusy)raw=it.take(200000)},multi=true)
    Secondary("거래 TSV 파일 선택",enabled&&!ioBusy){importer.launch("*/*")}
    Primary("기간·중복·금액 확인 및 합산",enabled&&!ioBusy&&raw.isNotBlank()){
        runCatching{BizVatLedger.summarize(data.period,raw)}.onSuccess{localPreview=it;notice="반기 표 검증 완료. 공제액 확인 후 적용하십시오."}.onFailure{localPreview=null;notice=it.message?:"장부 검증 실패"}
    }
    localPreview?.let{s->CardBlock{
        Hint("거래 "+s.count+"건 / 매출세액 "+s.salesVat+"원 / 매입세액 "+s.purchaseVat+"원 / 공제가능 입력 "+s.deductibleVat+"원")
        Hint("원본 SHA-256: "+s.sourceSha256)
        Primary("이 집계로 신고 입력자료 확정",enabled&&!ioBusy){acceptLedger=true}
    }}
    if(acceptLedger)Confirm("반기 장부 및 공제액 확인","입력 거래와 공제액을 직접 검토하셨습니까? 실제 원본 증빙 및 법정 적격성은 검증하지 않습니다.",{acceptLedger=false}){
        localPreview?.let{s->update(BizVatLedger.apply(s));save();raw="";notice="합계와 원본 해시를 저장했습니다. 원본 표는 저장하지 않았습니다."}
    }
    Secondary("입력 표 지우기",enabled&&!ioBusy){raw="";localPreview=null}
    if(runCatching{BizVatLedger.checked(data)}.isSuccess)Secondary("신고 입력 검토자료 JSON 저장",enabled&&!ioBusy){
        exportData=BizVatLedger.json(data);exporter.launch("SSAI_VAT_"+data.period+"_internal.json")
    }
    if(data.confirmed)runCatching{BizVat.compute(data)}.getOrNull()?.let{r->
        CardBlock{Label("조정 전 세액 차액: "+r["pre_adjustment_difference"]+"원",18f,700);Hint("음수는 중간 계산상 매입세액 초과입니다. 실제 환급 확정이 아닙니다.")}
    }
    if(notice.isNotBlank())Hint(notice)
}
