package com.hitel.ssai

import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

import android.content.Intent
import android.net.Uri

private val AccentInk=Color(0xff183fb8)
private val Detail=Color(0xff5b697a)
@Composable private fun Option(label:String,active:Boolean=false,primary:Boolean=false,click:()->Unit) {
    Box(Modifier.clip(RoundedCornerShape(22.dp)).background(when{primary->Blue;active->Color(0xffe7edff);else->Color(0xfff1f5ff)})
        .clickable(onClick=click).heightIn(min=44.dp).padding(horizontal=14.dp,vertical=7.dp),contentAlignment=Alignment.Center){
        Text(label,color=if(primary)Color.White else AccentInk,fontSize=13.sp,fontWeight=FontWeight.SemiBold,lineHeight=18.sp)
    }
}
@Composable private fun Note(value:String)=Text(value,fontSize=12.sp,color=Detail,lineHeight=18.sp)

@Composable private fun ResultGroup(content:@Composable ColumnScope.()->Unit){
    Column(Modifier.fillMaxWidth().clip(RoundedCornerShape(22.dp)).background(Color.White)
        .border(1.dp,LineColor,RoundedCornerShape(22.dp)),content=content)
}
@Composable private fun ResultItem(title:String,info:String,price:String,action:String,click:()->Unit){
    Row(Modifier.fillMaxWidth().clickable(onClick=click).heightIn(min=64.dp).padding(15.dp),verticalAlignment=Alignment.CenterVertically,
        horizontalArrangement=Arrangement.spacedBy(8.dp)){
        Column(Modifier.weight(1f)){Text(title,fontWeight=FontWeight.Bold,fontSize=14.sp,color=Ink);Note(info)}
        Column(horizontalAlignment=Alignment.End){Text(price,fontWeight=FontWeight.Bold,color=Blue,fontSize=14.sp);Note("$action ›")}
    }
}
@Composable private fun ProgressCard(c:Chat,t:ServiceTask) {
    val done=c.stopped||c.choiceStatus=="체험 완료"
    val ready=t.missing.isEmpty()
    val label=when{c.stopped->"중단됨";done->"체험 완료";c.choice.isNotBlank()->"승인 확인";ready->"결과 준비됨";else->"조건 확인 중"}
    Column(Modifier.fillMaxWidth().background(Pale,RoundedCornerShape(22.dp)).border(1.dp,LineColor,RoundedCornerShape(22.dp)).padding(15.dp),
        verticalArrangement=Arrangement.spacedBy(11.dp)){
        Row(Modifier.fillMaxWidth(),horizontalArrangement=Arrangement.SpaceBetween){
            Text("한 대화에서 진행",fontSize=14.sp,fontWeight=FontWeight.Bold)
            Text(label,fontSize=12.sp,fontWeight=FontWeight.Bold,color=Blue)
        }
        Row(horizontalArrangement=Arrangement.spacedBy(5.dp)){
            listOf("요청 이해",if(ready)"비교·연결 완료" else "조건 확인",if(c.stopped)"요청 중단" else if(done)"후속 처리 완료" else "선택·후속 질문").forEachIndexed{i,name->
                val ok=i==0||i==1&&ready||i==2&&done
                val current=!ok&&(i==1||ready)
                Column(Modifier.weight(1f),verticalArrangement=Arrangement.spacedBy(6.dp)){
                    Box(Modifier.size(23.dp).background(if(ok)Blue else Color.White,CircleShape).border(1.dp,if(ok||current)Blue else LineColor,CircleShape),contentAlignment=Alignment.Center){
                        Text(if(ok)"✓" else (i+1).toString(),fontSize=11.sp,color=if(ok)Color.White else if(current)Blue else Detail)
                    }
                    Text(name,fontSize=11.sp,color=if(current)Blue else Detail,lineHeight=15.sp)
                }
            }
        }
        Text("기기 안 예시 데이터 · 실제 외부 조회와 실행은 하지 않아요",fontSize=11.sp,color=Detail)
    }
}

