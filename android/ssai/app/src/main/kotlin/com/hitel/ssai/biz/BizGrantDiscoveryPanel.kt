package com.hitel.ssai.biz

import androidx.compose.runtime.*
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.platform.LocalUriHandler
import com.hitel.ssai.*
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.time.LocalDate
import java.time.ZoneId

@Composable internal fun BizGrantDiscoveryPanel(profile:BizBusiness,select:(BizGrantProject)->Unit){
    val uri=LocalUriHandler.current;val scope=rememberCoroutineScope()
    var shown by remember(profile.id){mutableStateOf(false)}
    var key by remember(profile.id){mutableStateOf("")}
    var busy by remember(profile.id){mutableStateOf(false)}
    var notices by remember(profile.id){mutableStateOf(emptyList<BizGrantNotice>())}
    var notice by remember(profile.id){mutableStateOf("")}
    var region by remember(profile.id){mutableStateOf("")}
    var audience by remember(profile.id){mutableStateOf("")}
    var query by remember(profile.id){mutableStateOf("")}
    var page by remember(profile.id,query){mutableStateOf(0)}
    Section("기업마당 공개 지원사업 조회")
    Secondary("공식 공고 목록 열기"){runCatching{uri.openUri(BizGrant.portals.getValue("기업마당"))}}
    Secondary(if(shown)"선택형 API 조회 닫기" else "자동 공고 조회 (발급키 필요)"){shown=!shown;if(!shown)key=""}
    if(!shown)return
    Hint("기업마당 공식 발급키가 있을 때만 조회합니다. 사업장 정보는 전송하지 않으며 키는 저장하지 않습니다. 키가 없어도 공식 공고를 직접 확인해 등록할 수 있습니다.")
    Secondary("공식 API 사용신청 안내"){runCatching{uri.openUri(BizGrantDiscovery.guide)}}
    OutlinedTextField(value=key,onValueChange={key=it.take(200)},label={Text("발급받은 서비스키")},visualTransformation=PasswordVisualTransformation(),singleLine=true,enabled=!busy)
    Primary(if(busy)"조회 중" else "공개 공고 조회",!busy&&key.length>=8){
        val sentKey=key;key="";busy=true;notices=emptyList();page=0
        scope.launch{
            try{notices=withContext(Dispatchers.IO){BizGrantDiscovery.fetch(sentKey)};notice="수신한 공개 공고 "+notices.size+"건. 전체 공고가 아닐 수 있습니다."}
            catch(e:kotlinx.coroutines.CancellationException){throw e}
            catch(e:Exception){notice="조회 실패: 발급키, 네트워크 또는 공식 응답 형식을 확인하십시오."}
            finally{busy=false}
        }
    }
    Hint("사업장 등록 지역: "+profile.region+" · 비교 지역과 대상을 직접 선택합니다.")
    BizGrantDiscovery.regions.forEach{r->Pill(r,region==r){region=if(region==r)"" else r}}
    BizGrantDiscovery.audiences.forEach{a->Pill(a,audience==a){audience=if(audience==a)"" else a}}
    Input("공고 검색",query,{query=it.take(100)})
    val day=LocalDate.now(ZoneId.of("Asia/Seoul"))
    val rows=notices.filter{n->query.isBlank()||listOf(n.title,n.category,n.summary,n.target).any{it.contains(query,true)}}.sortedWith(
        compareByDescending<BizGrantNotice>{region.isNotBlank()&&region in it.tags}.thenByDescending{audience.isNotBlank()&&it.target.contains(audience)}.thenBy{it.end?:LocalDate.MAX})
    val last=(rows.size-1).coerceAtLeast(0)/10
    page.coerceIn(0,last).let{p->
        rows.drop(p*10).take(10).forEach{n->
            CardBlock{
                Label(n.title,15f,700);Hint(n.organization+" / "+n.category+" / "+n.target)
                Hint(n.period.ifBlank{"신청기간 원문 확인"})
                Hint(BizGrantDiscovery.hints(n,region,audience,day).joinToString(" · "))
                Hint(n.summary.take(300));Secondary("공고 원문 열기"){runCatching{uri.openUri(n.url)}}
                Secondary("공고 대조 후 등록 준비"){select(BizGrantDiscovery.draft(n))}
            }
        }
        if(last>0){Secondary("이전",p>0){page=p-1};Hint((p+1).toString()+"/"+(last+1));Secondary("다음",p<last){page=p+1}}
    }
    if(notice.isNotBlank())Hint(notice)
}
