package com.hitel.ssai

import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.draw.drawBehind
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.BorderStroke
import android.os.Bundle
import android.content.Intent
import android.net.Uri
import android.graphics.BitmapFactory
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
    private val permission=registerForActivityResult(androidx.activity.result.contract.ActivityResultContracts.RequestMultiplePermissions()){PhoneBasics.answered()}
    override fun onStart(){super.onStart();PhoneBasics.asker={permission.launch(it)}}
    override fun onStop(){PhoneBasics.asker=null;super.onStop()}
    override fun onCreate(savedInstanceState:Bundle?){
        super.onCreate(savedInstanceState)
        app.rive.runtime.kotlin.core.Rive.init(applicationContext)
        enableEdgeToEdge()
        // The model keeps the store and running replies across rotation.
        val model by viewModels<SsaiViewModel>()
        CallCenter.start(this)
        LinkCenter.refresh(this)
        Desk.start(this);Desk.hello(this)
        request(intent.takeIf{savedInstanceState==null})
        setContent{MaterialTheme(colorScheme=scheme,typography=ssaiTypography()){
            CompositionLocalProvider(LocalStore provides model.store){SsaiApp(model.store,model.catalog,model.replies)}
        }}
    }
    override fun onResume(){super.onResume();Desk.hello(this)}
    override fun onNewIntent(intent:Intent){super.onNewIntent(intent);request(intent)}
    private fun request(intent:Intent?){
        val page=intent?.getStringExtra("page")?.takeIf{it in listOf("chat","record","work","works","start","receive","permissions","recording","models","skills","learn","face","notices")}?:return
        requested=Destination(page,intent.getStringExtra("id").orEmpty())
    }
}
/** A page asked for from a notification. */
internal var requested by mutableStateOf<Destination?>(null)
internal val LocalStore=staticCompositionLocalOf<SsaiStore>{error("No store")}
data class Destination(val page:String,val id:String="")
class Navigation {
    var stack by mutableStateOf(listOf(Destination("home")));private set
    val current get()=stack.last()
    fun go(page:String,id:String=""){val d=Destination(page,id);if(current!=d)stack=stack+d}
    fun tab(page:String,id:String=""){stack=listOf(Destination(page,id))}
    fun replaceChat(id:String){stack=stack.dropLast(1)+Destination("chat",id)}
    /** Moves between sibling tabs of one screen without growing the back stack. */
    fun swap(page:String,id:String=""){
        val siblings=listOf(listOf("teach","materials","exam","review"))
        if(siblings.any{current.page in it&&page in it})stack=stack.dropLast(1)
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
    // Editors are bottom sheets, as on the web, drawn over the page they were opened from.
    val top=nav.current
    val dest=nav.stack.last{it.page !in sheetPages}
    val state=store.state
    val snack=remember{SnackbarHostState()};val coroutine=rememberCoroutineScope()
    val notify:(String)->Unit={coroutine.launch{snack.showSnackbar(it)}}
    // A card of the home: the skills it names do the work. A shared one is fetched first, and one that nobody has yet is learned on the way.
    val startJobs:(String,List<AppJob>)->Unit={said,jobs->
        val chat=AppCenter.offer(Chat(title=said,turns=listOf(Turn("user",said),Turn("assistant",jobs.map{it.app}.distinct().joinToString(", ")+"에서 확인할게요.")),watched=HomeFeed.watched(said)),said,jobs)
        store.update{it.putChat(chat)};nav.go("chat",chat.id)
        coroutine.launch{HomeFeed.take(jobs);AppCenter.begin(chat.id)}
    }
    val ask:Ask=ask@{prompt,favor,dry->
        if(!dry&&favor.isEmpty()&&AppCenter.recall(prompt)==null)HomeFeed.jobs(prompt)?.let{startJobs(prompt,it);return@ask}
        val hasPrompt=prompt.isNotBlank()
        val chat=Chat(title=prompt.ifBlank{"새 대화"},
            turns=if(hasPrompt)listOf(Turn("user",prompt))else emptyList(),
            awaitingReply=hasPrompt,queued=hasPrompt,dry=dry,favor=favor)
        val learned=if(hasPrompt&&!dry)AppCenter.recall(prompt) else null
        val next=when{
            learned!=null->AppCenter.offer(chat,prompt,learned).copy(turns=chat.turns+Turn("assistant",AppTalk.opening(learned,true)),awaitingReply=false,queued=false)
            hasPrompt&&!AppCenter.asked(prompt)->SsaiDialogue.answer(chat,store.state,prompt)?:chat
            else->chat
        }
        store.update{it.putChat(next)}
        // A new conversation is where the action tab begins; one that was started elsewhere leads back there.
        if(hasPrompt)nav.go("chat",next.id) else nav.tab("chat",next.id)
        if(learned!=null)AppCenter.begin(next.id)
    }
    val startSkill:(Skill,Map<String,String>)->Unit={s,values->
        val said=AppTalk.fill(s.goal,values)
        val job=AppJob(app=s.app,pkg=s.pkg,goal=s.goal,values=values,answer=s.answer,skill=s.id,said=said)
        val chat=AppCenter.offer(Chat(title=said,turns=listOf(Turn("user",said),Turn("assistant",AppTalk.opening(job,true)))),said,job)
        store.update{it.putChat(chat)};nav.go("chat",chat.id);AppCenter.begin(chat.id)
    }
    val newChat={ask("","",false)}
    LaunchedEffect(requested){
        val d=requested?:return@LaunchedEffect
        requested=null
        if(d.page in listOf("receive","skills","home"))nav.tab(d.page)
        else if(d.page!="chat"||store.state.chats.any{it.id==d.id})nav.go(d.page,d.id)
    }
    BackHandler(enabled=top.page!="home"||nav.stack.size>1){nav.back()}
    // The bar stays on the tabs and on what is inside them. The menu, the settings and rehearsals are outside.
    val tab=when(dest.page){
        "home","directory","topics","works","work","biz"->"home"
        "chat","chatList","favors","favor","skills","skill","learn"->"chat"
        "receive","flow","keypad","videoSetup","peopleFlow","sets","set","records","record","face","links","link"->"receive"
        "crews","create","createForm","edit","crew","crewRecords","teach","materials","exam","review"->"crews"
        else->null
    }
    Scaffold(containerColor=Color.White,snackbarHost={SnackbarHost(snack)},bottomBar={
        if(tab!=null) ActionNav(tab){id->
            if(id=="chat"){
                if(dest.page!="chat")ask("","",false)
            }else nav.tab(id)
        }
    }){insets->
        Surface(Modifier.fillMaxSize().padding(insets).consumeWindowInsets(insets),color=Color.White){Column{
            ClosedLine()
            Box(Modifier.weight(1f)){when(dest.page){
                "home"->saved.SaveableStateProvider("home"){HomeScreen(state,nav,{ask(it,"",false)},startJobs){c->store.update{it.putChat(c)};nav.go("chat",c.id)}}
                "biz"->com.hitel.ssai.biz.BizScreen(nav)
                "chatList"->ChatListScreen(store,nav){ask(it,"",false)}
                "directory"->DirectoryScreen(store,nav,dest.id,{ask(it,"",false)},notify)
                "topics"->AllTopics(nav){ask(it,"",false)}
                "works"->WorksScreen(store,nav)
                "work"->state.cards.firstOrNull{it.id==dest.id}?.let{key(it.id){WorkScreen(store,it,nav,notify)}}?:Missing(nav)
                "start"->StartScreen(store,nav,notify)
                "menu"->MenuScreen(store,nav,notify)
                "account"->AccountScreen(store,nav,notify)
                "notice"->NoticeScreen(store,nav,dest.id)
                "shop"->ShopScreen(store,nav,notify)
                "people"->PeopleScreen(store,nav,notify)
                "notices"->NoticesScreen(store,nav)
                "help"->HelpScreen(nav,notify)
                "settings"->SettingsScreen(nav)
                "appSettings"->AppSettingsScreen(nav)
                "myInfo"->MyInfoScreen(nav,notify)
                "noticeSettings"->NoticeSettingsScreen(nav)
                "permissions"->PermissionScreen(nav,notify)
                "data"->DataScreen(store,nav,notify)
                "chat"->state.chats.firstOrNull{it.id==dest.id}?.let{key(it.id){ChatScreen(store,replies,it,nav,{c->
                    val said=c.turns.first{t->t.role=="user"}.text
                    store.update{s->s.favors.find{f->f.id==c.favor}?.let{f->s.putFavor(f.copy(runs=f.runs+1,used=System.currentTimeMillis()))}?:s}
                    ask(said,c.favor,false)},notify)}}?:Missing(nav)
                "favors"->FavorsScreen(store,nav,ask,newChat)
                "favor"->state.favors.firstOrNull{it.id==dest.id}?.let{key(it.id){FavorScreen(store,it,nav,ask,notify)}}?:Missing(nav)
                "skills"->SkillsScreen(nav,newChat,notify)
                "skill"->SkillBook.find(dest.id)?.let{SkillScreen(it,nav,startSkill,notify)}?:Missing(nav)
                "learn"->LearnScreen(nav,dest.id,notify)
                "receive"->ReceiveScreen(store,nav,notify)
                "links"->LinksScreen(store,nav,notify)
                "link"->LinkEditor(store,nav,dest.id,notify)
                "flow"->key(dest){FlowScreen(store,nav,dest.id,notify)}
                "keypad"->key(dest){KeypadScreen(store,nav,dest.id,notify)}
                "videoSetup"->key(dest){VideoSetupScreen(store,nav,dest.id,notify)}
                "peopleFlow"->PeopleFlowScreen(store,nav,dest.id,notify)
                "callTry"->key(dest){CallTryScreen(store,nav,dest.id,notify)}
                "sets"->SetsScreen(store,nav)
                "set"->state.lines.firstOrNull{it.id==dest.id}?.let{SetScreen(store,it,nav,notify)}?:Missing(nav)
                "key"->KeyScreen(nav,dest.id,notify)
                "models"->ModelScreen(nav,notify)
                "recording"->RecordingScreen(nav,notify)
                "voice"->VoiceScreen(nav,notify)
                "face"->FaceScreen(nav,dest.id,notify)
                "trial"->TrialScreen(store,nav,dest.id,notify)
                "records"->RecordsScreen(store,nav,"")
                "crewRecords"->RecordsScreen(store,nav,dest.id)
                "record"->state.records.firstOrNull{it.id==dest.id}?.let{RecordScreen(store,it,nav,notify)}?:Missing(nav)
                "crews"->CrewsScreen(store,nav)
                "create"->CrewBuilderScreen(store,catalog,nav,notify)
                "createForm"->CrewEditor(store,nav,null,notify)
                "edit"->state.crew(dest.id)?.let{CrewEditor(store,nav,it,notify)}?:Missing(nav)
                "crew"->state.crew(dest.id)?.let{CrewScreen(store,it,nav,notify)}?:Missing(nav)
                "teach"->state.crew(dest.id)?.let{TeachScreen(store,it,nav,notify)}?:Missing(nav)
                "materials"->state.crew(dest.id)?.let{MaterialsScreen(store,it,nav,notify)}?:Missing(nav)
                "exam"->state.crew(dest.id)?.let{ExamScreen(store,it,nav,notify)}?:Missing(nav)
                "review"->state.crew(dest.id)?.let{ReviewScreen(store,it,nav,notify)}?:Missing(nav)
                else->Missing(nav)
            }}
            }
            when(top.page){
                "line"->key(top){LineEditor(store,nav,top.id,notify)}
                "rule"->key(top){RuleEditor(store,nav,top.id,notify)}
                "assignment"->key(top){AssignmentEditor(store,nav,top.id,notify)}
                "exception"->key(top){ExceptionEditor(store,nav,top.id,notify)}
            }
            DeskGate()
        }
    }
}
private val sheetPages=setOf("line","rule","assignment","exception")
// The sub-screens share these pieces.
@Composable fun Page(title:String,nav:Navigation,content:@Composable ColumnScope.()->Unit){
    DeskPage(title,nav,emptyList(),0,back=true){Spaced(14.dp,content)}
}
@Composable fun Section(title:String,action:String="",onAction:()->Unit={}){
    Row(Modifier.padding(top=6.dp),verticalAlignment=Alignment.CenterVertically){
        Label(title,18f,750,modifier=Modifier.weight(1f))
        if(action.isNotBlank())DeskLink(action,onAction)
    }
}
@Composable fun CardBlock(content:@Composable ColumnScope.()->Unit){
    Column(Modifier.fillMaxWidth().border(1.dp,LineColor,RoundedCornerShape(14.dp)).padding(horizontal=14.dp,vertical=10.dp),verticalArrangement=Arrangement.spacedBy(8.dp),content=content)
}
@Composable fun Hint(text:String){Label(text,13f,400,Muted,line=1.55f)}
@Composable fun Badge(text:String)=Chip(text)
@Composable fun RowItem(title:String,subtitle:String="",icon:ImageVector=Icons.Default.ChevronRight,action:()->Unit){
    Column{
        DeskRow(title,subtitle,if(icon==Icons.Default.ChevronRight)null else ({DeskBadge(icon=icon,size=40.dp)}),open=action)
        HorizontalDivider(color=LineColor)
    }
}
@Composable fun Primary(label:String,enabled:Boolean=true,action:()->Unit)=DeskButton(label,enabled=enabled,open=action)
@Composable fun Secondary(label:String,enabled:Boolean=true,action:()->Unit)=DeskButton(label,background=Color.White,color=Color(0xff26364e),outline=Color(0xffdce4f0),enabled=enabled,open=action)
private val FieldLine=Color(0xFFCCD6E5)
/** A labelled box like the web's form fields. [secret] hides the text and keeps the keyboard from learning it. */
@Composable fun Input(label:String,value:String,change:(String)->Unit,multi:Boolean=false,placeholder:String="",secret:Boolean=false){
    Column(verticalArrangement=Arrangement.spacedBy(6.dp)){
        Label(label,14f,650)
        OutlinedTextField(value=value,onValueChange=change,modifier=Modifier.fillMaxWidth().testTag(label),singleLine=!multi,minLines=if(multi)3 else 1,
            shape=RoundedCornerShape(14.dp),textStyle=LocalTextStyle.current.copy(fontSize=16.sp),
            placeholder=if(placeholder.isEmpty())null else ({Label(placeholder,15f,400,Color(0xFF737F93))}),
            visualTransformation=if(secret)PasswordVisualTransformation() else VisualTransformation.None,
            keyboardOptions=if(secret)KeyboardOptions(keyboardType=KeyboardType.Password,autoCorrectEnabled=false) else KeyboardOptions.Default,
            colors=OutlinedTextFieldDefaults.colors(unfocusedBorderColor=FieldLine,focusedBorderColor=Blue))
    }
}
@Composable fun <T> Select(label:String,options:List<T>,selected:T?,name:(T)->String,change:(T)->Unit){
    var expanded by remember{mutableStateOf(false)}
    Column(verticalArrangement=Arrangement.spacedBy(6.dp)){
        Label(label,14f,650)
        Box{
            Row(Modifier.fillMaxWidth().heightIn(min=48.dp).clip(RoundedCornerShape(14.dp)).border(1.dp,FieldLine,RoundedCornerShape(14.dp))
                .clickable{expanded=true}.padding(horizontal=13.dp),verticalAlignment=Alignment.CenterVertically){
                Label(selected?.let(name)?:"선택해 주세요",16f,400,modifier=Modifier.weight(1f))
                Icon(SsaiIcons.Down,null,Modifier.size(18.dp),tint=Muted)
            }
            DropdownMenu(expanded,{expanded=false}){options.forEach{option->DropdownMenuItem(text={Text(name(option))},onClick={change(option);expanded=false})}}
        }
    }
}
@Composable fun Check(label:String,checked:Boolean,change:(Boolean)->Unit){
    Row(Modifier.fillMaxWidth().heightIn(min=44.dp).toggleable(checked,role=Role.Checkbox,onValueChange=change),verticalAlignment=Alignment.CenterVertically){
        Checkbox(checked,null);Spacer(Modifier.width(9.dp));Label(label,14f,400)
    }
}
@Composable fun Confirm(label:String,message:String,onDismiss:()->Unit,onConfirm:()->Unit){AlertDialog(onDismissRequest=onDismiss,title={Text(label)},text={Text(message)},confirmButton={TextButton(onClick={onDismiss();onConfirm()}){Text("확인")}},dismissButton={TextButton(onClick=onDismiss){Text("취소")}})}
@Composable fun Missing(nav:Navigation){Page("SSAI",nav){Hint("해당 항목을 찾을 수 없습니다.");Primary("돌아가기"){nav.back()}}}
fun timeText(value:Long)=SimpleDateFormat("MM.dd HH:mm",Locale.KOREA).format(Date(value))
private val photoCache=object:android.util.LruCache<String,androidx.compose.ui.graphics.ImageBitmap>(48*1024){
    override fun sizeOf(key:String,value:androidx.compose.ui.graphics.ImageBitmap)=value.width*value.height*4/1024
}
@Composable fun Photo(photo:String,modifier:Modifier=Modifier,focus:Alignment=Alignment.Center){
    val context=LocalContext.current
    if(photo.startsWith("https://")){
        val far by produceState(photoCache.get(photo),photo){if(value==null)value=HomeFeed.picture(context,photo)?.also{photoCache.put(photo,it)}}
        far?.let{Image(it,null,modifier,contentScale=ContentScale.Crop,alignment=focus)}?:Box(modifier.background(Brush.linearGradient(listOf(Color(0xFF4C6CE9),Color(0xFF283975)))))
        return
    }
    val bitmap=remember(photo){photoCache.get(photo)?:runCatching{context.assets.open("media/$photo.jpg").use{BitmapFactory.decodeStream(it)}?.asImageBitmap()}.getOrNull()?.also{photoCache.put(photo,it)}}
    if(bitmap!=null)Image(bitmap,null,modifier,contentScale=ContentScale.Crop,alignment=focus)
    else Box(modifier.background(Brush.linearGradient(listOf(Color(0xFF4C6CE9),Color(0xFF283975)))))
}