@Composable fun SsaiServices(c:Chat,store:SsaiStore,nav:Navigation,notify:(String)->Unit,really:()->Unit,send:(String,String,String)->Unit) {
    val ctx=LocalContext.current
    val s=store.state
    val t=c.task?:ServiceTask()
    val q=c.turns.lastOrNull{it.role=="user"}?.let{it.label?:it.text}.orEmpty()
    var saving by remember{mutableStateOf(false)}
    fun external(url:String){
        val uri=Uri.parse(url)
        val intent=when(uri.scheme){
            "https","http"->Intent(Intent.ACTION_VIEW,uri)
            "tel"->Intent(Intent.ACTION_DIAL,uri)
            else->return
        }
        runCatching{ctx.startActivity(intent)}.onFailure{notify("연결할 앱을 찾을 수 없습니다.")}
    }
    Column(Modifier.fillMaxWidth().padding(bottom=20.dp),verticalArrangement=Arrangement.spacedBy(12.dp)){
        if(c.plan!=null){
            CrewReview(c,c.plan,store,nav,notify)
            return@Column
        }
        if(c.dry){
            Note("계획만 본 대화예요. 전화를 걸거나 앱을 누르지 않았어요.")
            Option("실제로 하기",primary=true,click=really)
            return@Column
        }
        c.call?.let{CallCard(c,it,nav,send)}
        c.job?.let{JobCard(c,it,nav)}
        if(t.comparison)ProgressCard(c,t)
        if(c.choiceStatus=="승인 대기"){
            Row(horizontalArrangement=Arrangement.spacedBy(7.dp)){
                Option("선택 취소"){send("선택 취소","undo","")}
                Option("승인 체험",primary=true){send("승인 체험","approve","")}
            }
        }else if(t.comparison&&!c.stopped&&c.choiceStatus.isEmpty()&&t.missing.isEmpty()){
            val work=t.key=="work"
            val rows=remember(t){SsaiDiscovery.results(t).rows}
            Note("비교 예시  "+t.sources.joinToString(" · "))
            if(t.key!="table")Row(horizontalArrangement=Arrangement.spacedBy(7.dp)){
                val a=if(work)"시급 높은 순" else "낮은 금액순"
                val b=if(work||t.key=="rent")"가까운 순" else "빠른 순"
                Option(a,!t.other){send(a,"sort","price")}
                Option(b,t.other){send(b,"sort","other")}
            }
            if(rows.isNotEmpty())ResultGroup{
                rows.forEachIndexed{i,row->
                    if(i>0)HorizontalDivider(color=LineColor)
                    ResultItem(row.name,row.detail+if(work)"\n"+row.from else "",won(row.price),t.action){send(row.name+" "+t.action,"choose",i.toString())}
                }
            }
            FlowRow(horizontalArrangement=Arrangement.spacedBy(7.dp),verticalArrangement=Arrangement.spacedBy(7.dp)){
                if(work){
                    val watch=if(c.watched)"계속 확인 해제" else "이 조건 계속 확인"
                    Option(watch){send(watch,"watch","")}
                    if(rows.size>=3)Option("3번 업체 문의 문구"){send("3번 업체 문의 문구","","")}
                }
                Option("요청 중단"){send("요청 중단","stop","")}
            }
        }
        if(t.key=="hospital"||t.key=="contacts"){
            ResultGroup{
                SsaiDialogue.contacts(s).filter{t.key!="hospital"||"병원" in it.name}.forEach{v->
                    ResultItem(v.name,v.number,"","연결"){send(v.name,"contact",v.id)}
                }
            }
        }
        if(t.key=="advisors")ResultGroup{
            SsaiDialogue.advisors(s).forEach{(id,p)->ResultItem(p.name,p.work,"","대화"){send(p.name,"advisor",id)}}
        }
        if(t.key=="ars")s.lines.find{it.id==t.target}?.let{line->
            line.assignments.filter{it.crewed}.sortedBy{it.digit}.forEach{a->Option(a.digit.toString()+"번 "+a.title){send(a.title,"menu",a.digit.toString())}}
            Option("수신 시험 열기"){nav.go("trial",line.id)}
        }
        if(t.record.isNotBlank())Option("상담 접수 · 기록 확인"){nav.go("record",t.record)}
        if(t.consent)Option("동의하고 접수 요청",primary=true){send("동의하고 접수 요청","consent","")}
        val contact=SsaiDialogue.contacts(s).find{it.id==t.target}
        val number=if(t.key=="call")Switchboard.number(t.second) else null
        val first=c.turns.firstOrNull{it.role=="user"}
        FlowRow(horizontalArrangement=Arrangement.spacedBy(7.dp),verticalArrangement=Arrangement.spacedBy(7.dp)){
            if(number!=null&&c.call?.status?.active!=true)Option("직접 전화하기 · "+t.second){external("tel:"+number)}
            if(contact!=null&&contact.url.isNotBlank())Option("공식 안내 ↗"){external(contact.url)}
            if(t.target.isNotEmpty()){
                val label=if(t.target in s.pinned.orEmpty())"즐겨찾기 해제" else "즐겨찾기"
                Option(label){send(label,"pin","")}
            }
            if(c.task==null&&c.favor.isEmpty()&&c.turns.lastOrNull()?.role=="assistant"&&first!=null&&first.photos.isNullOrEmpty()&&first.text.length in 6..300&&s.favors.none{it.text==first.text})Option("부탁으로 저장"){saving=true}
            if(t.key in listOf("","hospital","contacts","call")&&q.isNotBlank()&&number==null&&c.turns.lastOrNull{it.role=="user"}?.photos.isNullOrEmpty()&&"Form state:" !in q&&"Context:" !in q){
                val search=Uri.encode((if(t.key=="call")t.first else t.first.ifBlank{q}).take(250))
                Option("웹에서 보기 ↗"){external("https://search.naver.com/search.naver?query="+search)}
                Option("지도에서 보기 ↗"){external("https://map.naver.com/p/search/"+search)}
            }
        }
    }
    if(saving)Sheet("부탁으로 저장",{saving=false}){Column(Modifier.padding(top=8.dp),verticalArrangement=Arrangement.spacedBy(14.dp)){
        val text=c.turns.first{it.role=="user"}.text
        var name by remember{mutableStateOf(text.take(20))};var body by remember{mutableStateOf(text)}
        Input("이름",name,{name=it.take(40)});Input("시킬 일",body,{body=it.take(800)},true)
        Hint("다음에 달라질 말은 {도착지}처럼 중괄호로 감싸세요.")
        Primary("저장",name.isNotBlank()&&body.isNotBlank()){
            val f=Favor(name=name.trim(),text=body.trim(),runs=if(body.trim()==text)1 else 0,used=System.currentTimeMillis())
            store.update{it.putFavor(f).let{n->n.chats.find{x->x.id==c.id}?.let{x->n.putChat(x.copy(favor=f.id))}?:n}};saving=false;notify("액션 › 부탁에 저장했습니다.")
        }
    }}
}

