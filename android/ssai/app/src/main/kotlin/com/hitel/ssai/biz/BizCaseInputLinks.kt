package com.hitel.ssai.biz

/** User-selected cell provenance. Does not represent provider authentication or a validated fact. */
internal data class BizCaseInputLink(val businessRef:String,val datasetId:String,val row:Int,val column:String,val datasetHash:String,val valueHash:String)
internal object BizCaseInputLinks{
    private fun normalized(s:String)=s.lowercase(java.util.Locale.ROOT).filter{it.isLetterOrDigit()}
    fun restricted(label:String):Boolean{
        val n=normalized(label)
        return BizPortalTransfer.secret(label)||n in setOf("성명","이름","주소","전화","휴대폰","email","계좌","주민번호","여권")||
            listOf("주민번호","주민등록번호","외국인등록번호","여권번호","개인정보","근로자명","직원명","직원이름","고객명","고객이름","지원자명","환자명","성명","전화번호","휴대전화","휴대폰번호","연락처","계좌번호","이메일","email","상세주소","건강정보","사업자등록번호","사업자번호","법인등록번호","사업장관리번호").any{it in n}
    }
    fun eligible(task:BizTask,p:BizBusiness?):List<BizDataset>{
        val all=p?.ops?.datasets.orEmpty()
        return all.filter{(it.category==task.domain||it.category=="공통")&&BizDatasetMapping.valid(it,all)&&it.columns.any{col->!restricted(col)}}
    }
    fun bind(task:BizTask,r:BizRecord,p:BizBusiness,datasetId:String,row:Int,col:String,field:String,confirmed:Boolean):BizRecord{
        require(confirmed&&r.taskId==task.id&&r.businessRef==p.id&&field in task.inputs&&!restricted(field)&&!restricted(col))
        val d=eligible(task,p).singleOrNull{it.id==datasetId}?:error("현재 사업장의 유효한 원본 자료를 선택하십시오.")
        val value=BizProfileSources.cell(d,row,col)
        require(value.isNotBlank()&&value.length<=4000){"복사할 값을 확인하십시오."}
        val mark=BizCaseInputLink(p.id,d.id,row,col,BizCollection.hash(d),BizCollection.hash(value))
        return r.copy(values=r.values+(field to value),inputLinks=r.inputLinks.orEmpty()+(field to mark))
    }
    fun valid(r:BizRecord,t:BizTask,p:BizBusiness?,field:String):Boolean{
        val link=r.inputLinks.orEmpty()[field]?:return false
        if(p==null||p.id!=r.businessRef||link.businessRef!=p.id||t.id!=r.taskId||field !in t.inputs||restricted(field)||restricted(link.column))return false
        val d=eligible(t,p).singleOrNull{it.id==link.datasetId}?:return false
        val v=BizProfileSources.cell(d,link.row,link.column)
        return v.isNotBlank()&&link.datasetHash==BizCollection.hash(d)&&link.valueHash==BizCollection.hash(v)&&v==r.values[field]
    }
    fun stale(r:BizRecord,t:BizTask,p:BizBusiness?)=r.inputLinks.orEmpty().keys.filterNot{valid(r,t,p,it)}
    /** A user edit converts that field to direct input; a vanished source remains linked and stale. */
    fun retained(r:BizRecord,values:Map<String,String>):Map<String,BizCaseInputLink>?=
        r.inputLinks?.filter{(field,link)->values[field]?.let{BizCollection.hash(it)==link.valueHash}==true}?.takeIf{it.isNotEmpty()}
    fun detach(r:BizRecord,field:String)=r.copy(inputLinks=(r.inputLinks.orEmpty()-field).takeIf{it.isNotEmpty()})
    fun validate(r:BizRecord){
        require(r.inputLinks.orEmpty().size<=50&&r.inputLinks.orEmpty().all{(f,d)->
            r.businessRef!=null&&d.businessRef==r.businessRef&&f.length in 1..200&&!restricted(f)&&!restricted(d.column)&&
                d.datasetId.length in 1..100&&d.row in 0..499&&d.column.length in 1..120&&
                d.datasetHash.matches(Regex("[0-9a-f]{64}"))&&d.valueHash.matches(Regex("[0-9a-f]{64}"))&&
                r.values[f]?.let{it.isNotBlank()&&BizCollection.hash(it)==d.valueHash}==true
        }){"업무 자료 출처 기록이 유효하지 않습니다."}
    }
}
