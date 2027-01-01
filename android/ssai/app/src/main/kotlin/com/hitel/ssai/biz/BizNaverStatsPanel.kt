package com.hitel.ssai.biz

import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.PasswordVisualTransformation
import com.hitel.ssai.*
import kotlinx.coroutines.launch
import kotlinx.coroutines.CancellationException
import java.time.YearMonth
import java.time.ZoneId

@Composable internal fun BizNaverStatsPanel(data:BizAdData,enabled:Boolean,onImport:(BizAdData)->Unit){
    val scope=rememberCoroutineScope()
    var expanded by remember{mutableStateOf(false)}
    var account by remember{mutableStateOf("")}
    var campaign by remember{mutableStateOf("")}
    var license by remember{mutableStateOf("")}
    var secret by remember{mutableStateOf("")}
    var period by remember{mutableStateOf(YearMonth.now(ZoneId.of("Asia/Seoul")).minusMonths(1).toString())}
    var busy by remember{mutableStateOf(false)}
    var confirm by remember{mutableStateOf(false)}
    var importConfirm by remember{mutableStateOf(false)}
    var result by remember{mutableStateOf<BizNaverStat?>(null)}
    var notice by remember{mutableStateOf("")}
    val available=enabled&&!busy
    Section("네이버 검색광고 실제 성과")
    Secondary(if(expanded)"성과 조회 닫기" else "실제 월별 성과 조회",available){
        expanded=!expanded;if(!expanded){account="";campaign="";license="";secret="";result=null;notice=""}
    }
    if(!expanded)return
    Hint("완료된 한 달과 광고계정의 캠페인 ID를 지정하여 통계를 읽습니다. 전환은 구매만을 의미하지 않으며 광고주 설정에 따른 수치입니다.")
    Input("광고계정 번호",account,{if(available){account=it.take(20);result=null}})
    Input("캠페인 ID",campaign,{if(available){campaign=it.take(100);result=null}},placeholder="cmp-...")
    Input("조회 월",period,{if(available){period=it.take(7);result=null}},placeholder="YYYY-MM")
    OutlinedTextField(license,{if(available)license=it.take(512)},singleLine=true,label={Text("API License")},enabled=available,modifier=Modifier.fillMaxWidth(),visualTransformation=PasswordVisualTransformation())
    OutlinedTextField(secret,{if(available)secret=it.take(512)},singleLine=true,label={Text("Secret Key")},enabled=available,modifier=Modifier.fillMaxWidth(),visualTransformation=PasswordVisualTransformation())
    Primary(if(busy)"조회 중…" else "네이버 월간 성과 읽기",available&&account.isNotBlank()&&campaign.isNotBlank()&&license.isNotBlank()&&secret.isNotBlank()&&runCatching{BizNaverStats.month(period)}.isSuccess){confirm=true}
    if(confirm)Confirm("월간 성과 조회","계정 "+account+" / 캠페인 "+campaign+" / "+period+"의 통계를 읽습니다. 외부 변경 및 결제는 없습니다.",{confirm=false}){
        val a=account;val c=campaign;val l=license;val s=secret;val p=period
        busy=true;result=null;notice="";license="";secret=""
        scope.launch{
            try{result=BizNaverStats.get(a,l,s,c,p);notice="네이버 API 응답 기간 확인"}
            catch(e:CancellationException){throw e}catch(e:Exception){notice=e.message?.takeIf{it.startsWith("네이버 통계 조회 실패 (HTTP ")||it=="응답 기간을 확인하지 못했습니다."||it=="현재 계정의 캠페인을 확인하지 못했습니다."}?: "성과 조회 실패 또는 수치 형식 불일치"}finally{busy=false}
        }
    }
    if(notice.isNotBlank())Hint(notice)
    result?.let{r->CardBlock{
        Label(r.campaign+" · "+r.month,15f,700)
        Hint(r.since+" ~ "+r.until+" · 출처: 네이버 /stats")
        val names=mapOf("impCnt" to "노출수","clkCnt" to "클릭수","salesAmt" to "광고비(원)","ccnt" to "전체 전환수","convAmt" to "전환 매출액(원)")
        names.forEach{(k,v)->Text(v+": "+(r.amounts[k]?:"미제공"))}
        if(!BizNaverStats.importable(r))Hint("일부 수치가 누락되거나 정수 입력 형식과 맞지 않아 내부 집계표로 가져올 수 없습니다.")
        Secondary("광고 성과 기록에 가져오기",available&&BizNaverStats.importable(r)){importConfirm=true}
    }}
    if(importConfirm)Confirm("성과 기록 교체","현재 내부 월별 집계값을 검증한 API 응답으로 교체합니다. 캠페인 계획은 그대로 유지됩니다.",{importConfirm=false}){
        result?.let{onImport(BizNaverStats.applyTo(it,data))}
    }
}
