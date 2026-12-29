package com.hitel.ssam

// 자료 탐색, 문제집 서가, 교재 목차, 통합 검색, 내 교재 (index.html ssam-catalogue + mobile-learning.js)
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.runtime.*
import androidx.compose.ui.*
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.material3.Text
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.*

private val goals=listOf("전체","개념","유형","내신","선행")
private val types=listOf("전체","쌤","자료","학교 시험 족보")
internal data class Book(val subject:String,val i:Int,val j:Int,val book:CoverBook){val ref get()="$i,$j"}

internal fun allBooks(catalog:Catalog)=catalog.five.flatMapIndexed{i,s->catalog.books[s].orEmpty().mapIndexed{j,b->Book(s,i,j,b)}}
internal fun bookAt(catalog:Catalog,ref:String)=allBooks(catalog).let{all->all.find{it.ref==ref}?:all.first()}

val TutorModel.profile:Profile? get()=explore.profile(book.school,book.grade)

// 과정 열기: 이미 내 수업이면 나의 수업의 쌤 화면으로 간다
fun TutorModel.openCourse(id:String,materials:Boolean=false,bookId:String=""){
    if(explore.catalog.lookup[id]==null)return
    if(!materials&&bookId.isEmpty()&&book.classes.any{it.course.id==id}){openTeacher(id);return}
    explore.filter=explore.filter.copy(selected=id,book=bookId,match="전체",docQuery="",docLimit=8,docType="전체")
    page("academy-detail")
}
fun TutorModel.enter(filter:Filter){explore.filter=filter;page("academies")}

@Composable internal fun Page(vm:TutorModel,title:String,onBack:(()->Unit)?=null,content:LazyListScope.()->Unit){
    val state=rememberLazyListState()
    // 폰의 뒤로도 화면의 뒤로와 같은 곳으로 간다
    BackHandler(onBack!=null){onBack?.invoke()}
    Column(Modifier.fillMaxSize().background(Color.White)){
        TopBar(title,onBack?:{vm.back()})
        LazyColumn(Modifier.fillMaxSize().testTag("page"),state,contentPadding=PaddingValues(start=16.dp,end=16.dp,top=18.dp,bottom=32.dp),content=content)
    }
}

@Composable fun ExploreScreens(vm:TutorModel){
    val page=vm.explore.pages.lastOrNull()?:"books"
    key(page,vm.explore.pages.size){
        when(page){
            "new-village"->NewVillage(vm)
            // 체험 예시는 예전 자료 탐색을 그대로 보여 준다
            "books"->if(vm.explore.example)Discover(vm) else if(Cloud.on("store"))StoreScreens(vm,"store") else Resting(vm,"쌤 책방",true)
            "materials"->Discover(vm)
            "shelf"->Shelf(vm)
            "book-detail"->BookDetail(vm)
            "preview"->if(vm.explore.example)SamplePreview(vm) else Preview(vm)
            "rank"->RankPage(vm)
            "results"->Results(vm)
            "my-books"->MyBooks(vm)
            "school"->if(vm.explore.example)SchoolHome(vm) else if(Cloud.on("exam"))ExamHome(vm) else Resting(vm,"학교 족보",true)
            "school-papers"->if(vm.explore.example)SchoolPapers(vm) else ExamHome(vm)
            "exam-detail"->if(vm.explore.example)ExamDetail(vm) else ExamHome(vm)
            "scope"->Scope(vm)
            "exam-compose"->Compose_(vm)
            "academy-detail"->CourseDetail(vm)
            "notifications"->Notifications(vm)
            "reminder-settings"->ReminderSettings(vm)
            "weekly-plan"->WeeklyPlanPage(vm)
            "print-search"->PrintSearch(vm)
            "print-lesson"->PrintLesson(vm)
            "my-study"->MyStudy(vm)
            "study-summary"->StudySummary(vm)
            "my-dialogues"->Dialogues(vm)
            "my-wrongs"->Wrongs(vm)
            "review-item"->ReviewItem(vm)
            "material-fallback"->Fallback(vm)
            "timed"->Timed(vm)
            "timed-detail"->TimedDetail(vm)
            "timed-lesson"->TimedLesson(vm)
            "timed-result"->TimedResult(vm)
            "personal"->PersonalHome(vm)
            "personal-map"->PersonalMap(vm)
            "personal-unit"->PersonalUnit(vm)
            "personal-help"->PersonalHelp(vm)
            "my-class"->MyClass(vm)
            else->if(page.startsWith("coach:"))CoachPage(vm,page.substringAfter(':')) else if(page.startsWith("coach-of:"))CoachChange(vm,page.substringAfter(':')) else if(page.startsWith("mission:"))MissionPage(vm,page.substringAfter(':')) else if(page=="belong")BelongPage(vm,"공부하는 곳",{vm.back()}){vm.back()} else if(page.startsWith("school-of:"))ExamSchoolPage(vm,page.substringAfter(':')) else if(page.startsWith("exam:"))ExamPage(vm,page.substringAfter(':')) else if(page.startsWith("settings"))SettingsScreens(vm,page) else if(page.startsWith("store"))StoreScreens(vm,page) else FindCourses(vm)
        }
    }
}

