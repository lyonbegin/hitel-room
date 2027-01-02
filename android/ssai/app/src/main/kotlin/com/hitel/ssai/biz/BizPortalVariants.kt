package com.hitel.ssai.biz

/** A secondary portal has its own encrypted case-local draft review; it never inherits primary checks. */
internal data class BizPortalVariantReview(val groups:Map<String,BizPortalTransferData>,val plan:BizPortalReviewPlan?=null)
internal object BizPortalVariants{
    const val primary="primary"
    fun choices(taskId:String):Map<String,BizPortalRoute>{
        val first=BizPortals.route(taskId)?:return emptyMap()
        return linkedMapOf(primary to first).apply{
            BizPortals.relatedLookup(taskId).forEach{route->
                val key=BizCollection.hash(listOf(route.name,route.url,route.mode))
                check(put(key,route)==null){"공식 경로 식별자 중복"}
            }
        }
    }
    fun select(taskId:String,key:String):BizPortalRoute=choices(taskId)[key]?:error("이 업무에 등록된 공식 경로를 선택하십시오.")
    fun view(r:BizRecord,key:String):BizRecord{
        select(r.taskId,key)
        if(key==primary)return r
        val previous=r.portalVariants.orEmpty()[key]
        return r.copy(portalTransfer=null,portalTransfers=previous?.groups,portalReviewPlan=previous?.plan)
    }
    fun store(original:BizRecord,key:String,updated:BizRecord):BizRecord{
        select(original.taskId,key)
        require(original.id==updated.id&&original.taskId==updated.taskId&&original.businessRef!=null&&updated.businessRef==original.businessRef)
        if(key==primary)return updated
        val next=original.copy(portalVariants=original.portalVariants.orEmpty()+(key to BizPortalVariantReview(BizPortalTransfer.groups(updated),updated.portalReviewPlan)))
        validate(next)
        return next
    }
    fun validate(r:BizRecord){
        val reviews=r.portalVariants.orEmpty()
        require(reviews.size<=10&&reviews.keys.all{it.matches(Regex("[0-9a-f]{64}"))})
        // Retain unavailable past route records as history: only choices() can reopen the active route.
        reviews.values.forEach{v->
            require(v.groups.size<=50&&v.groups.all{(k,d)->k==d.groupId&&d.businessRef==r.businessRef&&
                k.length in 1..100&&d.digest.matches(Regex("[0-9a-f]{64}"))&&d.checks.size<=500&&
                d.checks.keys.all{it.length in 1..160}&&d.checks.values.all{it in BizPortalTransfer.checks}})
            v.plan?.let{p->require(p.businessRef==r.businessRef&&p.groups.size in 1..50&&p.groups.distinct()==p.groups&&p.groups.all{it in v.groups}&&p.digest.matches(Regex("[0-9a-f]{64}")))}
        }
    }
}
