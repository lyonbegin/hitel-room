package com.hitel.ssai.biz

/** The provider and data are chosen by the business owner, not returned by an auth API. */
internal data class BizIdentitySource(val provider:String,val datasetId:String,val row:Int,val column:String,
    val confirmedDate:String,val datasetHash:String,val valueHash:String)
internal object BizProfileSources {
    val registrationFields=listOf("등록상호","등록업태","등록종목","등록업종코드")
    val fields=listOf("사업자등록번호","법인등록번호","대표자","사업장 주소","개업일","과세유형","보험 사업장관리번호")+registrationFields
    // New fields refer to business-registration records, not platform profile names.
    private val registrationProviders=setOf("홈택스","정부24")
    private val insuranceProviders=setOf("4대사회보험","건강보험 EDI","사회보험통합징수포털","고용·산재보험 토탈서비스")
    private val registryProviders=registrationProviders+setOf("인터넷등기소")
    fun allows(provider:String,f:String)=provider in BizProviderAuth.guides.map{it.name}&&!BizProviderAccess.publicOnly(provider)&&when(f){
        fields[0]->provider in registrationProviders+insuranceProviders
        fields[1],fields[2],fields[3]->provider in registryProviders
        fields[4],fields[5]->provider in registrationProviders
        fields[6]->provider in insuranceProviders
        in registrationFields->provider in registrationProviders
        else->false
    }
    fun origin(provider:String)="기관 자료(사용자 지정): "+provider
    fun field(x:BizIdentity,f:String)=when(f){
        fields[0]->x.businessNumber;fields[1]->x.corporateNumber;fields[2]->x.representative;fields[3]->x.address
        fields[4]->x.opened;fields[5]->x.taxType;fields[6]->x.insuranceNumber;
        fields[7]->x.registeredName.orEmpty();fields[8]->x.registeredType.orEmpty();fields[9]->x.registeredItems.orEmpty();fields[10]->x.registeredCode.orEmpty();else->error("알 수 없는 사업장 항목")
    }
    fun normalize(f:String,value:String)=when(f){
        fields[0],fields[1]->value.trim().replace("-","").replace(" ","")
        else->value.trim()
    }
    fun replace(x:BizIdentity,f:String,value:String)=when(f){
        fields[0]->x.copy(businessNumber=value);fields[1]->x.copy(corporateNumber=value);fields[2]->x.copy(representative=value)
        fields[3]->x.copy(address=value);fields[4]->x.copy(opened=value);fields[5]->x.copy(taxType=value)
        fields[6]->x.copy(insuranceNumber=value);
        fields[7]->x.copy(registeredName=value.ifBlank{null});fields[8]->x.copy(registeredType=value.ifBlank{null});fields[9]->x.copy(registeredItems=value.ifBlank{null});fields[10]->x.copy(registeredCode=value.ifBlank{null});else->error("알 수 없는 사업장 항목")
    }
    fun cell(dataset:BizDataset,row:Int,col:String)=dataset.rows.getOrNull(row)?.getOrNull(dataset.columns.indexOf(col)).orEmpty()
    fun link(ops:BizBusinessOps,provider:String,datasetId:String,row:Int,col:String,f:String,date:String):BizBusinessOps{
        require(provider in BizProviderAuth.guides.map{it.name}&&f in fields&&BizCommon.validDate(date))
        require(allows(provider,f)){"해당 기관의 자료는 이 사업자등록 항목에 연결할 수 없습니다."}
        val d=ops.datasets.singleOrNull{it.id==datasetId&&it.origin==origin(provider)}?:error("해당 기관 자료를 먼저 가져오십시오.")
        require(BizDatasetMapping.valid(d,ops.datasets)){"원본 자료가 변경되었습니다. 표준 매핑을 다시 확인하십시오."}
        val currentNumber=ops.identity.businessNumber
        val rowNumbers=d.columns.filter{it.trim() in setOf("사업자등록번호","사업자번호")}.map{normalize(fields[0],cell(d,row,it))}.filter{it.isNotBlank()}
        require(currentNumber.isBlank()||rowNumbers.all{it==currentNumber}){"선택한 행의 사업자등록번호가 현재 사업장과 다릅니다."}
        val value=normalize(f,cell(d,row,col));require(f!=fields[0]||currentNumber.isBlank()||value==currentNumber){"기존 사업자등록번호를 다른 번호로 변경할 수 없습니다. 사업장 정보를 직접 확인하십시오."};require(value.isNotBlank()){"빈 값은 연결할 수 없습니다."}
        val identity=replace(ops.identity,f,value);BizOperations.validateIdentity(identity)
        val link=BizIdentitySource(provider,d.id,row,col,date,BizCollection.hash(d),BizCollection.hash(value))
        return ops.copy(identity=identity,identitySources=ops.identitySources.orEmpty()+(f to link))
    }
    fun manual(ops:BizBusinessOps,identity:BizIdentity,hasCases:Boolean=false):BizBusinessOps{
        BizOperations.validateIdentity(identity)
        if(ops.identity.businessNumber.isNotBlank()&&ops.identity.businessNumber!=identity.businessNumber){
            require(!hasCases&&ops.datasets.isEmpty()&&ops.events.isEmpty()&&ops.identitySources.orEmpty().isEmpty()&&ops.providerAccess.orEmpty().isEmpty()&&ops.permitChecks.orEmpty().isEmpty()&&ops.scopedPermitChecks.orEmpty().isEmpty()&&ops.scopeReviewRecords.orEmpty().isEmpty()&&ops.sectorReviews.orEmpty().isEmpty()&&ops.grantProjects.orEmpty().isEmpty()&&ops.industrySupplements.orEmpty().isEmpty()){"기존 자료 또는 업무가 있는 사업장의 번호를 바꿀 수 없습니다. 다른 사업장을 새로 등록하십시오."}
        }
        val changed=fields.filter{field(ops.identity,it)!=field(identity,it)}.toSet()
        return ops.copy(identity=identity,identitySources=ops.identitySources?.filterKeys{it !in changed})
    }
    fun valid(ops:BizBusinessOps,f:String):Boolean{
        val l=ops.identitySources.orEmpty()[f]?:return false
        if(!allows(l.provider,f))return false
        val d=ops.datasets.singleOrNull{it.id==l.datasetId&&it.origin==origin(l.provider)}?:return false
        return BizDatasetMapping.valid(d,ops.datasets)&&l.datasetHash==BizCollection.hash(d)&&l.valueHash==BizCollection.hash(field(ops.identity,f))&&
            normalize(f,cell(d,l.row,l.column))==field(ops.identity,f)
    }
}
