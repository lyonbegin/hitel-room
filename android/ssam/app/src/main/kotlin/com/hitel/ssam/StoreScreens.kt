package com.hitel.ssam

// 쌤 책방: 학교급 → 과정 → (오늘의 과정 → 상황 → 다음 순서 → …). 코너의 종류와 순서, 문구는 서버의 SQL이 정한다
import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.*
import androidx.compose.foundation.shape.*
import androidx.compose.foundation.text.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.*
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.*
import androidx.compose.ui.draw.*
import androidx.compose.ui.geometry.*
import androidx.compose.ui.graphics.*
import androidx.compose.ui.graphics.drawscope.*
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.*
import androidx.compose.ui.semantics.*
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.*
import androidx.compose.ui.unit.*
import kotlin.math.*

private val leaf=Color(0xFF00836C)
private val mute=Color(0xFF5E6873)
private val hair=Color(0xFFE6EAEC)
private val pale=Color(0xFFF4F6F7)
private val sun=Color(0xFFF7D774)
/** 낱말 중간에서 줄이 바뀌지 않게 한다 */
private val whole=androidx.compose.ui.text.TextStyle(lineBreak=LineBreak(LineBreak.Strategy.Simple,LineBreak.Strictness.Normal,LineBreak.WordBreak.Phrase))
private val r16=RoundedCornerShape(16.dp)
private fun StoreData.n(k:Int)=text("count","%d개").replace("%d",comma(k))

