package com.hitel.ssai

import androidx.compose.ui.draw.drawBehind
import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.launch

private val languages=listOf("한국어","English","Tiếng Việt")

@Composable fun HomeScreen(state:AppState,nav:Navigation,openChat:(String)->Unit,openJobs:(String,List<AppJob>)->Unit,startAction:(Chat)->Unit){
    var q by rememberSaveable{mutableStateOf("")}
    var category by rememberSaveable{mutableIntStateOf(-1)}
    var sheet by rememberSaveable{mutableStateOf("")}
    var lang by rememberSaveable(state.language){mutableIntStateOf(languages.indexOf(state.language).coerceAtLeast(0))}
    fun t(ko:String,en:String,vi:String)=when(lang){1->en;2->vi;else->ko}
    val context=LocalContext.current
    // What stands on the home is the server's; what it stands next to, the chats and the crews, is this phone's.
    val doc=HomeFeed.doc
    LaunchedEffect(Unit){while(true){HomeFeed.refresh(context);kotlinx.coroutines.delay(300_000)}}
    val topic=doc.topics.getOrNull(category)
    val kind=VoicePrefs.tts(context)
    val mouth=remember(kind){Mouths.create(context,kind)}
    var reading by remember{mutableStateOf(false)}
    DisposableEffect(mouth){onDispose{mouth.close()}}
    val list=rememberLazyListState()
    val scope=rememberCoroutineScope()
    val hour=koreaNow().hour
    val sections=doc.sections.filter{it.on(lang,hour)&&when(it.kind){
        "recent"->state.chats.any{c->c.turns.isNotEmpty()}
        "shared"->doc.skills.any{s->s.shared=="shared"&&!HomeFeed.mine(s)}
        else->true
    }&&(topic==null||it.kind !in listOf("shortcuts","recent","shared","photos","compare")&&it.id!="call-heading")}
    // Jumps leave room for the composer that stays at the top.
    val underComposer=-with(androidx.compose.ui.platform.LocalDensity.current){83.dp.roundToPx()}
    val width=LocalConfiguration.current.screenWidthDp.coerceAtMost(480)
    val pad=(width*.047f).coerceIn(16f,21f).dp
    val vw={percent:Float,min:Float,max:Float->(width*percent/100f).coerceIn(min,max)}

    fun photo(prompt:String){startAction(Chat(title=prompt,draft=prompt,photoPanel=true))}
    fun composerSend(){
        if(q.isBlank())startAction(Chat(title="음성 질문",voiceStart=true))else openChat(q)
        q=""
    }
    fun readAloud(){
        if(reading){mouth.stop();reading=false;return}
        val words=when{
            lang==0&&topic==null->"무엇을 해 드릴까요? "+doc.topics.joinToString(", "){it.name}
            lang==0->topic!!.items.joinToString(". "){it.say[0]}
            else->t("","How can I help?","Tôi có thể giúp gì?")
        }
        reading=true
        mouth.speak(words,listOf("ko-KR","en-US","vi-VN")[lang]){reading=false}
    }
    fun jump(kind:String){val at=sections.indexOfFirst{it.kind==kind};if(at>=0)scope.launch{list.animateScrollToItem(at+3,underComposer)}}
    fun act(d:HomeDo){
        val say=d.say[lang]
        when{
            d.go.startsWith("#")->jump(d.go.drop(1))
            d.go.isNotEmpty()->when(val page=d.go.substringBefore('/')){
                "receive","crews","skills"->nav.tab(page)
                "directory","topics","learn","skill","links"->nav.go(page,d.go.substringAfter('/',""))
                else->Unit
            }
            d.photo->photo(say)
            say.isNotBlank()->openChat(say)
        }
    }
    fun near(area:String,what:String,skill:String){
        val say="$area $what 위치와 연락처를 지도에서 찾아줘"
        val s=doc.skill(skill)?.takeIf{AppTalk.slots(it.goal).size==1}
        if(s==null)openChat(say) else openJobs(say,listOf(s.job(mapOf(AppTalk.slots(s.goal)[0] to "$area $what"))))
    }
    val chats=state.chats.filter{it.turns.isNotEmpty()}.sortedByDescending{it.updated}

    Box(Modifier.fillMaxSize(),contentAlignment=Alignment.TopCenter){
        LazyColumn(Modifier.widthIn(max=480.dp).fillMaxSize().testTag("home-list"),state=list){
            item(key="header"){
                Row(Modifier.fillMaxWidth().drawBehind{drawLine(LineColor,Offset(0f,size.height),Offset(size.width,size.height),1.dp.toPx())}
                    .heightIn(min=64.dp).padding(start=pad,end=pad-8.dp,top=6.dp),verticalAlignment=Alignment.CenterVertically){
                    Mark()
                    Spacer(Modifier.width(7.dp))
                    Label("SSAI",25f,880,modifier=Modifier.weight(1f))
                    Row(Modifier.heightIn(min=44.dp).clip(RoundedCornerShape(18.dp)).clickable{sheet="lang"}.padding(horizontal=7.dp),verticalAlignment=Alignment.CenterVertically){
                        Icon(Lucide.Globe2,null,Modifier.size(22.dp))
                        Spacer(Modifier.width(6.dp))
                        Label(languages[lang],15f,620)
                    }
                    IconTap(Lucide.Volume2,t("화면 읽어 주기","Read aloud","Đọc màn hình")){readAloud()}
                    IconTap(Lucide.History,t("이전 대화","Recent chats","Trò chuyện gần đây")){sheet="history"}
                    MenuTap(nav)
                }
            }
            stickyHeader(key="composer"){
                Box(Modifier.fillMaxWidth().background(Color.White).padding(start=pad,end=pad,top=6.dp,bottom=12.dp)){
                    HomeComposer(q,{q=it},t("무엇을 해 드릴까요?","How can I help?","Tôi có thể giúp gì?"),
                        camera={photo(q.ifBlank{t("사진을 첨부했어요.","Photo attached.","Đã đính kèm ảnh.")});q=""},send={composerSend()})
                }
            }
            item(key="biz-menu"){
                Box(Modifier.fillMaxWidth().padding(start=pad,end=pad,bottom=8.dp)){
                    SoftButton(t("비즈","Biz","Kinh doanh"),Modifier.fillMaxWidth().testTag("biz-menu"),action={nav.go("biz")})
                }
            }
            fun section(key:String,top:Dp=14.dp,content:@Composable ColumnScope.()->Unit){
                item(key=key){Column(Modifier.fillMaxWidth().padding(start=pad,end=pad,top=top),content=content)}
            }
            sections.forEach{s->
                val gap=if(s.top>=0)s.top.dp else when(s.kind){"topics"->2.dp;"shortcuts"->17.dp;"recent"->28.dp;"hero","tiles"->14.dp;"rows"->8.dp;else->30.dp}
                section(s.id,gap){when(s.kind){
                    "topics"->{
                        LazyRow(horizontalArrangement=Arrangement.spacedBy(7.dp)){
                            item{Pill("추천",topic==null){category=-1}}
                            itemsIndexed(s.topics){i,t->Pill(t.name,category==i){category=i}}
                        }
                        Spacer(Modifier.height(14.dp))
                        if(topic==null)Deck(s,vw,::act)
                        else{
                            Banner(topic.photo,topic.name,topic.items[0].say[0],"액션으로 시작",190.dp,24f){act(topic.items[0])}
                            Spacer(Modifier.height(8.dp))
                            topic.items.drop(1).forEach{d->RequestRow(d.say[0]){act(d)}}
                        }
                        if(topic!=null)chats.firstOrNull()?.let{last->
                            Spacer(Modifier.height(18.dp))
                            Row(Modifier.fillMaxWidth().heightIn(min=55.dp).clip(RoundedCornerShape(18.dp)).background(Color(0xfff0f4ff))
                                .clickable{nav.go("chat",last.id)}.padding(horizontal=15.dp,vertical=13.dp),verticalAlignment=Alignment.CenterVertically){
                                Icon(Lucide.History,null,Modifier.size(19.dp),tint=Color(0xff223f94));Spacer(Modifier.width(11.dp))
                                Label("이어서",15f,610,Color(0xff223f94));Spacer(Modifier.width(11.dp))
                                Label(last.title,15f,510,Color(0xff4b5870),Modifier.weight(1f),lines=1)
                            }
                        }
                    }
                    "shortcuts"->Row(Modifier.fillMaxWidth()){s.items.take(5).forEach{i->Shortcut(i.label[lang],homeIcon(i.icon),paint(i.back,0xfff2f4f7),paint(i.tint,0xff394560)){act(i.act)}}}
                    "recent"->{
                        Heading(s.title[lang],"전체 보기"){nav.go("chatList")}
                        Spacer(Modifier.height(12.dp))
                        LazyRow(horizontalArrangement=Arrangement.spacedBy(12.dp)){
                            itemsIndexed(chats.take(5)){_,c->
                                val status=when{c.stopped->"중단";c.job!=null->c.job.app+" · "+c.job.status.label;c.choiceStatus.isNotEmpty()->c.choiceStatus;else->"대화 중"}
                                Column(Modifier.width((width*.6f).dp).heightIn(min=124.dp).clip(RoundedCornerShape(19.dp)).background(Color(0xfff2f5fc))
                                    .clickable{nav.go("chat",c.id)}.padding(17.dp),verticalArrangement=Arrangement.spacedBy(9.dp)){
                                    Label(status,13f,650,Color(0xff204fce))
                                    Label(c.title,16f,700,lines=2)
                                    Label(timeText(c.updated),12f,400,Color(0xff586580))
                                }
                            }
                        }
                    }
                    "shared"->{
                        Heading(s.title[lang])
                        doc.skills.filter{it.shared=="shared"&&!HomeFeed.mine(it)}.sortedByDescending{it.edited}.take(5).forEach{k->
                            var taking by remember(k.id){mutableStateOf("")}
                            ListLine(k.title,k.app+" · "+taking.ifEmpty{"누르면 받아요"},SsaiIcons.Down){scope.launch{taking="받는 중";if(!HomeFeed.take(k))taking="지금은 받을 수 없어요"}}
                        }
                    }
                    "photos"->{
                        Heading(s.title[lang])
                        Spacer(Modifier.height(12.dp))
                        Column(verticalArrangement=Arrangement.spacedBy(11.dp)){
                            s.items.chunked(2).forEach{pair->Row(horizontalArrangement=Arrangement.spacedBy(11.dp)){
                                pair.forEach{d->Mini(d.photo,d.label[lang],Modifier.weight(1f).height(164.dp)){act(d.act)}}
                                if(pair.size==1)Spacer(Modifier.weight(1f))
                            }}
                        }
                    }
                    "compare"->{
                        Heading(s.title[lang],note=s.note)
                        Spacer(Modifier.height(12.dp))
                        LazyRow(horizontalArrangement=Arrangement.spacedBy(12.dp)){
                            itemsIndexed(s.items){n,i->
                                val jobs=doc.uses(i.act).map{(skill,values)->skill.job(values)}
                                val apps=jobs.map{it.app}.distinct()
                                val colors=if(n%2==0)listOf(Color(0xffe9efff),Color(0xffeef8ff))else listOf(Color(0xffefecff),Color(0xfff8f4ff))
                                Column(Modifier.width((width*.77f).dp).clip(RoundedCornerShape(19.dp)).background(Brush.linearGradient(colors))
                                    .clickable{
                                        // Comparison cards already describe an exact job list. Do not
                                        // re-resolve their sentence through possibly learned shortcuts.
                                        val say=i.act.say[lang]
                                        if(jobs.isNotEmpty()&&say.isNotBlank()&&i.act.go.isEmpty()&&!i.act.photo)openJobs(say,jobs)
                                        else act(i.act)
                                    }.padding(17.dp),verticalArrangement=Arrangement.spacedBy(16.dp)){
                                    Label(i.label[lang],18f,700)
                                    Row(horizontalArrangement=Arrangement.spacedBy(5.dp),verticalAlignment=Alignment.CenterVertically){
                                        apps.take(3).forEach{Box(Modifier.background(Color.White,RoundedCornerShape(10.dp)).padding(horizontal=8.dp,vertical=9.dp)){Label(it,13f,700,lines=1)}}
                                        if(apps.size>3)Label("+"+(apps.size-3),13f,500)
                                    }
                                    Row(Modifier.fillMaxWidth(),verticalAlignment=Alignment.CenterVertically){
                                        Label(i.button[lang].ifEmpty{"시작하기"},13f,650,Color(0xff204fce));Icon(SsaiIcons.Next,null,Modifier.size(15.dp),tint=Color(0xff204fce))
                                        Spacer(Modifier.weight(1f));Label(HomeFeed.state(i.act),12f,600,Color(0xff586580),lines=1)
                                    }
                                }
                            }
                        }
                    }
                    "heading"->Heading(s.title[lang])
                    "hero"->{
                        val large=s.size=="large"
                        Hero(s.photo,homeIcon(s.icon),s.eyebrow[lang],s.title[lang],if(lang!=0)(if(large)26f else 24f) else if(large)vw(7.8f,28f,33f) else 28.5f,
                            if(large)vw(66f,245f,279f).dp else 219.dp,if(s.focus=="end")Alignment.CenterEnd else Alignment.Center,{act(s.act)},
                            s.items.take(2).map{i->HeroAction(homeIcon(i.icon),i.label[lang]){act(i.act)}})
                    }
                    "rows"->{if(!s.title.isEmpty)Heading(s.title[lang]);s.asks.forEach{d->RequestRow(d.say[lang]){act(d)}}}
                    "people"->{
                        Heading(s.title[lang],"전체 보기"){nav.go("directory","ai")}
                        Spacer(Modifier.height(12.dp))
                        LazyRow(horizontalArrangement=Arrangement.spacedBy(12.dp)){
                            itemsIndexed(SsaiDialogue.advisors(state)){i,(_,p)->
                                Column(Modifier.width(143.dp).heightIn(min=156.dp).border(1.dp,Color(0xffe1e7f3),RoundedCornerShape(19.dp)).clip(RoundedCornerShape(19.dp))
                                    .clickable{openChat(p.name+"와 상담할래")}.padding(14.dp),verticalArrangement=Arrangement.spacedBy(7.dp)){
                                    Box(Modifier.size(46.dp).background(if(i%2==0)Color(0xffe6efff)else Color(0xffddf7eb),CircleShape),contentAlignment=Alignment.Center){
                                        Label(p.name.take(1),19f,700,if(i%2==0)Color(0xff3258e5)else Color(0xff08796e))
                                    }
                                    Spacer(Modifier.height(5.dp))
                                    Label(p.name,15f,700,lines=2)
                                    Label(p.kind+" · "+p.work,13f,400,Color(0xff5f6e89),lines=2)
                                }
                            }
                        }
                        Spacer(Modifier.height(14.dp))
                        Row(horizontalArrangement=Arrangement.spacedBy(11.dp)){
                            SoftButton("보이는 ARS",Modifier.weight(1f)){nav.go("directory","ars")}
                            SoftButton("저장한 연락처",Modifier.weight(1f)){nav.go("directory","saved")}
                        }
                    }
                    "near"->{
                        val area=state.area
                        Heading(s.title[lang],area){sheet="area"}
                        Spacer(Modifier.height(12.dp))
                        MapCard("$area 지도에서 찾기"){near(area,"주변",s.skill)}
                        Spacer(Modifier.height(13.dp))
                        LazyRow(horizontalArrangement=Arrangement.spacedBy(7.dp)){itemsIndexed(s.words){_,x->Pill(x){near(area,x,s.skill)}}}
                        Spacer(Modifier.height(6.dp))
                        if(area=="강서구")publicContacts.forEach{c->
                            ListLine(c.name,c.number,SsaiIcons.Phone){openChat(c.name+"에 문의하고 싶어")}
                        }
                    }
                    "snaps"->{
                        Heading(s.title[lang])
                        Spacer(Modifier.height(12.dp))
                        LazyRow(horizontalArrangement=Arrangement.spacedBy(12.dp)){
                            itemsIndexed(s.items){_,i->Mini(i.photo,i.label[lang],Modifier.width((width*.4f).dp).height(171.dp)){act(i.act)}}
                        }
                    }
                    "tiles"->{
                        val height=vw(52f,189f,224f).dp
                        Column(verticalArrangement=Arrangement.spacedBy(13.dp)){s.items.chunked(2).forEach{pair->Row(horizontalArrangement=Arrangement.spacedBy(13.dp)){
                            pair.forEach{i->Tile(i.photo,homeIcon(i.icon),i.label[lang],Modifier.weight(1f).height(height)){act(i.act)}}
                            if(pair.size==1)Spacer(Modifier.weight(1f))
                        }}}
                    }
                    "watch"->{
                        val watched=state.chats.filter{it.watched&&!it.stopped}
                        Heading(s.title[lang],s.link){val at=doc.topics.indexOfFirst{it.name==s.topic};if(at>=0){category=at;jump("topics")}}
                        watched.take(4).forEach{c->ListLine(c.title,c.job?.let{it.app+" · "+it.status.label}?:c.task?.conditions?.ifBlank{null}?:"저장한 조건",SsaiIcons.Next){nav.go("chat",c.id)}}
                        if(watched.isEmpty())s.asks.forEach{d->RequestRow(d.say[lang]){act(d)}}
                        Spacer(Modifier.height(10.dp))
                        if(s.note.isNotEmpty())Label(s.note,13f,400,Color(0xff5f6e89))
                    }
                    "mine"->{
                        Heading(s.title[lang])
                        Spacer(Modifier.height(12.dp))
                        Row(horizontalArrangement=Arrangement.spacedBy(11.dp)){
                            SoftButton("받기",Modifier.weight(1f),SsaiIcons.Receive){nav.tab("receive")}
                            SoftButton("AI 크루",Modifier.weight(1f),SsaiIcons.Agent){nav.tab("crews")}
                        }
                    }
                    "directory"->{
                        Heading(s.title[lang],note="${doc.topics.size}개 분야 · ${doc.topics.sumOf{it.items.size}}가지 요청")
                        Spacer(Modifier.height(12.dp))
                        Column(Modifier.testTag("home-directory"),verticalArrangement=Arrangement.spacedBy(7.dp)){
                            doc.topics.withIndex().chunked(3).forEach{row->Row(horizontalArrangement=Arrangement.spacedBy(7.dp)){
                                row.forEach{(i,t)->SoftButton(t.name,Modifier.weight(1f),SsaiIcons.named(t.icon),14f,min=53.dp){category=i;jump("topics")}}
                                repeat(3-row.size){Spacer(Modifier.weight(1f))}
                            }}
                        }
                    }
                }}
            }
            section("footer",20.dp){
                Row(Modifier.fillMaxWidth().padding(bottom=24.dp),verticalAlignment=Alignment.CenterVertically,horizontalArrangement=Arrangement.SpaceBetween){
                    SoftButton(t("기기 연결 상태","Device status","Thiết bị"),icon=Lucide.Settings2,size=15f,color=Color(0xff324564),iconTint=Color(0xff324564),min=48.dp){sheet="setup"}
                    SoftButton(t("시안 정보","About","Giới thiệu"),icon=Lucide.Info,size=15f,background=Color.White,min=48.dp,iconTint=Ink){sheet="about"}
                }
            }
        }
    }

    val close={sheet=""}
    val uri=LocalUriHandler.current
    when(sheet){
        "lang"->Sheet(t("언어","Language","Ngôn ngữ"),close){
            languages.forEachIndexed{i,name->ChoiceRow(name,if(i==lang)Lucide.Check else null,i==lang){lang=i;sheet=""}}
        }
        "history"->Sheet(t("이전 대화","Recent chats","Trò chuyện gần đây"),close){
            if(chats.isEmpty())Hint(t("아직 대화가 없어요. 사진을 누르거나 직접 말해 보세요.","No chats yet. Pick a scene or ask a question.","Chưa có trò chuyện. Chọn tình huống hoặc đặt câu hỏi."))
            chats.take(20).forEach{c->ChoiceRow(c.title,Lucide.MessageCircle){sheet="";nav.go("chat",c.id)}}
            Spacer(Modifier.height(12.dp))
            SoftButton(t("즐겨찾기와 연락처","Saved contacts","Liên hệ"),Modifier.fillMaxWidth()){sheet="";nav.go("directory","saved")}
        }
        "setup"->Sheet(t("기기 연결 상태","Device status","Thiết bị"),close){
            Hint(t("음성 입력과 읽어 주기는 기기 지원과 권한이 필요해요.","Speech features depend on device support and permissions.","Âm thanh cần quyền và hỗ trợ của thiết bị."))
            Spacer(Modifier.height(10.dp))
            Hint(t("다른 앱에서 일하려면 앱 조작을 켜고 접근성에서 SSAI를 켜 주세요. 결제는 언제나 직접 눌러요.","To work in other apps, turn on app control and SSAI in Accessibility. You always press pay yourself.","Để làm việc trong ứng dụng khác, hãy bật điều khiển ứng dụng và SSAI trong Trợ năng. Bạn luôn tự bấm thanh toán."))
            Spacer(Modifier.height(14.dp))
            SoftButton(t("전체 업무","All tasks","Tất cả"),Modifier.fillMaxWidth()){sheet="";nav.go("topics")}
            Spacer(Modifier.height(8.dp))
            SoftButton(t("설정 열기","Settings","Cài đặt"),Modifier.fillMaxWidth()){sheet="";nav.go("settings")}
        }
        "about"->Sheet(t("SSAI 홈 시안","SSAI home preview","Bản xem thử SSAI"),close){
            Hint(t("장면을 누르면 그 부탁으로 시작해요. 필요한 앱은 이 폰에서 열어 확인하고, 결제는 직접 눌러요.","Tap a scene to start. The apps it needs are opened on this phone, and you press pay yourself.","Chạm vào một cảnh để bắt đầu. Ứng dụng cần thiết được mở trên điện thoại này và bạn tự bấm thanh toán."))
            ChoiceRow("Unsplash · "+t("사진 출처","Photo credits","Nguồn ảnh")){uri.openUri("https://unsplash.com/license")}
            ChoiceRow("Pretendard · SIL OFL 1.1"){uri.openUri("https://github.com/orioncactus/pretendard")}
            ChoiceRow("Lucide · ISC"){uri.openUri("https://lucide.dev/license")}
        }
        "area"->{
            var area by remember{mutableStateOf(state.area)}
            val store=LocalStore.current
            Sheet("주변 지역 설정",close){
                Input("시·구 또는 동",area,{area=it})
                Spacer(Modifier.height(8.dp))
                Hint("현재 위치를 자동으로 수집하지 않습니다.")
                Spacer(Modifier.height(12.dp))
                Primary("저장",area.isNotBlank()){store.update{it.copy(area=area.trim())};sheet=""}
            }
        }
    }
}

