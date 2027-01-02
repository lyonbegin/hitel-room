package com.hitel.ssai.biz

import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.hitel.ssai.*

@Composable internal fun BizIndustrySupplementPanel(profile:BizBusiness,onSave:(BizBusinessOps)->Boolean,unsavedOriginalCount:Int){
    val ops=profile.ops?:BizBusinessOps()
    val entries=ops.industrySupplements.orEmpty()
    var expanded by remember(profile.id){mutableStateOf(false)}
    var manual by remember(profile.id){mutableStateOf(false)}
    var name by remember(profile.id){mutableStateOf("")}
    var detail by remember(profile.id){mutableStateOf("")}
    var source by remember(profile.id){mutableStateOf("")}
    var group by remember(profile.id){mutableStateOf("기타·미분류")}
    var query by remember(profile.id){mutableStateOf("")}
    var onlySelected by remember(profile.id){mutableStateOf(false)}
    var page by remember(profile.id){mutableIntStateOf(0)}
    var datasetId by remember(profile.id){mutableStateOf("")}
    var importConfirm by remember(profile.id){mutableStateOf<Pair<String,String>?>(null)}
    var manualConfirm by remember(profile.id){mutableStateOf(false)}
    var delete by remember(profile.id){mutableStateOf<BizSupplementIndustry?>(null)}
    var notice by remember(profile.id){mutableStateOf("")}
    Section("누락 업종 추가")
    Hint("사용자 추가 ${entries.size}개 · 선택 ${BizIndustrySupplement.selected(ops)}개 · 원본 변경/삭제 ${entries.count{!BizIndustrySupplement.current(it,ops)}}개. 원본 플랫폼 899개와 별도입니다.")
    Secondary(if(expanded)"추가 업종 관리 닫기" else "직접 입력·추가 분류표 가져오기"){expanded=!expanded}
    if(!expanded)return
    Hint("원본에서 검색되지 않는 실제 서비스를 직접 등록하거나 자료 관리에서 공통 → 추가 업종 분류표 양식으로 엑셀·CSV를 불러오십시오. 추가 분류는 사업장 내부 업무 추천용이며 공식 업종 검증이 아닙니다.")
    Secondary(if(manual)"직접 입력 닫기" else "직접 입력"){manual=!manual}
    if(manual){
        Input("업종·서비스 명칭",name,{name=it.take(120)})
        Input("실제 제공하는 서비스",detail,{detail=it.take(300)},multi=true)
        Input("확인 출처 또는 메모",source,{source=it.take(200)})
        Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),horizontalArrangement=Arrangement.spacedBy(5.dp)){
            BizIndustryRules.groups.forEach{g->Pill(g,group==g){group=g}}
        }
        Primary("추가 업종 저장",name.isNotBlank()){manualConfirm=true}
        if(manualConfirm)Confirm("직접 입력 업종 저장","실제 영업 내용인지 확인하십시오. 등록 후 선택하면 의무 검토 후보를 보여줍니다.",{manualConfirm=false}){
            runCatching{check(onSave(BizIndustrySupplement.manual(ops,name,group,detail,source,true)))}
                .onSuccess{name="";detail="";source="";notice="추가 업종을 저장했습니다."}
                .onFailure{notice=it.message?:"저장 실패"}
        }
    }
    val tables=ops.datasets.filter(BizIndustrySupplement::eligible)
    if(tables.isEmpty())Hint("현재 업종명 열이 있는 공통 자료표가 없습니다.")
    else{
        Label("추가 업종 자료표",14f,700)
        tables.forEach{d->Pill(d.name,datasetId==d.id){datasetId=d.id}}
        val chosen=tables.firstOrNull{it.id==datasetId}
        if(chosen!=null){
            val result=remember(chosen){runCatching{BizIndustrySupplement.preview(chosen)}}
            val preview=result.getOrNull()
            if(preview==null)Hint(result.exceptionOrNull()?.message?:"자료 열 확인 필요")
            else{
                Hint("가져올 업종 ${preview.size}개 · 아래 처음 8개 미리보기")
                preview.take(8).forEach{Hint(it.name+" · "+it.group)}
                Primary("분류표 전체 가져오기"){importConfirm=chosen.id to BizCollection.hash(chosen)}
            }
        }
    }
    importConfirm?.let{pending->Confirm("추가 분류표 가져오기","사용자가 확인한 분류표를 원본과 별도 저장합니다. 같은 표의 변경된 행은 기존 선택을 해제하며, 다시 선택하실 수 있습니다.",{importConfirm=null}){
        runCatching{check(onSave(BizIndustrySupplement.import(ops,pending.first,pending.second,true)))}
            .onSuccess{notice="추가 분류표를 저장했습니다.";page=0}
            .onFailure{notice=it.message?:"가져오기 실패"}
    }}
    Input("추가 업종 검색",query,{query=it.take(80);page=0})
    Pill("선택한 항목만",onlySelected){onlySelected=!onlySelected;page=0}
    val filtered=entries.filter{(!onlySelected||it.selected)&&(query.isBlank()||listOf(it.name,it.detail,it.group).any{v->v.contains(query,true)})}
    val last=(filtered.size-1).coerceAtLeast(0)/12
    val p=page.coerceAtMost(last)
    Hint("${filtered.size}개 · ${p+1}/${last+1}")
    Row(Modifier.fillMaxWidth(),horizontalArrangement=Arrangement.spacedBy(5.dp)){
        Secondary("이전",p>0){page=p-1}
        Secondary("다음",p<last){page=p+1}
    }
    filtered.drop(p*12).take(12).forEach{e->
        val current=BizIndustrySupplement.current(e,ops)
        CardBlock{
            Label(e.name,15f,700)
            Hint(e.group+" · "+e.sourceLabel+" · "+if(current)"사용자 추가" else "원본 재확인 필요")
            if(e.detail.isNotBlank())Hint(e.detail)
            val allowed=if(e.selected)true else current&&unsavedOriginalCount+BizIndustrySupplement.selected(ops)<20
            Secondary(if(e.selected)"실제 영업 선택 해제" else "실제 영업으로 선택",allowed){
                runCatching{check(onSave(BizIndustrySupplement.select(ops,e.id,!e.selected)))}
                    .onFailure{notice=it.message?:"선택 저장 실패"}
            }
            Secondary("추가 업종 삭제"){delete=e}
        }
    }
    delete?.let{e->Confirm("추가 업종 삭제","이 사업장의 추가 업종 선택을 제거합니다. 원본 자료표는 보존되며 해당 의무 검토 상태를 재확인해야 할 수 있습니다.",{delete=null}){
        runCatching{check(onSave(BizIndustrySupplement.remove(ops,e.id,true)))}
            .onFailure{notice=it.message?:"삭제 실패"}
    }}
    if(notice.isNotBlank())Hint(notice)
}
