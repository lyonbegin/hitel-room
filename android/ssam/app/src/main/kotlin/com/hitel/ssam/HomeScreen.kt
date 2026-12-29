package com.hitel.ssam

// 웹 쌤 홈(study-home.js, study.css, e251573)을 옮긴 화면
import android.graphics.BitmapFactory
import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.*
import androidx.compose.foundation.pager.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.*
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.*
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.graphics.vector.PathParser
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.*
import kotlinx.coroutines.launch

private val navy=Color(0xFF172036)
private val muted=Color(0xFF626C80)
private val rule=Color(0xFFE9ECF2)
private val pale=Color(0xFFF4F6F9)
private val royal=Color(0xFF325DE9)

private val icons=mapOf(
    "home" to "M2 11 12 2l10 9M5 10v11h14V10",
    "bag" to "M3 7h18v14H3zM8 7V3h8v4",
    "menu" to "M2 5h20M2 12h20M2 19h20",
    "bell" to "M18 9a6 6 0 0 0-12 0c0 7-3 7-3 9h18c0-2-3-2-3-9M9 21h6",
    "search" to "M19 10a8 8 0 1 1-16 0 8 8 0 0 1 16 0M17 16l5 6",
    "camera" to "M2 7h5l2-3h6l2 3h5v13H2zM16 13a4 4 0 1 1-8 0 4 4 0 0 1 8 0",
    "group" to "M2 6a4 4 0 1 0 8 0 4 4 0 0 0-8 0M14 6a4 4 0 1 0 8 0 4 4 0 0 0-8 0M2 18a4 4 0 1 0 8 0 4 4 0 0 0-8 0M14 18a4 4 0 1 0 8 0 4 4 0 0 0-8 0",
    "coin" to "M2 12a10 10 0 1 0 20 0 10 10 0 0 0-20 0M6 8l3 9 3-8 3 8 3-9M6 12h12",
    "exam" to "M8 4H5a1 1 0 0 0-1 1v15a1 1 0 0 0 1 1h14V5q0-1-1-1h-2M9 2h6v4H9zM8 12l2 2 5-5M8 17h7",
    "grad" to "m2 8 10-5 10 5-10 5ZM6 10v6q6 5 12 0v-6m4-2v8",
    "book" to "M12 6Q8 3 2 5v14q6-2 10 1 4-3 10-1V5q-6-2-10 1v14",
    "clock" to "M21 12a9 9 0 1 1-18 0 9 9 0 1 1 18 0ZM12 6v6l4 3",
    "grid" to "M3 3h7v7H3zM14 3h7v7h-7zM3 14h7v7H3zM14 14h7v7h-7z",
    "spark" to "m11 3 2.5 6.5L20 12l-6.5 2.5L11 21l-2.5-6.5L2 12l6.5-2.5ZM19 2v5m-2.5-2.5h5",
    "down" to "m6 9 6 6 6-6","prev" to "m15 5-7 7 7 7","next" to "m9 5 7 7-7 7")

@Composable private fun Line(name:String,tint:Color,size:Dp=24.dp){
    val path=remember(name){PathParser().parsePathString(icons.getValue(name)).toPath()}
    Canvas(Modifier.size(size)){val k=this.size.width/24f;scale(k,k,Offset.Zero){drawPath(path,tint,style=Stroke(1.9f,cap=StrokeCap.Round,join=StrokeJoin.Round))}}
}
@Composable private fun T(text:String,size:Int,color:Color=navy,weight:FontWeight=FontWeight.Normal,modifier:Modifier=Modifier,line:Float=1.38f){
    Text(text,modifier,color=color,style=TextStyle(fontSize=size.sp,fontWeight=weight,lineHeight=(size*line).sp,letterSpacing=(-0.3).sp))
}

// 웹의 word-break:keep-all처럼 낱말 중간에서 줄이 바뀌지 않게 한다
private fun whole(text:String)=text.split(" ").joinToString(" "){it.toList().joinToString("\u2060")}

private data class Ask(val sub:String,val goal:String,val title:String,val request:String,val img:Int,val caption:String,val minutes:Int,val grade:String,val topic:String="",val units:List<String> = emptyList())

@Composable private fun Photo(id:Int,modifier:Modifier){
    val context=LocalContext.current
    val image=remember(id){runCatching{context.assets.open("study-photos/$id.webp").use{BitmapFactory.decodeStream(it).asImageBitmap()}}.getOrNull()}
    if(image!=null)Image(image,null,modifier,contentScale=ContentScale.Crop) else Box(modifier.background(Color(0xFF243242)))
}

