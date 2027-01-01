package com.hitel.ssai.biz

import com.google.gson.JsonArray
import com.google.gson.JsonElement
import com.google.gson.JsonObject
import com.google.gson.JsonParser
import okhttp3.HttpUrl.Companion.toHttpUrl
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.util.Base64
import java.util.concurrent.TimeUnit
import javax.crypto.Mac
import javax.crypto.spec.SecretKeySpec

internal data class DeliveryPreview(
    val campaign:String,val group:String,val campaignName:String,val groupName:String,
    val campaignLocked:Boolean?,val groupLocked:Boolean?,val campaignBudget:Long?,val groupBudget:Long?,
    val keywordId:String,val keyword:String,val keywordLocked:Boolean?,val bid:Long?,
    val adId:String,val headline:String,val description:String,val pc:String,val mobile:String,val adLocked:Boolean?,
    val sharedBudget:Boolean
){
    fun eligible(cap:Long)=cap in 50L..100000L&&!sharedBudget&&campaignLocked==false&&groupLocked==true&&
        campaignBudget!=null&&campaignBudget in 50L..cap&&groupBudget!=null&&groupBudget in 50L..cap&&bid!=null&&bid in 1L..cap&&
        keywordLocked!=null&&adLocked!=null
}
internal data class CampaignBudgetPreview(val id:String,val name:String,val locked:Boolean?,val budget:Long?,val shared:Boolean){
    fun eligible(amount:Long)=locked==true&&!shared&&amount in 50L..100000L&&amount%10L==0L
}
internal object BizNaverDelivery {
    /** Keep the case and business scope until a later OFF verification for that exact group. */
    fun hasLiveDelivery(actions:List<BizExternalAction>)=actions.any{on->
        on.kind=="delivery_on"&&on.status=="verified_active"&&actions.none{off->
            off.kind in listOf("delivery_on","delivery_off")&&off.status=="verified_locked"&&off.account==on.account&&off.campaign==on.campaign&&off.template==on.template&&off.businessRef==on.businessRef&&off.updatedAt>on.updatedAt
        }
    }
    const val GROUP="/ncc/adgroups"
    const val CAMPAIGN="/ncc/campaigns"
    const val KEYWORD="/ncc/keywords"
    const val AD="/ncc/ads"
    private fun str(o:JsonObject,k:String)=o.get(k)?.takeIf{it.isJsonPrimitive}?.asString.orEmpty()
    private fun bool(o:JsonObject,k:String):Boolean?=when(str(o,k)){"true","1"->true;"false","0"->false;else->null}
    private fun number(o:JsonObject,k:String)=str(o,k).toLongOrNull()
    private fun budget(o:JsonObject)=if(bool(o,"useDailyBudget")==true)number(o,"dailyBudget")else null
    private fun shared(o:JsonObject)=str(o,"sharedBudgetId").let{it.isNotBlank()&&it!="0"&&it!="null"}||bool(o,"useSharedBudget")==true
    private fun obj(o:JsonObject,k:String)=o.get(k)?.takeIf{it.isJsonObject}?.asJsonObject?:JsonObject()
    private fun rows(s:String)=BizNaverAdOps.rawGroups(s)
    private fun one(s:String):JsonObject=JsonParser.parseString(s).asJsonObject
    private fun lock(o:JsonObject,value:Boolean)=o.deepCopy().apply{addProperty("userLock",value)}
    private fun arr(o:JsonObject)=JsonArray().apply{add(o)}
    internal fun interface Exchange{fun send(method:String,path:String,query:Map<String,String>,body:JsonElement?):String}
    private fun get(x:Exchange,path:String,query:Map<String,String> = emptyMap())=x.send("GET",path,query,null)
    private fun group(x:Exchange,g:String):JsonObject{
        val row=one(get(x,"$GROUP/$g"));require(str(row,"nccAdgroupId")==g);return row
    }
    private data class Snapshot(val p:DeliveryPreview,val g:JsonObject,val k:JsonObject,val ad:JsonObject)
    private fun snapshot(x:Exchange,c:String,g:String):Snapshot{
        require(BizNaverAdOps.validId(c)&&BizNaverAdOps.validId(g))
        val campaign=one(get(x,"$CAMPAIGN/$c"))
        require(str(campaign,"nccCampaignId")==c&&str(campaign,"campaignTp")=="WEB_SITE")
        val group=group(x,g);require(str(group,"nccCampaignId")==c)
        val k=rows(get(x,KEYWORD,mapOf("nccAdgroupId" to g))).single()
        val ad=rows(get(x,AD,mapOf("nccAdgroupId" to g))).single()
        val kid=str(k,"nccKeywordId");val aid=str(ad,"nccAdId")
        require(BizNaverAdOps.validId(kid)&&BizNaverAdOps.validId(aid)&&str(k,"nccAdgroupId")==g&&str(ad,"nccAdgroupId")==g&&str(ad,"type")=="TEXT_45")
        val data=obj(ad,"ad")
        val bid=when(bool(k,"useGroupBidAmt")){true->number(group,"bidAmt");false->number(k,"bidAmt");null->null}
        val p=DeliveryPreview(c,g,str(campaign,"name"),str(group,"name"),bool(campaign,"userLock"),bool(group,"userLock"),budget(campaign),budget(group),
            kid,str(k,"keyword"),bool(k,"userLock"),bid,aid,str(data,"headline"),str(data,"description"),str(obj(data,"pc"),"final"),str(obj(data,"mobile"),"final"),bool(ad,"userLock"),shared(campaign)||shared(group))
        require(p.keyword.isNotBlank()&&p.headline.isNotBlank()&&p.description.isNotBlank()&&p.pc.isNotBlank()&&p.mobile.isNotBlank())
        return Snapshot(p,group,k,ad)
    }
    fun preview(x:Exchange,c:String,g:String)=snapshot(x,c,g).p
    private fun campaignRow(x:Exchange,id:String):JsonObject{
        require(BizNaverAdOps.validId(id))
        val row=one(get(x,"$CAMPAIGN/$id"))
        require(str(row,"nccCampaignId")==id&&str(row,"campaignTp")=="WEB_SITE")
        return row
    }
    private fun budgetView(o:JsonObject)=CampaignBudgetPreview(str(o,"nccCampaignId"),str(o,"name"),bool(o,"userLock"),budget(o),shared(o))
    fun budgetPreview(x:Exchange,id:String)=budgetView(campaignRow(x,id))
    /** No campaign activation here; only a reviewed, OFF, non-shared campaign. */
    fun setBudget(p:CampaignBudgetPreview,amount:Long,x:Exchange):BizNaverOutcome{
        var sent=false
        try{
            if(!p.eligible(amount))return BizNaverOutcome("not_sent",note="OFF 캠페인·개별 예산·금액 조건 미충족")
            val row=campaignRow(x,p.id)
            if(budgetView(row)!=p)return BizNaverOutcome("not_sent",note="승인한 기존 캠페인 상태 변경")
            if(p.budget==amount)return BizNaverOutcome("verified_budget",p.id,"기존 설정값 동일. 변경 없이 OFF·예산 확인")
            val body=row.deepCopy().apply{addProperty("useDailyBudget",true);addProperty("dailyBudget",amount)}
            sent=true;x.send("PUT","$CAMPAIGN/"+p.id,mapOf("fields" to "budget"),body)
            val after=budgetPreview(x,p.id)
            return if(after==p.copy(budget=amount))BizNaverOutcome("verified_budget",p.id,"OFF 캠페인 하루 예산 재조회 확인: "+amount+"원")
            else BizNaverOutcome("uncertain",p.id,"예산 또는 OFF 상태 미확인. 관리자에서 확인하세요.")
        }catch(e:Exception){return BizNaverOutcome(if(sent)"uncertain" else "not_sent",p.id,"캠페인 예산 변경 결과 미확인. 재전송하지 마세요.")}
    }
    /** Only the exact reviewed single-keyword/single-creative group. Never changes bids or budgets. */
    fun activate(p:DeliveryPreview,cap:Long,x:Exchange):BizNaverOutcome{
        var sent=false
        try{
            if(!p.eligible(cap))return BizNaverOutcome("not_sent",note="캠페인/그룹 예산, 입찰가, OFF 조건 미충족")
            var s=snapshot(x,p.campaign,p.group)
            if(s.p!=p)return BizNaverOutcome("not_sent",note="승인한 광고 내용 또는 상태가 변경되었습니다.")
            var expected=p
            if(expected.keywordLocked==true){
                sent=true;x.send("PUT",KEYWORD,mapOf("fields" to "userLock"),arr(lock(s.k,false)))
                expected=expected.copy(keywordLocked=false)
                s=snapshot(x,p.campaign,p.group);check(s.p==expected)
            }
            if(expected.adLocked==true){
                sent=true;x.send("PUT","$AD/"+p.adId,mapOf("fields" to "userLock"),lock(s.ad,false))
                expected=expected.copy(adLocked=false)
                s=snapshot(x,p.campaign,p.group);check(s.p==expected)
            }
            s=snapshot(x,p.campaign,p.group);check(s.p==expected&&expected.eligible(cap)&&expected.keywordLocked==false&&expected.adLocked==false)
            sent=true;x.send("PUT","$GROUP/"+p.group,mapOf("fields" to "userLock"),lock(s.g,false))
            val after=snapshot(x,p.campaign,p.group).p
            return if(after==expected.copy(groupLocked=false))BizNaverOutcome("verified_active",p.group,"그룹·키워드·소재 ON 재조회 확인. 노출 또는 과금 여부는 별도입니다.")
            else BizNaverOutcome("uncertain",p.group,"ON 결과나 예산 상태 불일치. 즉시 그룹 OFF 및 관리자 확인 필요.")
        }catch(e:Exception){
            return BizNaverOutcome(if(sent)"uncertain" else "not_sent",p.group,if(sent)"실행 결과 미확인. 재활성화 금지. 그룹 OFF 요청 후 조회하세요." else "사전 조회 실패. 변경 요청 미전송.")
        }
    }
    /** Emergency pause is independent of child/expense state. Only the exact selected group. */
    fun pause(c:String,g:String,x:Exchange):BizNaverOutcome{
        var sent=false
        try{
            require(BizNaverAdOps.validId(c)&&BizNaverAdOps.validId(g))
            val before=group(x,g);require(str(before,"nccCampaignId")==c)
            if(bool(before,"userLock")!=true){sent=true;x.send("PUT","$GROUP/$g",mapOf("fields" to "userLock"),lock(before,true))}
            val after=group(x,g)
            return if(str(after,"nccCampaignId")==c&&bool(after,"userLock")==true)BizNaverOutcome("verified_locked",g,"그룹 OFF 재조회 확인. 실제 노출 중지까지 지연될 수 있습니다.")
            else BizNaverOutcome("uncertain",g,"OFF 미확인. 네이버 관리자에서 즉시 중지 확인 필요.")
        }catch(e:Exception){return BizNaverOutcome(if(sent)"uncertain" else "not_sent",g,"OFF 확인 실패. 네이버 관리자에서 직접 중지 확인 필요.")}
    }
    fun reconcile(a:BizExternalAction,x:Exchange):BizNaverOutcome{
        try{
            if(a.kind=="delivery_budget"){
                val p=budgetPreview(x,a.campaign)
                return if(p==a.campaignBudgetPreview?.copy(budget=a.deliveryCap))BizNaverOutcome("verified_budget",a.campaign,"현재 OFF 캠페인 예산 재조회 일치") else BizNaverOutcome("uncertain",a.campaign,"현재 캠페인 예산 또는 OFF 상태 불일치")
            }
            val row=group(x,a.template)
            require(str(row,"nccCampaignId")==a.campaign)
            if(bool(row,"userLock")==true)return BizNaverOutcome("verified_locked",a.template,"현재 그룹 OFF 확인. 과거 실행 여부는 확정하지 않습니다.")
            if(a.kind=="delivery_on"){
                val p=preview(x,a.campaign,a.template)
                if(p==a.deliveryPreview?.copy(groupLocked=false,keywordLocked=false,adLocked=false))
                    return BizNaverOutcome("verified_active",a.template,"현재 승인 내용과 ON 상태 재조회 확인")
            }
            return BizNaverOutcome("uncertain",a.template,"그룹 상태 또는 승인 내용 불일치. 다시 활성화하지 마세요.")
        }catch(e:Exception){return BizNaverOutcome("uncertain",a.template,"조회 대사 실패")}
    }
    fun request(account:String,license:String,secret:String,method:String,path:String,query:Map<String,String>,body:JsonElement?,now:Long=System.currentTimeMillis()):Request{
        require(account.matches(Regex("[0-9]{1,20}"))&&listOf(license,secret).all{it.length in 1..512&&it.all{c->c.code in 33..126}})
        fun idPath(base:String)=path.startsWith("$base/")&&BizNaverAdOps.validId(path.removePrefix("$base/"))
        when(method){
            "GET"->{
                require(body==null)
                require((path in listOf(GROUP,CAMPAIGN)||idPath(GROUP)||idPath(CAMPAIGN))&&query.isEmpty()||
                    path in listOf(KEYWORD,AD)&&query.keys==setOf("nccAdgroupId")&&BizNaverAdOps.validId(query.getValue("nccAdgroupId")))
            }
            "PUT"->{
                require(body!=null)
                val budgetWrite=idPath(CAMPAIGN)&&query==mapOf("fields" to "budget")
                require(budgetWrite||query==mapOf("fields" to "userLock"))
                val row=if(path==KEYWORD)body.asJsonArray.single().asJsonObject else body.asJsonObject
                require(bool(row,"userLock")!=null)
                require(when{
                    budgetWrite->str(row,"nccCampaignId")==path.removePrefix("$CAMPAIGN/")&&str(row,"campaignTp")=="WEB_SITE"&&bool(row,"userLock")==true&&bool(row,"useDailyBudget")==true&&(number(row,"dailyBudget")?.let{it in 50L..100000L&&it%10L==0L}==true)&&!shared(row)
                    idPath(GROUP)->str(row,"nccAdgroupId")==path.removePrefix("$GROUP/")
                    idPath(AD)->str(row,"nccAdId")==path.removePrefix("$AD/")&&str(row,"type")=="TEXT_45"
                    path==KEYWORD->BizNaverAdOps.validId(str(row,"nccKeywordId"))
                    else->false
                })
            }
            else->error("unsupported")
        }
        val url=(BizNaverSearchAds.endpoint+path).toHttpUrl().newBuilder().apply{query.forEach{(k,v)->addQueryParameter(k,v)}}.build()
        val mac=Mac.getInstance("HmacSHA256").apply{init(SecretKeySpec(secret.toByteArray(Charsets.UTF_8),"HmacSHA256"))}
        val sig=Base64.getEncoder().encodeToString(mac.doFinal("$now.$method.$path".toByteArray(Charsets.UTF_8)))
        val b=Request.Builder().url(url).header("X-Timestamp",now.toString()).header("X-Customer",account).header("X-API-KEY",license).header("X-Signature",sig).header("Accept","application/json")
        return if(method=="GET")b.get().build() else b.put(body.toString().toRequestBody("application/json".toMediaType())).build()
    }
    private fun transport(account:String,license:String,secret:String):Exchange{
        val client=OkHttpClient.Builder().connectTimeout(10,TimeUnit.SECONDS).readTimeout(20,TimeUnit.SECONDS).callTimeout(30,TimeUnit.SECONDS)
            .followRedirects(false).followSslRedirects(false).retryOnConnectionFailure(false).build()
        return Exchange{method,path,query,body->
            client.newCall(request(account,license,secret,method,path,query,body)).execute().use{r->
                check(r.isSuccessful);val source=r.body?.source()?:error("empty")
                check(!source.request(2L*1024*1024+1));source.readUtf8()
            }
        }
    }
    suspend fun preview(account:String,license:String,secret:String,c:String,g:String)=withContext(Dispatchers.IO){preview(transport(account,license,secret),c,g)}
    suspend fun budgetPreview(account:String,license:String,secret:String,c:String)=withContext(Dispatchers.IO){budgetPreview(transport(account,license,secret),c)}
    suspend fun execute(a:BizExternalAction,license:String,secret:String)=withContext(Dispatchers.IO){
        val x=transport(a.account,license,secret)
        when(a.kind){
            "delivery_on"->activate(a.deliveryPreview?:error("missing"),a.deliveryCap?:error("missing"),x)
            "delivery_off"->pause(a.campaign,a.template,x)
            "delivery_budget"->setBudget(a.campaignBudgetPreview?:error("missing"),a.deliveryCap?:error("missing"),x)
            else->error("unsupported")
        }
    }
    suspend fun reconcile(a:BizExternalAction,license:String,secret:String)=withContext(Dispatchers.IO){reconcile(a,transport(a.account,license,secret))}
}
