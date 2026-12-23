package com.hitel.ssam

// 전체 메뉴, 학교·학년 설정, 공부할 쌤 선택 창
import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.*
import androidx.compose.ui.*
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.*

@Composable internal fun SheetRow(label:String,modifier:Modifier=Modifier,icon:String="",onClick:()->Unit){
    Column(modifier.fillMaxWidth().clickable(onClick=onClick)){
        Row(Modifier.fillMaxWidth().heightIn(min=52.dp).padding(vertical=10.dp),verticalAlignment=Alignment.CenterVertically){
            if(icon.isNotEmpty()){
                Box(Modifier.size(32.dp).background(Color(0xFFF3F3F3),RoundedCornerShape(6.dp)),contentAlignment=Alignment.Center){Icon24(icon,Color(0xFF555555),19.dp)}
                Spacer(Modifier.width(12.dp))
            }
            Para(label,16,22)
        }
        Line3()
    }
}

@Composable private fun MainMenu(vm:TutorModel){
    val x=vm.explore
    fun close(){x.menu=false}
    val groups=listOf(
        "서비스" to listOf<Pair<String,()->Unit>>(
            "쌤 찾기" to {vm.enter(Filter())},"홈" to {vm.navigate(Screen.Home)},"쌤 책방" to {vm.page("books")},"학교정보" to {vm.page("school")},
            "나의 수업" to {vm.openClasses()},"내 쌤들" to {vm.openLearning("teachers")}),
        "학습 과정" to listOf<Pair<String,()->Unit>>(
            "학습 계획" to {vm.openLearning("plan")},"학습 기록" to {vm.openLearning("records")},"대화 및 메모" to {vm.openLearning("notes")},"내 교재" to {vm.page("my-books")}),
        "설정과 도구" to listOf<Pair<String,()->Unit>>(
            "함께" to {vm.navigate(Screen.Together)},"용돈미션" to {vm.openMission(0,"missions")},"알림" to {vm.page("notifications")},"음성 설정 (STT·TTS)" to {vm.voiceSetup=true},"AI 모델 (Gemma)" to {vm.gemmaSheet=true},"AI 연결" to {vm.keySheet=true},"학교·학년 설정" to {x.profileSheet=true}))
    // 체험 예시를 보는 동안의 메뉴
    val example=listOf(
        "서비스" to listOf<Pair<String,()->Unit>>(
            "체험 종료" to {vm.endExample()},"홈" to {vm.navigate(Screen.Home)},"나의 수업" to {vm.openLearning("today")},"내 교재" to {vm.page("my-books")},
            "자료 탐색" to {vm.page("books")},"학교족보" to {vm.page("school")}),
        "학습 과정" to listOf<Pair<String,()->Unit>>(
            "함께" to {vm.navigate(Screen.Together)},"용돈미션" to {vm.openMission(0,"missions")},"쌤 과정 전체" to {vm.enter(Filter())},"기간별 과정" to {vm.page("timed")}),
        "설정과 도구" to listOf<Pair<String,()->Unit>>(
            "맞춤 학습" to {vm.page("personal")},"알림" to {vm.page("notifications")},"인쇄 자료 찾기" to {vm.page("print-search")},"1:1 쌤 열기" to {vm.open()},"학교·학년 설정" to {x.profileSheet=true}))
    Sheet("전체 메뉴",::close){
        (if(x.example)example else groups).forEachIndexed{n,(name,items)->
            Para(name,13,20,600,webMuted,Modifier.padding(top=if(n==0)0.dp else 18.dp,bottom=4.dp))
            items.forEach{(label,go)->SheetRow(label,Modifier.testTag("menu-$label"),tilePaths[label]?:tilePaths.getValue("자료")){close();go()}}
        }
    }
}

@Composable private fun Label(text:String){Para(text,15,22,600,modifier=Modifier.padding(top=14.dp,bottom=6.dp))}
@Composable private fun Input(value:String,hint:String,tag:String,onChange:(String)->Unit){
    val shape=RoundedCornerShape(8.dp)
    BasicTextField(value,{onChange(it.take(40))},Modifier.fillMaxWidth().testTag(tag),singleLine=true,textStyle=webStyle(16,22,400,webInk),decorationBox={inner->
        Box(Modifier.fillMaxWidth().height(44.dp).border(1.dp,line3,shape).padding(horizontal=12.dp),contentAlignment=Alignment.CenterStart){
            if(value.isEmpty()&&hint.isNotEmpty())Word(hint,16,22,400,Color(0xFF777777));inner()
        }
    })
}
@Composable private fun Outline(label:String,onClick:()->Unit){
    val shape=RoundedCornerShape(8.dp)
    Box(Modifier.padding(top=10.dp).fillMaxWidth().height(44.dp).clip(shape).border(1.dp,line3,shape).clickable(onClick=onClick),contentAlignment=Alignment.Center){Word(label,15,22,600,webAccent)}
}