/** Colours and icons come as words. One that is not known gets a plain stand-in. */
private fun paint(hex:String,other:Long)=if(Regex("#[0-9A-Fa-f]{6}").matches(hex))Color(0xff000000L or hex.drop(1).toLong(16)) else Color(other)
private fun homeIcon(name:String):ImageVector=when(name){"languages"->Lucide.Languages;"plane"->Lucide.PlaneLanding;"map"->Lucide.Map;"car"->Lucide.CarFront;"house"->Lucide.House;"utensils"->Lucide.Utensils;"scan"->Lucide.ScanLine
    "bus"->Lucide.BusFront;"pin"->Lucide.MapPin;"smartphone"->Lucide.Smartphone;"walk"->Lucide.Footprints;"heart"->Lucide.Heart;"video"->Lucide.Video;"globe"->Lucide.Globe2;else->SsaiIcons.named(name)}
private data class HeroAction(val icon:ImageVector,val label:String,val action:()->Unit)

@Composable private fun HomeComposer(value:String,change:(String)->Unit,placeholder:String,camera:()->Unit,send:()->Unit){
    val shape=RoundedCornerShape(34.dp)
    Row(Modifier.fillMaxWidth().heightIn(min=65.dp).shadow(5.dp,shape,ambientColor=Color(0xff465ddb),spotColor=Color(0xff465ddb))
        .background(Color.White,shape).border(1.5.dp,Brush.linearGradient(0f to Color(0xff99ccfa),.7f to Color(0xffb6baf8),1f to Color(0xff7886f9)),shape)
        .padding(horizontal=7.dp,vertical=6.dp),verticalAlignment=Alignment.CenterVertically){
        IconTap(Lucide.Camera,"사진",tint=Color(0xff45526b),action=camera)
        BasicTextField(value,{change(it.take(300))},Modifier.weight(1f).padding(horizontal=4.dp).testTag("home-input"),singleLine=true,
            textStyle=TextStyle(fontFamily=Pretendard,color=Ink,fontSize=17.6.sp,fontWeight=FontWeight(540)),cursorBrush=SolidColor(Blue),
            keyboardOptions=KeyboardOptions(imeAction=ImeAction.Send),keyboardActions=KeyboardActions(onSend={if(value.isNotBlank())send()}),
            decorationBox={inner->Box(contentAlignment=Alignment.CenterStart){if(value.isEmpty())Label(placeholder,17f,540,Color(0xff606b80),lines=1);inner()}})
        Box(Modifier.size(49.dp).clip(CircleShape).background(Brush.linearGradient(0f to Color(0xff378dec),.54f to Color(0xff324bff),1f to Color(0xff6642ed)))
            .clickable(onClick=send),contentAlignment=Alignment.Center){
            if(value.isBlank())Icon(Lucide.AudioLines,"음성으로 액션 시작",Modifier.size(25.dp),tint=Color.White)
            else Icon(Lucide.Send,"액션 보내기",Modifier.size(21.dp),tint=Color.White)
        }
    }
}

