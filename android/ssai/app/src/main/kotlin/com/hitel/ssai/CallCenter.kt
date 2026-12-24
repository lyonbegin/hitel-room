package com.hitel.ssai

import android.Manifest
import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.content.pm.PackageManager
import android.os.Build
import android.os.Handler
import android.os.Looper
import android.os.SystemClock
import android.telephony.TelephonyManager
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.core.content.ContextCompat
import com.aicallagent.app.CallAccessibilityService
import com.aicallagent.app.CallHost
import com.aicallagent.app.local.LocalModelRuntime
import com.aicallagent.app.local.ReplyEngine
import com.aicallagent.app.local.ReplyRequest
import com.aicallagent.app.model.AutoReplyFlow
import com.aicallagent.app.model.CallConversation
import java.util.concurrent.Executors

/** The call the AI is on right now, for the screens. */
data class LiveCall(val incoming:Boolean,val who:String,val status:CallStatus,val lines:List<Turn> = emptyList(),val chatId:String="",
    val owner:Boolean=false,val stuck:Boolean=false)

/** One place where chats, the switchboard and the phone meet. Lives as long as the process, like the accessibility service. */
object CallCenter:CallHost {
    private lateinit var app:Context
    private val store get()=SsaiStore.get(app)
    private val main=Handler(Looper.getMainLooper())
    private val worker=Executors.newSingleThreadExecutor()
    private var started=false
    var live by mutableStateOf<LiveCall?>(null);private set
    private var desk:CallDesk?=null
    private var offer:CallOffer?=null
    private var line:PhoneLine?=null
    private var began=0L
    private var connected=false
    private var outgoingTroubles=0
    private var caller="";private var callerAt=0L
    private var cloud:CloudReplyEngine?=null

    /** The number of the call the owner is on in person, empty when unknown. Video can be added to it. */
    var ownCall by mutableStateOf<String?>(null);private set
    private var offhook=false
    // The AI needs a moment to take a call; only then is it clear that the owner is talking.
    private val ownCallCheck=Runnable{if(offhook&&live==null&&!CallAccessibilityService.holdsCall()){ownCall=caller;if(FaceCall.state==null)FaceCall.offer(app,callerName(),caller) else FaceCaptions.resume()}}
    @JvmStatic fun host(context:Context):CallHost {start(context);return this}
    @Synchronized fun start(context:Context) {
        if(started)return
        started=true
        app=context.applicationContext
        AiRoute.move(app)
        // Only the phone app's own state change is trusted for the caller's number; it needs the call log permission.
        val receiver=object:BroadcastReceiver(){
            @Suppress("DEPRECATION") override fun onReceive(c:Context,i:Intent){
                if(i.action!=TelephonyManager.ACTION_PHONE_STATE_CHANGED)return
                when(i.getStringExtra(TelephonyManager.EXTRA_STATE)){
                    TelephonyManager.EXTRA_STATE_OFFHOOK->if(!offhook){offhook=true;if(FaceCall.redialing)FaceCall.dialed();main.postDelayed(ownCallCheck,3500)}
                    TelephonyManager.EXTRA_STATE_IDLE->{offhook=false;main.removeCallbacks(ownCallCheck);ownCall=null;FaceCall.withdraw(app);if(FaceCall.redialing)FaceCall.dialAgain() else FaceCall.close()}
                }
                val n=i.getStringExtra(TelephonyManager.EXTRA_INCOMING_NUMBER)
                if(!n.isNullOrBlank()){caller=n;callerAt=SystemClock.uptimeMillis()}
            }
        }
        ContextCompat.registerReceiver(app,receiver,IntentFilter(TelephonyManager.ACTION_PHONE_STATE_CHANGED),ContextCompat.RECEIVER_EXPORTED)
        // A call that was running when the app was closed can no longer report back.
        main.post{if(live==null)store.state.chats.filter{it.call?.status?.active==true}.forEach{c->change(c.id){it.copy(status=CallStatus.FAILED)}}}
    }
    private fun granted(p:String)=ContextCompat.checkSelfPermission(app,p)==PackageManager.PERMISSION_GRANTED

