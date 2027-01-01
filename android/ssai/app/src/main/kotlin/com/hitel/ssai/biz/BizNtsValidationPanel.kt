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

@Composable internal fun BizNtsValidationPanel(){
    val scope=rememberCoroutineScope()
    var expanded by remember{mutableStateOf(false)}
    var number by remember{mutableStateOf("")}
    var date by remember{mutableStateOf("")}
    var representative by remember{mutableStateOf("")}
    var key by remember{mutableStateOf("")}
    var result by remember{mutableStateOf<BizNtsValidationResult?>(null)}
    var busy by remember{mutableStateOf(false)}
    var confirm by remember{mutableStateOf(false)}
    var notice by remember{mutableStateOf("")}
    Secondary(if(expanded)"등록정보 진위확인 닫기" else "국세청 등록정보 진위확인",!busy){
        expanded=!expanded;number="";date="";representative="";key="";result=null;notice=""
    }
    if(!expanded)return
    Hint("사업자등록증의 번호·개업일·대표자명 3개 정보를 국세청에 전송해 등록정보 일치 여부만 확인합니다. 대표자가 외국인인 경우 등록증에 따른 영문명을 입력하십시오. 사용자의 소유권·본인인증·신고권한을 확인하지 않습니다. 입력과 키는 저장하거나 AI에 전달하지 않습니다.")
    OutlinedTextField(number,{number=it.take(12);result=null},singleLine=true,label={Text("사업자등록번호")},enabled=!busy,modifier=Modifier.fillMaxWidth(),visualTransformation=PasswordVisualTransformation())
    OutlinedTextField(date,{date=it.take(8);result=null},singleLine=true,label={Text("개업일(YYYYMMDD)")},enabled=!busy,modifier=Modifier.fillMaxWidth(),visualTransformation=PasswordVisualTransformation())
    OutlinedTextField(representative,{representative=it.take(100);result=null},singleLine=true,label={Text("대표자명")},enabled=!busy,modifier=Modifier.fillMaxWidth(),visualTransformation=PasswordVisualTransformation())
    OutlinedTextField(key,{key=it.take(512)},singleLine=true,label={Text("공공데이터포털 서비스키 (Decoding)")},enabled=!busy,modifier=Modifier.fillMaxWidth(),visualTransformation=PasswordVisualTransformation())
    Primary(if(busy)"확인 중…" else "공식 진위확인",!busy&&key.isNotBlank()&&runCatching{BizNtsValidation.params(number,date,representative)}.isSuccess){confirm=true}
    if(confirm)Confirm("등록정보 진위확인","입력한 번호, 개업일, 대표자명을 국세청 공공데이터 API로 전송합니다. 사업자등록을 변경하거나 신고하지 않습니다.",{confirm=false}){
        val input=BizNtsValidation.params(number,date,representative);val k=key;number="";date="";representative="";key="";busy=true;result=null;notice=""
        scope.launch{
            try{result=BizNtsValidation.get(input,k)}
            catch(e:CancellationException){throw e}catch(e:Exception){notice=e.message?.takeIf{it.startsWith("국세청 진위확인 실패 (HTTP ")}?:"공식 진위확인 응답 조회 또는 대조 실패"}finally{busy=false}
        }
    }
    if(notice.isNotBlank())Hint(notice)
    result?.let{r->CardBlock{
        Label(if(r.matched)"입력한 등록정보 일치" else "입력한 등록정보 확인 불가",15f,700)
        Hint(r.maskedNumber+" · 소유권 인증은 아님")
        Hint("국세청 /validate · 조회 "+java.time.Instant.ofEpochMilli(r.queriedAt).atZone(java.time.ZoneId.of("Asia/Seoul")).toLocalDateTime())
    }}
}