// ---- 그림: 과정마다 배우는 것을 하나씩 그린다
private fun artOf(c:CourseTag)=when(c.code){"e3","m12"->"pizza";"e4","m32"->"angle";"e5","e6"->"bars";"m11","hm1","xmath"->"x";"m21"->"coaster";"m22"->"twins";"m31"->"root";"hm2"->"circle";"halg"->"log";"hcal1","hcal2"->"limit";"hprob"->"dice";"hgeo"->"arrow";"xbox"->"box";"heng","xeng","hkor","xkor","xlang"->"talk";"hsci","xsci"->"flask";else->"books"}
private fun DrawScope.art(kind:String,ink:Color,pop:Color){
    val w=size.width;val h=size.height;val s=min(w,h);val t=Stroke(s*.055f,cap=StrokeCap.Round,join=StrokeJoin.Round)
    fun p(x:Float,y:Float)=Offset(w/2+(x-.5f)*s,h/2+(y-.5f)*s)
    fun way(vararg q:Pair<Float,Float>,shut:Boolean=false)=Path().apply{q.forEachIndexed{i,(x,y)->p(x,y).let{if(i==0)moveTo(it.x,it.y) else lineTo(it.x,it.y)}};if(shut)close()}
    fun curve(a:Float,b:Float,f:(Float)->Float)=Path().apply{for(i in 0..60){val x=a+(b-a)*i/60;p(x,f(x)).let{if(i==0)moveTo(it.x,it.y) else lineTo(it.x,it.y)}}}
    when(kind){
        "pizza"->{drawCircle(pop,s*.4f,p(.5f,.5f));drawArc(ink,-60f,60f,true,p(.16f,.02f),Size(s*.8f,s*.8f));for(i in 0..5)drawLine(ink,p(.5f,.5f),p(.5f+.4f*cos(i*PI.toFloat()/3),.5f+.4f*sin(i*PI.toFloat()/3)),s*.02f);for((x,y) in listOf(.36f to .36f,.32f to .62f,.6f to .72f))drawCircle(ink,s*.045f,p(x,y))}
        "angle"->{drawPath(way(.1f to .82f,.9f to .82f,.9f to .22f,shut=true),pop);drawPath(way(.1f to .82f,.9f to .82f,.9f to .22f,shut=true),ink,style=t);drawArc(ink,-37f,37f,false,p(-.14f,.58f),Size(s*.48f,s*.48f),style=t);drawRect(ink,p(.78f,.7f),Size(s*.12f,s*.12f),style=Stroke(s*.03f))}
        "bars"->for(i in 0..3){drawRoundRect(if(i%2==0)pop else ink,p(.08f,.14f+i*.2f),Size(s*(.84f-i*.18f),s*.13f),CornerRadius(s*.04f))}
        "x"->{drawPath(way(.18f to .2f,.62f to .82f),pop,style=Stroke(s*.13f,cap=StrokeCap.Round));drawPath(way(.62f to .2f,.18f to .82f),ink,style=Stroke(s*.13f,cap=StrokeCap.Round));drawCircle(pop,s*.05f,p(.84f,.38f));drawCircle(ink,s*.05f,p(.84f,.62f))}
        "coaster"->{val f={x:Float->.5f-.27f*sin((x*1.45f+.02f)*2*PI.toFloat())*(1-.25f*x)};for(i in 1..11){val x=i/12f;drawLine(pop.copy(alpha=.55f),p(x,f(x)),p(x,.95f),s*.018f)};drawPath(curve(0f,1f,f),ink,style=t);for(i in 0..2){val x=.55f+i*.09f;drawCircle(pop,s*.055f,p(x,f(x)-.075f))}}
        "twins"->{drawPath(way(.04f to .86f,.62f to .86f,.2f to .2f,shut=true),pop);drawPath(way(.6f to .86f,.96f to .86f,.7f to .45f,shut=true),ink)}
        "root"->{drawPath(way(.06f to .56f,.2f to .5f,.36f to .84f,.52f to .18f,.96f to .18f),ink,style=Stroke(s*.08f,cap=StrokeCap.Round,join=StrokeJoin.Round));drawCircle(pop,s*.14f,p(.7f,.54f))}
        "circle"->{drawLine(ink,p(.06f,.72f),p(.96f,.72f),s*.025f);drawLine(ink,p(.24f,.05f),p(.24f,.95f),s*.025f);drawCircle(pop,s*.25f,p(.6f,.4f));drawCircle(ink,s*.25f,p(.6f,.4f),style=t);drawCircle(ink,s*.04f,p(.6f,.4f))}
        "log"->{drawLine(ink,p(.05f,.62f),p(.97f,.62f),s*.025f);drawLine(ink,p(.16f,.05f),p(.16f,.95f),s*.025f);drawPath(curve(.2f,.96f){x->(.62f-.2f*ln((x-.16f)*7f)).coerceIn(.04f,.96f)},pop,style=Stroke(s*.08f,cap=StrokeCap.Round))}
        "limit"->{drawLine(ink.copy(alpha=.6f),p(.05f,.2f),p(.97f,.2f),s*.02f,pathEffect=PathEffect.dashPathEffect(floatArrayOf(s*.05f,s*.05f)));drawPath(curve(.05f,.96f){x->.22f+.62f*exp(-x*4.2f)},pop,style=Stroke(s*.08f,cap=StrokeCap.Round));for(x in listOf(.2f,.42f,.68f))drawCircle(ink,s*.045f,p(x,.22f+.62f*exp(-x*4.2f)))}
        "dice"->{rotate(-12f,p(.36f,.56f)){drawRoundRect(pop,p(.08f,.3f),Size(s*.5f,s*.5f),CornerRadius(s*.09f));for((x,y) in listOf(.2f to .42f,.33f to .55f,.46f to .68f))drawCircle(ink,s*.045f,p(x,y))};rotate(16f,p(.74f,.34f)){drawRoundRect(ink,p(.58f,.14f),Size(s*.36f,s*.36f),CornerRadius(s*.07f));for((x,y) in listOf(.68f to .24f,.84f to .4f))drawCircle(pop,s*.035f,p(x,y))}}
        "arrow"->{drawLine(pop,p(.1f,.86f),p(.82f,.2f),s*.09f,StrokeCap.Round);drawPath(way(.9f to .1f,.6f to .2f,.82f to .42f,shut=true),pop);drawLine(ink,p(.1f,.86f),p(.9f,.86f),s*.06f,StrokeCap.Round);drawCircle(ink,s*.07f,p(.1f,.86f))}
        "box"->{drawRect(pop,p(.12f,.36f),Size(s*.76f,s*.52f));drawPath(way(.06f to .2f,.94f to .2f,.88f to .38f,.12f to .38f,shut=true),ink);drawRect(ink.copy(alpha=.35f),p(.43f,.36f),Size(s*.14f,s*.52f));drawArc(ink,-200f,220f,false,p(.6f,.5f),Size(s*.14f,s*.14f),style=Stroke(s*.035f,cap=StrokeCap.Round));drawCircle(ink,s*.02f,p(.67f,.76f))}
        "talk"->{drawRoundRect(pop,p(.04f,.12f),Size(s*.66f,s*.42f),CornerRadius(s*.1f));drawPath(way(.16f to .5f,.32f to .5f,.16f to .68f,shut=true),pop);drawRoundRect(ink,p(.36f,.48f),Size(s*.6f,s*.34f),CornerRadius(s*.1f));drawPath(way(.7f to .8f,.86f to .8f,.86f to .96f,shut=true),ink);for(i in 0..2)drawCircle(ink,s*.035f,p(.22f+i*.15f,.33f))}
        "flask"->{drawPath(way(.38f to .1f,.62f to .1f,.62f to .4f,.9f to .9f,.1f to .9f,.38f to .4f,shut=true),ink,style=t);drawPath(way(.27f to .62f,.73f to .62f,.87f to .87f,.13f to .87f,shut=true),pop);for((x,y,r) in listOf(Triple(.42f,.76f,.045f),Triple(.6f,.72f,.03f),Triple(.52f,.3f,.03f)))drawCircle(if(y<.5f)pop else ink,s*r,p(x,y))}
        else->{for((i,x) in listOf(.1f,.3f,.5f).withIndex())drawRoundRect(if(i==1)pop else ink,p(x,.18f+i*.05f),Size(s*.16f,s*(.7f-i*.05f)),CornerRadius(s*.02f));rotate(-14f,p(.84f,.88f)){drawRoundRect(pop,p(.76f,.24f),Size(s*.16f,s*.64f),CornerRadius(s*.02f))}}
    }
}
/** 책 표지: 관리자가 넣은 표지가 있으면 그것을, 없으면 과정의 색과 그림에 시리즈 이름을 얹어 직접 그린다 */
@Composable internal fun StoreCover(d:StoreData,b:StoreBook,modifier:Modifier,size:Int=13)=key(b.cover){
    val ctx=LocalContext.current.applicationContext
    val pic by produceState(Covers.ready(b.cover),b.cover){if(value==null)value=Covers.load(ctx,b.cover)}
    val p=pic
    if(p!=null)Image(p,"${b.title} 표지",modifier.shadow(3.dp,RoundedCornerShape(5.dp)).clip(RoundedCornerShape(5.dp)).background(Color.White).testTag("cover${b.id}"),contentScale=ContentScale.Crop) else DrawnCover(d,b,modifier,size)
}
@Composable private fun DrawnCover(d:StoreData,b:StoreBook,modifier:Modifier,size:Int){
    val c=d.course.getValue(b.course);val back=Color(c.color)
    Column(modifier.shadow(3.dp,RoundedCornerShape(5.dp)).clip(RoundedCornerShape(5.dp)).background(back).drawBehind{
        val w=this.size.width;val h=this.size.height
        translate(w*.3f,h*.5f){scale(.62f,.62f,Offset.Zero){art(artOf(c),Color.White.copy(alpha=.4f),sun.copy(alpha=.9f))}}
        drawRect(Color.Black.copy(alpha=.16f),Offset.Zero,Size(w*.04f,h))
    }.padding(start=(size*.8f).dp,end=(size*.45f).dp,top=(size*.75f).dp)){
        Text(b.series.ifEmpty{b.title},color=Color.White,fontSize=size.sp,lineHeight=(size*1.3f).sp,fontWeight=FontWeight.Bold,maxLines=3,overflow=TextOverflow.Ellipsis,style=whole)
        if(size>=11&&b.series.isNotEmpty())Text(b.title.removePrefix(b.series).trim(),color=Color.White.copy(alpha=.86f),fontSize=(size*.8f).sp,lineHeight=(size*1.1f).sp,maxLines=1,overflow=TextOverflow.Ellipsis)
    }
}

