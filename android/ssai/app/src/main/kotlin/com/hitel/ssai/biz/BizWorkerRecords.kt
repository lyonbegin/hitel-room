package com.hitel.ssai.biz

import com.google.gson.JsonObject
import java.time.LocalDate

internal data class BizWorkerTable(val columns:List<String>,val rows:List<List<String>>,val source:String,val businessRef:String,val confirmed:Boolean=false)
internal data class BizWorkerColumn(val label:String,val type:String="text")
internal object BizWorkerRecords {
    private val id=BizWorkerColumn("직원 내부 ID","id")
    private fun date(label:String)=BizWorkerColumn(label,"date")
    private fun amount(label:String)=BizWorkerColumn(label,"won")
    private fun text(label:String)=BizWorkerColumn(label)
    private fun minutes(label:String)=BizWorkerColumn(label,"minutes")
    private val schemas=mapOf(
        "B036" to listOf(id,date("입사일"),amount("확인 보수월액"),minutes("주 소정근로시간(분)"),text("계약 유형"),text("가입 확인 대상 보험")),
        "B037" to listOf(id,date("입사일"),date("퇴사일"),text("확인 상실 사유"),amount("확인 정산 보수"),text("보험 종류")),
        "B038" to listOf(id,date("고지 기준일"),amount("급여공제 보험료 합계"),amount("고지 근로자부담 합계"),amount("장부 사업주부담 합계"),amount("고지 사업주부담 합계"),text("취득·상실 변동 또는 없음")),
        "B040" to listOf(id,date("계약 시작일"),text("계약 종료일 또는 무기"),text("업무"),text("근무 장소"),amount("확인 임금"),text("임금 산정단위"),minutes("주 소정근로시간(분)"),text("근무·휴게시간"),text("휴일·휴가 조건"),text("지급일·지급방법")),
        "B043" to listOf(id,date("변경일"),amount("변경 전 보수월액"),amount("변경 후 보수월액"),text("변경 사유"),text("보험 종류")),
        "B044" to listOf(id,date("집계 시작일"),date("집계 종료일"),amount("확인 과세보수"),amount("확인 비과세보수"),amount("확인 신고대상 보수"),text("보험 종류")),
        "B045" to listOf(id,date("입사일"),date("퇴직일"),date("임금 기준 시작일"),date("임금 기준 종료일"),amount("확인 임금 합계"),text("퇴직연금 유형"),text("계속근로기간 관련 확인사항"))
    )
    fun columns(taskId:String)=schemas[taskId].orEmpty().map{it.label}
    fun supports(t:BizTask,n:String)=n in t.allowed_tools&&when(n){
        "worker_record"->t.id in schemas
        "insurance_data"->t.id=="B038"
        "employment_docs"->t.id=="B040"
        else->false
    }
    fun validate(taskId:String,x:BizWorkerTable){
        val cols=schemas[taskId]?:error("지원되지 않는 업무")
        require(x.columns==cols.map{it.label}){"현재 업무의 표준 열과 일치해야 합니다."}
        require(x.rows.size in 1..500&&x.source.isNotBlank()&&x.source.length<=300&&x.businessRef.isNotBlank())
        require(x.rows.sumOf{r->r.sumOf{it.length}}<=100000){"최대 자료 용량 초과"}
        val seen=mutableSetOf<String>()
        for((idx,row) in x.rows.withIndex()){
            require(row.size==cols.size){"${idx+1}행: 열 개수 불일치"}
            cols.forEachIndexed{i,f->
                val v=row[i]
                val valid=when(f.type){
                    "id"->v.matches(Regex("[A-Za-z][A-Za-z0-9_-]{0,31}"))&&seen.add(v)
                    "date"->BizCommon.validDate(v)
                    "won"->v.matches(Regex("[0-9]{1,13}"))&&v.toLongOrNull()?.let{it<=1_000_000_000_000L}==true
                    "minutes"->v.matches(Regex("[0-9]{1,5}"))&&v.toIntOrNull()?.let{it in 0..10080}==true
                    else->v.isNotBlank()&&v.length<=300&&!v.contains(Regex("[\\p{Cntrl}]"))
                }
                require(valid){"${idx+1}행 ${f.label}: 형식·누락·중복 확인"}
            }
            fun ordered(a:Int,b:Int)=require(!LocalDate.parse(row[b]).isBefore(LocalDate.parse(row[a]))){"${idx+1}행: 날짜 순서 확인"}
            when(taskId){
                "B037","B044"->ordered(1,2)
                "B040"->if(row[2]!="무기"){require(BizCommon.validDate(row[2]));ordered(1,2)}
                "B045"->{ordered(1,2);ordered(1,3);ordered(3,4);ordered(4,2)}
            }
        }
    }
    fun fromDataset(taskId:String,x:BizDataset,businessRef:String):BizWorkerTable{
        val cols=columns(taskId);require(cols.isNotEmpty())
        require(cols.all{it in x.columns}){"표준 열 이름이 없습니다. 양식과 동일한 열 이름을 사용하십시오."}
        val indices=cols.map{x.columns.indexOf(it)}
        return BizWorkerTable(cols,x.rows.map{r->indices.map{i->r[i].trim()}},x.name.take(160),businessRef).also{validate(taskId,it)}
    }
    fun summary(t:BizTask,x:BizWorkerTable):Map<String,Any>{
        validate(t.id,x);require(x.confirmed){"자료를 직접 확인하십시오."}
        val result=mutableMapOf<String,Any>("row_count" to x.rows.size,"candidate_columns" to x.columns,"user_confirmed" to true,"legal_requirements_verified" to false,"submitted" to false)
        if(t.id=="B038"){
            result["employee_amount_mismatch_rows"]=x.rows.count{it[2].toLong()!=it[3].toLong()}
            result["employer_amount_mismatch_rows"]=x.rows.count{it[4].toLong()!=it[5].toLong()}
        }
        if(t.id=="B043")result["unchanged_wage_rows"]=x.rows.count{it[2].toLong()==it[3].toLong()}
        return result
    }
    fun invoke(t:BizTask,r:BizRecord,n:String,a:JsonObject,c:BizContext):Triple<String,String,Any?>{
        if(t.id!=r.taskId||!supports(t,n)||a.get("case_ref")?.asString!=r.id)return Triple("blocked","현재 업무만 허용합니다.",null)
        val ok=when(n){
            "worker_record"->a.getAsJsonArray("worker_refs").map{it.asString}==listOf(r.id)&&a.getAsJsonArray("source_refs").map{it.asString}==listOf(r.id)
            "insurance_data"->a.get("worker_data_ref")?.asString==r.id&&a.get("event_kind")?.asString==t.id&&a.get("rule_set_ref")?.asString==BizTools.researchRuleRef
            "employment_docs"->a.get("worker_data_ref")?.asString==r.id&&a.get("document_kind")?.asString==t.id&&a.get("rule_set_ref")?.asString==BizTools.researchRuleRef
            else->false
        }
        if(!ok)return Triple("blocked","사용자가 연결한 현재 업무 자료만 허용합니다.",null)
        val x=r.workerTable?:return Triple("needs_input","근로자 표를 입력하고 확인하십시오.",null)
        if(r.businessRef==null||r.businessRef!=c.profile?.id||x.businessRef!=r.businessRef)return Triple("needs_input","현재 사업장 자료를 다시 확인하십시오.",null)
        return runCatching{Triple<String,String,Any?>("needs_review","사용자 확인된 내부 근로자 기록의 집계와 형식 대조입니다. 개인별 자료는 반환하지 않으며 법적 적합성·보험 자격·퇴직금은 별도 검토합니다.",summary(t,x))}
            .getOrElse{Triple("needs_input",it.message?:"근로자 자료 확인 필요",null)}
    }
}
