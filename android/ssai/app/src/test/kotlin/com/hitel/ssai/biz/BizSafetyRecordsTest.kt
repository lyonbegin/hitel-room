package com.hitel.ssai.biz

import org.junit.Assert.*
import org.junit.Test

class BizSafetyRecordsTest{
    @Test fun comparesNumericEqualityAndRejectsDifferentUnits(){
        val r=BizRecord("c","B130","측정")
        val h=BizSafetyRecords.measurementHeader+"\n"
        val d=BizSafetyRecordsData(measurements=h+"a\t2.0\tunit\t2\tunit\t입력출처\t\nb\t3\tunit\t2\tunit\t입력출처\t")
        val result=BizSafetyRecords.measurementSummary(r,BizContext(),d)
        assertEquals(1,result["equal"]);assertEquals(1,result["over"]);assertEquals(false,result["compliance_verified"])
        assertTrue(runCatching{BizSafetyRecords.measurements(r,BizContext(),d.copy(measurements=h+"a\t2\tunit\t2\tother\t자료\t"))}.isFailure)
    }
    @Test fun attendanceRequiresActualConfirmationAndConsistentMinutes(){
        val d=BizSafetyRecordsData(trainingDate="2027-01-10",start="09:00",end="10:00",topic="교육",trainerAlias="담당",hazardNotes="사용자 기록",
            attendance=BizSafetyRecords.attendanceHeader+"\na\t60\t참석\nb\t30\t부분참석\nc\t0\t미확인",confirmedSession=true)
        val result=BizSafetyRecords.trainingSummary(d,true)
        assertEquals(3,result["row_count"]);assertEquals(false,result["completion_verified"])
        assertTrue(runCatching{BizSafetyRecords.attendance(d.copy(confirmedSession=false))}.isFailure)
        assertTrue(runCatching{BizSafetyRecords.attendance(d.copy(attendance=BizSafetyRecords.attendanceHeader+"\na\t61\t참석"))}.isFailure)
    }
}