// ---- 공통 부품
@Composable private fun H(text:String,note:String="",more:String="",go:()->Unit={}){
    Row(Modifier.fillMaxWidth().padding(start=16.dp,end=8.dp,top=36.dp,bottom=13.dp),verticalAlignment=Alignment.Bottom){
        Column(Modifier.weight(1f)){Text(text,Modifier.semantics{heading()},fontSize=21.sp,lineHeight=29.sp,fontWeight=FontWeight.Bold,color=ink);if(note.isNotEmpty())Text(note,fontSize=14.sp,lineHeight=20.sp,color=mute)}
        if(more.isNotEmpty())Text(more,Modifier.clip(CircleShape).clickable(onClick=go).padding(horizontal=10.dp,vertical=6.dp),fontSize=14.sp,color=mute,fontWeight=FontWeight.Medium)
    }
}
@Composable private fun Chip(text:String,on:Boolean,tag:String,color:Color=leaf,go:()->Unit)=Text(text,Modifier.clip(CircleShape).background(if(on)color else pale).clickable(onClick=go).testTag(tag).semantics{selected=on}.padding(horizontal=15.dp,vertical=10.dp),fontSize=15.sp,lineHeight=20.sp,fontWeight=if(on)FontWeight.Bold else FontWeight.Medium,color=if(on)Color.White else ink,maxLines=1)
@Composable private fun Badge(text:String,color:Color=leaf){Text(text,Modifier.background(color.copy(alpha=.11f),RoundedCornerShape(5.dp)).padding(horizontal=7.dp,vertical=2.dp),fontSize=12.sp,lineHeight=17.sp,fontWeight=FontWeight.SemiBold,color=color,maxLines=1)}
@Composable private fun Heart(vm:TutorModel,b:StoreBook,modifier:Modifier=Modifier){
    val s=vm.explore.store;val on=b.key in s.likes
    Box(modifier.size(44.dp).clip(CircleShape).clickable{s.like(b)}.testTag("like${b.id}").semantics{contentDescription=if(on)"찜 취소" else "찜하기"},contentAlignment=Alignment.Center){Icon(if(on)Icons.Filled.Favorite else Icons.Outlined.FavoriteBorder,null,Modifier.size(22.dp),tint=if(on)Color(0xFFD64550) else mute)}
}
private fun TutorModel.open(b:StoreBook)=page("store-book:${b.id}")
private fun TutorModel.list(p:Pick)=page("store-list:$p")
@Composable private fun Row1(vm:TutorModel,d:StoreData,b:StoreBook){
    val c=d.course.getValue(b.course);val m=d.mood.getValue(b.mood)
    Row(Modifier.fillMaxWidth().clickable{vm.open(b)}.testTag("srow").padding(start=16.dp,end=8.dp,top=13.dp,bottom=13.dp),verticalAlignment=Alignment.CenterVertically){
        StoreCover(d,b,Modifier.size(58.dp,80.dp),9);Spacer(Modifier.width(14.dp))
        Column(Modifier.weight(1f),verticalArrangement=Arrangement.spacedBy(3.dp)){
            Text(b.title,fontSize=16.sp,lineHeight=22.sp,fontWeight=FontWeight.SemiBold,color=ink,maxLines=2,overflow=TextOverflow.Ellipsis,style=whole)
            Text(b.line.ifEmpty{d.parts(b).joinToString(" · "){(k,v)->k+(v.sumOf{it.second}.let{if(it>1)" $it" else ""})}},fontSize=14.sp,lineHeight=20.sp,color=mute,maxLines=1,overflow=TextOverflow.Ellipsis)
            Row(horizontalArrangement=Arrangement.spacedBy(5.dp)){if(vm.pdfOf(b)!=null)Badge("내 PDF 있음",Color(0xFF8A5A12));Badge(c.short,Color(c.color));Badge(m.name,mute);if(d.size(b)>1)Badge(d.n(d.size(b)),mute)}
        }
        Heart(vm,b)
    }
    HorizontalDivider(Modifier.padding(horizontal=16.dp),color=hair)
}
@Composable private fun StoreSearch(initial:String,hint:String,modifier:Modifier=Modifier,go:(String)->Unit){
    var q by remember(initial){mutableStateOf(initial)}
    val keyboard=LocalSoftwareKeyboardController.current
    fun run(){if(q.isNotBlank()){keyboard?.hide();go(q.trim())}}
    BasicTextField(q,{q=it.take(60)},modifier.testTag("store-query"),singleLine=true,textStyle=androidx.compose.ui.text.TextStyle(fontSize=16.sp,color=ink),keyboardOptions=KeyboardOptions(imeAction=ImeAction.Search),keyboardActions=KeyboardActions(onSearch={run()}),decorationBox={inner->
        Row(Modifier.fillMaxWidth().height(48.dp).background(pale,CircleShape).padding(start=18.dp,end=4.dp),verticalAlignment=Alignment.CenterVertically){
            Box(Modifier.weight(1f),contentAlignment=Alignment.CenterStart){if(q.isEmpty())Text(hint,fontSize=15.sp,color=mute,maxLines=1,overflow=TextOverflow.Ellipsis);inner()}
            IconButton({run()},Modifier.testTag("store-search")){Icon(Icons.Outlined.Search,"검색",tint=ink)}
        }})
}
@Composable private fun Bag(vm:TutorModel){
    val n=vm.explore.store.likes.size
    Box(Modifier.size(48.dp).clip(CircleShape).clickable{vm.page("store-likes")}.testTag("store-bag").semantics{contentDescription="찜한 책 ${n}권"},contentAlignment=Alignment.Center){
        Icon(Icons.Outlined.FavoriteBorder,null,Modifier.size(25.dp),tint=ink)
        if(n>0)Text("$n",Modifier.align(Alignment.TopEnd).padding(5.dp).background(leaf,CircleShape).padding(horizontal=5.dp),color=Color.White,fontSize=10.sp,lineHeight=15.sp,fontWeight=FontWeight.Bold)
    }
}
@Composable private fun Inner(vm:TutorModel,title:String,name:String,content:LazyListScope.()->Unit){
    val s=vm.explore.store;val list=remember(name){s.scroll.getOrPut(name){LazyListState()}}
    Column(Modifier.fillMaxSize().background(Color.White)){
        TopBar(title,{vm.back()},tag="store-back"){Bag(vm)}
        LazyColumn(Modifier.weight(1f).fillMaxWidth().testTag("store-page"),list,contentPadding=PaddingValues(bottom=36.dp),content=content)
    }
}

