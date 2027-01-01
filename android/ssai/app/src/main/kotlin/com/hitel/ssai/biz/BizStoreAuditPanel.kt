package com.hitel.ssai.biz
import androidx.compose.runtime.*
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.ui.Modifier
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.text.input.PasswordVisualTransformation
import com.hitel.ssai.*
import kotlinx.coroutines.launch

@Composable internal fun BizStoreAuditPanel(task:BizTask,record:BizRecord,ctx:BizContext,d:BizStoreData,busy:Boolean,update:(BizStoreData)->Unit,save:()->Unit){
    if(!BizStoreAudit.enabled(task))return
    val scope=rememberCoroutineScope()
    val uri=LocalUriHandler.current
    var query by remember(record.id){mutableStateOf("")}
    var id by remember{mutableStateOf("")}
    var secret by remember{mutableStateOf("")}
    var loading by remember{mutableStateOf(false)}
    var results by remember{mutableStateOf<List<BizPublicStore>?>(null)}
    var selected by remember{mutableStateOf<BizPublicStore?>(null)}
    var confirm by remember{mutableStateOf("")}
    var notice by remember{mutableStateOf("")}
    var at by remember{mutableLongStateOf(0L)}
    val enabled=!busy&&!loading
    Section("네이버 공개 업체 정보 조회·대조")
    Hint("NAVER API HUB 공식 지역 검색 API를 사용합니다. 검색 인증값·응답 원문은 저장하거나 AI에 전송하지 않습니다. 검색결과의 업체가 본인 사업장인지 직접 확인하십시오.")
    Input("확인한 업체명",d.expected.name,{if(enabled)update(d.copy(expected=d.expected.copy(name=it.take(150)),match=null))})
    Input("확인한 도로명주소",d.expected.roadAddress,{if(enabled)update(d.copy(expected=d.expected.copy(roadAddress=it.take(250)),match=null))})
    Input("확인한 카테고리(선택)",d.expected.category,{if(enabled)update(d.copy(expected=d.expected.copy(category=it.take(150)),match=null))})
    Input("지역 검색어(상호와 지역)",query,{if(enabled){query=it.take(150);results=null;selected=null}})
    OutlinedTextField(id,{if(enabled)id=it.take(512)},label={Text("NAVER API HUB Client ID")},singleLine=true,modifier=Modifier.fillMaxWidth(),enabled=enabled,visualTransformation=PasswordVisualTransformation())
    OutlinedTextField(secret,{if(enabled)secret=it.take(512)},label={Text("Client Secret")},singleLine=true,modifier=Modifier.fillMaxWidth(),enabled=enabled,visualTransformation=PasswordVisualTransformation())
    Primary(if(loading)"조회 중…" else "공개 업체 조회",enabled&&query.isNotBlank()&&id.isNotBlank()&&secret.isNotBlank()){confirm="search"}
    if(confirm=="search")Confirm("공식 API 조회","검색어와 인증값을 네이버 클라우드 지역 검색 API로 전송합니다. 요금·호출한도는 계정 설정에 따릅니다.",{confirm=""}){
        val q=query;val i=id;val k=secret;id="";secret="";loading=true;results=null;selected=null
        scope.launch{
            try{results=BizStoreAudit.search(q,i,k);at=System.currentTimeMillis();notice="공개 검색결과를 받았습니다. 정확한 업체를 선택하십시오."}
            catch(e:kotlinx.coroutines.CancellationException){throw e}
            catch(e:Exception){notice=e.message?.takeIf{it.startsWith("지역 API 조회 실패 (HTTP ")}?:"조회 실패. 계정 권한·인증·네트워크를 확인하십시오."}
            finally{loading=false}
        }
    }
    results?.forEachIndexed{index,item->CardBlock{
        Label(item.name,15f,700);Hint(item.roadAddress);Hint(item.category)
        Secondary("결과 "+(index+1)+"번을 대조",enabled&&ctx.profile?.id==record.businessRef&&record.businessRef!=null){selected=item;confirm="compare"}
    }}
    if(confirm=="compare"&&selected!=null)Confirm("업체 일치 확인","검색결과가 현재 사업장과 같은 업체라고 직접 확인하셨습니까? 상호·주소·분류의 문자 차이를 계산하고 결과 건만 기기에 저장합니다.",{confirm="";selected=null}){
        runCatching{BizStoreAudit.compare(d.expected,selected!!,record.businessRef.orEmpty(),at)}.onSuccess{update(d.copy(match=it));save();notice="업체 정보 대조 기록을 저장했습니다."}.onFailure{notice=it.message?:"업체 확인 필요"}
        selected=null;confirm=""
    }
    val summary=runCatching{BizStoreAudit.summary(record,ctx,d)}.getOrNull()
    if(summary!=null){
        d.match?.states?.forEach{(key,state)->Hint(key+" · "+state)}
        if("store_change_prepare" in task.allowed_tools&&d.match?.states?.values?.any{it=="different"}==true){
            Label("변경 검토할 항목",15f,650)
            d.match?.states?.filterValues{it=="different"}?.keys?.forEach{k->Hint(k+" → "+when(k){"name"->d.expected.name;"road_address"->d.expected.roadAddress;else->d.expected.category})}
            Secondary("공식 스마트플레이스 수정 안내",enabled){confirm="portal"}
            if(confirm=="portal")Confirm("공식 안내 열기","업체 주인 권한과 수정 항목을 사이트에서 직접 확인하십시오. 정보 수정 요청은 자동 전송하지 않습니다.",{confirm=""}){
                runCatching{uri.openUri(BizStoreAudit.guide)}.onFailure{notice="안내를 열지 못했습니다."}
            }
        }
    }
    if(notice.isNotBlank())Hint(notice)
}
