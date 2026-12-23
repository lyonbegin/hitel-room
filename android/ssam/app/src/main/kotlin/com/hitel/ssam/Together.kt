package com.hitel.ssam

// 웹 함께(home-review/weekly/app.js)의 화면과 창 전부
import android.content.Context
import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.*
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.*
import com.google.gson.Gson

data class TCourse(val index:Int=0,val sub:String="",val teacher:String="",val title:String="",val n:Int=0,val total:Int=0,val school:String="",val kind:String="")
data class Joined(val course:TCourse=TCourse(),val n:Int=1,val total:Int=0,val capacity:Int=5,val mode:String="",val code:String="",val msg:List<String> = emptyList(),val consent:Boolean=false)
data class Rooms(val rooms:List<Joined> = emptyList())
private data class Draft(val course:TCourse,val n:Int,val mode:String="",val code:String="",val total:Int=course.total,val capacity:Int=5,val secret:Int=0,val length:Int=1)

private sealed interface Pop{
    data object Help:Pop;data object Search:Pop;data object Books:Pop;data object Code:Pop;data object Reset:Pop;data object Create:Pop;data object Setup:Pop;data object Preview:Pop
    data class Inside(val title:String):Pop;data class Invite(val title:String):Pop
}

private val courses=listOf(
    TCourse(0,"대수","수리","수열 기출 집중 분석",4,50000,"등촌고","기출문제집"),
    TCourse(1,"영어","리듬","빈칸 추론과 문장 삽입",3,40000,"전국","수능특강"),
    TCourse(2,"문학","글빛","현대시 표현법과 감상",2,30000,"등촌고","교과서"),
    TCourse(3,"대수","수리","삼각함수의 그래프와 주기",3,50000,"등촌고","교과서"),
    TCourse(4,"물리학","탐구","행성의 운동",4,35000,"전국","기출문제집"),
    TCourse(5,"정보","코딩","파이썬 알고리즘",2,45000,"전국","교과서"))
private val sorts=listOf("마감순","낮은 가격순","참여 많은 순")
private val books=listOf("기출문제집","수능특강","교과서")

private val TCourse.line get()="$sub · $teacher 쌤"+if(school.isEmpty())"" else " · $school"
private fun money(n:Int)="%,d원".format(n)
private fun split(total:Int,count:Int)=total/count+if(total%count>0)1 else 0

// .start: 과목 그림 + 작은 설명 + 강좌명
@Composable private fun Lead(c:TCourse,narrow:Boolean=false,after:@Composable ()->Unit={}){
    Row(Modifier.fillMaxWidth().heightIn(min=45.dp),verticalAlignment=Alignment.CenterVertically){
        Thumb(c.index);Spacer(Modifier.width(if(narrow)8.dp else 12.dp))
        Column(Modifier.weight(1f)){Para(c.line,13,22,400,webMuted);Para(c.title,16,23,600)}
        after()
    }
}

@Composable private fun RoomCard(c:TCourse,n:Int,cap:Int,total:Int,note:String,compact:Boolean,narrow:Boolean,onClick:()->Unit){
    Column(Modifier.fillMaxWidth().clickable(onClick=onClick)){
        Spacer(Modifier.height(16.dp))
        Lead(c,narrow){Glyph("chev",Color(0xFF888888),17.dp)}
        Spacer(Modifier.height(11.dp))
        Row(Modifier.fillMaxWidth().height(24.dp),verticalAlignment=Alignment.CenterVertically){
            Row(horizontalArrangement=Arrangement.spacedBy(if(narrow)2.dp else 4.dp)){
                repeat(cap){i->Box(Modifier.size(if(narrow)9.dp else 13.dp,5.dp).background(if(i<n)webAccent else webRule,RoundedCornerShape(3.dp)))}
            }
            Spacer(Modifier.width(if(narrow)8.dp else 12.dp));Word("$n/${cap}명",13,20,400,webMuted)
            Spacer(Modifier.weight(1f))
            Word("${cap}명일 때　",13,20,400,webMuted);Word(if(total>0)money(split(total,cap)) else "확인 전",if(compact)16 else 17,24,700,webAccent)
        }
        Spacer(Modifier.height(11.dp))
        Row(Modifier.fillMaxWidth().height(22.dp),verticalAlignment=Alignment.CenterVertically){
            val warm=n==cap-1
            Box(Modifier.background(if(warm)Color(0xFFFCEEEE) else webTint,RoundedCornerShape(4.dp)).padding(horizontal=6.dp,vertical=2.dp)){
                Word(if(n==cap)"모집 완료" else "${cap-n}자리 남음",12,18,600,if(warm)Color(0xFFAC2835) else Color(0xFF276452))
            }
            Word("　$note",13,20,400,webMuted)
            Spacer(Modifier.weight(1f))
            Word("혼자 "+if(total>0)money(total) else "수강료 미정",13,20,400,webMuted)
        }
        Spacer(Modifier.height(16.dp))
        HorizontalDivider(thickness=1.dp,color=webRule)
    }
}