@Composable private fun Deck(s:HomeSection,vw:(Float,Float,Float)->Float,open:(HomeDo)->Unit){
    val features=s.deck.filter{it.topic in s.topics.indices}
    if(features.isEmpty())return
    val pager=rememberPagerState{features.size}
    val scope=rememberCoroutineScope()
    fun move(by:Int){scope.launch{pager.animateScrollToPage((pager.currentPage+by+features.size)%features.size)}}
    Box{
        HorizontalPager(pager,pageSpacing=12.dp,modifier=Modifier.testTag("home-deck")){n->
            val f=features[n%features.size]
            val topic=s.topics[f.topic]
            Banner(topic.photo,topic.name,f.title,f.button,vw(61f,225f,268f).dp,vw(7f,25f,32f),"${n+1} / ${features.size}"){open(f.act)}
        }
        Row(Modifier.align(Alignment.BottomEnd).padding(end=16.dp,bottom=23.dp),horizontalArrangement=Arrangement.spacedBy(4.dp)){
            listOf(Triple(SsaiIcons.Back,"이전 추천",-1),Triple(SsaiIcons.Next,"다음 추천",1)).forEach{(icon,label,by)->
                Box(Modifier.size(38.dp,40.dp).clip(CircleShape).background(Color(0x610b0f27)).border(1.dp,Color(0x80ffffff),CircleShape)
                    .clickable{move(by)},contentAlignment=Alignment.Center){Icon(icon,label,Modifier.size(17.dp),tint=Color.White)}
            }
        }
    }
}

