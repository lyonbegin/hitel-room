package com.hitel.ssai.biz

import com.google.gson.Gson
import com.google.gson.JsonObject
import com.google.gson.JsonParser
import com.google.gson.reflect.TypeToken
import org.junit.Assert.*
import org.junit.Test
import org.junit.runner.RunWith
import org.junit.runners.Parameterized
import java.io.File

internal fun bizAdPlanFixture(taskId:String):BizAdPlanData?{
        val p=when(taskId){
            "B115"->BizAdPlanData(rows="2027-01-02|5000\n2027-01-03|7000")
            "B117"->BizAdPlanData(rows="A|1000|5000\nB|2000|7000",allowedRows="A|1000|5\nB|2000|8")
            "B118"->BizAdPlanData(rows="A|100|70|예\nB|50|40|아니오")
            "B124"->BizAdPlanData(rows="A|가상 상품|1000|무료 배송\nB|가상 상품2|2000|포장",allowedRows="20|80")
            "B116"->BizAdPlanData(rows="가상 A\t100\t6000\n가상 B\t200\t9000")
            "B121"->BizAdPlanData(rows="kw1\t100\t150\nkw2\t200\t100")
            "B122"->BizAdPlanData(rows="서울 강서구",allowedRows="서울 강서구\n서울 양천구")
            "B123"->BizAdPlanData(rows="월\t09:00\t10:30\n화\t20:00\t24:00",allowedRows="월\t09:00\t18:00\n화\t18:00\t24:00")
            "B125","B126"->BizAdPlanData(rows="A\t1000\t50\t10\t10000\nB\t500\t20\t2\t6000\nC\t200\t2\t0\t400",targetCpa="2000")
            else->return null
        }
        return p.copy(targetRef="fixture-group",source="fixture",confirmed=true)
    }

internal fun bizAdCampaignFixture(taskId:String):BizAdData? = bizAdPlanFixture(taskId)?.let{
    BizAdData(channel="fixture",goal="검토",change="변경",targeting="fixture",creative="fixture",
        start="2027-01-01",end="2027-01-31",budget="20000",operationalPlan=it)
}

internal fun bizRegistryFixture(t:BizTask,r:BizRecord,e:BizEvidence):BizDossierData? {
    val (before,after)=when(t.id){
        "B056"->"A|1000000\nB|2000000" to "A|1000000\nB|2000000"
        "B057"->"본점|기존" to "본점|신규"
        "B058"->"A|이사\nB|감사" to "A|대표\nC|감사"
        "B059"->"상호|이전\n목적1|서비스" to "상호|신규\n목적1|서비스\n목적2|제조"
        "B060"->"A|1000000\nB|2000000" to "A|2000000\nB|1500000"
        "B061"->"A|서울\nB|부산" to "A|서울\nC|대전"
        "B062"->"현금|5000000\n집기|1000000" to "부채|7000000"
        else->return null
    }
    val d=BizDossierData(BizDossier.fields(t).associateWith{"fixture 검토"},mapOf(e.id to e.sha256),
        registryPlan=BizRegistryPlan(r.id,r.businessRef.orEmpty(),before,after))
    return d.copy(confirmedDigest=BizDossier.digest(d))
}

internal fun bizProcedureFixture(t:BizTask,r:BizRecord,e:BizEvidence):BizProcedureData?{
    val d=when(t.id){
        "B027"->BizProcedureData("가상 신고 2027-01",rows="A|1000|1000\nB|-200|-200")
        "B028"->BizProcedureData("가상 신고",rows="최종신고서|"+e.label)
        "B030"->BizProcedureData("가상 접수","2027-01-10","2027-01-02",rows="소명자료|"+e.label)
        "B031"->BizProcedureData("가상 사업장","2027-01-01","2027-01-02",rows="A|2027-01-01|미완료\nB|2027-01-10|미완료\nC|2027-01-01|완료")
        "B079"->BizProcedureData("가상 접수","2027-01-10","2027-01-02",rows="보완1|가상 수정|"+e.label)
        "B081"->BizProcedureData("가상 증서","2027-01-10","2027-01-02",rows="주소|기존|신규")
        "B085"->BizProcedureData("가상 서식",rows="A|필수\nB|선택",comparison="A|값")
        "B087"->BizProcedureData("가상 자격","2027-01-10","2027-01-02",rows="구비자료|"+e.label)
        "B088"->BizProcedureData("가상 변경",rows="체류자격|기존|희망",comparison="구비자료|"+e.label)
        "B089"->BizProcedureData("가상 변경","2027-01-10","2027-01-02",rows="근무처|기존|신규",comparison="구비자료|"+e.label)
        "B041"->BizProcedureData("가상 규칙",rows="A|기존\nB|삭제",comparison="A|변경\nC|추가")
        else->return null
    }.copy(evidence=mapOf(e.id to e.sha256))
    return d.copy(digest=BizProcedureOps.digest(t,r,d))
}

/**
 * Local outcome regression tests. A passing result certifies only the named local operation.
 * No real customer data, agency login, payment, submission, SMS or ad execution is performed.
 * A blocked/needs_input result can never pass the positive outcome assertion.
 */
