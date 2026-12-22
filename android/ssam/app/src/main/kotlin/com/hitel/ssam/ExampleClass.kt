package com.hitel.ssam

// 체험 예시의 '내 수업'과 수업 창 (index.html renderClass, drawModal)
import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.*
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.*

private val outline=Color(0xFFD6D9E2)
private val body=Color(0xFF535968)

@Composable private fun Outline13(label:String,modifier:Modifier=Modifier,onClick:()->Unit)=
    BoxBtn(label,modifier,weight=500,height=40.dp,onClick=onClick)

@Composable private fun Badge(status:String){
    val (back,color)=when(status){"active"->Color(0xFFEEEDFB) to Color(0xFF454A9E);"done"->Color(0xFFEAF5E5) to Color(0xFF245D36);"paused"->Color(0xFFFDECEE) to Color(0xFF9B2832);else->Color(0xFFEEF0F4) to Color(0xFF505866)}
    Box(Modifier.padding(bottom=4.dp).background(back,RoundedCornerShape(12.dp)).padding(horizontal=8.dp,vertical=2.dp)){Word(statusNames.getValue(status),12,18,600,color)}
}

@Composable private fun SampleCard(vm:TutorModel,c:Sample){
    val st=vm.state(c.id);val n=st.answers.size;val w=vm.wrongIndexes(c).size
    val label=when(st.status){"done"->"학습 결과 보기";"ready"->"수업 시작하기";"paused"->"학습 다시 시작";else->"이어서 공부하기"}
    val book=vm.subjectBook(c.subject)
    Column(Modifier.fillMaxWidth().padding(top=12.dp).testTag("sample-${c.id}")){
        Column(Modifier.padding(vertical=12.dp)){
            Row(Modifier.fillMaxWidth(),verticalAlignment=Alignment.CenterVertically){
                Cover(book?.isbn.orEmpty(),Modifier.size(50.dp,76.dp),true)
                Spacer(Modifier.width(12.dp))
                Column(Modifier.weight(1f)){
                    Badge(st.status)
                    Para(c.title,17,25,700)
                    Text(vm.subjectOf(c)+" · "+book?.title.orEmpty(),style=webStyle(13,20,400,webMuted),maxLines=2,overflow=TextOverflow.Ellipsis)
                }
            }
            Column(Modifier.padding(top=14.dp)){
                Para("단원 목표",15,22,700)
                Meta(c.goal)
                Row(Modifier.fillMaxWidth(),horizontalArrangement=Arrangement.SpaceBetween){Word("예시 문항 $n / ${c.units.size}",13,22);Word("${vm.progress(c)}%",13,22,700)}
                Track7(vm.progress(c),modifier=Modifier.padding(vertical=6.dp))
                Meta((if(n==c.units.size)"학습 완료" else "남은 문항 ${c.units.size-n}개")+" · 오답 ${w}개")
                if(n>0)Meta("최근 학습 · ${c.units[n-1].name} · ${dateLabel(st.lastAt)}")
            }
            Box(Modifier.padding(top=12.dp)){Btn(label,Modifier.testTag("go-${c.id}")){if(st.status=="done")vm.showClass("result",c.id) else vm.study(c.id)}}
            Row(Modifier.padding(top=12.dp),horizontalArrangement=Arrangement.spacedBy(8.dp)){
                Outline13("학습 상세",Modifier.testTag("detail-${c.id}")){vm.showClass("detail",c.id)}
                if(w>0)Outline13("오답 ${w}개",Modifier.testTag("wrong-${c.id}")){vm.showClass("wrong",c.id)}
                if(n>0)Outline13("최근 문항",Modifier.testTag("recent-${c.id}")){vm.showClass("review",c.id,n-1)}
            }
        }
        Line3()
    }
}

// 체험 홈에서 '이 교재로 학습에 추가'한 수업
@Composable private fun AddedCard(vm:TutorModel,ref:String){
    val catalog=vm.explore.catalog
    val (i,j)=ref.split(",").let{(it[0].toIntOrNull()?:0) to (it.getOrNull(1)?.toIntOrNull()?:0)}
    val line=catalog.lines.getOrNull(i)?:return
    val book=catalog.books[line.subject]?.getOrNull(j)?:return
    val opened=ref in vm.demo.opened
    Column(Modifier.fillMaxWidth().padding(top=12.dp)){
        Column(Modifier.padding(vertical=12.dp)){
            Row(verticalAlignment=Alignment.CenterVertically){
                Cover(book.isbn,Modifier.size(50.dp,76.dp),true);Spacer(Modifier.width(12.dp))
                Column(Modifier.weight(1f)){Badge(if(opened)"active" else "ready");Para(book.title,17,25,700);Meta(line.title)}
            }
            Meta("홈에서 추가한 수업 · 예시 학습 기록 없음",Modifier.padding(top=10.dp))
            Box(Modifier.padding(top=12.dp)){Btn(if(opened)"1:1 쌤으로 이어하기" else "1:1 쌤으로 시작하기"){
                vm.keep(vm.demo.copy(opened=(vm.demo.opened+ref).distinct(),started=true))
                vm.open(Session(name=book.title,draft="${book.title} 교재의 '${line.title}' 범위를 공부하고 싶어요."))
            }}
            Outline13("수업 삭제",Modifier.padding(top=12.dp)){vm.keep(vm.demo.copy(added=vm.demo.added-ref,opened=vm.demo.opened-ref))}
        }
        Line3()
    }
}

