package com.hitel.ssai.biz
import androidx.compose.runtime.*
import com.hitel.ssai.*

@Composable internal fun BizDeductionReviewPanel(t:BizTask,r:BizRecord,c:BizContext,enabled:Boolean,save:(BizRecord)->Boolean){
    Section("공제 후보 및 증빙 대조")
    Hint("소득공제·세액공제·필요경비는 별도로 집계합니다. 적용 여부는 사용자가 공식 기준과 증빙을 확인하여 기록합니다. 중복·한도·법적 적격성 자동판정 또는 세액 합산은 하지 않습니다.")
    val p=c.profile
    if(p==null||p.id!=r.businessRef){Hint("사업장을 연결하십시오.");return}
    var kind by remember(r.id,p.id){mutableStateOf(BizDeductionReview.kinds.first())}
    var label by remember(r.id,p.id){mutableStateOf("")}
    var amount by remember(r.id,p.id){mutableStateOf("")}
    var basis by remember(r.id,p.id){mutableStateOf("")}
    var state by remember(r.id,p.id){mutableStateOf("미확인")}
    var evidenceId by remember(r.id,p.id){mutableStateOf("")}
    var confirm by remember(r.id,p.id){mutableStateOf(false)}
    var notice by remember(r.id,p.id){mutableStateOf("")}
    var editId by remember(r.id,p.id){mutableStateOf("")}
    var remove by remember(r.id,p.id){mutableStateOf<BizDeductionItem?>(null)}
    val rows=r.deductionItems.orEmpty().filter{it.businessRef==p.id}
    rows.forEach{x->
        CardBlock{
            RowItem(x.label,x.kind+" · "+x.amount+"원 · "+if(BizDeductionReview.current(r,x,c.evidence))x.disposition else "미확인/증빙 변경"){
                editId=x.id;kind=x.kind;label=x.label;amount=x.amount;basis=x.basis;state=x.disposition;evidenceId=x.evidenceId
            }
            Secondary("후보 삭제",enabled){remove=x}
        }
    }
    BizDeductionReview.kinds.filter{t.id=="B023"||it!="부가세 매입세액 후보"}.forEach{k->Pill(k,k==kind){if(enabled)kind=k}}
    Input("공제·경비 후보 이름",label,{if(enabled)label=it.take(120)})
    Input("검토 금액(원)",amount,{if(enabled)amount=it.take(13)})
    Input("사용자 확인 기준·사유",basis,{if(enabled)basis=it.take(500)},multi=true,placeholder="적용 기준, 지출 목적 또는 제외 사유")
    BizDeductionReview.dispositions.forEach{s->Pill(s,state==s){if(enabled)state=s}}
    if(state!="미확인"){
        Hint("업무 증빙을 선택하십시오. 증빙 원문은 별도 첨부 영역에 보관합니다.")
        c.evidence.filter{it.caseId==r.id}.forEach{e->Pill(e.label,e.id==evidenceId){if(enabled)evidenceId=e.id}}
    }
    Primary(if(editId.isBlank())"공제 후보 기록" else "후보 수정",enabled&&label.isNotBlank()&&amount.isNotBlank()&&(r.deductionItems.orEmpty().size<100||editId.isNotBlank())){confirm=true}
    if(confirm)Confirm("공제 후보 확인","공식 근거와 증빙을 직접 대조한 범위만 기록하십시오. 실제 세액 공제 확정은 아닙니다.",{confirm=false}){
        runCatching{
            val e=c.evidence.firstOrNull{it.caseId==r.id&&it.id==evidenceId}
            val x=BizDeductionItem(id=editId.ifBlank{java.util.UUID.randomUUID().toString()},businessRef=p.id,kind=kind,label=label,amount=amount,disposition=state,basis=basis,evidenceId=e?.id.orEmpty(),evidenceHash=e?.sha256.orEmpty())
            BizDeductionReview.validate(t,r,x)
            check(save(r.copy(deductionItems=r.deductionItems.orEmpty().filter{it.id!=x.id}+x)))
        }.onSuccess{editId="";label="";amount="";basis="";state="미확인";evidenceId="";notice="확인 기록 저장."}.onFailure{notice=it.message?:"값 확인 필요"}
    }
    if(editId.isNotBlank())Secondary("편집 취소",enabled){editId="";label="";amount="";basis="";state="미확인";evidenceId=""}
    remove?.let{x->
        Confirm("공제 후보 삭제","선택한 확인 기록만 삭제합니다.",{remove=null}){
            if(save(r.copy(deductionItems=r.deductionItems.orEmpty().filter{it.id!=x.id})))notice="삭제했습니다."
        }
    }
    if(rows.isNotEmpty())runCatching{BizDeductionReview.summary(t,r,c)}.onSuccess{m->
        (m["by_kind"] as? List<*>)?.forEach{entry->val row=entry as? Map<*,*> ?:return@forEach
            if(row["candidate_count"]!=0)Hint(row["kind"].toString()+": 확인 "+row["user_confirmed_amount"]+"원 · 제외 "+row["user_excluded_amount"]+"원 · 미확인 "+row["unconfirmed_or_changed_count"]+"건")
        }
    }
    if(notice.isNotBlank())Hint(notice)
}
