package com.hitel.ssam

// 기간별 학습 과정과 과목별 맞춤 학습 (index.html ssam-timed-courses, ssam-personal-study)
import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.runtime.*
import androidx.compose.ui.*
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.*

private val teal=Color(0xFFB7D8CC)

@Composable private fun Segments(done:Int,total:Int){
    Row(Modifier.fillMaxWidth().padding(vertical=9.dp),horizontalArrangement=Arrangement.spacedBy(4.dp)){
        repeat(total){Box(Modifier.weight(1f).height(5.dp).background(if(it<done)webAccent else webRule))}
    }
}
@Composable internal fun Track7(percent:Int,color:Color=webAccent,back:Color=Color(0xFFE8EAF0),modifier:Modifier=Modifier){
    Box(modifier.fillMaxWidth().height(7.dp).background(back,androidx.compose.foundation.shape.RoundedCornerShape(8.dp))){
        if(percent>0)Box(Modifier.fillMaxWidth(percent.coerceAtMost(100)/100f).fillMaxHeight().background(color,androidx.compose.foundation.shape.RoundedCornerShape(8.dp)))
    }
}

@Composable internal fun Timed(vm:TutorModel){
    val x=vm.explore;val catalog=x.catalog
    Page(vm,"기간별 학습 과정"){
        item{Meta("과정별 주차 구성과 학습 결과를 예시로 확인하세요.",Modifier.padding(bottom=16.dp))}
        item{Pills(catalog.five,x.timedSubject){x.timedSubject=it}}
        item{Spacer(Modifier.height(5.dp))}
        catalog.tracks.forEach{t->
            item(key=t.id){WebCard(t.name){
                val n=vm.answers(t).size
                Segments(n,t.weeks.size)
                Meta("${x.timedSubject} · $n/${t.weeks.size}주 완료")
                Actions2{BoxBtn("과정 보기",Modifier.testTag("track-${t.id}")){x.trackId=t.id;x.attempt=null;vm.page("timed-detail")}}
            }}
        }
    }
}

@Composable internal fun TimedDetail(vm:TutorModel){
    val x=vm.explore;val t=vm.track();val answers=vm.answers(t)
    Page(vm,t.name){
        item{Meta("${x.timedSubject} · ${vm.timedCourse().title} · 예시 일정")}
        item{Track7(answers.size*100/t.weeks.size,back=webSoft,modifier=Modifier.padding(vertical=10.dp))}
        item{Meta("${answers.size}/${t.weeks.size}주 완료")}
        t.weeks.forEachIndexed{i,w->
            item(key=i){
                val old=answers["$i"]
                Column(Modifier.fillMaxWidth().padding(top=9.dp)){
                    Column(Modifier.fillMaxWidth().drawLeft(teal).padding(start=16.dp,top=13.dp,bottom=13.dp)){
                        Para("${i+1}주 · $w",20,28,700,modifier=Modifier.padding(bottom=5.dp))
                        Meta(t.mode[i]+" · "+vm.questionFor(i).unit.name+(if(old!=null)" · 완료" else ""))
                        Actions2{BoxBtn(if(old!=null)"풀이 다시 보기" else "이 주차 시작",Modifier.testTag("week$i")){vm.openWeek(i,true)}}
                    }
                    Line3()
                }
            }
        }
        item{Actions2{BoxBtn("과정 결과"){vm.page("timed-result")}}}
    }
}
private fun Modifier.drawLeft(color:Color)=drawBehind{drawLine(color,Offset(1.dp.toPx(),0f),Offset(1.dp.toPx(),size.height),2.dp.toPx())}

// 뒤로 가면 과정 화면으로 간다
internal fun TutorModel.toPage(name:String){
    val pages=explore.pages
    val at=pages.lastIndexOf(name)
    if(at>=0)while(pages.lastIndex>at)pages.removeAt(pages.lastIndex) else{if(pages.isNotEmpty())pages.removeAt(pages.lastIndex);page(name)}
}