@Composable private fun ProfileSheet(vm:TutorModel){
    val x=vm.explore;val catalog=x.catalog
    val old=vm.profile
    fun close(){x.profileSheet=false}
    var school by remember{mutableStateOf(vm.book.school)}
    var region by remember{mutableStateOf(x.kept.region)}
    var schoolId by remember{mutableStateOf(if(vm.book.school.isEmpty())"" else x.kept.schoolId.ifEmpty{catalog.schools.find{it.name==vm.book.school}?.id?:"custom::${vm.book.school}"})}
    var level by remember{mutableStateOf(old?.level?:"고")}
    var grade by remember{mutableIntStateOf(old?.grade?:2)}
    var books by remember{mutableStateOf(x.kept.ownedIndex)}
    var academy by remember{mutableStateOf(x.kept.academy)}
    var query by remember{mutableStateOf("")}
    var custom by remember{mutableStateOf(false)}
    var customName by remember{mutableStateOf("")}
    var customRegion by remember{mutableStateOf("")}
    var error by remember{mutableStateOf(false)}
    fun max(l:String)=if(l=="초")6 else 3
    val levels=linkedMapOf("초" to "초등학교","중" to "중학교","고" to "고등학교")
    Sheet("학교와 학년 변경",::close){
        Muted13("학교와 학년을 설정하면 다음 방문에도 추천에 반영해요.")
        Muted13("예시 학교 목록에서 찾거나 직접 입력해 주세요.",Modifier.padding(top=12.dp))
        Label("학교 검색")
        Input(query,"학교 이름을 입력하세요","school-search"){query=it}
        val matches=catalog.schools.filter{query.isBlank()||(it.name+" "+it.region).lowercase().contains(query.trim().lowercase())}
        val shape=RoundedCornerShape(8.dp)
        Column(Modifier.padding(top=14.dp).fillMaxWidth().heightIn(max=180.dp).border(1.dp,line3,shape).clip(shape).verticalScroll(rememberScrollState())){
            matches.forEach{s->
                val on=schoolId==s.id
                Column(Modifier.fillMaxWidth().background(if(on)Color(0xFFEEEDFB) else Color.White).clickable{
                    schoolId=s.id;school=s.name;region=s.region;level=s.level;grade=grade.coerceAtMost(max(s.level));custom=false}){
                    Para(s.name+" · "+s.region,15,22,400,if(on)webAccent else webInk,Modifier.padding(horizontal=12.dp,vertical=10.dp));Line3()
                }
            }
            if(matches.isEmpty())Muted13("검색 결과가 없어요. 직접 입력할 수 있어요.",Modifier.padding(12.dp))
        }
        Muted13(if(school.isNotEmpty()&&schoolId.isNotEmpty())school+(if(region.isNotEmpty())" · $region" else "") else "학교를 하나 선택해 주세요.",Modifier.padding(top=12.dp))
        Outline("목록에 없는 학교 입력"){custom=!custom;error=false}
        if(custom){
            Label("학교 이름 *");Input(customName,"","custom-name"){customName=it;error=false}
            if(error&&customName.isBlank())Para("학교 이름을 입력해 주세요.",13,20,400,Color(0xFFB3261E))
            Label("지역 *");Input(customRegion,"예: 서울 강서구","custom-region"){customRegion=it;error=false}
            if(error&&customRegion.isBlank())Para("지역을 입력해 주세요.",13,20,400,Color(0xFFB3261E))
            Outline("이 학교 선택"){
                if(customName.isBlank()||customRegion.isBlank())error=true
                else{school=customName.trim();region=customRegion.trim();schoolId="custom:$region:$school";custom=false}
            }
        }
        Label("학교급")
        WebSelect(levels.getValue(level),levels.values.toList(),Modifier.fillMaxWidth().testTag("level"),44.dp,line3,16){v->
            val next=levels.entries.first{it.value==v}.key
            if(next!=level&&schoolId.isNotEmpty()){schoolId="";school="";region=""}
            level=next;grade=grade.coerceAtMost(max(next))
        }
        Label("학년")
        WebSelect("${grade}학년",(1..max(level)).map{"${it}학년"},Modifier.fillMaxWidth().testTag("grade"),44.dp,line3,16){grade=it.dropLast(2).toInt()}
        Para("보유 교재",18,22,700,modifier=Modifier.padding(top=18.dp,bottom=6.dp))
        Muted13("선택 사항 · 예시 교재 목록",Modifier.padding(vertical=6.dp))
        catalog.five.forEachIndexed{i,subject->
            val title=catalog.books[subject]?.firstOrNull()?.title?:return@forEachIndexed
            val on=i in books
            Row(Modifier.fillMaxWidth().clickable{books=if(on)books-i else (books+i).sorted()}.padding(vertical=6.dp),verticalAlignment=Alignment.CenterVertically){
                CheckBox19(on);Spacer(Modifier.width(8.dp));Para(title,15,22,modifier=Modifier.weight(1f))
            }
        }
        Label("관심 과목")
        val names=catalog.interests
        WebSelect(names.find{it.first==academy}?.second?:"선택 안 함",listOf("선택 안 함")+names.map{it.second},Modifier.fillMaxWidth().testTag("interest"),44.dp,line3,16){v->
            academy=names.find{it.second==v}?.first.orEmpty()
        }
        names.find{it.first==academy}?.let{Muted13("추천 기준 · ${grade}학년 · ${it.second}",Modifier.padding(top=10.dp))}
        val ready=schoolId.isNotEmpty()&&school.isNotBlank()
        Box(Modifier.padding(top=16.dp).alpha(if(ready)1f else .45f)){
            Btn("설정 저장",Modifier.testTag("save-profile"),enabled=ready){
                vm.configure(school,level+grade)
                x.kept=x.kept.copy(schoolId=schoolId,region=region,ownedIndex=books,academy=academy)
                x.keepStudy(x.study(vm.profile).copy(school=school,grade=grade.toString()))
                close()
            }
        }
    }
}

