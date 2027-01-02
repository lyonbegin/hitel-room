package com.hitel.ssai.biz

/** Once a case belongs to a business, its records, drafts and evidence cannot be silently moved. */
internal object BizCaseScope {
    fun validate(previous:BizRecord?,next:BizRecord){
        require(next.businessRef==null||next.businessRef.isNotBlank()){"사업장 참조 확인 필요"}
        if(previous==null)return
        require(previous.permitCaseLink==next.permitCaseLink){"개별 인허가 업무 연결은 변경할 수 없습니다."}
        require(previous.id==next.id&&previous.taskId==next.taskId){"기존 업무 식별자를 변경할 수 없습니다."}
        require(previous.businessRef.isNullOrBlank()||previous.businessRef==next.businessRef){"연결된 사업장을 변경할 수 없습니다. 다른 사업장으로 새 업무를 만드십시오."}
    }
}
