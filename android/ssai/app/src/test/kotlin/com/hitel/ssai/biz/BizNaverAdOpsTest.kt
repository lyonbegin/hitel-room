package com.hitel.ssai.biz

import com.google.gson.JsonObject
import com.google.gson.JsonParser
import org.junit.Assert.*
import org.junit.Test

class BizNaverAdOpsTest{
    private val action=BizExternalAction("a","case","business","123","cmp1","template","pc1","mobile1","new-group")
    private fun group(id:String,name:String,locked:Boolean)=JsonObject().apply{
        addProperty("nccAdgroupId",id);addProperty("name",name);addProperty("nccCampaignId","cmp1")
        addProperty("pcChannelId","pc1");addProperty("mobileChannelId","mobile1");addProperty("userLock",locked)
    }
    @Test fun createPauseAndReadBack(){
        val calls=mutableListOf<String>()
        val template=group("template","original",true)
        val new=group("created","new-group",false)
        val result=BizNaverAdOps.createEmpty(action){method,path,body->
            calls.add(method+" "+path)
            when(method){
                "POST"->{assertEquals(BizNaverAdOps.createBody(action),body);new.toString()}
                "PUT"->{assertEquals("/ncc/adgroups/created",path);assertTrue(body!!.get("userLock").asBoolean);new.deepCopy().apply{addProperty("userLock",true)}.toString()}
                else->if(calls.size==1)"[$template]" else "[${new.deepCopy().apply{addProperty("userLock",true)}}]"
            }
        }
        assertEquals(listOf("GET /ncc/adgroups","POST /ncc/adgroups","PUT /ncc/adgroups/created","GET /ncc/adgroups"),calls)
        assertEquals("verified_locked",result.state);assertEquals("created",result.remoteId)
    }
    @Test fun duplicateAndChangedTemplateNeverWrite(){
        val template=group("template","original",true)
        val duplicate=group("existing","new-group",true)
        var calls=0
        val r=BizNaverAdOps.createEmpty(action){method,_,_->calls++;assertEquals("GET",method);"[$template,$duplicate]"}
        assertEquals(1,calls);assertEquals("not_sent",r.state)
        val absent=BizNaverAdOps.createEmpty(action){method,_,_->assertEquals("GET",method);"[]"}
        assertEquals("not_sent",absent.state)
    }
    @Test fun postTimeoutIsUncertainNoRetryAndReconcileOnlyReads(){
        val template=group("template","original",true)
        val calls=mutableListOf<String>()
        val r=BizNaverAdOps.createEmpty(action){method,_,_->calls+=method;if(method=="POST")error("timeout") else "[$template]"}
        assertEquals(listOf("GET","POST"),calls);assertEquals("uncertain",r.state)
        val done=BizNaverAdOps.reconcile(action){method,_,_->assertEquals("GET",method);"[${group("created","new-group",true)}]"}
        assertEquals("matched_locked",done.state)
        val active=BizNaverAdOps.reconcile(action){_,_,_->"[${group("created","new-group",false)}]"}
        assertEquals("uncertain",active.state)
    }
    @Test fun requestPathSignsWithoutQueryAndCannotActivate(){
        val group=group("created","new-group",false)
        val req=BizNaverAdOps.request("123","license","secret","PUT","/ncc/adgroups/created",BizNaverAdOps.pauseBody(group),1700000000000)
        assertEquals("PUT",req.method);assertEquals("userLock",req.url.queryParameter("fields"))
        assertEquals(BizNaverAdOps.sign(1700000000000,"PUT","/ncc/adgroups/created","secret"),req.header("X-Signature"))
        assertTrue(runCatching{BizNaverAdOps.request("123","license","secret","PUT","/ncc/adgroups/created",group)}.isFailure)
        assertTrue(runCatching{BizNaverAdOps.request("123","license","secret","POST","/ncc/ads",JsonObject())}.isFailure)
    }
}
