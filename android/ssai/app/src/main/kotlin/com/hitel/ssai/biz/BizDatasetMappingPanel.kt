package com.hitel.ssai.biz

import androidx.compose.runtime.*
import androidx.compose.ui.platform.LocalUriHandler
import com.hitel.ssai.*

@Composable internal fun BizDatasetMappingPanel(source:BizDataset,ops:BizBusinessOps,onSave:(BizBusinessOps)->Boolean){
    val uri=LocalUriHandler.current
    if(source.mapping!=null){
        Hint("표준화 자료 · 원본 "+(ops.datasets.firstOrNull{it.id==source.mapping.sourceId}?.name?:"미확인"))
        Hint("원본 대조: "+if(BizDatasetMapping.valid(source,ops.datasets))"연결값 일치" else "재확인 필요")
        return
    }
    val templates=BizDatasetMapping.templates.filter{it.category==source.category}
    if(templates.isEmpty())return
    var open by remember(source.id){mutableStateOf(false)}
    var templateId by remember(source.id){mutableStateOf(templates.first().id)}
    val template=templates.first{it.id==templateId}
    var columns by remember(source.id,templateId){mutableStateOf(BizDatasetMapping.suggest(source,template))}
    var target by remember(source.id,templateId){mutableStateOf(template.fields.first().name)}
    var confirm by remember(source.id,templateId,columns){mutableStateOf(false)}
    var notice by remember(source.id){mutableStateOf("")}
    Secondary(if(open)"표준화 닫기" else "업무용 표준 자료 만들기"){open=!open}
    if(!open)return
    Hint("원본은 변경하지 않습니다. 열 이름이 명확히 일치하면 후보를 연결합니다. 실제 의미가 같은지 직접 대조하고 필요한 열만 선택하십시오.")
    templates.forEach{t->Pill(t.name,t.id==templateId){templateId=t.id}}
    if(template.guideUrl.isNotBlank())Secondary("기관 자료 형식 확인"){runCatching{uri.openUri(template.guideUrl)}.onFailure{notice="기관 안내를 열지 못했습니다."}}
    template.fields.forEach{f->Pill(f.name+(if(f.required)" (필수 연결)" else "")+" ← "+(columns[f.name]?:"미연결"),target==f.name){target=f.name}}
    Hint("선택 표준 항목: "+target)
    Pill("미연결",columns[target]==null){columns=columns-target}
    source.columns.forEach{c->Pill(c,columns[target]==c){
        columns=columns.filterValues{it!=c}+(target to c)
    }}
    val rows=runCatching{BizDatasetMapping.mappedRows(source,template,columns)}.getOrNull()
    if(rows==null)Hint("필수 연결 항목을 모두 선택하십시오.")
    else{
        val emptyCount=template.fields.mapIndexedNotNull{i,f->if(f.required)rows.count{it[i].isBlank()} else null}.sum()
        Hint(rows.size.toString()+"행 · 필수 연결 열의 빈 셀 "+emptyCount+"개 (원본 값은 보정하지 않습니다)")
        rows.take(3).forEachIndexed{i,row->Hint((i+1).toString()+"행: "+row.joinToString(" | "){it.take(90)})}
        Primary("검토한 표준 자료 저장",ops.datasets.size<30){confirm=true}
        if(confirm)Confirm("표준 자료 저장","원본 열의 의미와 데이터값을 직접 대조하셨습니까? 원본은 유지하고 업무용 표를 별도로 저장합니다. 기관 제출용 서식이 아닙니다.",{confirm=false}){
            runCatching{val mapped=BizDatasetMapping.create(source,template,columns,true);require(ops.datasets.none{it.id==mapped.id}){"동일한 표준 자료가 이미 있습니다."};check(onSave(ops.copy(datasets=ops.datasets+mapped))){"저장 실패"}}
                .onSuccess{notice="표준 자료를 저장했습니다."}.onFailure{notice=it.message.orEmpty()}
        }
    }
    if(notice.isNotBlank())Hint(notice)
}