@Composable internal fun TimedLesson(vm:TutorModel){
    val x=vm.explore;val t=vm.track()
    val a=x.attempt?.takeIf{it.week==x.week}
    if(a==null){Timed(vm);return}
    val u=a.question.unit
    val old=vm.answers(t)["${a.week}"]
    Page(vm,"${a.week+1}주 · ${t.weeks[a.week]}"){
        item{Meta(t.mode[a.week]+" · "+u.name)}
        item{WebCard(u.question){
            u.choices.forEachIndexed{i,v->Answer(v,a.choice==i,!a.checked,"choice$i"){x.attempt=a.with(choice=i)}}
            if(a.checked)Feedback(if(a.choice==u.answer)"정답이에요" else "다시 살펴봐요",u.explanation)
            Actions2{
                if(a.checked){
                    BoxBtn("다음 주차",Modifier.testTag("next")){if(a.week+1>=t.weeks.size)vm.page("timed-result") else vm.openWeek(a.week+1,false)}
                    BoxBtn("결과 보기",Modifier.testTag("result")){vm.page("timed-result")}
                }else{
                    BoxBtn("답 확인",Modifier.testTag("check"),solid=true,enabled=a.choice>=0,size=14,height=38.dp){vm.checkWeek()}
                    BoxBtn("결과 보기",Modifier.testTag("result")){vm.page("timed-result")}
                }
            }
            if(old!=null)Meta("최초 답변 ${old.first+1}번 · 마지막 답변 ${old.last+1}번")
        }}
    }
}

@Composable internal fun TimedResult(vm:TutorModel){
    val x=vm.explore;val t=vm.track();val answers=vm.answers(t)
    val wrong=answers.keys.sorted().filter{answers.getValue(it).last!=vm.questionFor(it.toInt()).unit.answer}
    Page(vm,"과정 결과"){
        item{WebCard(t.name){
            Meta("${x.timedSubject} · ${answers.size}/${t.weeks.size}주 완료")
            Track7(answers.size*100/t.weeks.size,back=webSoft,modifier=Modifier.padding(vertical=10.dp))
            Meta("남은 오답 ${wrong.size}개")
            if(wrong.isEmpty())Meta(if(answers.isNotEmpty())"모든 문항을 맞혔어요. 남은 오답이 없어요." else "아직 학습 기록이 없어요. 첫 주차부터 시작해 보세요.")
        }}
        answers.keys.sorted().forEach{k->
            val i=k.toInt()
            item(key=k){WebCard("${i+1}주 · ${t.weeks[i]}"){
                val r=answers.getValue(k)
                Meta("최초 답변 ${r.first+1}번 · 마지막 답변 ${r.last+1}번")
                Para(vm.questionFor(i).unit.explanation,15,22)
                Actions2{BoxBtn("다시 풀기",Modifier.testTag("retry$i")){vm.openWeek(i,false)}}
            }}
        }
        item{Actions2{
            if(wrong.isNotEmpty())BoxBtn("남은 오답 복습"){vm.openWeek(wrong.first().toInt(),false)}
            else BoxBtn(if(answers.isNotEmpty())"첫 주차 다시 풀기" else "첫 주차 시작"){vm.openWeek(0,false)}
            BoxBtn("내 수업 보기"){if(x.example)vm.page("my-class") else vm.openLearning("today")}
        }}
    }
}

// ── 맞춤 학습 ──
private val levels=listOf("초","중","고")
private fun TutorModel.pickLevel(v:String){keepPersonal(personal().copy(level=v,grade=if(v=="초")3 else 2))}

@Composable private fun UnitRow(vm:TutorModel,u:Seed){
    val done=vm.personal().answers[u.id]?.complete==true
    Column(Modifier.fillMaxWidth().clickable{vm.keepPersonal(vm.personal().copy(unit=u.id));vm.page("personal-unit")}.testTag("unit")){
        Row(Modifier.fillMaxWidth().padding(vertical=13.dp),verticalAlignment=Alignment.CenterVertically){
            Column(Modifier.weight(1f)){Para(u.title,15,22,700);Meta("${u.grade}학년 · "+if(done)"완료" else if(vm.needs(u))"보충 추천" else "미완료")}
            Word("›",18,22,400,webMuted)
        }
        Line3()
    }
}

@Composable internal fun PersonalHome(vm:TutorModel){
    val p=vm.personal();val catalog=vm.explore.catalog
    val list=vm.units().sortedBy{kotlin.math.abs(it.grade-p.grade)}.filter{u->
        (p.goal=="전체"||(if(p.goal=="복습")vm.needs(u) else !vm.needs(u)))&&(p.query.isEmpty()||(u.title+" "+u.pre).contains(p.query))}
    Page(vm,"과목별 맞춤 학습"){
        item{Meta("${p.level}학교 ${p.grade}학년 · 단원별 창작 예시",Modifier.padding(bottom=10.dp))}
        item{Pills(levels,p.level,Modifier.padding(bottom=19.dp)){vm.pickLevel(it)}}
        item{Pills(catalog.five,p.subject,Modifier.padding(bottom=19.dp)){vm.keepPersonal(p.copy(subject=it))}}
        item{Pills(listOf("전체","복습","선행"),p.goal){vm.keepPersonal(p.copy(goal=it))}}
        item{FindBar(p.query,"단원 또는 선행 개념"){vm.keepPersonal(p.copy(query=it))}}
        item{WebCard("추천 단원"){
            list.forEach{UnitRow(vm,it)}
            if(list.isEmpty())Meta("선택한 조건의 예시가 없어요.")
        }}
        item{Actions2{
            BoxBtn("학년별 단원 지도"){vm.page("personal-map")}
            BoxBtn("오답 보충"){vm.units().firstOrNull()?.let{vm.openHelp(it.id,"help")}}
        }}
    }
}

