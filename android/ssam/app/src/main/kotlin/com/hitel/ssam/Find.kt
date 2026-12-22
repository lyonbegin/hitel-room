package com.hitel.ssam

// 쌤 찾기와 쌤 상세 (course-catalog.js의 list, detail)
import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.runtime.*
import androidx.compose.ui.*
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.*
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Text

private val slate=Color(0xFF586174)
private val countInk=Color(0xFF454D61)

@Composable private fun Input(value:String,hint:String,modifier:Modifier=Modifier,pill:Boolean=true,onChange:(String)->Unit){
    val shape=if(pill)CircleShape else RoundedCornerShape(5.dp)
    BasicTextField(value,onChange,modifier,singleLine=true,textStyle=webStyle(13,20,400,webInk),decorationBox={inner->
        Box(Modifier.fillMaxWidth().height(if(pill)40.dp else 42.dp).border(1.dp,Color(0xFFBDBDBD),shape).padding(horizontal=if(pill)14.dp else 10.dp),contentAlignment=Alignment.CenterStart){
            if(value.isEmpty())Word(hint,13,20,400,Color(0xFF777777));inner()
        }
    })
}
private fun gradeLabel(v:String)=if(v=="전체")v else "${v}학년"
private fun termName(v:String)=when(v){"전체"->v;"1"->"1학기";"2"->"2학기";"방학"->"방학";else->"학기 미지정"}

@Composable private fun DocRow(vm:TutorModel,index:Int){
    val catalog=vm.explore.catalog;val d=catalog.docs[index]
    Column(Modifier.fillMaxWidth().clickable{vm.explore.docSheet=index}.testTag("doc")){
        Row(Modifier.fillMaxWidth().padding(vertical=12.dp),verticalAlignment=Alignment.CenterVertically){
            val cover=catalog.coverOf(d)
            if(cover!=null)Cover(cover.isbn,Modifier.size(52.dp,70.dp)) else Tile(52.dp,70.dp)
            Spacer(Modifier.width(12.dp))
            Column(Modifier.weight(1f)){Para(d.shown(),16,23,600);Muted13("${d.type} · 연결 과정 ${catalog.linkedCourses(index).size}개")}
            Spacer(Modifier.width(10.dp));Word("›",21,32,400,Color(0xFF777777))
        }
        Line3()
    }
}
// 과정 카드 (.kb-listing)
@Composable private fun CourseCard(vm:TutorModel,c:KCourse){
    val x=vm.explore;val refs=x.catalog.refsOf(c).size;val on=c.id in x.kept.saved
    Column(Modifier.fillMaxWidth()){
        Row(Modifier.fillMaxWidth().padding(top=16.dp,bottom=16.dp)){
            Box(Modifier.size(52.dp,70.dp).background(webSoft,RoundedCornerShape(3.dp)),contentAlignment=Alignment.Center){SubjectIcon(c.subject,Color(0xFF777777),26.dp)}
            Spacer(Modifier.width(12.dp))
            Column(Modifier.weight(1f)){
                Muted13(c.badge())
                Para(c.shownTitle(),17,24,600,modifier=Modifier.padding(top=2.dp).clickable{vm.openCourse(c.id)}.testTag("card"))
                Muted13(if(refs>0)"연결 자료 후보 ${comma(refs)}건" else "${durationWeeks(c)}주 학습 계획",Modifier.padding(top=6.dp))
                Box(Modifier.padding(top=5.dp).height(30.dp).clickable{x.kept=x.kept.copy(saved=if(on)x.kept.saved-c.id else x.kept.saved+c.id)},contentAlignment=Alignment.CenterStart){
                    Word(if(on)"관심 저장됨" else "관심 저장",13,22,500,webAccent)
                }
            }
        }
        Line3()
    }
}
@Composable private fun Field2(label:String,value:String,options:List<String>,modifier:Modifier,show:(String)->String={it},onPick:(String)->Unit){
    Column(modifier){
        Word(label,13,22,500,webMuted)
        Spacer(Modifier.height(11.dp))
        WebSelect(value,options,Modifier.fillMaxWidth().testTag("select-$label"),show=show,onPick=onPick)
    }
}
@Composable private fun Count(before:String,number:String,after:String){
    Text(buildAnnotatedString{append(before);withStyle(SpanStyle(fontWeight=FontWeight.Bold)){append(number)};append(after)},
        Modifier.padding(vertical=14.dp).testTag("count"),style=webStyle(14,21,400,countInk))
}