    // ---- What is still missing before a call can work ----
    data class Need(val key:String,val title:String,val detail:String,val ok:Boolean,val required:Boolean=true)
    fun needs(context:Context):List<Need> {
        start(context)
        val local=CallPrefs.local(app)
        return listOf(
            Need("phone","삼성 전화를 기본 전화 앱으로 사용","갤럭시의 텍스트 통화로 응대합니다. Android 12 이상이 필요합니다.",Build.VERSION.SDK_INT>=31&&CallAccessibilityService.isSamsungPhone(app)),
            Need("permission","전화 권한","전화 상태 확인, 받기와 끊기, 걸기에 사용합니다.",listOf(Manifest.permission.READ_PHONE_STATE,Manifest.permission.ANSWER_PHONE_CALLS,Manifest.permission.CALL_PHONE).all(::granted)),
            Need("access","접근성에서 SSAI 켜기","삼성 통화 화면에서 텍스트 통화를 누르고 글을 입력하는 데 사용합니다.",CallAccessibilityService.isServiceConnected()),
            Need("model","전화에 쓸 AI",if(local)"폰에 있는 모델이 필요합니다." else "설정 › AI에서 쓸 AI를 확인해 주세요.",
                if(local)runCatching{LocalModelRuntime.get(app).hasModel()}.getOrDefault(false) else AiRoute.ready(app,AiUse.CALL)),
            Need("number","발신 번호 확인 (선택)","누가 전화했는지에 따라 다르게 받고 기록에 남깁니다. 허용하지 않으면 모든 전화를 같은 방식으로 받습니다.",granted(Manifest.permission.READ_CALL_LOG),false),
            Need("notice","알림 (선택)","통화 중 이어받기 버튼과 결과를 알립니다.",Build.VERSION.SDK_INT<33||granted("android.permission.POST_NOTIFICATIONS"),false))
    }
    fun ready(context:Context)=needs(context).none{it.required&&!it.ok}
    fun setLive(context:Context,on:Boolean){start(context);CallPrefs.setLive(app,on);CallAccessibilityService.sync()}

