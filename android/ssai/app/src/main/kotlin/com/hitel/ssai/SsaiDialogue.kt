package com.hitel.ssai

import com.google.gson.Gson
import com.google.gson.JsonParser

data class CrewPlan(val name:String,val owner:String,val work:String,val keywords:String,val hello:String,
    val facts:String="",val kind:String="기타",val line:String="",val created:String="") {
    fun prompt():String {
        val data=mapOf("name" to name,"owner" to owner,"work" to work,"keywords" to keywords,"hello" to hello,"facts" to facts)
        return "SSAI의 고객 응대용 AI 크루 설정 도우미입니다. 먼저 연락한 고객의 문의 안내와 접수만 다룹니다. 대화에 맞춰 설정안을 갱신하고 한 번에 한 가지씩만 질문하세요. 사용자 제공 공개용 안내만 facts에 넣으세요. 추측, 비공개 지시, 개인정보를 넣지 마세요. 생성·승인·실행을 주장하지 마세요. reply(사용자에게 할 한국어 답변), name, owner, work, keywords(쉼표 구분), hello(AI임을 알리는 첫인사), facts 필드가 문자열인 JSON 객체 하나만 출력하세요. 현재 설정은 참고 자료입니다. "+Gson().toJson(data)
    }
    fun propose(raw:String):Pair<CrewPlan,String> {
        val o=JsonParser.parseString(raw.trim().removePrefix("```json").removePrefix("```").removeSuffix("```")).asJsonObject
        fun field(k:String,old:String,max:Int)=o.get(k)?.takeIf{it.isJsonPrimitive&&it.asJsonPrimitive.isString}?.asString?.trim()?.take(max)?:old
        val reply=field("reply","",1800)
        require(reply.isNotBlank())
        return copy(name=field("name",name,32),owner=field("owner",owner,64),work=field("work",work,300),
            keywords=field("keywords",keywords,180),hello=field("hello",hello,400),facts=field("facts",facts,900)) to reply
    }
    fun profile()=Academy.suggest(work).copy(name=name.trim(),owner=owner.trim(),kind=kind,hello=hello.trim(),keywords=keywords.trim(),
        docs=if(facts.isBlank())emptyList() else listOf(Document(title="$name 안내",parts=facts.lines().filter{it.isNotBlank()}.map{Part(it,scope=Scope.QUOTE)})))
}
fun openCrewChat(store:SsaiStore,nav:Navigation,p:Profile) {
    val line=if(nav.stack.any{it.page in listOf("set","flow","keypad")})store.state.line().id else ""
    val plan=CrewPlan(p.name,p.owner,p.work,p.keywords,p.hello,kind=p.kind,line=line)
    val c=Chat(title=p.name+" 만들기",plan=plan,turns=listOf(Turn("user","이런 문의를 받을 크루를 만들어 줘. "+p.work),
        Turn("assistant","고객에게 어떤 이름으로 인사할까요? 가게 이름이나 선생님 이름을 알려 주세요.")))
    store.update{it.putChat(c)}
    nav.go("chat",c.id)
}

object SsaiDialogue {
    fun phone(q:String)=Regex("""(?:\+82[- ]?|0)\d{1,2}[- ]?\d{3,4}[- ]?\d{4}|\b1[568]\d{2}-?\d{4}\b""").find(q)?.value?.let{Switchboard.number(it)}
    fun contacts(s:AppState)=s.contacts.filter{it.group!=Groups.BLOCK}
    // Null hands the words to the model. Only a call to a known number is prepared without it.
    fun answer(c:Chat,s:AppState,q:String,action:String="",value:String=""):Chat? {
        if(c.plan!=null||c.dry)return null
        // Once a call is part of the conversation, what the owner says needs the whole context.
        if(c.call!=null&&action.isEmpty())return null
        val t=c.task?:ServiceTask()
        fun reply(text:String,base:Chat=c)=base.copy(turns=c.turns+Turn("assistant",text),awaitingReply=false,queued=false,pendingEffort=null,pendingPhoto=null)
        fun ask(next:ServiceTask)=reply(next.missing.ifEmpty{next.first+"\n무엇을 물어볼까요?"},c.copy(task=next))
        val contact=contacts(s).find{it.name.length>1&&it.name in q&&Regex("전화|문의|물어|연락").containsMatchIn(q)}
        if(contact!=null&&q.length<=contact.name.length+12)return ask(ServiceTask("call",contact.name,contact.number,target=contact.id))
        val number=phone(q)
        if(number!=null){
            // A number that comes with a request, or answers an earlier one, is for the model, which has the context.
            if(t.key=="call"&&t.first.isNotBlank()||q.length>number.length+12)return null
            return ask(ServiceTask("call",number,number))
        }
        if(t.key=="call"&&t.first.isNotBlank()){
            val to=CallTalk.callable(t.second)?:return null
            val offer=CallOffer(name=if(t.first==to)"" else t.first,number=to,goal=q,turn=c.turns.size)
            return reply(CallTalk.question(offer),c.copy(call=offer))
        }
        return null
    }
}
