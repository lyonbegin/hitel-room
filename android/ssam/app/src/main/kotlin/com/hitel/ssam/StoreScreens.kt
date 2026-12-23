package com.hitel.ssam

// 쌤 책방: 머리(이름·검색·찜) → 메뉴 → 큰 배너 → 바로가기 → 넘겨 보는 책 → 새 책 → 분야별 1위 → 순위 → 분야
import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.*
import androidx.compose.foundation.pager.*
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
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.*
import androidx.compose.ui.semantics.*
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.*
import androidx.compose.ui.unit.*
import kotlin.math.absoluteValue

private val leaf=Color(0xFF00836C)
private val leafSoft=Color(0xFFE9F4F1)
private val night=Color(0xFF16324F)
private val mute=Color(0xFF5E6873)
private val hair=Color(0xFFE6EAEC)
/** 낱말 중간에서 줄이 바뀌지 않게 한다 */
private val whole=androidx.compose.ui.text.TextStyle(lineBreak=LineBreak(LineBreak.Strategy.Simple,LineBreak.Strictness.Normal,LineBreak.WordBreak.Phrase))
private val round14=RoundedCornerShape(14.dp)

// ---- 표지: 받은 자료에 표지 그림이 없어서 제목과 분야로 직접 그린다
private val inks=listOf(0xFF1F5C8A to 0xFFF2C14E,0xFF00705E to 0xFFF7E3A1,0xFFB5483A to 0xFFFBE4D5,0xFF4B4A8F to 0xFFBFE3DC,0xFF8A5A12 to 0xFFFFF1CC,0xFF2C6E49 to 0xFFFEC89A,0xFF8C2F5A to 0xFFFAD4E2,0xFF33415C to 0xFF9AD1D4)
@Composable internal fun StoreCover(b:StoreBook,modifier:Modifier,size:Int=13){
    val (back,mark)=inks[(b.publisher+b.title.take(4)).hashCode().absoluteValue%inks.size].let{Color(it.first) to Color(it.second)}
    val kind=b.title.hashCode().absoluteValue%4
    Column(modifier.shadow(3.dp,RoundedCornerShape(4.dp)).clip(RoundedCornerShape(4.dp)).background(back).drawBehind{
        val w=this.size.width;val h=this.size.height
        when(kind){
            0->{drawCircle(mark,w*.42f,Offset(w*.8f,h*.78f));drawCircle(back,w*.2f,Offset(w*.8f,h*.78f))}
            1->for(i in 0 until 4)drawRect(mark.copy(alpha=.9f-i*.2f),Offset(w*.12f*i,h*(.62f+i*.09f)),Size(w,h*.05f))
            2->drawPath(Path().apply{moveTo(0f,h);lineTo(w*.45f,h*.58f);lineTo(w*.7f,h*.76f);lineTo(w,h*.52f);lineTo(w,h);close()},mark)
            else->for(i in 0..2)drawCircle(mark,w*(.5f-i*.14f),Offset(w*.2f,h*.9f),style=Stroke(w*.045f))
        }
        drawRect(Color.Black.copy(alpha=.14f),Offset.Zero,Size(w*.035f,h))
    }.padding(start=(size*.75f).dp,end=(size*.5f).dp,top=(size*.8f).dp,bottom=(size*.4f).dp)){
        Text(b.title,color=Color.White,fontSize=size.sp,lineHeight=(size*1.32f).sp,fontWeight=FontWeight.Bold,maxLines=4,overflow=TextOverflow.Ellipsis,style=whole)
        Spacer(Modifier.weight(1f))
        if(size>=11)Text(b.publisher,Modifier.background(back.copy(alpha=.82f),RoundedCornerShape(3.dp)).padding(horizontal=3.dp),color=Color.White,fontSize=(size*.68f).coerceAtLeast(9f).sp,maxLines=1,overflow=TextOverflow.Ellipsis)
    }
}