/** Work in another app, inside the conversation it was asked for in. */
@Composable private fun JobCard(c:Chat,j:AppJob,nav:Navigation) {
    val live=AppCenter.live?.takeIf{it.chatId==c.id}
    var expanded by rememberSaveable(j.id){mutableStateOf(false)}
    var logging by remember(j.id){mutableStateOf(false)}
    if(logging)Sheet("기록",{logging=false}){
        val ctx=LocalContext.current
        val lines=remember(j.log){RunLog.plain(RunLogs.read(ctx,j.log))}
        Column(Modifier.padding(top=8.dp),verticalArrangement=Arrangement.spacedBy(12.dp)){
            if(lines.isEmpty())Hint("기록 파일이 없습니다.")
            lines.forEach{(k,v)->Column{Text(k,fontSize=13.sp,fontWeight=FontWeight.Bold,color=Ink);Note(v)}}
            Hint("파일 이름: "+j.log)
            if(lines.isNotEmpty())Primary("파일 보내기"){runCatching{
                val uri=androidx.core.content.FileProvider.getUriForFile(ctx,"com.hitel.ssai.photo",RunLogs.file(ctx,j.log))
                ctx.startActivity(android.content.Intent.createChooser(android.content.Intent(android.content.Intent.ACTION_SEND).setType("application/json").putExtra(android.content.Intent.EXTRA_STREAM,uri)
                    .addFlags(android.content.Intent.FLAG_GRANT_READ_URI_PERMISSION).also{it.clipData=android.content.ClipData.newRawUri("",uri)},"기록 파일 보내기"))
            }.onFailure{android.widget.Toast.makeText(ctx,"파일을 보내지 못했습니다.",android.widget.Toast.LENGTH_SHORT).show()}}
        }
    }
    Column(Modifier.fillMaxWidth().testTag("job-card").background(Color.White,RoundedCornerShape(22.dp)).border(1.dp,LineColor,RoundedCornerShape(22.dp)).padding(16.dp),
        verticalArrangement=Arrangement.spacedBy(10.dp)){
        Row(verticalAlignment=Alignment.CenterVertically,horizontalArrangement=Arrangement.spacedBy(9.dp)){
            Icon(SsaiIcons.named("grid"),null,Modifier.size(20.dp),tint=Blue)
            Text(j.app,Modifier.weight(1f),fontWeight=FontWeight.Bold,fontSize=15.sp,color=Ink)
            Text(if(live!=null&&live.replay)"스킬로 하는 중" else j.status.label,fontSize=12.sp,fontWeight=FontWeight.Bold,color=if(j.status==JobStatus.FAILED)Detail else Blue)
        }
        Note(j.text)
        if(live!=null)Note("지금: "+live.step)
        else if(j.ms>0)Note((if(j.replay)"스킬로 AI 없이 " else "폰 안의 모델이 "+j.thinks+"번 생각하며 ")+"%.1f초".format(j.ms/1000.0)+" 동안 했어요.")
        val next=c.jobs.orEmpty()
        if(next.isNotEmpty())Note("다음 할 일: "+next.joinToString(" → "){it.app+" · "+it.text})
        when(j.status){
            JobStatus.SETUP->Note(AppCenter.needs(androidx.compose.ui.platform.LocalContext.current).filter{!it.ok}.joinToString("\n"){"준비할 것: "+it.title}.ifBlank{"준비가 끝났어요."})
            JobStatus.INSTALL->Note("이 휴대폰에 "+j.app+" 앱이 없어요. Play 스토어에서 어떤 앱인지 보여 드리고 한 번 더 확인한 뒤 설치해요.")
            else->Unit
        }
        if(expanded)j.steps.forEachIndexed{i,s->Note("${i+1}. $s")}
        FlowRow(horizontalArrangement=Arrangement.spacedBy(7.dp),verticalArrangement=Arrangement.spacedBy(7.dp)){
            when{
                live!=null->Option("멈추기",primary=true){AppCenter.stop()}
                AppCenter.live!=null->Unit
                j.status==JobStatus.SETUP->{Option("준비하러 가기",primary=true){nav.go("appSettings")};Option("준비했어요, 시작"){AppCenter.begin(c.id)}}
                j.status==JobStatus.INSTALL->{Option("설치하기",primary=true){AppCenter.install(c.id)};Option("설치했어요, 이어서 하기"){AppCenter.begin(c.id)}}
                j.status in listOf(JobStatus.HANDOVER,JobStatus.STOPPED,JobStatus.WAITING)->Option("이어서 하기",primary=true){AppCenter.begin(c.id)}
                else->Option("다시 하기"){AppCenter.begin(c.id)}
            }
            if(live==null&&j.log.isNotEmpty())Option(if(j.status==JobStatus.DONE)"기록 보기" else "왜 안 됐나 보기"){logging=true}
            if(live==null&&j.steps.isNotEmpty())Option(if(expanded)"한 일 접기" else "한 일 보기"){expanded=!expanded}
            if(live==null&&j.pkg.isNotBlank()&&j.status in listOf(JobStatus.FAILED,JobStatus.STOPPED))Option("이 앱 가르치기"){nav.go("learn",j.pkg)}
            if(live==null&&SkillBook.find(j.skill)!=null)Option("스킬 보기"){nav.go("skill",j.skill)}
        }
    }
}