// ---- 화면 고르기
@Composable internal fun StoreScreens(vm:TutorModel,page:String){
    val s=vm.explore.store;val d=s.data
    LaunchedEffect(Unit){s.refresh()}
    when{
        page=="store-likes"->Inner(vm,"찜한 책",page){
            val rows=d.books.filter{it.key in s.likes}
            if(rows.isEmpty())item{Box(Modifier.padding(16.dp)){Empty("아직 찜한 책이 없어요. 하트를 누르면 여기로 모여요.")}}
            items(rows,key={it.id}){Row1(vm,d,it)}
        }
        page.startsWith("store-search:")->StoreResults(vm,d,page.substringAfter(':'))
        page.startsWith("store-list:")->StoreList(vm,d,Pick.of(page.substringAfter(':')))
        page.startsWith("store-book:")->page.substringAfter(':').toIntOrNull()?.let{d.book[it]}?.let{StoreDetail(vm,d,it)}?:StoreHome(vm,d)
        else->StoreHome(vm,d)
    }
}

// ---- 책방 첫 화면
@Composable private fun StoreHome(vm:TutorModel,d:StoreData){
    val s=vm.explore.store;val c=vm.standing(d);val here=Pick(course=c.code)
    val list=remember(c.code){s.scroll.getOrPut("home"){LazyListState()}}
    val lane=d.coursesOf(c.level)
    Column(Modifier.fillMaxSize().background(Color.White).testTag("store")){
        TopBar(d.text("name","쌤 책방"),{vm.back()}){Bag(vm)}
        Spacer(Modifier.height(10.dp))
        StoreSearch("",d.text("search"),Modifier.padding(horizontal=16.dp)){vm.page("store-search:$it")}
        Row(Modifier.fillMaxWidth().padding(start=6.dp,end=6.dp,top=8.dp)){d.levels.forEach{(k,t)->val on=k==c.level
            Column(Modifier.weight(1f).clickable{if(!on)d.coursesOf(k).let{l->(l.firstOrNull{it.code in setOf("e6","m21","hm1","xmath")}?:l.firstOrNull())?.let{s.stand(it.code)}}}.testTag("level-$k").semantics{selected=on},horizontalAlignment=Alignment.CenterHorizontally){
                Text(t,Modifier.padding(vertical=10.dp),fontSize=16.sp,fontWeight=if(on)FontWeight.Bold else FontWeight.Medium,color=if(on)ink else mute);Box(Modifier.fillMaxWidth().height(if(on)3.dp else 1.dp).background(if(on)Color(c.color) else hair))}}}
        // 고른 과정이 보이는 자리에서 시작한다
        val rail=remember(c.level){LazyListState((lane.indexOf(c)-1).coerceAtLeast(0))}
        LaunchedEffect(c.code){val n=lane.indexOf(c);if(rail.layoutInfo.visibleItemsInfo.none{it.index==n&&it.offset>=0&&it.offset+it.size<=rail.layoutInfo.viewportEndOffset})rail.animateScrollToItem((n-1).coerceAtLeast(0))}
        LazyRow(Modifier.fillMaxWidth().testTag("lane"),rail,contentPadding=PaddingValues(horizontal=16.dp,vertical=12.dp),horizontalArrangement=Arrangement.spacedBy(8.dp)){items(lane,key={it.code}){x->Chip(x.short,x==c,"course-${x.code}",Color(x.color)){s.stand(x.code)}}}
        LazyColumn(Modifier.weight(1f).fillMaxWidth().testTag("store-page"),list,contentPadding=PaddingValues(bottom=44.dp)){
            if(s.offline)item{Row(Modifier.fillMaxWidth().padding(horizontal=16.dp).padding(bottom=12.dp).clip(r16).background(Color(0xFFFFF6DD)).clickable{s.refresh(true)}.testTag("offline").padding(14.dp),verticalAlignment=Alignment.CenterVertically){Text(if(d.books.isEmpty())"책방을 불러오지 못했어요. 인터넷 연결을 확인해 주세요." else d.text("offline"),Modifier.weight(1f),fontSize=14.sp,lineHeight=20.sp,color=Color(0xFF5A4300));Text("다시",Modifier.padding(start=10.dp),fontSize=14.sp,fontWeight=FontWeight.Bold,color=Color(0xFF5A4300))}}
            if(d.books.isEmpty()&&!s.offline)item{Text(if(s.busy)"책방을 불러오는 중이에요." else "아직 파일이 올라온 책이 없어요.",Modifier.padding(horizontal=16.dp,vertical=12.dp).testTag("store-empty"),fontSize=15.sp,color=mute)}
            d.corners.filter{it.level.isEmpty()||it.level==c.level}.forEachIndexed{i,k->item(key="$i-${k.kind}"){CornerView(vm,d,c,here,k)}}
        }
    }
}
@Composable private fun CornerView(vm:TutorModel,d:StoreData,c:CourseTag,here:Pick,k:Corner){
    fun max(n:Int)=k.opts["max"]?.asInt?:n
    when(k.kind){
        "ride"->{val n=d.size(d.list(here));if(n>0)Ride(d,c,n){vm.list(here)} else if(d.books.isNotEmpty())Text("${c.name}에는 아직 올라온 책이 없어요.",Modifier.padding(horizontal=16.dp,vertical=12.dp).testTag("course-empty"),fontSize=15.sp,color=mute)}
        "moods"->{val rows=d.moods.map{it to d.size(d.list(here.copy(mood=it.code)))}.filter{it.second>0}.sortedByDescending{it.second}
            var all by rememberSaveable(c.code){mutableStateOf(false)};val show=if(all)rows else rows.take(max(6))
            if(rows.isNotEmpty()){H(k.title,k.note);Moods(d,show){vm.list(here.copy(mood=it))}
                if(!all&&rows.size>show.size)Text("다른 상태도 있어요 ${rows.size-show.size}가지",Modifier.fillMaxWidth().clickable{all=true}.testTag("moods-all").padding(top=16.dp),fontSize=14.sp,fontWeight=FontWeight.SemiBold,color=mute,textAlign=TextAlign.Center)}}
        "path"->{val steps=remember(d,c.code){d.path(here,k.opts.getAsJsonArray("moods")?.map{it.asString}.orEmpty())}
            if(steps.size>1){H(k.title,k.note);PathView(vm,d,c,steps)}}
        "mine"->{val pick=rememberBookPicker(vm){vm.openBook(BookCard(it.id,1))};H(k.title,if(vm.reader.books.isEmpty())"" else k.note,"내 PDF 넣기"){pick()}
            if(vm.reader.books.isEmpty())Text("아직 펴 둔 책이 없어요. 내 PDF를 넣으면 여기서 이어 볼 수 있어요.",Modifier.padding(horizontal=16.dp),fontSize=15.sp,lineHeight=22.sp,color=mute)
            else Column(Modifier.padding(horizontal=16.dp)){BookRows(vm)}}
        "series"->{val rows=remember(d,c.level){d.series(Pick(level=c.level)).take(max(12))}
            if(rows.isNotEmpty()){H(k.title,k.note);Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()).padding(horizontal=16.dp),horizontalArrangement=Arrangement.spacedBy(8.dp)){rows.chunked(2).forEach{two->Column(verticalArrangement=Arrangement.spacedBy(8.dp)){two.forEach{(name,n)->Row(Modifier.clip(CircleShape).border(1.dp,hair,CircleShape).clickable{vm.list(Pick(level=c.level,series=name))}.testTag("series-$name").padding(horizontal=16.dp,vertical=10.dp)){Text(name,fontSize=15.sp,lineHeight=21.sp,fontWeight=FontWeight.SemiBold,color=ink);Text(" $n",fontSize=14.sp,lineHeight=21.sp,color=mute)}}}}}}}
        "shelf"->{val rows=remember(d,c.code){d.list(here)}
            if(rows.isNotEmpty()){H(k.title,k.note,if(rows.size>max(6))"모두 ${comma(rows.size)}권" else ""){vm.list(here)};Column{rows.take(max(6)).forEach{Row1(vm,d,it)}}}}
        "subjects"->{H(k.title,k.note);Subjects(vm,d)}
        "box"->{val boxes=remember(d){d.list(Pick(subject="box"))}
            if(boxes.isNotEmpty())Row(Modifier.fillMaxWidth().padding(start=16.dp,end=16.dp,top=36.dp).clip(r16).background(Color(0xFFF1E8DA)).clickable{vm.open(boxes.random())}.testTag("box").padding(20.dp),verticalAlignment=Alignment.CenterVertically){
                Canvas(Modifier.size(76.dp)){art("box",Color(0xFF6B5B4B),Color(0xFFE0B36A))};Spacer(Modifier.width(18.dp))
                Column(Modifier.weight(1f)){Text("${k.title} ${d.n(d.size(boxes))}",fontSize=18.sp,lineHeight=25.sp,fontWeight=FontWeight.Bold,color=ink);Text(k.note,Modifier.padding(top=3.dp),fontSize=15.sp,lineHeight=21.sp,color=Color(0xFF5A4C3B))}}}
        // SQL에 새로 적은 안내 띠: 제목과 덧붙임만 보여 주고, opts.go에 적은 목록으로 간다
        "note"->Column(Modifier.fillMaxWidth().padding(start=16.dp,end=16.dp,top=30.dp).clip(r16).background(Color(0xFFE3F1EA)).clickable(enabled=k.opts.has("go")){vm.list(Pick.of(k.opts["go"].asString))}.padding(20.dp)){Text(k.title,fontSize=18.sp,lineHeight=25.sp,fontWeight=FontWeight.Bold,color=ink);if(k.note.isNotEmpty())Text(k.note,Modifier.padding(top=4.dp),fontSize=15.sp,lineHeight=21.sp,color=mute)}
    }
}
@Composable private fun Ride(d:StoreData,c:CourseTag,n:Int,go:()->Unit){
    Box(Modifier.fillMaxWidth().padding(horizontal=16.dp).height(236.dp).clip(RoundedCornerShape(22.dp)).background(Color(c.color)).clickable(onClick=go).testTag("ride")){
        Canvas(Modifier.align(Alignment.BottomEnd).padding(end=14.dp,bottom=12.dp).size(138.dp)){art(artOf(c),Color.White,sun)}
        Column(Modifier.fillMaxSize().padding(22.dp)){
            Text(c.name,fontSize=14.sp,lineHeight=20.sp,fontWeight=FontWeight.SemiBold,color=Color.White.copy(alpha=.9f))
            Text(c.nick,Modifier.padding(top=4.dp).semantics{heading()},fontSize=28.sp,lineHeight=37.sp,fontWeight=FontWeight.ExtraBold,color=Color.White,style=whole)
            Text(c.line,Modifier.padding(top=6.dp).fillMaxWidth(.5f),fontSize=15.sp,lineHeight=22.sp,color=Color.White.copy(alpha=.92f),style=whole)
            Spacer(Modifier.weight(1f))
            Text("${d.n(n)} 보러 가기",Modifier.background(Color.White,CircleShape).padding(horizontal=16.dp,vertical=9.dp),fontSize=14.sp,lineHeight=19.sp,fontWeight=FontWeight.Bold,color=Color(c.color))
        }
    }
}
@Composable private fun Moods(d:StoreData,rows:List<Pair<MoodTag,Int>>,go:(String)->Unit){
    Column(Modifier.padding(horizontal=16.dp),verticalArrangement=Arrangement.spacedBy(10.dp)){rows.chunked(2).forEach{two->Row(Modifier.height(IntrinsicSize.Min),horizontalArrangement=Arrangement.spacedBy(10.dp)){
        two.forEach{(m,n)->Column(Modifier.weight(1f).fillMaxHeight().heightIn(min=122.dp).clip(r16).background(Color(m.color)).clickable{go(m.code)}.testTag("mood-${m.code}").padding(16.dp)){
            Text(m.nick,fontSize=17.sp,lineHeight=24.sp,fontWeight=FontWeight.Bold,color=ink,style=whole);Text(m.line,Modifier.padding(top=4.dp),fontSize=13.sp,lineHeight=19.sp,color=Color(0xFF46525C),style=whole)
            Spacer(Modifier.weight(1f).heightIn(min=10.dp));Text("${m.name} ${d.n(n)}",fontSize=13.sp,lineHeight=18.sp,fontWeight=FontWeight.SemiBold,color=Color(0xFF46525C))}}
        if(two.size==1)Spacer(Modifier.weight(1f))
    }}}
}
/** 개념 → 유형 → 심화로 이어지는 길 */
@Composable private fun PathView(vm:TutorModel,d:StoreData,c:CourseTag,steps:List<StoreBook>){
    Row(Modifier.fillMaxWidth().padding(horizontal=16.dp).drawBehind{val y=(27.dp).toPx();drawLine(Color(c.color).copy(alpha=.35f),Offset(size.width*.12f,y),Offset(size.width*.88f,y),3.dp.toPx(),pathEffect=PathEffect.dashPathEffect(floatArrayOf(14f,12f)))},horizontalArrangement=Arrangement.spacedBy(12.dp)){
        steps.forEachIndexed{i,b->Column(Modifier.weight(1f).clickable{vm.open(b)}.testTag("step$i"),horizontalAlignment=Alignment.CenterHorizontally){
            Text("${i+1}. ${d.mood.getValue(b.mood).name}",Modifier.padding(vertical=12.dp).background(Color(c.color),CircleShape).padding(horizontal=12.dp,vertical=6.dp),fontSize=13.sp,lineHeight=18.sp,fontWeight=FontWeight.Bold,color=Color.White,maxLines=1)
            StoreCover(d,b,Modifier.fillMaxWidth().aspectRatio(.72f),13)
            Text(b.title,Modifier.padding(top=8.dp),fontSize=14.sp,lineHeight=20.sp,fontWeight=FontWeight.SemiBold,color=ink,textAlign=TextAlign.Center,maxLines=2,overflow=TextOverflow.Ellipsis,style=whole)}}
    }
}
@Composable private fun Subjects(vm:TutorModel,d:StoreData){
    Column(Modifier.padding(horizontal=16.dp)){d.subjects.map{it to d.size(d.list(Pick(subject=it.code)))}.filter{it.second>0}.forEach{(s,n)->
        Row(Modifier.fillMaxWidth().clickable{vm.list(Pick(subject=s.code))}.testTag("subject-${s.code}").padding(vertical=13.dp),verticalAlignment=Alignment.CenterVertically){
            Box(Modifier.size(46.dp).background(Color(s.color),RoundedCornerShape(14.dp)),contentAlignment=Alignment.Center){Text(s.name.take(1),fontSize=20.sp,fontWeight=FontWeight.ExtraBold,color=Color.White)};Spacer(Modifier.width(14.dp))
            Column(Modifier.weight(1f)){Text(s.nick,fontSize=16.sp,lineHeight=23.sp,fontWeight=FontWeight.Bold,color=ink);Text("${s.name} · ${s.line}",fontSize=14.sp,lineHeight=20.sp,color=mute,maxLines=1,overflow=TextOverflow.Ellipsis)}
            Text(d.n(n),Modifier.padding(start=8.dp),fontSize=14.sp,color=mute)
        }
        HorizontalDivider(color=hair)
    }}
}