@Composable private fun Banner(photo:String,eyebrow:String,title:String,action:String,height:Dp,size:Float,count:String="",open:()->Unit){
    Box(Modifier.fillMaxWidth().height(height).clip(RoundedCornerShape(23.dp)).background(Color(0xff172132)).clickable(onClick=open)){
        Photo(photo,Modifier.matchParentSize())
        Box(Modifier.matchParentSize().background(Brush.horizontalGradient(listOf(Color(0xb008152a),Color(0x1c102338)))))
        Box(Modifier.matchParentSize().background(Brush.verticalGradient(.12f to Color.Transparent,1f to Color(0x75060f21))))
        Label(eyebrow,14f,650,Color.White,Modifier.align(Alignment.TopStart).padding(start=21.dp,top=22.dp))
        if(count.isNotEmpty())Box(Modifier.align(Alignment.TopEnd).padding(end=19.dp,top=20.dp).background(Color(0x7d10172e),RoundedCornerShape(14.dp)).padding(horizontal=10.dp,vertical=3.dp)){
            Label(count,12f,600,Color.White)
        }
        Column(Modifier.align(Alignment.BottomStart).padding(start=21.dp,end=if(count.isEmpty())21.dp else 16.dp,bottom=22.dp),verticalArrangement=Arrangement.spacedBy(14.dp)){
            Label(title,size,755,Color.White,line=1.22f)
            Row(Modifier.heightIn(min=40.dp).background(Color.White,RoundedCornerShape(14.dp)).padding(horizontal=14.dp),verticalAlignment=Alignment.CenterVertically){
                Label(action,14f,710,Color(0xff132340));Spacer(Modifier.width(4.dp));Icon(SsaiIcons.Next,null,Modifier.size(15.dp),tint=Color(0xff132340))
            }
        }
    }
}