@Composable private fun AcademyGroup(vm:TutorModel,academy:String,source:Source,courses:List<KCourse>){
    val catalog=vm.explore.catalog
    var open by remember(academy){mutableStateOf(false)}
    val uri=LocalUriHandler.current
    Column(Modifier.fillMaxWidth()){
        Row(Modifier.fillMaxWidth().clickable{open=!open}.padding(vertical=16.dp).heightIn(min=44.dp).testTag("academy"),verticalAlignment=Alignment.CenterVertically){
            Para(academy,15,22,700,modifier=Modifier.weight(1f));Word("${courses.size}개 과정",13,20,400,slate)
        }
        if(open){
            val ordered=courses.sortedWith(compareBy<KCourse>({it.level},{it.grade},{it.term}))
            val refSets=ordered.map{c->catalog.refsOf(c).map{it/10}.toSet()}.filter{it.isNotEmpty()}
            val common=if(refSets.isEmpty())emptyList() else refSets.reduce{a,b->a intersect b}.toList()
            val status=mapOf("historical_report" to "과거 공고 · 현재 개설 확인 필요","official_course_list" to "공식 과정 목록","supplementary_reference" to "보충 참고 · 개설 미확인")[source.status]?:"확인 필요"
            Muted13(status+" · 조사 "+source.date)
            Row(horizontalArrangement=Arrangement.spacedBy(12.dp)){
                source.urls.filter{it.startsWith("https://")}.forEachIndexed{i,u->
                    Box(Modifier.clickable{runCatching{uri.openUri(u)}}.padding(vertical=8.dp)){Word("출처 ${i+1}",13,20,400,webAccent)}
                }
            }
            Muted13("공통 연결 자료 후보 ${common.size}건")
            common.take(3).forEach{DocRow(vm,it)}
            ordered.take(6).forEach{CourseCard(vm,it)}
            if(ordered.size>6)Wide("이 학원 과정 모두 보기 ›",outline=true){vm.enter(Filter(q=academy))}
            Spacer(Modifier.height(12.dp))
        }
        Line3()
    }
}

