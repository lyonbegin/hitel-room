package com.hitel.ssai

import android.app.Application
import android.content.Context
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import java.util.concurrent.atomic.AtomicReference
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.launch

/** Streams one assistant reply. [onOpen] hands over a function that drops the connection. */
internal fun interface ChatReplier {
    fun reply(turns:List<Turn>,photo:String?,effort:String,plan:CrewPlan?,onOpen:(()->Unit)->Unit):Flow<String>
}

/** An AI that can also ask the phone's apps for something while it answers. */
internal interface PhoneReplier:ChatReplier {
    fun replyIn(chat:Chat,onOpen:(()->Unit)->Unit):Flow<String>
    /** Sent between two parts of an answer: what came before is said now, the rest follows when the phone is done. */
    companion object { const val CUT="\u001e" }
}

/** Instrumented tests replace this so chat behaviour can be checked without the network. */
internal object SsaiBackends {
    var create:(Context)->ChatReplier={ChosenChatBackend(it)}
}

/** What one chat is doing right now. It outlives the chat screen. */
internal class ReplySession {
    var stream by mutableStateOf("")
    var busy by mutableStateOf(false)
    var error by mutableStateOf("")
    var job:Job?=null
    var generation=0
    val abort=AtomicReference<(()->Unit)?>(null)
}

