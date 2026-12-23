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
internal class ReplyController(private val store:SsaiStore,private val backend:ChatReplier,private val scope:CoroutineScope) {
    private val sessions=HashMap<String,ReplySession>()
    fun session(chatId:String)=sessions.getOrPut(chatId){ReplySession()}
    private fun chat(id:String)=store.state.chats.find{it.id==id}
    private fun update(id:String,change:(Chat)->Chat){
        val c=chat(id)?:return
        store.update{it.putChat(change(c))}
    }
    fun run(chatId:String) {
        val s=session(chatId)
        val request=chat(chatId)?:return
        if(s.busy||!request.awaitingReply||request.turns.lastOrNull()?.role!="user")return
        val generation=++s.generation
        s.busy=true;s.error="";s.stream=""
        update(chatId){it.copy(queued=false)}
        s.job=scope.launch {
            try {
                val output=StringBuilder()
                backend.reply(request.turns,request.pendingPhoto,request.pendingEffort?:"low",request.plan){s.abort.set(it)}.collect{delta->
                    output.append(delta)
                    if(request.plan==null&&generation==s.generation)s.stream=output.toString()
                }
                ensureActive()
                if(generation!=s.generation)return@launch
                if(output.isBlank())throw java.io.IOException("AI 답변이 비어 있어요.")
                val proposal=request.plan?.propose(output.toString())
                val (text,asked)=if(proposal==null)CallTalk.split(AppTalk.split(output.toString()).first)else output.toString() to null
                val job=if(proposal==null&&asked==null)AppTalk.split(output.toString()).second else null
                val answer=when{
                    proposal!=null->Turn("assistant",proposal.second)
                    text.isBlank()&&asked!=null->Turn("assistant",CallTalk.question(CallTalk.verified(asked,request,SsaiDialogue.contacts(store.state))))
                    text.isBlank()&&job!=null->Turn("assistant",AppTalk.opening(job,job.skill.isNotEmpty()))
                    else->responseTurn(text)
                }
                update(chatId){it.copy(call=asked?.let{o->CallTalk.verified(o,it,SsaiDialogue.contacts(store.state)).copy(turn=it.turns.size)}?:it.call,
                    past=if(asked!=null&&it.call!=null&&it.call.status!=CallStatus.OFFERED)it.past.orEmpty()+it.call else it.past,
                    turns=it.turns+answer,plan=proposal?.first?:it.plan,job=if(job!=null)AppCenter.offer(it,request.turns.last().let{t->t.label?:t.text}.takeIf{t->"\n" !in t}.orEmpty(),job).job else it.job,awaitingReply=false,pendingPhoto=null,pendingEffort=null,updated=System.currentTimeMillis())}
                if(job!=null)AppCenter.begin(chatId)
            }catch(e:CancellationException){throw e}
            catch(e:Exception){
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
    val replies=ReplyController(store,SsaiBackends.create(application),viewModelScope)
    init{CallCenter.start(application);AppCenter.start(application)}
}