// ---- 공통 부품
@Composable private fun H(text:String,more:String="",go:()->Unit={}){
    Row(Modifier.fillMaxWidth().padding(start=16.dp,end=8.dp,top=34.dp,bottom=12.dp),verticalAlignment=Alignment.CenterVertically){
        Text(text,Modifier.weight(1f).semantics{heading()},fontSize=21.sp,lineHeight=29.sp,fontWeight=FontWeight.Bold,color=ink)
        if(more.isNotEmpty())Text(more,Modifier.clip(CircleShape).clickable(onClick=go).padding(horizontal=10.dp,vertical=8.dp),fontSize=14.sp,color=mute,fontWeight=FontWeight.Medium)
    }
}
@Composable private fun Tabs(items:List<Pair<String,String>>,now:String,tag:String,modifier:Modifier=Modifier,pick:(String)->Unit){
    Row(modifier.fillMaxWidth().horizontalScroll(rememberScrollState()).padding(horizontal=10.dp)){items.forEach{(k,s)->
        val on=k==now
        Column(Modifier.clickable{pick(k)}.testTag("$tag-$k").semantics{selected=on}.padding(horizontal=10.dp,vertical=6.dp),horizontalAlignment=Alignment.CenterHorizontally){
            Box(Modifier.size(5.dp).background(if(on)leaf else Color.Transparent,CircleShape));Spacer(Modifier.height(4.dp))
            Text(s,fontSize=15.sp,lineHeight=22.sp,fontWeight=if(on)FontWeight.Bold else FontWeight.Medium,color=if(on)leaf else mute)}
    }}
}
@Composable private fun Heart(vm:TutorModel,b:StoreBook,modifier:Modifier=Modifier){
    val s=vm.explore.store;val on=b.key in s.likes
    Box(modifier.size(42.dp).clip(CircleShape).border(1.dp,hair,CircleShape).clickable{s.like(b)}.testTag("like${b.id}").semantics{contentDescription=if(on)"찜 취소" else "찜하기"},contentAlignment=Alignment.Center){
        Icon(if(on)Icons.Filled.Favorite else Icons.Outlined.FavoriteBorder,null,Modifier.size(20.dp),tint=if(on)Color(0xFFD64550) else mute)}
}
@Composable private fun Badge(text:String,color:Color=leaf){Text(text,Modifier.background(color.copy(alpha=.11f),RoundedCornerShape(5.dp)).padding(horizontal=7.dp,vertical=2.dp),fontSize=12.sp,lineHeight=17.sp,fontWeight=FontWeight.SemiBold,color=color)}
/** 표지 아래 제목이 붙는 세로 칸 */
@Composable private fun Upright(vm:TutorModel,b:StoreBook,width:Dp=128.dp,label:String=""){
    Column(Modifier.width(width).clickable{vm.storeGo("book:${b.id}")}.testTag("sbook")){
        StoreCover(b,Modifier.size(width,width*1.42f),if(width>120.dp)14 else 12);Spacer(Modifier.height(10.dp))
        if(label.isNotEmpty()){Badge(label);Spacer(Modifier.height(5.dp))}
        Text(b.title,fontSize=15.sp,lineHeight=21.sp,fontWeight=FontWeight.SemiBold,color=ink,maxLines=2,overflow=TextOverflow.Ellipsis,style=whole)
        Text(b.by,Modifier.padding(top=2.dp),fontSize=13.sp,lineHeight=19.sp,color=mute,maxLines=1,overflow=TextOverflow.Ellipsis)
    }
}
/** 순위 목록의 한 줄 */
@Composable private fun Row1(vm:TutorModel,b:StoreBook,rank:Int=0,note:String=""){
    Row(Modifier.fillMaxWidth().clickable{vm.storeGo("book:${b.id}")}.testTag("srow").padding(horizontal=16.dp,vertical=14.dp),verticalAlignment=Alignment.CenterVertically){
        StoreCover(b,Modifier.size(66.dp,94.dp),9);Spacer(Modifier.width(14.dp))
        Column(Modifier.weight(1f),verticalArrangement=Arrangement.spacedBy(3.dp)){
            Row(horizontalArrangement=Arrangement.spacedBy(6.dp),verticalAlignment=Alignment.CenterVertically){
                if(rank>0)Box(Modifier.widthIn(min=24.dp).background(if(rank<=3)leaf else Color(0xFF7B858D),RoundedCornerShape(5.dp)).padding(horizontal=6.dp,vertical=2.dp),contentAlignment=Alignment.Center){Text("$rank",color=Color.White,fontSize=13.sp,lineHeight=18.sp,fontWeight=FontWeight.Bold)}
                if(vm.pdfOf(b)!=null)Badge("내 PDF 있음")
                if(!vm.explore.store.data.out(b))Badge("나올 책",Color(0xFF8A5A12))
            }
            Text(b.title,fontSize=16.sp,lineHeight=22.sp,fontWeight=FontWeight.SemiBold,color=ink,maxLines=2,overflow=TextOverflow.Ellipsis,style=whole)
            Text(b.by,fontSize=13.sp,lineHeight=19.sp,color=mute,maxLines=1,overflow=TextOverflow.Ellipsis)
            Text(note.ifEmpty{b.day},fontSize=12.sp,lineHeight=17.sp,color=Color(0xFF7A848C))
        }
        Spacer(Modifier.width(8.dp));Heart(vm,b)
    }
    HorizontalDivider(Modifier.padding(horizontal=16.dp),color=hair)
}
/** 구역 사이의 띠 배너 */
@Composable private fun Band(big:String,note:String,back:Color,mark:Color,tag:String,go:()->Unit){
    Box(Modifier.fillMaxWidth().padding(start=16.dp,end=16.dp,top=32.dp).height(108.dp).clip(round14).background(back).drawBehind{
        val w=size.width;val h=size.height
        rotate(-14f,Offset(w*.85f,h*.6f)){drawRoundRect(mark,Offset(w*.76f,h*.16f),Size(w*.2f,h*1.1f),CornerRadius(10f));drawRect(Color.White.copy(alpha=.6f),Offset(w*.8f,h*.32f),Size(w*.11f,h*.05f));drawRect(Color.White.copy(alpha=.6f),Offset(w*.8f,h*.45f),Size(w*.08f,h*.05f))}
    }.clickable(onClick=go).testTag(tag).padding(start=20.dp,end=108.dp),contentAlignment=Alignment.CenterStart){
        Column{Text(big,fontSize=17.sp,lineHeight=24.sp,fontWeight=FontWeight.Bold,color=ink);Text(note,Modifier.padding(top=3.dp),fontSize=13.sp,lineHeight=19.sp,color=Color(0xFF46525C))}
    }
}
@Composable private fun StoreSearch(initial:String,modifier:Modifier=Modifier,go:(String)->Unit){
    var q by remember(initial){mutableStateOf(initial)}
    val keyboard=LocalSoftwareKeyboardController.current
    fun run(){if(q.isNotBlank()){keyboard?.hide();go(q.trim())}}
    BasicTextField(q,{q=it.take(60)},modifier.testTag("store-query"),singleLine=true,textStyle=androidx.compose.ui.text.TextStyle(fontSize=16.sp,color=ink),keyboardOptions=KeyboardOptions(imeAction=ImeAction.Search),keyboardActions=KeyboardActions(onSearch={run()}),decorationBox={inner->
        Row(Modifier.fillMaxWidth().height(48.dp).border(1.5.dp,leaf,CircleShape).padding(start=18.dp,end=4.dp),verticalAlignment=Alignment.CenterVertically){
            Box(Modifier.weight(1f),contentAlignment=Alignment.CenterStart){if(q.isEmpty())Text("제목, 지은이, 출판사, ISBN",fontSize=15.sp,color=Color(0xFF7A848C),maxLines=1);inner()}
            IconButton({run()},Modifier.testTag("store-search")){Icon(Icons.Outlined.Search,"검색",tint=leaf)}
        }})
}
/** 안쪽 화면의 머리 */
@Composable private fun Inner(vm:TutorModel,title:String,name:String,content:LazyListScope.()->Unit){
    val s=vm.explore.store;val list=remember(name){s.scroll.getOrPut(name){LazyListState()}}
    Column(Modifier.fillMaxSize().background(Color.White)){
        Row(Modifier.fillMaxWidth().height(56.dp).padding(horizontal=4.dp),verticalAlignment=Alignment.CenterVertically){
            IconButton({vm.back()},Modifier.testTag("store-back")){Icon(Icons.Outlined.ChevronLeft,"뒤로",tint=ink)}
            Text(title,Modifier.weight(1f),fontSize=18.sp,fontWeight=FontWeight.Bold,color=ink,maxLines=1,overflow=TextOverflow.Ellipsis,textAlign=TextAlign.Center)
            Bag(vm)
        }
        HorizontalDivider(color=hair)
        LazyColumn(Modifier.weight(1f).fillMaxWidth().testTag("store-page"),list,contentPadding=PaddingValues(bottom=36.dp),content=content)
    }
}
@Composable private fun Bag(vm:TutorModel){
    val n=vm.explore.store.likes.size
    Box(Modifier.size(48.dp).clip(CircleShape).clickable{vm.page("store-likes")}.testTag("store-bag").semantics{contentDescription="찜한 책 ${n}권"},contentAlignment=Alignment.Center){
        Icon(Icons.Outlined.FavoriteBorder,null,Modifier.size(25.dp),tint=ink)
        if(n>0)Text("$n",Modifier.align(Alignment.TopEnd).padding(5.dp).background(leaf,CircleShape).padding(horizontal=5.dp),color=Color.White,fontSize=10.sp,lineHeight=15.sp,fontWeight=FontWeight.Bold)
    }
}