/** 새 마을 만들기: 교재를 고르면 그 교재의 마을이 생긴다. 아래에는 쌤 홈의 추천 수업이 그대로 있다 */
@Composable fun NewVillage(vm:TutorModel)=Column(Modifier.fillMaxSize()){
    TopBar("새 마을 만들기",{vm.back()})
    Box(Modifier.weight(1f)){Home(vm,false){VillageHead(vm)}}
}
/** 마을이 아직 없을 때의 홈 */
@Composable fun FirstHome(vm:TutorModel)=Home(vm){Column{Para("첫 마을을 만들어요",24,33,700,modifier=Modifier.padding(top=6.dp));Muted13("교재를 고르면 그 교재 이름으로 마을이 생겨요.");VillageHead(vm)}}
/** 과목에 맞는 문제집 목록으로 */
fun TutorModel.shopFor(subject:String){
    val d=runCatching{explore.store.data}.getOrNull();val s=d?.subjects?.find{it.name==subject}
    if(s!=null&&d.list(Pick(subject=s.code)).isNotEmpty())list(Pick(subject=s.code)) else page("books")
}
@Composable private fun Gate(title:String,line:String,icon:String,back:Color,tint:Color,modifier:Modifier,go:()->Unit)=Column(modifier.clip(RoundedCornerShape(20.dp)).background(back).clickable(onClick=go).padding(18.dp)){
    Line(icon,tint,34.dp);Spacer(Modifier.height(16.dp));Para(title,20,28,700);Para(line,14,20,400,webMuted)
}
@Composable private fun VillageHead(vm:TutorModel){
    val pick=rememberBookPicker(vm){vm.pickedBook(it)}
    val key=Belong.now.key
    val near by produceState<List<Near>?>(null,key,Cloud.signedIn){value=TownCloud.near(key)}
    Column(Modifier.padding(top=10.dp,bottom=8.dp),verticalArrangement=Arrangement.spacedBy(10.dp)){
        Row(Modifier.height(IntrinsicSize.Min),horizontalArrangement=Arrangement.spacedBy(10.dp)){
            Gate("문제집","쌤 책방에서 골라요","book",Color(0xFFE3F1EA),Color(0xFF00836C),Modifier.weight(1f).fillMaxHeight().testTag("from-books")){vm.page("books")}
            Gate("학교 족보","우리 학교 시험지로","exam",Color(0xFFECEBFB),Color(0xFF5A4FD0),Modifier.weight(1f).fillMaxHeight().testTag("from-school")){vm.page("school")}
        }
        val mine=vm.reader.books.take(6)
        if(mine.isNotEmpty()){
            Para("내 서재",17,25,700,modifier=Modifier.padding(top=6.dp))
            mine.forEach{b->Row(Modifier.fillMaxWidth().clickable{vm.pickedBook(b)}.testTag("shelf-pick").padding(vertical=8.dp),verticalAlignment=Alignment.CenterVertically){Line(if(b.from=="exam")"exam" else "book",navy,24.dp);Spacer(Modifier.width(12.dp));Para(b.title,16,23,600,modifier=Modifier.weight(1f));Para(if(vm.book.classes.any{it.bookId==b.id})"마을 있음 ›" else "마을 만들기 ›",13,18,600,webAccent)}}
        }
        Row(horizontalArrangement=Arrangement.spacedBy(8.dp)){
            BoxBtn("내 PDF 넣기",Modifier.weight(1f).testTag("from-pdf"),size=15,height=46.dp){pick()}
            BoxBtn("초대 코드로",Modifier.weight(1f).testTag("from-code"),size=15,height=46.dp){if(Cloud.signedIn)vm.codeSheet=true else vm.loginSheet=true}
        }
        if(!near.isNullOrEmpty()){
            Para("우리 반에 있는 마을",17,25,700,modifier=Modifier.padding(top=6.dp))
            near!!.forEach{n->Row(Modifier.fillMaxWidth().clickable(enabled=!n.full){vm.codeSheet=true}.padding(vertical=9.dp),verticalAlignment=Alignment.CenterVertically){Para(n.name,16,23,600,modifier=Modifier.weight(1f));Para(if(n.full)"${n.n}명 · 가득 참" else "${n.n}명 · 코드로 들어가기 ›",13,18,600,if(n.full)webMuted else webAccent)}}
        }
        if(vm.notice.isNotEmpty())Muted13(vm.notice)
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable fun Home(vm:TutorModel,bar:Boolean=true,head:(@Composable ()->Unit)?=null){
    var wish by remember{mutableStateOf<Ask?>(null)}
    val data=vm.data
    val book=vm.book
    var active by rememberSaveable{mutableStateOf("추천")}
    var goal by rememberSaveable{mutableStateOf("")}
    var search by rememberSaveable{mutableStateOf("")}
    var sheet by remember{mutableStateOf(false)}
    val list=rememberLazyListState()
    val scope=rememberCoroutineScope()
    val subjects=listOf("추천")+data.subjects
    val label=if(active=="추천")"" else active
    fun top(){scope.launch{list.scrollToItem(0)}}
    fun tab(s:String){active=s;goal="";sheet=false;top()}
    fun pick(g:String){goal=if(goal==g)"" else g;top()}

    fun ask(s:String,g:String,need:String,img:Int,grade:String="",topic:String="",minutes:Int=20,units:List<String> = emptyList()):Ask{
        val level=book.grade.ifEmpty{grade}
        val title=need.replace("\n"," ")
        val target=listOf(level,s,g).filter{it.isNotEmpty()&&it!="전체 강좌"}.joinToString(" · ")
        val request=(if(target.isNotEmpty())"$target 공부를 도와줘. " else "")+title+(if(title.last() in ".?!요")" " else ". ")+
            (if(topic.isNotEmpty())"$topic 중심으로 " else "")+"내 수준과 일정에 맞는 수업을 추천해 줘."
        val time=Regex("(\\d+)분").find(title)?.groupValues?.get(1)?.toInt()?:minutes
        return Ask(s,g,title,request,img,target.ifEmpty{"1:1 쌤"},time,level,topic,units)
    }
    fun course(i:Int):Ask{
        val c=data.courses.first{it.id==i}
        val g=mapOf(0 to "선행",1 to "내신",3 to "내신",4 to "복습",6 to "문제집",8 to "선행",9 to "수능",13 to "선행",15 to "심화",18 to "내신",21 to "수능",23 to "선행")[i]?:"개념"
        return ask(c.sub,g,c.need,i,c.grade,c.title,c.min,c.units.map{it.first()})
    }
    fun photoFor(s:String,n:Int)=(data.subjectArt[s]?:listOf(6)).let{it[n%it.size]}
    // 수업을 누르면 교재부터 고른다. 교재 이름이 마을 이름이 된다
    fun start(a:Ask){if(head!=null)wish=a else vm.start(Plan(a.sub,a.grade,a.goal.ifEmpty{"전체 강좌"},a.title,a.minutes,units=a.units),a.request)}
    fun find(){
        vm.search(search.trim());search=""
    }

    @Composable fun heading(name:String,more:String="",go:()->Unit={})=Row(Modifier.fillMaxWidth().padding(top=18.dp),verticalAlignment=Alignment.CenterVertically){
        T(name,21,weight=FontWeight.ExtraBold,modifier=Modifier.weight(1f))
        if(more.isNotEmpty())T(more,13,muted,modifier=Modifier.clickable(onClick=go).padding(8.dp))
    }
    @Composable fun chip(text:String,on:Boolean=false,go:()->Unit)=Box(Modifier.clip(CircleShape).background(if(on)navy else pale).clickable(onClick=go).padding(horizontal=15.dp,vertical=9.dp)){
        T(text,14,if(on)Color.White else Color(0xFF464F60),FontWeight.SemiBold)
    }
    @Composable fun tile(a:Ask,modifier:Modifier,tag:String="")=Box(modifier.aspectRatio(1.28f).clip(RoundedCornerShape(15.dp)).testTag(tag).clickable{start(a)}){
        Photo(a.img,Modifier.fillMaxSize())
        Box(Modifier.fillMaxSize().background(Brush.verticalGradient(listOf(Color.Transparent,Color(0x6B0C1124),Color(0xE8060E22)))))
        Column(Modifier.align(Alignment.BottomStart).padding(12.dp)){T(a.caption,12,Color(0xFFF6F8FF),FontWeight.Medium);T(whole(a.title),16,Color.White,FontWeight.Bold)}
    }
    @Composable fun grid(items:List<Ask>,from:Int=-1)=Column(verticalArrangement=Arrangement.spacedBy(10.dp)){
        items.chunked(2).forEachIndexed{r,pair->Row(horizontalArrangement=Arrangement.spacedBy(10.dp)){
            pair.forEachIndexed{i,a->tile(a,Modifier.weight(1f),if(from<0)"" else "example${from+r*2+i}")}
            if(pair.size==1)Spacer(Modifier.weight(1f))
        }}
    }
    @Composable fun row(a:Ask)=Column(Modifier.clickable{start(a)}){
        Row(Modifier.fillMaxWidth().padding(vertical=12.dp),verticalAlignment=Alignment.CenterVertically){
            Photo(a.img,Modifier.size(84.dp,68.dp).clip(RoundedCornerShape(11.dp)))
            Spacer(Modifier.width(13.dp))
            Column(Modifier.weight(1f)){T(a.caption,13,muted);T(whole(a.title),16,weight=FontWeight.Bold);T(a.topic.ifEmpty{"1:1 쌤과 수업 정하기"},13,muted)}
        }
        HorizontalDivider(color=rule)
    }
    @Composable fun banner(img:Int,small:String,big:String,go:()->Unit)=Box(Modifier.fillMaxWidth().aspectRatio(2.25f).clip(RoundedCornerShape(15.dp)).clickable(onClick=go)){
        Photo(img,Modifier.fillMaxSize())
        Box(Modifier.fillMaxSize().background(Brush.verticalGradient(listOf(Color.Transparent,Color(0xD9060E22)))))
        Column(Modifier.align(Alignment.BottomStart).padding(18.dp)){T(small,13,Color(0xFFF6F8FF),FontWeight.Medium);T(big,22,Color.White,FontWeight.Bold)}
    }
    @Composable fun hero(slides:List<Ask>,tag:String){
        val pager=rememberPagerState{slides.size}
        Box{
            HorizontalPager(pager){n->
                val a=slides[n]
                Box(Modifier.fillMaxWidth().aspectRatio(1.78f).clip(RoundedCornerShape(18.dp)).testTag(tag).clickable{start(a)}){
                    Photo(a.img,Modifier.fillMaxSize())
                    Box(Modifier.fillMaxSize().background(Brush.horizontalGradient(listOf(Color(0xC9051024),Color(0x6E061020),Color(0x08000000)))))
                    Column(Modifier.fillMaxSize().padding(horizontal=20.dp),verticalArrangement=Arrangement.Center){
                        T(a.caption,13,Color(0xFFDCEAFF),FontWeight.SemiBold)
                        Spacer(Modifier.height(7.dp))
                        T(whole(a.title),if(a.title.length>22)22 else 26,Color.White,FontWeight.ExtraBold,Modifier.fillMaxWidth(.72f),1.26f)
                        Spacer(Modifier.height(10.dp))
                        Box(Modifier.background(Color.White,CircleShape).padding(horizontal=15.dp,vertical=8.dp)){T("1:1 쌤과 시작하기",14,Color(0xFF15233B),FontWeight.Bold)}
                    }
                }
            }
            if(slides.size>1){
                Box(Modifier.align(Alignment.TopEnd).padding(14.dp).background(Color(0x800B142D),CircleShape).padding(horizontal=10.dp,vertical=3.dp)){T("${pager.currentPage+1} / ${slides.size}",12,Color.White,FontWeight.SemiBold)}
                Row(Modifier.align(Alignment.BottomEnd).padding(13.dp),horizontalArrangement=Arrangement.spacedBy(6.dp)){
                    listOf("prev" to -1,"next" to 1).forEach{(icon,step)->
                        Box(Modifier.size(32.dp).background(Color(0x80111827),CircleShape).clip(CircleShape).semantics{contentDescription=if(step<0)"이전 추천" else "다음 추천"}
                            .clickable{scope.launch{pager.animateScrollToPage((pager.currentPage+step+slides.size)%slides.size)}},contentAlignment=Alignment.Center){Line(icon,Color.White,18.dp)}
                    }
                }
            }
        }
    }
    @Composable fun quick()=Row(Modifier.fillMaxWidth()){
        data.quick.forEach{q->
            val color=Color(android.graphics.Color.parseColor(q[2]))
            Column(Modifier.weight(1f).clickable{pick(q[1])},horizontalAlignment=Alignment.CenterHorizontally){
                Box(Modifier.size(46.dp).background(Color(android.graphics.Color.parseColor(q[3])),RoundedCornerShape(16.dp))
                    .then(if(goal==q[1])Modifier.border(2.dp,color,RoundedCornerShape(16.dp)) else Modifier),contentAlignment=Alignment.Center){Line(q[0],color)}
                Spacer(Modifier.height(6.dp));T(q[1],13,if(goal==q[1])royal else navy,FontWeight.SemiBold)
            }
        }
    }

    val presets=listOf(Triple("내신","수학",1),Triple("복습","국어",12),Triple("개념","영어",5),Triple("선행","과학",22))
    val front=label.isEmpty()&&goal.isEmpty()
    val names=data.goals.keys.toList()
    LazyColumn(Modifier.fillMaxSize().testTag("home"),state=list,contentPadding=PaddingValues(start=16.dp,end=16.dp,bottom=20.dp),verticalArrangement=Arrangement.spacedBy(10.dp)){
        if(bar)item{Row(Modifier.fillMaxWidth().height(barHeight),verticalAlignment=Alignment.CenterVertically){
            Canvas(Modifier.size(28.dp,23.dp)){
                listOf(Color(0xFF35C3DC),Color(0xFF3868EA),Color(0xFF6A5AE0)).forEachIndexed{i,c->
                    val x=size.width*(.12f+i*.32f);drawLine(c,Offset(x,size.height),Offset(x+size.width*.17f,0f),size.width*.2f)
                }
            }
            Spacer(Modifier.width(3.dp));T("쌤",27,Color(0xFF172544),FontWeight.ExtraBold)
            T("쌤 책방",14,Color(0xFF343434),FontWeight.SemiBold,Modifier.clickable{vm.page("books")}.padding(start=12.dp,top=8.dp,bottom=8.dp))
            T("학교 시험 족보",14,Color(0xFF343434),FontWeight.SemiBold,Modifier.clickable{vm.page("school")}.padding(start=13.dp,top=8.dp,bottom=8.dp))
            Spacer(Modifier.weight(1f))
            Box(Modifier.size(40.dp).clickable{vm.page("notifications")}.semantics{contentDescription="알림"}.testTag("bell"),contentAlignment=Alignment.Center){
                Line("bell",navy,22.dp)
                if(vm.unread>0)Box(Modifier.align(Alignment.TopEnd).defaultMinSize(18.dp,18.dp).background(Color(0xFFD92D20),CircleShape).padding(horizontal=4.dp),contentAlignment=Alignment.Center){T("${vm.unread}",11,Color.White,FontWeight.Bold)}
            }
            MenuButton(Modifier.offset(x=12.dp)){vm.explore.menu=true}
        }}
        if(head!=null)item{Column{head();Heading("추천 수업",20)}}
        item{Row(verticalAlignment=Alignment.CenterVertically){
            Row(Modifier.weight(1f).height(46.dp).background(Color(0xFFF8F9FD),RoundedCornerShape(16.dp)).border(1.dp,Color(0xFFDFE4F0),RoundedCornerShape(16.dp)).padding(start=13.dp),verticalAlignment=Alignment.CenterVertically){
                BasicTextField(search,{search=it},Modifier.weight(1f),singleLine=true,textStyle=TextStyle(fontSize=14.sp,color=navy),
                    decorationBox={inner->if(search.isEmpty())T("쌤, 교재, 단원, 학교 검색",14,Color(0xFF777E8C));inner()})
                Box(Modifier.size(42.dp).clickable{find()}.semantics{contentDescription="검색"},contentAlignment=Alignment.Center){Line("search",navy,21.dp)}
            }
            Spacer(Modifier.width(4.dp))
            Box(Modifier.size(44.dp).clickable{vm.askPhoto()}.semantics{contentDescription="사진 질문"},contentAlignment=Alignment.Center){Line("camera",navy,22.dp)}
        }}
        item{Row(Modifier.clickable{vm.explore.profileSheet=true},verticalAlignment=Alignment.CenterVertically){
            T("추천 기준",13,muted);Spacer(Modifier.width(8.dp))
            T((book.school+" "+book.grade).trim().ifEmpty{"학교·학년 설정"},13,royal,FontWeight.SemiBold);Spacer(Modifier.width(6.dp));Line("down",royal,15.dp)
        }}
        item{
            val lesson=book.classes.firstOrNull()
            Row(Modifier.fillMaxWidth().background(Color(0xFFF0F4FF),RoundedCornerShape(16.dp)).clickable{
                if(lesson==null)pick("전체 강좌") else vm.openClasses()
            }.padding(13.dp),verticalAlignment=Alignment.CenterVertically){
                Image(painterResource(R.drawable.ssam_buddy),null,Modifier.size(42.dp).background(Color(0xFFF2EFFD),RoundedCornerShape(13.dp)))
                Spacer(Modifier.width(10.dp))
                Column(Modifier.weight(1f)){
                    T(lesson?.course?.name?:"첫 쌤을 선택해 보세요",14,Color(0xFF21376D),FontWeight.Bold)
                    T(if(lesson==null)"과목과 공부 목표에 맞는 쌤을 찾아요." else lesson.day().goal,13,Color(0xFF626866))
                }
                T("›",18,Color(0xFF21376D))
            }
        }
        item{Row(verticalAlignment=Alignment.CenterVertically){
            LazyRow(Modifier.weight(1f),horizontalArrangement=Arrangement.spacedBy(6.dp)){items(subjects){s->chip(s,s==active){tab(s)}}}
            Box(Modifier.size(40.dp).clickable{sheet=true}.semantics{contentDescription="과목 전체 펼치기"},contentAlignment=Alignment.Center){Line("down",Color(0xFF354664),20.dp)}
        }}
        if(front){
            item{key(book.grade){
                val mine=data.courses.filter{book.grade.isNotEmpty()&&it.grade==book.grade}.map{course(it.id)}
                val mixed=presets.mapIndexed{n,(g,s,i)->ask(s,g,data.examples.getValue(s)[n%3],i)}
                hero((if(book.grade.isNotEmpty())mine+mixed else listOf(0,5,8,11,16).map{course(it)}).take(5),"hero")
            }}
            item{quick()}
            val resume=book.sessions.filter{it.plan!=null&&!it.plan.confirmed}.take(2)
            if(resume.isNotEmpty())item{Column(verticalArrangement=Arrangement.spacedBy(8.dp)){
                heading("이어서 수업 정하기")
                resume.forEach{s->Row(Modifier.fillMaxWidth().background(Color(0xFFF4F7FC),RoundedCornerShape(14.dp)).clickable{vm.open(s)}.padding(14.dp),verticalAlignment=Alignment.CenterVertically){
                    Line("spark",Color(0xFF4169DF),20.dp);Spacer(Modifier.width(9.dp));T(s.name,15,Color(0xFF263756),FontWeight.SemiBold)
                }}
            }}
            item{heading("지금 내게 필요한 공부")}
            item{grid(if(book.grade.isNotEmpty())listOf(ask("","내신","시험까지 딱 2주",1),ask("","짧은 수업","딱 15분만 공부할 때",7),ask("국어","내신","우리 학교 시험 준비",3),ask("","복습","자꾸 틀리는 문제",4))
                else listOf(1,7,3,4).map{course(it)})}
            if(book.school.isNotEmpty()){
                item{heading("우리 학교 시험 준비","학교 시험 족보"){vm.page("school")}}
                item{row(ask("","내신","우리 학교 시험 범위에 맞춰 준비할래요",3))}
            }
            item{heading("내 문제집 그대로","예시 보기"){pick("문제집")}}
            item{row(if(book.grade.isNotEmpty())ask("","문제집","한 권을 끝까지 풀고 싶어요",6) else course(6))}
            item{heading("새 학기를 한발 먼저","예시 보기"){pick("선행")}}
            item{grid(if(book.grade.isNotEmpty())listOf(ask("수학","선행","다음 학기 수학 미리보기",0),ask("영어","선행","새 교과서 영어 구문 익히기",13)) else listOf(13,23).map{course(it)})}
            if(book.grade.isEmpty()||book.grade.startsWith("고")){
                item{heading("수능까지 한 걸음씩","예시 보기"){pick("수능")}}
                item{Column{listOf(9,21).forEach{row(course(it))}}}
            }
            item{heading("이번 주 용돈미션","약속 보기"){vm.navigate(Screen.Missions)}}
            item{banner(17,"공부한 날을 기록해요","이번 주 공부 약속"){vm.navigate(Screen.Missions)}}
            item{heading("공부 목적별로 찾기")}
            item{FlowRow(horizontalArrangement=Arrangement.spacedBy(8.dp),verticalArrangement=Arrangement.spacedBy(8.dp)){names.forEach{g->chip(g){pick(g)}}}}
            item{heading("전체 과목")}
            item{FlowRow(horizontalArrangement=Arrangement.spacedBy(8.dp),verticalArrangement=Arrangement.spacedBy(8.dp)){data.subjects.forEach{s->chip(s){tab(s)}}}}
            item{Column{
                Spacer(Modifier.height(14.dp));HorizontalDivider(color=rule)
                Row(Modifier.fillMaxWidth(),horizontalArrangement=Arrangement.SpaceBetween){
                    T("학교 시험 족보",14,Color(0xFF40547A),modifier=Modifier.clickable{vm.page("school")}.padding(vertical=14.dp))
                    T("쌤 책방",14,Color(0xFF40547A),modifier=Modifier.clickable{vm.page("books")}.padding(vertical=14.dp))
                    T("체험 예시 불러오기",14,Color(0xFF40547A),modifier=Modifier.testTag("load-samples").clickable{vm.startExample()}.padding(vertical=14.dp))
                }
            }}
        }else{
            val lines=if(goal.isNotEmpty())data.goals.getValue(goal) else data.examples[label]?:data.goals.getValue("전체 강좌")
            val art=mapOf("내신" to listOf(1,3,18),"수능" to listOf(9,4,21),"문제집" to listOf(6,19,2),"짧은 수업" to listOf(5,7,17),"전체 강좌" to listOf(2,12,0),"선행" to listOf(8,23,13),"복습" to listOf(12,4,19),"심화" to listOf(15,11,9))
            val picked=lines.mapIndexed{n,text->ask(label,goal.ifEmpty{data.aim[n%data.aim.size]},text,if(goal.isNotEmpty())art.getValue(goal)[n%3] else photoFor(label,n))}
            val name=listOf(label,goal).filter{it.isNotEmpty()}.joinToString(" · ")
            item{key(name){hero(picked.take(1),"example0")}}
            item{quick()}
            item{heading("$name 수업 예시","추천 홈"){tab("추천")}}
            item{grid(picked.drop(1),1)}
            item{Row(Modifier.fillMaxWidth().background(Color(0xFFEEF3FF),RoundedCornerShape(14.dp)).clickable{start(ask(label,goal,"내게 맞는 $name 수업을 같이 정하고 싶어요",0))}.padding(14.dp),horizontalArrangement=Arrangement.Center,verticalAlignment=Alignment.CenterVertically){
                Line("spark",Color(0xFF264FAE),20.dp);Spacer(Modifier.width(9.dp));T("다른 수업을 1:1 쌤과 찾기",15,Color(0xFF264FAE),FontWeight.SemiBold)
            }}
            item{FlowRow(horizontalArrangement=Arrangement.spacedBy(8.dp),verticalArrangement=Arrangement.spacedBy(8.dp)){
                listOf("선행","복습","심화").forEach{g->chip(g,goal==g){pick(g)}};chip("전체 과목"){sheet=true}
            }}
        }
    }
    wish?.let{a->Sheet("이 공부에 쓸 교재",{wish=null}){
        Para(a.title,18,26,700);if(a.caption.isNotEmpty())Muted13(a.caption,Modifier.padding(bottom=8.dp))
        SheetRow((if(a.sub.isEmpty())"" else a.sub+" ")+"문제집 고르기",Modifier.testTag("wish-books")){wish=null;vm.shopFor(a.sub)}
        SheetRow("학교 족보에서 고르기"){wish=null;vm.page("school")}
        SheetRow("내 서재에서 고르기"){wish=null;vm.openLearning("library")}
        SheetRow("1:1 쌤과 이야기하며 정하기",Modifier.testTag("consult")){wish=null;vm.start(Plan(a.sub,a.grade,a.goal.ifEmpty{"전체 강좌"},a.title,a.minutes,units=a.units),a.request)}
    }}
    if(sheet)AlertDialog(onDismissRequest={sheet=false},title={Heading("전체 과목")},text={
        FlowRow(Modifier.heightIn(max=420.dp).verticalScroll(rememberScrollState()),horizontalArrangement=Arrangement.spacedBy(8.dp),verticalArrangement=Arrangement.spacedBy(8.dp)){subjects.forEach{s->chip(s,s==active){tab(s)}}}
    },confirmButton={TextButton({sheet=false}){Text("닫기")}})
}
