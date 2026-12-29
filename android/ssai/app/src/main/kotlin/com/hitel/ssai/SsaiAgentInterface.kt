package com.hitel.ssai

import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

import androidx.compose.foundation.lazy.*
import androidx.compose.ui.platform.LocalUriHandler
import com.openui.compose.OpenUIActionEvent
import com.openui.compose.OpenUILibrary
import com.openui.compose.OpenUIView
import com.openui.compose.rememberOpenUIState
import com.openui.intelligentui.IntelligentUI
import com.openui.intelligentui.IntelligentUITheme
import kotlinx.coroutines.*

internal fun program(raw:String)=raw.trimStart().removePrefix("```openui").removePrefix("```").trim().removeSuffix("```").trim()
internal fun readable(t:Turn):String=if(t.openUi)readableProgram(t.text) else t.text
internal fun responseTurn(output:String):Turn {
    val source=program(CallTalk.split(AppTalk.split(output).first).first)
    return Turn("assistant",source,openUi=Regex("^root\\s*=").containsMatchIn(source))
}
@Composable internal fun ChatScreen(store:SsaiStore,replies:ReplyController,chat:Chat,nav:Navigation,really:(Chat)->Unit,notify:(String)->Unit) {
    val ctx=LocalContext.current
    val focusManager=androidx.compose.ui.platform.LocalFocusManager.current
    val scope=rememberCoroutineScope()
    val state=remember{ComposerState(ctx,chat)}
    val session=replies.session(chat.id)
    val stream=session.stream
    val busy=session.busy
    val error=session.error
    var pulse by remember{mutableIntStateOf(0)}
    fun current()=store.state.chats.first{it.id==chat.id}
    fun update(fn:(Chat)->Chat){
        store.update{s->s.putChat(fn(s.chats.first{it.id==chat.id}))}
    }
    fun saveDraft(){
        val c=store.state.chats.find{it.id==chat.id}?:return
        if(c.draft.orEmpty()!=state.text||c.draftPhotos.orEmpty()!=state.photos)update{it.copy(draft=state.text,draftPhotos=state.photos)}
    }
    DisposableEffect(chat.id){onDispose{
        saveDraft()
        val last=store.state.chats.find{it.id==chat.id}
        if(last!=null&&last.turns.isEmpty()&&last.draft.isNullOrBlank()&&last.draftPhotos.isNullOrEmpty()&&
            !(nav.current.page=="chat"&&nav.current.id==chat.id)){
            store.update{it.copy(chats=it.chats.filterNot{t->t.id==chat.id})}
        }
    }}
    LaunchedEffect(state.text,state.photos){delay(500);saveDraft()}
    LaunchedEffect(chat.turns.size,chat.awaitingReply){
        pulse=if(chat.turns.lastOrNull()?.role!="assistant")0 else when{chat.stopped->6;chat.choiceStatus=="체험 완료"->5;else->4}
        delay(1950);pulse=0
    }
    // Asked by voice, answered by voice: also when the result of work in an app arrives later.
    LaunchedEffect(chat.turns.size){
        val t=chat.turns.lastOrNull()
        if(state.answerAloud&&t?.role=="assistant"&&!state.focus){
            if(chat.job?.status?.active!=true)state.answerAloud=false
            if(AppCenter.live==null&&state.voice.isEmpty())state.read(readable(t))
        }
    }
    val korean=java.util.Locale.getDefault().language=="ko"
    fun runReply()=replies.run(chat.id)
    fun submit(raw:String,action:String="",value:String="",composer:Boolean=false,label:String?=null) {
        // Read the session itself: a rendered program may keep the first callback it was given.
        if(session.busy||state.preparing)return
        val photos=if(composer)state.photos else emptyList<String>()
        val text=raw.trim().ifBlank{if(photos.isEmpty())return else "사진 속 내용을 보고 무엇인지 알려 주세요."}
        val c=current()
        if(c.plan?.created?.isNotEmpty()==true)return
        state.silence();state.fault="";session.error="";focusManager.clearFocus()
        // The owner's own details are answered to the phone, not to the AI, and are not written into the conversation.
        val info=c.info
        if(MyInfoTalk.open(info)&&photos.isEmpty()){
            val s=MyInfoTalk.answer(info!!,text,MyInfoBox.now(ctx),korean){MyInfoBox.guess(ctx,it)}
            if(s!=null){
                val kept=s.now==MyInfoBox.value||MyInfoBox.save(ctx,s.now)
                if(composer)state.text=""
                update{it.copy(turns=c.turns+Turn("user",s.said)+Turn("assistant",if(kept)s.reply else "저장하지 못했어요. 다시 한 번 말씀해 주세요."),info=if(kept)s.info else info,
                    awaitingReply=false,queued=false,updated=System.currentTimeMillis(),draft=null)}
                return
            }
        }
        val o=c.call?.takeIf{it.open(c)&&photos.isEmpty()}
        if(o!=null){
            val answer=when(action){"call"->CallConsent.Answer.YES;"nocall"->CallConsent.Answer.NO;""->CallConsent.read(text);"continue"->CallConsent.Answer.OTHER;else->CallConsent.Answer.OTHER}
            val given=if(o.number.isBlank())SsaiDialogue.phone(text) else null
            val said=c.turns+Turn("user",text,label=label?.takeIf{it!=text})
            fun answered(reply:String,next:CallOffer?)=update{it.copy(turns=said+Turn("assistant",reply),call=next?.copy(turn=said.size)?:it.call,awaitingReply=false,queued=false,updated=System.currentTimeMillis())}
            val handled=when{
                given!=null&&text.length<=given.length+12->{val full=o.copy(number=given);answered(CallTalk.question(full),full);true}
                answer==CallConsent.Answer.NO->{answered("알겠어요. 전화하지 않을게요.",null);true}
                answer==CallConsent.Answer.YES&&o.number.isBlank()->{answered("전화번호를 알려 주세요.",o);true}
                answer==CallConsent.Answer.YES->{
                    // One yes, one call.
                    val blocked=CallCenter.place(ctx,c.id)
                    answered(blocked?:(o.who+"에 전화할게요. 통화가 끝나면 여기에 결과를 알려 드릴게요."),if(blocked==null)null else o)
                    true
                }
                else->false
            }
            if(handled){if(composer)state.text="";return}
        }
        // Learned word for word before: no model is asked, the work starts at once.
        val learned=if(photos.isEmpty()&&action.isEmpty()&&c.plan==null&&!c.dry)AppCenter.recall(text) else null
        if(learned!=null){
            update{AppCenter.offer(it,text,learned).copy(title=if(c.turns.isEmpty())text else c.title,turns=c.turns+Turn("user",text)+Turn("assistant",AppTalk.opening(learned,true)),
                awaitingReply=false,queued=false,updated=System.currentTimeMillis(),draft=if(composer)null else it.draft)}
            if(composer)state.text=""
            AppCenter.begin(c.id)
            return
        }
        val request=c.copy(title=if(c.turns.isEmpty())label?:text else c.title,turns=c.turns+Turn("user",text,photos=photos.takeIf{it.isNotEmpty()},label=label?.takeIf{it!=text}),
            awaitingReply=true,queued=false,pendingEffort=state.effort,pendingPhoto=null,updated=System.currentTimeMillis(),
            draft=if(composer)null else state.text,draftPhotos=if(composer)null else state.photos)
        val local=if(photos.isEmpty()&&action!="continue"&&!(action.isEmpty()&&(AppCenter.asked(text)||SsaiDialogue.forPhone(c,text)&&AiRoute.of(ctx,AiUse.CHAT)?.url==ActionProtocol.endpoint)))SsaiDialogue.answer(request,store.state,text,action,value) else null
        store.update{old->
            var next=old.putChat(local?:request)
            val task=local?.task
            if(task!=null&&action=="pin"){
                val pins=old.pinned.orEmpty()
                next=next.copy(pinned=if(task.target in pins)pins-task.target else listOf(task.target)+pins)
            }
            if(task!=null&&action=="consent"&&task.record.isNotEmpty()&&c.task?.consent==true){
                val p=SsaiDialogue.advisors(old).find{it.first==task.target}?.second
                next=next.putRecord(Record(id=task.record,crewId=task.target,crewName=p?.name.orEmpty(),channel="SSAI 대화",version=task.version,
                    status="승인 대기",pending=true,consent=true,context=task.context,turns=c.turns,profile=p))
            }
            next
        }
        if(composer){state.text="";state.photos=emptyList()}
        if(local==null)runReply()
    }
    LaunchedEffect(chat.info){
        // The AI was asked to show them after they had been confirmed: that is the page in the settings.
        if(chat.info.orEmpty().startsWith(MyInfoTalk.SHOW)){delay(1200);update{it.copy(info=null)};nav.go("myInfo")}
    }
    /** A line of the card was pressed: it is asked for next. */
    fun pickInfo(i:MyInfo.Item)=update{val left=MyInfoTalk.items(it.info.orEmpty()).filter{x->x!=i}
        it.copy(info=MyInfoTalk.begin(listOf(i)+left,MyInfoTalk.app(it.info.orEmpty())),turns=it.turns+Turn("assistant",MyInfoTalk.question(i,korean)))}
    fun confirmInfo(){
        if(session.busy||!MyInfoBox.save(ctx,MyInfoBox.now(ctx).copy(confirmed=true,asked=true)))return
        val app=MyInfoTalk.app(current().info.orEmpty())
        update{if(app.isEmpty())it.copy(info=null,turns=it.turns+Turn("assistant","확인했어요. 이제 앱에 가입할 때 제가 채워 넣을게요. 나중에 설정 › 개인 인증 정보에서 고칠 수 있어요."))
            else it.copy(info=null,turns=it.turns+Turn("user","내 정보를 확인했어요. $app 가입을 이어서 도와줘."),awaitingReply=true,queued=false,pendingEffort=state.effort,updated=System.currentTimeMillis())}
        if(app.isNotEmpty())runReply()
    }
    LaunchedEffect(chat.id){
        if(chat.photoPanel){state.panel="photo";update{it.copy(photoPanel=false)}}
        if(current().queued)runReply()
    }
    val streaming=if(stream.isBlank())null else responseTurn(stream)
    val turns=if(streaming!=null)chat.turns+streaming else chat.turns
    val list=rememberLazyListState()
    val welcome=turns.isEmpty()
    val failed=chat.awaitingReply&&!busy
    val activeVoice=state.voice.isNotEmpty()
    val pose=reaction(state.voice,busy,streaming!=null,failed||state.fault.isNotBlank(),state.panel.isNotEmpty()||state.preparing||state.photos.isNotEmpty(),pulse,state.text,state.typing,state.focus,welcome)
    LaunchedEffect(chat.turns.size,busy){
        val user=turns.indexOfLast{it.role=="user"}
        // The card and the question above it have to be seen together.
        if(MyInfoTalk.open(chat.info)&&!busy)list.scrollToItem(turns.size,100_000)
        else if(user>=0)list.scrollToItem(user)
    }
    val reading=chat.turns.lastOrNull()?.takeIf{it.role=="assistant"}?.let{readable(it)}.orEmpty()
    Box(Modifier.fillMaxSize().imePadding(),contentAlignment=Alignment.TopCenter){
        Column(Modifier.widthIn(max=480.dp).fillMaxSize().background(Color.White)){
            Row(Modifier.fillMaxWidth().heightIn(min=60.dp).padding(start=20.dp,end=8.dp),verticalAlignment=Alignment.CenterVertically){
                Label("액션",22f,800,modifier=Modifier.weight(1f))
                IconTap(SsaiIcons.Add,"새 대화"){
                    if(!welcome||state.text.isNotBlank()||state.photos.isNotEmpty()){
                        saveDraft()
                        val next=Chat(title="새 대화");store.update{it.putChat(next)};nav.replaceChat(next.id)
                    }else state.panel=""
                }
                MenuTap(nav)
            }
            DeskTabs(actionTabs(nav){},0,"지난 대화" to {state.panel="list"})
            BoxWithConstraints(Modifier.weight(1f).fillMaxWidth()){
                val availableHeight=maxHeight;val small=availableHeight<290.dp
                if(!welcome){
                    LazyColumn(Modifier.fillMaxSize().testTag("transcript"),state=list,contentPadding=PaddingValues(horizontal=16.dp,vertical=14.dp),verticalArrangement=Arrangement.spacedBy(26.dp)){
                        itemsIndexed(turns,key={i,_->i}){i,t->
                            val last=i==chat.turns.lastIndex&&t.role=="assistant"
                            Message(t,i>=chat.turns.size,notify,{text,label->submit(text,"continue",label=label)},
                                retry=if(last&&!busy&&chat.plan==null)({replies.regenerate(chat.id)}) else null){json->
                                val c=store.state.chats.find{it.id==chat.id}
                                if(c!=null&&i<c.turns.size&&c.turns[i].state!=json)update{old->old.copy(turns=old.turns.mapIndexed{j,x->if(i==j)x.copy(state=json)else x})}
                            }
                        }
                        val card=chat.info?.takeIf{MyInfoTalk.open(it)&&!it.startsWith(MyInfoTalk.SOON)}
                        if(card!=null)item(key="my-info"){MyInfoCard(card,busy,::pickInfo,::confirmInfo)}
                        else if(!busy&&(!failed||chat.plan!=null))item(key="services"){
                            SsaiServices(chat,store,nav,notify,{really(chat)}){q,a,v->submit(q,a,v)}
                        }
                    }
                }
                if(welcome||activeVoice){
                    Column(Modifier.align(if(activeVoice)Alignment.BottomCenter else Alignment.Center).background(Color.White,RoundedCornerShape(22.dp)),horizontalAlignment=Alignment.CenterHorizontally){
                        SsaiBuddy(pose,state.panel.isNotBlank()||state.photos.isNotEmpty(),state.focus||state.text.isNotBlank(),
                            when{small->64.dp;activeVoice->90.dp;else->138.dp})
                        if(activeVoice)VoiceMeter(state.level)else if(availableHeight>102.dp){
                            Spacer(Modifier.height(if(small)5.dp else 16.dp))
                            Text("무엇이든 물어보세요",fontSize=if(small)17.sp else 22.sp,fontWeight=FontWeight.Bold,letterSpacing=(-.6).sp,color=Color(0xff171717))
                        }
                    }
                }
            }
            if(chat.plan?.created.isNullOrBlank()){
                SsaiComposer(state,store,nav,chat.id,busy,streaming!=null,failed,error,reading,pose,welcome,
                    canScroll=list.canScrollForward,onBottom={scope.launch{list.animateScrollToItem((list.layoutInfo.totalItemsCount-1).coerceAtLeast(0),list.layoutInfo.viewportSize.height.coerceAtLeast(0)*4)}},
                    onSend={submit(state.text,composer=true)},onStop={replies.stop(chat.id)},onRetry={runReply()})
            }
        }
    }
}