// ---- 목록
@Composable private fun StoreList(vm:TutorModel,d:StoreData,first:Pick){
    fun go(p:Pick){vm.explore.pages.removeAt(vm.explore.pages.lastIndex);vm.list(p)}
    val p=first;val rows=remember(d,p){d.list(p)};val c=d.course[p.course];val m=d.mood[p.mood];val s=d.subject[p.subject]
    // 다른 조건은 그대로 두고 하나만 바꿨을 때 책이 남는 것만 고를 수 있게 한다
    val moods=remember(d,p){d.list(p.copy(mood="")).map{it.mood}.toSet().let{h->d.moods.filter{it.code in h}}}
    val courses=remember(d,p){d.list(p.copy(course="")).map{it.course}.toSet().let{h->d.courses.filter{it.code in h}}}
    val subs=remember(d,p){d.list(p.copy(subject="")).map{it.subject}.toSet().let{h->d.subjects.filter{it.code in h}}}
    val back=Color(m?.color?:0xFFF1F4F5)
    Inner(vm,listOfNotNull(c?.name,d.levels.find{it.first==p.level}?.second,s?.name).joinToString(" · ").ifEmpty{"모든 책"},"list:$p"){
        item{Column(Modifier.fillMaxWidth().background(back).padding(horizontal=16.dp,vertical=24.dp)){
            Text(p.series.ifEmpty{m?.nick?:s?.nick?:c?.nick?:"여기 다 모였어요"},Modifier.semantics{heading()},fontSize=26.sp,lineHeight=35.sp,fontWeight=FontWeight.ExtraBold,color=ink,style=whole)
            (if(p.series.isNotEmpty())"" else m?.line?:s?.line?:c?.line)?.takeIf{it.isNotEmpty()}?.let{Text(it,Modifier.padding(top=4.dp),fontSize=15.sp,lineHeight=22.sp,color=Color(0xFF46525C))}
            Text("책 ${comma(rows.size)}권 · 자료 ${d.n(d.size(rows))}",Modifier.padding(top=12.dp).testTag("count"),fontSize=14.sp,fontWeight=FontWeight.SemiBold,color=Color(0xFF46525C))}}
        item{Column(Modifier.padding(top=12.dp,bottom=4.dp),verticalArrangement=Arrangement.spacedBy(8.dp)){
            if(moods.size>1||m!=null)Filters(listOf("" to "모든 상태")+moods.map{it.code to it.name},p.mood,"m"){go(p.copy(mood=it))}
            if(courses.size>1||c!=null)Filters(listOf("" to "모든 과정")+courses.map{it.code to (if(it.level=="m")"중" else "")+it.short+(if(it.level=="x")" (학년 모름)" else "")},p.course,"c"){go(p.copy(course=it))}
            if(subs.size>1)Filters(listOf("" to "모든 과목")+subs.map{it.code to it.name},p.subject,"s"){go(p.copy(subject=it))}
        }}
        if(rows.isEmpty())item{Box(Modifier.padding(16.dp)){Empty(d.text("empty","여기는 비어 있어요."))}}
        items(rows,key={it.id}){Row1(vm,d,it)}
    }
}
@Composable private fun Filters(chips:List<Pair<String,String>>,now:String,tag:String,pick:(String)->Unit)=LazyRow(Modifier.fillMaxWidth().testTag("filter-$tag"),rememberLazyListState((chips.indexOfFirst{it.first==now}-1).coerceAtLeast(0)),contentPadding=PaddingValues(horizontal=16.dp),horizontalArrangement=Arrangement.spacedBy(7.dp)){items(chips,key={it.first}){(k,t)->Chip(t,k==now,"$tag-$k",ink){if(k!=now)pick(k)}}}

