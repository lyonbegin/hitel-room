package com.hitel.ssai.biz

import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.PasswordVisualTransformation
import com.hitel.ssai.*
import kotlinx.coroutines.launch
import kotlinx.coroutines.CancellationException

@Composable internal fun BizWork24Panel(enabled:Boolean){
    val scope=rememberCoroutineScope()
    var expanded by remember{mutableStateOf(false)}
    var number by remember{mutableStateOf("")}
    var key by remember{mutableStateOf("")}
    var page by remember{mutableStateOf("1")}
    var expected by remember{mutableStateOf("")}
    var result by remember{mutableStateOf<BizWork24Result?>(null)}
    var busy by remember{mutableStateOf(false)}
    var confirm by remember{mutableStateOf(false)}
    var notice by remember{mutableStateOf("")}
    val active=enabled&&!busy
    Section("고용24 게시 공고 확인")
    Secondary(if(expanded)"게시 공고 조회 닫기" else "공식 채용정보 조회",active){
        expanded=!expanded;number="";key="";result=null;notice="";expected=""
    }
    if(!expanded)return
    Hint("사업자번호에 대한 공개 채용공고만 조회합니다. 구인인증번호가 일치하는 경우 게시 여부를 대조할 수 있습니다. 접수·승인·공고 등록 기능은 아닙니다.")
    OutlinedTextField(number,{if(active){number=it.take(12);result=null}},singleLine=true,label={Text("사업자등록번호")},enabled=active,modifier=Modifier.fillMaxWidth(),visualTransformation=PasswordVisualTransformation())
    OutlinedTextField(key,{if(active)key=it.take(512)},singleLine=true,label={Text("고용24 기업회원 API 인증키")},enabled=active,modifier=Modifier.fillMaxWidth(),visualTransformation=PasswordVisualTransformation())
    Input("구인인증번호(선택)",expected,{if(active)expected=it.take(80)})
    Input("조회 페이지",page,{if(active){page=it.take(4);result=null}})
    Primary(if(busy)"조회 중…" else "고용24 공고 읽기",active&&key.isNotBlank()&&runCatching{BizNtsStatus.normalize(number)}.isSuccess&&(page.toIntOrNull()?:0) in 1..1000){confirm=true}
    if(confirm)Confirm("공개 채용공고 조회","고용24에 입력 사업자번호를 전송하여 선택한 한 페이지(최대 20건)를 읽습니다. 등록이나 수정은 없습니다.",{confirm=false}){
        val n=number;val k=key;val p=page.toInt();number="";key="";busy=true;result=null;notice=""
        scope.launch{
            try{result=BizWork24.get(n,k,p)}
            catch(e:CancellationException){throw e}catch(e:Exception){notice=e.message?.takeIf{it.startsWith("고용24 조회 실패 (HTTP ")}?:"공고 조회 또는 XML 응답 검증 실패"}finally{busy=false}
        }
    }
    if(notice.isNotBlank())Hint(notice)
    result?.let{r->
        Hint("API 검색 총 "+r.total+"건 · "+r.page+"페이지 · 응답 사업자번호 대조 "+r.rows.size+"건")
        if(expected.isNotBlank())Hint(if(r.rows.any{it.authNo==expected.trim()})"입력한 구인인증번호가 이 사업자번호의 공개 조회 결과에서 확인되었습니다." else "이 페이지에서 입력한 번호를 확인하지 못했습니다. 미게시·미승인이라고 단정할 수 없습니다.")
        r.rows.forEach{p->CardBlock{
            Label(p.title,15f,700);Text(p.company);Hint(p.region+" · "+p.salary)
            SelectionContainer{Text("구인인증번호: "+p.authNo)}
            Hint("등록 "+p.registered+" / 마감 "+p.closes)
        }}
        Hint("조회 "+java.time.Instant.ofEpochMilli(r.retrievedAt).atZone(java.time.ZoneId.of("Asia/Seoul")).toLocalDateTime()+" · 결과는 기기에 저장하지 않습니다.")
    }
}