@Composable fun FindCourses(vm:TutorModel){
    val x=vm.explore;val catalog=x.catalog;val f=x.filter
    fun set(next:Filter){x.filter=next}
    val documents=f.mode=="documents";val groups=f.mode=="academy-groups"
    val found=remember(f.mode,f.level,f.grade,f.term,f.subject,f.goal,f.kind,f.saved,f.q,x.kept.saved){
        if(documents||groups)emptyList() else catalog.filtered(f,x.kept.saved.toSet())}
    val docs=remember(f.mode,f.q){if(documents)catalog.findDocs(f.q) else emptyList()}
    val academies=remember(groups){
        if(!groups)emptyList() else{
            val map=LinkedHashMap<String,Pair<Source,MutableList<KCourse>>>()
            catalog.courses.forEach{c->c.sources.forEach{i->
                val s=catalog.sources[i];val row=map.getOrPut(s.academy){s to mutableListOf()}
                if(c !in row.second)row.second+=c
            }}
            map.entries.toList()
        }
    }
    var more by remember{mutableStateOf(false)}
    Page(vm,"쌤 찾기","‹"){
        item{Pills(listOf("과정 전체","학원별 과정","교재로 찾기","신규 특강","교재 연결"),
            mapOf("all" to "과정 전체","academy-groups" to "학원별 과정","documents" to "교재로 찾기","new" to "신규 특강","linked" to "교재 연결").getValue(f.mode),Modifier.padding(bottom=15.dp),true){
            set(Filter(mode=mapOf("과정 전체" to "all","학원별 과정" to "academy-groups","교재로 찾기" to "documents","신규 특강" to "new","교재 연결" to "linked").getValue(it)))
        }}
        item{Column(Modifier.fillMaxWidth().padding(top=4.dp)){
            Word(if(documents)"교재 검색" else "강좌 검색",13,22,500,webMuted)
            Spacer(Modifier.height(5.dp))
            Input(f.q,if(documents)"교재명 또는 문서 번호" else "강좌명, 교재명, 단원으로 검색",Modifier.testTag("course-query")){set(f.copy(q=it,limit=24))}
            if(!documents){
                val narrowed=listOf(f.level,f.grade,f.term,f.subject,f.goal,f.kind).any{it!="전체"}
                val show=f.mode!="new"||more||narrowed
                if(f.mode=="new")TextLink("학교급 · 과목 · 목표로 좁히기 "+if(show)"▴" else "▾",size=13){more=!more}
                if(show){
                    val max=if(f.level=="초등")6 else if(f.level=="중등"||f.level=="고등")3 else 0
                    Column(Modifier.padding(top=12.dp),verticalArrangement=Arrangement.spacedBy(20.dp)){
                        Row(horizontalArrangement=Arrangement.spacedBy(8.dp)){
                            Field2("학교급",f.level,listOf("전체")+courseLevels,Modifier.weight(1f)){set(f.copy(level=it,grade="전체",limit=24))}
                            Field2("학년",f.grade,listOf("전체")+(1..max).map{"$it"},Modifier.weight(1f),::gradeLabel){set(f.copy(grade=it,limit=24))}
                        }
                        Row(horizontalArrangement=Arrangement.spacedBy(8.dp)){
                            Field2("학기",f.term,listOf("전체","1","2","방학","0"),Modifier.weight(1f),::termName){set(f.copy(term=it,limit=24))}
                            Field2("과목",f.subject,listOf("전체")+catalog.subjects,Modifier.weight(1f)){set(f.copy(subject=it,limit=24))}
                        }
                        Row(horizontalArrangement=Arrangement.spacedBy(8.dp)){
                            Field2("목표",f.goal,listOf("전체")+goalText.keys,Modifier.weight(1f),{goalText[it]?:it}){set(f.copy(goal=it,limit=24))}
                            Field2("과정 구분",f.kind,listOf("전체","교과 과정","특별강좌"),Modifier.weight(1f)){set(f.copy(kind=it,limit=24))}
                        }
                    }
                }
            }
            Row(Modifier.padding(top=24.dp,bottom=13.dp),horizontalArrangement=Arrangement.spacedBy(8.dp)){
                if(!documents)BoxBtn(if(f.saved)"관심 과정만 보는 중" else "관심 과정",color=Color(0xFF333333),weight=500){set(f.copy(saved=!f.saved,limit=24))}
                BoxBtn("필터 초기화",color=Color(0xFF333333),weight=500){set(Filter(selected=f.selected))}
            }
            Line3()
        }}
        when{
            groups->{
                item{Para("출처에 학원이 명시된 과정만 묶었어요. 자체 과정은 포함하지 않습니다.",14,21,400,countInk,Modifier.padding(vertical=14.dp))}
                items(academies,key={"a-"+it.key}){AcademyGroup(vm,it.key,it.value.first,it.value.second)}
            }
            documents->{
                item{Count("교재와 자료 후보 ",comma(docs.size),"건")}
                items(docs.take(f.limit),key={"d-$it"}){DocRow(vm,it)}
                if(docs.size>f.limit)item{Wide("더 보기",outline=true){set(f.copy(limit=f.limit+24))}}
                if(docs.isEmpty())item{Para("다른 교재명이나 문서 번호를 입력해 보세요.",14,21)}
            }
            else->{
                item{Count("총 ",comma(found.size),"개 · ${minOf(found.size,f.limit)}개 표시")}
                items(found.take(f.limit),key={"c-"+it.id}){CourseCard(vm,it)}
                if(found.isEmpty())item{Para("조건에 맞는 과정이 없습니다. 필터를 바꿔 보세요.",14,21,400,countInk)}
                if(found.size>f.limit)item{Wide("더 보기",outline=true){set(f.copy(limit=f.limit+24))}}
            }
        }
    }
}

