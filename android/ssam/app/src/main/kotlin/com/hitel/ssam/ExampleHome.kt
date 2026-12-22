package com.hitel.ssam

// '체험 예시 불러오기'를 누른 뒤의 홈 (index.html renderHomeContent, course-catalog.js home·daily·featured)
import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.*
import androidx.compose.foundation.pager.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.*
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.*
import kotlinx.coroutines.launch
import java.time.LocalDate

private val gray9=Color(0xFF626262)
private val band=Color(0xFFF5F5F5)
private val fast=listOf(
    "내 교재" to "M3 4h4v16H3zM7 4h5v16H7M15 5l4-1 3 15-4 1zM4 8h2m2 8h3",
    "신규 특강" to "M10 3l2.7 6.3L19 12l-6.3 2.7L10 21l-2.7-6.3L1 12l6.3-2.7zM19 2v6m-3-3h6M19 17v5m-2.5-2.5h5",
    "학습 계획" to "M20 11a9 9 0 1 1-7-8M16 12a5 5 0 1 1-5-5M11 12L21 2m-4 1v4h4",
    "오답 복습" to "M5 3h10l4 4v14H5zM9 9l4 4m0-4-4 4m0 4h6",
    "내 쌤들" to "M3 9a2 2 0 0 1 2-2h14a2 2 0 0 1 2 2v11H3zM8 7V4h8v3M3 12h18m-11 0v2h4v-2")
private val interests=listOf("맞춤","내신","선행","심화","수능","대회","논술")
private val picks=listOf("내신","선행","교재별","심화","특강")
private val arts=listOf(Color(0xFFE1EDF7),Color(0xFFE4F1E8),Color(0xFFFCF2DD),Color(0xFFEEEAF9),Color(0xFFF8E6E8))
private val tones=listOf(Color(0xFF5D54B6),Color(0xFF137166),Color(0xFF285FA5),Color(0xFF9B4D3E),Color(0xFF784798),Color(0xFF93601C))
private val common=listOf("c1261","c1273","c1243","c0078","c1306")
private fun tone(subject:String)=tones[maxOf(0,listOf("수학","과학","영어","국어","사회","전문·진로").indexOf(subject))]
private fun symbol(subject:String)=mapOf("수학" to "π","국어" to "가","영어" to "A","과학" to "Ω","역사" to "史","사회" to "社","정보" to "{}","일본어" to "あ","중국어" to "文","전문·진로" to "+")[subject]?:subject.take(1)

// 대표 과정 (웹 featured)
private fun featured(catalog:Catalog,p:Profile?,subject:String):KCourse?{
    val all=catalog.courses
    if(p!=null)return all.find{catalog.eligible(it,p,subject,"내신")&&it.sources.isNotEmpty()}?:all.find{catalog.eligible(it,p,subject)&&it.sources.isNotEmpty()}?:all.find{catalog.eligible(it,p,subject)}
    fun base(c:KCourse)=c.level=="중등"&&c.grade==2&&!c.prep&&c.sources.isNotEmpty()&&subject in c.tags
    return all.find{base(it)&&"내신" in it.goals}?:all.find(::base)?:catalog.lookup[common.getOrElse(catalog.five.indexOf(subject)){"c1261"}]
}
// 나에게 맞는 쌤 (웹 picksFor)
private fun picksFor(vm:TutorModel,p:Profile?,subject:String,goal:String):List<KCourse>{
    val catalog=vm.explore.catalog
    val priorities=listOf("c0031","c1261","c1273","c0078","c1243","s0029","c0034","c0032")
    val mine=vm.book.classes.map{it.course.id}.toSet()
    fun score(c:KCourse)=(if(c.subject==subject)20 else 0)+(if(c.grade==p?.grade)25 else 0)+(if(catalog.refsOf(c).isNotEmpty())14 else 0)+(if(c.sources.isNotEmpty())3 else 0)+
        priorities.indexOf(c.id).let{if(it>=0)12-it else 0}
    return catalog.courses.filter{it.id !in mine&&catalog.eligible(it,p,subject,goal)}.sortedByDescending(::score).distinctBy{it.subject to it.focus}.take(3)
}
// 오늘의 쌤 (웹 daily)
private fun daily(catalog:Catalog,n:Int,p:Profile?,subject:String):List<KCourse>{
    if(p==null&&n==2)return listOfNotNull(catalog.lookup[common.getOrElse(catalog.five.indexOf(subject)){"c1261"}])
    val goal=listOf("내신","선행","개념","심화","특강")[n]
    return catalog.courses.filter{catalog.refsOf(it).isNotEmpty()&&goal in it.goals&&catalog.eligible(it,p,subject)}
        .sortedByDescending{(if(it.grade==p?.grade)6 else 0)+(if(it.sources.isNotEmpty())3 else 0)+(if(it.id.startsWith("s"))4 else 0)}.take(5)
}

