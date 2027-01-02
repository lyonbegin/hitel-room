package com.hitel.ssai.biz

import androidx.compose.runtime.*
import androidx.compose.ui.platform.LocalUriHandler
import com.hitel.ssai.*
import java.time.LocalDate
import java.time.ZoneId

@Composable internal fun BizProfileSourcesPanel(profile:BizBusiness,onSave:(BizBusinessOps)->Boolean,openTask:(String)->Unit){
    val ops=profile.ops?:BizBusinessOps()
    val uri=LocalUriHandler.current
    var chosen by remember(profile.id){mutableStateOf("")}
    var open by remember(profile.id,chosen){mutableStateOf(false)}
    var notice by remember(profile.id){mutableStateOf("")}
    Section("기관에서 확인한 사업장 정보")
    Hint("기관의 공식 페이지에서 직접 인증한 뒤 필요한 사업장 정보를 확인하고 파일을 내려받으십시오. 파일의 출처 지정과 값 대조는 사용자가 직접 확인합니다.")
    BizProfileSources.fields.forEach{f->
        val v=BizProfileSources.field(ops.identity,f);val link=ops.identitySources.orEmpty()[f]
        if(v.isNotBlank())Hint(f+": "+v+" · "+when{
            link==null->"직접 입력"
            BizProfileSources.valid(ops,f)->link.provider+" / "+link.confirmedDate+" 사용자 대조"
            else->"연결 자료 변경 또는 삭제 · 재확인 필요"
        })
    }
    Input("기관 검색",chosen,{chosen=it.take(100)},placeholder="홈택스, 건강보험, 정부24")
    var provider by remember(profile.id){mutableStateOf("")}
    BizProviderAuth.guides.filter{it.name.contains(chosen,true)}.forEach{g->Pill(g.name,provider==g.name){provider=g.name;open=false}}
    Hint("직접 확인 기록: "+ops.providerAccess.orEmpty().size+" / "+BizProviderAuth.guides.size+"개 기관")
    if(provider.isBlank())return
    key(provider){
        val guide=BizProviderAuth.guides.single{it.name==provider}
        Hint("확인 위치: "+guide.location)
        Hint("인증: "+guide.auth+" / 등록: "+guide.registration)
        var openSite by remember{mutableStateOf(false)}
        Secondary("선택 기관 공식 사이트 열기"){openSite=true}
        if(openSite)Confirm("공식 사이트 이동","인증은 공식 사이트에서 직접 수행하십시오. 인증서 및 비밀번호는 비즈에 저장하지 않습니다.",{openSite=false}){
            runCatching{uri.openUri(guide.url)}.onFailure{notice="공식 사이트를 열 수 없습니다."}
        }
        BizProviderAccessPanel(profile,provider,onSave)
        var recipeCategory by remember(provider){mutableStateOf("세무")}
        var recipeTemplate by remember(provider){mutableStateOf("")}
        BizProviderRecipePanel(provider,{category,template->recipeCategory=category;recipeTemplate=template;open=true},openTask)
        if(!guide.publicLookup)BizProfilePdfPanel(profile,provider,onSave)
        Secondary(if(open)"기관 자료 가져오기 닫기" else "이 기관의 엑셀·CSV·직접 자료 가져오기"){open=!open}
        if(open)BizBusinessDataPanel(profile,onSave,BizProfileSources.origin(provider),recipeCategory,recipeTemplate)
        if(guide.publicLookup){Hint("공개 소재지 조회 자료는 인허가 검토에 사용합니다. 사업자 신원 자료로 연결하지 않습니다.");return@key}
        val data=ops.datasets.filter{it.origin==BizProfileSources.origin(provider)}
        if(data.isEmpty()){Hint("아직 이 기관으로 지정된 자료가 없습니다.");return@key}
        var selected by remember{mutableStateOf("")}
        var row by remember(selected){mutableIntStateOf(0)}
        var col by remember(selected){mutableStateOf("")}
        val eligibleFields=BizProfileSources.fields.filter{BizProfileSources.allows(provider,it)}
        var field by remember{mutableStateOf(eligibleFields.first())}
        var date by remember{mutableStateOf(LocalDate.now(ZoneId.of("Asia/Seoul")).toString())}
        var confirm by remember{mutableStateOf(false)}
        data.forEach{d->Pill(d.name,selected==d.id){selected=d.id}}
        val d=data.firstOrNull{it.id==selected}
        if(d!=null){
            Hint((row+1).toString()+"/"+d.rows.size+" 행")
            Secondary("이전 행",row>0){row--};Secondary("다음 행",row+1<d.rows.size){row++}
            d.columns.forEach{c->Pill(c,col==c){col=c}}
            eligibleFields.forEach{f->Pill(f,field==f){field=f}}
            val value=BizProfileSources.normalize(field,BizProfileSources.cell(d,row,col))
            if(value.isNotBlank())Hint("연결할 값: "+value+" → "+field)
            Input("기관 자료 대조 날짜",date,{date=it.take(10)},placeholder="YYYY-MM-DD")
            Primary("선택값을 사업장 상세정보에 연결",value.isNotBlank()&&BizCommon.validDate(date)){confirm=true}
            if(confirm)Confirm("사업장 값 대조","이 파일의 사업장·항목·값을 공식 자료와 직접 대조하셨습니까? 기존 상세정보를 선택한 값으로 바꿉니다. 인증 성공을 자동 확인한 것은 아닙니다.",{confirm=false}){
                runCatching{check(onSave(BizProfileSources.link(ops,provider,d.id,row,col,field,date)))}
                    .onSuccess{notice="사업장 값과 자료 출처를 기기에 저장했습니다."}.onFailure{notice=it.message?:"연결 실패"}
            }
        }
    }
    if(notice.isNotBlank())Hint(notice)
}