@Composable private fun SearchBar(initial:String,onSearch:(String)->Unit){
    var q by remember(initial){mutableStateOf(initial)}
    Row(Modifier.fillMaxWidth().padding(bottom=12.dp),verticalAlignment=Alignment.CenterVertically){
        BasicTextField(q,{q=it},Modifier.weight(1f).testTag("query"),singleLine=true,textStyle=webStyle(15,22,400,webInk),
            keyboardOptions=KeyboardOptions(imeAction=ImeAction.Search),keyboardActions=KeyboardActions(onSearch={onSearch(q.trim())}),
            decorationBox={inner->Box(Modifier.fillMaxWidth().height(42.dp).border(1.dp,Color(0xFFBDBDBD),CircleShape).padding(horizontal=16.dp),contentAlignment=Alignment.CenterStart){
                if(q.isEmpty())Word("교재명, 학교, 단원 검색",15,22,400,Color(0xFF777777));inner()
            }})
        Spacer(Modifier.width(7.dp))
        Box(Modifier.size(55.dp,40.dp).clip(CircleShape).background(webAccent).clickable{onSearch(q.trim())}.testTag("search"),contentAlignment=Alignment.Center){Word("검색",14,22,600,Color.White)}
    }
}
fun TutorModel.search(q:String){explore.browse=explore.browse.copy(query=q,type="전체");page("results")}