@Composable private fun CourseThumb(vm:TutorModel,c:KCourse){
    val cover=remember(c.id,vm.profile){vm.explore.catalog.courseCover(c,vm.profile)}
    if(cover!=null&&cover.isbn.isNotEmpty())Cover(cover.isbn,Modifier.size(52.dp,70.dp))
    else Box(Modifier.size(52.dp,70.dp).background(band),contentAlignment=Alignment.Center){SubjectIcon(c.subject,Color(0xFF777777),26.dp)}
}
@Composable private fun KbRow(vm:TutorModel,c:KCourse,boxed:Boolean=false,modifier:Modifier=Modifier){
    val refs=vm.explore.catalog.refsOf(c).size
    val shape=RoundedCornerShape(8.dp)
    Column(modifier.fillMaxWidth().then(if(boxed)Modifier.border(1.dp,webRule,shape) else Modifier).clickable{vm.openCourse(c.id)}.testTag("kb-row")){
        Row(Modifier.fillMaxWidth().padding(horizontal=if(boxed)12.dp else 0.dp,vertical=if(boxed)8.dp else 12.dp),verticalAlignment=Alignment.CenterVertically){
            CourseThumb(vm,c);Spacer(Modifier.width(12.dp))
            Column(Modifier.weight(1f)){
                Para(c.badge(),13,20,400,gray9)
                Para(c.shownTitle(),16,23,600,modifier=Modifier.padding(vertical=2.dp))
                Para(if(refs>0)"연결 자료 후보 ${comma(refs)}건" else "${durationWeeks(c)}주 학습 계획",13,20,400,gray9)
            }
            Spacer(Modifier.width(8.dp));Word("›",21,22,if(boxed)600 else 400,Color(0xFF777777))
        }
        if(!boxed)Line3()
    }
}
@Composable private fun Heading20(title:String,action:String,onAction:()->Unit){
    Row(Modifier.fillMaxWidth().padding(top=21.dp,bottom=10.dp),verticalAlignment=Alignment.CenterVertically){
        Text(title,Modifier.weight(1f),style=webStyle(20,28,700,webInk))
        Box(Modifier.height(32.dp).clickable(onClick=onAction),contentAlignment=Alignment.Center){Word(action,13,22,500,gray9)}
    }
}
@Composable private fun GoalCompare(vm:TutorModel,subject:String){
    val catalog=vm.explore.catalog;val p=vm.profile
    Row(Modifier.fillMaxWidth(),horizontalArrangement=Arrangement.spacedBy(12.dp)){
        listOf("복습","선행").forEach{goal->
            val list=remember(goal,p,subject){catalog.courses.filter{catalog.eligible(it,p,subject,goal)&&catalog.refsOf(it).isNotEmpty()}.take(2)}
            Column(Modifier.weight(1f)){
                Box(Modifier.fillMaxWidth().height(2.dp).background(webAccent))
                Para("$goal 목표",17,22,700,modifier=Modifier.padding(top=27.dp,bottom=17.dp))
                Para(if(p!=null)"${p.grade}학년 · $subject" else "학교·학년 설정 후 범위를 좁힐 수 있어요",13,20,400,Color(0xFF586174),Modifier.padding(bottom=10.dp))
                list.forEach{KbRow(vm,it,true)}
                if(list.isEmpty())Para("연결된 과정이 없어요.",13,20)
            }
        }
    }
}

// .home-card
@Composable private fun Section2(title:String,content:@Composable ColumnScope.()->Unit){
    Column(Modifier.fillMaxWidth().padding(horizontal=16.dp).padding(top=28.dp)){
        Para(title,20,28,700,modifier=Modifier.padding(bottom=10.dp));content()
    }
}
@OptIn(ExperimentalLayoutApi::class)
@Composable private fun HomeCard(badge:String,title:String,text:String,content:@Composable FlowRowScope.()->Unit){
    Column(Modifier.fillMaxWidth().padding(vertical=8.dp)){
        Column(Modifier.padding(14.dp)){
            Para(badge,12,18,600,webAccent)
            Para(title,16,24,700)
            Para(text,13,20,400,gray9)
            FlowRow(Modifier.fillMaxWidth().padding(top=10.dp),horizontalArrangement=Arrangement.spacedBy(8.dp),verticalArrangement=Arrangement.spacedBy(8.dp),content=content)
        }
        Line3()
    }
}
@Composable private fun Big(label:String,tag:String="",solid:Boolean=false,modifier:Modifier=Modifier,onClick:()->Unit){
    val shape=RoundedCornerShape(8.dp)
    Box(modifier.height(44.dp).clip(shape).background(if(solid)webAccent else Color.White).border(1.dp,if(solid)webAccent else webRule,shape).clickable(onClick=onClick)
        .testTag(tag).padding(horizontal=12.dp),contentAlignment=Alignment.Center){Word(label,15,22,600,if(solid)Color.White else webAccent)}
}