// ---- 검색 결과
@Composable private fun StoreResults(vm:TutorModel,d:StoreData,q:String){
    val found=remember(d,q){d.search(q)};var level by rememberSaveable(q){mutableStateOf("")}
    val by=remember(found){found.groupBy{d.course.getValue(it.course).level}};val rows=if(level.isEmpty())found else by[level].orEmpty()
    Inner(vm,"검색","search:$q"){
        item{StoreSearch(q,d.text("search"),Modifier.padding(16.dp)){if(it!=q){vm.explore.pages.removeAt(vm.explore.pages.lastIndex);vm.page("store-search:$it")}}
            Text("'$q' 책 ${comma(found.size)}권",Modifier.padding(horizontal=16.dp).testTag("found"),fontSize=18.sp,fontWeight=FontWeight.Bold,color=ink)
            if(by.size>1)Box(Modifier.padding(vertical=12.dp)){Filters(listOf("" to "전체 ${found.size}")+d.levels.filter{it.first in by}.map{it.first to "${it.second} ${by[it.first]!!.size}"},level,"in"){level=it}}}
        if(rows.isEmpty())item{Box(Modifier.padding(16.dp)){Empty("그런 책은 못 찾았어요. 낱말을 줄이거나 '중2 쎈'처럼 찾아보세요.")}}
        items(rows.take(300),key={it.id}){Row1(vm,d,it)}
        item{Text("학교 기출과 쌤 과정에서도 '$q' 찾기 ›",Modifier.fillMaxWidth().clickable{vm.search(q)}.testTag("wide-search").padding(16.dp),fontSize=15.sp,fontWeight=FontWeight.SemiBold,color=leaf)}
    }
}