@Composable private fun RowScope.Shortcut(label:String,icon:ImageVector,background:Color,tint:Color,action:()->Unit){
    Column(Modifier.weight(1f).clip(RoundedCornerShape(17.dp)).clickable(onClick=action),horizontalAlignment=Alignment.CenterHorizontally,verticalArrangement=Arrangement.spacedBy(8.dp)){
        Box(Modifier.size(46.dp).background(background,RoundedCornerShape(17.dp)),contentAlignment=Alignment.Center){Icon(icon,null,Modifier.size(23.dp),tint=tint)}
        Label(label,13f,650,lines=1)
    }
}

@Composable private fun Heading(name:String,link:String="",note:String="",onLink:()->Unit={}){
    Row(Modifier.fillMaxWidth(),verticalAlignment=Alignment.CenterVertically){
        Label(name,19.5f,750,modifier=Modifier.weight(1f))
        if(note.isNotEmpty())Label(note,13f,600,Color(0xff465b88))
        if(link.isNotEmpty())Row(Modifier.heightIn(min=36.dp).clip(RoundedCornerShape(12.dp)).clickable(onClick=onLink).padding(start=6.dp),verticalAlignment=Alignment.CenterVertically){
            Label(link,13f,600,Color(0xff465b88));Spacer(Modifier.width(3.dp));Icon(SsaiIcons.Next,null,Modifier.size(15.dp),tint=Color(0xff465b88))
        }
    }
}