@RunWith(Parameterized::class)
class BizBusinessOutcomeMatrixTest(private val taskId:String, private val tool:String, private val scenario:String) {
    companion object {
        private val dir = listOf(File("src/main/assets/biz"), File("app/src/main/assets/biz"))
            .first { it.isDirectory }
        private val gson = Gson()
        private val catalog = BizCatalog(
            gson.fromJson(File(dir, "catalog.json").readText(), Array<BizTask>::class.java).toList(),
            JsonParser.parseString(File(dir, "tools.json").readText()).asJsonArray
                .map { it.asJsonObject }.associateBy { it.get("name").asString })
        private val prep = gson.fromJson(File(dir,"preparation_sources.json").readText(),Array<BizPrepSource>::class.java).toList()
        // Use exact task IDs and declared tools, not a substitute task definition.
        // Unsupported families are not silently marked as covered.
        private val arithmetic = setOf("tax_import","tax_classify","tax_ledger","tax_reconcile","payroll_compute","payroll_docs","payroll_reconcile","insurance_reconcile")
        private val comparisons = setOf("tax_compare","tax_bill_match","contract_compare","claim_amount_compute")
        private val hiring = BizHiring.handlers
        private val advertising = BizAds.handlers
        private val safety = BizSafety.handlers - "field_record"
        private val preparation = setOf("payment_prepare","message_prepare","appointment_prepare")
        private fun plans():List<Array<String>> = buildList {
            for(t in catalog.tasks) {
                add(arrayOf(t.id,"common","input-contract"))
                for(n in t.allowed_tools) {
                    if(BizProcedureOps.supports(t,n))add(arrayOf(t.id,n,"procedure-reconciliation"))
                    if(n in arithmetic && BizNumbers.supports(t,n) && !BizWorkerRecords.supports(t,n))
                        add(arrayOf(t.id,n,"local-arithmetic"))
                    if(n in comparisons) add(arrayOf(t.id,n,"local-comparison"))
                    if(n == "tax_compute" && BizVat.supports(t)) add(arrayOf(t.id,n,"vat-intermediate"))
                    if(n == "tax_compute" && BizNationalTax.supports(t,n)) add(arrayOf(t.id,n,"national-estimate"))
                    if(n in hiring && BizHiring.supports(t,n)) add(arrayOf(t.id,n,"hiring-record"))
                    if(BizApplicant.supports(t,n)) add(arrayOf(t.id,n,"applicant-draft"))
                    if(n in advertising && BizAds.supports(t,n)) add(arrayOf(t.id,n,"ad-preparation"))
                    if(n=="campaign_prepare" && t.id in BizAdOperationalPlan.tasks) add(arrayOf(t.id,n,"ad-specialized-plan"))
                    if(BizHumanEvents.supports(t,n)) add(arrayOf(t.id,n,"human-event-record"))
                    if(n in BizReceiptTools.handlers) add(arrayOf(t.id,n,"receipt-integrity"))
                    if(n in safety && BizSafety.supports(t,n)) add(arrayOf(t.id,n,"safety-record"))
                    if(n in preparation && BizActionPreparation.supports(t,n)) add(arrayOf(t.id,n,"action-plan"))
                    if(BizLegalPreparation.supports(t,n)) add(arrayOf(t.id,n,"legal-draft"))
                    if(n in BizDossier.handlers && BizDossier.enabled(t)) add(arrayOf(t.id,n,if(t.id in BizRegistryReconcile.tasks)"registry-reconciliation" else "dossier"))
                    if(n == "portal_prepare" && BizActionPreparation.supports(t,n)) add(arrayOf(t.id,n,"local-handoff"))
                    if(n == "leave_compute" && t.id=="B035") add(arrayOf(t.id,n,"leave-estimate"))
                    if(n == "insurance_data" && t.id=="B038") add(arrayOf(t.id,n,"insurance-estimate"))
                    if(n == "severance_compute" && t.id=="B045") add(arrayOf(t.id,n,"severance-estimate"))
                    if(n == "hire_plan" && t.id=="B093") add(arrayOf(t.id,n,"hire-plan"))
                    if(n == "hire_post_prepare" && t.id=="B094") add(arrayOf(t.id,n,"hire-post"))
                    if(!BizProcedureOps.supports(t,n)&&((BizFormOperations.supports(t,n) && !BizLegalPreparation.supports(t,n) && !BizWorkerRecords.supports(t,n)) || BizTaxForm.supports(t,n)))
                        
                        add(arrayOf(t.id,n,"survey-form"))
                    if(BizWorkerRecords.supports(t,n)) add(arrayOf(t.id,n,"worker-record"))
                    if(n in BizTimeline.handlers) add(arrayOf(t.id,n,"timeline"))
                    if(n in BizSafetyRecords.handlers) add(arrayOf(t.id,n,"measurement-training"))
                    if(n in BizOccupationalRecords.handlers) add(arrayOf(t.id,n,"occupational-record"))
                    if(n in BizStoreAudit.handlers) add(arrayOf(t.id,n,"store-compare"))
                    if(n in BizMsdsTools.handlers || n in BizSafetyLabel.handlers) add(arrayOf(t.id,n,"msds-label"))
                    if(n=="tax_audit_pack") add(arrayOf(t.id,n,"evidence-pack"))
                    if(n=="safety_translate") add(arrayOf(t.id,n,"translation-record"))
                    if(n=="appointment_slots") add(arrayOf(t.id,n,"calendar-slots"))
                    if(BizDeductionReview.supports(t,n)) add(arrayOf(t.id,n,"deduction-record"))
                }
            }
        }
        @JvmStatic @Parameterized.Parameters(name="{0}|{1}|{2}")
        fun scenarios():Collection<Array<String>> = plans().also { rows ->
            require(rows.map { it.toList() }.distinct().size == rows.size)
            require(rows.filter { it[2]=="input-contract" }.map { it[0] }.toSet()==catalog.tasks.map { it.id }.toSet())
        }
    }

    private val t = catalog.task(taskId)
    private val business = BizBusiness(id="fixture-business",name="테스트 사업장",industry="가상 테스트 업종",region="서울")
    private val record = BizRecord("fixture-"+taskId,t.id,t.name,businessRef=business.id)
    private val e = BizEvidence("fixture-evidence",record.id,"fixture.pdf","증빙",42,"a".repeat(64))
    private val context = BizContext(business,listOf(e))
    private val id = record.id
    private val refs = listOf(id)
    private val period = "2027-01"
    private fun json(vararg values:Pair<String,Any>):JsonObject = gson.toJsonTree(mapOf(*values)).asJsonObject
    private fun args(vararg values:Pair<String,Any>) = json("case_ref" to id,*values)
    private fun invoke(name:String,r:BizRecord,a:JsonObject,c:BizContext=context):JsonObject {
        val result=BizTools.invoke(t,r,name,a,catalog,c)
        assertEquals("case reference",id,result.get("case_ref").asString)
        assertFalse("must not perform external actions",result.get("live_execution").asBoolean)
        return result
    }
    private fun expect(name:String,r:BizRecord,a:JsonObject,expected:Map<String,Any>,c:BizContext=context):JsonObject {
        val out=invoke(name,r,a,c)
        assertEquals("positive operation: "+out,"needs_review",out.get("status").asString)
        val data=out.getAsJsonObject("data")
        assertNotNull("missing actual result",data)
        for((key,value) in expected) {
            assertEquals("incorrect outcome field: "+key,gson.toJsonTree(value),data.get(key))
        }
        return data
    }
    private fun expectText(name:String,r:BizRecord,a:JsonObject,expected:List<String>,c:BizContext=context) {
        val out=invoke(name,r,a,c)
        assertEquals("positive operation: "+out,"needs_review",out.get("status").asString)
        assertTrue(out.get("data").isJsonPrimitive)
        val actual=out.get("data").asString
        expected.forEach { assertTrue("missing result text: "+it,actual.contains(it)) }
    }
    private fun reject(r:BizRecord,a:JsonObject,status:String="needs_input",c:BizContext=context) {
        assertEquals("invalid input must not masquerade as success",status,invoke(tool,r,a,c).get("status").asString)
    }

    @Test fun verifyNamedOutcome() {
        when(scenario) {
            "input-contract" -> inputContract()
            "local-arithmetic" -> arithmetic()
            "local-comparison" -> comparison()
            "vat-intermediate" -> vat()
            "national-estimate" -> national()
            "hiring-record","applicant-draft" -> hiring()
            "ad-preparation" -> ads()
            "ad-specialized-plan" -> adSpecialized()
            "human-event-record" -> humanEvent()
            "receipt-integrity" -> receiptIntegrity()
            "safety-record" -> safety()
            "action-plan" -> actionPlan()
            "legal-draft" -> legal()
            "dossier" -> dossier()
            "registry-reconciliation" -> registry()
            "procedure-reconciliation" -> procedure()
            "local-handoff" -> handoff()
            "leave-estimate","insurance-estimate","severance-estimate" -> payrollReview()
            "hire-plan","hire-post" -> hireDraft()
            "survey-form" -> surveyForm()
            "worker-record" -> workerRecord()
            "timeline" -> timeline()
            "measurement-training" -> measurementTraining()
            "occupational-record" -> occupational()
            "store-compare" -> storeCompare()
            "msds-label" -> msdsLabel()
            "evidence-pack" -> evidencePack()
            "translation-record" -> translationRecord()
            "calendar-slots" -> calendarSlots()
            "deduction-record" -> deductionRecord()
            else -> fail("Unimplemented scenario: "+scenario)
        }
    }

    /** Input coverage only; never a claim that the task's business operation works. */
    private fun inputContract() {
        val a=args("rule_set_ref" to BizTools.researchRuleRef,"record_refs" to refs)
        val empty=invoke("missing_fields",record,a)
        assertEquals("needs_input",empty.get("status").asString)
        assertEquals(gson.toJsonTree(t.inputs),empty.get("data"))
        val values=t.inputs.mapIndexed { i,k -> k to "fixture-${i+1}" }.toMap()
        // Check each field independently, not just an empty and filled set.
        for(field in t.inputs.distinct()) {
            val out=invoke("missing_fields",record.copy(values=values-field),a)
            assertEquals("needs_input",out.get("status").asString)
            assertEquals(gson.toJsonTree(t.inputs.filter { it==field }),out.get("data"))
        }
        val complete=record.copy(values=values)
        val out=invoke("missing_fields",complete,a)
        assertEquals("needs_review",out.get("status").asString)
        assertEquals(0,out.getAsJsonArray("data").size())
        val draft=BizTools.draft(t,complete)
        for((k,v) in values) assertTrue(draft.contains("- "+k+": "+v))
        assertTrue(draft.contains("공식 서식/접수증 아님"))
        a.addProperty("case_ref","foreign-case")
        assertEquals("blocked",invoke("missing_fields",complete,a).get("status").asString)
    }

