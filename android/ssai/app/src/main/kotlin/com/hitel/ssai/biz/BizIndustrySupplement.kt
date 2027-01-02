package com.hitel.ssai.biz

import java.util.UUID

/** User-added categories are business-local and must never be counted as the historical platform catalog. */
internal data class BizSupplementIndustry(val id:String,val name:String,val group:String,val detail:String="",val sourceLabel:String="직접 입력",
    val datasetId:String?=null,val row:Int?=null,val rowHash:String?=null,val selected:Boolean=false)

internal object BizIndustrySupplement{
    const val maximum=500
    const val maxSelected=20
    const val nameColumn="업종명"
    const val groupColumn="분류그룹"
    const val detailColumn="세부 영업"
    const val sourceColumn="출처 메모"
    val columns=listOf(nameColumn,groupColumn,detailColumn,sourceColumn)
    fun validate(entries:List<BizSupplementIndustry>){
        require(entries.size<=maximum&&entries.distinctBy{it.id}.size==entries.size)
        entries.forEach{e->
            require(runCatching{UUID.fromString(e.id).toString()==e.id}.getOrDefault(false))
            require(e.name.isNotBlank()&&e.name.length<=120&&e.group in BizIndustryRules.groups&&e.detail.length<=300&&e.sourceLabel.isNotBlank()&&e.sourceLabel.length<=200)
            if(e.datasetId==null)require(e.row==null&&e.rowHash==null) else require(e.datasetId.isNotBlank()&&e.datasetId.length<=100&&e.row!=null&&e.row in 0..499&&e.rowHash?.matches(Regex("[0-9a-f]{64}"))==true)
        }
    }
    private fun rowHash(d:BizDataset,row:Int)=d.rows.getOrNull(row)?.let{BizCollection.hash(listOf(d.id,d.columns,it))}
    fun current(e:BizSupplementIndustry,ops:BizBusinessOps):Boolean{
        if(e.datasetId==null)return true
        val d=ops.datasets.singleOrNull{it.id==e.datasetId}?:return false
        val row=e.row?:return false
        return e.rowHash!=null&&e.rowHash==rowHash(d,row)
    }
    fun selected(ops:BizBusinessOps)=ops.industrySupplements.orEmpty().count{it.selected}
    fun active(ops:BizBusinessOps)=ops.industrySupplements.orEmpty().filter{it.selected&&current(it,ops)}
    fun asEntry(e:BizSupplementIndustry)=BizIndustryEntry("USER-"+e.id,"사용자 추가","",e.detail,e.name,"업종",e.group,
        "사용자 확인 분류","", "", "공식 분류 아님")
    private fun updated(ops:BizBusinessOps,entries:List<BizSupplementIndustry>):BizBusinessOps{
        validate(entries)
        require(ops.industrySourceIds.orEmpty().size+entries.count{it.selected}<=maxSelected){"원본 및 추가 업종 합계 20개까지 선택할 수 있습니다."}
        return ops.copy(industrySupplements=entries)
    }
    fun manual(ops:BizBusinessOps,name:String,group:String,detail:String,source:String,confirmed:Boolean):BizBusinessOps{
        require(confirmed)
        val e=BizSupplementIndustry(UUID.randomUUID().toString(),name.trim(),group,detail.trim(),source.trim().ifBlank{"직접 입력"})
        require(ops.industrySupplements.orEmpty().none{it.datasetId==null&&it.name==e.name&&it.group==e.group&&it.detail==e.detail}){"동일한 직접 입력 업종이 있습니다."}
        return updated(ops,ops.industrySupplements.orEmpty()+e)
    }
    fun eligible(d:BizDataset)=d.category=="공통"&&nameColumn in d.columns
    fun preview(d:BizDataset):List<BizSupplementIndustry>{
        BizOperations.validateDataset(d);require(eligible(d)){"공통 업종표의 업종명 열이 필요합니다."}
        fun cell(row:List<String>,col:String)=row.getOrNull(d.columns.indexOf(col)).orEmpty().trim()
        val rows=d.rows.mapIndexedNotNull{i,r->
            val name=cell(r,nameColumn)
            if(name.isBlank())return@mapIndexedNotNull null
            val group=cell(r,groupColumn).ifBlank{"기타·미분류"}
            require(group in BizIndustryRules.groups){"${i+1}행의 분류그룹을 확인하십시오. 허용 목록에 없으면 기타·미분류를 입력하십시오."}
            val note=cell(r,sourceColumn).ifBlank{d.name}
            BizSupplementIndustry(UUID.nameUUIDFromBytes((d.id+"|"+i).toByteArray(Charsets.UTF_8)).toString(),name,group,cell(r,detailColumn),note,d.id,i,rowHash(d,i))
        }
        require(rows.isNotEmpty());validate(rows);return rows
    }
    fun import(ops:BizBusinessOps,datasetId:String,expectedHash:String,confirmed:Boolean):BizBusinessOps{
        require(confirmed)
        val d=ops.datasets.singleOrNull{it.id==datasetId}?:error("원본 표가 없습니다.")
        require(BizCollection.hash(d)==expectedHash){"원본 표가 변경되었습니다. 가져오기 전 다시 확인하십시오."}
        val old=ops.industrySupplements.orEmpty()
        val rows=preview(d).map{r->r.copy(selected=old.any{it.id==r.id&&it.rowHash==r.rowHash&&it.selected})}
        return updated(ops,old.filterNot{it.datasetId==datasetId}+rows)
    }
    fun select(ops:BizBusinessOps,id:String,selected:Boolean):BizBusinessOps{
        val old=ops.industrySupplements.orEmpty();val e=old.singleOrNull{it.id==id}?:error("추가 업종이 없습니다.")
        require(!selected||current(e,ops)){"원본 자료를 다시 가져온 뒤 선택하십시오."}
        return updated(ops,old.map{if(it.id==id)it.copy(selected=selected) else it})
    }
    fun remove(ops:BizBusinessOps,id:String,confirmed:Boolean):BizBusinessOps{
        require(confirmed&&ops.industrySupplements.orEmpty().any{it.id==id})
        return updated(ops,ops.industrySupplements.orEmpty().filterNot{it.id==id})
    }
}