@Composable private fun Discover(vm:TutorModel){
    val x=vm.explore;val catalog=x.catalog;val p=vm.profile
    val books=remember{allBooks(catalog)}
    val rail=remember(p){catalog.rail(p)}
    Page(vm,"자료 탐색"){
        item{SearchBar(x.browse.query){vm.search(it)}}
        item{Muted13("교재·학교 기출·수업을 함께 찾아보세요.")}
        item{
            Column(Modifier.fillMaxWidth().padding(top=20.dp)){
                Line3()
                Row(Modifier.fillMaxWidth().padding(top=16.dp,bottom=12.dp),verticalAlignment=Alignment.CenterVertically){
                    Text("대표 교재",Modifier.weight(1f),style=webStyle(20,28,700,webInk))
                    Box(Modifier.clickable{vm.page("shelf")}.padding(vertical=4.dp)){Word("서가 보기 ›",13,22,400,webAccent)}
                }
                Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),horizontalArrangement=Arrangement.spacedBy(12.dp)){
                    books.filter{it.j==0}.forEach{b->
                        Column(Modifier.width(111.dp).clickable{x.browse=x.browse.copy(book=b.ref);vm.page("book-detail")}){
                            Cover(b.book.isbn,Modifier.size(111.dp,148.dp),true)
                            Text(b.book.title,Modifier.padding(top=7.dp).height(40.dp),style=webStyle(14,20,600,webInk),maxLines=2,overflow=TextOverflow.Ellipsis)
                            Word(b.subject+(if(b.book.publisher.isNotEmpty())" · "+b.book.publisher else ""),12,22,400,webMuted)
                        }
                    }
                }
                Spacer(Modifier.height(16.dp));Line3()
            }
        }
        item{Block("과목별 자료"){
            Column(verticalArrangement=Arrangement.spacedBy(8.dp)){
                catalog.five.chunked(2).forEach{pair->Row(horizontalArrangement=Arrangement.spacedBy(8.dp)){
                    pair.forEach{s->
                        val shape=RoundedCornerShape(7.dp)
                        Row(Modifier.weight(1f).height(67.dp).clip(shape).border(1.dp,line3,shape).clickable{x.browse=x.browse.copy(subject=s,goal="전체");vm.page("shelf")}
                            .padding(horizontal=12.dp).testTag("subject-$s"),verticalAlignment=Alignment.CenterVertically){
                            Box(Modifier.size(34.dp).background(webSoft,RoundedCornerShape(6.dp)),contentAlignment=Alignment.Center){Icon24(tilePaths.getValue(s),Color(0xFF6D6D6D),19.dp)}
                            Spacer(Modifier.width(9.dp))
                            Column{Word(s,16,23,700);Word("${books.count{it.subject==s}}권 · 교재 탐색",13,20,400,webMuted)}
                        }
                    }
                    if(pair.size==1)Spacer(Modifier.weight(1f))
                }}
            }
        }}
        item{Block("목적으로 찾기"){
            Pills(goals,x.browse.goal){x.browse=x.browse.copy(goal=it)}
            TextLink("선택한 서가 보기",Modifier.padding(top=16.dp)){vm.page("shelf")}
        }}
        item{Block("쌤과 연결된 교재"){
            Row(horizontalArrangement=Arrangement.spacedBy(7.dp)){
                listOf("교재로 찾기" to "documents","교재가 있는 과정" to "linked").forEach{(label,mode)->
                    Box(Modifier.height(36.dp).clip(CircleShape).border(1.dp,line3,CircleShape).clickable{vm.enter(Filter(mode=mode))}.padding(horizontal=13.dp),contentAlignment=Alignment.Center){Word(label,13,22,500,Color(0xFF444444))}
                }
            }
            Row(Modifier.fillMaxWidth().padding(top=6.dp,bottom=8.dp).horizontalScroll(rememberScrollState()).height(IntrinsicSize.Max),horizontalArrangement=Arrangement.spacedBy(10.dp)){
                rail.forEach{c->
                    Column(Modifier.width(154.dp).fillMaxHeight().clip(RoundedCornerShape(12.dp)).background(Color(0xFFEEECFD)).clickable{vm.openCourse(c.id)}.padding(horizontal=13.dp,vertical=18.dp)){
                        Para("${c.subject} · 특별강좌",12,18,400,Color(0xFF3F3A82))
                        Para(c.shortName(),16,23,700,Color(0xFF35317A),Modifier.padding(top=2.dp,bottom=6.dp))
                        Para("${durationWeeks(c)}주 · 연결 자료 후보 ${comma(catalog.refsOf(c).size)}건",12,17,400,Color(0xFF3F3A82))
                        Word("›",20,22,400,chevron)
                    }
                }
            }
            if(rail.isEmpty())Para("현재 조건의 특강이 없어요.",14,21,400,Color(0xFF454D61),Modifier.padding(vertical=14.dp))
            TextLink("모든 쌤 과정 보기"){vm.page("academies")}
        }}
        item{if(x.example)PopularBlocks(vm) else Block("학교 시험 자료"){TextLink("학교 시험 족보에서 찾기 ›"){vm.page("school")}}}
    }
}