// ---- 화면 고르기
@Composable internal fun StoreScreens(vm:TutorModel,page:String){
    val d=vm.explore.store.data
    when{
        page=="store-best"->StoreBest(vm,d)
        page=="store-new"->StoreNew(vm,d)
        page=="store-all"->StoreAll(vm,d)
        page=="store-pick"->StorePick(vm,d)
        page=="store-how"->StoreHow(vm)
        page=="store-likes"->Inner(vm,"찜한 책",page){
            val rows=d.books.filter{it.key in vm.explore.store.likes}
            if(rows.isEmpty())item{Box(Modifier.padding(16.dp)){Empty("아직 찜한 책이 없어요. 마음에 드는 책의 하트를 눌러 보세요.")}}
            items(rows,key={it.id}){Row1(vm,it)}
        }
        page.startsWith("store-search:")->StoreResults(vm,d,page.substringAfter(':'))
        page.startsWith("store-cat:")->d.cats[page.substringAfter(':')]?.let{StoreCategory(vm,d,it)}?:StoreHome(vm,d)
        page.startsWith("store-book:")->page.substringAfter(':').toIntOrNull()?.let(d.books::getOrNull)?.let{StoreDetail(vm,d,it)}?:StoreHome(vm,d)
        else->StoreHome(vm,d)
    }
}

