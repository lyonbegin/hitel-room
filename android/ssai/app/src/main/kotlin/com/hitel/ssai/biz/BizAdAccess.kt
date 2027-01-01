package com.hitel.ssai.biz
import com.google.gson.JsonObject

internal data class BizAdAccessData(val businessRef:String,val checkedAt:Long,val campaignCount:Int)
internal object BizAdAccess{
    val handlers=setOf("ad_access_prepare")
    const val channel="naver_searchad"
    const val scope="campaign_read"
    fun valid(data:BizAdAccessData,linked:String?,now:Long=System.currentTimeMillis())=
        !linked.isNullOrBlank()&&data.businessRef==linked&&data.campaignCount in 0..10000&&data.checkedAt>0&&now-data.checkedAt in 0..600000L
    fun invoke(t:BizTask,r:BizRecord,a:JsonObject,c:BizContext):Triple<String,String,Any?>{
        if(t.id!=r.taskId||"ad_access_prepare" !in t.allowed_tools||a.get("case_ref")?.asString!=r.id||a.get("channel_id")?.asString!=channel||
            a.getAsJsonArray("permission_scopes").map{it.asString}!=listOf(scope))return Triple("blocked","공식 네이버 조회 권한만 확인할 수 있습니다. 쓰기·집행 권한은 검증하지 않습니다.",null)
        val d=r.adAccessData
        if(d==null||r.businessRef!=c.profile?.id||!valid(d,r.businessRef))return Triple("needs_input","사업장을 연결하고 실제 API 캠페인 조회로 읽기 권한을 새로 확인하십시오.",null)
        return Triple("needs_review","공식 API의 캠페인 목록 조회 성공 기록입니다. 계정 소유권·계약·광고 집행 권한은 확인하지 않았습니다.",
            mapOf("channel" to channel,"verified_operation" to scope,"campaign_count" to d.campaignCount,"checked_at" to d.checkedAt,
            "write_verified" to false,"ownership_verified" to false,"api_application_submitted" to false))
    }
}