// ---- 책 한 권
@Composable private fun StoreDetail(vm:TutorModel,d:StoreData,b:StoreBook){
    val s=vm.explore.store;val ctx=LocalContext.current;val c=d.course.getValue(b.course);val m=d.mood.getValue(b.mood)
    val pdf=vm.pdfOf(b);var ask by remember{mutableStateOf(false)};var tag by remember{mutableStateOf(false)}
    val pick=rememberBookPicker(vm){s.link(b,it.id);vm.makeMine(it)};val box=b.subject=="box"
    fun buy(){runCatching{ctx.startActivity(Intent(Intent.ACTION_VIEW,Uri.parse(s.shopUrl(b))))}.onFailure{vm.notice="인터넷 앱을 열 수 없어요."}}
    if(ask)AlertDialog({ask=false},title={Heading("가지고 있는 PDF를 이어 주세요")},text={Text("'${b.title}'의 PDF 파일을 고르면, 이 폰 안에서 뿌리부터 다시 쓴 새 책을 만들어요. 내가 산 책의 파일만 써 주세요.")},
        confirmButton={TextButton({ask=false;pick()},Modifier.testTag("link-pick")){Text("PDF 고르기")}},dismissButton={TextButton({ask=false}){Text("나중에")}})
    if(tag)LabelSheet(vm,d,b){tag=false}
    // 서버에서 바로 받을 수 있는 자료
    val ready=d.items[b.id].orEmpty().filter{it.get};var choose by remember{mutableStateOf(false)}
    val getting=s.getting?.takeIf{g->ready.any{it.doc==g.first}}
    fun have(i:StoreItem)=vm.reader.books.any{it.id==s.copies[i.doc]}
    if(choose)Sheet("어떤 자료로 만들까요?",{choose=false}){
        ready.forEach{i->Row(Modifier.fillMaxWidth().clickable{choose=false;vm.makeFrom(b,i)}.testTag("doc-${i.doc}").padding(vertical=12.dp),verticalAlignment=Alignment.CenterVertically){
            Column(Modifier.weight(1f)){Text(i.title,fontSize=15.sp,lineHeight=22.sp,color=ink);Text(i.part,fontSize=13.sp,color=mute)}
            if(have(i))Text("받아 둠",Modifier.padding(start=8.dp),fontSize=13.sp,fontWeight=FontWeight.SemiBold,color=leaf)}}
    }
    Column(Modifier.fillMaxSize().background(Color.White).testTag("store-detail")){
        Row(Modifier.fillMaxWidth().height(56.dp).background(Color(c.color)).padding(horizontal=4.dp),verticalAlignment=Alignment.CenterVertically){
            BackButton(Color.White,"store-back"){vm.back()};Spacer(Modifier.weight(1f))
            Text(c.name,Modifier.clip(CircleShape).clickable{vm.list(Pick(course=c.code))}.testTag("to-course").padding(horizontal=14.dp,vertical=9.dp),fontSize=14.sp,fontWeight=FontWeight.SemiBold,color=Color.White)
        }
        LazyColumn(Modifier.weight(1f).fillMaxWidth().testTag("store-page"),remember{s.scroll.getOrPut("book:${b.id}"){LazyListState()}},contentPadding=PaddingValues(bottom=28.dp)){
            item{Box(Modifier.fillMaxWidth().background(Color(c.color)).padding(top=6.dp,bottom=30.dp),contentAlignment=Alignment.Center){StoreCover(d,b,Modifier.size(158.dp,218.dp).border(1.dp,Color.White.copy(alpha=.35f),RoundedCornerShape(5.dp)),18)}}
            item{Column(Modifier.fillMaxWidth().padding(horizontal=16.dp,vertical=20.dp)){
                Text(b.title,Modifier.semantics{heading()},fontSize=24.sp,lineHeight=33.sp,fontWeight=FontWeight.Bold,color=ink,style=whole)
                Text(b.line.ifEmpty{"${m.nick} · ${m.line}"},Modifier.padding(top=6.dp),fontSize=15.sp,lineHeight=23.sp,color=mute,style=whole)
                Row(Modifier.padding(top=12.dp),horizontalArrangement=Arrangement.spacedBy(6.dp)){if(pdf!=null)Badge("내 PDF 있음",Color(0xFF8A5A12));Badge(d.subject.getValue(b.subject).name,Color(c.color));Badge(m.name,mute);b.edition.split(' ').filter{it.isNotEmpty()}.forEach{Badge(it,mute)}}
            }}
            if(box)item{Column(Modifier.fillMaxWidth().padding(horizontal=16.dp).clip(r16).background(Color(0xFFF1E8DA)).clickable{tag=true}.testTag("label").padding(18.dp)){Text(d.text("label","이 책 정체를 알아요"),fontSize=17.sp,lineHeight=24.sp,fontWeight=FontWeight.Bold,color=ink);Text("이름과 과목을 알려 주면 제자리로 보내 줄게요.",Modifier.padding(top=3.dp),fontSize=14.sp,lineHeight=20.sp,color=Color(0xFF5A4C3B))}}
            item{H("무엇이 들어 있나",d.n(d.size(b)));Column(Modifier.padding(horizontal=16.dp)){d.parts(b).forEach{(part,rows)->PartView(d,part,rows)}}}
            if(pdf!=null)item{Row(Modifier.padding(start=16.dp,end=8.dp,top=20.dp),verticalAlignment=Alignment.CenterVertically){Text("이어 둔 파일: ${pdf.title} (${pdf.pages}쪽)",Modifier.weight(1f),fontSize=14.sp,lineHeight=21.sp,color=ink);TextButton({s.unlink(b)}){Text("연결 풀기",color=mute)}}}
            val near=d.path(Pick(course=c.code),listOf("concept","type","top","past","calc")).filter{it.id!=b.id}
            if(near.isNotEmpty()&&!box)item{H(d.text("path","다음에 뭐 풀지?"));Column{near.take(3).forEach{Row1(vm,d,it)}}}
        }
        HorizontalDivider(color=hair)
        if(vm.notice.isNotEmpty())Text(vm.notice,Modifier.fillMaxWidth().clickable{vm.notice=""}.padding(horizontal=16.dp,vertical=8.dp),fontSize=14.sp,color=mute)
        Row(Modifier.fillMaxWidth().padding(horizontal=12.dp,vertical=10.dp),horizontalArrangement=Arrangement.spacedBy(8.dp),verticalAlignment=Alignment.CenterVertically){
            Heart(vm,b)
            if(!box)Box(Modifier.weight(1f).height(50.dp).clip(RoundedCornerShape(12.dp)).border(1.5.dp,hair,RoundedCornerShape(12.dp)).clickable{buy()}.testTag("buy"),contentAlignment=Alignment.Center){Text("서점에서 찾기",fontSize=15.sp,fontWeight=FontWeight.Bold,color=ink)}
            Box(Modifier.weight(1.2f).height(50.dp).clip(RoundedCornerShape(12.dp)).background(leaf).clickable{when{ready.size>1->choose=true;ready.size==1->vm.makeFrom(b,ready[0]);pdf!=null->vm.makeMine(pdf);else->ask=true}}.testTag("make-mine"),contentAlignment=Alignment.Center){Text(when{getting!=null->"받는 중 ${getting.second}%";ready.size==1&&have(ready[0])->"새 책 열기";ready.isEmpty()&&pdf!=null->"새 책 열기";else->"새 책 만들기"},fontSize=16.sp,fontWeight=FontWeight.Bold,color=Color.White)}
        }
    }
}
@Composable private fun PartView(d:StoreData,part:String,rows:List<Pair<String,Int>>){
    var all by rememberSaveable(part,rows.first().first){mutableStateOf(false)}
    Row(Modifier.fillMaxWidth().padding(vertical=12.dp)){
        Text(part,Modifier.width(92.dp),fontSize=14.sp,lineHeight=21.sp,fontWeight=FontWeight.Bold,color=ink)
        Column(Modifier.weight(1f),verticalArrangement=Arrangement.spacedBy(5.dp)){
            (if(all)rows else rows.take(4)).forEach{(t,n)->Text(t+if(n>1)"  ×$n" else "",fontSize=14.sp,lineHeight=21.sp,color=Color(0xFF3B4650))}
            if(!all&&rows.size>4)Text("${d.n(rows.size-4)} 더 보기",Modifier.clickable{all=true}.padding(vertical=4.dp),fontSize=14.sp,fontWeight=FontWeight.SemiBold,color=leaf)}
    }
    HorizontalDivider(color=hair)
}
/** 정체불명 책의 이름과 과정을 적어 SQL로 보낸다 */
@OptIn(ExperimentalMaterial3Api::class,ExperimentalLayoutApi::class)
@Composable private fun LabelSheet(vm:TutorModel,d:StoreData,b:StoreBook,close:()->Unit){
    var name by remember{mutableStateOf("")};var level by remember{mutableStateOf("")};var course by remember{mutableStateOf("")};var subject by remember{mutableStateOf("")};var say by remember{mutableStateOf("")};var busy by remember{mutableStateOf(false)}
    ModalBottomSheet(close,containerColor=Color.White){Column(Modifier.fillMaxWidth().verticalScroll(rememberScrollState()).padding(horizontal=16.dp).padding(bottom=28.dp),verticalArrangement=Arrangement.spacedBy(12.dp)){
        Text("이 책의 정체는",fontSize=20.sp,lineHeight=28.sp,fontWeight=FontWeight.Bold,color=ink)
        OutlinedTextField(name,{name=it.take(80)},Modifier.fillMaxWidth().testTag("label-name"),label={Text("책 이름")},singleLine=true)
        Text("과목",fontSize=14.sp,fontWeight=FontWeight.Bold,color=ink)
        FlowRow(horizontalArrangement=Arrangement.spacedBy(7.dp),verticalArrangement=Arrangement.spacedBy(7.dp)){d.subjects.filter{it.code!="box"}.forEach{x->Chip(x.name,subject==x.code,"label-s-${x.code}",ink){subject=x.code}}}
        Text("과정",fontSize=14.sp,fontWeight=FontWeight.Bold,color=ink)
        FlowRow(horizontalArrangement=Arrangement.spacedBy(7.dp),verticalArrangement=Arrangement.spacedBy(7.dp)){d.levels.forEach{(k,t)->Chip(t,level==k,"label-l-$k",leaf){level=k;course=""}}}
        if(level.isNotEmpty())FlowRow(horizontalArrangement=Arrangement.spacedBy(7.dp),verticalArrangement=Arrangement.spacedBy(7.dp)){d.coursesOf(level).filter{it.code!="xbox"}.forEach{x->Chip(x.short,course==x.code,"label-c-${x.code}",ink){course=x.code}}}
        if(say.isNotEmpty())Text(say,fontSize=14.sp,lineHeight=20.sp,color=Color(0xFFB5483A))
        Button({busy=true;vm.explore.store.label(b,name.trim(),subject,course){busy=false;say=it;if(it.isEmpty()){close();vm.back();vm.notice="이름표를 보냈어요. 확인이 끝나면 책방에 반영돼요."}}},Modifier.fillMaxWidth().height(50.dp).testTag("label-go"),enabled=!busy&&name.isNotBlank()&&subject.isNotEmpty()&&course.isNotEmpty(),shape=RoundedCornerShape(12.dp),colors=ButtonDefaults.buttonColors(leaf)){Text(if(busy)"보내는 중" else "제자리로 보내기",fontSize=16.sp,fontWeight=FontWeight.Bold)}
    }}
}
