package com.hitel.ssai

/** What a conversation is about when it is about calling someone. */
data class ServiceTask(
    val key:String="", val first:String="", val second:String="",val target:String="",val context:String="",
    val consent:Boolean=false,val version:Int=0,val record:String="",val followUp:Boolean=false
) {
    val missing get()=if(key=="call"&&first.isBlank())"어디로 전화할까요? 업체 이름이나 전화번호를 알려 주세요." else ""
}