    // ---- Calls placed from a chat ----
    private fun change(chatId:String,edit:(CallOffer)->CallOffer){
        val c=store.state.chats.find{it.id==chatId}?:return
        val o=c.call?:return
        store.update{it.putChat(c.copy(call=edit(o)))}
    }
    /** Starts the call the owner has just agreed to. Returns what is in the way, or null. */
    fun place(context:Context,chatId:String):String? {
        start(context)
        val o=store.state.chats.find{it.id==chatId}?.call?:return "전화할 내용을 찾지 못했어요."
        val number=CallTalk.callable(o.number)?:return "전화번호를 확인해 주세요."
        if(AppCenter.live!=null)return "지금 "+AppCenter.live!!.app+"에서 일하고 있어요. 끝나면 다시 말씀해 주세요."
        if(live!=null)return "지금 다른 통화를 처리하고 있어요. 끝나면 다시 말씀해 주세요."
        needs(app).firstOrNull{it.required&&!it.ok}?.let{return "전화를 걸려면 준비가 필요해요. "+it.title+"부터 확인해 주세요."}
        offer=o;desk=null;connected=false;began=System.currentTimeMillis();outgoingTroubles=0
        live=LiveCall(false,o.who,CallStatus.PREPARING,chatId=chatId)
        change(chatId){it.copy(status=CallStatus.PREPARING,started=began)}
        if(!CallAccessibilityService.requestOutgoing(number)){
            if(live!=null){live=null;offer=null;change(chatId){it.copy(status=CallStatus.OFFERED)}}
            return "지금은 전화를 걸 수 없어요. 통화 중인지, 삼성 텍스트 통화를 쓸 수 있는 기기인지 확인해 주세요."
        }
        return null
    }
    override fun outgoingStatus(status:String) {
        val l=live?:return
        if(l.incoming)return
        when(status){
            "OUTGOING_PREPARING"->show(l.copy(status=CallStatus.PREPARING))
            "OUTGOING_DIALING"->{show(l.copy(status=CallStatus.DIALING));change(l.chatId){it.copy(status=CallStatus.DIALING)}}
            "OUTGOING_CONNECTED"->{connected=true;show(l.copy(status=CallStatus.TALKING));change(l.chatId){it.copy(status=CallStatus.TALKING)}}
            "OUTGOING_CONNECTION_UNCONFIRMED"->Unit
            else->outgoingFinished(l)
        }
    }
    private fun outgoingFinished(l:LiveCall) {
        val o=offer?:return
        live=null;offer=null
        clearNotice()
        val ended=System.currentTimeMillis()
        val heard=l.lines.any{it.role=="user"}
        val done=connected&&heard
        val record=Record(crewName="대신 전화",caller=o.who,channel=Record.OUTGOING,time=began,turns=l.lines,status=if(done)"통화 완료" else "연결 안 됨",closed=done,pending=false,context=o.goal)
        store.update{s->s.putRecord(record).let{n->if(!done)n else n.putCard(WorkCard(kind="확인 전화",title=o.who+"에 전화함",who=o.who,number=o.number,state=WorkState.DONE,from=Record.OUTGOING,record=record.id,chat=l.chatId,note=o.goal))}}
        change(l.chatId){it.copy(status=if(done)CallStatus.DONE else CallStatus.FAILED,lines=l.lines,ended=ended,recordId=record.id)}
        if(!done){
            reply(l.chatId,if(connected)"전화는 연결됐지만 상대방의 답을 듣지 못했어요. 다시 걸까요?" else "전화가 연결되지 않았어요. 다시 걸까요?",o.copy(id=uid(),status=CallStatus.OFFERED,lines=emptyList(),started=0,ended=0,recordId=""))
        }else if(CallPrefs.local(app)){
            // The owner chose to keep calls on the phone, so the words are not sent out to be summarised.
            reply(l.chatId,"통화가 끝났어요. 통화 내용은 이 휴대폰에만 저장했어요. 아래에서 확인해 주세요.",null)
        }else worker.execute{
            val raw=runCatching{CallAi.complete(app,CallTalk.outgoingSummary,listOf("user" to "용건: ${o.goal}\n상대: ${o.who} (${o.number})\n기록:\n"+CallTalk.transcript(l.lines,o.who)),40000)}.getOrNull()
            val (text,next)=CallTalk.split(raw.orEmpty())
            main.post{
                if(text.isNotBlank())store.update{s->s.cards.find{it.record==record.id}?.let{s.putCard(it.copy(note=text))}?:s}
                val clean=text.ifBlank{"통화가 끝났어요. 요약은 만들지 못했어요. 아래 통화 내용을 확인해 주세요."}
                store.update{s->s.records.find{it.id==record.id}?.let{s.putRecord(it.copy(summary=clean))}?:s}
                reply(l.chatId,clean,next?.copy(name=o.name.ifBlank{next.name},number=o.number))
            }
        }
        notice(l.chatId,"chat",if(done)"통화가 끝났어요" else "전화가 연결되지 않았어요",o.who)
        main.post{CallAccessibilityService.sync()}
    }
    /** Puts the outcome into the chat the call came from. A new proposal still needs its own yes. */
    private fun reply(chatId:String,text:String,next:CallOffer?) {
        store.update{s->
            val c=s.chats.find{it.id==chatId}?:return@update s
            val turns=c.turns+Turn("assistant",text)
            s.putChat(c.copy(turns=turns,updated=System.currentTimeMillis(),past=if(next!=null&&c.call!=null)c.past.orEmpty()+c.call else c.past,
                call=next?.copy(turn=turns.lastIndex)?:c.call))
        }
    }

