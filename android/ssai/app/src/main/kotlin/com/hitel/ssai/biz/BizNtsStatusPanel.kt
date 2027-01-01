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

@Composable internal fun BizNtsStatusPanel(){
    val scope=rememberCoroutineScope()
    var expanded by remember{mutableStateOf(false)}
    var number by remember{mutableStateOf("")}
    var key by remember{mutableStateOf("")}
    var result by remember{mutableStateOf<BizNtsResult?>(null)}
    var busy by remember{mutableStateOf(false)}
    var confirm by remember{mutableStateOf(false)}
    var notice by remember{mutableStateOf("")}
    Secondary(if(expanded)"국세청 조회 닫기" else "국세청 사업자등록 상태조회",!busy){
        expanded=!expanded;number="";key="";result=null;notice=""
    }
    if(!expanded)return
    Hint("사업자등록번호를 국세청 공공데이터 API에 일회성 전송하여 계속·휴업·폐업 상태와 과세유형을 조회합니다. 소유권 인증 또는 세무 신고가 아닙니다. 번호와 키는 저장하거나 AI로 전송하지 않습니다.")
    OutlinedTextField(number,{number=it.take(12);result=null},singleLine=true,label={Text("사업자등록번호")},enabled=!busy,modifier=Modifier.fillMaxWidth(),visualTransformation=PasswordVisualTransformation())
    OutlinedTextField(key,{key=it.take(512)},singleLine=true,label={Text("공공데이터포털 서비스키 (Decoding)")},enabled=!busy,modifier=Modifier.fillMaxWidth(),visualTransformation=PasswordVisualTransformation())
    Primary(if(busy)"조회 중…" else "공식 상태 조회",!busy&&key.isNotBlank()&&runCatching{BizNtsStatus.normalize(number)}.isSuccess){confirm=true}
    if(confirm)Confirm("국세청 상태 조회","입력한 사업자등록번호를 국세청 공공데이터 API에 전송합니다. 신고나 등록 변경은 하지 않습니다.",{confirm=false}){
        val n=number;val k=key;number="";key="";busy=true;result=null;notice=""
        scope.launch{
            try{result=BizNtsStatus.get(n,k)}
            catch(e:CancellationException){throw e}catch(e:Exception){notice=e.message?.takeIf{it.startsWith("국세청 조회 실패 (HTTP ")}?:"공식 응답 조회 또는 검증 실패"}finally{busy=false}
        }
    }
    if(notice.isNotBlank())Hint(notice)
    result?.let{r->CardBlock{
        Label(r.status,15f,700);Hint(r.maskedNumber)
        if(r.taxType.isNotBlank())Text(r.taxType)
        if(r.closedOn.isNotBlank())Hint("폐업일: "+r.closedOn)
        Hint("국세청 /status · 조회 "+java.time.Instant.ofEpochMilli(r.queriedAt).atZone(java.time.ZoneId.of("Asia/Seoul")).toLocalDateTime())
    }}
}