@Composable private fun Message(t:Turn,streaming:Boolean,notify:(String)->Unit,follow:(String,String)->Unit,retry:(()->Unit)?,persist:(String)->Unit){
    if(t.role=="user"){
        Box(Modifier.fillMaxWidth(),contentAlignment=Alignment.CenterEnd){
            Column(Modifier.widthIn(max=340.dp).background(Color(0xffebf1ff),RoundedCornerShape(23.dp,23.dp,6.dp,23.dp)).padding(horizontal=17.dp,vertical=11.dp)){
                if(!t.photos.isNullOrEmpty())Row(horizontalArrangement=Arrangement.spacedBy(6.dp)){t.photos.forEach{PhotoThumb(it)}}
                Text(t.label?:t.text,fontSize=15.sp,lineHeight=22.sp,color=Color(0xff15336b))
            }
        }
        return
    }
    val uri=LocalUriHandler.current
    val send by rememberUpdatedState(follow)
    Column(Modifier.fillMaxWidth().padding(top=6.dp),verticalArrangement=Arrangement.spacedBy(12.dp)){
        Text("SSAI",fontSize=14.sp,color=Blue,fontWeight=FontWeight.Bold)
        if(t.openUi){
            val renderState=rememberOpenUIState(t.state)
            var broken by remember(t.text){mutableStateOf(false)}
            // Typing in a form changes the state on every key; it is saved after a short pause.
            var unsaved by remember{mutableStateOf<String?>(null)}
            val save by rememberUpdatedState(persist)
            LaunchedEffect(unsaved){val json=unsaved?:return@LaunchedEffect;delay(400);save(json);unsaved=null}
            DisposableEffect(Unit){onDispose{unsaved?.let{save(it)}}}
            IntelligentUITheme {
                OpenUIView(source=t.text,isStreaming=streaming,library=OpenUILibrary.IntelligentUI,modifier=Modifier.fillMaxWidth(),state=renderState,
                    onAction={e->when(e){
                        is OpenUIActionEvent.ContinueConversation->{
                            // The model gets the form data; the bubble shows only the words on the button.
                            send(buildString{
                                append(e.message)
                                e.context?.let{append("\nContext: "+it.toJson())}
                                e.formState?.takeIf{it.keys.isNotEmpty()}?.let{append("\nForm state: "+it.toJson())}
                            },e.humanFriendlyMessage.ifBlank{e.message}.ifBlank{"선택한 내용 보내기"})
                        }
                        is OpenUIActionEvent.OpenUrl->{
                            if(e.url.startsWith("https://")||e.url.startsWith("http://"))runCatching{uri.openUri(e.url)}.onFailure{notify("주소를 열 수 없습니다.")}
                            else notify("지원되지 않는 주소입니다.")
                            Unit
                        }
                        is OpenUIActionEvent.Custom->notify("이 외부 작업은 아직 지원하지 않아요.")
                    }},
                    onError={errors->broken=errors.any{it.severity==null}},
                    onStateUpdate={if(!streaming)unsaved=renderState.toJson()})
            }
            if(broken&&!streaming)Row(Modifier.fillMaxWidth(),verticalAlignment=Alignment.CenterVertically){
                Text("화면 일부를 만들지 못했어요.",Modifier.weight(1f),fontSize=13.sp,color=Color(0xff873c37))
                if(retry!=null)TextButton(onClick=retry){Text("다시 받기")}
            }
        }else if(!streaming||t.text.length>5)Text(t.text,fontSize=16.sp,lineHeight=25.sp,color=Ink)
    }
}