private class Book2(val title:String,val isbn:String,val publisher:String,val subject:String,val ref:String)
private sealed interface HomePop{
    class Info(val book:CoverBook):HomePop
    class Save(val ref:String,val season:Boolean):HomePop
    class Compare(val subject:Int):HomePop
    object Goals:HomePop
}

@Composable fun ExampleHome(vm:TutorModel){
    val x=vm.explore;val catalog=x.catalog;val p=vm.profile;val book=vm.book
    var pop by remember{mutableStateOf<HomePop?>(null)}
    var query by remember{mutableStateOf("")}
    val scope=rememberCoroutineScope()
    val five=catalog.five
    val pager=rememberPagerState(x.homeSubject){five.size}
    LaunchedEffect(pager.currentPage){x.homeSubject=pager.currentPage}
    val hero=five[x.homeSubject.coerceIn(0,five.lastIndex)]
    val date=LocalDate.now();val season=season(date)
    val latest=vm.latestStudy()
    val st=latest?.let{vm.state(it.id)}
    val wrong=vm.samples.find{vm.wrongIndexes(it).isNotEmpty()}
    fun addBook(ref:String){
        vm.keep(vm.demo.copy(added=(vm.demo.added+ref).distinct()));pop=null;x.classFilter="all";vm.page("my-class")
    }
    LazyColumn(Modifier.fillMaxSize().background(Color.White).testTag("example-home"),contentPadding=PaddingValues(bottom=24.dp)){
        item{
            Row(Modifier.fillMaxWidth().height(52.dp).padding(horizontal=16.dp),verticalAlignment=Alignment.CenterVertically){
                Word("쌤",25,32,800,webAccent)
                Box(Modifier.padding(start=17.dp).height(44.dp).clickable{vm.page("books")},contentAlignment=Alignment.Center){Word("자료탐색",14,24,600,Color(0xFF343434))}
                Box(Modifier.padding(start=17.dp).height(44.dp).clickable{vm.page("school")},contentAlignment=Alignment.Center){Word("학교정보",14,24,600,Color(0xFF343434))}
                Spacer(Modifier.weight(1f))
                Box(Modifier.size(44.dp).clickable{vm.page("notifications")}.semantics{contentDescription="알림"}.testTag("bell"),contentAlignment=Alignment.Center){
                    Icon24("M18 9a6 6 0 0 0-12 0c0 7-3 7-3 9h18c0-2-3-2-3-9M9 21h6",webInk,21.dp,1.6f)
                    if(vm.unread>0)Box(Modifier.align(Alignment.TopEnd).padding(top=2.dp).defaultMinSize(18.dp,18.dp).background(Color(0xFFD92D20),CircleShape).padding(horizontal=4.dp),contentAlignment=Alignment.Center){
                        Word(if(vm.unread>99)"99+" else "${vm.unread}",11,18,700,Color.White)}
                }
                Box(Modifier.size(29.dp,44.dp).clickable{x.menu=true}.semantics{contentDescription="전체 메뉴"},contentAlignment=Alignment.CenterEnd){Icon24("M3 6h18M3 12h18M3 18h18",webInk,21.dp,1.6f)}
            }
            Line3()
        }
        item{
            Row(Modifier.fillMaxWidth().padding(start=16.dp,end=16.dp,top=12.dp,bottom=8.dp),verticalAlignment=Alignment.CenterVertically){
                val shape=RoundedCornerShape(22.dp)
                Row(Modifier.weight(1f).height(40.dp).border(1.dp,Color(0xFFBDBDBD),shape).padding(start=12.dp),verticalAlignment=Alignment.CenterVertically){
                    BasicTextField(query,{query=it},Modifier.weight(1f),singleLine=true,textStyle=webStyle(14,22,400,webInk),
                        keyboardOptions=KeyboardOptions(imeAction=ImeAction.Search),keyboardActions=KeyboardActions(onSearch={vm.search(query.trim())}),
                        decorationBox={inner->if(query.isEmpty())Word("쌤, 교재, 단원, 학교 검색",14,22,400,Color(0xFF777777));inner()})
                    Box(Modifier.size(38.dp).clickable{vm.search(query.trim())}.semantics{contentDescription="검색"},contentAlignment=Alignment.Center){Icon24("M18 10.5a7.5 7.5 0 1 1-15 0 7.5 7.5 0 1 1 15 0M16 16l5 5",webInk,21.dp,1.6f)}
                }
                Spacer(Modifier.width(8.dp))
                Box(Modifier.size(34.dp).clip(CircleShape).border(1.dp,webRule,CircleShape).clickable{vm.open()},contentAlignment=Alignment.Center){Word("AI",12,22,600,webAccent)}
                Spacer(Modifier.width(8.dp))
                Box(Modifier.size(32.dp,36.dp).clickable{vm.open()}.semantics{contentDescription="사진 질문"},contentAlignment=Alignment.Center){Icon24("M2 7h5l2-3h6l2 3h5v13H2zM16 13a4 4 0 1 1-8 0 4 4 0 0 1 8 0",webInk,21.dp,1.6f)}
            }
            Row(Modifier.padding(horizontal=16.dp,vertical=3.dp).height(32.dp).clickable{x.profileSheet=true},verticalAlignment=Alignment.CenterVertically){
                Word("추천 기준",12,22,400,gray9);Spacer(Modifier.width(8.dp))
                Word((book.school+" "+book.grade).trim().ifEmpty{"학교·학년 설정"}+"　⌄",12,22,600,webAccent)
            }
        }
        item{
            val lesson=book.classes.firstOrNull()
            Row(Modifier.fillMaxWidth().padding(horizontal=16.dp,vertical=10.dp).background(Color(0xFFF0EFFB),RoundedCornerShape(8.dp)).clickable{
                if(lesson==null)vm.enter(Filter()) else vm.openClasses()
            }.padding(horizontal=14.dp,vertical=10.dp),verticalAlignment=Alignment.CenterVertically){
                Image(painterResource(R.drawable.ssam_buddy),null,Modifier.size(42.dp))
                Spacer(Modifier.width(10.dp))
                Column(Modifier.weight(1f)){
                    Para(lesson?.course?.name?:"첫 쌤을 선택해 보세요",14,22,700,webAccent)
                    Para(lesson?.day()?.goal?:"과목과 공부 목표에 맞는 쌤을 찾아요.",13,20,400,Color(0xFF626866),Modifier.padding(top=2.dp))
                }
                Word("›",14,22,400,webAccent)
            }
        }
        item{
            Row(Modifier.fillMaxWidth().height(42.dp).padding(horizontal=16.dp),horizontalArrangement=Arrangement.spacedBy(6.dp)){
                Box(Modifier.width(57.dp).fillMaxHeight().clickable{vm.enter(Filter(mode="new"))},contentAlignment=Alignment.Center){Text("방학특강 ›",style=webStyle(14,22,500,Color(0xFF555555)).copy(textDecoration=TextDecoration.Underline),maxLines=1,softWrap=false)}
                five.forEachIndexed{i,s->
                    val on=i==x.homeSubject
                    Column(Modifier.width(IntrinsicSize.Max).fillMaxHeight().clickable{scope.launch{pager.animateScrollToPage(i)}}.testTag("home-$s"),horizontalAlignment=Alignment.CenterHorizontally){
                        Box(Modifier.weight(1f).widthIn(min=25.dp),contentAlignment=Alignment.Center){Word(s,14,22,if(on)700 else 500,if(on)webAccent else Color(0xFF555555))}
                        Box(Modifier.fillMaxWidth().height(2.dp).background(if(on)webAccent else Color.Transparent))
                    }
                }
            }
            Line3()
        }
        item{
            Box(Modifier.padding(start=16.dp,end=16.dp,top=12.dp).fillMaxWidth().height(176.dp).clip(RoundedCornerShape(8.dp))){
                HorizontalPager(pager,Modifier.testTag("hero")){n->
                    val subject=five[n]
                    val c=remember(subject,p){featured(catalog,p,subject)}
                    Box(Modifier.fillMaxSize().background(if(n%2==0)Color(0xFFF1F1F3) else Color(0xFFEEF5F2)).clickable{c?.let{vm.openCourse(it.id)}}){
                        Column(Modifier.align(Alignment.CenterStart).padding(start=16.dp).width(206.dp)){
                            if(c==null)Para("현재 프로필에 맞는 대표 과정이 없어요.",14,22)
                            else{
                                Word("$season 특강 · $subject · ${durationWeeks(c)}주",12,18,600,webAccent)
                                Text(c.shownTitle(),Modifier.padding(top=5.dp,bottom=8.dp),style=webStyle(20,27,700,webInk),maxLines=3,overflow=TextOverflow.Ellipsis)
                                Column(Modifier.width(IntrinsicSize.Max)){
                                    Word("과정과 교재 보기　›",12,18,400,Color(0xFF444444))
                                    Box(Modifier.padding(top=2.dp).fillMaxWidth().height(1.dp).background(Color(0xFFAAAAAA)))
                                }
                            }
                        }
                        val art=c?.let{catalog.courseCover(it,p)}?:catalog.books[subject]?.firstOrNull()
                        if(art!=null)Cover(art.isbn,Modifier.align(Alignment.CenterEnd).padding(end=21.dp).size(99.dp,132.dp),true)
                    }
                }
                val pill=RoundedCornerShape(12.dp)
                Box(Modifier.align(Alignment.BottomEnd).padding(end=8.dp,bottom=8.dp).background(Color.White,pill).border(1.dp,Color(0xFFDDDDDD),pill).padding(horizontal=11.dp,vertical=3.dp)){
                    Word("${pager.currentPage+1}　/　${five.size}",11,18,400,Color(0xFF444444))
                }
            }
        }
        item{
            Row(Modifier.fillMaxWidth().padding(start=12.dp,end=12.dp,top=16.dp,bottom=12.dp)){
                fast.forEachIndexed{i,(label,icon)->
                    Column(Modifier.weight(1f).clickable{
                        when(i){0->vm.page("my-books");1->vm.enter(Filter(mode="new"));2->vm.openLearning("plan");3->vm.openLearning("review");else->vm.openLearning("teachers")}
                    },horizontalAlignment=Alignment.CenterHorizontally){
                        Box(Modifier.size(42.dp).background(band,RoundedCornerShape(10.dp)),contentAlignment=Alignment.Center){Icon24(icon,Color(0xFF282828),22.dp,1.6f)}
                        Spacer(Modifier.height(5.dp));Word(label,12,18,500,Color(0xFF282828))
                    }
                }
            }
            Box(Modifier.fillMaxWidth().height(6.dp).background(band))
        }
        item{
            Column(Modifier.padding(horizontal=16.dp)){
                val mine=book.classes.mapNotNull{catalog.lookup[it.course.id]}.filter{catalog.eligible(it,p)}
                if(mine.isNotEmpty()){
                    Heading20("내가 선택한 쌤 과정","내 수업 ›"){vm.page("my-class")}
                    mine.take(2).forEach{KbRow(vm,it)}
                }
                Heading20("나에게 맞는 쌤","전체 ${comma(catalog.courses.size)}개 ›"){vm.enter(Filter())}
                Para(if(p!=null)"${p.school} · ${p.grade}학년 · $hero" else "학교·학년을 설정하면 추천 범위를 제한해요",13,20,400,Color(0xFF454D61),Modifier.padding(bottom=10.dp))
                Pills(interests,x.homeGoal,Modifier.padding(top=2.dp,bottom=6.dp),true){x.homeGoal=it}
                val list=remember(p,hero,x.homeGoal,book.classes){picksFor(vm,p,hero,x.homeGoal)}
                list.forEach{KbRow(vm,it)}
                if(list.isEmpty())Para("현재 학년·과목·목표에 맞는 과정이 없어요. 다른 목표를 선택해 주세요.",14,21,modifier=Modifier.padding(vertical=12.dp))
                Heading20("학년을 넘나드는 특강","신규 ${catalog.courses.count{it.id.startsWith("s")}}개 ›"){vm.enter(Filter(mode="new"))}
                val rail=remember(p,hero){catalog.rail(p,hero)}
                LazyRow(horizontalArrangement=Arrangement.spacedBy(12.dp)){
                    items(rail,key={it.id}){c->
                        val shape=RoundedCornerShape(7.dp)
                        Box(Modifier.size(258.dp,90.dp).clip(shape).border(1.dp,webRule,shape).clickable{vm.openCourse(c.id)}.padding(start=12.dp,end=12.dp,top=12.dp)){
                            Column(Modifier.padding(end=15.dp)){
                                Word("${c.subject} · 특별강좌",12,18,400,gray9)
                                Text(c.shortName(),Modifier.padding(top=3.dp,bottom=3.dp),style=webStyle(16,22,700,webInk),maxLines=1,overflow=TextOverflow.Ellipsis)
                                Word("${durationWeeks(c)}주 · 연결 자료 후보 ${comma(catalog.refsOf(c).size)}건",12,18,400,gray9)
                            }
                            Word("›",21,22,400,Color(0xFF777777),Modifier.align(Alignment.CenterEnd).padding(bottom=12.dp))
                        }
                    }
                }
                if(rail.isEmpty())Para("현재 조건의 특강이 없어요.",14,21)
                Heading20("교재로 찾는 수업","자료 검색 ›"){vm.enter(Filter(mode="documents"))}
                val books=remember(p,hero){
                    if(p==null)listOf("9788961335973","9791175631236","9791175631137","9791173165450","9791175632882","9788928349012").mapNotNull{id->catalog.known.find{it.isbn==id}}
                    else(p.books.mapNotNull{catalog.books[five.getOrNull(it)]?.firstOrNull()}+catalog.books[hero].orEmpty()).filter{catalog.bookMatches(it.title,p)}.distinctBy{it.isbn}.take(6)
                }
                LazyRow(Modifier.padding(bottom=20.dp),horizontalArrangement=Arrangement.spacedBy(12.dp)){
                    items(books){b->
                        Column(Modifier.width(111.dp).clickable{pop=HomePop.Info(b)}.testTag("rail-book")){
                            Cover(b.isbn,Modifier.size(111.dp,148.dp),true)
                            Text(b.title,Modifier.padding(top=7.dp,bottom=2.dp).height(40.dp),style=webStyle(14,20,600,webInk),maxLines=2,overflow=TextOverflow.Ellipsis)
                            Word(b.publisher,12,18,400,gray9)
                        }
                    }
                }
                if(p!=null&&books.isEmpty())Para("현재 학년에 연결된 ISBN 표지 교재가 없어요. 자료 검색에서 단원으로 찾아보세요.",14,21)
            }
            Box(Modifier.fillMaxWidth().height(6.dp).background(band))
        }
        item{
            Row(Modifier.fillMaxWidth().height(60.dp).padding(horizontal=16.dp),horizontalArrangement=Arrangement.SpaceBetween,verticalAlignment=Alignment.CenterVertically){
                listOf("사진 질문","기간별 수업","내 교재","학교 기출","주간 계획").forEachIndexed{i,label->
                    Box(Modifier.height(44.dp).clickable{when(i){0->vm.open();1->vm.page("timed");2->vm.page("my-books");3->vm.page("school");else->vm.page("weekly-plan")}},contentAlignment=Alignment.Center){
                        Word(label,13,22,500,Color(0xFF505561))}
                }
            }
            if(latest!=null&&!x.homeHidden){
                val shape=RoundedCornerShape(12.dp)
                Row(Modifier.fillMaxWidth().padding(horizontal=20.dp).clip(shape).border(1.dp,Color(0xFFE6E8ED),shape).clickable{vm.study(latest.id)}.testTag("resume").padding(12.dp),verticalAlignment=Alignment.CenterVertically){
                    Box(Modifier.size(59.dp,64.dp).background(Color(0xFFE6EFED)),contentAlignment=Alignment.Center){Cover(vm.subjectBook(latest.subject)?.isbn.orEmpty(),Modifier.size(37.dp,52.dp))}
                    Spacer(Modifier.width(16.dp))
                    Column(Modifier.weight(1f)){
                        Para("풀던 문제 이어서",16,24,600)
                        val n=st!!.answers.size
                        Para("${vm.subjectOf(latest)} · ${latest.title} · 예시 ${12+n*8}쪽 · ${n+1}번 문항",13,20,400,Color(0xFF676D78),Modifier.padding(top=4.dp))
                    }
                    Spacer(Modifier.width(12.dp));Word("›",20,22,400,Color(0xFF676D78))
                }
            }
        }
        item{
            Row(Modifier.fillMaxWidth().padding(start=16.dp,end=16.dp,top=32.dp).height(44.dp),verticalAlignment=Alignment.CenterVertically){
                Text("오늘의 쌤",Modifier.weight(1f),style=webStyle(20,28,700,webInk))
                Box(Modifier.height(44.dp).clickable{vm.enter(Filter())},contentAlignment=Alignment.Center){Word("더보기 ＋",13,22,500,Color(0xFF494E59))}
            }
            Row(Modifier.fillMaxWidth().height(52.dp).padding(horizontal=16.dp),horizontalArrangement=Arrangement.SpaceBetween,verticalAlignment=Alignment.CenterVertically){
                picks.forEach{s->
                    val on=x.homePick==s
                    Box(Modifier.height(44.dp).clickable{x.homePick=s}.testTag("pick-$s"),contentAlignment=Alignment.Center){Word(s,14,22,if(on)600 else 400,if(on)webAccent else Color(0xFF686973))}
                }
            }
            val n=picks.indexOf(x.homePick).coerceAtLeast(0)
            val list=remember(n,p,hero){daily(catalog,n,p,hero)}
            key(n,hero){LazyRow(contentPadding=PaddingValues(horizontal=39.dp),horizontalArrangement=Arrangement.spacedBy(12.dp)){
                itemsIndexed(list){i,c->
                    Column(Modifier.width(312.dp).clickable{vm.openCourse(c.id)}.padding(bottom=4.dp),horizontalAlignment=Alignment.CenterHorizontally){
                        Box(Modifier.size(312.dp,199.dp).background(arts[i%5],RoundedCornerShape(10.dp)),contentAlignment=Alignment.Center){
                            if(n==2)CourseThumb(vm,c)
                            else Box(Modifier.rotate(-8f).size(84.dp,105.dp).background(tone(c.subject),RoundedCornerShape(topStart=3.dp,bottomStart=3.dp,topEnd=8.dp,bottomEnd=8.dp))
                                .drawBehind{drawLine(Color(0x22000000),Offset(3.dp.toPx(),0f),Offset(3.dp.toPx(),size.height),6.dp.toPx())},contentAlignment=Alignment.Center){
                                Text(symbol(c.subject),color=Color.White,fontSize=35.sp,fontWeight=FontWeight.Bold,fontFamily=FontFamily.Serif)
                            }
                        }
                        Text(c.shownTitle(),Modifier.padding(top=15.dp,bottom=5.dp),style=webStyle(18,28,700,webInk),maxLines=1,overflow=TextOverflow.Ellipsis)
                        Word("자료 후보 ${comma(catalog.refsOf(c).size)}건 · ${durationWeeks(c)}주 학습 계획",14,21,400,Color(0xFF535D70))
                    }
                }
            }}
            if(list.isEmpty())Para("선택한 학년·과목·목표에 맞는 오늘의 쌤이 없어요.",14,21,modifier=Modifier.padding(16.dp))
        }
        item{
            Para("$season 추천 수업",20,28,700,modifier=Modifier.padding(start=16.dp,end=16.dp,top=32.dp))
            val lines=catalog.lines
            lines.indices.forEach{k->
                val i=(x.homeSubject+k)%lines.size
                val line=lines[i]
                val cover=catalog.books[line.subject]?.firstOrNull()
                Column(Modifier.fillMaxWidth().padding(horizontal=20.dp).clickable{pop=HomePop.Save("$i,0",true)}.testTag("season$k")){
                    Row(Modifier.fillMaxWidth().height(88.dp),verticalAlignment=Alignment.CenterVertically){
                        Cover(cover?.isbn.orEmpty(),Modifier.size(44.dp,58.dp),true)
                        Spacer(Modifier.width(15.dp))
                        Word(line.subject,14,22,700,webAccent);Spacer(Modifier.width(17.dp))
                        Text(line.title,style=webStyle(14,22,400,webInk),maxLines=2,overflow=TextOverflow.Ellipsis)
                    }
                    Box(Modifier.fillMaxWidth().height(1.dp).background(Color(0xFFEEEEEE)))
                }
            }
        }
        if(vm.hasSampleActivity())item{Para("체험 예시 학습 기록이 포함되어 있습니다.",13,20,400,gray9,Modifier.padding(horizontal=16.dp))}
        if(latest!=null)item{Section2("빠른 복귀"){
            HomeCard("최근 수업 · ${dateLabel(st!!.lastAt)}",latest.title,"다음 문항 ${st.answers.size+1} / ${latest.units.size}"){
                Big("계속 공부하기","resume-card"){vm.study(latest.id)}
                Big("이번 방문 숨기기","dismiss"){x.homeHidden=true}
            }
        }}
        item{Section2("새로 등록된 문제집"){
            val shelf=five.flatMapIndexed{i,s->catalog.books[s].orEmpty().take(3).mapIndexed{j,b->Book2(b.title,b.isbn,b.publisher,s,"$i,$j")}}.take(6)
            shelf.chunked(2).forEach{pair->
                Row(Modifier.fillMaxWidth().padding(bottom=8.dp).height(IntrinsicSize.Max),horizontalArrangement=Arrangement.spacedBy(8.dp)){
                    pair.forEach{b->
                        Column(Modifier.weight(1f).fillMaxHeight().clickable{pop=HomePop.Save(b.ref,false)}.testTag("new-${b.ref}")){
                            Column(Modifier.weight(1f).fillMaxWidth().padding(14.dp)){
                                Cover(b.isbn,Modifier.align(Alignment.CenterHorizontally).size(66.dp,88.dp),true)
                                Spacer(Modifier.height(10.dp))
                                Para(b.title,16,24,700,webAccent)
                                Para(b.subject+" · 신규 등록 예시",13,20,400,gray9)
                            }
                            Line3()
                        }
                    }
                    if(pair.size==1)Spacer(Modifier.weight(1f))
                }
            }
        }}
        item{Section2("두 목표 비교"){Spacer(Modifier.height(28.dp));GoalCompare(vm,hero)}}
        if(wrong!=null)item{Section2("오답과 새 문제"){
            HomeCard("학습 선택",wrong.title,"오답 ${vm.wrongIndexes(wrong).size}개 · 같은 개념 새 문항"){
                Big("오답 원문","wrong-origin"){vm.showClass("wrong",wrong.id)}
                Big("새 문제","new-question"){vm.study(wrong.id)}
            }
        }}
        item{Section2("$season 기획전"){
            val year=if(date.monthValue<3)date.year-1 else date.year
            HomeCard("${year}학년도 · ${date.monthValue}월","목표별 방학 학습","${p?.grade?:2}학년 기준 · 복습과 선행 범위 비교"){Big("복습·선행 비교","compare-goal"){pop=HomePop.Goals}}
        }}
        item{Section2("쌤 과정 둘러보기"){
            HomeCard("전체 과정","학교급·학년·과목별 탐색","선행, 내신, 대회, 논술, 프로젝트 강좌까지 살펴보세요."){
                Big("전체 쌤 과정 보기",solid=true,modifier=Modifier.fillMaxWidth().padding(top=0.dp)){vm.enter(Filter())}
                Big("학원별 과정 보기"){vm.enter(Filter(mode="academy-groups"))}
            }
        }}
        if(latest!=null)item{Section2("교재 바꾸기"){
            HomeCard("같은 단원",latest.title,"현재 단원의 기초·기본 교재 범위를 비교해요."){Big("교재 비교","compare-book"){pop=HomePop.Compare(latest.subject)}}
        }}
        item{Section2("학교별 기출 특집"){
            val papers=catalog.papers
            val school=p?.school?:"등촌고등학교";val grade=p?.grade?:2
            val list=if(p==null)papers.take(3) else papers.filter{it.school==school&&it.level==p.level&&it.grade==grade}
            list.forEach{paper->
                HomeCard("${paper.year}년 · ${paper.subject}","${paper.school} ${paper.grade}학년 ${paper.term}","시험지 예시 · ${paper.subject} 범위"){
                    Big("시험지 보기","paper"){
                        val exam=catalog.exams.getOrNull(papers.indexOf(paper))?:catalog.exams.first()
                        x.keepStudy(x.study(p).copy(exam=exam.id));vm.page("exam-detail")
                    }
                }
            }
        }}
        if(latest!=null)item{Section2("학습 종료 요약"){
            val n=st!!.answers.size
            HomeCard("학습 종료 요약",latest.title,"푼 문항 ${n}개 · 남은 질문 ${latest.units.size-n}개"){Big("요약 보기","summary"){vm.showClass("result",latest.id)}}
        }}
        item{Section2("그림에서 바로 질문"){
            HomeCard("사진 질문","그림을 보며 1:1 쌤에게 질문","사진을 선택하고 문제와 함께 질문을 작성하세요."){Big("사진 질문 열기",solid=true,modifier=Modifier.fillMaxWidth().padding(top=8.dp)){vm.open()}}
        }}
    }
    when(val s=pop){
        is HomePop.Info->Sheet("교재 정보",{pop=null}){
            Cover(s.book.isbn,Modifier.size(72.dp,96.dp),true)
            Para(s.book.title,18,26,700,modifier=Modifier.padding(top=12.dp));Para(s.book.publisher,13,20,400,gray9)
            Para("제목으로 연결 자료 후보를 검색합니다.",15,22,modifier=Modifier.padding(top=10.dp))
            Wide("교재명으로 자료 찾기"){pop=null;vm.enter(Filter(mode="documents",q=s.book.title))}
        }
        is HomePop.Save->{
            val (i,j)=s.ref.split(",").let{it[0].toInt() to it[1].toInt()}
            val line=catalog.lines[i];val b=catalog.books[line.subject]?.getOrNull(j)
            if(b!=null)Sheet(if(s.season)line.title else b.title,{pop=null}){
                Cover(b.isbn,Modifier.size(72.dp,96.dp),true)
                if(s.season){
                    Para(line.subject+" · $season 특강",13,20,400,gray9,Modifier.padding(top=10.dp))
                    Para(line.desc,15,22,modifier=Modifier.padding(top=8.dp));Para(b.title,15,22,modifier=Modifier.padding(top=8.dp))
                }else{
                    Para(line.subject+" · 교재 등록 예시",13,20,400,gray9,Modifier.padding(top=10.dp))
                    Para("단원 · "+line.title,15,22,modifier=Modifier.padding(top=8.dp))
                }
                Wide("이 교재로 학습에 추가",Modifier.testTag("add-book")){addBook(s.ref)}
                if(s.season)Wide("1:1 쌤 열기",outline=true){pop=null;vm.open(Session(name=line.title,draft="${line.title} · ${b.title} 수업을 시작하고 싶어요."))}
            }
        }
        is HomePop.Compare->Sheet("같은 단원 교재 비교",{pop=null}){
            val subject=five[s.subject]
            catalog.books[subject].orEmpty().take(4).forEachIndexed{j,b->
                HomeCard(if(j==0)"기본" else "추가 교재",b.title,catalog.lines[s.subject].title){Big("교재 보기"){pop=HomePop.Save("${s.subject},$j",false)}}
            }
        }
        HomePop.Goals->Sheet("복습·선행 비교",{pop=null}){GoalCompare(vm,hero)}
        null->{}
    }
}
