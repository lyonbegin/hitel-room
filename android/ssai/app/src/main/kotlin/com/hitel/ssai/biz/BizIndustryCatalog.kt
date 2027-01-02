package com.hitel.ssai.biz

import android.content.Context
import com.google.gson.Gson
import java.util.UUID

/** Historical user-provided service taxonomy; never a KSIC code or legal classification. */
internal data class BizIndustryEntry(val id:String,val platform:String,val major:String,val middle:String,val name:String,
    val kind:String,val group:String,val verification:String,val checked:String,val source:String,val mapping:String){
    val selectable get()=kind in setOf("업종","서비스")
}
internal data class BizIndustryIndex(val sourceFile:String,val sourceSha256:String,val asOf:String,val caution:String,val files:List<String>,val count:Int)
internal data class BizIndustryCatalog(val index:BizIndustryIndex,val entries:List<BizIndustryEntry>){
    init {
        require(index.count==899&&entries.size==index.count&&entries.map{it.id}.distinct().size==entries.size)
        require(entries.all{BizIndustryRules.validId(it.id)&&it.name.isNotBlank()&&it.group.isNotBlank()})
    }
    companion object{
        val files=listOf("industry_kmong.json","industry_soomgo.json","industry_place.json","industry_daangn.json")
        fun read(context:Context):BizIndustryCatalog=read{n->context.assets.open("biz/"+n).bufferedReader().use{it.readText()}}
        fun read(load:(String)->String):BizIndustryCatalog{
            val gson=Gson();val index=gson.fromJson(load("industry_catalog.json"),BizIndustryIndex::class.java)
            require(index.files==files&&index.sourceSha256.matches(Regex("[0-9a-f]{64}")))
            return BizIndustryCatalog(index,files.flatMap{gson.fromJson(load(it),Array<BizIndustryEntry>::class.java).toList()})
        }
    }
    fun selected(ids:List<String>)=entries.filter{it.selectable&&it.id in ids}
}
internal object BizIndustryRules{
    fun validId(id:String)=id.matches(Regex("[A-Z][A-Z0-9]{1,9}-[0-9]{4,6}"))
    fun validate(ids:List<String>){require(ids.size<=20&&ids.distinct().size==ids.size&&ids.all(::validId))}
    fun select(catalog:BizIndustryCatalog,ops:BizBusinessOps,ids:List<String>,confirmed:Boolean):BizBusinessOps{
        require(confirmed);validate(ids);require(ids.size+BizIndustrySupplement.selected(ops)<=BizIndustrySupplement.maxSelected){"원본 및 추가 업종 합계 20개까지 선택할 수 있습니다."};require(catalog.selected(ids).size==ids.size){"자료에 존재하는 실제 업종·서비스만 선택하십시오."}
        return ops.copy(industrySourceIds=ids)
    }
    fun actual(catalog:BizIndustryCatalog,ops:BizBusinessOps)=catalog.selected(ops.industrySourceIds.orEmpty())+BizIndustrySupplement.active(ops).map(BizIndustrySupplement::asEntry)
    val groups get()=byGroup.keys.toList()+"기타·미분류"
    private val common=setOf("고용","세무","개인정보","산업안전","소방","보험","전기")
    // Broad review suggestions, not rule applicability. Category aliases are not KSIC codes.
    private val byGroup=mapOf(
        "교육·레슨·시험" to setOf("학원","통학차량","놀이시설","체육","체육시설"),
        "수리·설치·인테리어" to setOf("건축","산업안전","환경","가스","승강기","영업시설"),
        "디자인·콘텐츠·미디어" to setOf("광고","통신판매","간판"),
        "IT·AI·프로그램" to setOf("개인정보","통신판매","광고"),
        "청소·미화·방역" to setOf("위생","환경","공중위생","산업안전"),
        "법률·노무·세무·금융" to setOf("개인정보","광고"),
        "숙박·음식·관광·레저" to setOf("식품","식품영업","식품위생","식품표시","공중위생","관광","문화","문화영업","체육","체육시설","영업시설","위생","가스","환경","간판"),
        "운송·이사·대여" to setOf("자동차","환경","건축"),
        "의료·건강·뷰티" to setOf("의료","약업","공중위생","위생","광고","체육","체육시설","환경"),
        "마케팅·영업·광고" to setOf("광고","통신판매","간판"),
        "웨딩·행사·제작" to setOf("소방","문화영업","광고","식품","영업시설"),
        "상담·심리·운세" to setOf("의료","광고","개인정보")
    )
    private val terms=listOf(
        Regex("동물|반려|펫|애견|애완|고양이|강아지") to setOf("동물"),
        Regex("부동산|중개|임대|공인중개") to setOf("부동산","건축"),
        Regex("약국|약사|의약") to setOf("약업"),
        Regex("음식|식당|카페|제과|제빵|식품|요리|축산|디저트") to setOf("식품","식품영업","식품위생","식품표시","영업시설","가스","환경","위생"),
        Regex("쇼핑|온라인|전자상거래|통신판매|스마트스토어|판매") to setOf("통신판매","소매"),
        Regex("노래방|노래연습|PC방|피시방|게임장") to setOf("문화","문화영업","소방"),
        Regex("학원|교습|과외|어린이|유아|통학") to setOf("학원","통학차량","놀이시설"),
        Regex("헬스|피트니스|수영|골프|체육|운동|스포츠") to setOf("체육","체육시설"),
        Regex("미용|네일|헤어|목욕|숙박|세탁") to setOf("공중위생","위생"),
        Regex("전기|가스|승강기|설비|건설|공사") to setOf("전기","가스","승강기","건축","산업안전"),
        Regex("자동차|정비|카센터") to setOf("자동차"),
        Regex("여행|관광") to setOf("관광")
    )
    fun suggested(entries:List<BizIndustryEntry>):Set<String>{
        if(entries.isEmpty())return emptySet()
        return common+entries.flatMap{e->byGroup[e.group].orEmpty()+terms.filter{it.first.containsMatchIn(e.name+" "+e.middle)}.flatMap{it.second}}
    }
}

