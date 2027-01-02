package com.hitel.ssai.biz

import java.time.LocalDate
import java.time.YearMonth
import java.time.temporal.ChronoUnit
import java.util.UUID

/** These records stay in the encrypted business profile, never in profile_read/AI payloads. */
internal data class BizIdentity(
    val businessNumber:String="",val corporateNumber:String="",val representative:String="",
    val address:String="",val opened:String="",val taxType:String="",val insuranceNumber:String="",
    val registeredName:String?=null,val registeredType:String?=null,val registeredItems:String?=null,val registeredCode:String?=null
)
internal data class BizDataset(
    val id:String=UUID.randomUUID().toString(),val name:String,val category:String,
    val columns:List<String>,val rows:List<List<String>>,val origin:String,
    val importedAt:Long=System.currentTimeMillis(),val mapping:BizDatasetMappingProof?=null,val documentOrigin:BizDocumentOrigin?=null
)
internal data class BizScheduleEvent(
    val id:String=UUID.randomUUID().toString(),val title:String,val category:String,
    val date:String,val recurrence:String="none",val taskId:String="",val caseId:String="",
    val source:String="사용자 확인",val sourceUrl:String="",val completedDates:List<String> = emptyList(),
    val preparationDays:Int=7,val occurrenceCases:Map<String,String> = emptyMap(),val datasetFingerprint:String?=null,val sectorFingerprint:String?=null,
    val permitScopeKey:String?=null,val permitScopeFingerprint:String?=null,
    val scopeReviewId:String?=null,val scopeReviewFingerprint:String?=null
)
internal data class BizBusinessOps(
    val identity:BizIdentity=BizIdentity(),val datasets:List<BizDataset> = emptyList(),
    val events:List<BizScheduleEvent> = emptyList(),val remindersEnabled:Boolean=false,
    val identitySources:Map<String,BizIdentitySource>?=null,
    val providerAccess:Map<String,BizProviderAccessCheck>?=null,
    val grantProjects:List<BizGrantProject>?=null,
    val dutyFacts:BizDutyFacts?=null,val permitChecks:Map<String,BizIndustryPermitCheck>?=null,
    val industrySourceIds:List<String>?=null,val sectorReviews:Map<String,BizSectorReview>?=null,
    val industrySupplements:List<BizSupplementIndustry>?=null,val scopedPermitChecks:Map<String,BizScopedPermitCheck>?=null,
    val scopeReviewRecords:Map<String,BizScopeReviewRecord>?=null
)
internal data class BizOccurrence(val event:BizScheduleEvent,val date:LocalDate,val caseDeadline:Boolean=false){
    val completed get()=date.toString() in event.completedDates
}
internal object BizOperations {
    val categories=listOf("세무","노무","법무","행정","구인","광고","안전·보건관리","매장 운영","공통")
    val columns=mapOf(
        "세무" to listOf("거래일","구분","거래처","공급가액","세액","합계","증빙"),
        "노무" to listOf("직원 ID","성명","입사일","직무","보수월액","비고"),
        "법무" to listOf("문서 종류","상대방","체결일","만료일","비고"),
        "행정" to listOf("인허가명","기관","허가번호","발급일","유효기간"),
        "구인" to listOf("공고명","직무","모집인원","접수마감","면접일"),
        "광고" to listOf("플랫폼","캠페인","기간","광고비","노출","클릭","전환"),
        "안전·보건관리" to listOf("시설·공정","점검일","위험요인","조치","담당자"),
        "매장 운영" to listOf("항목","거래일","금액","내용"),
        "공통" to listOf("항목","내용","확인일","출처")
    )
    fun validateIdentity(x:BizIdentity){
        require(listOf(x.businessNumber,x.corporateNumber,x.representative,x.address,x.opened,x.taxType,x.insuranceNumber,x.registeredName.orEmpty(),x.registeredType.orEmpty(),x.registeredItems.orEmpty(),x.registeredCode.orEmpty()).all{it.length<=200})
        require(x.businessNumber.isBlank()||x.businessNumber.matches(Regex("[0-9]{10}"))){"사업자등록번호는 숫자 10자리입니다."}
        require(x.corporateNumber.isBlank()||x.corporateNumber.matches(Regex("[0-9]{13}"))){"법인등록번호는 숫자 13자리입니다."}
        require(x.opened.isBlank()||BizCommon.validDate(x.opened)){"개업일은 YYYY-MM-DD 형식입니다."}
    }
    fun validateDataset(x:BizDataset){
        require(x.name.isNotBlank()&&x.name.length<=160&&x.category in categories)
        x.documentOrigin?.let{require(it.label.isNotBlank()&&it.label.length<=160&&it.sha256.matches(Regex("[0-9a-f]{64}"))&&(it.method==null||it.method in setOf("pdf-text","image-ocr","pdf-ocr"))){"문서 출처 해시 확인 필요"}}
        require(x.columns.size in 1..40&&x.columns.all{it.isNotBlank()&&it.length<=120})
        require(x.columns.distinct().size==x.columns.size){"중복 열 이름을 수정하십시오."}
        require(x.rows.size in 1..500&&x.rows.all{r->r.size==x.columns.size&&r.all{it.length<=2000}})
        require(x.rows.sumOf{r->r.sumOf{it.length}}<=150000){"자료가 너무 큽니다. 분할하여 가져오십시오."}
    }
    fun validateEvent(x:BizScheduleEvent){
        require(x.title.isNotBlank()&&x.title.length<=120&&x.category in categories)
        require(BizCommon.validDate(x.date)&&x.recurrence in listOf("none","weekly","monthly","annual"))
        require(x.taskId.isBlank()||x.taskId.matches(Regex("B[0-9]{3}")))
        require(x.source.length<=300&&x.preparationDays in 0..90&&x.completedDates.size<=2000)
        require(x.datasetFingerprint==null||x.datasetFingerprint.matches(Regex("[0-9a-f]{64}")))
        require(x.sectorFingerprint==null||x.sectorFingerprint.matches(Regex("[0-9a-f]{64}")))
        require((x.permitScopeKey==null)==(x.permitScopeFingerprint==null))
        require(x.permitScopeKey==null||x.permitScopeKey.length<=100)
        require(x.permitScopeFingerprint==null||x.permitScopeFingerprint.matches(Regex("[0-9a-f]{64}")))
        require((x.scopeReviewId==null)==(x.scopeReviewFingerprint==null))
        require(x.scopeReviewId==null||BizIndustryRules.validId(x.scopeReviewId))
        require(x.scopeReviewFingerprint==null||x.scopeReviewFingerprint.matches(Regex("[0-9a-f]{64}")))
        require(x.scopeReviewId==null||(x.permitScopeKey==null&&x.taskId.isBlank()&&x.recurrence=="none"&&BizReferences.safeUrl(x.sourceUrl)))
        require(x.completedDates.all{BizCommon.validDate(it)})
        require(x.occurrenceCases.size<=500&&x.occurrenceCases.keys.all{BizCommon.validDate(it)})
    }
    fun validate(ops:BizBusinessOps){
        validateIdentity(ops.identity)
        ops.dutyFacts?.let(BizDuty::validate)
        BizIndustryRules.validate(ops.industrySourceIds.orEmpty())
        BizIndustrySupplement.validate(ops.industrySupplements.orEmpty())
        require(ops.industrySourceIds.orEmpty().size+BizIndustrySupplement.selected(ops)<=BizIndustrySupplement.maxSelected)
        require(ops.sectorReviews.orEmpty().size<=122)
        ops.sectorReviews.orEmpty().forEach{(id,c)->BizSectorDutyReview.validate(id,c)}
        require(ops.permitChecks.orEmpty().size<=BizIndustryPermit.rules.size)
        ops.permitChecks.orEmpty().forEach{(id,c)->BizIndustryPermit.validate(id,c)}
        require(ops.scopedPermitChecks.orEmpty().size<=899*BizIndustryPermit.rules.size)
        ops.scopedPermitChecks.orEmpty().forEach{(id,c)->BizScopedPermit.validate(id,c)}
        require(ops.scopeReviewRecords.orEmpty().size<=334)
        ops.scopeReviewRecords.orEmpty().forEach{(id,r)->BizScopeReview.validate(id,r)}
        require(ops.grantProjects.orEmpty().size<=100&&ops.grantProjects.orEmpty().distinctBy{it.id}.size==ops.grantProjects.orEmpty().size)
        ops.grantProjects.orEmpty().forEach(BizGrant::validate)
        require(ops.providerAccess.orEmpty().size<=BizProviderAuth.guides.size)
        ops.providerAccess.orEmpty().forEach{(provider,check)->BizProviderAccess.validate(provider,check)}
        require(ops.identitySources.orEmpty().size<=BizProfileSources.fields.size&&ops.identitySources.orEmpty().all{(f,l)->
            f in BizProfileSources.fields&&l.provider.length<=100&&l.datasetId.length<=100&&l.row in 0..499&&l.column.length<=120&&
                BizCommon.validDate(l.confirmedDate)&&l.datasetHash.matches(Regex("[0-9a-f]{64}"))&&l.valueHash.matches(Regex("[0-9a-f]{64}"))
        })
        require(ops.datasets.size<=30&&ops.events.size<=500)
        require(ops.datasets.map{it.id}.distinct().size==ops.datasets.size&&ops.events.map{it.id}.distinct().size==ops.events.size)
        ops.datasets.forEach(::validateDataset)
        require(ops.datasets.all{BizDatasetMapping.valid(it,ops.datasets)}){"표준 자료의 원본이 변경되거나 제거되었습니다. 표준 자료를 먼저 삭제하십시오."}
        ops.events.forEach(::validateEvent)
    }
    fun occurrences(event:BizScheduleEvent,from:LocalDate,to:LocalDate):List<BizOccurrence>{
        validateEvent(event);require(!to.isBefore(from)&&ChronoUnit.DAYS.between(from,to)<=366)
        val anchor=LocalDate.parse(event.date)
        if(to.isBefore(anchor))return emptyList()
        val initial=when(event.recurrence){
            "weekly"->(ChronoUnit.DAYS.between(anchor,from).coerceAtLeast(0)/7).toInt()
            "monthly"->ChronoUnit.MONTHS.between(YearMonth.from(anchor),YearMonth.from(from)).coerceAtLeast(0).toInt()
            "annual"->(from.year-anchor.year).coerceAtLeast(0)
            else->0
        }
        return buildList{
            for(i in initial..initial+370){
                val d=when(event.recurrence){"weekly"->anchor.plusWeeks(i.toLong());"monthly"->anchor.plusMonths(i.toLong());"annual"->anchor.plusYears(i.toLong());else->anchor}
                if(d.isAfter(to))break
                if(!d.isBefore(from))add(BizOccurrence(event,d))
                if(event.recurrence=="none")break
            }
        }
    }
    fun calendar(profile:BizBusiness,records:List<BizRecord>,catalog:BizCatalog?,from:LocalDate,to:LocalDate):List<BizOccurrence>{
        val own=profile.ops?.events.orEmpty().flatMap{occurrences(it,from,to)}
        val linked=records.filter{it.businessRef==profile.id}.flatMap{r->
            r.deadlines.orEmpty().mapNotNull{d->
                if(!BizCommon.validDate(d.date))return@mapNotNull null
                val date=LocalDate.parse(d.date)
                if(date.isBefore(from)||date.isAfter(to))return@mapNotNull null
                val cat=catalog?.tasks?.firstOrNull{it.id==r.taskId}?.domain?.takeIf{it in categories}?:"공통"
                BizOccurrence(BizScheduleEvent(id="case:"+r.id+":"+d.id,title=d.title,category=cat,date=d.date,taskId=r.taskId,caseId=r.id,source=d.source),date,true)
            }
        }
        return (own+linked).sortedWith(compareBy<BizOccurrence>{it.date}.thenBy{it.event.title})
    }
    fun complete(event:BizScheduleEvent,date:LocalDate,done:Boolean):BizScheduleEvent{
        require(occurrences(event,date,date).isNotEmpty())
        val dates=if(done)(event.completedDates+date.toString()).distinct() else event.completedDates-date.toString()
        return event.copy(completedDates=dates).also(::validateEvent)
    }
    fun officialJanuary2027()=listOf(
        BizScheduleEvent(id="official-nts-2027-01-withholding",title="원천세 신고·납부",category="세무",date="2027-01-11",taskId="B003",source="국세청 2027년 1월 세무일정 (사업장 적용 여부 사용자 확인)",sourceUrl=taxCalendar),
        BizScheduleEvent(id="official-nts-2027-01-vat",title="2026년 2기 부가세 확정 신고·납부",category="세무",date="2027-01-25",taskId="B007",source="국세청 2027년 1월 세무일정 (사업장 적용 여부 사용자 확인)",sourceUrl=taxCalendar)
    )
    const val taxCalendar="https://nts.go.kr/nts/ad/taxSchdul/selectList.do?mi=135747&taxMonth=01&taxYear=2027"
    val reminderOffsets=setOf(30L,14L,7L,3L,1L,0L)
    fun dueForReminder(x:BizOccurrence,today:LocalDate):Boolean=!x.completed&&
        (ChronoUnit.DAYS.between(today,x.date) in reminderOffsets||ChronoUnit.DAYS.between(x.date,today) in 1L..7L)
}
