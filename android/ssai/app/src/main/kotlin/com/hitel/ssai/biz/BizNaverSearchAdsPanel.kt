package com.hitel.ssai.biz

import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.Modifier
import androidx.compose.foundation.layout.fillMaxWidth
import com.hitel.ssai.*
import kotlinx.coroutines.launch

@Composable internal fun BizNaverSearchAdsPanel(enabled:Boolean,onRead:(Int?)->Unit = {}){
    val scope=rememberCoroutineScope()
    var expanded by remember{mutableStateOf(false)}
    var customer by remember{mutableStateOf("")}
    var license by remember{mutableStateOf("")}
    var secret by remember{mutableStateOf("")}
    var busy by remember{mutableStateOf(false)}
    var confirm by remember{mutableStateOf(false)}
    var rows by remember{mutableStateOf<List<BizNaverCampaign>?>(null)}
    var notice by remember{mutableStateOf("")}
    var shown by remember{mutableIntStateOf(20)}
    Section("네이버 검색광고 연결")
    Secondary(if(expanded)"광고 API 닫기" else "실제 광고계정 캠페인 조회",enabled&&!busy){
        expanded=!expanded
        if(!expanded){customer="";license="";secret="";rows=null;notice="";onRead(null)}
    }
    if(!expanded)return
    Hint("광고주 본인 계정의 Customer ID, API License 및 Secret Key를 사용합니다. 이 화면은 네이버 공식 API로 읽기 조회만 수행합니다. 광고비·캠페인 설정을 변경하지 않으며 인증값은 저장하거나 AI에 전달하지 않습니다.")
    Input("광고계정 Customer ID",customer,{if(!busy){customer=it.take(20);rows=null;notice=""}},placeholder="광고계정 번호")
    OutlinedTextField(license,{if(!busy){license=it.take(512);rows=null;notice=""}},label={Text("API License")},singleLine=true,
        modifier=Modifier.fillMaxWidth(),enabled=enabled&&!busy,visualTransformation=PasswordVisualTransformation())
    OutlinedTextField(secret,{if(!busy){secret=it.take(512);rows=null;notice=""}},label={Text("Secret Key")},singleLine=true,
        modifier=Modifier.fillMaxWidth(),enabled=enabled&&!busy,visualTransformation=PasswordVisualTransformation())
    Primary(if(busy)"조회 중…" else "네이버에서 캠페인 읽기",enabled&&!busy&&customer.isNotBlank()&&license.isNotBlank()&&secret.isNotBlank()){confirm=true}
    if(confirm)Confirm("네이버 API 읽기 조회","입력한 인증값을 네이버 공식 검색광고 API에만 사용해 캠페인 목록을 조회할까요? 등록·변경·집행은 하지 않습니다.",{confirm=false}){
        val c=customer;val l=license;val s=secret
        busy=true;notice="";rows=null;shown=20;license="";secret="";onRead(null)
        scope.launch{
            try{val result=BizNaverSearchAds.list(c,l,s);rows=result;onRead(result.size);notice="네이버 API 응답을 받았습니다. 조회 결과만 표시합니다."}
            catch(e:kotlinx.coroutines.CancellationException){throw e}
            catch(e:Exception){notice=e.message?.takeIf{it.startsWith("네이버 검색광고 조회 실패 (HTTP ")||it=="광고 계정 번호를 확인해 주세요."||it=="API 인증값을 확인해 주세요."}?: "광고계정 조회 오류. 연결 및 인증값을 확인해 주세요."}
            finally{busy=false}
        }
    }
    if(notice.isNotBlank())Hint(notice)
    rows?.let{list->
        Label("API 조회 결과 "+list.size+"개",15f,700)
        list.take(shown).forEach{row->CardBlock{Label(row.name.ifBlank{row.id},15f,650);Hint(row.id+" · "+row.type+" · "+row.status)}}
        if(shown<list.size)Secondary("더 보기",enabled&&!busy){shown+=20}
        Secondary("조회결과 지우기",enabled&&!busy){rows=null;notice="";onRead(null)}
    }
}
