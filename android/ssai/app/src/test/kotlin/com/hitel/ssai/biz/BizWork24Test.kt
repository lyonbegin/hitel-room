package com.hitel.ssai.biz

import org.junit.Test
import org.junit.Assert.*

class BizWork24Test {
    private fun row(id:String,n:String)="""<wanted><wantedAuthNo>$id</wantedAuthNo><busino>$n</busino><company>예시</company><title>직무</title><sal>월급</sal></wanted>"""
    private fun xml(body:String,total:Int=2)="""<wantedRoot><total>$total</total><startPage>1</startPage><display>20</display>$body</wantedRoot>"""
    @Test fun officialRequest(){
        val r=BizWork24.request("123-45-67890","key+/",1)
        assertEquals("GET",r.method)
        assertEquals("www.work24.go.kr",r.url.host)
        assertEquals("1234567890",r.url.queryParameter("busino"))
        assertEquals("XML",r.url.queryParameter("returnType"))
        assertEquals("key+/",r.url.queryParameter("authKey"))
    }
    @Test fun exactCompanyOnly(){
        val r=BizWork24.parse(xml(row("K123","1234567890")+row("K456","1234567891")),"1234567890",1)
        assertEquals(2,r.total)
        assertEquals(listOf("K123"),r.rows.map{it.authNo})
        assertTrue(runCatching{BizWork24.parse(xml(row("K123","1234567890")), "1234567890",2)}.isFailure)
    }
    @Test fun rejectExternalEntityAndError(){
        assertTrue(runCatching{BizWork24.parse("<!DOCTYPE x [<!ENTITY e SYSTEM 'file:///etc/passwd'>]>"+xml(""),"1234567890",1)}.isFailure)
        assertTrue(runCatching{BizWork24.parse("<error>key</error>","1234567890",1)}.isFailure)
        assertTrue(BizWork24.parse(xml("",0),"1234567890",1).rows.isEmpty())
    }
}
