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
import com.google.gson.Gson
import com.openui.compose.OpenUIActionEvent
import com.openui.compose.OpenUILibrary
import com.openui.compose.OpenUIView
import com.openui.compose.rememberOpenUIState
import com.openui.intelligentui.IntelligentUI
import com.openui.intelligentui.IntelligentUITheme
import kotlinx.coroutines.*

internal fun program(raw:String)=raw.trimStart().removePrefix("```openui").removePrefix("```").trim().removeSuffix("```").trim()
internal fun readable(t:Turn):String {
    if(!t.openUi)return t.text
    val gson=Gson()
    return Regex("""(?:Text|Title|Markdown|Label|Heading|Button)\(\s*("(?:\\.|[^"\\])*")""").findAll(t.text)
        .mapNotNull{runCatching{gson.fromJson(it.groupValues[1],String::class.java)}.getOrNull()}.joinToString(". ")
}
private fun responseTurn(output:String):Turn {
    val source=program(output)
    return Turn("assistant",source,openUi=Regex("^root\\s*=").containsMatchIn(source))
}
@Composable fun ChatScreen(store:SsaiStore,chat:Chat,nav:Navigation,notify:(String)->Unit) {
    val ctx=LocalContext.current
    val focusManager=androidx.compose.ui.platform.LocalFocusManager.current
    val scope=rememberCoroutineScope()
    val backend=remember{OpenAiChatBackend(ctx.applicationContext)}
    val state=remember{ComposerState(ctx,chat)}
    var job by remember{mutableStateOf<Job?>(null)}
    var stream by remember{mutableStateOf("")}
    var busy by remember{mutableStateOf(false)}
    var error by remember{mutableStateOf("")}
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
    fun runReply(){
        val request=current()
        if(busy||!request.awaitingReply||request.turns.lastOrNull()?.role!="user")return
        busy=true;error="";stream=""
        update{it.copy(queued=false)}
        job=scope.launch{
            try{
                val output=StringBuilder()
                backend.reply(request.turns,request.pendingPhoto,request.pendingEffort?:"low",request.plan).collect{delta->
                    output.append(delta)
                    if(request.plan==null)stream=output.toString()
                }
                ensureActive()
                if(output.isBlank())throw java.io.IOException("AI 답변이 비어 있어요.")
                val proposal=request.plan?.propose(output.toString())
                val answer=if(proposal==null)responseTurn(output.toString())else Turn("assistant",proposal.second)
                update{it.copy(turns=it.turns+answer,plan=proposal?.first?:it.plan,awaitingReply=false,pendingPhoto=null,pendingEffort=null,updated=System.currentTimeMillis())}
            }catch(e:CancellationException){throw e}
            catch(e:Exception){
                error=when{
                    e is java.net.SocketTimeoutException->"응답 시간이 길어졌어요."
                    e is java.net.UnknownHostException->"인터넷 연결을 확인해 주세요."
                    e is java.io.IOException&&e.message?.startsWith("AI ")==true->e.message.orEmpty()
                    request.plan!=null->"설정안을 받지 못했어요. 다시 시도하거나 아래에서 수정해 주세요."
                    else->"답변을 받지 못했어요. 다시 시도해 주세요."
                }
            }finally{busy=false;stream=""}
        }
    }
    fun submit(raw:String,action:String="",value:String="",composer:Boolean=false) {
        if(busy||state.preparing)return
        val photos=if(composer)state.photos else emptyList<String>()
        val text=raw.trim().ifBlank{if(photos.isEmpty())return else "사진 속 내용을 보고 무엇인지 알려 주세요."}
        val c=current()
        if(c.plan?.created?.isNotEmpty()==true)return
        state.silence();state.fault="";error="";focusManager.clearFocus()
        val request=c.copy(title=if(c.turns.isEmpty())text else c.title,turns=c.turns+Turn("user",text,photos=photos.takeIf{it.isNotEmpty()}),
            awaitingReply=true,queued=false,pendingEffort=state.effort,pendingPhoto=null,updated=System.currentTimeMillis(),
            draft=if(composer)null else state.text,draftPhotos=if(composer)null else state.photos)
        val local=if(photos.isEmpty()&&action!="continue")SsaiDialogue.answer(request,store.state,text,action,value) else null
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
        if(user>=0)list.scrollToItem(user)
    }
    val reading=chat.turns.lastOrNull()?.takeIf{it.role=="assistant"}?.let{readable(it)}.orEmpty()
    Box(Modifier.fillMaxSize().imePadding(),contentAlignment=Alignment.TopCenter){
        Column(Modifier.widthIn(max=480.dp).fillMaxSize().background(Color.White)){
            Box(Modifier.fillMaxWidth().height(56.dp).padding(horizontal=12.dp)){
                IconButton(onClick=nav::back,modifier=Modifier.align(Alignment.CenterStart)){Icon(Icons.Default.ChevronLeft,"뒤로")}
                Text("SSAI",Modifier.align(Alignment.Center),fontSize=19.sp,fontWeight=FontWeight.Bold,color=Color(0xff171717))
                Row(Modifier.align(Alignment.CenterEnd),verticalAlignment=Alignment.CenterVertically){
                    IconButton(onClick={
                        if(!welcome||state.text.isNotBlank()||state.photos.isNotEmpty()){
                            saveDraft()
                            val next=Chat(title="새 대화");store.update{it.putChat(next)};nav.replaceChat(next.id)
                        }else state.panel=""
                    }){Icon(Icons.Default.Add,"새 대화")}
                    Box(Modifier.size(44.dp).clickable{state.panel="list"}.testTag("thread-list"),contentAlignment=Alignment.Center){Text("목록",fontSize=14.sp)}
                }
            }
            HorizontalDivider(color=Color(0xffe3e3e3))
            BoxWithConstraints(Modifier.weight(1f).fillMaxWidth()){
                val availableHeight=maxHeight;val small=availableHeight<290.dp
                if(!welcome){
                    LazyColumn(Modifier.fillMaxSize().testTag("transcript"),state=list,contentPadding=PaddingValues(horizontal=16.dp,vertical=14.dp),verticalArrangement=Arrangement.spacedBy(26.dp)){
                        itemsIndexed(turns,key={i,_->i}){i,t->
                            Message(t,i>=chat.turns.size,notify,{submit(it,"continue")}){json->
                                if(i<current().turns.size&&current().turns[i].state!=json)update{old->old.copy(turns=old.turns.mapIndexed{j,x->if(i==j)x.copy(state=json)else x})}
                            }
                        }
                        if(!busy&&(!failed||chat.plan!=null))item(key="services"){
                            SsaiServices(chat,store,nav,notify){q,a,v->submit(q,a,v)}
                        }
                    }
                    if(list.canScrollForward){
                        SmallFloatingActionButton(onClick={scope.launch{list.animateScrollToItem((list.layoutInfo.totalItemsCount-1).coerceAtLeast(0))}},
                            modifier=Modifier.align(Alignment.BottomCenter).padding(bottom=4.dp),shape=CircleShape,containerColor=Color.White){
                            Icon(Icons.Default.ArrowDownward,"맨 아래로",Modifier.size(18.dp))
                        }
                    }
                }
                if(welcome||activeVoice){
                    Column(Modifier.align(if(activeVoice)Alignment.BottomCenter else Alignment.Center).background(Color.White,RoundedCornerShape(20.dp)),horizontalAlignment=Alignment.CenterHorizontally){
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
                    onSend={submit(state.text,composer=true)},onStop={job?.cancel();error="응답을 중지했어요."},onRetry={runReply()})
            }
        }
    }
}

@Composable private fun Message(t:Turn,streaming:Boolean,notify:(String)->Unit,follow:(String)->Unit,persist:(String)->Unit){
    if(t.role=="user"){
        Box(Modifier.fillMaxWidth(),contentAlignment=Alignment.CenterEnd){
            Column(Modifier.widthIn(max=340.dp).background(Color(0xffedf6f2),RoundedCornerShape(20.dp,20.dp,6.dp,20.dp)).padding(horizontal=16.dp,vertical=8.dp)){
                if(!t.photos.isNullOrEmpty())Row(horizontalArrangement=Arrangement.spacedBy(6.dp)){t.photos.forEach{PhotoThumb(it)}}
                Text(t.text,fontSize=14.sp,lineHeight=21.sp,color=Color(0xff172b25))
            }
        }
        return
    }
    val uri=LocalUriHandler.current
    Column(Modifier.fillMaxWidth().padding(top=6.dp),verticalArrangement=Arrangement.spacedBy(12.dp)){
        Text("SSAI",fontSize=14.sp,color=Color(0xff007561),fontWeight=FontWeight.Bold)
        if(t.openUi){
            val renderState=rememberOpenUIState(t.state)
            IntelligentUITheme {
                OpenUIView(source=t.text,isStreaming=streaming,library=OpenUILibrary.IntelligentUI,modifier=Modifier.fillMaxWidth(),state=renderState,
                    onAction={e->when(e){
                        is OpenUIActionEvent.ContinueConversation->follow(buildString{
                            append(e.message);e.context?.let{append("\nContext: "+it.toJson())};e.formState?.let{append("\nForm state: "+it.toJson())}
                        })
                        is OpenUIActionEvent.OpenUrl->{
                            if(e.url.startsWith("https://")||e.url.startsWith("http://"))runCatching{uri.openUri(e.url)}.onFailure{notify("주소를 열 수 없습니다.")}
                            else notify("지원되지 않는 주소입니다.")
                            Unit
                        }
                        is OpenUIActionEvent.Custom->notify("이 외부 작업은 아직 지원하지 않아요.")
                    }},onStateUpdate={if(!streaming)persist(renderState.toJson())})
            }
        }else if(!streaming||t.text.length>5)Text(t.text,fontSize=16.sp,lineHeight=25.sp,color=Ink)
    }
}