@Composable private fun Banner(colored:Boolean,onClick:()->Unit){
    Box(Modifier.fillMaxWidth().heightIn(min=126.dp).clip(RoundedCornerShape(8.dp)).background(webTint).clickable(onClick=onClick)){
        Art(Modifier.align(Alignment.BottomEnd).fillMaxWidth(.39f))
        Column(Modifier.align(Alignment.CenterStart).padding(16.dp)){
            listOf(listOf("수강료는 " to false,"함께" to true," 나누고" to false),listOf("AI 과외는 " to false,"1:1로" to true)).forEach{parts->
                Text(buildAnnotatedString{parts.forEach{(t,hi)->if(hi&&colored)withStyle(SpanStyle(color=webAccent)){append(t)} else append(t)}},style=webStyle(20,28,700,webInk))
            }
            if(colored){Spacer(Modifier.height(13.dp));Word("5명 모이면 수강료가 1/5",13,20,400,webMuted)}
        }
    }
}

@Composable private fun Actions(narrow:Boolean,compact:Boolean,onCreate:()->Unit,onCode:()->Unit){
    Row(horizontalArrangement=Arrangement.spacedBy(10.dp)){
        listOf(Triple("plus","공부방 만들기",true),Triple("key","초대 코드 입력",false)).forEach{(icon,label,solid)->
            val color=if(solid)Color.White else webAccent
            Row(Modifier.weight(1f).height(44.dp).clip(RoundedCornerShape(5.dp)).background(if(solid)webAccent else webTint)
                .then(if(solid)Modifier else Modifier.border(1.dp,webAccent,RoundedCornerShape(5.dp)))
                .clickable{if(solid)onCreate() else onCode()},horizontalArrangement=Arrangement.Center,verticalAlignment=Alignment.CenterVertically){
                Glyph(icon,color,if(narrow)18.dp else 22.dp);Spacer(Modifier.width(6.dp));Word(label,if(compact)14 else 15,22,600,color)
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable fun Together(vm:TutorModel){
    val context=LocalContext.current
    val prefs=remember{context.getSharedPreferences("ssam_extra",Context.MODE_PRIVATE)}
    var data by remember{mutableStateOf(prefs.getString("together",null)?.let{Gson().fromJson(it,Rooms::class.java)}?:Rooms())}
    var tab by remember{mutableIntStateOf(0)}
    var filter by remember{mutableStateOf("전체")}
    var sort by remember{mutableStateOf("마감순")}
    var query by remember{mutableStateOf("")}
    var sorting by remember{mutableStateOf(false)}
    var pop by remember{mutableStateOf<Pop?>(null)}
    var draft by remember{mutableStateOf<Draft?>(null)}
    val book=vm.book
    fun put(rooms:List<Joined>){data=Rooms(rooms);prefs.edit().putString("together",Gson().toJson(data)).apply()}
    fun find(title:String)=data.rooms.find{it.course.title==title}
    fun edit(room:Joined)=put(data.rooms.map{if(it.course.title==room.course.title)room else it})
    fun close(){pop=null}
    fun choose(c:TCourse){
        if(find(c.title)!=null){pop=Pop.Inside(c.title);return}
        draft=Draft(c,1);pop=Pop.Setup
    }
    fun join(c:TCourse){draft=Draft(c,c.n+1,"공개 모집");pop=Pop.Preview}
    LaunchedEffect(Unit){vm.explore.room?.let{vm.explore.room=null;choose(it)}}

    BoxWithConstraints(Modifier.fillMaxSize().background(Color.White)){
        val compact=maxWidth<=390.dp
        val narrow=maxWidth<=380.dp
        Column(Modifier.fillMaxSize()){
            val year=book.grade.filter(Char::isDigit)
            TopBar("함께",sub=if(book.school.isEmpty())"공동 수강" else book.school+if(year.isEmpty())"" else " ${year}학년"){
                HeaderIcon("search","공부방 검색"){pop=Pop.Search}
                Spacer(Modifier.width(8.dp))
                HeaderIcon("help","공동 수강 안내"){pop=Pop.Help}
                MenuButton{vm.explore.menu=true}
            }
            key(tab){
                Column(Modifier.weight(1f).fillMaxWidth().testTag("together").verticalScroll(rememberScrollState())){
                    Tabs(listOf("방 찾기","내 공부방"),tab){tab=it}
                    Column(Modifier.fillMaxWidth().padding(start=16.dp,end=16.dp,top=16.dp,bottom=24.dp)){
                        if(tab==1){
                            if(data.rooms.isEmpty()){
                                Column(Modifier.fillMaxWidth().padding(start=5.dp,end=5.dp,top=45.dp,bottom=25.dp),horizontalAlignment=Alignment.CenterHorizontally){
                                    Box(Modifier.size(56.dp).background(webSoft,CircleShape),contentAlignment=Alignment.Center){Glyph("group",webAccent,28.dp)}
                                    Spacer(Modifier.height(17.dp))
                                    Para("아직 참여한 공부방이 없어요",20,28,700,align=TextAlign.Center)
                                    Para("듣고 싶은 강좌를 골라 친구와 수강료를 나눠 보세요.",13,20,400,webMuted,Modifier.padding(top=8.dp,bottom=22.dp),TextAlign.Center)
                                    Btn("모집 중인 공부방 찾기"){tab=0}
                                }
                            }else{
                                Title("내 공부방",true)
                                data.rooms.forEach{r->RoomCard(r.course,r.n,r.capacity,r.total,r.mode,compact,narrow){pop=Pop.Inside(r.course.title)}}
                            }
                            Spacer(Modifier.height(12.dp))
                            Actions(narrow,compact,{pop=Pop.Create},{pop=Pop.Code})
                        }else{
                            Banner(true){pop=Pop.Help}
                            Spacer(Modifier.height(12.dp))
                            Actions(narrow,compact,{pop=Pop.Create},{pop=Pop.Code})
                            Row(Modifier.fillMaxWidth().padding(top=24.dp,bottom=12.dp).height(36.dp),verticalAlignment=Alignment.CenterVertically){
                                Word("모집 중인 공부방",20,28,700)
                                Spacer(Modifier.weight(1f))
                                Box{
                                    Row(Modifier.width(86.dp).height(36.dp).testTag("sort").clickable{sorting=true},verticalAlignment=Alignment.CenterVertically){
                                        Word(sort,13,22,600,webMuted)
                                        Spacer(Modifier.weight(1f))
                                        val down=remember{webPath("M3 5l4 4 4-4")}
                                        Canvas(Modifier.size(14.dp)){val k=size.width/14f;scale(k,k,Offset.Zero){drawPath(down,Color(0xFF585B67),style=Stroke(1.4f))}}
                                    }
                                    DropdownMenu(sorting,{sorting=false},containerColor=Color.White){
                                        sorts.forEach{s->DropdownMenuItem({Word(s,14,20,if(s==sort)600 else 400)},{sort=s;sorting=false},Modifier.testTag("sort:$s"))}
                                    }
                                }
                            }
                            FlowRow(horizontalArrangement=Arrangement.spacedBy(6.dp),verticalArrangement=Arrangement.spacedBy(6.dp)){
                                listOf("전체","한 자리 남음","우리 학교","교재별").forEach{name->
                                    val byBook=name=="교재별"
                                    val on=if(byBook)filter in books else filter==name
                                    val label=if(byBook)(if(on)filter else name)+" ﹀" else name
                                    Box(Modifier.height(32.dp).clip(RoundedCornerShape(18.dp)).background(if(on)Color(0xFF333333) else Color(0xFFF2F2F2))
                                        .clickable{if(byBook)pop=Pop.Books else filter=name}.padding(horizontal=if(compact)10.dp else 12.dp),contentAlignment=Alignment.Center){
                                        Word(label,13,20,if(on)600 else 500,if(on)Color.White else Color(0xFF444444))
                                    }
                                }
                            }
                            if(query.isNotEmpty())Word("$query 검색 해제",13,22,600,webAccent,Modifier.padding(top=12.dp).clickable{query=""})
                            // 참여한 방은 빼고, 우리 학교는 등촌고를 설정했을 때만 보인다
                            val list=courses.filter{c->find(c.title)==null&&(query.isEmpty()||"${c.sub} ${c.teacher} ${c.title} ${c.n} ${c.total} ${c.school} ${c.kind}".contains(query))&&when(filter){
                                "전체"->true;"한 자리 남음"->c.n==4;"우리 학교"->c.school=="등촌고"&&book.school.contains("등촌");else->c.kind==filter}}
                            val ordered=when(sort){"낮은 가격순"->list.sortedBy{it.total};"참여 많은 순"->list.sortedByDescending{it.n};else->list}
                            ordered.forEach{c->RoomCard(c,c.n,5,c.total,if(c.index==0)"내일 마감" else "${c.index+1}일 뒤 마감",compact,narrow){join(c)}}
                            if(ordered.isEmpty())Para("조건에 맞는 모집 중인 공부방이 없어요.",13,20,400,webMuted,Modifier.fillMaxWidth().padding(top=45.dp,bottom=47.dp),TextAlign.Center)
                        }
                        FlowRow(Modifier.fillMaxWidth().padding(top=24.dp),horizontalArrangement=Arrangement.Center,itemVerticalAlignment=Alignment.CenterVertically){
                            Word("이 기기에서만 저장돼요. 실제 결제는 없어요. ",12,18,400,webMuted)
                            Text("공부방 초기화",Modifier.clickable{pop=Pop.Reset}.padding(9.dp),style=webStyle(12,18,600,webMuted).copy(textDecoration=TextDecoration.Underline))
                        }
                    }
                }
            }
        }
    }

    when(val p=pop){
        null->{}
        Pop.Help->Sheet("공동 수강 안내",::close,"확인",::close){
            Banner(false,{})
            Para("강좌 수강료를 마감 인원으로 나눠요. 수업은 AI 쌤과 각자 진행하고, 일정과 대화는 공부방에서 공유해요.",modifier=Modifier.padding(top=22.dp))
        }
        Pop.Search->{
            var value by remember{mutableStateOf(query)}
            Sheet("공부방 검색",::close,"검색",{query=value.trim();tab=0;filter="전체";close()}){
                Field(value,{value=it},Modifier.testTag("query"),"과목, 쌤, 강좌명",pill=true)
            }
        }
        Pop.Books->Sheet("교재별 보기",::close){books.forEach{b->Choice({filter=b;close()}){Word(b,15,22,500)}}}
        Pop.Code->{
            var value by remember{mutableStateOf("")}
            var error by remember{mutableStateOf("")}
            fun redeem(){
                val code=value.trim().uppercase()
                val mine=data.rooms.find{it.code==code}
                val example=courses[3]
                when{
                    mine!=null->pop=Pop.Inside(mine.course.title)
                    code!="SSAM25"->error="초대 코드를 확인해 주세요."
                    find(example.title)!=null->pop=Pop.Inside(example.title)
                    else->{draft=Draft(example,4,"초대 전용",code);pop=Pop.Preview}
                }
            }
            Sheet("초대 코드 입력",::close,"초대장 확인",::redeem){
                Para("친구가 보낸 코드를 입력해 주세요")
                Field(value,{value=it},Modifier.testTag("code"),"초대 코드")
                Column(Modifier.padding(top=12.dp).fillMaxWidth().background(webSoft,RoundedCornerShape(8.dp)).padding(14.dp)){
                    Para("체험용 초대장 · SSAM25")
                    Word("예시 코드 넣기",13,30,600,webAccent,Modifier.clickable{value="SSAM25"})
                    Para("바다님의 삼각함수 스터디",13,20,400,webMuted,Modifier.padding(top=10.dp))
                }
                if(error.isNotEmpty())Para(error,13,20,400,Color(0xFFAC2835),Modifier.padding(top=12.dp))
            }
        }
        Pop.Reset->Sheet("공부방 초기화",::close,"초기화",{put(emptyList());tab=0;filter="전체";sort="마감순";query="";close()}){
            Para("이 기기에서 만든 공부방과 대화만 초기화해요.")
        }
        Pop.Create->Sheet("공부방 만들기",::close){
            Para("어떤 강좌를 함께 들을까요?",16,23,600)
            // 내가 등록한 수업도 고를 수 있다
            val mine=book.classes.mapIndexed{i,e->TCourse(6+i,e.course.subject,e.plan.teacher,e.course.name)}
            (courses+mine).forEach{c->Choice({choose(c)}){Lead(c)}}
        }
        Pop.Setup->draft?.let{d->
            var total by remember(d.course.title){mutableStateOf(d.total.toString())}
            var menu by remember{mutableStateOf(false)}
            Sheet("모집 방식 정하기",::close,"내 수강료 확인",{
                draft=d.copy(total=total.toIntOrNull()?.coerceIn(0,10_000_000)?:d.total,mode=(if(d.secret==1)"초대 전용" else "공개 모집")+" · "+listOf(1,3,7)[d.length]+"일")
                pop=Pop.Preview
            }){
                Lead(d.course)
                Para("총 수강료",modifier=Modifier.padding(top=8.dp))
                Field(total,{total=it.filter(Char::isDigit)},Modifier.testTag("total"),number=true,limit=8)
                Para("모집 정원")
                Box{
                    Row(Modifier.fillMaxWidth().padding(vertical=8.dp).heightIn(min=44.dp).border(1.dp,webEdge,RoundedCornerShape(5.dp)).testTag("capacity").clickable{menu=true}.padding(horizontal=12.dp),verticalAlignment=Alignment.CenterVertically){
                        Word("${d.capacity}명",16,22,400);Spacer(Modifier.weight(1f));Word("﹀",13,20,400,webMuted)
                    }
                    DropdownMenu(menu,{menu=false},containerColor=Color.White){
                        (maxOf(2,d.n)..5).forEach{n->DropdownMenuItem({Word("${n}명",15,22,400)},{draft=d.copy(capacity=n,total=total.toIntOrNull()?:d.total);menu=false})}
                    }
                }
                Para("참여 방법",16,23,600,modifier=Modifier.padding(top=22.dp))
                Seg(listOf("공개 모집","초대 전용"),d.secret){draft=d.copy(secret=it,total=total.toIntOrNull()?:d.total)}
                Para(if(d.secret==1)"초대 코드로만 참여할 수 있어요." else "방 찾기에 표시돼요. 초대 코드로도 참여할 수 있어요.",13,20,400,webMuted)
                Para("모집 기간",16,23,600,modifier=Modifier.padding(top=22.dp))
                Seg(listOf("1일","3일","7일"),d.length){draft=d.copy(length=it,total=total.toIntOrNull()?:d.total)}
                Detail("방장인 나 포함","${d.n}/${d.capacity}명")
            }
        }
        Pop.Preview->draft?.let{d->
            val now=split(d.total,d.n);val full=split(d.total,d.capacity)
            fun confirm(){
                if(find(d.course.title)==null){
                    put(data.rooms+Joined(d.course,d.n,d.total,d.capacity,d.mode,d.code.ifEmpty{"SSAM${31+d.course.index}"}))
                }
                tab=1;pop=Pop.Inside(d.course.title)
            }
            if(d.total==0)Sheet("공부방 만들기",::close,"공부방 만들기",::confirm){
                Lead(d.course)
                Para("수강료가 등록되지 않은 수업이에요. 결제 없이 공부방만 만들어요.",13,20,400,webMuted,Modifier.padding(top=12.dp))
            }else Sheet("내 수강료 확인",::close,if(d.n==1)"공부방 만들기" else "참여하기",::confirm){
                Lead(d.course)
                Column(Modifier.padding(top=22.dp).fillMaxWidth().background(webSoft,RoundedCornerShape(8.dp)).padding(14.dp)){
                    Detail("전체 수강료",money(d.total))
                    Detail("나를 포함한 인원","${d.n}/${d.capacity}명")
                    Detail("현재 인원으로 마감하면",money(now))
                    Detail("${d.capacity}명이 모이면",money(full))
                    Detail("최대 추가 부담",money(now-full))
                }
                Para("1원 단위 차이는 신청 순서대로 배분해 합계를 보존해요. 모집 마감 후 최종 금액에 다시 동의해야 하며 실제 결제는 없어요.",13,20,400,webMuted,Modifier.padding(top=12.dp))
            }
        }
        is Pop.Inside->find(p.title)?.let{r->
            var message by remember(p.title){mutableStateOf("")}
            Sheet("내 공부방",::close,"나의 수업에서 이어가기",{close();vm.openClasses()}){
                Lead(r.course)
                Spacer(Modifier.height(5.dp))
                Detail("참여 인원","${r.n}/${r.capacity}명")
                Detail("전체 수강료",money(r.total))
                Detail("모집 방식",r.mode)
                Detail("공동 목표","오늘의 과목별 학습 마치기")
                if(r.n==r.capacity){
                    Detail("최종 개인 부담액",money(split(r.total,r.n)))
                    if(r.consent)Para("최종 금액에 동의했어요. 결제 서비스는 연결되지 않아 결제 대기 상태입니다.",13,20,400,webMuted,Modifier.padding(top=12.dp))
                    else Btn("최종 금액에 동의",kind="light"){edit(r.copy(consent=true))}
                }
                Btn("친구 초대",Modifier.padding(top=10.dp),"light"){pop=Pop.Invite(p.title)}
                Para("공부방 대화",16,23,600,modifier=Modifier.padding(top=22.dp))
                Para("오늘은 개념부터 같이 정리해요.",14,21,400,webInk,Modifier.padding(top=14.dp).fillMaxWidth().background(webTint,RoundedCornerShape(8.dp)).padding(14.dp))
                r.msg.forEach{Para("나 · $it",modifier=Modifier.padding(top=12.dp))}
                Field(message,{message=it},Modifier.testTag("message"),"연습 메시지 입력")
                Btn("대화 남기기",kind="gray"){if(message.isNotBlank()){edit(r.copy(msg=r.msg+message.trim()));message=""}}
                Para("대화는 이 기기에만 남아요.",13,20,400,webMuted,Modifier.padding(top=12.dp))
            }
        }
        is Pop.Invite->find(p.title)?.let{r->
            Sheet("친구 초대",::close,"공부방으로",{pop=Pop.Inside(p.title)}){
                Para("체험용 코드")
                Para(r.code,20,28,700,webInk,Modifier.padding(top=12.dp).fillMaxWidth().background(webSoft,RoundedCornerShape(8.dp)).padding(14.dp))
                Para("이 기기에서만 사용할 수 있어요.",13,20,400,webMuted,Modifier.padding(top=12.dp))
            }
        }
    }
}
