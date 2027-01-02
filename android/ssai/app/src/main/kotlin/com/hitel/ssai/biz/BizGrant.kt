package com.hitel.ssai.biz

import java.time.LocalDate
import java.util.UUID

/** Local support application preparation. No automatic eligibility assertion or actual submission. */
internal data class BizGrantProject(
    val id:String=UUID.randomUUID().toString(),val title:String="",val provider:String="소상공인24",
    val noticeUrl:String="",val closingDate:String="",val closingTime:String="",val supplementDate:String="",val settlementDate:String="",
    val checks:Map<String,String> = emptyMap(),val documents:List<String> = emptyList(),val prepared:List<String> = emptyList()
)
internal object BizGrant {
    val portals=mapOf("기업마당" to "https://www.bizinfo.go.kr/web/lay1/bbs/S1T122C128/AS/74/list.do","소상공인24" to "https://www.sbiz24.kr/?menu_id=220400","K-Startup" to "https://www.k-startup.go.kr/web")
    private val hosts=mapOf("기업마당" to setOf("www.bizinfo.go.kr","bizinfo.go.kr"),"소상공인24" to setOf("www.sbiz24.kr","sbiz24.kr"),"K-Startup" to setOf("www.k-startup.go.kr","k-startup.go.kr"))
    val checklist=listOf("신청대상·업종","지역·사업장 소재지","업력·기업 규모","제외·중복지원 조건","필요 증빙·제출 방식")
    val values=listOf("미확인","공고와 대조 완료","조건 불충족·추가 확인")
    fun safeUrl(provider:String,url:String):Boolean=runCatching{
        val u=java.net.URI(url)
        url.length<=600&&u.scheme=="https"&&u.host in hosts[provider].orEmpty()&&u.userInfo==null&&u.port in listOf(-1,443)
    }.getOrDefault(false)
    fun validate(p:BizGrantProject){
        require(p.id.matches(Regex("[0-9a-f-]{36}"))&&p.title.isNotBlank()&&p.title.length<=120)
        require(p.provider in portals&&safeUrl(p.provider,p.noticeUrl)){"공식 공고 주소를 확인하십시오."}
        require(BizCommon.validDate(p.closingDate)&&listOf(p.supplementDate,p.settlementDate).all{it.isBlank()||BizCommon.validDate(it)}){"공고 날짜를 확인하십시오."}
        require(p.closingTime.isBlank()||p.closingTime.matches(Regex("([01][0-9]|2[0-3]):[0-5][0-9]"))){"마감 시간은 HH:mm 형식입니다."}
        require(p.checks.keys.all{it in checklist}&&p.checks.values.all{it in values})
        require(p.documents.size<=30&&p.documents.distinct().size==p.documents.size&&p.documents.all{it.isNotBlank()&&it.length<=120})
        require(p.prepared.distinct().size==p.prepared.size&&p.prepared.all{it in p.documents})
    }
    fun ready(p:BizGrantProject):Boolean=checklist.all{p.checks[it]=="공고와 대조 완료"}&&p.documents.isNotEmpty()&&p.prepared.toSet()==p.documents.toSet()
    private fun prefix(p:BizGrantProject)="grant-"+p.id+"-"
    fun save(ops:BizBusinessOps,p:BizGrantProject,confirmed:Boolean):BizBusinessOps{
        require(confirmed);validate(p)
        val prev=ops.events.filter{it.id.startsWith(prefix(p))}.associateBy{it.id}
        val events=listOf(Triple("apply","신청 마감",p.closingDate),Triple("supplement","보완 마감",p.supplementDate),Triple("settle","정산 마감",p.settlementDate)).filter{it.third.isNotBlank()}.map{(key,label,date)->
            val id=prefix(p)+key;val old=prev[id]
            BizScheduleEvent(id=id,title=(p.title+" · "+label+(if(key=="apply"&&p.closingTime.isNotBlank())" "+p.closingTime else "")).take(120),
                category="행정",date=date,source=p.provider+" 공고 / 사용자 직접 날짜 확인",preparationDays=if(key=="supplement")3 else 14,
                completedDates=old?.completedDates.orEmpty().filter{it==date})
        }
        return ops.copy(grantProjects=ops.grantProjects.orEmpty().filter{it.id!=p.id}+p,events=ops.events.filterNot{it.id.startsWith(prefix(p))}+events).also(BizOperations::validate)
    }
    fun remove(ops:BizBusinessOps,p:BizGrantProject)=ops.copy(grantProjects=ops.grantProjects.orEmpty().filterNot{it.id==p.id},
        events=ops.events.filterNot{it.id.startsWith(prefix(p))})
}