@Composable private fun RequestRow(text:String,open:()->Unit){
    Row(Modifier.fillMaxWidth().heightIn(min=53.dp).clickable(onClick=open).padding(horizontal=2.dp,vertical=11.dp),verticalAlignment=Alignment.CenterVertically){
        Label(text,16f,580,modifier=Modifier.weight(1f),line=1.45f);Spacer(Modifier.width(12.dp))
        Icon(SsaiIcons.Next,null,Modifier.size(16.dp),tint=Color(0xff657695))
    }
    HorizontalDivider(color=Color(0xffeef0f6))
}

@Composable private fun ListLine(title:String,detail:String,icon:ImageVector,open:()->Unit){
    Row(Modifier.fillMaxWidth().heightIn(min=62.dp).clickable(onClick=open).padding(horizontal=2.dp,vertical=10.dp),verticalAlignment=Alignment.CenterVertically){
        Column(Modifier.weight(1f)){Label(title,16f,580,line=1.45f);Label(detail,13f,400,Color(0xff5f6e89))}
        Icon(icon,null,Modifier.size(16.dp),tint=Color(0xff657695))
    }
    HorizontalDivider(color=Color(0xffeef0f6))
}

@Composable private fun Mini(photo:String,label:String,modifier:Modifier,open:()->Unit){
    Box(modifier.clip(RoundedCornerShape(23.dp)).background(Color(0xff172132)).clickable(onClick=open)){
        Photo(photo,Modifier.matchParentSize())
        Box(Modifier.matchParentSize().background(Brush.verticalGradient(.23f to Color.Transparent,1f to Color(0xda091124))))
        Label(label,18f,700,Color.White,Modifier.align(Alignment.BottomStart).padding(14.dp))
    }
}

