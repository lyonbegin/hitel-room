package com.hitel.ssai.biz

import androidx.compose.runtime.*
import com.hitel.ssai.*
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.launch
import java.util.UUID

@Composable internal fun BizNaverDeliveryPanel(caseId:String,business:BizBusiness?,db:BizDatabase,enabled:Boolean){
    val scope=rememberCoroutineScope()
    var expanded by remember(caseId){mutableStateOf(false)}
    var customer by remember(caseId){mutableStateOf("")}
    var license by remember(caseId){mutableStateOf("")}
    var secret by remember(caseId){mutableStateOf("")}
    var campaign by remember(caseId){mutableStateOf("")}
    var group by remember(caseId){mutableStateOf("")}
    var cap by remember(caseId){mutableStateOf("")}
    var preview by remember(caseId){mutableStateOf<DeliveryPreview?>(null)}
    var budgetPreview by remember(caseId){mutableStateOf<CampaignBudgetPreview?>(null)}
    var budgetAmount by remember(caseId){mutableStateOf("")}
    var busy by remember{mutableStateOf(false)}
    var notice by remember{mutableStateOf("")}
    var journal by remember(caseId){mutableStateOf(runCatching{db.externalActions(caseId)}.getOrNull())}
    var confirm by remember{mutableStateOf<BizExternalAction?>(null)}
    var reconcile by remember{mutableStateOf<BizExternalAction?>(null)}
    val available=enabled&&!busy
    val ready=available&&customer.matches(Regex("[0-9]{1,20}"))&&license.isNotBlank()&&secret.isNotBlank()
    val ids=BizNaverAdOps.validId(campaign)&&BizNaverAdOps.validId(group)
    val blocked=journal==null||journal.orEmpty().any{it.status in listOf("pending","uncertain")}
    fun refresh(){journal=runCatching{db.externalActions(caseId)}.getOrNull()}
    fun clear(){preview=null;budgetPreview=null;notice=""}
    Section("네이버 광고 집행 승인·중지")
    Secondary(if(expanded)"집행 화면 닫기" else "예산 확인 후 광고 ON/OFF",available){
        expanded=!expanded;if(!expanded){license="";secret="";clear()}
    }
    if(!expanded)return
    Hint("캠페인과 그룹의 하루 예산이 각각 설정된 파워링크만 지원합니다. 키워드 1개와 단일형 소재 1개인 그룹만 ON 할 수 있습니다. 캠페인 예산은 OFF 상태에서 아래 기능으로 설정할 수 있습니다. 그룹 예산은 네이버 관리자에서 먼저 설정하세요. 하루 예산은 과금 절대 상한이 아니며 ON 후 광고비가 발생할 수 있습니다.")
    Input("광고 계정번호",customer,{if(available){customer=it.take(20);clear()}})
    Input("API License",license,{if(available)license=it.take(512)},secret=true)
    Input("Secret Key",secret,{if(available)secret=it.take(512)},secret=true)
    Input("캠페인 ID",campaign,{if(available){campaign=it.take(100);clear()}})
    Input("광고그룹 ID",group,{if(available){group=it.take(100);clear()}})
    journal.orEmpty().filter{it.kind==null&&it.account==customer&&it.remoteId.isNotBlank()&&it.status in listOf("verified_locked","matched_locked")}.take(10).forEach{a->
        Secondary("등록 기록에서 "+a.name+" 선택",available){campaign=a.campaign;group=a.remoteId;clear()}
    }
    Secondary("캠페인 하루 예산 조회",ready&&BizNaverAdOps.validId(campaign)){
        val c=customer;val l=license;val s=secret;val cam=campaign
        busy=true;license="";secret="";clear()
        scope.launch{
            try{budgetPreview=BizNaverDelivery.budgetPreview(c,l,s,cam);notice="캠페인 예산 조회 확인"}
            catch(e:CancellationException){throw e}catch(e:Exception){notice="캠페인 조회 실패"}finally{busy=false}
        }
    }
    budgetPreview?.let{p->CardBlock{
        Label(p.name+" · 캠페인 하루 예산",15f,650)
        Hint("현재 "+(p.budget?.toString()?:"제한 미설정/미확인")+"원 · "+(if(p.locked==true)"OFF" else "ON/미확인"))
        Input("변경 금액 (50~100,000원, 10원 단위)",budgetAmount,{if(available)budgetAmount=it.filter(Char::isDigit).take(6)})
        Hint("OFF 캠페인 전체에 적용합니다. 공유예산 또는 ON 캠페인은 변경하지 않습니다.")
        Primary("하루 예산 실제 변경",ready&&!blocked&&business!=null&&p.eligible(budgetAmount.toLongOrNull()?:0)){
            confirm=BizExternalAction(UUID.randomUUID().toString(),caseId,business!!.id,customer,campaign,"","","",p.name,kind="delivery_budget",campaignBudgetPreview=p,deliveryCap=budgetAmount.toLong())
        }
    }}
    Primary("실제 예산·키워드·소재 조회",ready&&ids){
        val c=customer;val l=license;val s=secret;val cam=campaign;val g=group
        busy=true;license="";secret="";clear()
        scope.launch{
            try{preview=BizNaverDelivery.preview(c,l,s,cam,g);notice="조회 확인. 실행 전 인증값을 다시 입력하세요."}
            catch(e:CancellationException){throw e}catch(e:Exception){notice="조회 실패 또는 키워드·소재가 정확히 하나가 아닙니다. OFF 요청은 별도로 가능합니다."}finally{busy=false}
        }
    }
    preview?.let{p->CardBlock{
        Label(p.campaignName+" / "+p.groupName,15f,650)
        Hint("캠페인: "+p.campaign+" / 그룹: "+p.group)
        Hint("캠페인 하루 예산: "+(p.campaignBudget?.toString()?:"미확인")+"원 · 그룹 하루 예산: "+(p.groupBudget?.toString()?:"미확인")+"원")
        Hint("캠페인 "+(if(p.campaignLocked==false)"ON" else "OFF/미확인")+" · 그룹 "+(if(p.groupLocked==true)"OFF" else "ON/미확인"))
        Hint("키워드: "+p.keyword+" / "+p.keywordId+" / 기본 입찰가 "+(p.bid?.toString()?:"미확인")+"원")
        Hint("소재: "+p.headline+" / "+p.description+" / "+p.adId)
        Hint("PC: "+p.pc+" / 모바일: "+p.mobile)
        Input("승인할 하루 예산 설정값 상한 (50~100,000원)",cap,{if(available)cap=it.filter(Char::isDigit).take(6)})
        Hint("SSAI 1차 제한: 100,000원. 계정 전체 비용·실제 과금 상한을 보장하지 않습니다. 활성화 후 자동 종료되지 않습니다.")
        Primary("유료 광고 활성화 요청",ready&&ids&&!blocked&&business!=null&&p.eligible(cap.toLongOrNull()?:0)){
            confirm=BizExternalAction(UUID.randomUUID().toString(),caseId,business!!.id,customer,campaign,group,"","",p.groupName,kind="delivery_on",deliveryPreview=p,deliveryCap=cap.toLong())
        }
    }}
    if(blocked)Hint("미확인 외부 실행 기록이 있어 신규 ON은 차단됩니다. 안전을 위한 OFF는 별도로 요청할 수 있습니다.")
    Secondary("선택 광고그룹 즉시 OFF 요청",ready&&ids&&business!=null){
        confirm=BizExternalAction(UUID.randomUUID().toString(),caseId,business!!.id,customer,campaign,group,"","",group,kind="delivery_off")
    }
    confirm?.let{a->
        val p=a.deliveryPreview
        val summary=if(a.kind=="delivery_budget")"계정 "+a.account+" 캠페인 "+a.campaign+"의 하루 예산을 "+a.deliveryCap+"원으로 변경합니다. 캠페인 OFF 상태에서만 진행하며 그룹 전체에 적용합니다. 활성화는 수행하지 않습니다." else if(a.kind=="delivery_on"&&p!=null)
            "사업장: "+business?.name+"\n계정: "+a.account+"\n캠페인/그룹: "+a.campaign+" / "+a.template+"\n키워드: "+p.keyword+"\n소재: "+p.headline+"\n설정된 캠페인/그룹 하루 예산: "+p.campaignBudget+"원 / "+p.groupBudget+"원\n승인 설정값 상한: "+a.deliveryCap+"원\n실제 유료 광고 ON 요청입니다. 예산 초과 과금 가능성이 있고 자동 종료되지 않습니다. 다른 관리자가 동시에 변경하지 않도록 확인해 주세요."
            else "계정 "+a.account+"의 그룹 "+a.template+"을 OFF로 변경합니다. 실제 노출 중지는 지연될 수 있습니다."
        Confirm(when(a.kind){"delivery_budget"->"캠페인 하루 예산 변경 승인";"delivery_on"->"유료 광고 집행 최종 승인";else->"광고그룹 OFF 최종 확인"},summary,{confirm=null}){
            val l=license;val s=secret
            if(!ready||customer!=a.account||campaign!=a.campaign||(a.kind!="delivery_budget"&&group!=a.template)||business?.id!=a.businessRef||(a.kind=="delivery_on"&&(blocked||preview!=p))||(a.kind=="delivery_budget"&&(blocked||budgetPreview!=a.campaignBudgetPreview)))notice="실행 조건 변경. 다시 확인하세요."
            else if(runCatching{db.beginExternalAction(a)}.isFailure)notice="실행 기록 저장 실패. 네이버 관리자에서 직접 확인하세요."
            else{
                busy=true;license="";secret="";preview=null;budgetPreview=null;refresh()
                scope.launch{
                    try{val outcome=BizNaverDelivery.execute(a,l,s);db.finishExternalAction(a,outcome);notice=outcome.note}
                    catch(e:CancellationException){throw e}catch(e:Exception){notice="실행 결과 미확인. 네이버 관리자에서 즉시 확인하세요."}finally{busy=false;refresh()}
                }
            }
        }
    }
    journal.orEmpty().filter{it.kind in listOf("delivery_on","delivery_off","delivery_budget")}.forEach{a->CardBlock{
        Label((when(a.kind){"delivery_budget"->"예산 변경";"delivery_on"->"활성화";else->"중지"})+" · "+a.name,15f,650)
        Hint(a.account+" / "+(if(a.kind=="delivery_budget")a.campaign else a.template)+" / "+a.status)
        if(a.note.isNotBlank())Hint(a.note)
        if(a.status in listOf("pending","uncertain"))Secondary("조회로 결과 대사",ready&&customer==a.account){reconcile=a}
    }}
    reconcile?.let{a->
        Confirm("광고 집행 결과 조회","계정 "+a.account+" 대상 "+(if(a.kind=="delivery_budget")a.campaign else a.template)+"의 현재 상태만 조회합니다.",{reconcile=null}){
            val l=license;val s=secret
            if(!ready||customer!=a.account)notice="계정과 인증값을 확인하세요."
            else{busy=true;license="";secret="";preview=null
                scope.launch{
                    try{val result=BizNaverDelivery.reconcile(a,l,s);db.finishExternalAction(a,result);notice=result.note}
                    catch(e:CancellationException){throw e}catch(e:Exception){notice="대사 실패"}finally{busy=false;refresh()}
                }
            }
        }
    }
    if(notice.isNotBlank())Hint(notice)
}