/** The call inside the conversation: what will be asked, how it is going, and what was said. */
@Composable private fun CallCard(c:Chat,o:CallOffer,nav:Navigation,send:(String,String,String)->Unit) {
    val ctx=LocalContext.current
    val live=CallCenter.live?.takeIf{it.chatId==c.id}
    val open=o.open(c)
    if(o.status==CallStatus.OFFERED&&!open)return
    val status=live?.status?:o.status
    val lines=live?.lines?:o.lines
    var expanded by rememberSaveable(o.id){mutableStateOf(false)}
    Column(Modifier.fillMaxWidth().testTag("call-card").background(Color.White,RoundedCornerShape(22.dp)).border(1.dp,LineColor,RoundedCornerShape(22.dp)).padding(16.dp),
        verticalArrangement=Arrangement.spacedBy(10.dp)){
        Row(verticalAlignment=Alignment.CenterVertically,horizontalArrangement=Arrangement.spacedBy(9.dp)){
            Icon(SsaiIcons.Phone,null,Modifier.size(20.dp),tint=Blue)
            Text(o.who.ifBlank{"대신 전화"},Modifier.weight(1f),fontWeight=FontWeight.Bold,fontSize=15.sp,color=Ink)
            Text(if(live?.owner==true)"직접 통화 중" else status.label,fontSize=12.sp,fontWeight=FontWeight.Bold,color=if(status==CallStatus.FAILED)Detail else Blue)
        }
        if(o.name.isNotBlank()&&o.number.isNotBlank())Note(CallTalk.pretty(o.number))
        Note("용건  "+o.goal)
        if(o.share.isNotBlank())Note("상대에게 말해도 되는 정보  "+o.share)
        if(open){
            Note("상대방에게 AI가 대신 전화했다고 먼저 말해요. 전화 AI: "+CallPrefs.engineName(ctx))
            FlowRow(horizontalArrangement=Arrangement.spacedBy(7.dp),verticalArrangement=Arrangement.spacedBy(7.dp)){
                if(o.number.isNotBlank())Option("전화해 줘",primary=true){send("전화해 줘","call","")}
                Option("안 할래요"){send("안 할래요","nocall","")}
                c.past?.lastOrNull()?.recordId?.takeIf{id->LocalStore.current.state.records.any{it.id==id}}?.let{id->Option("지난 통화 내용 보기"){nav.go("record",id)}}
                if(!CallCenter.ready(ctx))Option("전화 연결 준비"){nav.go("permissions")}
            }
        }
        if(live!=null){
            lines.takeLast(4).forEach{Note((if(it.role=="user")"상대방  " else "AI  ")+it.text)}
            Note("통화 중에는 삼성 통화 화면이 보여야 AI가 듣고 답할 수 있어요.")
            FlowRow(horizontalArrangement=Arrangement.spacedBy(7.dp),verticalArrangement=Arrangement.spacedBy(7.dp)){
                Option("통화 화면 보기",primary=true){com.aicallagent.app.CallAccessibilityService.showCall()}
                if(!live.owner)Option("내가 이어받기"){CallCenter.takeOver()}
                Option("끊기"){CallCenter.hangUp()}
            }
        }else if(lines.isNotEmpty()){
            Option(if(expanded)"통화 내용 접기" else "통화 내용 보기"){expanded=!expanded}
            if(expanded)lines.forEach{Note((if(it.role=="user")"상대방  " else "AI  ")+it.text)}
        }
    }
}

