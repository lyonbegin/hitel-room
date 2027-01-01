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

@Composable internal fun BizKoshaMsdsPanel(enabled:Boolean,onSelect:(BizMsdsEntry)->Unit={}){
    val scope=rememberCoroutineScope()
    var cas by remember{mutableStateOf("")}
    var key by remember{mutableStateOf("")}
    var result by remember{mutableStateOf<BizMsdsResult?>(null)}
    var busy by remember{mutableStateOf(false)}
    var confirm by remember{mutableStateOf(false)}
    var notice by remember{mutableStateOf("")}
    Section("안전보건공단 MSDS 물질 검색")
    Hint("CAS 번호로 공단의 공개 참고자료를 찾습니다. 공급자 MSDS 및 현장 위험성평가를 대체하지 않습니다.")
    Input("CAS 번호",cas,{if(enabled&&!busy){cas=it.take(12);result=null;notice=""}})
    OutlinedTextField(key,{if(enabled&&!busy)key=it.take(512)},label={Text("공공데이터포털 Decoding 인증키")},enabled=enabled&&!busy,modifier=Modifier.fillMaxWidth(),singleLine=true,visualTransformation=PasswordVisualTransformation())
    Primary("공개 자료 조회",enabled&&!busy&&BizKoshaMsds.validCas(cas)&&key.isNotBlank()){confirm=true}
    if(confirm)Confirm("공식 MSDS 자료 조회","CAS 번호와 인증키만 공공데이터포털에 전송합니다. 인증키는 저장하지 않습니다.",{confirm=false}){
        val c=cas;val k=key;key="";busy=true;result=null;notice=""
        scope.launch{
            try{result=BizKoshaMsds.search(c,k)}
            catch(e:CancellationException){throw e}
            catch(e:Exception){notice="조회 실패 또는 응답 형식 불일치. 인증키와 번호를 확인하세요."}
            finally{busy=false}
        }
    }
    if(busy)Hint("공식 데이터 조회 중")
    result?.let{r->
        Hint("공단 전체 검색 결과 "+r.total+"건 / 첫 페이지에서 CAS가 일치한 자료 "+r.entries.size+"건. 미조회가 물질 없음 또는 안전함을 의미하지 않습니다.")
        r.entries.forEach{entry->CardBlock{Label(entry.name,15f,650);Hint("CAS "+entry.cas+" / 공단 ID "+entry.chemId+" / 갱신일 "+entry.updated);Secondary("참고자료 연결",enabled&&!busy){onSelect(entry)}}}
    }
    if(notice.isNotBlank())Hint(notice)
}