    private fun arithmetic() {
        val tax=BizLocalData(period,BizNumbers.taxHeader+"\nT1\t2027-01-02\t매출\t100000\t10000\nT2\t2027-01-03\t매입\t30000\t3000",BizNumbers.matchHeader+"\nT1\t110000\nT2\t33000")
        val pay=BizLocalData(period,BizNumbers.payHeader+"\nW1\t1000000\t100000\t80000\nW2\t500000\t0\t50000",BizNumbers.matchHeader+"\nW1\t1020000\nW2\t450000")
        val taxResult=mapOf("rows" to 2,"sales_gross" to 110000L,"purchase_gross" to 33000L,"sales_net" to 100000L,"purchase_vat_recorded" to 3000L)
        val payResult=mapOf("workers" to 2,"gross_total" to 1600000L,"deduction_total" to 130000L,"net_total" to 1470000L)
        val matched=mapOf("matched" to 2,"missing" to 0,"extra" to 0,"different" to 0,"all_match" to true)
        val (d,a,expected)=when(tool) {
            "tax_import" -> Triple(tax,args("source_refs" to refs,"period" to period),taxResult)
            "tax_classify" -> Triple(tax,args("transaction_refs" to refs,"rule_set_ref" to "user_provided"),taxResult)
            "tax_ledger" -> Triple(tax,args("classification_ref" to id,"reconciliation_ref" to id,"ledger_kind" to "monthly_internal"),taxResult+("reconciliation" to matched))
            "tax_reconcile" -> Triple(tax,args("record_refs" to refs,"period" to period),matched)
            "payroll_compute" -> Triple(pay,args("worker_data_ref" to id,"period" to period,"rule_set_ref" to "user_provided","pay_kind" to "explicit_amounts"),payResult)
            "payroll_docs" -> Triple(pay,args("payroll_ref" to id,"document_kind" to "internal_payroll"),payResult)
            "payroll_reconcile" -> Triple(pay,args("payroll_ref" to id,"payment_refs" to refs),matched)
            "insurance_reconcile" -> Triple(BizLocalData(period,BizNumbers.insuranceHeader+"\nA1\t국민연금\t45000\t45000\t45000\t45000\nA2\t국민연금\t40000\t40000\t41000\t39000"),args("payroll_ref" to id,"bill_refs" to refs),mapOf("rows" to 2,"matched" to 1,"different" to 1))
            else -> error(tool)
        }
        expect(tool,record.copy(localData=d),a,expected)
        reject(record.copy(localData=d.copy(rows="invalid-header")),a)
        if(tool in setOf("tax_reconcile","payroll_reconcile")) {
            val row=d.matches.substringBeforeLast('\n')
            expect(tool,record.copy(localData=d.copy(matches=row)),a,mapOf("matched" to 1,"missing" to 1,"all_match" to false))
        }
    }

    private fun comparison() {
        if(tool=="claim_amount_compute") {
            val a=args("claim_ref" to id,"rule_set_ref" to "user_provided")
            val d=BizSettlementData(principal="1000000",repaid="100000",interestBase="900000",ratePercent="5",interestDays="365",interestYearBasis="365",source="fixture",confirmed=true)
            expect(tool,record.copy(settlementData=d),a,mapOf("confirmed_remaining_principal" to 900000,"simple_interest_krw_decimal" to 45000,"legal_rate_and_allocation_verified" to false))
            reject(record.copy(settlementData=d.copy(repaid="1000001")),a)
            return
        }
        val (d,a,expected)=when(tool) {
            "tax_compare" -> Triple(BizReconcileData(period,taxComparison=BizReconciliation.compareHeader+"\nT1\t1000\t800\nT2\t-200\t-500"),args("original_return_ref" to id,"revised_calc_ref" to id),mapOf("net_difference" to -500,"decrease_rows" to 2,"tax_legality_verified" to false))
            "tax_bill_match" -> Triple(BizReconcileData(period,taxBills=BizReconciliation.billHeader+"\nT1\t100\t100\t100\nT2\t200\t250\t\nT3\t300\t300\t0"),args("return_ref" to id,"bill_ref" to id),mapOf("matched_rows" to 1,"unknown_payment_rows" to 1,"filing_mismatch_rows" to 1,"payment_mismatch_rows" to 1,"all_match" to false))
            "contract_compare" -> Triple(BizReconcileData(period,oldClauses=BizReconciliation.clauseHeader+"\nA\t이전\nB\t삭제\nD\t동일",newClauses=BizReconciliation.clauseHeader+"\nA\t신규\nC\t추가\nD\t동일"),args("contract_refs" to refs,"criteria_ref" to "exact_clause_id"),mapOf("changed" to 1,"added" to 1,"removed" to 1,"unchanged" to 1))
            else -> error(tool)
        }
        expect(tool,record.copy(reconcileData=d),a,expected)
        reject(record,a)
    }

    private fun vat() {
        val a=args("tax_kind" to "vat_general","period" to "2026-H2","ledger_ref" to id,"rule_set_ref" to BizVat.rule)
        val d=BizVatData("2026-H2","100000","60000","40000",true)
        expect(tool,record.copy(vatData=d),a,mapOf("pre_adjustment_difference" to 60000L,"excluded_purchase_vat" to 20000L,"final_tax_calculated" to false))
        reject(record.copy(vatData=d.copy(eligiblePurchaseVat="70000")),a)
    }

    private fun national() {
        val kind=when(taskId){"B003"->BizNationalTax.withholding;"B009"->BizNationalTax.corporate;else->BizNationalTax.personal}
        val p=if(taskId=="B003")period else "2027"
        val base=if(taskId=="B009")"300000000" else "30000000"
        val d=BizNationalTaxData(kind,p,base,priorBasis="50000000",credit="200000",penalty="10000",prepaid="500000",localAmount="100000",
            withholdingRows=BizNationalTax.withholdingHeader+"\n사업\t1000000\t30000\t3000\n근로\t2000000\t15000\t1500",confirmed=true,sourceNote="fixture",businessRef=business.id)
        val a=args("tax_kind" to kind,"period" to p,"ledger_ref" to id,"rule_set_ref" to BizNationalTax.ruleFor(d))
        val expected=when(taskId) {
            "B003" -> mapOf("sum_confirmed_withheld" to 49500L,"withholding_rates_computed" to false)
            "B009" -> mapOf("basic_national_tax" to 40000000L,"combined_estimate" to 39410000L,"credit_eligibility_verified" to false)
            "B010" -> mapOf("original_basic_national_tax" to 6240000L,"revised_basic_national_tax" to 3240000L,"basic_tax_difference" to -3000000L,"refund_entitlement_verified" to false)
            else -> mapOf("basic_national_tax" to 3240000L,"national_balance_estimate" to 2550000L,"combined_estimate" to 2650000L)
        }
        expect(tool,record.copy(nationalTaxData=d),a,expected+("final_tax_calculated" to false)+("filing_verified" to false))
        reject(record.copy(nationalTaxData=d.copy(confirmed=false)),a)
    }

