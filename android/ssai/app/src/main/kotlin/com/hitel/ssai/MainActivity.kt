package com.hitel.ssai

import android.os.Bundle
import android.content.Intent
import android.net.Uri
import android.graphics.BitmapFactory
import android.speech.tts.TextToSpeech
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.compose.BackHandler
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

val Blue=Color(0xFF294FEB)
val Ink=Color(0xFF131B2D)
val Muted=Color(0xFF586477)
val Pale=Color(0xFFF1F4FA)
val LineColor=Color(0xFFE7EBF1)
private val scheme=lightColorScheme(primary=Blue,onPrimary=Color.White,background=Color.White,surface=Color.White,onSurface=Ink,
    surfaceVariant=Pale,onSurfaceVariant=Muted,primaryContainer=Color(0xFFE8EDFF),secondaryContainer=Pale)
class MainActivity:ComponentActivity(){
    override fun onCreate(savedInstanceState:Bundle?){
        super.onCreate(savedInstanceState)
        app.rive.runtime.kotlin.core.Rive.init(applicationContext)
        enableEdgeToEdge()
        // The model keeps the store and running replies across rotation.
        val model by viewModels<SsaiViewModel>()
        setContent{MaterialTheme(colorScheme=scheme,typography=ssaiTypography()){
            CompositionLocalProvider(LocalStore provides model.store){SsaiApp(model.store,model.catalog,model.replies)}
        }}
    }
}
internal val LocalStore=staticCompositionLocalOf<SsaiStore>{error("No store")}
data class Destination(val page:String,val id:String="")
class Navigation {
    var stack by mutableStateOf(listOf(Destination("home")));private set
    val current get()=stack.last()
    fun go(page:String,id:String=""){val d=Destination(page,id);if(current!=d)stack=stack+d}
    fun tab(page:String){stack=listOf(Destination(page))}
    fun replaceChat(id:String){stack=stack.dropLast(1)+Destination("chat",id)}
    /** Moves between sibling tabs of one screen without growing the back stack. */
    fun swap(page:String,id:String=""){
        if(current.page in listOf("create","mine","records"))stack=stack.dropLast(1)
        go(page,id)
    }
    fun back(){if(stack.size>1)stack=stack.dropLast(1)else tab("home")}
}
@Composable internal fun SsaiApp(store:SsaiStore,catalog:Catalog,replies:ReplyController) {
    val nav=rememberSaveable(saver=androidx.compose.runtime.saveable.listSaver<Navigation,String>(
        save={it.stack.flatMap{d->listOf(d.page,d.id)}},
        restore={items->Navigation().apply{items.chunked(2).forEach{go(it[0],it[1])}}}
    )){Navigation()}
    val saved=androidx.compose.runtime.saveable.rememberSaveableStateHolder()
    val dest=nav.current
    val state=store.state
    val snack=remember{SnackbarHostState()};val coroutine=rememberCoroutineScope()
    val notify:(String)->Unit={coroutine.launch{snack.showSnackbar(it)}}
    val openChat:(String)->Unit={prompt->
        val hasPrompt=prompt.isNotBlank()
        val chat=Chat(title=prompt.ifBlank{"새 대화"},
            turns=if(hasPrompt)listOf(Turn("user",prompt))else emptyList(),
            awaitingReply=hasPrompt,queued=hasPrompt)
        val next=if(hasPrompt) SsaiDialogue.answer(chat,store.state,prompt)?:chat else chat
        store.update{it.putChat(next)}
        nav.go("chat",next.id)
    }
    BackHandler(enabled=dest.page!="home"||nav.stack.size>1){nav.back()}
    // The bottom bar stays on the tabbed screens; this is the tab each of them belongs to.
    val tab=when{
        dest.page in listOf("home","chatList","receive","crews","chat")->dest.page
        dest.page in listOf("create","mine")->"crews"
        dest.page=="records"&&dest.id in listOf("phone","pending")->"receive"
        dest.page=="records"&&dest.id=="crew"->"crews"
        else->null
    }
    Scaffold(containerColor=Color.White,snackbarHost={SnackbarHost(snack)},bottomBar={
        if(tab!=null) ActionNav(tab){id->
            if(id=="chat"){
                if(dest.page!="chat")openChat("")
            }else nav.tab(id)
        }
    }){insets->
        Surface(Modifier.fillMaxSize().padding(insets).consumeWindowInsets(insets),color=Color.White){
            when(dest.page){
                "home"->saved.SaveableStateProvider("home"){HomeScreen(state,catalog,nav,openChat){c->store.update{it.putChat(c)};nav.go("chat",c.id)}}
                "chatList"->ChatListScreen(store,nav,openChat)
                "chat"->state.chats.firstOrNull{it.id==dest.id}?.let{key(it.id){ChatScreen(store,replies,it,nav,notify)}}?:Missing(nav)
                "receive"->ReceiveScreen(store,nav)
                "line"->LineEditor(store,nav,dest.id,notify)
                "assignment"->AssignmentEditor(store,nav,dest.id,notify)
                "exception"->ExceptionEditor(store,nav,dest.id,notify)
                "trial"->TrialScreen(store,nav,dest.id,notify)
                "records"->RecordsScreen(store,nav,dest.id)
                "record"->state.records.firstOrNull{it.id==dest.id}?.let{RecordScreen(store,it,nav,notify)}?:Missing(nav)
                "crews"->if(state.crews.isEmpty())CrewBuilderScreen(store,catalog,nav,notify) else CrewsScreen(store,nav)
                "mine"->CrewsScreen(store,nav)
                "create"->CrewBuilderScreen(store,catalog,nav,notify)
                "createForm"->CrewEditor(store,nav,null,notify)
                "edit"->state.crew(dest.id)?.let{CrewEditor(store,nav,it,notify)}?:Missing(nav)
                "crew"->state.crew(dest.id)?.let{CrewScreen(store,it,nav,notify)}?:Missing(nav)
                "teach"->state.crew(dest.id)?.let{TeachScreen(store,it,nav,notify)}?:Missing(nav)
                "materials"->state.crew(dest.id)?.let{MaterialsScreen(store,it,nav,notify)}?:Missing(nav)
                "exam"->state.crew(dest.id)?.let{ExamScreen(store,it,nav,notify)}?:Missing(nav)
                "review"->state.crew(dest.id)?.let{ReviewScreen(store,it,nav,notify)}?:Missing(nav)
                "visitor"->state.crew(dest.id)?.let{VisitorScreen(store,it,nav,notify)}?:Missing(nav)
                "settings"->SettingsScreen(store,catalog,nav,notify)
                "setting"->SettingScreen(store,catalog,nav,dest.id,notify)
                "directory"->DirectoryScreen(store,nav,dest.id,openChat,notify)
                "topics"->AllTopics(catalog,nav,openChat)
                else->Missing(nav)
            }
        }
    }
}
@Composable fun Header(title:String,nav:Navigation,back:Boolean=true,actions:@Composable RowScope.()->Unit={}){
    Row(Modifier.fillMaxWidth().heightIn(min=58.dp).padding(horizontal=12.dp),verticalAlignment=Alignment.CenterVertically){
        if(back)IconButton(onClick=nav::back){Icon(Icons.Default.ArrowBack,contentDescription="뒤로")}
        Text(title,Modifier.weight(1f).padding(start=if(back)0.dp else 6.dp),style=MaterialTheme.typography.headlineSmall,fontWeight=FontWeight.Bold)
        actions()
    }
}
@Composable fun Page(title:String,nav:Navigation,back:Boolean=true,actions:@Composable RowScope.()->Unit={},content:@Composable ColumnScope.()->Unit){
    Column(Modifier.fillMaxSize()){
        Header(title,nav,back,actions)
        Column(Modifier.weight(1f).fillMaxWidth().verticalScroll(rememberScrollState()).padding(horizontal=18.dp,vertical=10.dp),
            verticalArrangement=Arrangement.spacedBy(14.dp)){content();Spacer(Modifier.height(14.dp))}
    }
}
@Composable fun Section(title:String,action:String="",onAction:()->Unit={}){
    Row(verticalAlignment=Alignment.CenterVertically){Text(title,Modifier.weight(1f),fontWeight=FontWeight.Bold,fontSize=19.sp);if(action.isNotBlank())TextButton(onClick=onAction){Text(action)}}
}
@Composable fun CardBlock(content:@Composable ColumnScope.()->Unit){
    Column(Modifier.fillMaxWidth().border(1.dp,LineColor,RoundedCornerShape(18.dp)).padding(16.dp),verticalArrangement=Arrangement.spacedBy(8.dp),content=content)
}
@Composable fun Hint(text:String){Text(text,color=Muted,fontSize=13.sp,lineHeight=19.sp)}
@Composable fun Badge(text:String){Surface(color=Pale,shape=RoundedCornerShape(9.dp)){Text(text,Modifier.padding(horizontal=9.dp,vertical=4.dp),color=Blue,fontSize=12.sp,fontWeight=FontWeight.Medium)}}
@Composable fun RowItem(title:String,subtitle:String="",icon:ImageVector=Icons.Default.ChevronRight,action:()->Unit){
    Row(Modifier.fillMaxWidth().clip(RoundedCornerShape(12.dp)).clickable(onClick=action).padding(vertical=11.dp,horizontal=5.dp),verticalAlignment=Alignment.CenterVertically,horizontalArrangement=Arrangement.spacedBy(12.dp)){
        if(icon!=Icons.Default.ChevronRight)Surface(color=Pale,shape=RoundedCornerShape(12.dp)){Icon(icon,null,Modifier.padding(10.dp),tint=Blue)}
        Column(Modifier.weight(1f)){Text(title,fontWeight=FontWeight.SemiBold);if(subtitle.isNotBlank())Hint(subtitle)}
        Icon(Icons.Default.ChevronRight,null,tint=Muted)
    }
}
@Composable fun Primary(label:String,enabled:Boolean=true,action:()->Unit){Button(onClick=action,enabled=enabled,modifier=Modifier.fillMaxWidth().heightIn(min=48.dp),shape=RoundedCornerShape(12.dp)){Text(label,fontWeight=FontWeight.SemiBold)}}
@Composable fun Secondary(label:String,enabled:Boolean=true,action:()->Unit){OutlinedButton(onClick=action,enabled=enabled,modifier=Modifier.fillMaxWidth().heightIn(min=46.dp),shape=RoundedCornerShape(12.dp)){Text(label)}}
@Composable fun Input(label:String,value:String,change:(String)->Unit,multi:Boolean=false){
    OutlinedTextField(value=value,onValueChange=change,label={Text(label)},modifier=Modifier.fillMaxWidth().testTag(label),singleLine=!multi,minLines=if(multi)3 else 1,shape=RoundedCornerShape(12.dp))
}
@Composable fun <T> Select(label:String,options:List<T>,selected:T?,name:(T)->String,change:(T)->Unit){
    var expanded by remember{mutableStateOf(false)}
    Column{Hint(label);Box{OutlinedButton(onClick={expanded=true},modifier=Modifier.fillMaxWidth(),shape=RoundedCornerShape(12.dp)){
        Text(selected?.let(name)?:"선택해 주세요",Modifier.weight(1f));Icon(Icons.Default.ArrowDropDown,null)}
        DropdownMenu(expanded,{expanded=false}){options.forEach{option->DropdownMenuItem(text={Text(name(option))},onClick={change(option);expanded=false})}}
    }}
}
@Composable fun Check(label:String,checked:Boolean,change:(Boolean)->Unit){Row(verticalAlignment=Alignment.CenterVertically){Checkbox(checked,change);Text(label)}}
@Composable fun Confirm(label:String,message:String,onDismiss:()->Unit,onConfirm:()->Unit){AlertDialog(onDismissRequest=onDismiss,title={Text(label)},text={Text(message)},confirmButton={TextButton(onClick={onDismiss();onConfirm()}){Text("확인")}},dismissButton={TextButton(onClick=onDismiss){Text("취소")}})}
@Composable fun Missing(nav:Navigation){Page("SSAI",nav){Hint("해당 항목을 찾을 수 없습니다.");Primary("돌아가기"){nav.back()}}}
fun timeText(value:Long)=SimpleDateFormat("MM.dd HH:mm",Locale.KOREA).format(Date(value))
private val photoCache=object:android.util.LruCache<String,androidx.compose.ui.graphics.ImageBitmap>(48*1024){
    override fun sizeOf(key:String,value:androidx.compose.ui.graphics.ImageBitmap)=value.width*value.height*4/1024
}
@Composable fun Photo(photo:String,modifier:Modifier=Modifier,focus:Alignment=Alignment.Center){
    val context=LocalContext.current
    val bitmap=remember(photo){photoCache.get(photo)?:runCatching{context.assets.open("media/$photo.jpg").use{BitmapFactory.decodeStream(it)}?.asImageBitmap()}.getOrNull()?.also{photoCache.put(photo,it)}}
    if(bitmap!=null)Image(bitmap,null,modifier,contentScale=ContentScale.Crop,alignment=focus)
    else Box(modifier.background(Brush.linearGradient(listOf(Color(0xFF4C6CE9),Color(0xFF283975)))))
}
@Composable fun AllTopics(catalog:Catalog,nav:Navigation,openChat:(String)->Unit){Page("전체 업무",nav){
    catalog.topics.filter{nav.current.id.isEmpty()||it.name==nav.current.id}.forEach{t->Section(t.name);CardBlock{t.prompts.forEach{RowItem(it){openChat(it)}}}}
    Section("업무 카탈로그");catalog.tasks.forEach{RowItem(it.name,it.topic){openChat(it.prompt)}}
}}
@Composable fun ChatListScreen(store:SsaiStore,nav:Navigation,openChat:(String)->Unit){Page("액션",nav,false,actions={IconButton(onClick={nav.go("settings")}){Icon(Icons.Default.Settings,"설정")}}){
    Primary("새 대화"){openChat("")}
    if(store.state.chats.isEmpty())Hint("아직 대화가 없습니다. 홈에서 요청을 선택하거나 새 대화를 시작하세요.")
    store.state.chats.filter{it.turns.isNotEmpty()||!it.draft.isNullOrBlank()}.sortedByDescending{it.updated}.forEach{c->RowItem(c.title,timeText(c.updated)+(if(c.watched)" · 계속 확인" else ""),Icons.Default.ChatBubbleOutline){nav.go("chat",c.id)}}
}}
@Composable fun DirectoryScreen(store:SsaiStore,nav:Navigation,kind:String,openChat:(String)->Unit,notify:(String)->Unit){
    val ctx=LocalContext.current
    var search by rememberSaveable{mutableStateOf("")};var adding by remember{mutableStateOf(false)}
    var name by rememberSaveable{mutableStateOf("")};var num by rememberSaveable{mutableStateOf("")}
    Page(when(kind){"ai"->"AI 상담사";"ars"->"보이는 ARS";"saved"->"저장한 연락처";else->"전화·연락처"},nav){
        Input("검색",search,{search=it})
        if(kind=="ai"){
            sampleProfiles.filter{(it.name+it.work).contains(search,true)}.forEach{p->RowItem(p.name,"공개 예시 · "+p.work,Icons.Default.Person){openChat(p.name+"와 상담할래")}}
            store.state.crews.filter{it.operational&&it.listed&&(it.shown.name+it.shown.work).contains(search,true)}.forEach{c->RowItem(c.live!!.profile.name,c.live.profile.work){openChat(c.live!!.profile.name+"와 상담할래")}}
        }else if(kind=="ars"){
            Hint("원격 전용 웹 상담 연결 전입니다. 아래는 기기 내 수신 시험입니다.")
            store.state.lines.filter{it.name.contains(search,true)}.forEach{l->RowItem(l.name,"보이는 ARS 미리보기"){openChat(l.name+" 보이는 ARS")}}
        }else{
            if(kind=="saved")store.state.pinned.orEmpty().forEach{id->
                SsaiDialogue.contacts(store.state).find{it.id==id}?.let{v->RowItem(v.name,v.number,Icons.Default.Phone){openChat(v.name+"에 문의하고 싶어")}}
                SsaiDialogue.advisors(store.state).find{it.first==id}?.second?.let{v->RowItem(v.name,v.work,Icons.Default.Person){openChat(v.name+"와 상담할래")}}
                store.state.lines.find{it.id==id}?.let{l->RowItem(l.name,"보이는 ARS"){openChat(l.name+" 보이는 ARS")}}
            }
            val contacts=(if(kind=="saved")emptyList()else publicContacts)+store.state.contacts
            contacts.filter{(it.name+it.number).contains(search,true)}.forEach{c->CardBlock{Text(c.name,fontWeight=FontWeight.Bold);Text(c.number);Secondary("전화 앱 열기"){runCatching{ctx.startActivity(Intent(Intent.ACTION_DIAL,Uri.parse("tel:${c.number}")))}.onFailure{notify("전화 앱을 열 수 없습니다.")}}
                if(c.url.isNotBlank())Secondary("공식 안내"){ctx.startActivity(Intent(Intent.ACTION_VIEW,Uri.parse(c.url)))}
                Secondary("액션으로 문의"){openChat(c.name+"에 문의하고 싶어")}
                if(c in store.state.contacts)TextButton(onClick={store.update{it.copy(contacts=it.contacts.filterNot{x->x.id==c.id})}}){Text("연락처 삭제")}
            }}
            Secondary("연락처 추가"){adding=true}
        }
    }
    if(adding)AlertDialog(onDismissRequest={adding=false},title={Text("연락처 추가")},text={Column{Input("이름",name,{name=it});Input("전화번호",num,{num=it})}},confirmButton={TextButton(onClick={val n=Switchboard.number(num);if(n==null||name.isBlank())notify("이름과 번호를 확인해 주세요.")else{store.update{it.copy(contacts=it.contacts+Contact(name=name,number=n))};adding=false;name="";num=""}}){Text("저장")}},dismissButton={TextButton(onClick={adding=false}){Text("취소")}})
}
