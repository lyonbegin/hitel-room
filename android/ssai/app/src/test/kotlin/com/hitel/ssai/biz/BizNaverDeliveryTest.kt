package com.hitel.ssai.biz

import com.google.gson.JsonObject
import com.google.gson.JsonParser
import org.junit.Assert.*
import org.junit.Test

class BizNaverDeliveryTest{
    private class Fake{
        val campaign=JsonParser.parseString("""{"nccCampaignId":"cmp","campaignTp":"WEB_SITE","name":"test","userLock":false,"useDailyBudget":true,"dailyBudget":5000}""").asJsonObject
        val group=JsonParser.parseString("""{"nccAdgroupId":"grp","nccCampaignId":"cmp","name":"group","userLock":true,"useDailyBudget":true,"dailyBudget":3000,"bidAmt":100}""").asJsonObject
        val keyword=JsonParser.parseString("""{"nccKeywordId":"kw","nccAdgroupId":"grp","keyword":"test","userLock":true,"useGroupBidAmt":true}""").asJsonObject
        val ad=JsonParser.parseString("""{"nccAdId":"ad","nccAdgroupId":"grp","type":"TEXT_45","userLock":true,"ad":{"headline":"title","description":"description","pc":{"final":"https://example.com"},"mobile":{"final":"https://example.com"}}}""").asJsonObject
        val writes=mutableListOf<String>();var failGroup=false;var extraKeyword=false
        val x=BizNaverDelivery.Exchange{m,p,_,b->
            if(m=="GET")when(p){"/ncc/campaigns/cmp"->campaign.toString();"/ncc/adgroups/grp"->group.toString();"/ncc/keywords"->if(extraKeyword)"[$keyword,$keyword]" else "[$keyword]";"/ncc/ads"->"[$ad]";else->error("unexpected")}
            else{writes.add(p)
                when(p){"/ncc/campaigns/cmp"->{val row=b!!.asJsonObject;campaign.add("useDailyBudget",row.get("useDailyBudget"));campaign.add("dailyBudget",row.get("dailyBudget"))};"/ncc/keywords"->keyword.add("userLock",b!!.asJsonArray[0].asJsonObject.get("userLock"));"/ncc/ads/ad"->ad.add("userLock",b!!.asJsonObject.get("userLock"));"/ncc/adgroups/grp"->{if(failGroup)error("timeout");group.add("userLock",b!!.asJsonObject.get("userLock"))};else->error("unexpected")};"{}"
            }
        }
    }
    @Test fun exactPreviewThenActivate(){
        val f=Fake();val p=BizNaverDelivery.preview(f.x,"cmp","grp")
        assertTrue(p.eligible(5000))
        val result=BizNaverDelivery.activate(p,5000,f.x)
        assertEquals("verified_active",result.state)
        assertEquals(listOf("/ncc/keywords","/ncc/ads/ad","/ncc/adgroups/grp"),f.writes)
        assertFalse(f.group.get("userLock").asBoolean)
        assertEquals("verified_locked",BizNaverDelivery.pause("cmp","grp",f.x).state)
    }
    @Test fun capsAndDriftBlockBeforeWrite(){
        val f=Fake();val p=BizNaverDelivery.preview(f.x,"cmp","grp")
        assertEquals("not_sent",BizNaverDelivery.activate(p,4000,f.x).state)
        f.group.addProperty("dailyBudget",1000)
        assertEquals("not_sent",BizNaverDelivery.activate(p,5000,f.x).state)
        assertTrue(f.writes.isEmpty())
        f.extraKeyword=true
        assertTrue(runCatching{BizNaverDelivery.preview(f.x,"cmp","grp")}.isFailure)
    }
    @Test fun ambiguityNeverRetries(){
        val f=Fake();val p=BizNaverDelivery.preview(f.x,"cmp","grp");f.failGroup=true
        assertEquals("uncertain",BizNaverDelivery.activate(p,5000,f.x).state)
        assertEquals(1,f.writes.count{it=="/ncc/adgroups/grp"})
        assertTrue(f.group.get("userLock").asBoolean)
    }
    @Test fun budgetRequiresOffAndBothFields(){
        val f=Fake()
        val on=BizNaverDelivery.budgetPreview(f.x,"cmp")
        assertEquals("not_sent",BizNaverDelivery.setBudget(on,6000,f.x).state)
        f.campaign.addProperty("userLock",true)
        val p=BizNaverDelivery.budgetPreview(f.x,"cmp")
        assertEquals("verified_budget",BizNaverDelivery.setBudget(p,6000,f.x).state)
        assertEquals(6000L,f.campaign.get("dailyBudget").asLong)
        assertTrue(f.campaign.get("useDailyBudget").asBoolean)
        assertTrue(f.campaign.get("userLock").asBoolean)
        val req=BizNaverDelivery.request("123","license","secret","PUT","/ncc/campaigns/cmp",mapOf("fields" to "budget"),f.campaign)
        assertEquals("budget",req.url.queryParameter("fields"))
        f.campaign.addProperty("useDailyBudget",false)
        assertTrue(runCatching{BizNaverDelivery.request("123","license","secret","PUT","/ncc/campaigns/cmp",mapOf("fields" to "budget"),f.campaign)}.isFailure)
    }
    @Test fun activeDeliveryRequiresLaterExactOff(){
        val on=BizExternalAction("on","case","business","123","cmp","grp","","","group",status="verified_active",createdAt=10,updatedAt=20,kind="delivery_on")
        val off=on.copy(id="off",kind="delivery_off",status="verified_locked",createdAt=30,updatedAt=40)
        assertTrue(BizNaverDelivery.hasLiveDelivery(listOf(on)))
        assertTrue(BizNaverDelivery.hasLiveDelivery(listOf(on,off.copy(template="other"))))
        assertTrue(BizNaverDelivery.hasLiveDelivery(listOf(on,off.copy(updatedAt=15))))
        assertFalse(BizNaverDelivery.hasLiveDelivery(listOf(on,off)))
    }
    @Test fun restrictedTransport(){
        val f=Fake()
        val r=BizNaverDelivery.request("123","license","secret","PUT","/ncc/adgroups/grp",mapOf("fields" to "userLock"),f.group,123)
        assertEquals("api.searchad.naver.com",r.url.host);assertEquals("userLock",r.url.queryParameter("fields"))
        assertTrue(runCatching{BizNaverDelivery.request("123","license","secret","PUT","/ncc/adgroups/grp",mapOf("fields" to "budget"),f.group)}.isFailure)
    }
}