@Composable private fun BookRow(vm:TutorModel,b:Book){
    CatRow(b.book.title,b.subject+" · 교재 목차 보기",{vm.explore.browse=vm.explore.browse.copy(book=b.ref);vm.page("book-detail")},Modifier.testTag("book")){
        Cover(b.book.isbn,Modifier.size(50.dp,72.dp))
    }
}
// 교재가 있는 과정 (웹 shelf)
internal fun LazyListScope.shelfBlock(vm:TutorModel,matched:List<KCourse>,subject:String,goal:String){
    if(matched.isEmpty())return
    item{KbHeading("교재가 있는 과정 ${comma(matched.size)}개","전체 보기 ›"){vm.enter(Filter(mode="linked",subject=subject,goal=goal))}}
    items(matched.take(3),key={"shelf-"+it.id}){c->CourseRow(c,vm.explore.catalog.refsOf(c).size){vm.openCourse(c.id)}}
}

@Composable private fun Shelf(vm:TutorModel){
    val x=vm.explore;val catalog=x.catalog;val p=vm.profile;val s=x.browse
    val books=remember(s.subject,s.goal,p){
        allBooks(catalog).filter{(s.subject=="전체"||it.subject==s.subject)&&catalog.bookMatches(it.book.title,p)&&when(s.goal){
            "개념"->Regex("개념|기본|입문|원리").containsMatchIn(it.book.title);"유형"->Regex("유형|문제|실전").containsMatchIn(it.book.title)
            "내신"->Regex("내신|시험|평가").containsMatchIn(it.book.title);"선행"->Regex("선행|심화").containsMatchIn(it.book.title);else->true}}
    }
    val matched=remember(s.subject,s.goal,p){catalog.shelf(p,s.subject,s.goal)}
    Page(vm,"문제집 서가"){
        item{Pills(listOf("쌤","교재","기출"),"",Modifier.padding(bottom=19.dp)){
            if(it=="쌤")vm.enter(Filter(mode="linked",subject=s.subject,goal=s.goal)) else if(it=="기출")vm.page("school")
        }}
        item{Pills(listOf("전체")+catalog.five,s.subject,Modifier.padding(bottom=19.dp)){x.browse=s.copy(subject=it)}}
        item{Pills(goals,s.goal,Modifier.padding(bottom=18.dp)){x.browse=s.copy(goal=it)}}
        item{Muted13("표지로 보는 교재 ${books.size}권 · 표지를 눌러 단원을 선택하세요.")}
        items(books,key={it.ref}){BookRow(vm,it)}
        shelfBlock(vm,matched,s.subject,s.goal)
        if(books.isEmpty()&&matched.isEmpty())item{Empty("일치하는 자료가 없어요. 검색어나 필터를 바꿔 주세요.")}
    }
}

@Composable private fun BookDetail(vm:TutorModel){
    val x=vm.explore;val catalog=x.catalog;val p=vm.profile
    val b=remember(x.browse.book){bookAt(catalog,x.browse.book)}
    val course=catalog.subjectCourse(b.subject)
    val matched=remember(b.subject,p){catalog.shelf(p,b.subject,"전체")}
    Page(vm,"교재 목차"){
        item{BookHero(b.book.isbn,b.book.title,b.subject+" · 판본별 연결 단원 예시")}
        item{Block("단원 선택",Modifier){
            course?.units.orEmpty().forEachIndexed{n,u->
                Column(Modifier.fillMaxWidth().clickable{x.unit=n;x.browse=x.browse.copy(course=course?.id.orEmpty());vm.page("preview")}){
                    Row(Modifier.fillMaxWidth().padding(vertical=12.dp),verticalAlignment=Alignment.CenterVertically){
                        Box(Modifier.size(32.dp).background(webSoft,CircleShape),contentAlignment=Alignment.Center){Word("%02d".format(n+1),12,18,600,webMuted)}
                        Spacer(Modifier.width(12.dp))
                        Column(Modifier.weight(1f)){Para(u.name,16,23,600);Muted13("${n+1}단원 · 과외 범위 선택")}
                        Word("›",15,22)
                    }
                    Line3()
                }
            }
        }}
        item{
            Wide("단원 범위 고르기"){x.keepStudy(x.study(p).copy(book=b.ref,scope=emptyList()));vm.page("scope")}
            Wide("이 교재로 학습에 추가",Modifier.testTag("pick-add"),outline=true){
                if(x.example){vm.addClass(b.ref);x.classFilter="all";vm.page("my-class")}
                else{
                    if(b.ref !in x.kept.owned)x.kept=x.kept.copy(owned=x.kept.owned+b.ref)
                    vm.page("my-books")
                }
            }
        }
        shelfBlock(vm,matched,b.subject,"전체")
    }
}