@Composable private fun Hero(photo:String,icon:ImageVector,eyebrow:String,title:String,size:Float,height:Dp,focus:Alignment,open:()->Unit,actions:List<HeroAction>){
    Box(Modifier.fillMaxWidth().heightIn(min=height).clip(RoundedCornerShape(25.dp)).background(Color(0xff202020)).clickable(onClick=open)){
        Photo(photo,Modifier.matchParentSize(),focus)
        Box(Modifier.matchParentSize().background(Brush.horizontalGradient(0f to Color(0xa60b132a),.72f to Color.Transparent)))
        Box(Modifier.matchParentSize().background(Brush.verticalGradient(.45f to Color.Transparent,1f to Color(0xc410121b))))
        Column(Modifier.fillMaxWidth().heightIn(min=height).padding(start=19.dp,end=19.dp,top=22.dp,bottom=18.dp),verticalArrangement=Arrangement.spacedBy(18.dp,Alignment.Bottom)){
            Column(verticalArrangement=Arrangement.spacedBy(10.dp)){
                Row(verticalAlignment=Alignment.CenterVertically){Icon(icon,null,Modifier.size(17.dp),tint=Color.White);Spacer(Modifier.width(6.dp));Label(eyebrow,15f,610,Color.White)}
                Label(title,size,735,Color.White,line=1.13f)
            }
            Row(horizontalArrangement=Arrangement.spacedBy(9.dp)){
                actions.forEachIndexed{i,a->
                    val solid=i==0
                    val shape=RoundedCornerShape(16.dp)
                    Row(Modifier.weight(1f).heightIn(min=48.dp).clip(shape).background(if(solid)Color.White else Color(0x95202330))
                        .then(if(solid)Modifier else Modifier.border(1.dp,Color(0x75ffffff),shape)).clickable(onClick=a.action).padding(horizontal=10.dp,vertical=6.dp),
                        horizontalArrangement=Arrangement.Center,verticalAlignment=Alignment.CenterVertically){
                        val color=if(solid)Color(0xff131e32)else Color.White
                        Icon(a.icon,null,Modifier.size(20.dp),tint=color);Spacer(Modifier.width(7.dp));Label(a.label,15f,680,color)
                    }
                }
            }
        }
    }
}

