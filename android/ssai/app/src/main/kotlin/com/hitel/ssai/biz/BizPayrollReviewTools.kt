package com.hitel.ssai.biz
import com.google.gson.JsonObject

/** New reference route on existing declared tools; legacy table calculations remain separate. */
internal object BizPayrollReviewTools{
    const val rule="confirmed_payroll_review_v1"
    fun invoke(t:BizTask,r:BizRecord,n:String,a:JsonObject,c:BizContext):Triple<String,String,Any?>{
        fun block(message:String)=Triple<String,String,Any?>("blocked",message,null)
        fun need(message:String)=Triple<String,String,Any?>("needs_input",message,null)
        fun arg(name:String)=a.get(name)?.takeIf{it.isJsonPrimitive}?.asString
        if(t.id!=r.taskId||n !in t.allowed_tools||arg("case_ref")!=r.id||arg("worker_data_ref")!=r.id||arg("rule_set_ref")!=rule)return block("현재 업무의 확인 계산만 조회할 수 있습니다.")
        if(r.businessRef==null||r.businessRef!=c.profile?.id)return need("현재 사업장을 먼저 연결하십시오.")
        val result:Map<String,Any> = try{
            when(n){
                "payroll_compute"->{
                    if(t.id !in BizWageReview.tasks||arg("pay_kind")!="hourly_review")return block("시급제 검토 업무와 유형을 확인하십시오.")
                    val d=r.wageReview?:return need("시급 및 근로시간을 먼저 입력하고 확인하십시오.")
                    if(d.period.isBlank())return need("정산월을 포함해 다시 확인하십시오.")
                    if(arg("period")!=d.period)return block("확인한 정산월만 조회할 수 있습니다.")
                    mapOf("period" to d.period,"amounts" to BizWageReview.compute(d))
                }
                "leave_compute"->{
                    if(t.id!=BizLeaveReview.task)return block("연차수당 업무만 허용합니다.")
                    val d=r.leaveReview?:return need("연차 발생분과 수당 정산 범위를 입력하고 확인하십시오.")
                    if(d.period.isBlank())return need("정산월을 포함해 다시 확인하십시오.")
                    if(arg("period")!=d.period)return block("확인한 정산월만 조회할 수 있습니다.")
                    val q=BizLeaveReview.compute(d)
                    mapOf("period" to d.period,"granted_days" to q.granted,"unused_days" to q.unused,"confirmed_payable_days" to q.payable,"unsettled_days" to q.remainingNotSettled,"estimate_won" to q.grossWon)
                }
                "severance_compute"->{
                    if(t.id!=BizRetirementReview.task||a.getAsJsonArray("wage_refs")?.map{it.asString}!=listOf(r.id))return block("현재 퇴직금 업무 자료만 허용합니다.")
                    val d=r.retirementReview?:return need("퇴직금 산정 자료를 직접 확인하십시오.")
                    val q=BizRetirementReview.compute(d)
                    mapOf("average_daily" to q.averageDaily,"basis_daily" to q.basisDaily,"estimate_won" to q.estimateWon)
                }
                "insurance_data"->{
                    if(t.id!=BizInsuranceReview.task||arg("event_kind")!="premium_estimate")return block("보험료 참고 계산 유형을 확인하십시오.")
                    val d=r.insuranceReview?:return need("각 보험의 적용 및 기준액을 확인하십시오.")
                    val q=BizInsuranceReview.compute(d)
                    mapOf("period" to d.month,"employee_total" to q.employeeTotal,"employer_total" to q.employerTotal,
                        "by_insurance" to q.rows.map{mapOf("label" to it.label,"employee" to it.employee,"employer" to it.employer)})
                }
                else->return block("지원하지 않는 참고 계산 도구입니다.")
            }
        }catch(e:Exception){return need(e.message?:"사용자 입력 확인 필요")}
        return Triple("needs_review","사용자가 확인한 현재 업무 계산의 참고 결과입니다. 실제 지급, 공단 고지 또는 법정 적정성 확인이 아닙니다.",
            result+mapOf("rule" to rule,"legally_verified" to false,"payment_verified" to false,"external_execution" to false))
    }
}
