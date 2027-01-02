package com.hitel.ssai.biz

import java.time.LocalDate
import java.util.UUID

/** User-attested access readiness, not a login session, credential, or institution-side status. */
internal data class BizProviderAccessCheck(val state:String,val method:String,val checkedOn:String,val reviewOn:String="")
internal object BizProviderAccess {
    val states=listOf("미등록","등록 필요","직접 인증 확인","권한 확인 필요","다시 확인 필요","공개 조회 확인")
    val methods=listOf("미선택","간편인증","공동인증서","금융인증서","기관 계정","공개 조회","기타 공식 방식")
    fun publicOnly(provider:String)=BizProviderAuth.guides.any{it.name==provider&&it.publicLookup}
    fun statesFor(provider:String)=if(publicOnly(provider))listOf("미등록","공개 조회 확인","다시 확인 필요") else states.filter{it!="공개 조회 확인"}
    fun methodsFor(provider:String)=if(publicOnly(provider))listOf("미선택","공개 조회") else methods
    fun validate(provider:String,check:BizProviderAccessCheck){
        require(BizProviderAuth.guides.any{it.name==provider}){"등록되지 않은 기관"}
        require(check.state in statesFor(provider)&&check.method in methodsFor(provider))
        require(check.state!="공개 조회 확인"||check.method=="공개 조회")
        require(BizCommon.validDate(check.checkedOn))
        require(check.state!="직접 인증 확인"||check.method!="미선택"){"사용한 인증 방식을 선택하십시오."}
        require(check.reviewOn.isBlank()||(BizCommon.validDate(check.reviewOn)&&!LocalDate.parse(check.reviewOn).isBefore(LocalDate.parse(check.checkedOn)))){"재확인 날짜를 확인하십시오."}
    }
    private fun eventId(provider:String)="provider-review-"+UUID.nameUUIDFromBytes(provider.toByteArray(Charsets.UTF_8))
    fun remove(ops:BizBusinessOps,provider:String):BizBusinessOps=
        ops.copy(providerAccess=ops.providerAccess.orEmpty()-provider,events=ops.events.filterNot{it.id==eventId(provider)})
    fun update(ops:BizBusinessOps,provider:String,check:BizProviderAccessCheck,confirmed:Boolean,today:LocalDate):BizBusinessOps{
        require(confirmed){"직접 확인 후 저장하십시오."}
        validate(provider,check)
        require(!LocalDate.parse(check.checkedOn).isAfter(today)){"확인일은 미래일 수 없습니다."}
        val id=eventId(provider)
        val previous=ops.providerAccess.orEmpty()[provider]
        val oldEvent=ops.events.firstOrNull{it.id==id}
        val nextEvent=if(check.reviewOn.isBlank())emptyList() else listOf(BizScheduleEvent(id=id,title=provider+" 이용 권한·인증 재확인",
            category="행정",date=check.reviewOn,source="사용자가 등록한 기관 재확인 일정 (인증서 유효기간 아님)",preparationDays=3,
            completedDates=if(previous?.checkedOn==check.checkedOn&&oldEvent?.date==check.reviewOn)oldEvent?.completedDates.orEmpty() else emptyList()))
        return ops.copy(providerAccess=ops.providerAccess.orEmpty()+(provider to check),events=ops.events.filterNot{it.id==id}+nextEvent).also(BizOperations::validate)
    }
    fun summary(check:BizProviderAccessCheck?,today:LocalDate):String{
        if(check==null)return "미확인"
        return if(check.reviewOn.isNotBlank()&&!LocalDate.parse(check.reviewOn).isAfter(today))"재확인 예정 도래" else check.state
    }
}
