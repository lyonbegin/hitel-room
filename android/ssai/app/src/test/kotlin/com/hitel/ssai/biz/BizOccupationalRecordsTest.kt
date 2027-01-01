package com.hitel.ssai.biz
import org.junit.Assert.*
import org.junit.Test
class BizOccupationalRecordsTest{
    @Test fun healthReconcilesAndSuppressesSmallCounts(){
        val d=BizHealthAggregate("20","15","5","3","2027-01-02",confirmed=true)
        assertEquals(5,BizOccupationalRecords.health(d,false)["not_attended"])
        assertEquals(2,BizOccupationalRecords.health(d,false)["followup_open"])
        assertEquals(true,BizOccupationalRecords.health(d,true)["small_group_suppressed"])
        assertFalse(runCatching{BizOccupationalRecords.health(d.copy(attended="21"),false)}.isSuccess)
    }
    @Test fun ergoChecksTimeAndCount(){
        val d=BizErgoData("2027-01-02","480",listOf(BizErgoRow("공정 A","90","125","2.5")),"10","5",true)
        assertEquals(90,BizOccupationalRecords.ergo(d)["observation_minutes"])
        assertEquals("2.5",BizOccupationalRecords.ergo(d)["largest_recorded_load_kg"])
        assertFalse(runCatching{BizOccupationalRecords.ergo(d.copy(shiftMinutes="40"))}.isSuccess)
    }
}
