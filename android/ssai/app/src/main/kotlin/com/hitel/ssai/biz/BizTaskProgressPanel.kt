package com.hitel.ssai.biz

import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import com.hitel.ssai.*

@Composable private fun ProgressFilters(values:List<String>,selected:String,onChange:(String)->Unit){
    Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),horizontalArrangement=Arrangement.spacedBy(5.dp)){
        values.forEach{v->Pill(v,selected==v){onChange(v)}}
    }
}
@Composable internal fun BizTaskProgressPanel(profile:BizBusiness,catalog:BizCatalog,records:List<BizRecord>,evidence:(String)->List<BizEvidence>,openCase:(String)->Unit,newCase:(BizTask)->Unit){
    val context=LocalContext.current
    val prep=remember{runCatching{BizPrepSources.read(context)}.getOrNull()}
    Section("사업장 업무별 준비 현황")
    if(prep==null){Hint("준비자료 조사 목록을 열 수 없습니다.");return}
    val rows=remember(profile,catalog,records,prep){BizTaskProgress.rows(profile,catalog,records,prep)}
    var domain by remember(profile.id){mutableStateOf("전체")}
    var state by remember(profile.id){mutableStateOf("전체")}
    var routeFilter by remember(profile.id){mutableStateOf("전체")}
    var search by remember(profile.id){mutableStateOf("")}
    var page by remember(profile.id){mutableIntStateOf(0)}
    var selected by remember(profile.id){mutableStateOf("")}
    val filtered=remember(rows,domain,state,search,routeFilter){BizTaskProgress.filter(rows,domain,state,search,routeFilter)}
    Hint("업무 ${rows.size}개 / 준비자료 조사 ${prep.size}개 / 공식 처리 경로 ${rows.count{it.officialRoute!=null}}개")
    Hint("연결된 로컬 도구와 공식 사이트 안내를 구분합니다. 처리 기록은 기관의 검증된 완료가 아닙니다.")
    BizTaskProgress.handlingKinds.forEach{k->Hint(k+" "+rows.count{it.handling==k}+"개")}
    BizTaskProgress.states.drop(1).forEach{s->Pill(s+" "+rows.count{it.state==s}+"개",state==s){state=if(state==s)"전체" else s;page=0;selected=""}}
    Input("업무 ID 또는 이름 검색",search,{search=it.take(80);page=0;selected=""})
    ProgressFilters(listOf("전체")+catalog.tasks.map{it.domain}.distinct(),domain){domain=it;page=0;selected=""}
    ProgressFilters(BizTaskProgress.routeFilters,routeFilter){routeFilter=it;page=0;selected=""}
    val detail=rows.firstOrNull{it.task.id==selected}
    if(detail==null){
        val last=(filtered.size-1).coerceAtLeast(0)/15
        val p=page.coerceAtMost(last)
        Hint("${filtered.size}개 업무 · ${p+1}/${last+1} 페이지")
        Row(Modifier.fillMaxWidth(),horizontalArrangement=Arrangement.spacedBy(6.dp)){
            Secondary("이전",p>0){page=p-1}
            Secondary("다음",p<last){page=p+1}
        }
        filtered.drop(p*15).take(15).forEach{r->
            CardBlock{
                Label(r.task.id+" · "+r.task.name,15f,700)
                Hint(r.task.domain+" · "+r.state+" · 업무 기록 "+r.ownCases.size+"건")
                Hint("준비자료 "+r.preparationItems+"개 · "+(r.officialRoute?.name?:r.handling))
                Secondary("준비 상태 상세"){selected=r.task.id}
            }
        }
    }else{
        val row=detail;val t=row.task
        CardBlock{
            Label(t.id+" · "+t.name,18f,700)
            Hint("내부 도구 경로 "+row.localToolRoutes+"/"+row.registeredTools+"개 · 실제 API 동작 수가 아닙니다.")
            Hint("업무 처리 유형: "+row.handling)
            Hint(BizTaskProgress.handlingDetail(row))
            if(row.officialRoute!=null)Hint("공식 경로: "+row.officialRoute.name)
            if(row.officialRoute!=null)Hint(row.officialRoute.instruction)
            Label("업무 범위·종결 조건",14f,700)
            Hint(t.guard);Hint(t.closure_evidence)
            val items=prep.filter{it.taskId==t.id}
            if(row.ownCases.isEmpty())Hint("아직 이 사업장에서 시작한 업무가 없습니다. 준비자료 후보 "+items.size+"건")
            row.ownCases.take(15).forEach{r->
                val evid=remember(r.id,r.updated){runCatching{evidence(r.id)}.getOrNull()}
                val missing=remember(r,profile,evid,items,records){evid?.let{BizCollection.missing(items,r,profile,it,records)}}
                val missingFields=BizTools.missing(t,r)
                CardBlock{
                    Label(r.title,14f,700)
                    Hint("입력 후보 미충족 "+missingFields.size+"개 · 내부 초안 "+if(r.draft.isBlank())"없음" else "있음")
                    Hint(if(missing==null)"첨부 확인 실패 — 준비 상태 미확인" else "준비자료 대조 ${items.size-missing.size}/${items.size}개 · 첨부 ${evid?.size?:0}개")
                    missing?.take(5)?.forEach{Hint("미확인: "+it.name)}
                    if(r.localPreparation!=null){
                        val forms=remember(t.id){runCatching{BizLocalPreparation.readForms(context,t)}.getOrNull()}
                        val valid=evid!=null&&forms!=null&&BizLocalPreparation.current(t,r,BizContext(profile,evid,collectionItems=items,relatedRecords=records),forms)
                        Hint(if(valid)BizLocalPreparation.summary(r)+" · 현재 자료 기준 유효" else "준비 마침 기록 · 재확인 필요")
                    }
                    Hint("처리 기록 "+r.receipts.orEmpty().size+"개 (공식 완료 여부 별도)")
                    Secondary("이 업무 계속 작성"){openCase(r.id)}
                }
            }
            if(row.ownCases.size>15)Hint("최근 15건만 표시합니다. 전체 업무 목록에서 다른 기록을 확인하십시오.")
            Primary("새 업무 시작"){newCase(t)}
            Secondary("목록으로"){selected=""}
        }
    }
}