// ---- 책방 홈
@Composable private fun StoreHome(vm:TutorModel,d:StoreData){
    val s=vm.explore.store;val list=remember{s.scroll.getOrPut("home"){LazyListState()}}
    val groups=d.groups;val study=groups.first()
    Column(Modifier.fillMaxSize().background(Color.White).testTag("store")){
        Row(Modifier.fillMaxWidth().height(56.dp).padding(start=4.dp,end=4.dp),verticalAlignment=Alignment.CenterVertically){
            IconButton({vm.back()},Modifier.testTag("back")){Icon(Icons.Outlined.ChevronLeft,"뒤로",tint=ink)}
            Text(d.name,fontSize=22.sp,fontWeight=FontWeight.ExtraBold,color=leaf,letterSpacing=(-.5).sp)
            Spacer(Modifier.width(10.dp))
            Row(Modifier.weight(1f).horizontalScroll(rememberScrollState()),horizontalArrangement=Arrangement.spacedBy(6.dp)){
                for((t,c,go) in listOf(Triple("나만의 책",night,"my-books"),Triple("학교 기출",Color(0xFF3D6FB6),"school"),Triple("쌤 과정",Color(0xFF6A5AAE),"academies")))
                    Text(t,Modifier.clip(RoundedCornerShape(topStart=4.dp,topEnd=14.dp,bottomEnd=4.dp,bottomStart=14.dp)).background(c).clickable{vm.page(go)}.testTag("side-$go").padding(horizontal=12.dp,vertical=7.dp),fontSize=12.sp,lineHeight=17.sp,color=Color.White,fontWeight=FontWeight.SemiBold,maxLines=1)
            }
            Bag(vm)
            IconButton({vm.explore.menu=true}){Icon(Icons.Outlined.Menu,"전체 메뉴",tint=ink)}
        }
        StoreSearch("",Modifier.padding(horizontal=16.dp)){vm.page("store-search:$it")}
        Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()).padding(horizontal=8.dp)){d.menu.forEach{(k,t)->Text(t,Modifier.clickable{vm.storeGo(k)}.testTag("menu-$k").padding(horizontal=10.dp,vertical=13.dp),fontSize=16.sp,fontWeight=FontWeight.SemiBold,color=ink)}}
        LazyColumn(Modifier.weight(1f).fillMaxWidth().testTag("store-page"),list,contentPadding=PaddingValues(bottom=40.dp)){
            item{Hero(vm,d)}
            item{Shortcuts(vm)}
            item{H("오늘 만나 볼 문제집","더보기 ›"){vm.storeGo("cat:${study.code}")};Flip(vm,d.of(study).take(9))}
            item{Band("산 문제집이 PDF로 있나요?","뿌리부터 다시 쓴 나만의 책으로 만들어요",Color(0xFFFCEBCB),Color(0xFFD98A2B),"band-make"){vm.storeGo("make")}}
            item{PickCard(vm,d)}
            item{
                val pick=groups.find{it.code==s.tab}?:study
                H("새로 나온 책","더보기 ›"){vm.storeGo("new")}
                Tabs(groups.take(9).map{it.code to it.name},pick.code,"fresh"){s.tab=it}
                Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()).padding(horizontal=16.dp,vertical=12.dp),horizontalArrangement=Arrangement.spacedBy(14.dp)){d.fresh(pick,10).forEach{Upright(vm,it,label=it.day.drop(5).trimStart('0').replace(".0",".")+" 출간")}}
            }
            item{Band("중간·기말, 우리 학교 기출부터","학교와 학년에 맞는 시험 자료를 찾아요",Color(0xFFE2ECFA),Color(0xFF3D6FB6),"band-school"){vm.page("school")}}
            item{
                H("분야마다 첫 번째 책","분야 전체 ›"){vm.storeGo("all")}
                Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()).padding(horizontal=16.dp),horizontalArrangement=Arrangement.spacedBy(14.dp)){groups.filter{it.ranked}.take(12).mapNotNull{g->d.of(g).firstOrNull()?.let{g to it}}.distinctBy{it.second.id}.forEach{(g,b)->Upright(vm,b,112.dp,g.name)}}
            }
            item{Ranking(vm,d)}
            val soon=d.soon()
            if(soon.isNotEmpty())item{H("곧 나올 책");Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()).padding(horizontal=16.dp),horizontalArrangement=Arrangement.spacedBy(14.dp)){soon.forEach{Upright(vm,it,112.dp,it.day.drop(2)+" 예정")}}}
            item{H("분야 둘러보기","전체 ›"){vm.storeGo("all")};GroupGrid(vm,groups.take(8))}
            item{Text("책 목록과 순위: ${d.asof.chunked(2).let{"${it[0]}${it[1]}.${it[2]}.${it[3]}"}} 기준",Modifier.padding(start=16.dp,end=16.dp,top=28.dp),fontSize=12.sp,color=Color(0xFF7A848C))}
        }
    }
}
@Composable private fun Hero(vm:TutorModel,d:StoreData){
    if(d.hero.isEmpty())return
    val pager=rememberPagerState{d.hero.size}
    val skins=listOf(Triple(night,Color(0xFFF2C14E),Color(0xFFE8604C)),Triple(Color(0xFF00705E),Color(0xFFF7E3A1),Color(0xFFF29E4C)),Triple(Color(0xFF7A3B52),Color(0xFFFAD4E2),Color(0xFFF2C14E)))
    Box(Modifier.fillMaxWidth().padding(horizontal=16.dp)){
        HorizontalPager(pager,Modifier.fillMaxWidth().testTag("hero"),pageSpacing=12.dp){n->
            val h=d.hero[n];val (back,a,b)=skins[n%skins.size]
            Column(Modifier.fillMaxWidth().height(286.dp).clip(RoundedCornerShape(18.dp)).background(back).drawBehind{
                val w=size.width;val t=size.height
                // 펼친 책과, 그 위로 떠오르는 도형들
                val x=w*.72f;val y=t*.24f;val s=w*.165f
                fun leaf(d:Float,c:Color)=drawPath(Path().apply{moveTo(x,y+s*.55f);cubicTo(x+d*s*.5f,y+s*.2f,x+d*s*.9f,y+s*.3f,x+d*s*1.25f,y+s*.42f);lineTo(x+d*s*1.25f,y+s*1.15f);cubicTo(x+d*s*.9f,y+s*1.02f,x+d*s*.5f,y+s*.95f,x,y+s*1.3f);close()},c)
                drawCircle(a.copy(alpha=.18f),s*1.9f,Offset(x,y+s*.4f));leaf(-1f,Color.White);leaf(1f,Color(0xFFF1EDE4))
                for(i in 0..2){drawLine(back.copy(alpha=.25f),Offset(x-s*1.05f,y+s*(.6f+i*.16f)),Offset(x-s*.25f,y+s*(.68f+i*.16f)),4f);drawLine(back.copy(alpha=.25f),Offset(x+s*.25f,y+s*(.68f+i*.16f)),Offset(x+s*1.05f,y+s*(.6f+i*.16f)),4f)}
                drawRect(a,Offset(x-s*.95f,y-s*.75f),Size(s*.55f,s*.55f));drawRect(b,Offset(x-s*.4f,y-s*.75f),Size(s*.2f,s*.55f));drawRect(b,Offset(x-s*.95f,y-s*.2f),Size(s*.55f,s*.2f))
                drawCircle(a,s*.24f,Offset(x+s*.75f,y-s*.35f));drawPath(Path().apply{moveTo(x+s*.1f,y+s*.12f);lineTo(x+s*.1f,y-s*.42f);lineTo(x+s*.52f,y+s*.12f);close()},b)
            }.clickable{vm.storeGo(h.go)}.padding(22.dp)){
                Spacer(Modifier.weight(1f))
                Text(h.small+"\n"+h.big,color=Color.White,fontSize=26.sp,lineHeight=35.sp,fontWeight=FontWeight.Bold)
                Text(h.note,Modifier.padding(top=6.dp,end=50.dp),color=Color.White.copy(alpha=.88f),fontSize=14.sp,lineHeight=20.sp)
            }
        }
        Text("${pager.currentPage+1} / ${d.hero.size}",Modifier.align(Alignment.BottomEnd).padding(16.dp).background(Color.Black.copy(alpha=.35f),CircleShape).padding(horizontal=10.dp,vertical=4.dp),color=Color.White,fontSize=12.sp)
    }
}
@Composable private fun Shortcuts(vm:TutorModel){
    val pick=rememberBookPicker(vm){vm.openBook(BookCard(it.id,1))}
    Row(Modifier.fillMaxWidth().padding(start=8.dp,end=8.dp,top=20.dp)){
        listOf<Triple<ImageVector,String,()->Unit>>(Triple(Icons.Outlined.EmojiEvents,"많이 찾는 책"){vm.storeGo("best")},Triple(Icons.Outlined.GridView,"분야"){vm.storeGo("all")},Triple(Icons.Outlined.NoteAdd,"내 PDF 넣기"){pick()},Triple(Icons.Outlined.AutoStories,"나만의 책"){vm.storeGo("mine")},Triple(Icons.Outlined.FavoriteBorder,"찜한 책"){vm.page("store-likes")}).forEach{(i,t,go)->
            Column(Modifier.weight(1f).clip(round14).clickable(onClick=go).padding(vertical=8.dp),horizontalAlignment=Alignment.CenterHorizontally){Icon(i,null,Modifier.size(27.dp),tint=ink);Spacer(Modifier.height(7.dp));Text(t,fontSize=12.sp,lineHeight=16.sp,color=ink,textAlign=TextAlign.Center,maxLines=1)}
        }
    }
}
/** 가운데 책이 크게 보이는 넘겨 보기 */
@Composable private fun Flip(vm:TutorModel,rows:List<StoreBook>){
    if(rows.isEmpty())return
    val pager=rememberPagerState(minOf(1,rows.lastIndex)){rows.size}
    BoxWithConstraints(Modifier.fillMaxWidth()){
        val w=168.dp;val side=(maxWidth-w)/2
        HorizontalPager(pager,contentPadding=PaddingValues(horizontal=side),pageSpacing=14.dp,modifier=Modifier.fillMaxWidth().testTag("flip")){n->
            val off=((pager.currentPage-n)+pager.currentPageOffsetFraction).absoluteValue.coerceIn(0f,1f)
            StoreCover(rows[n],Modifier.graphicsLayer{val k=1f-off*.18f;scaleX=k;scaleY=k;alpha=1f-off*.35f}.size(w,238.dp).clickable{vm.storeGo("book:${rows[n].id}")},17)
        }
    }
    val b=rows[pager.currentPage]
    Column(Modifier.fillMaxWidth().padding(horizontal=32.dp).padding(top=16.dp),horizontalAlignment=Alignment.CenterHorizontally){
        Text(b.title,fontSize=17.sp,lineHeight=24.sp,fontWeight=FontWeight.Bold,color=ink,textAlign=TextAlign.Center,maxLines=2,overflow=TextOverflow.Ellipsis,style=whole)
        Text(b.by,Modifier.padding(top=3.dp),fontSize=14.sp,lineHeight=20.sp,color=mute,maxLines=1,overflow=TextOverflow.Ellipsis)
        Row(Modifier.padding(top=12.dp),horizontalArrangement=Arrangement.spacedBy(6.dp)){repeat(rows.size){Box(Modifier.size(if(it==pager.currentPage)18.dp else 6.dp,6.dp).background(if(it==pager.currentPage)leaf else hair,CircleShape))}}
    }
}
@Composable private fun PickCard(vm:TutorModel,d:StoreData){
    val p=vm.profile
    H("쌤 추천","더보기 ›"){vm.storeGo("pick")}
    Column(Modifier.fillMaxWidth().padding(horizontal=16.dp).clip(round14).background(leafSoft).clickable{if(p==null)vm.explore.profileSheet=true else vm.storeGo("pick")}.testTag("pick-card").padding(20.dp)){
        Text(if(p==null)"학교와 학년만 알려 주세요" else "${p.school} ${p.grade}학년",fontSize=13.sp,color=leaf,fontWeight=FontWeight.SemiBold)
        Text(if(p==null)"나에게 맞는 책장을 골라 드릴게요" else "지금 학년에 맞는 책을 모았어요",Modifier.padding(top=4.dp),fontSize=19.sp,lineHeight=27.sp,fontWeight=FontWeight.Bold,color=ink)
        Text(if(p==null)"설정하기 ›" else "추천 책 보기 ›",Modifier.padding(top=12.dp),fontSize=14.sp,color=leaf,fontWeight=FontWeight.Bold)
    }
}
@Composable private fun Ranking(vm:TutorModel,d:StoreData){
    val groups=d.groups.filter{it.ranked};var now by rememberSaveable{mutableStateOf(groups.first().code)};var open by rememberSaveable(now){mutableStateOf(false)}
    val g=groups.find{it.code==now}?:groups.first()
    H("많이 찾는 책","전체 순위 ›"){vm.storeGo("best")}
    Tabs(groups.take(10).map{it.code to it.name},g.code,"rank"){now=it}
    Column(Modifier.padding(top=6.dp)){d.of(g).take(if(open)10 else 5).forEachIndexed{i,b->Row1(vm,b,i+1)}}
    if(!open&&g.list.size>5)Row(Modifier.fillMaxWidth().clickable{open=true}.padding(14.dp),horizontalArrangement=Arrangement.Center,verticalAlignment=Alignment.CenterVertically){Text("10위까지 보기",fontSize=14.sp,color=ink,fontWeight=FontWeight.Medium);Icon(Icons.Outlined.ExpandMore,null,tint=mute)}
}
private val signs=mapOf("25" to Icons.Outlined.School,"39" to Icons.Outlined.Backpack,"27" to Icons.Outlined.Translate,"31" to Icons.Outlined.WorkOutline,"38" to Icons.Outlined.EmojiPeople,"42" to Icons.Outlined.ChildCare,"41" to Icons.Outlined.Toys,"29" to Icons.Outlined.Science,"33" to Icons.Outlined.Computer,"26" to Icons.Outlined.Engineering,"05" to Icons.Outlined.Psychology,"19" to Icons.Outlined.AccountBalance,"01" to Icons.Outlined.AutoStories,"03" to Icons.Outlined.Create,"13" to Icons.Outlined.TrendingUp,"15" to Icons.Outlined.Lightbulb,"17" to Icons.Outlined.Gavel,"23" to Icons.Outlined.Palette,"21" to Icons.Outlined.SelfImprovement,"07" to Icons.Outlined.Home,"08" to Icons.Outlined.Restaurant,"09" to Icons.Outlined.MonitorHeart,"11" to Icons.Outlined.SportsTennis,"32" to Icons.Outlined.Flight,"35" to Icons.Outlined.Newspaper,"47" to Icons.Outlined.TagFaces)
@Composable private fun GroupGrid(vm:TutorModel,groups:List<StoreCat>){
    Column(Modifier.padding(horizontal=16.dp),verticalArrangement=Arrangement.spacedBy(10.dp)){groups.chunked(2).forEach{pair->Row(horizontalArrangement=Arrangement.spacedBy(10.dp)){
        pair.forEach{g->Row(Modifier.weight(1f).height(66.dp).clip(round14).background(Color(0xFFF5F7F8)).clickable{vm.storeGo("cat:${g.code}")}.testTag("group-${g.code}").padding(horizontal=14.dp),verticalAlignment=Alignment.CenterVertically){
            Icon(signs[g.code]?:Icons.Outlined.MenuBook,null,Modifier.size(24.dp),tint=leaf);Spacer(Modifier.width(11.dp))
            Column{Text(g.name,fontSize=15.sp,lineHeight=20.sp,fontWeight=FontWeight.Bold,color=ink,maxLines=1,overflow=TextOverflow.Ellipsis);Text("${comma(g.list.size+g.more.size)}권",fontSize=12.sp,lineHeight=17.sp,color=mute)}
        }}
        if(pair.size==1)Spacer(Modifier.weight(1f))
    }}}
}

