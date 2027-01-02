package com.hitel.ssai.biz
import com.google.gson.Gson
import com.google.gson.JsonObject
import com.google.gson.JsonParser
import java.io.File
import org.junit.Assert.*
import org.junit.Test
class BizPayrollReviewToolsTest{
    private fun catalog():BizCatalog{
        val dir=listOf(File("src/main/assets/biz"),File("app/src/main/assets/biz")).first{it.isDirectory}
        val tasks=Gson().fromJson(File(dir,"catalog.json").readText(),Array<BizTask>::class.java).toList()
        val tools=JsonParser.parseString(File(dir,"tools.json").readText()).asJsonArray.map{it.asJsonObject}.associateBy{it.get("name").asString}
        return BizCatalog(tasks,tools)
    }
    @Test fun invokeConfirmedLeaveAndProtectCasePeriod(){
        val cat=catalog();val t=cat.tasks.first{it.id=="B035"}
        val d=BizLeaveReviewData(BizLeaveReview.modes[2],"3","0","4.5","2.5","100001",true,"2027-01")
        val r=BizRecord("case",t.id,t.name,businessRef="biz",leaveReview=d)
        val c=BizContext(BizBusiness(id="biz",name="fixture"))
        val a=JsonObject().apply{addProperty("case_ref","case");addProperty("worker_data_ref","case");addProperty("period","2027-01");addProperty("rule_set_ref",BizPayrollReviewTools.rule)}
        val result=BizTools.invoke(t,r,"leave_compute",a,cat,c)
        assertEquals("needs_review",result.get("status").asString)
        assertEquals(250003L,result.getAsJsonObject("data").get("estimate_won").asLong)
        assertFalse(result.get("live_execution").asBoolean)
        assertEquals("needs_input",BizTools.invoke(t,r,"leave_compute",a,cat,BizContext()).get("status").asString)
        a.addProperty("period","2027-02")
        assertEquals("blocked",BizTools.invoke(t,r,"leave_compute",a,cat,c).get("status").asString)
        a.addProperty("case_ref","foreign")
        assertEquals("blocked",BizTools.invoke(t,r,"leave_compute",a,cat,c).get("status").asString)
    }
    @Test fun confirmedInsuranceIsNotBillOrSubmission(){
        val cat=catalog();val t=cat.tasks.first{it.id=="B038"}
        val d=BizInsuranceReviewData("2027-01","2000000","2000000","적용","2000000","2000000","0.25","2000000","0.7",true)
        val r=BizRecord("case",t.id,t.name,businessRef="biz",insuranceReview=d)
        val c=BizContext(BizBusiness(id="biz",name="fixture"))
        val a=JsonObject().apply{addProperty("case_ref","case");addProperty("worker_data_ref","case");addProperty("event_kind","premium_estimate");addProperty("rule_set_ref",BizPayrollReviewTools.rule)}
        val result=BizTools.invoke(t,r,"insurance_data",a,cat,c)
        assertEquals("needs_review",result.get("status").asString)
        assertEquals(201894L,result.getAsJsonObject("data").get("employee_total").asLong)
        assertFalse(result.getAsJsonObject("data").get("payment_verified").asBoolean)
    }
}