@Composable internal fun MyClass(vm:TutorModel){
    val x=vm.explore;val catalog=x.catalog
    val samples=vm.samples
    val added=vm.demo.added
    val filters=listOf("all" to "전체","active" to "수강 중","ready" to "시작 전","done" to "완료","paused" to "일시중지")
    fun status(ref:String)=if(ref in vm.demo.opened)"active" else "ready"
    fun count(k:String)=samples.count{k=="all"||vm.state(it.id).status==k}+added.count{k=="all"||status(it)==k}
    val filtered=samples.filter{x.classFilter=="all"||vm.state(it.id).status==x.classFilter}
    val mine=added.filter{x.classFilter=="all"||status(it)==x.classFilter}
    val recent=vm.latestStudy()
    val courses=vm.book.classes.mapNotNull{catalog.lookup[it.course.id]}
    androidx.compose.foundation.lazy.LazyColumn(Modifier.fillMaxSize().background(Color.White).testTag("page"),
        contentPadding=PaddingValues(start=16.dp,end=16.dp,top=8.dp,bottom=32.dp)){
        item{
            Box(Modifier.height(40.dp).clickable{vm.openLearning("today")}.testTag("back"),contentAlignment=Alignment.CenterStart){Word("‹ 나의 수업",14,22,600,webAccent)}
            Text("내 수업",style=webStyle(24,32,700,webInk))
            Row(Modifier.padding(top=12.dp,bottom=14.dp).horizontalScroll(rememberScrollState()),horizontalArrangement=Arrangement.spacedBy(8.dp)){
                Outline13("오늘의 내 공부",Modifier.testTag("to-study")){vm.page("my-study")}
                Outline13("나의 대화",Modifier.testTag("to-dialogues")){vm.page("my-dialogues")}
                Outline13("오답 복습",Modifier.testTag("to-wrongs")){vm.page("my-wrongs")}
            }
            Meta("수업별 진도와 최근 학습을 한곳에서 확인하세요.")
            KbHeading("나의 쌤 과정","과정 찾기 ›"){vm.enter(Filter())}
            if(courses.isEmpty())Meta("과정 상세에서 학습에 추가하고 주차별로 공부해 보세요.")
            else courses.forEach{c->CourseRow(c,catalog.refsOf(c).size){vm.openCourse(c.id)}}
        }
        item{
            Box(Modifier.fillMaxWidth().padding(vertical=20.dp)){
                Line3Bottom()
                Row(Modifier.horizontalScroll(rememberScrollState()),horizontalArrangement=Arrangement.spacedBy(18.dp)){
                    filters.forEach{(k,label)->
                        val on=x.classFilter==k
                        Column(Modifier.width(IntrinsicSize.Max).clickable{x.classFilter=k}.testTag("filter-$k")){
                            Box(Modifier.padding(vertical=10.dp)){Word("$label ${count(k)}",14,22,if(on)700 else 400,if(on)webAccent else webMuted)}
                            Box(Modifier.fillMaxWidth().height(2.dp).background(if(on)webAccent else Color.Transparent))
                        }
                    }
                }
            }
        }
        if(recent!=null&&x.classFilter in listOf("all","active"))item{
            val shape=RoundedCornerShape(8.dp)
            val n=vm.state(recent.id).answers.size
            Column(Modifier.fillMaxWidth().padding(bottom=24.dp).clip(shape).background(webSoft).border(1.dp,webRule,shape).padding(14.dp)){
                Meta("최근 학습")
                Row(Modifier.padding(vertical=14.dp),verticalAlignment=Alignment.CenterVertically){
                    Cover(vm.subjectBook(recent.subject)?.isbn.orEmpty(),Modifier.size(55.dp,78.dp),true);Spacer(Modifier.width(16.dp))
                    Column(Modifier.weight(1f)){Para(recent.title,18,26,700);Meta(recent.units.getOrNull(n)?.name?:"학습 결과");Meta("예시 문항 $n / ${recent.units.size}")}
                }
                Track7(vm.progress(recent),Color(0xFFC3E9AB),Color(0x40FFFFFF))
                Box(Modifier.padding(top=12.dp)){Btn("이어서 공부하기",Modifier.testTag("feature")){vm.study(recent.id)}}
            }
        }
        item{
            Para("예시 수업 목록",20,28,700)
            Meta("학습 상태를 살펴볼 수 있는 샘플 데이터입니다.")
        }
        filtered.forEach{c->item(key=c.id){SampleCard(vm,c)}}
        if(filtered.isEmpty())item{Empty("해당 상태의 예시 수업이 없어요.")}
        if(mine.isNotEmpty()){
            item{Para("직접 추가한 수업",20,28,700,modifier=Modifier.padding(top=24.dp))}
            mine.forEach{ref->item(key="add-$ref"){AddedCard(vm,ref)}}
        }
        item{
            Row(Modifier.fillMaxWidth().padding(top=20.dp),horizontalArrangement=Arrangement.SpaceBetween){
                val used=vm.hasSampleActivity()
                Box(Modifier.heightIn(min=36.dp).clickable{if(used)vm.showClass("reset") else vm.startExample()}.testTag("reset"),contentAlignment=Alignment.Center){Text(if(used)"예시 데이터 초기화" else "체험 예시 불러오기",style=webStyle(12,18,400,webMuted).copy(textDecoration=TextDecoration.Underline))}
                Box(Modifier.heightIn(min=36.dp).clickable{vm.navigate(Screen.Home)},contentAlignment=Alignment.Center){Text("홈으로",style=webStyle(12,18,400,webMuted).copy(textDecoration=TextDecoration.Underline))}
            }
            Row(horizontalArrangement=Arrangement.spacedBy(2.dp)){
                Outline13("기간별 과정 보기"){vm.page("timed")}
                Outline13("맞춤 학습 보기"){vm.page("personal")}
            }
        }
    }
}
@Composable private fun BoxScope.Line3Bottom()=Box(Modifier.align(Alignment.BottomCenter).fillMaxWidth().height(1.dp).background(line3))

