package com.hitel.ssai.biz
import androidx.compose.runtime.*
import com.hitel.ssai.*
@Composable internal fun BizMsdsIndexPanel(record:BizRecord,ctx:BizContext,d:BizMsdsIndex,busy:Boolean,update:(BizMsdsIndex)->Unit,save:()->Unit){
    var notice by remember{mutableStateOf("")}
    Section("공급자 MSDS 원본 연결")
    Hint("공급자가 제공한 원문과 제품 정보를 직접 대조하십시오. 공단 검색 결과는 참고자료이며 공급자 원문을 대체하지 않습니다.")
    Input("제품 표시명",d.product,{if(!busy)update(d.copy(product=it.take(150),confirmed=false))})
    Input("공급자 표시명",d.supplier,{if(!busy)update(d.copy(supplier=it.take(150),confirmed=false))})
    Input("CAS 번호",d.cas,{if(!busy)update(d.copy(cas=it.take(12),confirmed=false,publicEntry=d.publicEntry?.takeIf{p->p.cas==it}))})
    Input("공급자 원본 개정일",d.revision,{if(!busy)update(d.copy(revision=it.take(10),confirmed=false))},placeholder="YYYY-MM-DD")
    ctx.evidence.filter{it.caseId==record.id}.forEach{e->Pill(e.label,d.evidenceId==e.id){if(!busy)update(d.copy(evidenceId=e.id,evidenceHash=e.sha256,confirmed=false))}}
    if(d.publicEntry!=null)Hint("연결한 공단 참고자료 ID: "+d.publicEntry.chemId)
    Primary("제품·공급자 원문 연결 확인",!busy){
        runCatching{val next=d.copy(confirmed=true);BizMsdsTools.index(record,ctx,next);next}
            .onSuccess{update(it);save();notice="원본 연결을 저장했습니다."}.onFailure{notice=it.message?:"원문 연결 확인 필요"}
    }
    if(d.confirmed)Hint("사용자가 연결한 공급자 원문이 기록되었습니다. 물질의 안전성을 의미하지 않습니다.")
    if(notice.isNotBlank())Hint(notice)
}
