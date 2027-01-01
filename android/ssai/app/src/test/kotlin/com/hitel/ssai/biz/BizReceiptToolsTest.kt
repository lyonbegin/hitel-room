package com.hitel.ssai.biz
import com.google.gson.JsonParser
import org.junit.Test
import org.junit.Assert.*

class BizReceiptToolsTest {
    @Test fun receiptsStayUnverifiedAndScoped(){
        val p=BizBusiness(id="b",name="shop")
        val e=BizEvidence("e","c","secret.pdf","증빙",10,"a".repeat(64))
        val ctx=BizContext(p,listOf(e))
        val r=BizRecord("c","B016","업무",draft="draft",businessRef="b")
        val saved=BizReceipts.append(r,ctx,"납부 영수증 확인","기관","secret-ref","2027-01-01","e")
        val args=JsonParser.parseString("""{"case_ref":"c","payment_ref":"c"}""").asJsonObject
        val (status,_,body)=BizReceiptTools.invoke(saved,"payment_status",args,ctx)
        assertEquals("needs_review",status)
        val data=body as Map<*,*>
        assertEquals(1,data["matching_draft_count"])
        assertEquals(false,data["payment_verified"])
        assertFalse(data.toString().contains("secret"))
        assertEquals("blocked",BizReceiptTools.invoke(saved,"payment_status",args,ctx.copy(profile=null)).first)
        args.addProperty("payment_ref","other")
        assertEquals("blocked",BizReceiptTools.invoke(saved,"payment_status",args,ctx).first)
        args.addProperty("payment_ref","c")
        val changed=BizReceiptTools.invoke(saved.copy(draft="other"),"payment_status",args,ctx).third as Map<*,*>
        assertEquals(0,changed["matching_draft_count"])
    }
}