// ── 수업 창 ──
@Composable private fun SheetButton(label:String,tag:String="",enabled:Boolean=true,onClick:()->Unit){
    val shape=RoundedCornerShape(8.dp)
    Box(Modifier.alpha(if(enabled)1f else .45f).height(42.dp).clip(shape).border(1.dp,outline,shape).clickable(enabled=enabled,onClick=onClick).testTag(tag).padding(horizontal=12.dp),contentAlignment=Alignment.Center){
        Word(label,13,22,600,webAccent)
    }
}
@Composable private fun UnitLine(name:String,state:String,enabled:Boolean=true,tag:String="",onClick:()->Unit){
    Column(Modifier.fillMaxWidth().clickable(enabled=enabled,onClick=onClick).alpha(if(enabled)1f else .7f).testTag(tag)){
        Row(Modifier.fillMaxWidth().padding(vertical=12.dp),horizontalArrangement=Arrangement.SpaceBetween){Word(name,15,22);Word(state,15,22)}
        Line3()
    }
}
@Composable private fun Option(text:String,edge:Color,selected:Boolean,enabled:Boolean,tag:String="",onClick:()->Unit){
    val shape=RoundedCornerShape(10.dp)
    Box(Modifier.padding(vertical=4.dp).fillMaxWidth().clip(shape).background(if(selected)Color(0xFFF0EFFC) else Color.White).border(1.dp,if(selected)webAccent else edge,shape)
        .clickable(enabled=enabled,onClick=onClick).testTag(tag).padding(12.dp)){Para(text,15,22,400,if(selected)webAccent else body)}
}