    private fun hiring() {
        val a=when(tool) {
            "candidate_intake" -> args("job_ref" to id,"application_refs" to refs)
            "candidate_summary","interview_pack" -> args("job_ref" to id,"candidate_refs" to refs)
            "hire_decision_record" -> args("decision_ref" to id,"candidate_refs" to refs)
            "onboarding_pack" -> args("candidate_ref" to id,"job_ref" to id)
            else -> error(tool)
        }
        if(taskId=="B110") {
            val d=BizApplicantData("재고관리","신입","직무교육","재고표 사용",confirmed=true)
            expect(tool,record.copy(applicantData=d),a,mapOf("completed_sections" to 4,"local_draft_available" to true,"submitted" to false))
            assertTrue(BizApplicant.draft(d).contains("지원 직무: 재고관리"))
            reject(record.copy(applicantData=d.copy(confirmed=false)),a)
            return
        }
        val d=BizHireData("재고관리","입출고 대조",listOf(BizHireRow("A-1","접수"),BizHireRow("A-2","면접 실시 기록","2027-01-10")))
        val r=record.copy(hireData=d)
        when(tool) {
            "interview_pack" -> expectText(tool,r,a,listOf("직무: 재고관리","실제 업무: 입출고 대조","공통 질문"))
            "onboarding_pack" -> expectText(tool,r,a,listOf("직무: 재고관리","근로계약","보험 요건"))
            else -> {
                val actual=expect(tool,r,a,mapOf("total" to 2,"interview_dates_recorded" to 1,"onboarding_dates_recorded" to 0))
                val stages=actual.getAsJsonObject("stages")
                assertEquals(1,stages.get("접수").asInt);assertEquals(1,stages.get("면접 실시 기록").asInt)
                assertFalse(actual.toString().contains("A-1"))
            }
        }
        reject(record,a)
    }

    private fun ads() {
        val d=BizAdData(channel="fixture",product="가상 상품",offer="10000원",landing="https://example.invalid/product",format="텍스트",rights="직접 제작",
            creative="가상 상품 안내",goal="조회",change="신규",targeting="서울",start="2027-01-01",end="2027-01-31",budget="20000",
            period=period,impressions="1000",clicks="50",conversions="10",spend="20000",revenue="100000",source="fixture",operationalPlan=bizAdPlanFixture(taskId))
        val r=record.copy(adData=d)
        val a=when(tool) {
            "creative_make" -> args("product_refs" to refs,"brief_ref" to id,"formats" to listOf(d.format))
            "creative_check" -> args("creative_refs" to refs,"rule_set_ref" to "user_provided")
            "campaign_prepare" -> args("channel_id" to d.channel,"change_kind" to d.change,"config_ref" to id,"budget_cap" to 20000,"currency" to "KRW")
            "campaign_status" -> args("campaign_ref" to id,"period" to period)
            "conversion_check" -> args("channel_id" to d.channel,"event_refs" to refs)
            else -> error(tool)
        }
        when(tool) {
            "creative_make" -> expectText(tool,r,a,listOf("가상 상품","10000원","https://example.invalid/product"))
            "creative_check" -> {
                expect(tool,r,a,mapOf("missing" to emptyList<String>()))
                expect(tool,r.copy(adData=d.copy(rights="")),a,mapOf("missing" to listOf("사용 권리 확인")))
            }
            "campaign_prepare" -> expect(tool,r,a,mapOf("channel" to "fixture","budget_cap_krw" to 20000,"targeting" to "서울"))
            else -> expect(tool,r,a,mapOf("ctr_percent" to "5.00","cpc_krw" to "400.00","cpa_krw" to "2000.00","roas_percent" to "500.00"))
        }
        reject(record,a)
    }

    private fun adSpecialized(){
        val p=requireNotNull(bizAdPlanFixture(taskId))
        val d=BizAdData(channel="fixture",goal="검토",change="변경",targeting="fixture",creative="fixture",
            start="2027-01-01",end="2027-01-31",budget="20000",operationalPlan=p)
        val a=args("channel_id" to d.channel,"change_kind" to d.change,"config_ref" to id,"budget_cap" to 20000,"currency" to "KRW")
        val r=record.copy(adData=d)
        val result=expect(tool,r,a,mapOf("budget_cap_krw" to 20000)).getAsJsonObject("specialized_plan")
        assertFalse(result.get("provider_validated").asBoolean);assertFalse(result.get("executed").asBoolean)
        assertEquals(taskId,result.get("task_id").asString)
        fun check(key:String,value:Any){assertEquals(key,gson.toJsonTree(value),result.get(key))}
        val invalid=when(taskId){
            "B115"->{check("scheduled_days",2);check("allocated_krw",12000);check("unallocated_krw",8000);p.copy(rows="2027-02-01|5000")}
            "B117"->{check("product_count",2);check("allocated_krw",12000);p.copy(rows="A|999|5000")}
            "B118"->{check("audience_group_count",2);check("eligible_count",70);check("excluded_count",80);check("audience_uploaded",false);p.copy(rows="A|100|110|예")}
            "B124"->{check("creative_count",2);check("published",false);assertEquals("가상 상품 1000원 · 무료 배송",result.getAsJsonArray("creatives")[0].asJsonObject.get("body").asString);p.copy(allowedRows="1|1")}
            "B116"->{check("keyword_count",2);check("allocated_krw",15000);check("unallocated_krw",5000);p.copy(rows="A\t100\t21000")}
            "B121"->{check("changed_count",2)
                val rows=result.getAsJsonArray("changes")
                assertEquals(50,rows[0].asJsonObject.get("delta_krw").asInt)
                assertEquals("-50.00",rows[1].asJsonObject.get("delta_percent").asString)
                p.copy(rows="kw1\t100\t20100")}
            "B122"->{check("selected_regions",listOf("서울 강서구"));check("excluded_regions",listOf("서울 양천구"));p.copy(rows="부산")}
            "B123"->{check("slot_count",2);check("weekly_minutes",330);p.copy(rows="월\t08:00\t10:00")}
            else->{check("history_spend_krw",16400);check("history_conversions",12);check("history_cpa_krw","1366.67")
                check("at_or_below_target_count",1);check("insufficient_data_count",1);check("budget_divided_by_target_cpa",10)
                check("forecast",false);check("automatic_optimization",false)
                val compare=result.getAsJsonArray("comparisons")
                assertEquals("at_or_below_target",compare[0].asJsonObject.get("comparison").asString)
                assertEquals("above_target",compare[1].asJsonObject.get("comparison").asString)
                assertEquals("insufficient_data",compare[2].asJsonObject.get("comparison").asString)
                p.copy(rows="A\t10\t11\t1\t10")}
        }
        reject(r.copy(adData=d.copy(operationalPlan=invalid)),a)
        reject(r.copy(adData=d.copy(operationalPlan=p.copy(confirmed=false))),a)
        reject(r.copy(adData=d.copy(operationalPlan=null)),a)
    }
    private fun humanEvent(){
        val date="2026-01-01"
        val event=BizHumanEvent(businessRef=business.id,kind=BizHumanEvents.kinds(taskId).first(),date=date,
            actor="fixture 담당",note="비공개 가상 기록",evidence=mapOf(e.id to e.sha256))
        val r=record.copy(humanEvents=listOf(event))
        val a=args("record_kind" to event.id,"actor_ref" to "user_recorded","observed_at" to date,"evidence_refs" to listOf(e.id))
        val data=expect(tool,r,a,mapOf("record_ref" to event.id,"kind" to event.kind,"date" to date,"evidence_count" to 1,"user_recorded" to true,"externally_verified" to false))
        assertFalse(data.toString().contains(event.note))
        reject(r,a,c=context.copy(evidence=emptyList()))
        reject(r,args("record_kind" to event.id,"actor_ref" to "user_recorded","observed_at" to "2026-01-02","evidence_refs" to listOf(e.id)),"blocked")
    }
    private fun receiptIntegrity(){
        val r=record.copy(draft="fixture draft")
        val a=if(tool=="portal_status")args("portal_id" to "local_receipts","external_action_ref" to id)
            else args("payment_ref" to id)
        val state=if(tool=="portal_status")"접수 확인" else "납부 영수증 확인"
        reject(r,a)
        val saved=BizReceipts.append(r,context,state,"fixture 기관","private-receipt-ref","2026-01-01",e.id)
        val data=expect(tool,saved,a,mapOf("record_count" to 1,"matching_attachment_count" to 1,"matching_draft_count" to 1,
            "agency_verified" to false,"payment_verified" to false,"external_status" to "unknown"))
        assertEquals(1,data.getAsJsonObject("user_reported_counts").get(state).asInt)
        assertFalse(data.toString().contains("private-receipt-ref"))
        expect(tool,saved.copy(draft="changed"),a,mapOf("matching_draft_count" to 0))
        expect(tool,saved,a,mapOf("matching_attachment_count" to 0,"missing_or_changed_attachment_count" to 1),context.copy(evidence=emptyList()))
        reject(saved,a,"blocked",context.copy(profile=null))
    }