// ---- 순위, 새 책, 분야 전체, 추천
@Composable private fun StoreBest(vm:TutorModel,d:StoreData){
    val groups=d.groups.filter{it.ranked};var now by rememberSaveable{mutableStateOf(groups.first().code)};val g=groups.find{it.code==now}?:groups.first()
    Inner(vm,"많이 찾는 책","best"){
        item{Tabs(groups.map{it.code to it.name},g.code,"best",Modifier.padding(vertical=8.dp)){now=it};HorizontalDivider(color=hair)}
        itemsIndexed(d.of(g),key={_,b->"${g.code}-${b.id}"}){i,b->Row1(vm,b,i+1)}
    }
}
@Composable private fun StoreNew(vm:TutorModel,d:StoreData){
    var now by rememberSaveable{mutableStateOf(vm.explore.store.tab.ifEmpty{d.groups.first().code})};val g=d.groups.find{it.code==now}?:d.groups.first()
    Inner(vm,"새로 나온 책","new"){
        item{Tabs(d.groups.map{it.code to it.name},g.code,"new",Modifier.padding(vertical=8.dp)){now=it};HorizontalDivider(color=hair)}
        items(d.fresh(g,40),key={"${g.code}-${it.id}"}){Row1(vm,it,note=it.day+" 출간")}
    }
}
@OptIn(ExperimentalLayoutApi::class)
@Composable private fun StoreAll(vm:TutorModel,d:StoreData)=Inner(vm,"분야 전체","all"){
    items(d.groups,key={it.code}){g->
        var open by rememberSaveable(g.code){mutableStateOf(g.code==d.groups.first().code)};val subs=remember(g){d.subs(g.code)}
        Row(Modifier.fillMaxWidth().clickable{if(subs.isEmpty())vm.storeGo("cat:${g.code}") else open=!open}.testTag("all-${g.code}").padding(horizontal=16.dp,vertical=17.dp),verticalAlignment=Alignment.CenterVertically){
            Icon(signs[g.code]?:Icons.Outlined.MenuBook,null,Modifier.size(24.dp),tint=leaf);Spacer(Modifier.width(13.dp))
            Text(g.name,Modifier.weight(1f),fontSize=17.sp,fontWeight=FontWeight.Bold,color=ink);Text("${comma(g.list.size+g.more.size)}권",fontSize=13.sp,color=mute)
            Icon(if(subs.isEmpty())Icons.Outlined.ChevronRight else if(open)Icons.Outlined.ExpandLess else Icons.Outlined.ExpandMore,null,tint=mute)
        }
        if(open&&subs.isNotEmpty())FlowRow(Modifier.fillMaxWidth().background(Color(0xFFF5F7F8)).padding(14.dp),horizontalArrangement=Arrangement.spacedBy(8.dp),verticalArrangement=Arrangement.spacedBy(8.dp)){
            (listOf(g.code to "${g.name} 모두")+subs.map{it.code to it.name}).forEach{(k,t)->Text(t,Modifier.clip(CircleShape).background(Color.White).border(1.dp,hair,CircleShape).clickable{vm.storeGo("cat:$k")}.testTag("cat-$k").padding(horizontal=14.dp,vertical=9.dp),fontSize=14.sp,color=ink)}
        }
        HorizontalDivider(color=hair)
    }
}
@Composable private fun StorePick(vm:TutorModel,d:StoreData){
    val p=vm.profile
    // 학년에 맞는 분류를 이름으로 고른다
    val cats=remember(p,d){
        val all=d.subs(d.groups.first().code)
        val want=when(p?.level){"초"->listOf<StoreCat>();"중"->all.filter{it.name.startsWith("중")||"예비 중" in it.name||"EBS 중" in it.name};"고"->all.filter{it.name.startsWith("고")||"EBS 고" in it.name||"어휘" in it.name||"논술" in it.name};else->all}
        (if(p?.level=="초")d.groups.filter{it.name.startsWith("초등")||it.name=="어린이"} else want).ifEmpty{listOf(d.groups.first())}.take(6)
    }
    Inner(vm,"쌤 추천","pick"){
        item{Column(Modifier.fillMaxWidth().padding(16.dp).clip(round14).background(leafSoft).padding(18.dp)){
            Text(if(p==null)"학교와 학년을 정하면 더 잘 맞는 책을 보여 드려요." else "${p.school} ${p.grade}학년에 맞춰 골랐어요.",fontSize=16.sp,lineHeight=23.sp,fontWeight=FontWeight.Bold,color=ink)
            Text(if(p==null)"설정하기 ›" else "바꾸기 ›",Modifier.clickable{vm.explore.profileSheet=true}.padding(top=10.dp,bottom=4.dp),fontSize=14.sp,color=leaf,fontWeight=FontWeight.Bold)}}
        items(cats,key={it.code}){c->H(c.name,"더보기 ›"){vm.storeGo("cat:${c.code}")};Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()).padding(horizontal=16.dp),horizontalArrangement=Arrangement.spacedBy(14.dp)){d.of(c).take(8).forEach{Upright(vm,it,112.dp)}}}
    }
}

