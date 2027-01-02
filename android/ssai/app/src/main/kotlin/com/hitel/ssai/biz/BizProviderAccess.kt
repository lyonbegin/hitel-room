package com.hitel.ssai.biz

import java.time.LocalDate

/** User-attested access readiness, not a login session, credential, or institution-side status. */
internal data class BizProviderAccessCheck(val state:String,val method:String,val checkedOn:String,val reviewOn:String="")
internal object BizProviderAccess {
    val states=listOf("미등록","등록 필요","직접 인증 확인","권한 확인 필요","다시 확인 필요")
    val methods=listOf("미선택","간편인증","공동인증서","금융인증서","기관 계정","공개 조회","기타 공식 방식")
    fun validate(provider:String,check:BizProviderAccessCheck){
        require(BizProviderAuth.guides.any{it.name==provider}){"등록되지 않은 기관"}
        require(check.state in states&&check.method in methods)
        require(BizCommon.validDate(check.checkedOn))
        require(check.state!="직접 인증 확인"||check.method!="미선택"){"사용한 인증 방식을 선택하십시오."}
        require(check.reviewOn.isBlank()||(BizCommon.validDate(check.reviewOn)&&!LocalDate.parse(check.reviewOn).isBefore(LocalDate.parse(check.checkedOn)))){"재확인 날짜를 확인하십시오."}
    }
    fun update(ops:BizBusinessOps,provider:String,check:BizProviderAccessCheck,confirmed:Boolean,today:LocalDate):BizBusinessOps{
        require(confirmed){"직접 확인 후 저장하십시오."}
        validate(provider,check)
        require(!LocalDate.parse(check.checkedOn).isAfter(today)){"확인일은 미래일 수 없습니다."}
        return ops.copy(providerAccess=ops.providerAccess.orEmpty()+(provider to check))
    }
    fun summary(check:BizProviderAccessCheck?,today:LocalDate):String{
        if(check==null)return "미확인"
        return if(check.reviewOn.isNotBlank()&&!LocalDate.parse(check.reviewOn).isAfter(today))"재확인 예정 도래" else check.state
    }
}