    private fun safety() {
        val d=BizSafetyData("2027-01-02","fixture 현장",listOf(
            BizSafetyItem(id="one",area="통로",question="통로 점검",status="개선필요",severity="5",likelihood="2"),
            BizSafetyItem(id="two",area="창고",question="기록 점검",status="이상 없음 기록",severity="1",likelihood="1")))
        val a=when(tool) {
            "site_plan" -> args("site_ref" to id,"activity_kind" to "internal_observation","rule_set_ref" to "user_provided")
            "inspection_review" -> args("plan_ref" to id,"observation_refs" to refs)
            "corrective_plan" -> args("finding_refs" to refs,"assessment_ref" to id)
            "corrective_verify" -> args("corrective_ref" to id,"observation_refs" to refs)
            "risk_assess" -> args("hazard_refs" to refs,"rule_set_ref" to "user_provided","method_ref" to "user_matrix_5x5")
            "safety_metrics" -> args("site_ref" to id,"record_refs" to refs,"period" to d.date)
            else -> error(tool)
        }
        expect(tool,record.copy(safetyData=d),a,mapOf("items" to 2,"needs_action" to 1,"action_details_missing" to 1,"no_issue_reported" to 1,"user_verification_recorded" to 0,"manual_scores_entered" to 2))
        reject(record.copy(safetyData=d.copy(entries=listOf(d.entries.first().copy(status="조치확인 기록")))),a)
    }

    private fun actionPlan() {
        when(tool) {
            "payment_prepare" -> {
                val p=BizPaymentPlan(e.id,"가상 수취처","120000","2027-01-10",true)
                val a=args("bill_ref" to e.id,"payment_kind" to BizActionPreparation.paymentKind(t))
                expect(tool,record.copy(actionPlans=BizActionPlans(payment=p)),a,mapOf("amount_krw" to 120000L,"due_date" to "2027-01-10","paid" to false,"bank_or_agency_verified" to false))
                reject(record.copy(actionPlans=BizActionPlans(payment=p.copy(confirmed=false))),a)
            }
            "message_prepare" -> {
                val p=BizMessagePlan("sms","가상 수신자","일정 안내","일정 확인 요청",true)
                val a=args("recipient_refs" to refs,"content_ref" to id,"channel" to "sms")
                expect(tool,record.copy(actionPlans=BizActionPlans(message=p)),a,mapOf("recipient_count" to 1,"content_length" to 8,"sent" to false,"recipient_address_verified" to false))
                reject(record.copy(actionPlans=BizActionPlans(message=p.copy(confirmed=false))),a)
            }
            "appointment_prepare" -> {
                val p=BizAppointmentPlan("가상 일정","2027-01-10","09:00","10:30","가상 장소",2,true)
                val a=args("slot_ref" to id,"participant_refs" to refs,"appointment_kind" to taskId)
                expect(tool,record.copy(actionPlans=BizActionPlans(appointment=p)),a,mapOf("duration_minutes" to 90L,"participant_count" to 2,"booked" to false,"slot_availability_verified" to false))
                reject(record.copy(actionPlans=BizActionPlans(appointment=p.copy(end="08:00"))),a)
            }
            else -> error(tool)
        }
    }

    private fun legal() {
        val spec=requireNotNull(BizLegalPreparation.spec(taskId))
        val values=spec.fields.mapIndexed { i,k -> k to "가상 사실 ${i+1}" }.toMap()
        val initial=BizLegalPreparationData(business.id,values,mapOf(e.id to e.sha256))
        val d=BizLegalPreparation.acknowledge(t,record,context,initial)
        val a=when(tool) {
            "legal_document_data" -> args("facts_ref" to id,"document_kind" to taskId,"rule_set_ref" to BizTools.researchRuleRef)
            "insurance_data" -> args("worker_data_ref" to id,"event_kind" to taskId,"rule_set_ref" to BizTools.researchRuleRef)
            "tax_return_data" -> args("tax_kind" to taskId,"calculation_ref" to "none","record_refs" to refs)
            else -> error(tool)
        }
        expect(tool,record.copy(legalPreparation=d),a,mapOf("task_id" to taskId,"reviewed_fields" to spec.fields.size,"attachment_count" to 1,"issued" to false,"submitted" to false,"legal_requirements_verified" to false))
        val draft=BizLegalPreparation.draft(t,record,context,d)
        assertTrue(draft.contains(spec.title));assertTrue(draft.contains(e.sha256))
        values.forEach { (k,v) -> assertTrue(draft.contains(k+"\n"+v)) }
        reject(record.copy(legalPreparation=d),a,c=context.copy(evidence=emptyList()))
    }

    private fun dossier() {
        val values=BizDossier.fields(t).mapIndexed { i,k -> k to "가상 자료 ${i+1}" }.toMap()
        val initial=BizDossierData(values,mapOf(e.id to e.sha256))
        val d=initial.copy(confirmedDigest=BizDossier.digest(initial))
        val a=if(tool=="registry_data")args("corporation_ref" to business.id,"change_kind" to taskId,"rule_set_ref" to BizTools.researchRuleRef,"evidence_refs" to listOf(e.id))
            else args("partner_ref" to id,"brief_ref" to id,"contract_ref" to e.id)
        val r=record.copy(dossierData=d)
        expect(tool,r,a,mapOf("field_count" to values.size,"attachment_count" to 1,"input_confirmed" to true,"submitted" to false,"legal_requirements_verified" to false))
        val exported=JsonParser.parseString(BizDossier.export(t,r,context,d)).asJsonObject
        assertEquals(gson.toJsonTree(values),exported.get("user_recorded_fields"))
        assertFalse(exported.get("official_submission").asBoolean)
        reject(r,a,c=context.copy(evidence=emptyList()))
    }

