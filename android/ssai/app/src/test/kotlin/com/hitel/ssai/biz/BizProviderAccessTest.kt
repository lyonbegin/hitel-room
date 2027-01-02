package com.hitel.ssai.biz
import org.junit.Assert.*
import org.junit.Test
import java.time.LocalDate

class BizProviderAccessTest {
    @Test fun confirmationIsExplicitAndScopedToProfile(){
        val day=LocalDate.parse("2027-01-02")
        val check=BizProviderAccessCheck("직접 인증 확인","간편인증","2027-01-02","2027-02-02")
        val a=BizBusinessOps();val b=BizBusinessOps()
        assertTrue(runCatching{BizProviderAccess.update(a,"홈택스",check,false,day)}.isFailure)
        val saved=BizProviderAccess.update(a,"홈택스",check,true,day)
        BizOperations.validate(saved)
        assertEquals(check,saved.providerAccess?.get("홈택스"))
        assertEquals("2027-02-02",saved.events.single().date)
        val changed=BizProviderAccess.update(saved,"홈택스",check.copy(reviewOn="2027-02-03"),true,day)
        assertEquals("2027-02-03",changed.events.single().date)
        assertEquals(saved.events.single().id,changed.events.single().id)
        assertTrue(BizProviderAccess.remove(changed,"홈택스").events.isEmpty())
        assertTrue(b.providerAccess.orEmpty().isEmpty())
        assertEquals("재확인 예정 도래",BizProviderAccess.summary(check,LocalDate.parse("2027-02-02")))
        assertTrue(runCatching{BizProviderAccess.update(a,"홈택스",check.copy(checkedOn="2027-01-03"),true,day)}.isFailure)
        assertTrue(runCatching{BizProviderAccess.validate("홈택스",check.copy(method="미선택"))}.isFailure)
        assertTrue(runCatching{BizProviderAccess.validate("유사 사이트",check)}.isFailure)
    }
    @Test fun publicParcelLookupCannotBeMarkedAsBusinessAuthentication(){
        val day=LocalDate.parse("2027-01-02")
        val check=BizProviderAccessCheck("공개 조회 확인","공개 조회",day.toString())
        val ops=BizProviderAccess.update(BizBusinessOps(),"토지이음",check,true,day)
        assertEquals("공개 조회 확인",ops.providerAccess!!.getValue("토지이음").state)
        assertTrue(runCatching{BizProviderAccess.validate("토지이음",check.copy(state="직접 인증 확인",method="공동인증서"))}.isFailure)
        val parcel=BizDataset(id="parcel",name="열람",category="행정",columns=listOf("소재지"),rows=listOf(listOf("필지 주소")),origin=BizProfileSources.origin("토지이음"))
        assertTrue(runCatching{BizProfileSources.link(ops.copy(datasets=listOf(parcel)),"토지이음","parcel",0,"소재지","사업장 주소",day.toString())}.isFailure)
    }
}