    // ---- Calls the AI takes ----
    override fun engine():ReplyEngine=if(CallPrefs.local(app))LocalModelRuntime.get(app) else cloud?:CloudReplyEngine(app).also{cloud=it}
    private fun phoneLine()=store.state.line()
    override fun answersCalls()=CallPrefs.live(app)&&phoneLine().enabled
    override fun ringing(){if(SystemClock.uptimeMillis()-callerAt>5000)caller=""}
    override fun wantsCall(ringingMs:Long):Boolean {
        if(live!=null||!answersCalls())return false
        val l=phoneLine()
        return Switchboard.incoming(store.state,l,caller,koreaNow(),ringingMs>=l.seconds(Switchboard.now(store.state,l,koreaNow()))*1000L).action!=Action.SKIP
    }
    override fun begin(incoming:Boolean):CallHost.Line {
        if(!incoming)return CallHost.Line(offer?.let{CallTalk.outgoingOpening(it)}?:"안녕하세요. AI 비서입니다.",false)
        val l=phoneLine()
        val decision=Switchboard.incoming(store.state,l,caller,koreaNow(),true)
        val d=CallDesk(store.state,l,decision,if(CallPrefs.local(app))900 else 5000)
        desk=d;line=l;began=System.currentTimeMillis();connected=true
        val who=Switchboard.number(caller)?.let{n->store.state.contacts.find{Switchboard.number(it.number)==n}?.name?:l.exceptions.find{Switchboard.number(it.number)==n}?.name?.ifBlank{null}?:CallTalk.pretty(n)}?:"번호 확인 안 됨"
        show(LiveCall(true,who,CallStatus.TALKING))
        // The address has to be on its way before the first words speak of it.
        if(d.video)video(d)
        val hello=d.opening()
        return CallHost.Line(hello.text,hello.end)
    }
    override fun request(history:List<CallConversation.Message>):ReplyRequest {
        val said=history.lastOrNull()?.content.orEmpty()
        desk?.let{it.route(said);if(it.video)video(it) else if(it.calling)callOwner()}
        val system=desk?.prompt(said)?:CallTalk.outgoingPrompt(offer?:CallOffer())
        // Bytes bound tokens from above; the on-phone model holds 8192 tokens.
        return ReplyRequest.of(system,history,if(CallPrefs.local(app))16000 else 60000)
    }
    /** The caller chose the video on the menu: the address goes out by itself and the owner is asked to come. */
    private fun video(d:CallDesk){
        val l=live?:return
        if(FaceCall.state==null){
            if(d.link!=LinkSent.NO)return
            if(FacePrefs.name(app).isBlank())FacePrefs.setName(app,store.state.shop.name)
            val trouble=FaceCall.start(app,l.who,caller,true)
            if(trouble==null)FaceCall.send()
            FaceCall.ask(app,l.who)
        }
        d.link=FaceCall.state?.takeIf{it.number.isNotEmpty()}?.sent?.takeIf{it!=LinkSent.NO}?:LinkSent.FAILED
    }
    private var called=false
    /** The caller asked for the owner: the phone says so at once, with a button to take the call. */
    private fun callOwner(){
        if(called)return
        called=true
        runCatching{manager().notify(COME,Notification.Builder(app,channel("call-come")).setSmallIcon(android.R.drawable.stat_sys_phone_call).setCategory(Notification.CATEGORY_CALL)
            .setContentTitle("손님이 직접 통화를 원해요").setContentText(live?.who.orEmpty()).setContentIntent(opens("receive","",5))
            .addAction(Notification.Action.Builder(null,"내가 이어받기",does("take",2)).build()).build())}
    }
    override fun interpret(raw:String):CallHost.Line {
        val s=CallTalk.spoken(raw)
        if(s.text.isBlank()&&!s.end)return trouble("INVALID_RESPONSE")
        desk?.heard(s);outgoingTroubles=0
        return CallHost.Line(s.text.ifBlank{"감사합니다. 안녕히 계세요."},s.end)
    }
    override fun trouble(code:String):CallHost.Line {
        desk?.let{val s=it.trouble(code);return CallHost.Line(s.text,s.end)}
        outgoingTroubles++
        return if(code!="KEY"&&outgoingTroubles<2)CallHost.Line("죄송합니다. 다시 한번 말씀해 주시겠어요?",false)
            else CallHost.Line("죄송합니다. 확인하고 다시 연락드리겠습니다. 감사합니다.",true)
    }
    override fun progress(stage:AutoReplyFlow.Stage,failure:AutoReplyFlow.Failure,history:List<CallConversation.Message>) {
        val l=live?:return
        // The engine forgets the words when it stops; what was already shown stays.
        val lines=if(history.size<l.lines.size)l.lines else history.map{Turn(it.role,it.content)}
        val next=l.copy(lines=lines,stuck=stage==AutoReplyFlow.Stage.FAILED)
        if(next!=l){
            show(next)
            if(next.stuck&&!l.stuck)notice("","receive","AI가 통화를 이어가지 못하고 있어요","통화 화면에서 직접 이어받아 주세요.")
        }
    }
    override fun incomingEnded() {
        val l=live?:return
        if(!l.incoming)return
        val d=desk;val from=line
        live=null;desk=null;line=null
        clearNotice()
        val number=Switchboard.number(caller)
        caller=""
        val who=if(number==null||l.who==CallTalk.pretty(number))l.who else l.who+" · "+CallTalk.pretty(number)
        val talk=FaceCaptions.lines.map(CaptionTalk::turn)
        FaceCall.withdraw(app);if(!FaceCall.redialing)FaceCall.close()
        val missed=d?.video==true&&!l.owner
        val pending=d?.pending==true||l.stuck||missed
        val r=Record(lineId=from?.id.orEmpty(),crewId=d?.crewId.orEmpty(),crewName=d?.profile?.name.orEmpty(),caller=who,channel=Record.INCOMING,time=began,
            version=d?.crew?.live?.number?:0,turns=l.lines+talk,status=when{missed->"영상 상담 요청";d?.video==true->"영상 상담";d?.wantsHuman==true->"직접 연락 요청";pending->"확인 필요";else->"응대 완료"},pending=pending,closed=!pending,consent=d?.wantsMessage==true)
        val card=Work.card(r,number.orEmpty(),d?.profile?.job.orEmpty())
        store.update{s->s.putRecord(r).let{n->if(card==null)n else n.putCard(card)}}
        taken=if(l.owner)r.id else ""
        // The last words are still being recognised and translated; they are added when they are ready.
        if(l.owner&&d?.video==true&&FaceCall.state==null)FaceCaptions.finish{said->if(said.size>talk.size)store.update{s->s.records.find{it.id==r.id}?.let{s.putRecord(it.copy(turns=it.turns+said.drop(talk.size).map(CaptionTalk::turn)))}?:s}}
        if(!CallPrefs.local(app)&&(l.lines+talk).any{it.role=="user"})worker.execute{
            val text=runCatching{CallAi.complete(app,Work.instruction(koreaNow().toLocalDate()),listOf("user" to CallTalk.transcript(l.lines+talk,"상대방")),40000)}.getOrNull()?.trim().orEmpty()
            val read=Work.read(text)
            // A plain answer is still a usable summary; a broken form is not.
            val summary=read?.summary?.ifBlank{null}?:text.takeIf{'{' !in it}.orEmpty().take(600)
            if(read!=null||summary.isNotBlank())main.post{
                store.update{s->
                    val told=s.records.find{it.id==r.id}?.let{s.putRecord(it.copy(summary=summary))}?:s
                    if(read==null)told else told.cards.find{it.record==r.id}?.let{told.putCard(Work.better(it,read))}?:told
                }
                if(read?.urgent==true)notice(card?.id.orEmpty(),"work","급한 전화가 왔어요",summary.take(80))
            }
        }
        if(card!=null)notice(card.id,"work",if(pending)"확인할 전화가 있어요" else "크루가 전화를 받았어요",who,!pending)
        else notice(r.id,"record","크루가 전화를 받았어요",who,true)
        main.post{CallAccessibilityService.sync()}
    }
    // ---- Calls the owner makes in person ----
    private fun callerName()=Switchboard.number(caller)?.let{n->store.state.contacts.find{Switchboard.number(it.number)==n}?.name?:CallTalk.pretty(n)}?:"내 통화"
    /** The record of the AI call that the owner took over, so that their own part is added to it. */
    private var taken=""
    /** A video consultation on the owner's own call, with what was said and written during it. */
    fun keepVideo(s:FaceState){
        if(!s.seen)return
        FaceCaptions.finish{said->
            val r=Record(lineId=phoneLine().id,crewName="영상 상담",caller=s.who,channel=Record.VIDEO,time=s.began,turns=said.map(CaptionTalk::turn),status="상담 완료",closed=true)
            store.update{it.putRecord(r)}
            if(said.isNotEmpty()&&!CallPrefs.local(app))worker.execute{
                val text=runCatching{CallAi.complete(app,CallTalk.videoSummary,listOf("user" to r.turns.joinToString("\n"){(if(it.role=="user")"고객: " else "주인: ")+it.text}),40000)}.getOrNull()?.trim().orEmpty()
                if(text.isNotBlank())main.post{store.update{st->st.records.find{it.id==r.id}?.let{st.putRecord(it.copy(summary=text.take(600)))}?:st}}
            }
        }
    }
    /** Written on the page while Samsung's screen may be in front. */
    fun customerWrote(text:String)=FaceCall.tellOwner(app,"손님이 글을 보냈어요",text)
    override fun voice(code:String){
        val face=FaceCall.state
        FaceCall.voice(code)
        when(code){
            "DONE"->{live?.let{show(it.copy(stuck=false))};if(face!=null){FaceCall.front(app);if(CaptionTalk.foreign(FaceCaptions.language)&&!FaceCaptions.on&&FaceCaptions.auto(app))main.postDelayed({FaceCaptions.begin()},1500)}}
            "FAILED"->FaceCall.tellOwner(app,"내 목소리로 바꾸지 못했어요","통화 화면에서 ‘음성 통화로 전환’을 눌러 주세요. 버튼이 없으면 끊고 바로 다시 걸 수 있습니다.",face?.number?.isNotEmpty()==true)
        }
    }
    override fun ownCallStarted():Boolean {
        if(FaceCaptions.on)return FaceCaptions.listen()
        val part=live?.owner==true
        if(!OwnCalls.enabled(app))return false
        if(!OwnCalls.ready(app)){notice("","recording","통화를 글로 남기지 못했어요","녹음 STT 설정을 확인해 주세요.");return false}
        val who=if(part)live!!.who else callerName()
        return OwnCalls.start(app,OwnCalls.folder(app),true,who){s->
            val whole=if(part)store.state.records.find{it.id==taken} else null
            if(whole!=null){if(s.text.isNotBlank())store.update{it.putRecord(whole.copy(turns=whole.turns+Turn("user","[이어받은 뒤 통화] "+s.text)))}}
            else if(s.text.isBlank())notice("","recording","통화를 글로 남기지 못했어요",s.status.take(90))
            else{
                val r=Record(lineId=phoneLine().id,crewName="내 통화",caller=who,channel=Record.OWN,time=s.began,turns=listOf(Turn("user",s.text)),status="글로 저장",closed=true)
                store.update{it.putRecord(r)}
                notice(r.id,"record","통화 내용을 글로 저장했어요",who)
            }
        }
    }
    override fun ownCallBecameText()=if(FaceCaptions.on)FaceCaptions.stop() else OwnCalls.abort("텍스트 통화로 바뀌어 중단했습니다.")
    override fun ownCallEnded(){OwnCalls.finish();caller=""}
    override fun recordButton(code:String){OwnCalls.button(code);if(FaceCaptions.on&&FaceCall.state!=null&&code in listOf("RECORDING","NOT_FOUND","UNCONFIRMED"))FaceCall.front(app)}
    override fun engineUnavailable(code:String) {
        if(live==null&&CallPrefs.live(app))notice("","permissions","전화 응대가 멈췄어요",if(code=="KEY")"AI 연결 키를 확인해 주세요." else "통화 모델을 불러오지 못했어요. 설정에서 확인해 주세요.")
    }
    /** Show the owner first: the call screen comes to the front next, and from behind it no camera can be opened. */
    fun takeOverWithFace(){FaceCall.show();FaceCall.withdraw(app);takeOver()}
    fun takeOver(){runCatching{manager().cancel(COME)};CallAccessibilityService.takeOver();live?.let{show(it.copy(owner=true,stuck=false))}}
    fun hangUp()=CallAccessibilityService.hangUp()

