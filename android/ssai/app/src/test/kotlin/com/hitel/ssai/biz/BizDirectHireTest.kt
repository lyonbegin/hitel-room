package com.hitel.ssai.biz

import com.google.gson.JsonParser
import org.junit.Assert.*
import org.junit.Test

class BizDirectHireTest{
    private val base="https://hire.example.test"
    private val case="test-case-00000001"
    private val jid="test-job-000000001"
    @Test fun originAndScope(){
        val token="x".repeat(40)
        val request=BizDirectHire.request(base,token,"GET",case,jid,"applications",offset=50)
        assertEquals("/v1/jobs/"+jid+"/applications",request.url.encodedPath)
        assertEquals(case,request.url.queryParameter("case_ref"))
        assertEquals("50",request.url.queryParameter("offset"))
        assertEquals("Bearer "+token,request.header("Authorization"))
        assertTrue(runCatching{BizDirectHire.origin("http://hire.example.test")}.isFailure)
        assertTrue(runCatching{BizDirectHire.origin("https://u:p@hire.example.test")}.isFailure)
        assertTrue(runCatching{BizDirectHire.origin("https://hire.example.test/path")}.isFailure)
    }
    @Test fun reviewRequestIsScoped(){
        val payload=BizDirectHire.reviewPayload("interview","2027-01-10T10:30",0)
        val r=BizDirectHire.request(base,"x".repeat(40),"PUT",case,jid,"applications","test-app-000000001",payload=payload)
        assertEquals("/v1/jobs/"+jid+"/applications/test-app-000000001/review",r.url.encodedPath)
        assertEquals(case,r.url.queryParameter("case_ref"))
        assertTrue(runCatching{BizDirectHire.reviewPayload("interview","2027-02-30T10:30",0)}.isFailure)
        assertTrue(runCatching{BizDirectHire.reviewPayload("hired","2027-01-10T10:30",0)}.isFailure)
    }
    @Test fun interviewMailRequestScoped(){
        val body=BizDirectHire.noticePayload(1,"2027-01-10T10:30","test@example.test")
        val r=BizDirectHire.request(base,"x".repeat(40),"POST",case,jid,"applications","test-app-000000001",payload=body)
        assertEquals("/v1/jobs/"+jid+"/applications/test-app-000000001/interview-notice",r.url.encodedPath)
        assertEquals(case,r.url.queryParameter("case_ref"))
        assertTrue(runCatching{BizDirectHire.noticePayload(1,"2027-01-10T10:30","a@b.test,c@d.test")}.isFailure)
    }
    @Test fun crossCaseOrHostResponseRejected(){
        val o=JsonParser.parseString("""{"id":"test-job-000000001","case_ref":"test-case-00000001","company":"사업장","title":"공고","conditions":"조건","deadline":"2027-01-10","privacy_email":"hr@example.test","open":true,"url":"https://hire.example.test/jobs/test-job-000000001"}""").asJsonObject
        assertTrue(BizDirectHire.job(o,base,case).open)
        o.addProperty("url","https://other.example.test/jobs/"+jid)
        assertTrue(runCatching{BizDirectHire.job(o,base,case)}.isFailure)
        assertTrue(runCatching{BizDirectHire.job(o,base,"test-case-00000002")}.isFailure)
    }
}