    private fun registry(){
        val d=requireNotNull(bizRegistryFixture(t,record,e))
        val r=record.copy(dossierData=d)
        val a=args("corporation_ref" to business.id,"change_kind" to taskId,"rule_set_ref" to BizTools.researchRuleRef,"evidence_refs" to listOf(e.id))
        val expected:Map<String,Any> = when(taskId){
            "B056"->mapOf("subscribed_won" to 3000000L,"paid_won" to 3000000L,"unpaid_won" to 0L,"amounts_match" to true)
            "B057"->mapOf("changed_count" to 1,"added_count" to 0,"removed_count" to 0)
            "B058"->mapOf("changed_count" to 1,"added_count" to 1,"removed_count" to 1)
            "B059"->mapOf("changed_count" to 1,"added_count" to 1,"removed_count" to 0)
            "B060"->mapOf("before_won" to 3000000L,"after_won" to 3500000L,"change_won" to 500000L,"decrease_won" to 500000L)
            "B061"->mapOf("changed_count" to 0,"added_count" to 1,"removed_count" to 1)
            "B062"->mapOf("assets_won" to 6000000L,"liabilities_won" to 7000000L,"net_won" to -1000000L,"shortfall_won" to 1000000L,"liquidation_completed" to false)
            else->error(taskId)
        }
        expect(tool,r,a,expected+mapOf("submitted" to false,"legal_requirements_verified" to false,"registry_verified" to false))
        assertTrue(BizRegistryReconcile.current(t,r,context))
        assertTrue(BizRegistryReconcile.render(t,r,context,d).contains(t.name))
        val exported=JsonParser.parseString(BizDossier.export(t,r,context,d)).asJsonObject
        assertTrue(exported.get("registry_reconciliation").isJsonObject)
        val plan=requireNotNull(d.registryPlan)
        reject(r.copy(dossierData=d.copy(registryPlan=plan.copy(after="duplicate|1\nduplicate|2"))),a)
        reject(r,a,c=context.copy(evidence=emptyList()))
        reject(record,a)
        assertFalse(BizRegistryReconcile.current(t,r.copy(dossierData=d.copy(registryPlan=plan.copy(caseRef="other"))),context))
        if(taskId=="B056"){
            val incomplete=d.copy(registryPlan=plan.copy(after="A|1000000"))
            val mismatched=r.copy(dossierData=incomplete.copy(confirmedDigest=BizDossier.digest(incomplete)))
            expect(tool,mismatched,a,mapOf("unpaid_won" to 2000000L,"amounts_match" to false))
            assertFalse(BizRegistryReconcile.current(t,mismatched,context))
        }
    }

    private fun procedure(){
        val d=requireNotNull(bizProcedureFixture(t,record,e))
        val r=record.copy(procedureData=d,values=t.inputs.associateWith{"fixture 확인"},draft="fixture 내부 문서")
        val a=when(tool){
            "tax_return_data"->args("tax_kind" to taskId,"calculation_ref" to "none","record_refs" to refs)
            "document_validate"->args("document_ref" to id,"rule_set_ref" to BizTools.researchRuleRef)
            "employment_docs"->args("worker_data_ref" to id,"document_kind" to taskId,"rule_set_ref" to BizTools.researchRuleRef)
            "permit_data"->args("requirements_ref" to BizTools.researchRuleRef,"record_refs" to refs,"permit_kind" to taskId)
            "immigration_data"->args("subject_ref" to id,"event_kind" to taskId,"rule_set_ref" to BizTools.researchRuleRef,"evidence_refs" to listOf(e.id))
            else->error(tool)
        }
        val expected:Map<String,Any> = when(taskId){
            "B027"->mapOf("line_count" to 2,"mismatch_count" to 0,"amounts_match" to true)
            "B028"->mapOf("expected_count" to 1,"matched_count" to 1,"missing_count" to 0,"packet_matches" to true)
            "B030"->mapOf("matched_count" to 1,"days_until_user_deadline" to 8L,"statutory_deadline_verified" to false)
            "B031"->mapOf("followup_count" to 3,"open_count" to 2,"overdue_count" to 1,"closure_verified" to false)
            "B079"->mapOf("response_count" to 1,"matched_count" to 1,"days_until_user_deadline" to 8L,"agency_response_accepted" to false)
            "B081"->mapOf("changed_count" to 1,"days_until_recorded_expiry" to 8L,"renewed" to false)
            "B085"->mapOf("schema_count" to 2,"filled_count" to 1,"missing_count" to 0,"fields_match" to true)
            "B087"->mapOf("matched_count" to 1,"days_until_recorded_expiry" to 8L,"extension_approved" to false)
            "B088"->mapOf("matched_count" to 1,"changed_count" to 1,"eligibility_verified" to false)
            "B089"->mapOf("matched_count" to 1,"changed_count" to 1,"days_until_planned_change" to 8L,"change_approved" to false)
            "B041"->mapOf("added_count" to 1,"removed_count" to 1,"changed_count" to 1,"worker_consent_verified" to false)
            else->error(taskId)
        }
        expect(tool,r,a,expected+mapOf("submitted" to false,"official_verified" to false))
        assertTrue(BizProcedureOps.current(t,r,context))
        assertTrue(BizProcedureOps.render(t,r,context).contains(BizProcedureOps.spec(taskId).title))
        reject(r.copy(procedureData=d.copy(rows="changed")),a)
        reject(r,a,c=context.copy(evidence=emptyList()))
        reject(record,a)
        if(taskId in setOf("B079","B085","B087","B088","B089")){
            val different=when(taskId){
                "B079"->d.copy(rows="보완1|답변|없는 파일")
                "B085"->d.copy(comparison="B|값")
                "B087"->d.copy(rows="구비자료|없는 파일")
                else->d.copy(comparison="구비자료|없는 파일")
            }
            val changed=r.copy(procedureData=different.copy(digest=BizProcedureOps.digest(t,r,different)))
            expect(tool,changed,a,if(taskId=="B085")mapOf("missing_count" to 1,"fields_match" to false)else mapOf("missing_count" to 1,"packet_matches" to false))
            assertFalse(BizProcedureOps.current(t,changed,context))
        }
        if(taskId in setOf("B027","B028","B030")){
            val different=d.copy(rows=when(taskId){"B027"->"A|1000|2000";"B028"->"최종신고서|없는 파일";else->"소명자료|없는 파일"})
            val changed=r.copy(procedureData=different.copy(digest=BizProcedureOps.digest(t,r,different)))
            expect(tool,changed,a,if(taskId=="B027")mapOf("mismatch_count" to 1,"amounts_match" to false)else mapOf("missing_count" to 1,"packet_matches" to false))
            assertFalse(BizProcedureOps.current(t,changed,context))
        }
    }

    /** Local acknowledgement only, with a separate check for missing collection evidence. */
    private fun handoff() {
        val items=prep.filter { it.taskId==taskId }
        assertTrue(items.isNotEmpty())
        val r=record.copy(values=t.inputs.associateWith { "fixture 확인" },adData=bizAdCampaignFixture(taskId),dossierData=bizRegistryFixture(t,record,e),procedureData=bizProcedureFixture(t,record,e))
        val initial=r.copy(draft=BizTools.draft(t,r))
        val c=context.copy(collectionItems=items)
        val marked=initial.copy(collection=items.associate { item ->
            item.inputId to BizCollection.mark(item,initial,business,c.evidence,emptyList(),"직접 확인","","fixture 확인")
        })
        val reviewed=marked.copy(draftReview=BizReview.acknowledge(t,marked,c))
        val a=args("portal_id" to taskId,"document_refs" to refs,"action_kind" to "manual_submission")
        expect(tool,reviewed,a,mapOf("manual_preparation_ready" to true,"collection_user_confirmed" to items.size,"official_payload_generated" to false,"official_screen_review_verified" to false,"authentication_verified" to false,"submitted" to false),c)
        expect(tool,reviewed.copy(collection=null),a,mapOf("manual_preparation_ready" to false,"collection_user_confirmed" to 0,"submitted" to false),c)
        if(taskId in BizAdOperationalPlan.tasks){
            val unset=reviewed.copy(adData=null)
            val reReviewed=unset.copy(draftReview=BizReview.acknowledge(t,unset,c))
            expect(tool,reReviewed,a,mapOf("manual_preparation_ready" to false,"specialized_preparation_ready" to false),c)
        }
    }