    // ---- Notifications ----
    private const val LIVE=71;private const val RESULT=72;private const val COME=75
    private fun manager()=app.getSystemService(NotificationManager::class.java)
    private fun channels(){
        manager().createNotificationChannel(NotificationChannel("call-live","AI 통화 중",NotificationManager.IMPORTANCE_LOW))
        manager().createNotificationChannel(NotificationChannel("call-result","통화 결과",NotificationManager.IMPORTANCE_DEFAULT))
        manager().createNotificationChannel(NotificationChannel("call-come","직접 통화 요청",NotificationManager.IMPORTANCE_HIGH))
    }
    private fun opens(page:String,id:String,code:Int)=PendingIntent.getActivity(app,code,
        Intent(app,MainActivity::class.java).setAction("open:$page:$id").putExtra("page",page).putExtra("id",id).addFlags(Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_NEW_TASK),
        PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT)
    private fun does(action:String,code:Int)=PendingIntent.getBroadcast(app,code,Intent(app,CallActions::class.java).setAction(action),PendingIntent.FLAG_IMMUTABLE)
    private fun show(next:LiveCall) {
        val before=live
        live=next
        if(!next.owner)FaceCaptions.crew(next.lines)
        if(before!=null&&before.status==next.status&&before.owner==next.owner)return
        val icon=android.R.drawable.stat_sys_phone_call
        val n=Notification.Builder(app,channel("call-live")).setSmallIcon(icon).setOngoing(true).setOnlyAlertOnce(true)
            .setContentTitle(if(next.owner)"직접 통화 중" else if(next.incoming)"AI가 전화를 받고 있어요" else "AI가 대신 전화하고 있어요")
            .setContentText(next.who+" · "+next.status.label).setContentIntent(opens(if(next.incoming)"receive" else "chat",next.chatId,1))
        if(!next.owner)n.addAction(Notification.Action.Builder(null,"내가 이어받기",does("take",2)).build())
        n.addAction(Notification.Action.Builder(null,"끊기",does("hang",3)).build())
        runCatching{manager().notify(LIVE,n.build())}
    }
    private fun channel(id:String):String{channels();return id}
    private fun clearNotice(){called=false;runCatching{manager().cancel(LIVE);manager().cancel(COME)}}
    private fun notice(id:String,page:String,title:String,text:String,quiet:Boolean=false) {
        store.update{it.notice(Notice(title=title,text=text,page=page,id=id))}
        if(quiet&&!CallPrefs.tellAll(app))return
        runCatching{manager().notify(RESULT,Notification.Builder(app,channel("call-result")).setSmallIcon(android.R.drawable.stat_sys_phone_call).setAutoCancel(true)
            .setContentTitle(title).setContentText(text).setContentIntent(opens(page,id,4)).build())}
    }
    /** For instrumented tests, which have no phone line. */
    internal fun preview(call:LiveCall?){live=call}
}

class CallActions:BroadcastReceiver(){
    override fun onReceive(context:Context,intent:Intent){
        CallCenter.start(context)
        when(intent.action){"take"->CallCenter.takeOver();"hang"->CallCenter.hangUp();"face-stop"->FaceCall.close();"face-redial"->FaceCall.redial()}
    }
}
