package com.hitel.ssai.biz
import com.google.gson.JsonObject
import java.math.BigDecimal

internal data class BizHealthAggregate(val planned:String="",val attended:String="",val followup:String="",val followupClosed:String="",val date:String="",val evidenceRef:String="",val evidenceHash:String="",val confirmed:Boolean=false)
internal data class BizErgoRow(val operation:String="",val minutes:String="",val repetitions:String="",val loadKg:String="")
internal data class BizErgoData(val observationDate:String="",val shiftMinutes:String="480",val rows:List<BizErgoRow> = emptyList(),val surveyTotal:String="",val surveyResponses:String="",val confirmed:Boolean=false)
internal data class BizOccupationalData(val health:BizHealthAggregate=BizHealthAggregate(),val ergo:BizErgoData=BizErgoData())
internal object BizOccupationalRecords{
    val handlers=setOf("health_work_action","health_exam_plan","ergonomic_review")
    fun enabled(t:BizTask)=t.allowed_tools.any{it in handlers}
    private fun count(s:String):Int{
        require(s.matches(Regex("[0-9]{1,6}"))){"인원·횟수·분은 0 이상의 정수로 입력하십시오."}
        return s.toInt()
    }
    fun health(d:BizHealthAggregate,redact:Boolean):Map<String,Any>{
        require(d.confirmed&&BizCommon.validDate(d.date)){"사용자 확인과 기준 날짜가 필요합니다."}
        val planned=count(d.planned);val attended=count(d.attended);val followup=count(d.followup);val closed=count(d.followupClosed)
        require(attended<=planned&&followup<=attended&&closed<=followup){"대상·실시·후속조치·완료 집계의 범위를 확인하십시오."}
        if(redact&&(planned<5||listOf(attended,planned-attended,followup,attended-followup,closed,followup-closed).any{it in 1..4}))
            return mapOf("small_group_suppressed" to true,"professional_assessment_verified" to false,"individual_data_processed" to false)
        return mapOf("planned" to planned,"attended" to attended,"not_attended" to planned-attended,"followup_recorded" to followup,
            "followup_closed" to closed,"followup_open" to followup-closed,"individual_data_processed" to false,"professional_assessment_verified" to false)
    }
    fun ergo(d:BizErgoData):Map<String,Any>{
        require(d.confirmed&&BizCommon.validDate(d.observationDate)&&d.rows.size in 1..30){"관찰 날짜·공정 기록 확인 필요"}
        val shift=count(d.shiftMinutes);require(shift in 1..1440)
        require(d.rows.all{it.operation.isNotBlank()&&it.operation.length<=120})
        val minutes=d.rows.map{count(it.minutes).also{n->require(n in 1..1440)}}
        val reps=d.rows.map{count(it.repetitions)}
        require(minutes.sum()<=shift){"관찰 시간 합계가 관찰 근무시간을 초과합니다. 중복 공정을 분리하십시오."}
        val loads=d.rows.mapNotNull{r->r.loadKg.takeIf{it.isNotBlank()}?.let{
            require(it.matches(Regex("[0-9]{1,5}(\\.[0-9]{1,3})?")));BigDecimal(it)}}
        val invited=count(d.surveyTotal);val responded=count(d.surveyResponses);require(responded<=invited)
        return mapOf("operation_count" to d.rows.size,"observation_minutes" to minutes.sum(),"remaining_shift_minutes" to shift-minutes.sum(),
            "repetitions" to reps.sumOf{it.toLong()},"largest_recorded_load_kg" to (loads.maxOrNull()?.toPlainString()?:"not_recorded"),
            "survey_status" to if(invited<5||responded in 1..4||invited-responded in 1..4)"small_group_suppressed" else "aggregate_recorded",
            "legal_risk_assessment_verified" to false)
    }
    fun invoke(t:BizTask,r:BizRecord,n:String,a:JsonObject,c:BizContext):Triple<String,String,Any?>{
        fun blocked()=Triple<String,String,Any?>("blocked","현재 업무의 비식별 집계만 허용합니다.",null)
        if(t.id!=r.taskId||n !in handlers||n !in t.allowed_tools||a.get("case_ref")?.asString!=r.id)return blocked()
        val d=r.occupationalData?:return Triple("needs_input","현장 기록 또는 비식별 집계를 입력하십시오.",null)
        fun refs(k:String)=a.getAsJsonArray(k).map{it.asString}==listOf(r.id)
        return runCatching{
            val data=when(n){
                "health_exam_plan","health_work_action"->{
                    val h=d.health
                    if(!refs("worker_refs"))return blocked()
                    if(n=="health_exam_plan"&&(!refs("exposure_refs")||a.get("rule_set_ref").asString!="user_provided"))return blocked()
                    if(n=="health_work_action"&&(a.get("restricted_result_ref").asString!=h.evidenceRef||a.get("action_kind").asString!=t.id))return blocked()
                    require(c.evidence.any{it.caseId==r.id&&it.id==h.evidenceRef&&it.sha256==h.evidenceHash}){"개인자료 없는 기관의 집계 확인 근거가 필요합니다."}
                    health(h,true)
                }
                "ergonomic_review"->{if(!refs("observation_refs")||!refs("survey_refs")||a.get("rule_set_ref").asString!="user_provided")return blocked();ergo(d.ergo)}
                else->return blocked()
            }
            Triple<String,String,Any?>("needs_review","사용자 기록의 산술 대조 및 집계입니다. 진단·검진 대상 선정·업무 적합성·인간공학 위험 판정을 하지 않습니다.",data)
        }.getOrElse{Triple("needs_input",it.message?:"입력 기록 확인 필요",null)}
    }
}