@Composable internal fun PersonalMap(vm:TutorModel){
    val p=vm.personal();val catalog=vm.explore.catalog
    val list=vm.units().sortedBy{it.grade}
    Page(vm,"학년별 단원 지도"){
        item{Pills(levels,p.level,Modifier.padding(bottom=19.dp)){vm.pickLevel(it)}}
        item{Pills(catalog.five,p.subject,Modifier.padding(bottom=5.dp)){vm.keepPersonal(p.copy(subject=it))}}
        (1..if(p.level=="초")6 else 3).forEach{n->
            item(key=n){WebCard("${n}학년"){
                val here=list.filter{it.grade==n}
                here.forEach{UnitRow(vm,it)}
                if(here.isEmpty())Meta("등록된 예시 단원이 없어요.")
            }}
        }
    }
}

@Composable internal fun PersonalUnit(vm:TutorModel){
    val u=vm.seed()
    var related by remember{mutableStateOf(false)}
    Page(vm,u.title){
        item{Meta("${u.level}학교 ${u.grade}학년 · 공통 단원 ${u.id}")}
        item{WebCard("연결 자료"){
            Meta("선행 개념 · ${u.pre}")
            Actions2{
                BoxBtn("보충 문제 풀기",Modifier.testTag("help")){vm.openHelp(u.id,"help")}
                BoxBtn("연결 교재·기출 보기",Modifier.testTag("related")){related=true}
            }
        }}
        item{WebCard("단원 문제"){
            Para(u.q,15,22)
            Actions2{BoxBtn("원문 풀기",Modifier.testTag("original")){vm.openHelp(u.id,"original")}}
        }}
    }
    if(related)Sheet("연결 자료 · ${u.title}",{related=false}){
        val index=vm.explore.catalog.five.indexOf(u.subject)
        val book=vm.subjectBook(index)
        Para("교재 예시 · ${u.pre}",15,22)
        if(book!=null){Cover(book.isbn,Modifier.padding(vertical=10.dp).size(72.dp,96.dp),true);Para(book.title,15,22)}
        Para("기출 예시 ${vm.explore.catalog.papers.count{it.subject==u.subject}}개",15,22,modifier=Modifier.padding(top=8.dp))
        Wide("이 단원에서 1:1 쌤 시작"){related=false;vm.open(Session(name=u.title,draft="${u.subject} '${u.title}' 단원을 공부하고 싶어요."))}
    }
}

@Composable internal fun PersonalHelp(vm:TutorModel){
    val p=vm.personal();val u=vm.seed()
    val help=p.stage=="help"
    val question=if(help)u.help else u.q
    val choices=if(help)u.helpChoices else u.choices
    val answer=if(help)u.helpAnswer else u.answer
    val checked=p.answers[u.id]?.checked==p.stage
    Page(vm,if(help)"보충 문제" else "원문 문제"){
        item{Meta(u.title+" · "+(if(help)"선행 개념 "+u.pre else "원문 복귀"))}
        item{WebCard(question){
            choices.forEachIndexed{i,v->Answer(v,p.choice==i,tag="choice$i"){vm.keepPersonal(p.copy(choice=i))}}
            if(checked)Meta((if(p.choice==answer)"정답이에요. " else "다시 살펴봐요. ")+(if(help)u.helpWhy else u.why),Modifier.padding(top=4.dp))
            Actions2{
                if(checked)BoxBtn(if(help)"원문으로 복귀" else "단원으로 돌아가기",Modifier.testTag("return")){if(help)vm.openHelp(u.id,"original") else vm.toPage("personal-unit")}
                else BoxBtn("답 확인",Modifier.testTag("check"),solid=true,enabled=p.choice>=0,size=14,height=38.dp){vm.checkPersonal()}
            }
        }}
    }
}