@Composable private fun Preview(vm:TutorModel){
    val x=vm.explore;val catalog=x.catalog
    val b=remember(x.browse.book){bookAt(catalog,x.browse.book)}
    val course=catalog.subjectCourse(b.subject)?:catalog.samples.first()
    val u=course.units.getOrElse(x.unit){course.units.first()}
    Page(vm,"단원 선택"){
        item{BookHero(b.book.isbn,b.book.title,b.subject+" · "+u.name+" · 연결 단원 예시")}
        item{Block("다른 단원"){
            course.units.forEachIndexed{n,v->TextLink("${n+1}. ${v.name}"){x.unit=n}}
        }}
        item{Wide("이 단원으로 공부하기"){x.material=Material(b.book.title,b.subject,u.name,emptyList(),b.ref)}}
    }
}

@Composable private fun DocCompact(vm:TutorModel,index:Int){
    val catalog=vm.explore.catalog;val d=catalog.docs[index]
    Column(Modifier.fillMaxWidth().clickable{vm.explore.docSheet=index}){
        Column(Modifier.padding(vertical=12.dp)){
            val cover=catalog.coverOf(d)
            if(cover!=null)Cover(cover.isbn,Modifier.size(23.dp,30.dp)) else Icon24(paperPath,webInk,23.dp,1.5f)
            Para(d.shown(),15,22,700)
            Para("${d.type} · 연결 과정 ${catalog.linkedCourses(index).size}개",12,19,400,webMuted)
            Word("›",24,32,400,chevron)
        }
        Line3()
    }
}