@Composable private fun Section(title:String,content:@Composable ColumnScope.()->Unit){
    Column(Modifier.fillMaxWidth()){
        Column(Modifier.padding(vertical=16.dp)){if(title.isNotEmpty())Para(title,20,28,700);content()}
        Line3()
    }
}
@Composable private fun Tag(text:String){
    Box(Modifier.background(webSoft,RoundedCornerShape(4.dp)).padding(horizontal=7.dp,vertical=3.dp)){Word(text,12,22,500,Color(0xFF555555))}
}
@Composable private fun ThumbRow(vm:TutorModel,c:KCourse){
    val refs=vm.explore.catalog.refsOf(c).size
    Column(Modifier.fillMaxWidth().clickable{vm.openCourse(c.id)}){
        Row(Modifier.fillMaxWidth().padding(vertical=12.dp),verticalAlignment=Alignment.CenterVertically){
            Box(Modifier.size(52.dp,70.dp).background(webSoft,RoundedCornerShape(3.dp)),contentAlignment=Alignment.Center){SubjectIcon(c.subject,Color(0xFF777777),26.dp)}
            Spacer(Modifier.width(12.dp))
            Column(Modifier.weight(1f)){
                Muted13(c.badge());Para(c.shownTitle(),16,23,700);Muted13(if(refs>0)"연결 자료 후보 ${comma(refs)}건" else "${durationWeeks(c)}주 학습 계획")
            }
            Word("›",21,32,400,Color(0xFF777777))
        }
        Line3()
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable fun CourseDetail(vm:TutorModel){
    val x=vm.explore;val catalog=x.catalog;val f=x.filter;val p=vm.profile
    val c=catalog.lookup[f.selected]?:catalog.courses.first()
    val uri=LocalUriHandler.current
    val refs=catalog.refsOf(c)
    val mine=vm.book.classes.find{it.course.id==c.id}
    val saved=c.id in x.kept.saved
    val bookId=f.book.ifEmpty{x.kept.books[c.id].orEmpty()}
    val chosen=refs.map{catalog.docOf(it)}.find{it.id==bookId}
    val weeks=weeklyPlan(c)
    val doneDays=mine?.days?.count{it.done}?:0
    val doneWeeks=doneDays/7
    var week by remember(c.id){mutableIntStateOf(-1)}
    var drop by remember(c.id){mutableStateOf(false)}
    val (sameSubject,related)=remember(c.id,p){catalog.related(c,p)}
    fun objective(i:Int):Triple<String,String,String>{
        val key=if(refs.isEmpty())null else refs[i%refs.size]
        val d=chosen?:key?.let{catalog.docOf(it)}
        return Triple(d?.shown().orEmpty(),key?.let{catalog.matchOf(it)}.orEmpty(),if("내신" in c.goals&&i==2)"시험 범위와 겹치는 문항을 먼저 확인" else "")
    }
    fun ask(topic:String)=vm.askAbout(c.title,topic)
    Page(vm,"쌤 상세","‹ 목록"){
        item{Section(""){
            Row{
                Box(Modifier.size(72.dp,96.dp).background(webSoft,RoundedCornerShape(3.dp)),contentAlignment=Alignment.Center){SubjectIcon(c.subject,Color(0xFF777777),26.dp)}
                Spacer(Modifier.width(12.dp))
                Column(Modifier.weight(1f)){
                    Row(horizontalArrangement=Arrangement.spacedBy(7.dp)){Tag(c.levelLabel());Tag(c.subject)}
                    Para(c.shownTitle(),21,29,700,modifier=Modifier.padding(top=7.dp))
                    Muted13(c.kind+" · "+c.goals.joinToString(" / "){goalText[it]?:it},Modifier.padding(top=6.dp))
                    Muted13("${doneWeeks}주 완료",Modifier.padding(top=6.dp))
                }
            }
            if(chosen!=null)Muted13("선택 교재 · "+chosen.shown(),Modifier.padding(top=8.dp))
            FlowRow(Modifier.padding(top=12.dp),horizontalArrangement=Arrangement.spacedBy(8.dp),verticalArrangement=Arrangement.spacedBy(8.dp)){
                BoxBtn(if(mine!=null)"현재 문항 이어가기" else "첫 수업 열기",Modifier.testTag("first"),solid=true,weight=500){vm.startCourse(c)}
                if(mine!=null)BoxBtn("학습 계획 보기",color=Color(0xFF333333),weight=500){vm.openLearning("plan")}
                BoxBtn(if(saved)"관심 저장 해제" else "관심 과정 저장",color=Color(0xFF333333),weight=500){x.kept=x.kept.copy(saved=if(saved)x.kept.saved-c.id else x.kept.saved+c.id)}
                BoxBtn(if(mine!=null)"학습에서 빼기" else "이 쌤과 공부하기",Modifier.testTag("enroll"),color=Color(0xFF333333),weight=500){
                    if(mine!=null)drop=true else{vm.addCatalog(c,chosen?.shown().orEmpty());if(chosen!=null)x.kept=x.kept.copy(books=x.kept.books+(c.id to chosen.id));vm.openTeacher(c.id)}
                }
                BoxBtn("1:1 쌤에게 질문",solid=true,weight=500){ask(chosen?.shown()?:c.focus)}
                BoxBtn("함께 수강하기",color=Color(0xFF333333),weight=500){vm.together(c,chosen?.shown().orEmpty())}
            }
        }}
        item{Section("${durationWeeks(c)}주 학습 계획"){
            Para("과정별 ${durationWeeks(c)}주 · ${durationWeeks(c)*7}일 구성입니다. 교재와 단원은 연결 후보이므로 판본과 범위를 확인하세요.",13,20,400,slate,Modifier.padding(top=6.dp,bottom=6.dp))
            weeks.forEachIndexed{i,text->
                val (bookTitle,unit,priority)=objective(i)
                val meta=listOf(if(bookTitle.isNotEmpty())"교재 후보 · $bookTitle" else "",if(unit.isNotEmpty())"단원 · $unit" else "",priority).filter{it.isNotEmpty()}.joinToString(" / ")
                Row(Modifier.fillMaxWidth().padding(vertical=10.dp),verticalAlignment=Alignment.CenterVertically){
                    Row(Modifier.weight(1f).clickable{week=i}.testTag("week$i"),verticalAlignment=Alignment.CenterVertically){
                        Box(Modifier.size(27.dp).background(webSoft,CircleShape),contentAlignment=Alignment.Center){Word(if(i<doneWeeks)"✓" else "${i+1}",14,20,600,Color(0xFF444444))}
                        Spacer(Modifier.width(9.dp))
                        Column(Modifier.weight(1f)){
                            Text(buildAnnotatedString{withStyle(SpanStyle(color=webAccent,fontWeight=FontWeight.Bold)){append("${i+1}주  ")};append(text)},style=webStyle(14,21,400,webInk))
                            if(meta.isNotEmpty())Para(meta,12,18,400,slate,Modifier.padding(top=6.dp))
                        }
                    }
                    Spacer(Modifier.width(8.dp))
                    BoxBtn("질문"){ask(text+if(bookTitle.isNotEmpty())" · $bookTitle" else "")}
                }
                Line3()
            }
        }}
        if(refs.isEmpty())item{Section("연결 교재와 자료 0"){
            Muted13("현재 연결된 자료가 없습니다. 같은 과목의 다른 과정도 살펴보세요.",Modifier.padding(vertical=6.dp))
            TextLink("연결 교재가 있는 과정 찾기 ›",size=13){vm.enter(Filter(mode="linked",subject=c.subject))}
        }} else{
            val query=cleanText(f.docQuery)
            val result=refs.filter{k->(f.match=="전체"||catalog.matchOf(k)==f.match)&&(query.isEmpty()||cleanText(catalog.docOf(k).title).contains(query))&&(f.docType=="전체"||catalog.docOf(k).type==f.docType)}
            item{
                Column(Modifier.fillMaxWidth().padding(top=16.dp)){
                    Para("연결 교재와 자료  ${comma(refs.size)}",20,28,700)
                    Muted13("제목 기준으로 연결한 후보입니다. 판본과 범위를 확인하세요.",Modifier.padding(top=6.dp,bottom=2.dp))
                    val counts=refs.map{catalog.matchOf(it)}.groupingBy{it}.eachCount()
                    val labels=linkedMapOf("전체 ${comma(refs.size)}" to "전체")
                    counts.forEach{(k,v)->labels["$k ${comma(v)}"]=k}
                    Pills(labels.keys.toList(),labels.entries.first{it.value==f.match||f.match !in labels.values}.key,Modifier.padding(bottom=18.dp),true){x.filter=f.copy(match=labels.getValue(it),docLimit=8)}
                    Row(verticalAlignment=Alignment.CenterVertically){
                        Input(f.docQuery,"이 과정에서 교재 찾기",Modifier.weight(1f),false){x.filter=f.copy(docQuery=it,docLimit=8)}
                        Spacer(Modifier.width(6.dp))
                        WebSelect(f.docType,listOf("전체")+refs.map{catalog.docOf(it).type}.distinct(),Modifier.width(136.dp),42.dp,Color(0xFFCCCCCC)){x.filter=f.copy(docType=it,docLimit=8)}
                    }
                    if(chosen!=null){
                        val current=mine!=null&&x.kept.books[c.id]==chosen.id
                        Column(Modifier.padding(top=14.dp).fillMaxWidth().background(webTint,RoundedCornerShape(8.dp)).padding(14.dp).testTag("selected")){
                            Muted13(if(current)"학습에 사용 중인 교재" else "살펴보는 자료")
                            Para(chosen.shown(),15,22,700,modifier=Modifier.padding(bottom=8.dp))
                            FlowRow(horizontalArrangement=Arrangement.spacedBy(8.dp),verticalArrangement=Arrangement.spacedBy(8.dp)){
                                if(current)BoxBtn("선택 해제"){x.kept=x.kept.copy(books=x.kept.books-c.id);x.filter=f.copy(book="")}
                                else{
                                    BoxBtn(if(mine!=null)"이 교재로 변경" else "이 교재로 학습에 추가"){
                                        x.kept=x.kept.copy(books=x.kept.books+(c.id to chosen.id));vm.addCatalog(c,chosen.shown());vm.openTeacher(c.id)}
                                    BoxBtn("선택 취소"){x.filter=f.copy(book="")}
                                }
                            }
                        }
                    }
                    Muted13("검색 결과 ${comma(result.size)}건",Modifier.padding(top=16.dp,bottom=4.dp))
                }
            }
            items(result.take(f.docLimit),key={"r-$it"}){k->
                val d=catalog.docOf(k);val index=k/10
                Column(Modifier.fillMaxWidth()){
                    Row(Modifier.padding(top=12.dp)){
                        val cover=catalog.coverOf(d)
                        if(cover!=null)Cover(cover.isbn,Modifier.size(52.dp,70.dp)) else Tile(52.dp,70.dp)
                        Spacer(Modifier.width(12.dp))
                        Column(Modifier.weight(1f)){Para(d.shown(),16,23,600,modifier=Modifier.padding(top=2.dp,bottom=2.dp));Muted13("${d.type} · ${d.edition} · ${catalog.matchOf(k)}")}
                    }
                    Row(Modifier.fillMaxWidth().padding(top=9.dp,bottom=12.dp),verticalAlignment=Alignment.CenterVertically){
                        BoxBtn(if(d.id==chosen?.id)"선택 중" else "교재 선택",Modifier.testTag("pick")){x.filter=f.copy(book=d.id)}
                        Spacer(Modifier.width(11.dp))
                        TextLink("연결 과정 ›",size=13){x.docSheet=index}
                        Spacer(Modifier.weight(1f))
                        TextLink("Scribd ↗",size=13){runCatching{uri.openUri("https://www.scribd.com/document/"+d.id)}}
                    }
                    Line3()
                }
            }
            if(result.size>f.docLimit)item{Wide("자료 더 보기",outline=true){x.filter=f.copy(docLimit=f.docLimit+8)}}
            item{
                if(result.isEmpty())Para("조건에 맞는 자료가 없습니다.",14,21,400,countInk,Modifier.padding(vertical=8.dp))
                Spacer(Modifier.height(16.dp));Line3()
            }
        }
        if(related.isNotEmpty()){
            item{KbHeading(if(sameSubject)"같은 과목에서 더 공부하기" else "함께 살펴볼 다른 과목","과정 전체 ›"){vm.enter(Filter())}}
            items(related,key={"rel-"+it.id}){ThumbRow(vm,it)}
        }
        item{Section("조사 참고 자료"){
            c.sources.forEach{i->
                val r=catalog.sources[i]
                val status=mapOf("historical_report" to "과거 공고","official_course_list" to "공식 과정 목록","supplementary_reference" to "보충 참고·개설 미확인")[r.status]?:"확인 필요"
                Column(Modifier.padding(vertical=10.dp)){
                    Para(r.academy,15,22,700);Muted13(r.course);Muted13("$status · 조사 ${r.date}")
                    Row(horizontalArrangement=Arrangement.spacedBy(12.dp)){
                        r.urls.filter{it.startsWith("https://",true)}.forEachIndexed{j,u->
                            Box(Modifier.clickable{runCatching{uri.openUri(u)}}.padding(vertical=8.dp)){Text("출처 ${j+1}",style=webStyle(13,20,400,webAccent).copy(textDecoration=TextDecoration.Underline))}
                        }
                        if(r.urls.none{it.startsWith("https://",true)})Muted13("URL 미확보")
                    }
                }
            }
            if(c.sources.isEmpty())Muted13("분류 범위의 빈 영역을 보완하기 위해 추가한 자체 과정입니다.",Modifier.padding(top=8.dp))
        }}
    }
    if(week>=0)Sheet("${week+1}주 학습",{week=-1}){
        val i=week
        Para(weeks[i])
        Muted13(if(i<doneWeeks)"완료한 주차예요." else "쌤과 하루 목표를 마치면 진도가 반영돼요.",Modifier.padding(vertical=12.dp))
        Btn("자유 질문",kind="light"){week=-1;ask(weeks[i]+(chosen?.let{" · "+it.shown()}?:""))}
        Spacer(Modifier.height(8.dp))
        if(mine!=null)Btn("학습 계획 보기"){week=-1;vm.openLearning("plan")}
        else Btn("이 쌤과 공부하기"){week=-1;vm.addCatalog(c,chosen?.shown().orEmpty());vm.openTeacher(c.id)}
    }
    if(drop){
        if(vm.isBound(c.id))Sheet("용돈미션에 참여 중이에요",{drop=false}){
            Para("미션 관리에서 과목을 변경하거나 미션을 종료한 뒤 빼주세요.",modifier=Modifier.padding(bottom=14.dp))
            Btn("용돈미션 보기"){drop=false;vm.openMission(0,"missions")}
        } else Sheet("학습에서 빼기",{drop=false}){
            Para(c.shownTitle()+" 과정의 교재 선택과 주차별 진도가 삭제됩니다.",modifier=Modifier.padding(bottom=14.dp))
            Btn("취소",kind="gray"){drop=false}
            Spacer(Modifier.height(8.dp))
            Btn("빼기",Modifier.testTag("drop")){drop=false;vm.removeCourse(c.id);x.kept=x.kept.copy(books=x.kept.books-c.id);x.filter=f.copy(book="")}
        }
    }
}

// 교재와 연결된 과정
@Composable fun DocSheet(vm:TutorModel,index:Int){
    val x=vm.explore;val catalog=x.catalog;val d=catalog.docs[index]
    val ids=catalog.linkedCourses(index)
    val uri=LocalUriHandler.current
    var source by remember(index){mutableStateOf(false)}
    Sheet("교재와 연결된 과정",{x.docSheet=-1}){
        Row(verticalAlignment=Alignment.CenterVertically){
            val cover=catalog.coverOf(d)
            if(cover!=null)Cover(cover.isbn,Modifier.size(52.dp,70.dp)) else Tile(52.dp,70.dp)
            Spacer(Modifier.width(12.dp))
            Column{Para(d.shown(),17,25,700);Muted13(listOf(d.type,d.edition).filter{it.isNotEmpty()}.joinToString(" · "),Modifier.padding(top=10.dp))}
        }
        TextLink("Scribd 문서 정보 ↗",Modifier.padding(top=8.dp),13){runCatching{uri.openUri("https://www.scribd.com/document/"+d.id)}}
        Muted13("제목과 분류에 따른 연결 후보입니다. 원문과 판본을 확인해 주세요.",Modifier.padding(vertical=12.dp))
        Box(Modifier.heightIn(min=44.dp).fillMaxWidth().clickable{source=!source},contentAlignment=Alignment.CenterStart){Word("원본 자료 정보",12,22,400,webMuted)}
        if(source){Muted13("원본명 · "+d.title);Muted13("문서 번호 · "+d.id)}
        Para("관련 과정 ${ids.size}개",17,25,700,modifier=Modifier.padding(top=14.dp,bottom=7.dp))
        ids.forEach{c->
            val ref=catalog.refsOf(c).first{it/10==index}
            Column(Modifier.fillMaxWidth().clickable{x.docSheet=-1;vm.openCourse(c.id,true,d.id)}.testTag("linked")){
                Row(Modifier.padding(vertical=12.dp),verticalAlignment=Alignment.CenterVertically){
                    Para(c.shownTitle(),15,22,400,modifier=Modifier.weight(1f));Spacer(Modifier.width(10.dp));Word(catalog.matchOf(ref)+" ›",13,20,400,webMuted)
                }
                Line3()
            }
        }
    }
}