@OptIn(ExperimentalLayoutApi::class)
@Composable fun ClassSheet(vm:TutorModel,m:ClassModal){
    val x=vm.explore
    fun close(){x.modal=null}
    if(m.mode=="reset"){
        Sheet("예시 데이터 초기화",::close){
            Para("예시 수업의 풀이와 상태를 처음으로 돌립니다. 직접 추가한 수업은 유지됩니다.")
            Row(Modifier.padding(top=12.dp),horizontalArrangement=Arrangement.spacedBy(8.dp)){
                SheetButton("취소"){close()}
                SheetButton("초기화","confirm"){val added=vm.demo.added;vm.resetExample();vm.keep(vm.demo.copy(added=added))}
            }
        }
        return
    }
    val c=vm.sample(m.id)?:return
    if(m.mode=="restart"){
        Sheet("다시 공부하기",::close){
            Para("이 예시 수업의 풀이 기록을 초기화하고 다시 시작할까요?")
            Row(Modifier.padding(top=12.dp),horizontalArrangement=Arrangement.spacedBy(8.dp)){
                SheetButton("취소"){close()};SheetButton("다시 시작","confirm"){vm.restartClass(c.id)}
            }
        }
        return
    }
    val st=vm.state(c.id);val wrong=vm.wrongIndexes(c);val n=st.answers.size
    // 창이 바뀔 때마다 맨 위부터 보이도록 새로 만든다
    key(m.mode,m.id,m.pos){Sheet(c.title,::close){
        when{
            m.mode=="detail"||m.mode=="result"||(m.mode!="wrong"&&m.pos>=c.units.size)->{
                Meta(statusNames.getValue(st.status)+" · 예시 문항 $n / ${c.units.size}")
                Text(buildAnnotatedString{withStyle(SpanStyle(fontWeight=FontWeight.Bold)){append("단원 목표 ")};append(c.goal)},
                    Modifier.padding(top=12.dp),style=webStyle(15,22,400,body))
                Column(Modifier.padding(top=12.dp).fillMaxWidth().background(webSoft,RoundedCornerShape(10.dp)).padding(14.dp)){
                    Para("학습 결과",15,22,700)
                    Para("정답 ${n-wrong.size}개 · 오답 ${wrong.size}개 · 미풀이 ${c.units.size-n}개",15,22,400,body,Modifier.padding(top=12.dp))
                }
                Para("단원별 학습",18,22,700,modifier=Modifier.padding(vertical=17.dp))
                c.units.forEachIndexed{i,u->
                    UnitLine(u.name,if(i<n){if(i in wrong)"오답" else "정답"}else if(i==n)"시작 가능" else "미풀이",i<=n,"unit$i"){
                        if(i<n)vm.showClass("review",c.id,i) else vm.study(c.id)}
                }
                FlowRow(Modifier.padding(top=12.dp),horizontalArrangement=Arrangement.spacedBy(8.dp),verticalArrangement=Arrangement.spacedBy(8.dp)){
                    if(st.status=="done")SheetButton("다시 공부하기","restart"){vm.showClass("restart",c.id)} else SheetButton("이어서 공부하기","continue"){vm.study(c.id)}
                    if(st.status=="active")SheetButton("일시중지","pause"){vm.pauseClass(c.id)}
                    if(wrong.isNotEmpty())SheetButton("오답 보기","wrongs"){vm.showClass("wrong",c.id)}
                }
            }
            m.mode=="wrong"->{
                Para("오답 문항",18,22,700,modifier=Modifier.padding(bottom=17.dp))
                wrong.forEach{i->UnitLine(c.units[i].name,"해설 보기 ›",tag="why$i"){vm.showClass("review",c.id,i)}}
                if(wrong.isEmpty())Para("오답이 없어요.")
                Box(Modifier.padding(top=12.dp)){SheetButton("학습 상세"){vm.showClass("detail",c.id)}}
            }
            else->{
                val u=c.units[m.pos]
                val review=m.mode=="review"||m.mode=="feedback"
                val answer=st.answers.getOrNull(m.pos)
                Meta((if(review)"풀이 기록" else "예시 문항")+" ${m.pos+1} / ${c.units.size} · ${u.name}")
                Para(u.question,18,24,700,modifier=Modifier.padding(vertical=16.dp))
                u.choices.forEachIndexed{i,v->
                    if(review)Option(v+(if(i==u.answer)" · 정답" else "")+(if(i==answer)" · 내 답" else ""),if(i==u.answer)Color(0xFF398653) else line3,false,false){}
                    else Option(v,line3,x.choice==i,true,"choice$i"){x.choice=i}
                }
                if(review){
                    Column(Modifier.padding(top=8.dp).fillMaxWidth().background(webSoft,RoundedCornerShape(10.dp)).padding(14.dp)){
                        Para(if(answer==u.answer)"정답이에요" else "다시 살펴봐요",15,22,700)
                        Para(u.explanation,15,22,400,body,Modifier.padding(top=12.dp))
                    }
                    Box(Modifier.padding(top=12.dp)){
                        if(m.mode=="feedback"){
                            if(st.status=="done")Btn("학습 결과 보기",Modifier.testTag("to-result")){vm.showClass("result",c.id)}
                            else Btn("다음 문항",Modifier.testTag("next")){vm.study(c.id)}
                        }else SheetButton("학습 상세"){vm.showClass("detail",c.id)}
                    }
                }else Box(Modifier.padding(top=12.dp)){
                    Btn("답 확인하기",Modifier.testTag("check"),enabled=x.choice>=0){vm.checkClass()}
                }
            }
        }
    }}
}