// ---- 분야별
@Composable private fun StoreCategory(vm:TutorModel,d:StoreData,c:StoreCat){
    val top=if(c.parent.isEmpty())c else d.cats[c.parent]?:c
    val subs=remember(top){d.subs(top.code)}
    var sort by rememberSaveable{mutableStateOf("rank")};var grid by rememberSaveable{mutableStateOf(false)}
    val rows=remember(c,sort){d.all(c).let{r->when(sort){"new"->r.sortedByDescending{it.date};"name"->r.sortedBy{it.title};else->r}}}
    val main=remember(c){d.of(c).take(5)}
    Inner(vm,top.name,"cat:${c.code}"){
        if(subs.isNotEmpty())item{val chips=listOf(top.code to "전체")+subs.map{it.code to it.name}
            // 고른 분류가 보이는 자리에서 시작한다
            LazyRow(Modifier.fillMaxWidth().testTag("subs"),rememberLazyListState((chips.indexOfFirst{it.first==c.code}-1).coerceAtLeast(0)),contentPadding=PaddingValues(horizontal=16.dp,vertical=12.dp),horizontalArrangement=Arrangement.spacedBy(8.dp)){
            items(chips,key={it.first}){(k,t)->val on=k==c.code
                Text(t,Modifier.clip(CircleShape).background(if(on)leaf else Color(0xFFF1F4F5)).clickable{if(!on){vm.explore.pages.removeAt(vm.explore.pages.lastIndex);vm.storeGo("cat:$k")}}.testTag("sub-$k").semantics{selected=on}.padding(horizontal=14.dp,vertical=9.dp),fontSize=14.sp,fontWeight=if(on)FontWeight.Bold else FontWeight.Medium,color=if(on)Color.White else ink)}}}
        if(main.isNotEmpty())item{
            val pager=rememberPagerState{main.size}
            HorizontalPager(pager,Modifier.padding(top=4.dp),contentPadding=PaddingValues(horizontal=16.dp),pageSpacing=10.dp){n->val b=main[n]
                Row(Modifier.fillMaxWidth().height(182.dp).clip(round14).background(listOf(Color(0xFFF7E1DA),Color(0xFFE2ECFA),Color(0xFFFCEBCB),Color(0xFFE3F1EA),Color(0xFFEBE5F6))[n%5]).clickable{vm.storeGo("book:${b.id}")}.padding(start=20.dp,end=18.dp),verticalAlignment=Alignment.CenterVertically){
                    Column(Modifier.weight(1f).padding(end=14.dp)){Text(if(c.ranked)"${c.name} ${n+1}위" else c.name,fontSize=13.sp,color=Color(0xFF46525C),fontWeight=FontWeight.SemiBold)
                        Text(b.title,Modifier.padding(top=5.dp),fontSize=19.sp,lineHeight=26.sp,fontWeight=FontWeight.Bold,color=ink,maxLines=3,overflow=TextOverflow.Ellipsis,style=whole)
                        Text("${n+1} / ${main.size}",Modifier.padding(top=10.dp),fontSize=12.sp,color=Color(0xFF46525C))}
                    StoreCover(b,Modifier.size(98.dp,140.dp),11)}
            }
        }
        item{Row(Modifier.fillMaxWidth().padding(start=16.dp,end=6.dp,top=22.dp,bottom=4.dp),verticalAlignment=Alignment.CenterVertically){
            Text("${comma(rows.size)}권",Modifier.testTag("count"),fontSize=15.sp,fontWeight=FontWeight.Bold,color=leaf);Spacer(Modifier.weight(1f))
            for((k,t) in listOf("rank" to "추천순","new" to "새 책순","name" to "이름순"))Text(t,Modifier.clickable{sort=k}.testTag("sort-$k").padding(horizontal=8.dp,vertical=10.dp),fontSize=14.sp,fontWeight=if(sort==k)FontWeight.Bold else FontWeight.Normal,color=if(sort==k)ink else mute)
            IconButton({grid=!grid},Modifier.testTag("grid")){Icon(if(grid)Icons.Outlined.ViewList else Icons.Outlined.GridView,if(grid)"목록으로 보기" else "표지로 보기",tint=ink)}
        }}
        if(grid)items(rows.chunked(3),key={r->"g${r.first().id}"}){r->BoxWithConstraints{val w=(maxWidth-32.dp-24.dp)/3;Row(Modifier.padding(horizontal=16.dp,vertical=11.dp),horizontalArrangement=Arrangement.spacedBy(12.dp)){r.forEach{Upright(vm,it,w)}}}}
        else itemsIndexed(rows,key={_,b->b.id}){i,b->Row1(vm,b,if(sort=="rank"&&c.ranked&&i<c.list.size)i+1 else 0)}
    }
}

