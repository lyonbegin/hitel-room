package com.hitel.ssai.biz

import com.google.gson.JsonObject
import org.junit.Assert.*
import org.junit.Test

class BizNaverCreativeOpsTest {
    private val a=BizExternalAction("id","case","business","123","campaign","group","pc","mobile","테스트 광고",kind="creative",creativeDescription="테스트용 광고 설명입니다 실제로 광고하지 않습니다.",creativePcUrl="https://example.com/",creativeMobileUrl="https://example.com/")
    private val g=BizNaverGroup("group","group","campaign","pc","mobile",true,"PAUSED")
    @Test fun validates(){
        assertTrue(BizNaverCreativeOps.valid(a.name,a.creativeDescription!!,a.creativePcUrl!!,a.creativeMobileUrl!!))
        assertFalse(BizNaverCreativeOps.validUrl("https://user@example.com/"))
        assertFalse(BizNaverCreativeOps.validUrl("http://example.com/"))
        assertFalse(BizNaverCreativeOps.validText("too short",20,45))
    }
    @Test fun createsThenVerifiesOff(){
        val calls=mutableListOf<String>()
        var row:JsonObject?=null
        val result=BizNaverCreativeOps.create(a,{listOf(g)}){method,_,payload->
            calls.add(method)
            when(method){
                "GET"->row?.let{"["+it.toString()+"]"}?:"[]"
                "POST"->{row=payload!!.deepCopy().apply{addProperty("nccAdId","ad");addProperty("userLock",false)};row.toString()}
                "PUT"->{assertTrue(payload!!.get("userLock").asBoolean);row=payload;row.toString()}
                else->error("unexpected")
            }
        }
        assertEquals(listOf("GET","POST","PUT","GET"),calls)
        assertEquals("verified_locked",result.state)
    }
    @Test fun blocksActiveGroupAndDuplicate(){
        val active=BizNaverCreativeOps.create(a,{listOf(g.copy(locked=false))}){_,_,_->error("must not call")}
        assertEquals("not_sent",active.state)
        val row=BizNaverCreativeOps.body(a).apply{addProperty("nccAdId","ad");addProperty("userLock",true)}
        val duplicate=BizNaverCreativeOps.create(a,{listOf(g)}){method,_,_->assertEquals("GET",method);"[$row]"}
        assertEquals("not_sent",duplicate.state)
    }
    @Test fun ambiguousPostIsNeverRetried(){
        var writes=0
        val result=BizNaverCreativeOps.create(a,{listOf(g)}){method,_,_->if(method=="GET")"[]" else{writes++;error("timeout")}}
        assertEquals(1,writes);assertEquals("uncertain",result.state)
    }
    @Test fun fixedEndpoint(){
        val req=BizNaverCreativeOps.request(a,"license","secret","POST","/ncc/ads",BizNaverCreativeOps.body(a),123L)
        assertEquals("api.searchad.naver.com",req.url.host);assertEquals("/ncc/ads",req.url.encodedPath)
        assertEquals("123",req.header("X-Timestamp"));assertNotNull(req.header("X-Signature"))
    }
}
