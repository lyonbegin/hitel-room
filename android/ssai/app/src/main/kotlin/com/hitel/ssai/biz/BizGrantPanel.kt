package com.hitel.ssai.biz

import androidx.compose.runtime.*
import androidx.compose.ui.platform.LocalUriHandler
import com.hitel.ssai.*

@Composable internal fun BizGrantPanel(profile:BizBusiness,onSave:(BizBusinessOps)->Boolean){
    val ops=profile.ops?:BizBusinessOps();val uri=LocalUriHandler.current
    var edit by remember(profile.id){mutableStateOf<BizGrantProject?>(null)}
    var remove by remember(profile.id){mutableStateOf<BizGrantProject?>(null)}
    var confirm by remember(profile.id){mutableStateOf(false)}
    var notice by remember(profile.id){mutableStateOf("")}
    var doc by remember(profile.id,edit?.id){mutableStateOf("")}
    Section("지원사업 공고·신청 준비")
    Hint("공식 공고를 조회하고 사업장에 해당하는 조건과 서류를 직접 대조합니다. 접수·선정 여부는 기관에서 확인합니다.")
    BizGrant.portals.forEach{(name,url)->Secondary(name+" 공고 열기"){runCatching{uri.openUri(url)}.onFailure{notice="사이트를 열 수 없습니다."}}}
    BizGrantDiscoveryPanel(profile){draft->edit=ops.grantProjects.orEmpty().firstOrNull{it.id==draft.id}?:draft}
    Primary("관심 지원사업 추가"){edit=BizGrantProject()}
    ops.grantProjects.orEmpty().forEach{p->
        CardBlock{
            Label(p.title,16f,700)
            Hint(p.provider+" / "+p.closingDate+" "+p.closingTime+" 신청 마감")
            Hint("조건 "+BizGrant.checklist.count{p.checks[it]=="공고와 대조 완료"}+"/"+BizGrant.checklist.size+" · 서류 "+p.prepared.size+"/"+p.documents.size)
            Hint(if(BizGrant.ready(p))"내부 대조 완료 · 공식 신청 검토 가능" else "공고 대조 또는 서류 준비 필요")
            Secondary("공식 공고 열기"){if(BizGrant.safeUrl(p.provider,p.noticeUrl))runCatching{uri.openUri(p.noticeUrl)}.onFailure{notice="공고를 열 수 없습니다."}}
            Secondary("신청 준비 수정"){edit=p}
            Secondary("관심사업 삭제"){remove=p}
        }
    }
    edit?.let{p->
        Section("공고 등록 및 신청 준비")
        Input("공고명",p.title,{edit=p.copy(title=it.take(120))})
        BizGrant.portals.keys.forEach{v->Pill(v,p.provider==v){edit=p.copy(provider=v,noticeUrl="")}}
        Input("공식 공고 URL",p.noticeUrl,{edit=p.copy(noticeUrl=it.take(600))})
        Input("신청마감일",p.closingDate,{edit=p.copy(closingDate=it.take(10))},placeholder="YYYY-MM-DD")
        Input("마감 시각 (선택)",p.closingTime,{edit=p.copy(closingTime=it.take(5))},placeholder="HH:mm")
        Input("보완마감일 (선택)",p.supplementDate,{edit=p.copy(supplementDate=it.take(10))})
        Input("정산마감일 (선택)",p.settlementDate,{edit=p.copy(settlementDate=it.take(10))})
        BizGrant.checklist.forEach{c->
            Label(c,14f,600)
            BizGrant.values.forEach{v->Pill(v,(p.checks[c]?:"미확인")==v){edit=p.copy(checks=p.checks+(c to v))}}
        }
        Hint("공고에 명시된 필요서류를 입력합니다. 서류 내용·민감정보가 아니라 명칭만 기록하십시오.")
        Input("필요서류 명칭",doc,{doc=it.take(120)})
        Secondary("서류 추가",doc.isNotBlank()&&doc.trim() !in p.documents&&p.documents.size<30){edit=p.copy(documents=p.documents+doc.trim());doc=""}
        p.documents.forEach{d->
            Pill((if(d in p.prepared)"준비 완료: " else "미준비: ")+d,d in p.prepared){edit=p.copy(prepared=if(d in p.prepared)p.prepared-d else p.prepared+d)}
            Secondary("삭제: "+d){edit=p.copy(documents=p.documents-d,prepared=p.prepared-d)}
        }
        Primary("공고 및 캘린더 저장"){confirm=true}
        Secondary("편집 취소"){edit=null;confirm=false}
        if(confirm)Confirm("공고·일정 대조","공고의 날짜와 신청 조건을 직접 확인하셨습니까? 입력한 날짜가 사업장 캘린더에 반영되며 실제 접수는 수행하지 않습니다.",{confirm=false}){
            confirm=false
            runCatching{check(onSave(BizGrant.save(ops,p,true)))}.onSuccess{edit=null;notice="관심사업과 일정을 저장했습니다."}.onFailure{notice=it.message?:"저장 실패"}
        }
    }
    remove?.let{p->Confirm("관심사업 삭제","해당 관심사업의 전용 일정도 함께 제거합니다. 실제 기관 신청은 취소하지 않습니다.",{remove=null}){if(onSave(BizGrant.remove(ops,p)))remove=null}}
    if(notice.isNotBlank())Hint(notice)
}