// 시험지·교재 범위를 고른 뒤 어느 쌤과 공부할지 고른다 (course-flow.js material)
@Composable private fun MaterialSheet(vm:TutorModel,m:Material){
    val x=vm.explore
    var teacher by remember(m){mutableStateOf<Enrollment?>(null)}
    fun close(){x.material=null}
    fun keepBook(){m.bookRef?.let{if(it !in x.kept.owned)x.kept=x.kept.copy(owned=x.kept.owned+it)}}
    val t=teacher
    if(t==null){
        val mine=vm.book.classes.filter{it.course.subject==m.subject}
        Sheet("공부할 쌤 선택",::close){
            Para(m.title);Para(m.unit,modifier=Modifier.padding(top=12.dp,bottom=8.dp))
            mine.forEach{e->SheetRow(e.plan.teacher+"쌤 · "+e.course.name,Modifier.testTag("teacher")){teacher=e}}
            SheetRow(m.subject+" 쌤 찾기"){close();vm.enter(Filter(subject=m.subject))}
            SheetRow("자유 질문으로 열기",Modifier.testTag("free")){close();vm.open(Session(name=m.title,draft=m.text()))}
        }
    }else{
        val day=t.day()
        val started=day.done||day.report.progress>0||day.report.feedback.isNotBlank()||vm.book.sessions.any{it.id==day.thread&&it.turns.isNotEmpty()}
        Sheet(t.plan.teacher+"쌤 · "+t.course.name,::close){
            Para(m.title+" · "+m.unit,modifier=Modifier.padding(bottom=10.dp))
            if(!started)SheetRow("오늘 목표를 이 범위로 변경하고 수업하기",Modifier.testTag("replace")){
                keepBook();close();vm.updateDay(t.course.id,day.copy(goal=m.unit))
                vm.lesson(vm.book.classes.first{it.course.id==t.course.id});vm.edit(m.text())
            } else Para("진행 중인 목표와 용돈 약속은 그대로 유지해요.",modifier=Modifier.padding(vertical=8.dp))
            SheetRow("추가로 공부하기 · 오늘 목표에 미포함"){keepBook();close();vm.open(Session(name=m.title,draft=m.text()))}
        }
    }
}

// 어느 화면에서든 뜨는 창들
@Composable fun Overlays(vm:TutorModel){
    val x=vm.explore
    if(x.menu)MainMenu(vm)
    if(x.profileSheet)ProfileSheet(vm)
    if(vm.keySheet)KeySheet{vm.keySheet=false}
    if(vm.voiceSetup)VoiceSetup(vm){vm.voiceSetup=false}
    if(vm.makeSheet&&vm.screen==Screen.Reader)MakeSheet(vm){vm.makeSheet=false}
    if(vm.gemmaSheet)GemmaSheet(vm){vm.gemmaSheet=false}
    if(vm.voiceGuide)VoiceGuide(vm)
    x.material?.let{MaterialSheet(vm,it)}
    if(x.docSheet>=0)DocSheet(vm,x.docSheet)
    x.modal?.let{ClassSheet(vm,it)}
    if(x.missing.isNotEmpty())AlertDialog(onDismissRequest={x.missing=""},title={Heading(x.missing)},text={Text("앱에는 아직 없는 화면이에요.")},confirmButton={TextButton({x.missing=""}){Text("확인")}})
}
