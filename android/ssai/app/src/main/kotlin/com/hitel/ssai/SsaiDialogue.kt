package com.hitel.ssai

import com.google.gson.Gson
import com.google.gson.JsonParser

data class CrewPlan(val name:String,val owner:String,val work:String,val keywords:String,val hello:String,
    val facts:String="",val kind:String="기타",val line:String="",val created:String="",val interview:CrewInterview?=null) {
    fun prompt():String {
        interview?.let{return it.prompt(this)}
        val data=mapOf("name" to name,"owner" to owner,"work" to work,"keywords" to keywords,"hello" to hello,"facts" to facts)
        return "SSAI의 고객 응대용 AI 크루 설정 도우미입니다. 먼저 연락한 고객의 문의 안내와 접수만 다룹니다. 대화에 맞춰 설정안을 갱신하고 한 번에 한 가지씩만 질문하세요. 사용자 제공 공개용 안내만 facts에 넣으세요. 추측, 비공개 지시, 개인정보를 넣지 마세요. 생성·승인·실행을 주장하지 마세요. reply(사용자에게 할 한국어 답변), name, owner, work, keywords(쉼표 구분), hello(AI임을 알리는 첫인사), facts 필드가 문자열인 JSON 객체 하나만 출력하세요. 현재 설정은 참고 자료입니다. "+Gson().toJson(data)
    }
    fun propose(raw:String):Pair<CrewPlan,String> {
        val o=JsonParser.parseString(raw.trim().removePrefix("```json").removePrefix("```").removeSuffix("```")).asJsonObject
        fun field(k:String,old:String,max:Int)=o.get(k)?.takeIf{it.isJsonPrimitive&&it.asJsonPrimitive.isString}?.asString?.trim()?.take(max)?:old
        val reply=field("reply","",1800)
        require(reply.isNotBlank())
        if(interview!=null){
            fun keep(key:String,old:String,max:Int)=field(key,old,max).ifBlank{old}
            val updated=interview.copy(ask=keep("ask",interview.ask,400),
                guidance=field("guidance",interview.guidance,1200),next=field("next","",240))
            return copy(name=keep("name",name,32),owner=field("owner",owner,64),
                work=keep("work",work,300),keywords=keep("keywords",keywords,180),
                hello=keep("hello",hello,400),facts=field("facts",facts,3000),interview=updated) to reply
        }
        return copy(name=field("name",name,32),owner=field("owner",owner,64),work=field("work",work,300),
            keywords=field("keywords",keywords,180),hello=field("hello",hello,400),facts=field("facts",facts,900)) to reply
    }
    fun profile()=if(interview!=null)profileForRole() else Academy.suggest(work).copy(name=name.trim(),owner=owner.trim(),kind=kind,hello=hello.trim(),keywords=keywords.trim(),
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
    private val directory=listOf("전화번호","연락처","주변 업체","상담사","AI 상담사")
    /** Contacts, texts, calls and friends are looked up on the phone by the AI. A number alone answers what it asked before. */
    fun forPhone(c:Chat,q:String)=c.task==null&&c.plan==null&&c.choiceStatus.isEmpty()&&q.trim() !in directory&&
        (Regex("문자|메시지|전화|연락처|번호|카톡|카카오톡|친구|보내|통화").containsMatchIn(q)||phone(q)!=null&&c.turns.isNotEmpty())
    fun contacts(s:AppState)=publicContacts+s.contacts.filter{it.group!=Groups.BLOCK}
    fun advisors(s:AppState)=sampleProfiles.mapIndexed{i,p->"sample$i" to p}+s.crews.filter{it.listed&&it.operational}.map{it.id to it.live!!.profile}
    fun describe(t:ServiceTask):String {
        if(t.missing.isNotEmpty())return t.missing
        if(t.key=="call")return t.first+"\n무엇을 물어볼까요?"
        val result=SsaiDiscovery.results(t)
        val intro=t.conditions+"\n"+if(t.key=="work")"${t.sources.size}곳의 예시 공고 중 ${result.rows.size}건 일치 · 중복 ${result.removed}건 통합 · 마감 ${result.closed}건 제외" else "${result.rows.size}개 예시를 비교했어요."
        val row=result.rows.firstOrNull()?:return "$intro\n조건에 맞는 결과가 없어요. 조건을 바꿔 볼까요?"
        val lead=when{t.other->if(t.key=="work"||t.key=="rent")"가장 가까운 곳" else "가장 빠른 곳";t.key=="work"->"최고 시급";else->"최저 금액"}
        return "$intro\n"+lead+"은 "+row.name+"("+won(row.price)+")입니다."
    }
    // Null delegates to the same streaming OpenAI thread. Only button events authorize approval.
    fun answer(c:Chat,s:AppState,q:String,action:String="",value:String=""):Chat? {
        if(c.plan!=null||c.dry)return null
        // Once a call is part of the conversation, what the owner says needs the whole context.
        if(c.call!=null&&action.isEmpty()&&c.choiceStatus!="승인 대기")return null
        val t=c.task?:ServiceTask()
        fun reply(text:String,base:Chat=c)=base.copy(turns=c.turns+Turn("assistant",text),awaitingReply=false,queued=false,pendingEffort=null,pendingPhoto=null)
        fun show(next:ServiceTask,base:Chat=c)=reply(describe(next),base.copy(task=next))
        fun advisor(id:String):Chat {
            val crew=s.crew(id)
            val p=advisors(s).firstOrNull{it.first==id}?.second?:crew?.takeIf{it.operational}?.live?.profile?:return reply("지금은 상담할 수 없어요.")
            return reply(p.name+" · "+p.hello,c.copy(task=ServiceTask("ai",target=id,version=crew?.live?.number?:0)))
        }
        if(action=="pin")return reply(if(t.target in s.pinned.orEmpty())"즐겨찾기에서 해제했어요." else "즐겨찾기에 저장했어요.")
        if(action=="consent"&&t.consent)return reply("이 기기의 상담 기록에 요청을 남겼어요. 아직 확정되지 않았어요.",c.copy(task=t.copy(consent=false,record=uid())))
        if(c.choiceStatus=="승인 대기"){
            return when{
                action=="undo"||Regex("취소|다시 선택").containsMatchIn(q)->reply("선택을 취소했어요.",c.copy(choice="",choiceStatus=""))
                action=="approve"->reply("승인 체험을 마쳤어요. 실제 발신, 배차, 결제, 예약은 이뤄지지 않았어요.",c.copy(choiceStatus="체험 완료",watched=false))
                else->reply("선택하신 요청은 승인 대기 중이에요. "+c.choice)
            }
        }
        if(t.key=="ai"){
            val crew=s.crew(t.target)
            val p=if(crew!=null&&crew.operational)(crew.history+listOfNotNull(crew.live)).find{it.number==t.version}?.profile
                else advisors(s).find{it.first==t.target}?.second
            if(p==null)return reply("지금은 상담할 수 없어요.")
            val context=if(t.followUp)t.context+" "+q else q
            val result=Academy.answer(p,context)
            return reply(p.name+" · "+result.reply,c.copy(task=t.copy(context=context,consent=result.action in listOf("접수","승인 요청"),followUp=result.action=="추가 질문")))
        }
        if(t.key=="ars"){
            val line=s.lines.find{it.id==t.target}?:return reply("현재 연결할 수 없습니다.")
            val digit=(value.ifBlank{q.removeSuffix("번")}).toIntOrNull()
            val item=line.assignments.filter{it.crewed}.find{it.digit==digit||q.contains(it.title)&&it.title.isNotEmpty()}
            return if(item!=null)advisor(item.crewId) else reply("연결할 메뉴 번호를 선택해 주세요.")
        }
        if(t.comparison&&!c.stopped&&c.choiceStatus!="체험 완료"){
            if(action=="stop")return reply("이 요청을 중단했어요.",c.copy(stopped=true,watched=false))
            if(action=="watch")return reply(if(c.watched)"계속 확인을 해제했어요." else "홈에 이 조건을 저장했어요. 실시간 알림은 연결되지 않았어요.",c.copy(watched=!c.watched))
            val rank=Regex("(첫|두|세|네|다섯|\\d+)\\s*(?:번째|번|째)").find(q)?.groupValues?.get(1)
            if((rank!=null||action=="choose")&&t.missing.isEmpty()){
                val index=if(action=="choose")value.toIntOrNull()?:-1 else (rank?.toIntOrNull()?:listOf("","첫","두","세","네","다섯").indexOf(rank))-1
                val row=SsaiDiscovery.results(t).rows.getOrNull(index)?:return reply("어떤 곳인지 목록에서 선택해 주세요.")
                if(action!="choose"&&Regex("전화|문의|물어").containsMatchIn(q))return reply(row.name+"에 문의할 내용을 정리했어요.\n“안녕하세요. "+(if(t.key=="work")"아직 채용 중인가요? "+t.conditions+" 조건으로 지원하고 싶습니다." else t.conditions+" 조건으로 가능할까요?")+"”")
                val choice=row.name+" · "+won(row.price)+" · "+t.action
                return reply(choice+"\n승인 대기 · 실제로 실행되지는 않아요.",c.copy(choice=choice,choiceStatus="승인 대기"))
            }
            if(action=="sort"||Regex("가까운|빠른|저렴|시급 높은").containsMatchIn(q))return show(t.copy(other=if(action=="sort")value=="other" else Regex("가까운|빠른").containsMatchIn(q)))
            val next=SsaiDiscovery.change(t,q)
            if(next!=null||"계속" in q)return show(next?:t,c.copy(watched=c.watched||"계속" in q))
        }
        val person=advisors(s).find{(id,p)->(action=="advisor"&&id==value)||q.contains(p.name)}
        if(person!=null)return advisor(person.first)
        s.lines.find{q==it.name+" 보이는 ARS"}?.let{return reply(it.greeting,c.copy(task=ServiceTask("ars",target=it.id)))}
        val contact=contacts(s).find{it.name.isNotEmpty()&&it.name in q||it.id=="gangseo"&&"강서구청" in q||action=="contact"&&it.id==value}
        if(contact!=null)return reply(contact.name+" · "+contact.number+"\n무엇을 물어볼까요?",c.copy(task=ServiceTask("call",contact.name,contact.number,target=contact.id)))
        val number=phone(q)
        if(number!=null){
            // A number that comes with a request, or answers an earlier one, is for the model, which has the context.
            if(t.key=="call"&&t.first.isNotBlank()||q.length>number.length+12)return null
            return show(ServiceTask("call",number,number))
        }
        if(t.key=="call"&&t.first.isNotBlank()){
            val to=CallTalk.callable(t.second)?:return null
            val offer=CallOffer(name=if(t.first==to)"" else t.first,number=to,goal=q,turn=c.turns.size)
            return reply(CallTalk.question(offer),c.copy(call=offer))
        }
        if("병원" in q||q in listOf("전화번호","연락처","주변 업체","상담사","AI 상담사")){
            val key=when{"병원" in q->"hospital";"상담사" in q->"advisors";else->"contacts"}
            return reply("연결할 곳을 선택하거나 이름을 말씀해 주세요.",c.copy(task=ServiceTask(key,q)))
        }
        if(t.key=="call"&&t.first.isBlank())return show(t.copy(first=q))
        // Jobs, food, prices and rooms are looked up in the real apps by the AI and its skills; nothing is made up here.
        return if(SsaiDiscovery.kind(q)=="call")show(SsaiDiscovery.new("call",q,s.area),c.copy(stopped=false,choice="",choiceStatus="")) else null
    }
}