@Composable private fun CrewReview(c:Chat,plan:CrewPlan,store:SsaiStore,nav:Navigation,notify:(String)->Unit){
    if(plan.created.isNotBlank()){
        Option("만든 크루 보기"){nav.go("crew",plan.created)}
        return
    }
    val interview=plan.interview
    val editing=interview?.editing
    var expanded by rememberSaveable(c.id,c.turns.size){mutableStateOf(plan.facts.isNotBlank())}
    fun change(p:CrewPlan){store.update{s->s.putChat(c.copy(plan=p))}}
    fun save(attach:Boolean,draft:Boolean=false){
        val s=store.state
        if(s.chats.find{it.id==c.id}?.plan?.created!="")return
        val p=plan.profile()
        if(listOf(p.name,p.work,p.keywords,p.hello).any{it.isBlank()})return notify("크루 이름, 담당 문의, 키워드와 첫인사를 확인해 주세요.")
        if(s.crews.any{it.id!=editing&&(it.shown.name==p.name||it.live?.profile?.name==p.name)})return notify("같은 이름의 크루가 있어요.")
        if(editing!=null){
            val changed=s.crew(editing)?.revise(plan)?:return notify("기존 크루가 변경되었거나 삭제되었습니다. 크루에서 다시 시작해 주세요.")
            store.update{it.putCrew(changed).putChat(c.copy(plan=plan.copy(created=editing),awaitingReply=false,queued=false))}
            nav.back()
            nav.go("exam",editing)
            return
        }
        if(attach&&s.lines.none{it.id==plan.line})return notify("원래 응대 세트가 삭제되었어요. 연결 없이 저장해 주세요.")
        var crew=Crew(draft=p)
        if(!draft){
            crew=crew.tested()
            if(!crew.ready())return notify("응대 시험을 통과하지 못했어요. 안내 내용을 확인하거나 시험 전 상태로 저장하세요.")
            crew=crew.publish()
        }
        store.update{
            it.putCrew(crew).putChat(c.copy(plan=plan.copy(created=crew.id),awaitingReply=false,queued=false))
        }
        if(attach){nav.tab("receive");nav.go("sets");nav.go("set",plan.line);nav.go("assignment",plan.line+"|crew:"+crew.id)}else nav.go("crew",crew.id)
    }
    val line=plan.line.isNotBlank()
    Column(Modifier.fillMaxWidth().border(1.dp,LineColor,RoundedCornerShape(14.dp)).padding(14.dp),verticalArrangement=Arrangement.spacedBy(10.dp)){
        Row(Modifier.fillMaxWidth().clickable{expanded=!expanded}.heightIn(min=44.dp),verticalAlignment=Alignment.CenterVertically){
            Text(plan.name+" 설정 확인",Modifier.weight(1f),fontWeight=FontWeight.Bold)
            Icon(if(expanded)Icons.Default.ExpandLess else Icons.Default.ExpandMore,"설정 펼치기")
        }
        if(interview!=null){
            if(c.awaitingReply)Note("답변을 받지 못했습니다. 설정을 직접 수정하실 수 있습니다.")
            Note(listOf(interview.sector,interview.role,interview.specialty).filter{it.isNotBlank()}.joinToString(" · "))
            Note(plan.work)
            if(!expanded)Option(if(editing==null)"설정 확인 및 채용" else "변경 내용 확인"){expanded=true}
        }
        if(expanded){
            Input("크루 이름",plan.name,{change(plan.copy(name=it.take(32)))})
            Input("가게 또는 담당자",plan.owner,{change(plan.copy(owner=it.take(64)))})
            if(interview!=null){
                Note("고객에게 물어볼 내용 · "+interview.ask)
                if(interview.boundary.isNotBlank())Note(interview.boundary)
                Fold("세부 설정"){
                    Input("고객에게 물어볼 내용",interview.ask,{change(plan.copy(interview=interview.copy(ask=it.take(400))))},true)
                    Input("내부 응대 기준",interview.guidance,{change(plan.copy(interview=interview.copy(guidance=it.take(1200))))},true)
                    Input("업무 범위",plan.work,{change(plan.copy(work=it.take(300)))},true)
                    Input("연결 키워드",plan.keywords,{change(plan.copy(keywords=it.take(180)))})
                }
            }else{
            Input("담당 문의",plan.work,{change(plan.copy(work=it.take(300)))},true)
            Input("담당 문의 키워드 · 쉼표로 구분",plan.keywords,{change(plan.copy(keywords=it.take(180)))})
            }
            Input("고객에게 할 첫인사",plan.hello,{change(plan.copy(hello=it.take(400)))},true)
            Input("고객에게 공개할 안내 내용",plan.facts,{change(plan.copy(facts=it.take(if(interview==null)900 else 3000)))},true)
            Note("첫인사와 공개 안내 내용을 확인해 주세요. 예약은 희망 일정만 접수합니다. 전화 연결은 별도로 저장합니다.")
            if(editing!=null)Option("변경 초안 저장하고 시험하기",primary=true){save(false,true)}
            else {
            Option(if(line)"크루 만들고 용건에 연결" else "내 크루 만들기",primary=true){save(line)}
            if(line)Option("연결 없이 만들기"){save(false)}
            Option("시험 전 상태로 저장"){save(false,true)}
            }
        }
    }
    Option(if(line)"연결하지 않고 응대 세트로" else "크루 목록으로"){if(line){nav.tab("receive");nav.go("sets")}else nav.tab("crews")}
}