// ---- 검색 결과
@Composable private fun StoreResults(vm:TutorModel,d:StoreData,q:String){
    val found=remember(q){d.search(q)};val by=remember(found){found.groupBy{d.group(it)?.code.orEmpty()}}
    var g by rememberSaveable(q){mutableStateOf("")};var sort by rememberSaveable(q){mutableStateOf("fit")}
    val rows=(if(g.isEmpty())found else by[g].orEmpty()).let{if(sort=="new")it.sortedByDescending{b->b.date} else it}
    Inner(vm,"검색","search:$q"){
        item{StoreSearch(q,Modifier.padding(16.dp)){if(it!=q){vm.explore.pages.removeAt(vm.explore.pages.lastIndex);vm.page("store-search:$it")}}
            Text("'$q' 책 ${comma(found.size)}권",Modifier.padding(horizontal=16.dp).testTag("found"),fontSize=18.sp,fontWeight=FontWeight.Bold,color=ink)
            if(by.size>1)Tabs(listOf("" to "전체 ${found.size}")+d.groups.filter{it.code in by}.map{it.code to "${it.name} ${by[it.code]!!.size}"},g,"in",Modifier.padding(top=8.dp)){g=it}
            if(found.isNotEmpty())Row(Modifier.fillMaxWidth().padding(horizontal=10.dp),horizontalArrangement=Arrangement.End){for((k,t) in listOf("fit" to "정확한 순","new" to "새 책순"))Text(t,Modifier.clickable{sort=k}.padding(horizontal=8.dp,vertical=9.dp),fontSize=14.sp,fontWeight=if(sort==k)FontWeight.Bold else FontWeight.Normal,color=if(sort==k)ink else mute)}}
        if(rows.isEmpty())item{Box(Modifier.padding(horizontal=16.dp)){Empty("찾는 책이 없어요. 낱말을 줄이거나 출판사 이름으로 찾아보세요.")}}
        items(rows.take(200),key={it.id}){Row1(vm,it)}
        item{Text("학교 기출과 쌤 과정에서도 '$q' 찾기 ›",Modifier.fillMaxWidth().clickable{vm.search(q)}.testTag("wide-search").padding(16.dp),fontSize=15.sp,fontWeight=FontWeight.SemiBold,color=leaf)}
    }
}

