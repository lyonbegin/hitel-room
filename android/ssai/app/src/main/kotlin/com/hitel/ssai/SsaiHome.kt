package com.hitel.ssai

import androidx.compose.ui.draw.drawBehind
import android.speech.tts.TextToSpeech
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

/** The twelve banner stories of the web home: topic, title, button. */
private val features=listOf(
    Triple(0,"오전 세 시간,\n나에게 맞는 일자리","구직 앱 6곳 비교"),
    Triple(3,"같은 헤드폰,\n어디가 제일 쌀까?","배송비까지 비교"),
    Triple(4,"마곡역 근처,\n한 달에 얼마 들까?","관리비까지 비교"),
    Triple(2,"치킨 한 마리,\n배달비까지 얼마지?","배달 앱 비교"),
    Triple(1,"마곡역에서\n김포공항까지","택시 요금 비교"),
    Triple(5,"병원 예약,\n어디로 전화하지?","예약 문의"),
    Triple(6,"주말에 제주로\n떠나 볼까?","항공권 알아보기"),
    Triple(10,"이사 가기 전,\n청소부터 알아볼까?","견적 비교"),
    Triple(8,"우리 동네 영어 학원,\n수강료가 궁금해","수업 알아보기"),
    Triple(11,"목적지 근처,\n주차는 어디에?","주차 요금 비교"),
    Triple(15,"단체석이 있는지\n대신 물어봐 줘","전화 문의"),
    Triple(16,"새 일자리가 뜨면\n다시 확인해 줘","관심 조건 저장"))

private val languages=listOf("한국어","English","Tiếng Việt")

