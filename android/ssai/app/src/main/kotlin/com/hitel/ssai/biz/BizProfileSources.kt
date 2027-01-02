package com.hitel.ssai.biz

/** The provider and data are chosen by the business owner, not returned by an auth API. */
internal data class BizIdentitySource(val provider:String,val datasetId:String,val row:Int,val column:String,
    val confirmedDate:String,val datasetHash:String,val valueHash:String)
internal object BizProfileSources {
    val fields=listOf("사업자등록번호","법인등록번호","대표자","사업장 주소","개업일","과세유형","보험 사업장관리번호")
    fun origin(provider:String)="기관 자료(사용자 지정): "+provider
    fun field(x:BizIdentity,f:String)=when(f){
        fields[0]->x.businessNumber;fields[1]->x.corporateNumber;fields[2]->x.representative;fields[3]->x.address
        fields[4]->x.opened;fields[5]->x.taxType;fields[6]->x.insuranceNumber;else->error("알 수 없는 사업장 항목")
    }
    fun normalize(f:String,value:String)=when(f){
        fields[0],fields[1]->value.trim().replace("-","").replace(" ","")
        else->value.trim()
    }
    fun replace(x:BizIdentity,f:String,value:String)=when(f){
        fields[0]->x.copy(businessNumber=value);fields[1]->x.copy(corporateNumber=value);fields[2]->x.copy(representative=value)
        fields[3]->x.copy(address=value);fields[4]->x.copy(opened=value);fields[5]->x.copy(taxType=value)
        fields[6]->x.copy(insuranceNumber=value);else->error("알 수 없는 사업장 항목")
    }
    fun cell(dataset:BizDataset,row:Int,col:String)=dataset.rows.getOrNull(row)?.getOrNull(dataset.columns.indexOf(col)).orEmpty()
    fun link(ops:BizBusinessOps,provider:String,datasetId:String,row:Int,col:String,f:String,date:String):BizBusinessOps{
        require(provider in BizProviderAuth.guides.map{it.name}&&f in fields&&BizCommon.validDate(date))
        require(!BizProviderAccess.publicOnly(provider)){"공개 소재지 조회는 사업자 기본정보의 증빙으로 연결하지 않습니다."}
        val d=ops.datasets.singleOrNull{it.id==datasetId&&it.origin==origin(provider)}?:error("해당 기관 자료를 먼저 가져오십시오.")
        val value=normalize(f,cell(d,row,col));require(value.isNotBlank()){"빈 값은 연결할 수 없습니다."}
        val identity=replace(ops.identity,f,value);BizOperations.validateIdentity(identity)
        val link=BizIdentitySource(provider,d.id,row,col,date,BizCollection.hash(d),BizCollection.hash(value))
        return ops.copy(identity=identity,identitySources=ops.identitySources.orEmpty()+(f to link))
    }
    fun valid(ops:BizBusinessOps,f:String):Boolean{
        val l=ops.identitySources.orEmpty()[f]?:return false
        if(BizProviderAccess.publicOnly(l.provider))return false
        val d=ops.datasets.singleOrNull{it.id==l.datasetId&&it.origin==origin(l.provider)}?:return false
        return l.datasetHash==BizCollection.hash(d)&&l.valueHash==BizCollection.hash(field(ops.identity,f))&&
            normalize(f,cell(d,l.row,l.column))==field(ops.identity,f)
    }
}
