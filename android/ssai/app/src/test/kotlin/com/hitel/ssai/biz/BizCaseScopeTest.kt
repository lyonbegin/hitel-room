package com.hitel.ssai.biz
import org.junit.Assert.*
import org.junit.Test

class BizCaseScopeTest{
    @Test fun onlyUnassignedCaseCanBeAssigned(){
        val unassigned=BizRecord("c","B001","업무")
        val a=unassigned.copy(businessRef="a")
        BizCaseScope.validate(null,a)
        BizCaseScope.validate(unassigned,a)
        BizCaseScope.validate(a,a.copy(draft="검토안"))
        assertTrue(runCatching{BizCaseScope.validate(a,a.copy(businessRef="b"))}.isFailure)
        assertTrue(runCatching{BizCaseScope.validate(a,a.copy(businessRef=null))}.isFailure)
        assertTrue(runCatching{BizCaseScope.validate(a,a.copy(taskId="B002"))}.isFailure)
    }
}
