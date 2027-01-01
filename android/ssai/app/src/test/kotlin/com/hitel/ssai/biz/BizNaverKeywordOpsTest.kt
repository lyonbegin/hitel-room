package com.hitel.ssai.biz

import com.google.gson.JsonObject
import org.junit.Assert.*
import org.junit.Test

class BizNaverKeywordOpsTest{
    private val a=BizExternalAction("id","case","biz","123","cmp","grp","pc","mobile","가게",kind="keyword")
    private val off=BizNaverGroup("grp","group","cmp","pc","mobile",true,"PAUSED")
    private fun row(lock:Boolean)=JsonObject().apply{
        addProperty("nccKeywordId","kwd");addProperty("nccAdgroupId","grp");addProperty("keyword","가게");addProperty("userLock",lock)
    }
    @Test fun createPauseVerify(){
        val calls=mutableListOf<String>()
        val result=BizNaverKeywordOps.create(a,{listOf(off)}){method,body->
            calls+=method
            when(method){
                "POST"->{assertEquals("가게",body!!.single().asJsonObject.get("keyword").asString);listOf(row(false))}
                "PUT"->{assertTrue(body!!.single().asJsonObject.get("userLock").asBoolean);listOf(row(true))}
                else->if(calls.size==1)emptyList() else listOf(row(true))
            }
        }
        assertEquals(listOf("GET","POST","PUT","GET"),calls)
        assertEquals("verified_locked",result.state)
        assertEquals("kwd",result.remoteId)
    }
    @Test fun activeOrDuplicateNeverWrites(){
        val first=BizNaverKeywordOps.create(a,{listOf(off.copy(locked=false))}){_,_->error("unexpected")}
        assertEquals("not_sent",first.state)
        val second=BizNaverKeywordOps.create(a,{listOf(off)}){method,_->assertEquals("GET",method);listOf(row(true))}
        assertEquals("not_sent",second.state)
    }
    @Test fun lostResponseNeverRetries(){
        val calls=mutableListOf<String>()
        val r=BizNaverKeywordOps.create(a,{listOf(off)}){method,_->calls+=method;if(method=="POST")error("timeout") else emptyList()}
        assertEquals("uncertain",r.state);assertEquals(listOf("GET","POST"),calls)
        val verified=BizNaverKeywordOps.verify(a,{listOf(off)}){method,_->assertEquals("GET",method);listOf(row(true))}
        assertEquals("matched_locked",verified.state)
    }
}
