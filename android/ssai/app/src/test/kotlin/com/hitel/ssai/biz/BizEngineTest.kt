package com.hitel.ssai.biz
import com.google.gson.Gson
import com.google.gson.JsonParser
import org.junit.Assert.*
import org.junit.Test
import java.io.File

class BizEngineTest{
    private fun catalog():BizCatalog{
        val dir=listOf(File("src/main/assets/biz"),File("app/src/main/assets/biz")).first{it.isDirectory}
        val tasks=Gson().fromJson(File(dir,"catalog.json").readText(),Array<BizTask>::class.java).toList()
        val tools=JsonParser.parseString(File(dir,"tools.json").readText()).asJsonArray
            .map{it.asJsonObject}.associateBy{it.get("name").asString}
        return BizCatalog(tasks,tools)
    }
    @Test fun catalogIntegrity(){
        val c=catalog()
        assertEquals(163,c.tasks.size);assertEquals(91,c.tools.size)
        assertEquals(7,c.tasks.map{it.domain}.toSet().size)
        assertEquals(2543,c.tasks.sumOf{it.steps.size})
        assertTrue(c.tasks.all{it.inputs.isNotEmpty()})
        for(t in c.tasks){
            assertTrue(BizTools.available(t,c).all{it.asJsonObject.get("name").asString in BizTools.implemented})
            assertTrue(BizTools.available(t,c).all{it.asJsonObject.get("name").asString in t.allowed_tools})
        }
    }
    @Test fun officialExecutionRoutesNeverSubmitOrPay(){
        val c=catalog();val t=c.task("B016");val p=BizBusiness(id="business-a",name="사업장 A")
        val r=BizRecord("case-a",t.id,t.name,businessRef=p.id)
        val args=JsonParser.parseString("""{"case_ref":"case-a","action_ref":"case-a","approval_ref":"device_user_confirmation"}""").asJsonObject
        val portal=BizTools.invoke(t,r,"portal_execute",args,c,BizContext(p))
        assertEquals("needs_review",portal.get("status").asString)
        assertFalse(portal.get("live_execution").asBoolean)
        assertFalse(portal.getAsJsonObject("data").get("submitted_by_this_call").asBoolean)
        assertEquals("not_connected",portal.getAsJsonObject("data").get("provider_api").asString)
        assertEquals("official_portal",BizExecutionRoute.route(portal))
        val payment=BizTools.invoke(t,r,"payment_execute",args,c,BizContext(p))
        assertEquals("needs_review",payment.get("status").asString)
        assertFalse(payment.get("live_execution").asBoolean)
        assertFalse(payment.getAsJsonObject("data").get("paid_by_this_call").asBoolean)
        assertEquals("payment_review",BizExecutionRoute.route(payment))
        args.addProperty("approval_ref","forged")
        assertEquals("blocked",BizTools.invoke(t,r,"portal_execute",args,c,BizContext(p)).get("status").asString)
        assertEquals("blocked",BizTools.invoke(t,r,"payment_execute",args,c,BizContext(p)).get("status").asString)
    }
    @Test fun documentValidationAndClosureCheckCurrentCaseOnly(){
        val c=catalog();val t=c.task("B001")
        val p=BizBusiness(id="business-a",name="사업장 A")
        val r=BizRecord("case-a",t.id,t.name,t.inputs.associateWith{"확인됨"},draft="내부 검토 문서",businessRef=p.id)
        val ctx=BizContext(p)
        val args=JsonParser.parseString("""{"case_ref":"case-a","document_ref":"case-a","rule_set_ref":"local_research_20261231"}""").asJsonObject
        val v=BizTools.invoke(t,r,"document_validate",args,c,ctx)
        assertEquals("needs_review",v.get("status").asString)
        assertFalse(v.getAsJsonObject("data").get("official_validated").asBoolean)
        assertEquals(0,v.getAsJsonObject("data").getAsJsonArray("errors").size())
        assertEquals("needs_input",BizTools.invoke(t,r.copy(draft=""),"document_validate",args,c,ctx).get("status").asString)
        args.addProperty("document_ref","foreign")
        assertEquals("blocked",BizTools.invoke(t,r,"document_validate",args,c,ctx).get("status").asString)
        val close=JsonParser.parseString("""{"case_ref":"case-a","result_refs":["case-a"]}""").asJsonObject
        val result=BizTools.invoke(t,r,"case_close",close,c,ctx)
        assertEquals("blocked",result.get("status").asString)
        assertFalse(result.getAsJsonObject("data").get("closed").asBoolean)
        assertTrue(result.getAsJsonObject("data").getAsJsonArray("unmet_conditions").size()>0)
        assertEquals("blocked",BizTools.invoke(t,r.copy(taskId="B002"),"case_close",close,c,ctx).get("status").asString)
    }
    @Test fun missingInputsAndDraftContainOnlyGivenFacts(){
        val c=catalog();val t=c.task("B001");val a=t.inputs.first()
        val r=BizRecord("case-a",t.id,t.name,mapOf(a to "테스트 자료"))
        assertFalse(a in BizTools.missing(t,r))
        assertTrue(BizTools.draft(t,r).contains("테스트 자료"))
        assertTrue(BizTools.draft(t,r).contains("공식 서식/접수증 아님"))
    }
    @Test fun externalActionsAndCrossCaseBlocked(){
        val c=catalog();val t=c.task("B016");val r=BizRecord("case-a",t.id,t.name)
        val bad=JsonParser.parseString("""{"case_ref":"case-b","rule_set_ref":"","record_refs":[]}""").asJsonObject
        assertEquals("blocked",BizTools.invoke(t,r,"missing_fields",bad,c).get("status").asString)
        assertEquals("blocked",BizTools.invoke(t,r,"portal_execute",bad,c).get("status").asString)
        assertEquals("blocked",BizTools.invoke(t,r,"unknown",bad,c).get("status").asString)
    }
    @Test fun documentGenerationNeverCertifiesFiling(){
        val c=catalog();val t=c.task("B001");val r=BizRecord("case-a",t.id,t.name)
        val args=JsonParser.parseString("""{"case_ref":"case-a","form_ref":"internal_draft","data_ref":"case-a","attachment_refs":[]}""").asJsonObject
        val result=BizTools.invoke(t,r,"document_render",args,c)
        assertEquals("ok",result.get("status").asString)
        assertFalse(result.get("live_execution").asBoolean)
        args.addProperty("form_ref","official")
        assertEquals("blocked",BizTools.invoke(t,r,"document_render",args,c).get("status").asString)
    }
    @Test fun recruitmentDraftUsesUserFactsAndDoesNotPost(){
        val c=catalog();val t=c.task("B094")
        val values=t.inputs.associateWith{"확인한 조건"}+mapOf("채용 인원" to "2","게시 채널" to "테스트 채널")
        val r=BizRecord("case-a",t.id,t.name,values)
        val args=JsonParser.parseString("""{"case_ref":"case-a","job_plan_ref":"case-a","channel_id":"테스트 채널"}""").asJsonObject
        val result=BizTools.invoke(t,r,"hire_post_prepare",args,c)
        assertEquals("needs_review",result.get("status").asString)
        assertTrue(result.get("data").asString.contains("채용 인원: 2"))
        assertEquals("blocked",BizTools.invoke(t,r,"hire_post_apply",args,c).get("status").asString)
    }
    @Test fun localLedgerToolReturnsAggregatesOnly(){
        val c=catalog();val t=c.task("B001")
        val d=BizLocalData("2027-01",BizNumbers.taxHeader+"\nSECRET_ID\t2027-01-01\t매출\t1000\t100")
        val r=BizRecord("case-a",t.id,t.name,localData=d)
        val args=JsonParser.parseString("""{"case_ref":"case-a","source_refs":["case-a"],"period":"2027-01"}""").asJsonObject
        val result=BizTools.invoke(t,r,"tax_import",args,c)
        assertEquals("needs_review",result.get("status").asString)
        assertEquals(1100L,result.getAsJsonObject("data").get("sales_gross").asLong)
        assertFalse(result.toString().contains("SECRET_ID"))
        args.addProperty("case_ref","case-b")
        assertEquals("blocked",BizTools.invoke(t,r,"tax_import",args,c).get("status").asString)
    }
    @Test fun vatReturnToolIsScopedAndNeverClaimsFiling(){
        val c=catalog();val t=c.task("B007")
        val d=BizVatLedger.apply(BizVatLedger.summarize("2026-H2",BizVatLedger.header+"\nPRIVATE_SOURCE_ID\t2026-08-01\t매출\t10000\t1000\t0"))
        val r=BizRecord("case-a",t.id,t.name,vatData=d)
        val args=JsonParser.parseString("""{"case_ref":"case-a","tax_kind":"vat_general","calculation_ref":"case-a","record_refs":["case-a"]}""").asJsonObject
        assertTrue(BizTools.available(t,c).any{it.asJsonObject.get("name").asString=="tax_return_data"})
        val result=BizTools.invoke(t,r,"tax_return_data",args,c)
        assertEquals("needs_review",result.get("status").asString)
        assertFalse(result.getAsJsonObject("data").get("official_electronic_return").asBoolean)
        assertFalse(result.toString().contains("PRIVATE_SOURCE_ID"))
        args.addProperty("calculation_ref","case-b")
        assertEquals("blocked",BizTools.invoke(t,r,"tax_return_data",args,c).get("status").asString)
    }
    @Test fun commonContextScopeAndDates(){
        val c=catalog();val t=c.task("B001")
        val p=BizBusiness(id="business-a",name="사업장 A")
        val r=BizRecord("case-a",t.id,t.name,businessRef=p.id,
            deadlines=listOf(BizDeadline("d","제출 예정","2028-02-29","사용자")))
        val e=BizEvidence("e","case-b","secret","증빙",123,"hash")
        val ctx=BizContext(p,listOf(e))
        fun json(x:String)=JsonParser.parseString(x).asJsonObject
        val profile=json("""{"business_ref":"business-a","requested_fields":["name"]}""")
        assertEquals("needs_review",BizCommon.invoke(r,"profile_read",profile,ctx).first)
        profile.addProperty("business_ref","business-b")
        assertEquals("blocked",BizCommon.invoke(r,"profile_read",profile,ctx).first)
        assertEquals("blocked",BizCommon.invoke(r,"evidence_ingest",json("""{"case_ref":"case-a","file_refs":["e"],"evidence_kind":"증빙"}"""),ctx).first)
        assertTrue(BizCommon.validDate("2028-02-29"))
        assertFalse(BizCommon.validDate("2027-02-29"))
        assertEquals("needs_review",BizCommon.invoke(r,"deadline_plan",json("""{"case_ref":"case-a","rule_set_ref":"user_provided","event_ref":"d"}"""),ctx).first)
    }
    @Test fun safetyRecordsNeverCertifyCompliance(){
        val c=catalog();val t=c.task("B128")
        val item=BizSafetyItem(area="A",question="내부 관찰",status="개선필요",severity="5",likelihood="2")
        val data=BizSafetyData("2027-01-01","site",listOf(item))
        val ctx=BizContext()
        assertEquals(1,BizSafety.metrics(data)["needs_action"])
        assertEquals(1,BizSafety.metrics(data)["action_details_missing"])
        assertTrue(BizSafety.report(data,ctx,"case-a").contains("= 10"))
        assertTrue(BizSafety.report(data,ctx,"case-a").contains("법정 점검 증명서 아님"))
        val closed=data.copy(entries=listOf(item.copy(status="조치확인 기록")))
        assertTrue(runCatching{BizSafety.check(closed,emptyList(),"case-a")}.isFailure)
        val foreign=data.copy(entries=listOf(item.copy(evidenceRef="e")))
        assertTrue(runCatching{BizSafety.check(foreign,listOf(BizEvidence("e","case-b","x","증빙",1,"hash")),"case-a")}.isFailure)
        assertTrue(BizSafety.enabled(t))
    }
    @Test fun adMetricsAndNoExternalExecution(){
        val c=catalog();val t=c.task("B125")
        val data=BizAdData(channel="test",period="2027-01",source="내부 집계",impressions="1000",clicks="50",conversions="10",spend="20000",revenue="100000",
            goal="테스트",change="신규",targeting="지역",creative="확인 문구",start="2027-01-01",end="2027-01-31",budget="20000",
            operationalPlan=BizAdPlanData("fixture-group","A\t1000\t50\t10\t20000",targetCpa="2000",source="fixture",confirmed=true))
        val m=BizAds.metrics(data)
        assertEquals("5.00",m["ctr_percent"]);assertEquals("400.00",m["cpc_krw"]);assertEquals("500.00",m["roas_percent"])
        assertTrue(runCatching{BizAds.metrics(data.copy(clicks="1001"))}.isFailure)
        val r=BizRecord("case-a",t.id,t.name,adData=data)
        val args=JsonParser.parseString("""{"case_ref":"case-a","channel_id":"test","change_kind":"신규","config_ref":"case-a","budget_cap":20000,"currency":"KRW"}""").asJsonObject
        val ok=BizTools.invoke(t,r,"campaign_prepare",args,c)
        assertEquals("needs_review",ok.get("status").asString);assertFalse(ok.get("live_execution").asBoolean)
        args.addProperty("budget_cap",20001)
        assertEquals("blocked",BizTools.invoke(t,r,"campaign_prepare",args,c).get("status").asString)
        assertEquals("blocked",BizTools.invoke(t,r,"campaign_apply",args,c).get("status").asString)
    }
    @Test fun hiringOnlyAggregatesAndNoDecisions(){
        val c=catalog();val t=c.task("B097")
        val data=BizHireData("직무","담당 업무",listOf(BizHireRow("A-1","접수"),BizHireRow("A-2","면접 실시 기록")))
        val r=BizRecord("case-a",t.id,t.name,hireData=data)
        val args=JsonParser.parseString("""{"case_ref":"case-a","job_ref":"case-a","candidate_refs":["case-a"]}""").asJsonObject
        val result=BizTools.invoke(t,r,"candidate_summary",args,c)
        assertEquals("needs_review",result.get("status").asString);assertFalse(result.toString().contains("A-1"))
        assertEquals(2,result.getAsJsonObject("data").get("total").asInt)
        assertTrue(runCatching{BizHiring.check(data.copy(rows=listOf(BizHireRow("actual-name"))))}.isFailure)
        assertTrue(BizHiring.interview(data).contains("평가·합격 결정 없음"))
        assertFalse(BizHiring.enabled(c.task("B110")))
    }
}