    private fun payrollReview() {
        val rule=BizPayrollReviewTools.rule
        when(scenario) {
            "leave-estimate" -> {
                val d=BizLeaveReviewData(BizLeaveReview.modes[2],"3","0","4.5","2.5","100001",true,period)
                val a=args("worker_data_ref" to id,"period" to period,"rule_set_ref" to rule)
                expect(tool,record.copy(leaveReview=d),a,mapOf("estimate_won" to 250003L,"legally_verified" to false,"payment_verified" to false))
                reject(record,a)
            }
            "insurance-estimate" -> {
                val d=BizInsuranceReviewData(period,"2000000","2000000","적용","2000000","2000000","0.25","2000000","0.7",true)
                val a=args("worker_data_ref" to id,"event_kind" to "premium_estimate","rule_set_ref" to rule)
                expect(tool,record.copy(insuranceReview=d),a,mapOf("employee_total" to 201894L,"payment_verified" to false))
                reject(record,a)
            }
            "severance-estimate" -> {
                val d=BizRetirementReviewData("365","90","9000000","95000",true)
                val a=args("worker_data_ref" to id,"wage_refs" to refs,"rule_set_ref" to rule)
                expect(tool,record.copy(retirementReview=d),a,mapOf("estimate_won" to 3000000L,"legally_verified" to false,"payment_verified" to false))
                reject(record,a)
            }
        }
    }

    private fun hireDraft() {
        val values=mapOf("매장 공개 명칭" to "가상 매장","직무" to "재고관리","실제 담당업무" to "입출고 대조","채용 인원" to "2",
            "근무지" to "서울","고용 형태" to "정규","근무시간·휴게시간" to "09:00~18:00 휴게 1시간","급여·지급조건" to "월 300만원",
            "지원 방법(공개용)" to "공식 접수","채용기간" to "2027-01","게시 채널" to "가상 채널")
        val r=record.copy(values=values)
        val a=if(tool=="hire_plan")args("position_ref" to id,"headcount" to 2,"rule_set_ref" to "user_provided")
            else args("job_plan_ref" to id,"channel_id" to "가상 채널")
        if(tool=="hire_plan") {
            val result=expect(tool,r,a,mapOf("headcount" to 2,"plan_ref" to id))
            assertEquals("재고관리",result.getAsJsonObject("fields").get("직무").asString)
        } else expectText(tool,r,a,listOf("채용 인원: 2","직무: 재고관리","게시 채널: 가상 채널"))
        reject(r.copy(values=values-"채용 인원"),a)
    }

    private fun surveyForm() {
        val references=gson.fromJson(File(dir,"references.json").readText(),BizReferences::class.java)
        val fields:Map<String,List<BizFormField>> = gson.fromJson(File(dir,"form_fields.json").readText(),object:TypeToken<Map<String,List<BizFormField>>>(){}.type)
        val forms=BizFormDraft.eligible(taskId,references,fields).map { f -> BizFormSpec(references.sources.getValue(f),fields.getValue(f)) }
        assertTrue("No actual survey form for "+taskId,forms.isNotEmpty())
        val first=forms.first().fields.first()
        val r=record.copy(formInputs=mapOf(first.id to "fixture 값"))
        val a=when(tool) {
            "tax_return_data" -> args("tax_kind" to taskId,"calculation_ref" to "none","record_refs" to refs)
            "insurance_data" -> args("worker_data_ref" to id,"event_kind" to taskId,"rule_set_ref" to BizTools.researchRuleRef)
            "employment_docs" -> args("worker_data_ref" to id,"document_kind" to taskId,"rule_set_ref" to BizTools.researchRuleRef)
            "legal_document_data" -> args("facts_ref" to id,"document_kind" to taskId,"rule_set_ref" to BizTools.researchRuleRef)
            "permit_check" -> args("profile_ref" to business.id,"permit_kind" to taskId,"rule_set_ref" to BizTools.researchRuleRef)
            "permit_data" -> args("requirements_ref" to BizTools.researchRuleRef,"record_refs" to refs,"permit_kind" to taskId)
            "immigration_data" -> args("subject_ref" to id,"event_kind" to taskId,"rule_set_ref" to BizTools.researchRuleRef,"evidence_refs" to listOf(e.id))
            else -> error(tool)
        }
        val c=context.copy(formSpecs=forms)
        val scope=if(tool=="tax_return_data")mapOf("calculation_verified" to false,"submitted" to false) else mapOf("agency_verified" to false)
        val result=expect(tool,r,a,mapOf("task_id" to taskId,"official_payload_generated" to false)+scope,c)
        val summary=result.getAsJsonArray("related_forms")
        assertEquals(forms.size,summary.size())
        val row=summary[0].asJsonObject
        assertEquals(forms.first().fields.size,row.get("candidate_fields").asInt)
        assertEquals(1,row.get("populated_fields").asInt)
        assertFalse(row.get("official_requiredness_verified").asBoolean)
        reject(r,a,c=context)
    }
    private fun workerRecord() {
        val row=when(taskId) {
            "B036" -> listOf("E1","2027-01-01","2000000","2400","정규","건강보험")
            "B037" -> listOf("E1","2026-01-01","2027-01-01","자진퇴사","1000000","고용보험")
            "B038" -> listOf("E1","2027-01-01","100","200","300","300","없음")
            "B040" -> listOf("E1","2027-01-01","무기","재고관리","서울","3000000","월","2400","09~18","주말","월말 계좌")
            "B043" -> listOf("E1","2027-01-01","2000000","2500000","변경","건강보험")
            "B044" -> listOf("E1","2026-01-01","2026-12-31","24000000","1200000","24000000","건강보험")
            "B045" -> listOf("E1","2026-01-01","2027-01-01","2026-10-01","2026-12-31","9000000","해당 없음","직접 확인")
            else -> error(taskId)
        }
        val x=BizWorkerTable(BizWorkerRecords.columns(taskId),listOf(row),"fixture",business.id,true)
        val a=when(tool) {
            "worker_record" -> args("worker_refs" to refs,"source_refs" to refs)
            "insurance_data" -> args("worker_data_ref" to id,"event_kind" to taskId,"rule_set_ref" to BizTools.researchRuleRef)
            "employment_docs" -> args("worker_data_ref" to id,"document_kind" to taskId,"rule_set_ref" to BizTools.researchRuleRef)
            else -> error(tool)
        }
        val v=expect(tool,record.copy(workerTable=x),a,mapOf("row_count" to 1,"user_confirmed" to true,"legal_requirements_verified" to false,"submitted" to false))
        if(taskId=="B038") {assertEquals(1,v.get("employee_amount_mismatch_rows").asInt);assertEquals(0,v.get("employer_amount_mismatch_rows").asInt)}
        assertFalse(v.toString().contains("E1"))
        reject(record.copy(workerTable=x.copy(rows=listOf(row,row))),a)
    }

    private fun timeline() {
        val d=BizTimelineData(e.id,listOf(
            BizFactEvent("late","2027-01-15","상대방 주장","쟁점","가상 주장"),
            BizFactEvent("early","2027-01-01","직접 관찰 기록","쟁점","가상 관찰",listOf(e.id))))
        val a=if(tool=="dispute_facts")args("notice_ref" to e.id,"evidence_refs" to listOf(e.id),"dispute_kind" to taskId)
            else args("incident_ref" to id,"evidence_refs" to listOf(e.id),"rule_set_ref" to "user_provided")
        val result=expect(tool,record.copy(timelineData=d),a,mapOf("event_count" to 2,"first_date" to "2027-01-01","last_date" to "2027-01-15","without_evidence_count" to 1,"linked_attachment_count" to 1,"facts_independently_verified" to false))
        assertFalse(result.toString().contains("가상 주장"))
        reject(record.copy(timelineData=d),a,c=context.copy(evidence=emptyList()))
    }