@Composable private fun Results(vm:TutorModel){
    val x=vm.explore;val catalog=x.catalog;val p=vm.profile;val s=x.browse
    val q=s.query.lowercase()
    val books=remember(q,s.subject,p){allBooks(catalog).filter{(s.subject=="전체"||it.subject==s.subject)&&(q.isEmpty()||(it.subject+" "+it.book.title).lowercase().contains(q))&&catalog.bookMatches(it.book.title,p)}}
    val exams=remember(q,s.subject,p){catalog.exams.filter{e->(s.subject=="전체"||e.subject==s.subject)&&(q.isEmpty()||listOf(e.school,e.level,e.grade,e.subject,e.year,e.term).joinToString(" ").lowercase().contains(q))
        &&(p==null||e.school==p.school&&e.level==p.level&&e.grade==p.grade)}}
    val courses=remember(q,s.subject,s.type,p){if(q.isBlank()||s.type !in listOf("전체",if(x.example)"수업" else "쌤"))emptyList() else catalog.searchCourses(q,p,s.subject)}
    val docs=remember(q,s.subject,s.type,p){if(q.isBlank()||s.type !in listOf("전체",if(x.example)"문제집" else "자료"))emptyList() else catalog.searchDocs(q,p,s.subject)}
    Page(vm,"통합 검색 결과"){
        item{SearchBar(s.query){vm.explore.browse=s.copy(query=it,type="전체")}}
        item{Pills(if(x.example)listOf("전체","문제집","학교 시험 족보","수업") else types,s.type,Modifier.padding(bottom=19.dp)){x.browse=s.copy(type=it)}}
        item{Pills(listOf("전체")+catalog.five,s.subject,Modifier.padding(bottom=18.dp)){x.browse=s.copy(subject=it)}}
        item{Muted13("검색어 · ${s.query}"+(if(p!=null)" · ${p.school} ${p.grade}학년 반영" else ""))}
        if(courses.isNotEmpty()){
            item{KbHeading("쌤 ${comma(courses.size)}개","모두 보기 ›"){vm.enter(Filter(q=s.query))}}
            items(courses.take(2),key={"q-"+it.id}){c->CourseRow(c,catalog.refsOf(c).size){vm.openCourse(c.id)}}
        }
        if(docs.isNotEmpty()){
            item{KbHeading("연결 자료 ${comma(docs.size)}건","모두 보기 ›"){vm.enter(Filter(mode="documents",q=s.query))}}
            items(docs.take(3),key={"d-$it"}){DocCompact(vm,it)}
        }
        if(x.example&&(s.type=="전체"||s.type=="수업"))item{
            val found=vm.sampleMatches(s.subject,q)
            Block("수업 ${found.size}개"){
                found.forEach{SampleRow(vm,it)}
                if(found.isEmpty())Empty("일치하는 자료가 없어요. 검색어나 필터를 바꿔 주세요.")
            }
        }
        if(s.type=="전체"||s.type==(if(x.example)"문제집" else "자료"))item{Block("문제집 ${books.size}권"){
            books.forEach{BookRow(vm,it)}
            if(books.isEmpty())Empty("일치하는 자료가 없어요. 검색어나 필터를 바꿔 주세요.")
        }}
        if(!x.example&&(s.type=="전체"||s.type=="학교 시험 족보"))item{Block("학교 족보"){TextLink(if(s.query.isBlank())"학교 족보에서 찾기 ›" else "학교 족보에서 '${s.query}' 찾기 ›"){x.exams.query=s.query;vm.page("school")}}}
        if(x.example&&(s.type=="전체"||s.type=="학교 시험 족보"))item{Block("학교 시험 자료 ${exams.size}개"){
            exams.forEach{PaperRow(vm,it,false)}
            if(exams.isEmpty())Empty("일치하는 자료가 없어요. 검색어나 필터를 바꿔 주세요.")
        }}
    }
}

@Composable private fun MyBooks(vm:TutorModel){
    val x=vm.explore;val catalog=x.catalog
    val all=remember{allBooks(catalog)}
    val owned=(x.kept.ownedIndex.map{"$it,0"}+x.kept.owned+(if(x.example)vm.demo.added else emptyList())).distinct().mapNotNull{ref->all.find{it.ref==ref}}
    Column(Modifier.fillMaxSize().background(Color.White)){
        TopBar("내 교재",{vm.back()})
        LazyColumn(Modifier.fillMaxSize().testTag("page"),contentPadding=PaddingValues(start=16.dp,end=16.dp,top=12.dp,bottom=32.dp)){
            item{Column{MyFiles(vm)}}
            item{Muted13("설정에서 고른 보유 교재와 학습에 추가한 교재만 모았어요.")}
            item{Row(Modifier.padding(vertical=14.dp),horizontalArrangement=Arrangement.spacedBy(8.dp)){
                BoxBtn("보유 교재 설정",size=15,height=42.dp){vm.page("settings-books")}
                BoxBtn(if(x.example)"자료 탐색에서 교재 고르기" else "쌤 책방에서 고르기",size=15,height=42.dp){vm.page("books")}
            }}
            if(owned.isEmpty())item{Empty("아직 내 교재가 없어요. 보유 교재를 설정하거나 책방에서 골라 보세요.")}
            else item{Block("보유·추가 교재 ${owned.size}권"){owned.forEach{BookRow(vm,it)}}}
        }
    }
}
