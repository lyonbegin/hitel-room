package com.hitel.ssai.biz
import com.google.gson.JsonObject
import com.google.gson.JsonParser
import okhttp3.HttpUrl.Companion.toHttpUrl
import okhttp3.OkHttpClient
import okhttp3.Request
import java.util.concurrent.TimeUnit
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

internal data class BizStoreExpected(val name:String="",val roadAddress:String="",val category:String="")
internal data class BizStoreMatch(val businessRef:String,val expected:BizStoreExpected,val queriedAt:Long,val states:Map<String,String>)
internal data class BizStoreData(val expected:BizStoreExpected=BizStoreExpected(),val match:BizStoreMatch?=null)
internal data class BizPublicStore(val name:String,val roadAddress:String,val category:String)
internal object BizStoreAudit{
    val handlers=setOf("store_audit","store_change_prepare")
    const val channel="naver_local"
    const val endpoint="https://naverapihub.apigw.ntruss.com/search/v1/local"
    const val guide="https://new.smartplace.naver.com/help/guide?menu=edit"
    private val http=OkHttpClient.Builder().connectTimeout(15,TimeUnit.SECONDS).readTimeout(20,TimeUnit.SECONDS).callTimeout(30,TimeUnit.SECONDS).followRedirects(false).followSslRedirects(false).retryOnConnectionFailure(false).build()
    fun enabled(t:BizTask)=t.allowed_tools.any{it in handlers}
    fun request(query:String,id:String,secret:String):Request{
        require(query.isNotBlank()&&query.length<=150)
        require(listOf(id,secret).all{it.length in 1..512&&it.all{c->c.code in 33..126}}){"API 인증값 확인 필요"}
        val url=endpoint.toHttpUrl().newBuilder().addQueryParameter("query",query).addQueryParameter("display","5").addQueryParameter("start","1").addQueryParameter("sort","random").addQueryParameter("format","json").build()
        return Request.Builder().url(url).header("X-NCP-APIGW-API-KEY-ID",id).header("X-NCP-APIGW-API-KEY",secret).get().build()
    }
    fun parse(text:String):List<BizPublicStore>{
        require(text.length<=262144){"응답 크기 초과"}
        val obj=JsonParser.parseString(text).asJsonObject
        require(!obj.has("error")&&!obj.has("errorCode")){"지역 조회 요청 실패"}
        val items=obj.getAsJsonArray("items")?:error("지역 조회 결과 형식 오류")
        require(items.size()<=5){"응답 결과 개수 오류"}
        return items.map{it.asJsonObject}.map{r->
            fun value(k:String):String=r.get(k)?.takeIf{it.isJsonPrimitive&&it.asJsonPrimitive.isString}?.asString.orEmpty().take(500)
            BizPublicStore(value("title").replace(Regex("(?i)</?b>"),"").replace("&amp;","&"),value("roadAddress"),value("category"))
        }
    }
    suspend fun search(query:String,id:String,secret:String):List<BizPublicStore> = withContext(Dispatchers.IO){
        http.newCall(request(query,id,secret)).execute().use{r->
            require(r.isSuccessful){"지역 API 조회 실패 (HTTP "+r.code+")"}
            val body=r.body?:error("응답 없음")
            require(body.contentLength()<=262144)
            val source=body.source()
            require(!source.request(262145)){"응답 크기 초과"}
            parse(source.readUtf8())
        }
    }
    fun compare(expected:BizStoreExpected,actual:BizPublicStore,businessRef:String,at:Long=System.currentTimeMillis()):BizStoreMatch{
        require(businessRef.isNotBlank()&&expected.name.isNotBlank()&&expected.roadAddress.isNotBlank()&&actual.name.isNotBlank()&&actual.roadAddress.isNotBlank()){"업체 및 주소 확인 필요"}
        fun norm(x:String)=x.trim().replace(Regex("\\s+")," ").lowercase(java.util.Locale.ROOT)
        fun state(a:String,b:String)=if(a.isBlank()||b.isBlank())"unknown" else if(norm(a)==norm(b))"same" else "different"
        return BizStoreMatch(businessRef,expected,at,mapOf("name" to state(expected.name,actual.name),"road_address" to state(expected.roadAddress,actual.roadAddress),"category" to state(expected.category,actual.category)))
    }
    fun summary(r:BizRecord,c:BizContext,d:BizStoreData):Map<String,Any>{
        val m=d.match?:error("업체 검색 결과를 직접 선택하고 대조하십시오.")
        require(r.businessRef==m.businessRef&&c.profile?.id==m.businessRef&&m.expected==d.expected){"사업장 또는 확인 정보가 변경되었습니다."}
        require(m.states.keys==setOf("name","road_address","category")&&m.states.values.all{it in setOf("same","different","unknown")})
        return mapOf("channel" to channel,"compared_at" to m.queriedAt,"field_states" to m.states,
            "different_fields" to m.states.filterValues{it=="different"}.keys,"ownership_verified" to false,"updated" to false)
    }
    fun invoke(t:BizTask,r:BizRecord,n:String,a:JsonObject,c:BizContext):Triple<String,String,Any?>{
        fun blocked()=Triple<String,String,Any?>("blocked","현재 업무와 저장된 네이버 조회 대조만 허용합니다.",null)
        if(t.id!=r.taskId||n !in handlers||n !in t.allowed_tools||a.get("case_ref")?.asString!=r.id)return blocked()
        val valid=when(n){"store_audit"->a.getAsJsonArray("store_refs").map{it.asString}==listOf(r.id)&&a.getAsJsonArray("channel_ids").map{it.asString}==listOf(channel);"store_change_prepare"->a.get("store_ref")?.asString==r.id&&a.get("change_ref")?.asString==r.id&&a.get("channel_id")?.asString==channel;else->false}
        if(!valid)return blocked()
        val d=r.storeData?:return Triple("needs_input","네이버 지역 조회와 사용자 확인을 먼저 수행하십시오.",null)
        return runCatching{Triple<String,String,Any?>("needs_review","실제 검색결과 중 사용자가 선택한 업체와 입력 정보의 대조 기록입니다. 업체 주인 권한 및 정보 수정은 확인되지 않았습니다.",summary(r,c,d))}
            .getOrElse{Triple("needs_input",it.message?:"대조 기록 확인 필요",null)}
    }
}