    private fun measurementTraining() {
        val d=BizSafetyRecordsData(measurements=BizSafetyRecords.measurementHeader+"\nM1\t12\tunit\t10\tunit\tfixture\t"+e.id+"\nM2\t8\tunit\t10\tunit\tfixture\t",
            trainingDate="2027-01-02",start="09:00",end="10:00",language="ko",topic="가상 교육",trainerAlias="담당자",hazardNotes="사용자 확인 기록",attendance=BizSafetyRecords.attendanceHeader+"\nA1\t60\t참석\nA2\t30\t부분참석",confirmedSession=true)
        val a=when(tool) {
            "measurement_review" -> args("measurement_refs" to refs,"rule_set_ref" to "user_provided")
            "training_prepare" -> args("plan_ref" to id,"hazard_refs" to refs,"language" to "ko")
            "training_record" -> args("plan_ref" to id,"attendance_refs" to refs,"observation_refs" to refs)
            else -> error(tool)
        }
        val expected=when(tool) {
            "measurement_review" -> mapOf("count" to 2,"over" to 1,"under" to 1,"equal" to 0,"standard_verified" to false)
            "training_record" -> mapOf("duration_minutes" to 60L,"row_count" to 2,"attendance_counts" to mapOf("참석" to 1,"부분참석" to 1,"불참" to 0,"미확인" to 0),"completion_verified" to false)
            else -> mapOf("duration_minutes" to 60L,"language" to "ko","completion_verified" to false)
        }
        expect(tool,record.copy(safetyRecords=d),a,expected)
        reject(record,a)
    }

    private fun occupational() {
        val h=BizHealthAggregate("30","20","10","5","2027-01-02",e.id,e.sha256,true)
        val ergo=BizErgoData("2027-01-02","480",listOf(BizErgoRow("공정 A","90","125","2.5")),"10","5",true)
        val d=BizOccupationalData(h,ergo)
        val a=when(tool) {
            "health_exam_plan" -> args("exposure_refs" to refs,"worker_refs" to refs,"rule_set_ref" to "user_provided")
            "health_work_action" -> args("restricted_result_ref" to e.id,"worker_refs" to refs,"action_kind" to taskId)
            else -> args("observation_refs" to refs,"survey_refs" to refs,"rule_set_ref" to "user_provided")
        }
        val expected=if(tool=="ergonomic_review")mapOf("observation_minutes" to 90,"repetitions" to 125L,"largest_recorded_load_kg" to "2.5","legal_risk_assessment_verified" to false)
            else mapOf("not_attended" to 10,"followup_open" to 5,"individual_data_processed" to false,"professional_assessment_verified" to false)
        expect(tool,record.copy(occupationalData=d),a,expected)
        reject(record,a)
    }

    private fun storeCompare() {
        val expected=BizStoreExpected("가상 매장","가상 도로 1","")
        val match=BizStoreAudit.compare(expected,BizPublicStore("가상 매장","가상 도로 2","소매"),business.id,123L)
        val r=record.copy(storeData=BizStoreData(expected,match))
        val a=if(tool=="store_audit")args("store_refs" to refs,"channel_ids" to listOf(BizStoreAudit.channel))
            else args("store_ref" to id,"change_ref" to id,"channel_id" to BizStoreAudit.channel)
        expect(tool,r,a,mapOf("field_states" to mapOf("name" to "same","road_address" to "different","category" to "unknown"),"different_fields" to listOf("road_address"),"ownership_verified" to false,"updated" to false))
        reject(r,a,c=context.copy(profile=null))
    }

    private fun msdsLabel() {
        when(tool) {
            "msds_index" -> {
                val data=BizMsdsCaseData(index=BizMsdsIndex("가상 제품","64-17-5","가상 공급자","2026-12-01",e.id,e.sha256,confirmed=true))
                val a=args("product_refs" to refs,"source_refs" to listOf(e.id))
                val r=record.copy(msdsData=data)
                expect(tool,r,a,mapOf("cas" to "64-17-5","original_ref" to e.id,"supplier_authenticity_verified" to false))
                reject(r,a,c=context.copy(evidence=emptyList()))
            }
            "msds_compare" -> {
                val new=e.copy(id="new",sha256="b".repeat(64))
                val c=context.copy(evidence=listOf(e,new))
                val diff=BizMsdsTools.recordDiff(record,c,e.id,new.id,BizPdfTextDiff(listOf("old"),listOf("new"),2,2,false))
                val r=record.copy(msdsData=BizMsdsCaseData(diff=diff))
                val a=args("msds_refs" to listOf(e.id,new.id))
                expect(tool,r,a,mapOf("old_line_count" to 2,"new_line_count" to 2,"removed_candidates" to 1,"added_candidates" to 1,"hazard_change_verified" to false),c)
                reject(r,a,c=context)
            }
            "safety_label" -> {
                val d=BizSafetyLabelData("가상 표지","가상 문구",e.id,e.sha256,true)
                val a=args("source_refs" to listOf(e.id),"rule_set_ref" to BizTools.researchRuleRef,"label_kind" to taskId)
                expect(tool,record.copy(safetyLabelData=d),a,mapOf("text_length" to 5,"user_confirmed" to true,"official_label_verified" to false,"ready_for_workplace_use" to false))
                reject(record.copy(safetyLabelData=d),a,c=context.copy(evidence=emptyList()))
            }
        }
    }

    private fun evidencePack() {
        val a=args("notice_ref" to e.id,"record_refs" to listOf(e.id))
        expect(tool,record,a,mapOf("attachment_count" to 1,"total_bytes" to 42L,"notice_included" to true,"exported" to false,"submitted" to false))
        reject(record,a,"blocked",context.copy(evidence=emptyList()))
    }

    private fun translationRecord() {
        val d=BizTranslationData(e.id,e.sha256,"en","가상 문장 1\n가상 문장 2","Fixture line 1\nFixture line 2",true)
        val a=args("source_document_ref" to e.id,"language" to "en","output_kind" to if(taskId=="B156")"voice_review" else "text_review")
        expect(tool,record.copy(translationData=d),a,mapOf("source_lines" to 2,"translation_available" to true,"user_reviewed" to true,"certified_translation" to false,"voice_delivered" to false))
        reject(record.copy(translationData=d),a,c=context.copy(evidence=emptyList()))
    }

    private fun calendarSlots() {
        val date="2027-01-10"
        val (start,end)=BizHiringHandoff.times(date,"09:00","11:00")
        val slots=BizCalendarSlots.free(start,end,30,listOf(BizCalendarSlot(start+1800000,start+3600000)))
        val d=BizCalendarSlotsData(date,"09:00","11:00",30,System.currentTimeMillis(),slots)
        val a=args("calendar_ref" to "device_calendar","period" to date)
        expect(tool,record.copy(calendarSlots=d),a,mapOf("slots" to listOf("09:00–09:30","10:00–10:30","10:30–11:00"),"provider_booking_verified" to false))
        reject(record.copy(calendarSlots=d.copy(checkedAt=1)),a)
    }

    private fun deductionRecord() {
        val accepted=BizDeductionItem("one",business.id,"소득공제 후보","가상 후보","100000","사용자 적용 확인","fixture",e.id,e.sha256)
        val pending=accepted.copy(id="two",amount="50000",disposition="미확인")
        val a=args("transaction_refs" to refs,"rule_set_ref" to BizDeductionReview.rule,"tax_kind" to taskId)
        val r=record.copy(deductionItems=listOf(accepted,pending))
        val result=expect(tool,r,a,mapOf("deduction_legality_verified" to false,"final_tax_calculated" to false,"submitted" to false))
        val item=result.getAsJsonArray("by_kind")[0].asJsonObject
        assertEquals(2,item.get("candidate_count").asInt);assertEquals(100000L,item.get("user_confirmed_amount").asLong);assertEquals(1,item.get("unconfirmed_or_changed_count").asInt)
        val stale=expect(tool,r,a,mapOf("deduction_legality_verified" to false),context.copy(evidence=emptyList())).getAsJsonArray("by_kind")[0].asJsonObject
        assertEquals(0L,stale.get("user_confirmed_amount").asLong);assertEquals(2,stale.get("unconfirmed_or_changed_count").asInt)
    }
}
