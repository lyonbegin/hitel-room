package com.hitel.ssai.biz
import org.junit.Assert.*
import org.junit.Test

class BizTaxPortalTest{
    @Test fun taxRoutesAreTaskSpecific(){
        val ids=listOf("B003","B004","B005","B007","B008","B009","B010","B011","B012","B016","B017","B019","B021","B022","B025","B026","B028","B029","B030","B031")
        val routes=ids.map{BizPortals.route(it)!!}
        assertTrue(routes.all{BizReferences.safeUrl(it.url)})
        assertTrue(routes.filter{it.guideUrl.isNotBlank()}.all{BizReferences.safeUrl(it.guideUrl)})
        assertTrue(routes.map{it.instruction}.distinct().size>=13)
        assertTrue(BizPortals.route("B022")!!.url.contains("12100000016"))
        assertTrue(BizPortals.route("B028")!!.instruction.contains("전송하지 않습니다"))
    }
}