// ---- 책 상세
@Composable private fun StoreDetail(vm:TutorModel,d:StoreData,b:StoreBook){
    val s=vm.explore.store;val ctx=LocalContext.current
    val pdf=vm.pdfOf(b);var tab by rememberSaveable{mutableStateOf("info")};var ask by remember{mutableStateOf(false)}
    val pick=rememberBookPicker(vm){s.link(b,it.id);vm.makeMine(it)}
    val group=d.group(b);val places=remember(b){d.places(b)}
    val list=remember{s.scroll.getOrPut("book:${b.id}"){LazyListState()}}
    fun buy(){runCatching{ctx.startActivity(Intent(Intent.ACTION_VIEW,Uri.parse(s.shopUrl(b))))}.onFailure{vm.notice="인터넷 앱을 열 수 없어요."}}
    if(ask)AlertDialog({ask=false},title={Heading("가지고 있는 PDF를 이어 주세요")},text={Text("'${b.title}'의 PDF 파일을 고르면, 이 폰 안에서 뿌리부터 다시 쓴 나만의 책을 만들어요. 내가 산 책의 파일만 써 주세요.")},
        confirmButton={TextButton({ask=false;pick()},Modifier.testTag("link-pick")){Text("PDF 고르기")}},dismissButton={TextButton({ask=false}){Text("나중에")}})
    Column(Modifier.fillMaxSize().background(Color.White).testTag("store-detail")){
        Row(Modifier.fillMaxWidth().height(56.dp).padding(horizontal=4.dp),verticalAlignment=Alignment.CenterVertically){
            IconButton({vm.back()},Modifier.testTag("store-back")){Icon(Icons.Outlined.ChevronLeft,"뒤로",tint=ink)}
            Text(b.title,Modifier.weight(1f),fontSize=16.sp,fontWeight=FontWeight.SemiBold,color=ink,maxLines=1,overflow=TextOverflow.Ellipsis);Bag(vm)
        }
        HorizontalDivider(color=hair)
        LazyColumn(Modifier.weight(1f).fillMaxWidth().testTag("store-page"),list,contentPadding=PaddingValues(bottom=28.dp)){
            item{Column(Modifier.fillMaxWidth().background(Color(0xFFF5F7F8)).padding(vertical=28.dp),horizontalAlignment=Alignment.CenterHorizontally){StoreCover(b,Modifier.size(176.dp,250.dp),18)}}
            item{Column(Modifier.fillMaxWidth().padding(horizontal=16.dp,vertical=20.dp)){
                Row(horizontalArrangement=Arrangement.spacedBy(6.dp)){group?.let{Badge(it.name)};if(!d.out(b))Badge("${b.day} 나올 예정",Color(0xFF8A5A12));if(pdf!=null)Badge("내 PDF 있음",night)}
                Text(b.title,Modifier.padding(top=9.dp).semantics{heading()},fontSize=23.sp,lineHeight=32.sp,fontWeight=FontWeight.Bold,color=ink)
                Text(b.by+(if(b.day.isNotEmpty())" · ${b.day}" else ""),Modifier.padding(top=6.dp),fontSize=15.sp,lineHeight=22.sp,color=mute)
                places.filter{it.second in 1..20}.minByOrNull{it.second}?.let{(c,n)->Row(Modifier.padding(top=14.dp).clip(RoundedCornerShape(10.dp)).background(leafSoft).clickable{vm.storeGo("cat:${c.code}")}.padding(horizontal=13.dp,vertical=10.dp),verticalAlignment=Alignment.CenterVertically){Icon(Icons.Outlined.EmojiEvents,null,Modifier.size(19.dp),tint=leaf);Text(" ${c.name} ${n}위",fontSize=14.sp,fontWeight=FontWeight.Bold,color=leaf);Text("  순위 보기 ›",fontSize=13.sp,color=mute)}}
            }}
            item{HorizontalDivider(color=hair,thickness=8.dp);Tabs(listOf("info" to "책 정보","mine" to "나만의 책","same" to "같은 분야"),tab,"detail",Modifier.padding(vertical=8.dp)){tab=it};HorizontalDivider(color=hair)}
            when(tab){
                "info"->{
                    item{Column(Modifier.padding(horizontal=16.dp,vertical=12.dp)){
                        listOf("지은이" to b.author,"출판사" to b.publisher,"나온 날" to b.day,"ISBN" to b.isbn,"분류" to places.map{it.first}.distinctBy{it.code}.take(4).joinToString(", "){it.name}).filter{it.second.isNotEmpty()}.forEach{(k,v)->Row(Modifier.padding(vertical=10.dp)){Text(k,Modifier.width(82.dp),fontSize=14.sp,lineHeight=21.sp,color=mute);Text(v,Modifier.weight(1f),fontSize=15.sp,lineHeight=21.sp,color=ink)}}
                        Text("표지는 앱에서 그린 그림이에요. 가격과 실제 표지는 원본 구매에서 확인해 주세요.",Modifier.padding(top=6.dp),fontSize=13.sp,lineHeight=19.sp,color=Color(0xFF7A848C))}}
                    val more=d.books.filter{it.publisher==b.publisher&&it.id!=b.id}.take(10)
                    if(more.isNotEmpty())item{H("${b.publisher}의 다른 책");Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()).padding(horizontal=16.dp),horizontalArrangement=Arrangement.spacedBy(14.dp)){more.forEach{Upright(vm,it,112.dp)}}}
                }
                "mine"->item{Steps(pdf!=null,Remake.made[pdf?.id].orEmpty().count{!it.blank});if(pdf!=null)Column(Modifier.padding(horizontal=16.dp)){Text("이어 둔 파일: ${pdf.title} (${pdf.pages}쪽)",fontSize=14.sp,lineHeight=21.sp,color=ink);TextButton({s.unlink(b)},contentPadding=PaddingValues(0.dp)){Text("연결 풀기",color=mute)}}}
                else->{val near=places.map{it.first}.filter{it.parent.isNotEmpty()}.maxByOrNull{it.code.length}?:group
                    if(near!=null){item{H(near.name,"더보기 ›"){vm.storeGo("cat:${near.code}")}};itemsIndexed(d.of(near).filter{it.id!=b.id}.take(10),key={_,x->"n${x.id}"}){_,x->Row1(vm,x,if(near.ranked)near.list.indexOf(x.id)+1 else 0)}}}
            }
        }
        HorizontalDivider(color=hair)
        if(vm.notice.isNotEmpty())Text(vm.notice,Modifier.fillMaxWidth().clickable{vm.notice=""}.padding(horizontal=16.dp,vertical=8.dp),fontSize=14.sp,color=mute)
        Row(Modifier.fillMaxWidth().padding(horizontal=12.dp,vertical=10.dp),horizontalArrangement=Arrangement.spacedBy(8.dp),verticalAlignment=Alignment.CenterVertically){
            Heart(vm,b,Modifier.size(50.dp))
            Box(Modifier.weight(1f).height(50.dp).clip(RoundedCornerShape(10.dp)).border(1.5.dp,leaf,RoundedCornerShape(10.dp)).clickable{buy()}.testTag("buy"),contentAlignment=Alignment.Center){Text("원본 구매",fontSize=16.sp,fontWeight=FontWeight.Bold,color=leaf)}
            Box(Modifier.weight(1.35f).height(50.dp).clip(RoundedCornerShape(10.dp)).background(leaf).clickable{if(pdf!=null)vm.makeMine(pdf) else ask=true}.testTag("make-mine"),contentAlignment=Alignment.Center){Text(if(pdf!=null)"나만의 책 열기" else "나만의 책 만들기",fontSize=16.sp,fontWeight=FontWeight.Bold,color=Color.White)}
        }
    }
}
@Composable private fun Steps(linked:Boolean,made:Int){
    Column(Modifier.fillMaxWidth().padding(16.dp),verticalArrangement=Arrangement.spacedBy(18.dp)){
        listOf(Triple("원본 책 사기","서점에서 원본을 사요. 이미 가지고 있으면 넘어가세요.",linked),Triple("내 PDF 잇기","가지고 있는 PDF 파일을 이 책에 이어요.",linked),Triple("나만의 책 만들기",if(made>0)"해설 ${made}개를 만들었어요." else "폰 안의 Gemma가 왜 생긴 문제인지부터 한 쪽씩 다시 써요.",made>0)).forEachIndexed{i,(t,n,ok)->
            Row{Box(Modifier.size(30.dp).background(if(ok)leaf else leafSoft,CircleShape),contentAlignment=Alignment.Center){if(ok)Icon(Icons.Outlined.Check,"끝남",Modifier.size(18.dp),tint=Color.White) else Text("${i+1}",fontSize=14.sp,fontWeight=FontWeight.Bold,color=leaf)}
                Spacer(Modifier.width(13.dp));Column{Text(t,fontSize=16.sp,lineHeight=23.sp,fontWeight=FontWeight.Bold,color=ink);Text(n,fontSize=14.sp,lineHeight=21.sp,color=mute)}}
        }
    }
}
@Composable private fun StoreHow(vm:TutorModel){
    val pick=rememberBookPicker(vm){vm.makeMine(it)}
    Inner(vm,"나만의 책이란","how"){
        item{Column(Modifier.fillMaxWidth().padding(20.dp)){Text("문제를 외우지 않고\n왜 생겼는지부터 읽어요",fontSize=25.sp,lineHeight=35.sp,fontWeight=FontWeight.Bold,color=ink)
            Text("두 줄짜리 문제 하나를 한 편의 이야기로 다시 써요. 그 문제가 왜 필요했는지, 어떤 원리에서 나왔는지, 움직이는 그림과 함께 읽을 수 있어요.",Modifier.padding(top=12.dp),fontSize=16.sp,lineHeight=26.sp,color=Color(0xFF3B4650))}}
        item{Steps(false,0)}
        item{Box(Modifier.fillMaxWidth().padding(horizontal=16.dp,vertical=8.dp).height(52.dp).clip(RoundedCornerShape(10.dp)).background(leaf).clickable{pick()}.testTag("how-pick"),contentAlignment=Alignment.Center){Text("내 PDF 고르기",fontSize=16.sp,fontWeight=FontWeight.Bold,color=Color.White)}}
        if(vm.reader.books.isNotEmpty())item{H("이미 넣은 책");Column(Modifier.padding(horizontal=16.dp)){BookRows(vm)}}
        item{H("지금 많이 찾는 문제집");Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()).padding(horizontal=16.dp),horizontalArrangement=Arrangement.spacedBy(14.dp)){vm.explore.store.data.let{d->d.of(d.groups.first())}.take(8).forEach{Upright(vm,it,112.dp)}}}
    }
}