/** Owns every running reply, so leaving the chat or rotating the screen does not cancel it. */
internal class ReplyController(private val store:SsaiStore,private val backend:ChatReplier,private val scope:CoroutineScope,
    /** What this phone knows by itself about one of the owner's details. */
    private val guess:(MyInfo.Item)->String={""}) {
    private val sessions=HashMap<String,ReplySession>()
    fun session(chatId:String)=sessions.getOrPut(chatId){ReplySession()}
    private fun chat(id:String)=store.state.chats.find{it.id==id}
    private fun update(id:String,change:(Chat)->Chat){
        val c=chat(id)?:return
        store.update{it.putChat(change(c))}
    }
    /** The AI has asked for the owner's details: the first question comes right after its answer. */
    private fun follow(c:Chat):Chat {
        val i=c.info?.takeIf{it.startsWith(MyInfoTalk.SOON)}?.removePrefix(MyInfoTalk.SOON)?:return c
        val first=MyInfo.Item.entries.find{it.name==i.substringBefore('|').substringBefore(',')}?:return c.copy(info=null)
        return c.copy(info=i,turns=c.turns+Turn("assistant",MyInfoTalk.question(first,java.util.Locale.getDefault().language=="ko",guess(first))))
    }
    fun run(chatId:String) {
        val s=session(chatId)
        val request=chat(chatId)?:return
        if(s.busy||!request.awaitingReply||request.turns.lastOrNull()?.role!="user")return
        val generation=++s.generation
        s.busy=true;s.error="";s.stream=""
        update(chatId){it.copy(queued=false)}
        var cut=false
        s.job=scope.launch {
            try {
                val output=StringBuilder();cut=false
                val phone=(backend as? PhoneReplier)?.takeIf{!request.dry&&request.plan==null&&request.pendingPhoto==null}
                val flow=if(phone!=null)phone.replyIn(request){s.abort.set(it)} else backend.reply(if(request.dry)request.turns.dropLast(1)+request.turns.last().let{it.copy(text=it.text+"\n\n(지금은 실행하지 않고 계획만 봅니다. 무엇을 어떤 순서로 할지, 필요한 정보와 확인받을 일이 무엇인지만 짧게 알려 주세요. //CALL이나 //APP 줄은 붙이지 마세요.)")} else request.turns,request.pendingPhoto,request.pendingEffort?:"low",request.plan){s.abort.set(it)}
                flow.collect{delta->
                    if(delta==PhoneReplier.CUT){
                        val said=responseTurn(output.toString());output.clear();if(generation==s.generation)s.stream=""
                        if(said.text.isNotBlank()){cut=true;update(chatId){it.copy(turns=it.turns+said)}}
                        return@collect
                    }
                    output.append(delta)
                    if(request.plan==null&&generation==s.generation)s.stream=output.toString()
                }
                ensureActive()
                if(generation!=s.generation)return@launch
                if(output.isBlank())throw java.io.IOException("AI 답변이 비어 있어요.")
                val proposal=request.plan?.propose(output.toString())
                val (text,offered)=if(proposal==null)CallTalk.split(AppTalk.split(output.toString()).first)else output.toString() to null
                // A plan never leads to a call or a tap, whatever the model wrote.
                val asked=offered.takeIf{!request.dry}
                val jobs=if(proposal==null&&asked==null&&!request.dry)AppTalk.split(output.toString()).second else emptyList()
                val answer=when{
                    proposal!=null->Turn("assistant",proposal.second)
                    text.isBlank()&&asked!=null->Turn("assistant",CallTalk.question(CallTalk.verified(asked,request,SsaiDialogue.contacts(store.state)+PhoneBasics.known())))
                    text.isBlank()&&jobs.isNotEmpty()->Turn("assistant",jobs.joinToString(", "){j->j.app}+"에서 할게요.")
                    else->responseTurn(text)
                }
                update(chatId){it.copy(call=asked?.let{o->CallTalk.verified(o,it,SsaiDialogue.contacts(store.state)+PhoneBasics.known()).copy(turn=it.turns.size)}?:it.call,
                    past=if(asked!=null&&it.call!=null&&it.call.status!=CallStatus.OFFERED)it.past.orEmpty()+it.call else it.past,
                    turns=it.turns+answer,plan=proposal?.first?:it.plan,awaitingReply=false,pendingPhoto=null,pendingEffort=null,updated=System.currentTimeMillis()).let{n->AppCenter.offer(n,request.turns.last().let{t->t.label?:t.text}.takeIf{t->"\n" !in t}.orEmpty(),jobs)}.let(::follow)}
                if(jobs.isNotEmpty())AppCenter.begin(chatId)
            }catch(e:CancellationException){if(cut)update(chatId){follow(it.copy(awaitingReply=false))};throw e}
            catch(e:Exception){
                if(cut)update(chatId){follow(it.copy(awaitingReply=false))}
                if(generation==s.generation)s.error=when{
                    e is java.net.SocketTimeoutException->"응답 시간이 길어졌어요."
                    e is java.net.UnknownHostException->"인터넷 연결을 확인해 주세요."
                    e is java.io.IOException&&e.message?.any{it in '가'..'힣'}==true->e.message.orEmpty()
                    request.plan!=null->"설정안을 받지 못했어요. 다시 시도하거나 아래에서 수정해 주세요."
                    else->"답변을 받지 못했어요. 다시 시도해 주세요."
                }
            }finally{
                if(generation==s.generation){s.busy=false;s.stream="";s.abort.set(null)}
            }
        }
    }
    /** Frees the screen at once. A read that is still waiting on the server is closed in the background. */
    fun stop(chatId:String) {
        val s=session(chatId)
        if(!s.busy)return
        s.generation++
        val abort=s.abort.getAndSet(null)
        s.job?.cancel();s.job=null
        s.busy=false;s.stream="";s.error="응답을 중지했어요."
        if(abort!=null)scope.launch(Dispatchers.IO){runCatching{abort()}}
    }
    /** Drops the last answer and asks again, for an answer the renderer could not draw. */
    fun regenerate(chatId:String) {
        val c=chat(chatId)?:return
        if(session(chatId).busy||c.turns.lastOrNull()?.role!="assistant")return
        update(chatId){it.copy(turns=it.turns.dropLast(1),awaitingReply=true)}
        run(chatId)
    }
    fun stopAll(){sessions.keys.toList().forEach{stop(it)}}
}

internal class SsaiViewModel(application:Application):AndroidViewModel(application) {
    val store=SsaiStore.get(application).also{it.reload()}
    val catalog=Catalog(application)
    val replies=ReplyController(store,SsaiBackends.create(application),viewModelScope){MyInfoBox.guess(application,it)}
    init{HomeFeed.start(application);CallCenter.start(application);AppCenter.start(application)}
}