@Composable fun HomeScreen(state:AppState,catalog:Catalog,nav:Navigation,openChat:(String)->Unit,startAction:(Chat)->Unit){
    var q by rememberSaveable{mutableStateOf("")}
    var category by rememberSaveable{mutableIntStateOf(-1)}
    var sheet by rememberSaveable{mutableStateOf("")}
    var lang by rememberSaveable(state.language){mutableIntStateOf(languages.indexOf(state.language).coerceAtLeast(0))}
    fun t(ko:String,en:String,vi:String)=when(lang){1->en;2->vi;else->ko}
    val context=LocalContext.current
    var tts by remember{mutableStateOf<TextToSpeech?>(null)}
    DisposableEffect(context){val engine=TextToSpeech(context){};tts=engine;onDispose{engine.stop();engine.shutdown()}}
    val list=rememberLazyListState()
    val scope=rememberCoroutineScope()
    // Jumps leave room for the composer that stays at the top.
    val underComposer=-with(androidx.compose.ui.platform.LocalDensity.current){83.dp.roundToPx()}
    val width=LocalConfiguration.current.screenWidthDp.coerceAtMost(480)
    val pad=(width*.047f).coerceIn(16f,21f).dp
    val vw={percent:Float,min:Float,max:Float->(width*percent/100f).coerceIn(min,max)}

    fun photo(prompt:String){startAction(Chat(title=prompt,draft=prompt,photoPanel=true))}
    fun sample(i:Int,j:Int){val prompt=catalog.topics[i].prompts[j];if(i==13)photo(prompt)else openChat(prompt)}
    fun composerSend(){
        if(q.isBlank())startAction(Chat(title="음성 질문",voiceStart=true))else openChat(q)
        q=""
    }
    fun readAloud(){
        val engine=tts?:return
        if(engine.isSpeaking){engine.stop();return}
        val words=when{
            lang==0&&category<0->"무엇을 해 드릴까요? "+catalog.topics.joinToString(", "){it.name}
            lang==0->catalog.topics[category].prompts.joinToString(". ")
            else->t("","How can I help?","Tôi có thể giúp gì?")
        }
        engine.language=java.util.Locale.forLanguageTag(listOf("ko-KR","en-US","vi-VN")[lang])
        engine.speak(words,TextToSpeech.QUEUE_FLUSH,null,"home")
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
                }
            }
            stickyHeader(key="composer"){
                Box(Modifier.fillMaxWidth().background(Color.White).padding(start=pad,end=pad,top=6.dp,bottom=12.dp)){
                    HomeComposer(q,{q=it},t("무엇을 해 드릴까요?","How can I help?","Tôi có thể giúp gì?"),
                        camera={photo(q.ifBlank{t("사진을 첨부했어요.","Photo attached.","Đã đính kèm ảnh.")});q=""},send={composerSend()})
                }
            }
            fun section(key:String,top:Dp=14.dp,content:@Composable ColumnScope.()->Unit){
                item(key=key){Column(Modifier.fillMaxWidth().padding(start=pad,end=pad,top=top),content=content)}
            }
            if(lang==0){
                // The first item after the composer; the directory buttons scroll back to it.
                section("tabs",2.dp){
                    LazyRow(horizontalArrangement=Arrangement.spacedBy(7.dp)){
                        item{Pill("추천",category==-1){category=-1}}
                        itemsIndexed(catalog.topics){i,topic->Pill(topic.name,category==i){category=i}}
                    }
                }
                section("topic"){
                    if(category<0)Deck(catalog,vw){i->sample(i,0)}
                    else{
                        val topic=catalog.topics[category]
                        Banner(topic.photo,topic.name,topic.prompts.first(),"액션으로 시작",190.dp,24f){sample(category,0)}
                        Spacer(Modifier.height(8.dp))
                        topic.prompts.forEachIndexed{j,p->if(j>0)RequestRow(p){sample(category,j)}}
                    }
                }
                if(category<0)section("shortcuts",17.dp){
                    Row(Modifier.fillMaxWidth()){
                        Shortcut("대신 전화",SsaiIcons.Phone,Color(0xffeaf2ff),Color(0xff265eed)){openChat("나 대신 전화해서 물어봐 줘.")}
                        Shortcut("AI 상담",SsaiIcons.Star,Color(0xfff1edff),Color(0xff7151eb)){nav.go("directory","ai")}
                        Shortcut("택시",SsaiIcons.Train,Color(0xfffff4d9),Color(0xffac6400)){sample(1,0)}
                        Shortcut("배달",SsaiIcons.Food,Color(0xffffede7),Color(0xffcd5221)){sample(2,0)}
                        Shortcut("전체",SsaiIcons.Grid,Color(0xfff2f4f7),Color(0xff394560)){
                            scope.launch{val at=list.layoutInfo.totalItemsCount-2;if(at>=0)list.animateScrollToItem(at,underComposer)}
                        }
                    }
                }
                if(chats.isNotEmpty())section("recent",28.dp){
                    Heading("이어서 대화하기","전체 보기"){nav.tab("chatList")}
                    Spacer(Modifier.height(12.dp))
                    LazyRow(horizontalArrangement=Arrangement.spacedBy(12.dp)){
                        itemsIndexed(chats.take(5)){_,c->
                            val status=when{c.stopped->"중단";c.choiceStatus.isNotEmpty()->c.choiceStatus;c.task?.comparison==true->"비교 중";else->"대화 중"}
                            Column(Modifier.width((width*.6f).dp).heightIn(min=124.dp).clip(RoundedCornerShape(19.dp)).background(Color(0xfff2f5fc))
                                .clickable{nav.go("chat",c.id)}.padding(17.dp),verticalArrangement=Arrangement.spacedBy(9.dp)){
                                Label(status,13f,650,Color(0xff204fce))
                                Label(c.title,16f,700,lines=2)
                                Label(timeText(c.updated),12f,400,Color(0xff586580))
                            }
                        }
                    }
                }
                section("daily",30.dp){
                    val hour=koreaNow().hour
                    val night=hour<6||hour>=18
                    Heading(if(night)"이 시간에 필요할 때" else "오늘, 이런 일은 어때요?")
                    Spacer(Modifier.height(12.dp))
                    val items=if(night)listOf(Daily(1,0,"집에 가는 택시"),Daily(2,1,"오늘의 야식"),Daily(5,1,"문 연 약국"),Daily(10,3,"모임 예약","cafe"))
                        else listOf(Daily(0,0,"동네 일자리"),Daily(5,0,"병원 예약"),Daily(3,0,"최저가 비교"),Daily(1,0,"택시 부르기"))
                    Column(verticalArrangement=Arrangement.spacedBy(11.dp)){
                        items.chunked(2).forEach{pair->Row(horizontalArrangement=Arrangement.spacedBy(11.dp)){
                            pair.forEach{d->Mini(d.photo.ifEmpty{catalog.topics[d.topic].photo},d.label,Modifier.weight(1f).height(164.dp)){sample(d.topic,d.prompt)}}
                        }}
                    }
                }
                section("compare",30.dp){
                    Heading("여러 앱을 한 번에",note="비교 예시")
                    Spacer(Modifier.height(12.dp))
                    val rows=listOf(Triple(3,"무선 헤드폰 최저가","shop"),Triple(4,"마곡역 원룸 월세","rent"),Triple(0,"오전 세 시간 일자리","work"),Triple(2,"배달비 포함 주문 금액","meal"))
                    LazyRow(horizontalArrangement=Arrangement.spacedBy(12.dp)){
                        itemsIndexed(rows){n,(topic,label,key)->
                            val sources=remember(key){SsaiDiscovery.new(key,"","").sources}
                            val colors=if(n%2==0)listOf(Color(0xffe9efff),Color(0xffeef8ff))else listOf(Color(0xffefecff),Color(0xfff8f4ff))
                            Column(Modifier.width((width*.77f).dp).clip(RoundedCornerShape(19.dp)).background(Brush.linearGradient(colors))
                                .clickable{sample(topic,0)}.padding(17.dp),verticalArrangement=Arrangement.spacedBy(16.dp)){
                                Label(label,18f,700)
                                Row(horizontalArrangement=Arrangement.spacedBy(5.dp),verticalAlignment=Alignment.CenterVertically){
                                    sources.take(3).forEach{Box(Modifier.background(Color.White,RoundedCornerShape(10.dp)).padding(horizontal=8.dp,vertical=9.dp)){Label(it,13f,700,lines=1)}}
                                    if(sources.size>3)Label("+"+(sources.size-3),13f,500)
                                }
                                Row(verticalAlignment=Alignment.CenterVertically){Label("비교해 줘",13f,650,Color(0xff204fce));Icon(SsaiIcons.Next,null,Modifier.size(15.dp),tint=Color(0xff204fce))}
                            }
                        }
                    }
                }
                section("call-heading",30.dp){Heading("대신 전화로 물어볼게요")}
            }else{
                chats.firstOrNull()?.let{last->section("resume",4.dp){
                    Row(Modifier.fillMaxWidth().heightIn(min=55.dp).clip(RoundedCornerShape(18.dp)).background(Color(0xfff0f4ff))
                        .clickable{nav.go("chat",last.id)}.padding(horizontal=15.dp,vertical=13.dp),verticalAlignment=Alignment.CenterVertically){
                        Icon(Lucide.History,null,Modifier.size(19.dp),tint=Color(0xff223f94));Spacer(Modifier.width(11.dp))
                        Label(t("이어서","Resume","Tiếp tục"),15f,610,Color(0xff223f94));Spacer(Modifier.width(11.dp))
                        Label(last.title,15f,510,Color(0xff4b5870),Modifier.weight(1f),lines=1)
                    }
                }}
            }
            section("language",12.dp){
                Hero("phone",Lucide.Languages,t("전화 통역","Phone calls","Gọi điện"),t("말이 잘\n안 통할 때","Across\nlanguages","Bất đồng\nngôn ngữ"),
                    if(lang==0)28.5f else 24f,219.dp,Alignment.Center,
                    {openChat(t("내가 직접 통화할게. 서로 말하는 내용을 통역해 줘.","I’ll do the talking. Interpret both sides of the call.","Tôi sẽ nói trực tiếp. Hãy phiên dịch hai chiều giúp tôi."))},
                    HeroAction(Lucide.Languages,t("통역해 줘","Interpret","Phiên dịch")){openChat(t("내가 직접 통화할게. 서로 말하는 내용을 통역해 줘.","I’ll do the talking. Interpret both sides of the call.","Tôi sẽ nói trực tiếp. Hãy phiên dịch hai chiều giúp tôi."))},
                    HeroAction(Lucide.Phone,t("대신 걸어줘","Call for me","Gọi giúp tôi")){openChat(t("나 대신 전화해서 물어봐 줘.","Make a call and ask for me.","Gọi điện hỏi giúp tôi."))})
            }
            if(lang==0){
                section("call-rows",8.dp){catalog.topics[15].prompts.take(5).forEachIndexed{j,p->RequestRow(p){sample(15,j)}}}
                section("people",30.dp){
                    Heading("AI 상담사 만나기","전체 보기"){nav.go("directory","ai")}
                    Spacer(Modifier.height(12.dp))
                    val people=SsaiDialogue.advisors(state)
                    LazyRow(horizontalArrangement=Arrangement.spacedBy(12.dp)){
                        itemsIndexed(people){i,(_,p)->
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
                section("near",30.dp){
                    val area=state.area
                    Heading("주변 업체와 기관",area){sheet="area"}
                    Spacer(Modifier.height(12.dp))
                    fun near(what:String)=openChat("$area $what 위치와 연락처를 지도에서 찾아줘")
                    MapCard("$area 지도에서 찾기"){near("주변")}
                    Spacer(Modifier.height(13.dp))
                    LazyRow(horizontalArrangement=Arrangement.spacedBy(7.dp)){itemsIndexed(listOf("병원","약국","맛집","관공서","수리점")){_,x->Pill(x){near(x)}}}
                    Spacer(Modifier.height(6.dp))
                    if(area=="강서구")publicContacts.forEach{c->
                        ListLine(c.name,c.number,SsaiIcons.Phone){openChat(c.name+"에 문의하고 싶어")}
                    }
                }
                section("snap",30.dp){
                    Heading("사진 한 장으로 물어보세요")
                    Spacer(Modifier.height(12.dp))
                    val cards=listOf("메뉴판 번역" to "market","같은 상품 찾기" to "product","수리점 찾기" to "repair","고지서 읽기" to "papers","표지판 읽기" to "seoul","영수증 정리" to "cafe")
                    LazyRow(horizontalArrangement=Arrangement.spacedBy(12.dp)){
                        itemsIndexed(cards){j,(label,image)->Mini(image,label,Modifier.width((width*.4f).dp).height(171.dp)){sample(13,j)}}
                    }
                }
                section("travel-heading",30.dp){Heading("여행과 한국 생활")}
            }
            section("air",12.dp){
                val route=t("인천공항에서 숙소까지 가는 길 알려줘.","Show me how to get from Incheon Airport to my hotel.","Chỉ đường từ sân bay Incheon về chỗ ở cho tôi.")
                Hero("man",Lucide.PlaneLanding,t("인천공항","Incheon Airport","Sân bay Incheon"),t("숙소까지\n어떻게 가지?","How to get\nto my hotel?","Đường về\nkhách sạn"),
                    if(lang==0)vw(7.4f,26f,32f) else 24f,vw(66f,245f,279f).dp,Alignment.CenterEnd,{openChat(route)},
                    HeroAction(Lucide.Map,t("길 찾아줘","Directions","Chỉ đường")){openChat(route)},
                    HeroAction(Lucide.CarFront,t("택시 불러줘","Get a taxi","Gọi taxi")){openChat(t("인천공항에서 숙소까지 택시 불러줘.","Get me a taxi from Incheon Airport to my hotel.","Gọi taxi từ sân bay Incheon về chỗ ở cho tôi."))})
            }
            section("tiles"){
                val height=vw(52f,189f,224f).dp
                Row(horizontalArrangement=Arrangement.spacedBy(13.dp)){
                    Tile("home",Lucide.House,t("집에 가는 길","Take me\nhome","Đường về nhà"),Modifier.weight(1f).height(height)){openChat(t("집에 가고 싶어.","I want to go home.","Tôi muốn về nhà."))}
                    Tile("night",Lucide.Utensils,t("숙소에서 야식","Late-night\ndelivery","Ăn khuya ở\nkhách sạn"),Modifier.weight(1f).height(height)){openChat(t("숙소에서 먹을 야식 배달 알아봐 줘.","Help me find a late-night meal for delivery to my hotel.","Tìm món ăn khuya giao đến chỗ tôi ở."))}
                }
                Spacer(Modifier.height(13.dp))
                Row(horizontalArrangement=Arrangement.spacedBy(13.dp)){
                    Tile("market",Lucide.ScanLine,t("낯선 메뉴판","Read the\nmenu","Đọc giúp tôi\nthực đơn"),Modifier.weight(1f).height(height)){photo(t("이 메뉴판을 내 언어로 읽어줘.","Read this menu in my language.","Đọc thực đơn này bằng ngôn ngữ của tôi."))}
                    Tile("bus",Lucide.BusFront,t("막차가 끊겼나?","Last bus\nhome?","Còn chuyến\ncuối không?"),Modifier.weight(1f).height(height)){openChat(t("집 가는 막차가 남았는지 알아봐 줘.","Check if I can still catch the last bus home.","Kiểm tra xem tôi còn kịp chuyến xe cuối về nhà không."))}
                }
            }
            section("korea"){
                val apps=t("한국 생활에 필요한 앱을 준비해 줘.","Help me set up the apps I need in Korea.","Giúp tôi chuẩn bị ứng dụng cần thiết ở Hàn Quốc.")
                Hero("seoul",Lucide.MapPin,t("한국 생활","Life in Korea","Sống ở Hàn Quốc"),t("한국이\n처음이라면","New to\nKorea?","Mới đến\nHàn Quốc?"),
                    if(lang==0)vw(8.25f,30f,35f) else 27f,vw(66f,245f,279f).dp,Alignment.Center,{openChat(apps)},
                    HeroAction(Lucide.Smartphone,t("앱 준비해 줘","Set up apps","Ứng dụng")){openChat(apps)},
                    HeroAction(Lucide.Footprints,t("동네 둘러보기","Explore","Đi dạo")){openChat(t("오늘 저녁에 산책할 곳 찾아줘.","Find a place for an evening walk.","Tìm chỗ đi dạo tối nay."))})
            }
            if(lang==0){
                section("watch",30.dp){
                    val watched=state.chats.filter{it.watched&&!it.stopped}
                    Heading("계속 확인할 조건","조건 추가"){category=16;scope.launch{list.animateScrollToItem(2,underComposer)}}
                    watched.take(4).forEach{c->ListLine(c.title,c.task?.conditions?.ifBlank{null}?:"저장한 조건",SsaiIcons.Next){nav.go("chat",c.id)}}
                    if(watched.isEmpty())listOf(0,3,4).forEach{j->RequestRow(catalog.topics[16].prompts[j]){sample(16,j)}}
                    Spacer(Modifier.height(10.dp))
                    Label("홈에 저장한 조건은 대화에서 다시 확인해요. 실시간 알림은 연결되지 않았어요.",13f,400,Color(0xff5f6e89))
                    Spacer(Modifier.height(28.dp))
                    Heading("나를 대신하는 AI")
                    Spacer(Modifier.height(12.dp))
                    Row(horizontalArrangement=Arrangement.spacedBy(11.dp)){
                        SoftButton("받기",Modifier.weight(1f),SsaiIcons.Receive){nav.tab("receive")}
                        SoftButton("AI 크루",Modifier.weight(1f),SsaiIcons.Agent){nav.tab("crews")}
                    }
                }
                section("directory",30.dp){
                    Heading("전체 분야",note="17개 분야 · 102가지 요청")
                    Spacer(Modifier.height(12.dp))
                    Column(Modifier.testTag("home-directory"),verticalArrangement=Arrangement.spacedBy(7.dp)){
                        catalog.topics.withIndex().chunked(3).forEach{row->Row(horizontalArrangement=Arrangement.spacedBy(7.dp)){
                            row.forEach{(i,topic)->SoftButton(topic.name,Modifier.weight(1f),SsaiIcons.named(topic.icon),14f,min=53.dp){category=i;scope.launch{list.animateScrollToItem(2,underComposer)}}}
                            repeat(3-row.size){Spacer(Modifier.weight(1f))}
                        }}
                    }
                }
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
            Hint(t("앱 설치, 계정, 결제, 통화는 연결되지 않았어요.","App installation, accounts, payments and calling are disconnected.","Chưa kết nối cài đặt ứng dụng, tài khoản, thanh toán hoặc gọi điện."))
            Spacer(Modifier.height(14.dp))
            SoftButton(t("전체 업무","All tasks","Tất cả"),Modifier.fillMaxWidth()){sheet="";nav.go("topics")}
            Spacer(Modifier.height(8.dp))
            SoftButton(t("설정 열기","Settings","Cài đặt"),Modifier.fillMaxWidth()){sheet="";nav.go("settings")}
        }
        "about"->Sheet(t("SSAI 홈 시안","SSAI home preview","Bản xem thử SSAI"),close){
            Hint(t("장면을 선택하면 해당 요청으로 대화가 시작돼요. 전화·예약·결제 같은 외부 서비스는 연결되지 않은 체험판입니다.","Tap a scene to start a chat. Calling, booking and payments are not connected in this preview.","Chọn một tình huống để bắt đầu trò chuyện. Bản xem thử chưa kết nối gọi điện, đặt chỗ hay thanh toán."))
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

private data class Daily(val topic:Int,val prompt:Int,val label:String,val photo:String="")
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

@Composable private fun Deck(catalog:Catalog,vw:(Float,Float,Float)->Float,open:(Int)->Unit){
    val pager=rememberPagerState{features.size}
    val scope=rememberCoroutineScope()
    fun move(by:Int){scope.launch{pager.animateScrollToPage((pager.currentPage+by+features.size)%features.size)}}
    Box{
        HorizontalPager(pager,pageSpacing=12.dp,modifier=Modifier.testTag("home-deck")){n->
            val (i,title,action)=features[n]
            val topic=catalog.topics[i]
            Banner(topic.photo,topic.name,title,action,vw(61f,225f,268f).dp,vw(7f,25f,32f),"${n+1} / ${features.size}"){open(i)}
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

@Composable private fun Hero(photo:String,icon:ImageVector,eyebrow:String,title:String,size:Float,height:Dp,focus:Alignment,open:()->Unit,first:HeroAction,second:HeroAction){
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
                listOf(first,second).forEachIndexed{i,a->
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