@Composable private fun Tile(photo:String,icon:ImageVector,label:String,modifier:Modifier,open:()->Unit){
    Box(modifier.clip(RoundedCornerShape(22.dp)).background(Color(0xff202020)).clickable(onClick=open)){
        Photo(photo,Modifier.matchParentSize())
        Box(Modifier.matchParentSize().background(Brush.verticalGradient(.28f to Color.Transparent,.54f to Color(0x4d0c1017),1f to Color(0xe60d111d))))
        Box(Modifier.align(Alignment.TopStart).padding(12.dp).size(35.dp).background(Color(0x65151929),CircleShape).border(1.dp,Color(0x54ffffff),CircleShape),contentAlignment=Alignment.Center){
            Icon(icon,null,Modifier.size(19.dp),tint=Color.White)
        }
        Label(label,18.5f,710,Color.White,Modifier.align(Alignment.BottomStart).padding(horizontal=15.dp,vertical=16.dp),line=1.2f)
    }
}

/** The stylised street map behind the nearby search button. */
@Composable private fun MapCard(label:String,open:()->Unit){
    Box(Modifier.fillMaxWidth().height(124.dp).clip(RoundedCornerShape(20.dp)).clickable(onClick=open),contentAlignment=Alignment.Center){
        Canvas(Modifier.matchParentSize()){
            drawRect(Color(0xffe3edfa))
            drawRect(Color(0xffdcefe6),topLeft=Offset(size.width*.55f,0f))
            drawLine(Color(0xffaadcf9),Offset(size.width*.62f,0f),Offset(size.width*.45f,size.height),22.dp.toPx())
            var x=-size.height
            while(x<size.width+size.height){
                drawLine(Color.White,Offset(x,0f),Offset(x+size.height*.47f,size.height),7.dp.toPx())
                drawLine(Color.White,Offset(x+size.height*1.7f,0f),Offset(x,size.height),5.dp.toPx())
                x+=62.dp.toPx()
            }
        }
        Row(Modifier.shadow(8.dp,RoundedCornerShape(27.dp)).background(Color.White,RoundedCornerShape(27.dp)).padding(horizontal=17.dp,vertical=12.dp),verticalAlignment=Alignment.CenterVertically){
            Icon(Lucide.MapPin,null,Modifier.size(23.dp),tint=Color(0xff214ecb));Spacer(Modifier.width(6.dp));Label(label,15f,700,Color(0xff214ecb))
        }
    }
}
