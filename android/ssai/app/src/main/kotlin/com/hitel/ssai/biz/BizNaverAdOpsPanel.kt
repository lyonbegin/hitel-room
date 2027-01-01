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
import java.util.UUID

@Composable internal fun BizNaverAdOpsPanel(caseId:String,business:BizBusiness?,database:BizDatabase,enabled:Boolean){
    val scope=rememberCoroutineScope()
    val businessName=business?.name
    var expanded by remember(caseId){mutableStateOf(false)}
    var account by remember(caseId){mutableStateOf("")}
    var license by remember(caseId){mutableStateOf("")}
    var secret by remember(caseId){mutableStateOf("")}
    var groups by remember(caseId){mutableStateOf<List<BizNaverGroup>>(emptyList())}
    var selected by remember(caseId){mutableStateOf<BizNaverGroup?>(null)}
    var groupName by remember(caseId){mutableStateOf("")}
    var headline by remember(caseId){mutableStateOf("")}
    var description by remember(caseId){mutableStateOf("")}
    var pcUrl by remember(caseId){mutableStateOf("")}
    var mobileUrl by remember(caseId){mutableStateOf("")}
    var keyword by remember(caseId){mutableStateOf("")}
    var busy by remember(caseId){mutableStateOf(false)}
    var message by remember(caseId){mutableStateOf("")}
    var journal by remember(caseId){mutableStateOf(runCatching{database.externalActions(caseId)}.getOrNull())}
    var loadConfirm by remember{mutableStateOf(false)}
    var createConfirm by remember{mutableStateOf<BizExternalAction?>(null)}
    var verifyConfirm by remember{mutableStateOf<BizExternalAction?>(null)}
    var showLimit by remember{mutableIntStateOf(20)}
    val blocked=journal==null||journal.orEmpty().any{it.status in listOf("pending","uncertain")}
    val credentials=account.matches(Regex("[0-9]{1,20}"))&&license.isNotBlank()&&secret.isNotBlank()
    val available=enabled&&!busy
    fun refresh(){journal=runCatching{database.externalActions(caseId)}.getOrNull()}
    Section("네이버 실제 광고그룹 등록")
    Secondary(if(expanded)"등록 화면 닫기" else "광고그룹 만들기 (빈 그룹·OFF)",available){
        expanded=!expanded
        if(!expanded){account="";license="";secret="";groups=emptyList();selected=null;groupName="";keyword="";headline="";description="";pcUrl="";mobileUrl="";message=""}
    }
    if(!expanded)return
    Hint("기존 파워링크 광고그룹의 채널과 캠페인을 선택해 빈 그룹을 등록하고 OFF로 변경한 뒤 다시 조회합니다. OFF 파워링크 그룹에 키워드 1개씩 등록할 수 있습니다. OFF 그룹에 단일형 소재(TEXT_45)도 등록할 수 있습니다. 활성화, 입찰·예산 변경은 하지 않습니다.")
    if(businessName.isNullOrBlank())Hint("업무에 사업장을 먼저 연결하세요.") else Hint("연결 사업장: "+businessName)
    Input("네이버 광고 계정번호",account,{if(available){account=it.take(20);selected=null;groups=emptyList();message=""}},placeholder="Customer ID")
    OutlinedTextField(license,{if(available)license=it.take(512)},singleLine=true,label={Text("API License")},enabled=available,modifier=Modifier.fillMaxWidth(),visualTransformation=PasswordVisualTransformation())
    OutlinedTextField(secret,{if(available)secret=it.take(512)},singleLine=true,label={Text("Secret Key")},enabled=available,modifier=Modifier.fillMaxWidth(),visualTransformation=PasswordVisualTransformation())
    Hint("인증값은 요청 후 화면에서 비우며 서버 AI·업무 저장소로 보내지 않습니다. 다음 요청 시 다시 입력해야 합니다.")
    Primary(if(busy)"처리 중…" else "기존 광고그룹 조회",available&&credentials){loadConfirm=true}
    if(loadConfirm)Confirm("광고그룹 조회","입력한 계정의 네이버 광고그룹과 캠페인 유형만 조회합니다.",{loadConfirm=false}){
        val c=account;val l=license;val s=secret;busy=true;groups=emptyList();selected=null;license="";secret="";message=""
        scope.launch{
            try{
                val campaigns=BizNaverSearchAds.list(c,l,s).filter{it.type=="WEB_SITE"}.map{it.id}.toSet()
                groups=BizNaverAdOps.list(c,l,s).filter{it.campaign in campaigns&&BizNaverAdOps.validId(it.pc)&&BizNaverAdOps.validId(it.mobile)}
                showLimit=20;message="파워링크 광고그룹 "+groups.size+"개 조회"
            }catch(e:CancellationException){throw e}catch(e:Exception){message="조회 실패. 인증값 및 계정을 확인하세요."}finally{busy=false}
        }
    }
    groups.take(showLimit).forEach{g->CardBlock{
        Label(g.name,15f,650);Hint("캠페인 "+g.campaign+" / 그룹 "+g.id+" / "+g.status)
        Pill(if(selected==g)"선택됨" else "이 광고그룹 선택",selected==g){if(available)selected=g}
    }}
    if(groups.size>showLimit)Secondary("그룹 더 보기",available){showLimit+=20}
    selected?.let{g->
        Hint("선택 캠페인 "+g.campaign+" · PC "+g.pc+" · 모바일 "+g.mobile)
        Input("새 광고그룹 이름",groupName,{if(available)groupName=it.take(30)},placeholder="신규 그룹명(30자 이내)")
        Primary("빈 광고그룹 실제 등록 요청",available&&credentials&&!blocked&&!businessName.isNullOrBlank()&&BizNaverAdOps.validName(groupName)){
            createConfirm=BizExternalAction(UUID.randomUUID().toString(),caseId,business!!.id,account,g.campaign,g.id,g.pc,g.mobile,groupName)
        }
        if(g.locked==true){
            Input("새 키워드",keyword,{if(available)keyword=it.take(50)},placeholder="등록할 키워드")
            Primary("OFF 그룹에 키워드 실제 등록",available&&credentials&&!blocked&&!businessName.isNullOrBlank()&&BizNaverKeywordOps.validKeyword(keyword)){
                createConfirm=BizExternalAction(UUID.randomUUID().toString(),caseId,business!!.id,account,g.campaign,g.id,g.pc,g.mobile,keyword,kind="keyword")
            }
            Input("소재 제목",headline,{if(available)headline=it.take(15)},placeholder="1~15자")
            Input("소재 설명",description,{if(available)description=it.take(45)},placeholder="20~45자")
            Input("PC 연결 주소",pcUrl,{if(available)pcUrl=it.take(1024)},placeholder="https://")
            Input("모바일 연결 주소",mobileUrl,{if(available)mobileUrl=it.take(1024)},placeholder="https://")
            Primary("OFF 그룹에 광고 소재 실제 등록",available&&credentials&&!blocked&&!businessName.isNullOrBlank()&&BizNaverCreativeOps.valid(headline,description,pcUrl,mobileUrl)){
                createConfirm=BizExternalAction(UUID.randomUUID().toString(),caseId,business!!.id,account,g.campaign,g.id,g.pc,g.mobile,headline,kind="creative",creativeDescription=description,creativePcUrl=pcUrl,creativeMobileUrl=mobileUrl)
            }
        }
    }
    if(blocked)Hint("미확인 실행 기록이 있거나 기록을 열 수 없어 신규 등록을 차단했습니다. 등록 또는 집행 화면의 조회 대사를 먼저 수행하세요.")
    createConfirm?.let{a->
        Confirm(when(a.kind){"creative"->"네이버 광고 소재 실제 등록";"keyword"->"네이버 키워드 실제 등록";else->"네이버 광고그룹 실제 등록"},"사업장: "+businessName+"\n광고계정: "+a.account+"\n캠페인: "+a.campaign+(if(a.kind=="creative")"\nOFF 그룹: "+a.template+"\n소재: "+a.name+"\n설명: "+a.creativeDescription+"\nPC: "+a.creativePcUrl+"\n모바일: "+a.creativeMobileUrl+"\n등록 후 OFF 확인, 광고 노출·예산 변경 없음. 다른 관리자가 동시에 그룹을 활성화하지 않도록 확인하세요." else if(a.kind=="keyword")"\nOFF 그룹: "+a.template+"\n키워드: "+a.name+"\n실제 키워드 등록 후 OFF로 설정하고 재조회합니다. 활성화나 예산 변경은 없습니다." else "\n새 그룹: "+a.name+"\nPC/모바일 채널: "+a.pc+" / "+a.mobile+"\n실제 빈 광고그룹 등록 후 OFF로 변경합니다. 광고 활성화·소재·키워드·예산 변경은 없습니다."),{createConfirm=null}){
            val l=license;val s=secret
            if(account!=a.account||!credentials||!available||blocked||business?.id!=a.businessRef){message="실행 조건 변경. 요청을 다시 확인하세요."}
            else if(runCatching{database.beginExternalAction(a)}.isFailure){message="실행 기록 저장 실패 또는 미확인 실행 존재. 등록 요청은 보내지 않았습니다.";refresh()}
            else{
                refresh();busy=true;license="";secret="";message="등록 요청 중"
                scope.launch{
                    try{
                        val outcome=when(a.kind){"creative"->BizNaverCreativeOps.create(a,l,s);"keyword"->BizNaverKeywordOps.create(a,l,s);else->BizNaverAdOps.create(a,l,s)}
                        if(runCatching{database.finishExternalAction(a,outcome)}.isSuccess){message=outcome.note}
                        else message="실행 결과 기록 저장 실패. 재등록하지 말고 조회 대사를 수행하세요."
                    }catch(e:CancellationException){throw e}catch(e:Exception){message="실행 결과 미확인. 재등록하지 마세요."}finally{refresh();busy=false}
                }
            }
        }
    }
    Section("이 업무의 외부 실행 기록")
    journal.orEmpty().filter{it.kind !in listOf("delivery_on","delivery_off","delivery_budget")}.forEach{a->CardBlock{
        Label((when(a.kind){"creative"->"소재: ";"keyword"->"키워드: ";else->"그룹: "})+a.name+" · "+when(a.status){
            "pending"->"요청 결과 미확인";"uncertain"->"대사 필요";"verified_locked"->"OFF 확인";"matched_locked"->"일치 OFF 항목 확인";"not_sent"->"등록 미전송";else->a.status},15f,650)
        Hint("계정 "+a.account+" / 캠페인 "+a.campaign)
        if(a.remoteId.isNotBlank())Hint("외부 ID: "+a.remoteId)
        if(a.note.isNotBlank())Hint(a.note)
        if(a.status in listOf("pending","uncertain"))Secondary("네이버 조회로 결과 대사",available&&credentials&&account==a.account){verifyConfirm=a}
    }}
    verifyConfirm?.let{a->
        Confirm("외부 결과 조회 대사","계정 "+a.account+"의 "+(when(a.kind){"creative"->"소재 ";"keyword"->"키워드 ";else->"그룹 "})+a.name+"을 조회합니다. 새로 등록하거나 수정하지 않습니다.",{verifyConfirm=null}){
            val l=license;val s=secret
            if(account!=a.account||!credentials||!available)message="동일 계정의 인증값을 입력하세요."
            else{busy=true;license="";secret="";message=""
                scope.launch{
                    try{val outcome=when(a.kind){"creative"->BizNaverCreativeOps.verify(a,l,s);"keyword"->BizNaverKeywordOps.verify(a,l,s);else->BizNaverAdOps.verify(a,l,s)}
                        if(runCatching{database.finishExternalAction(a,outcome)}.isSuccess)message=outcome.note else message="대사 결과 저장 실패"
                    }catch(e:CancellationException){throw e}catch(e:Exception){message="조회 대사 실패"}finally{refresh();busy=false}
                }
            }
        }
    }
    if(message.isNotBlank())Hint(message)
}