internal data class BizSectorDutyEntry(val id:String,val category:String,val group:String,val title:String,val provider:String,
    val condition:String,val evidence:String,val preparation:String,val source:String,val asOf:String,val type:String,val warning:String)
internal data class BizSectorDutyCatalog(val sourceFile:String,val sourceSha256:String,val asOf:String,val entries:List<BizSectorDutyEntry>){
    init {require(entries.size==122&&entries.map{it.id}.distinct().size==entries.size&&entries.all{BizSectorDutyReview.validId(it.id)&&it.category in BizOperations.categories})}
    companion object{
        fun parse(json:String):BizSectorDutyCatalog=Gson().fromJson(json,BizSectorDutyCatalog::class.java).also{
            // Gson may bypass init; check required invariants again.
            require(it.entries.size==122&&it.entries.map{e->e.id}.distinct().size==122&&it.entries.all{e->BizSectorDutyReview.validId(e.id)&&e.category in BizOperations.categories})
            require(it.sourceSha256.matches(Regex("[0-9a-f]{64}")))
        }
        fun read(context:Context)=context.assets.open("biz/sector_duties.json").bufferedReader().use{parse(it.readText())}
    }
}
internal data class BizSectorReview(val state:String,val checkedOn:String,val note:String,val sourceHash:String,val profileHash:String)
internal object BizSectorDutyReview{
    val states=listOf("추가 확인 필요","사용자가 적용 확인","사용자가 미적용 확인")
    fun validId(id:String)=id.matches(Regex("D(16[4-9]|1[7-9][0-9]|2[0-7][0-9]|28[0-5])"))
    fun validate(id:String,c:BizSectorReview){
        require(validId(id)&&c.state in states&&BizCommon.validDate(c.checkedOn)&&c.note.isNotBlank()&&c.note.length<=500)
        require(c.sourceHash.matches(Regex("[0-9a-f]{64}"))&&c.profileHash.matches(Regex("[0-9a-f]{64}")))
    }
    fun profileHash(p:BizBusiness):String{
        val base=listOf(p.id,p.fields(),(p.ops?:BizBusinessOps()).identity,p.ops?.dutyFacts,p.ops?.industrySourceIds.orEmpty().sorted())
        val extra=p.ops?.let{ops->ops.industrySupplements.orEmpty().filter{it.selected}.sortedBy{it.id}.map{it to BizIndustrySupplement.current(it,ops)}}.orEmpty()
        return BizCollection.hash(if(extra.isEmpty())base else base+listOf(extra))
    }
    fun status(p:BizBusiness,e:BizSectorDutyEntry):String{
        val c=p.ops?.sectorReviews.orEmpty()[e.id]?:return "미검토"
        return if(c.sourceHash!=BizCollection.hash(e)||c.profileHash!=profileHash(p))"자료·조건 재확인 필요" else c.state
    }
    fun save(p:BizBusiness,e:BizSectorDutyEntry,state:String,date:String,note:String,confirmed:Boolean):BizBusinessOps{
        require(confirmed);val c=BizSectorReview(state,date,note.trim(),BizCollection.hash(e),profileHash(p))
        validate(e.id,c);val ops=p.ops?:BizBusinessOps()
        return ops.copy(sectorReviews=ops.sectorReviews.orEmpty()+(e.id to c))
    }
    fun event(p:BizBusiness,e:BizSectorDutyEntry,date:String,note:String,confirmed:Boolean):BizScheduleEvent{
        require(confirmed&&status(p,e)=="사용자가 적용 확인"&&BizCommon.validDate(date)&&note.isNotBlank()&&note.length<=140)
        require(BizReferences.safeUrl(e.source))
        return BizScheduleEvent(id="sector-"+UUID.nameUUIDFromBytes((e.id+"|"+date).toByteArray(Charsets.UTF_8)),title=e.title.take(120),category=e.category,date=date,
            source="사용자 확인 업종 검토 "+e.id+" / "+note.trim(),sourceUrl=e.source,preparationDays=14,sectorFingerprint=BizCollection.hash(p.ops?.sectorReviews.orEmpty().getValue(e.id)))
    }
    fun register(p:BizBusiness,e:BizSectorDutyEntry,date:String,note:String,catalog:BizSectorDutyCatalog,confirmed:Boolean):BizBusinessOps{
        val ops=p.ops?:BizBusinessOps()
        require(catalog.entries.any{it==e}){"원본 조사 자료를 다시 확인하십시오."}
        val event=event(p,e,date,note,confirmed)
        val existing=ops.events.firstOrNull{it.id==event.id}
        require(existing==null||(!eventCurrent(p,existing,catalog)&&existing.source!="사용자 수정 일정")){"동일 날짜의 현재 일정이 이미 있습니다."}
        // A freshly confirmed review must not silently inherit a prior completion.
        return ops.copy(events=ops.events.filterNot{it.id==event.id}+event)
    }
    fun eventCurrent(p:BizBusiness,event:BizScheduleEvent,catalog:BizSectorDutyCatalog?):Boolean{
        if(!event.id.startsWith("sector-")||event.source=="사용자 수정 일정")return true
        val id=event.source.removePrefix("사용자 확인 업종 검토 ").substringBefore(" / ")
        val entry=catalog?.entries?.firstOrNull{it.id==id}?:return false
        return event.sourceUrl==entry.source&&status(p,entry)=="사용자가 적용 확인"&&
            event.sectorFingerprint==p.ops?.sectorReviews.orEmpty()[id]?.let{BizCollection.hash(it)}&&
            event.id=="sector-"+UUID.nameUUIDFromBytes((id+"|"+event.date).toByteArray(Charsets.UTF_8))
    }

}
