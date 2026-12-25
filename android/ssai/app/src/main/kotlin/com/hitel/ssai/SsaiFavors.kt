package com.hitel.ssai

import android.content.Intent
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

// 액션 › 부탁, 스킬: work that can be asked for again.

internal fun actionTabs(nav:Navigation,chat:()->Unit)=listOf<Pair<String,()->Unit>>("대화" to chat,"부탁" to {nav.tab("favors")},"스킬" to {nav.tab("skills")})

internal fun runFavor(store:SsaiStore,ask:Ask,f:Favor,values:Map<String,String>,dry:Boolean){
    if(!dry)store.update{s->s.favors.find{it.id==f.id}?.let{s.putFavor(it.copy(runs=it.runs+1,used=System.currentTimeMillis()))}?:s}
    ask(f.fill(values.mapValues{it.value.trim()}),f.id,dry)
}
internal fun state(f:Favor)=when{f.text.isBlank()->ItemState.DRAFT;f.runs==0->ItemState.TRY;else->ItemState.ON}
/** Fills the blanks and starts, or only shows what would be done. */
@Composable internal fun FavorSheet(f:Favor,close:()->Unit,run:(Map<String,String>,Boolean)->Unit){
    var v by remember(f.id){mutableStateOf(emptyMap<String,String>())}
    val full=f.slots.all{!v[it].isNullOrBlank()}
    Sheet(f.name,close){Column(Modifier.padding(top=8.dp),verticalArrangement=Arrangement.spacedBy(14.dp)){
        f.slots.forEach{x->Input(x,v[x].orEmpty(),{v=v+(x to it.take(300))},x.contains("메모")||x.contains("목록"))}
        NoteBox(f.fill(v.filterValues{it.isNotBlank()}))
        Primary("시키기",full){run(v,false)}
        Secondary("계획만 보기",full){run(v,true)}
    }}
}
@Composable internal fun FavorsScreen(store:SsaiStore,nav:Navigation,ask:Ask,chat:()->Unit){
    val s=store.state
    DeskPage("액션",nav,actionTabs(nav,chat),1){
        Spacer(Modifier.height(14.dp))
        DeskInfo("자주 시키는 일을 저장해 두면 달라지는 말만 넣어 다시 시킬 수 있습니다.")
        Spacer(Modifier.height(10.dp))
        if(s.favors.isEmpty())DeskZero("아직 만든 부탁이 없어요.","대화에서 시킨 일을 ‘부탁으로 저장’하거나 아래에서 만들어 보세요.")
        else DeskCard{s.favors.sortedByDescending{maxOf(it.used,it.edited)}.forEach{f->key(f.id){
            DeskRow(f.name.ifBlank{"이름 없음"},f.text){nav.go("favor",f.id)}
            StateChip(state(f));Spacer(Modifier.height(10.dp))
        }}}
        Spacer(Modifier.height(12.dp))
        DeskButton("부탁 만들기",icon=SsaiIcons.Add){val f=Favor();store.update{it.putFavor(f)};nav.go("favor",f.id)}
        val left=Packs.all.filter{it.sector==s.shop.sector||it.personal||s.shop.sector.isBlank()}.flatMap{it.favors}.distinctBy{it.name}.filter{x->s.favors.none{it.name==x.name}}
        if(left.isNotEmpty()){
            DeskHeading("SSAI 추천")
            DeskCard{left.take(8).forEach{f->DeskRow(f.name,f.text,{DeskBadge(icon=SsaiIcons.Add)},false){val n=f.copy(id=uid(),edited=System.currentTimeMillis());store.update{it.putFavor(n)};nav.go("favor",n.id)}}}
        }
    }
}
@Composable internal fun FavorScreen(store:SsaiStore,f:Favor,nav:Navigation,ask:Ask,notify:(String)->Unit){
    var name by rememberSaveable(f.id,f.version){mutableStateOf(f.name)};var text by rememberSaveable(f.id,f.version){mutableStateOf(f.text)}
    var run by remember{mutableStateOf(false)};var delete by remember{mutableStateOf(false)};var old by remember{mutableStateOf(false)}
    val changed=name.trim()!=f.name||text.trim()!=f.text
    fun save():Favor? {
        if(name.isBlank()||text.isBlank()){notify("이름과 시킬 일을 적어 주세요.");return null}
        // A new text has to be tried again.
        val n=(if(f.text.isBlank())f.copy(name=name.trim(),text=text.trim(),edited=System.currentTimeMillis()) else f.change(name.trim(),text.trim())).let{if(it.text!=f.text)it.copy(runs=0) else it}
        store.update{it.putFavor(n)};return n
    }
    fun start(v:Map<String,String>,dry:Boolean){run=false;runFavor(store,ask,store.state.favors.find{it.id==f.id}?:f,v,dry)}
    // An empty one that was never written is not kept.
    DisposableEffect(f.id){onDispose{store.state.favors.find{it.id==f.id}?.let{if(it.text.isBlank()&&it.name.isBlank())store.update{s->s.copy(favors=s.favors.filterNot{x->x.id==f.id})}}}}
    DetailPage("부탁",nav,listOf("복사" to {val n=f.copy(id=uid(),name=f.name+" 복사",origin=Origin.MINE,runs=0,past=null);store.update{it.putFavor(n)};nav.back();nav.go("favor",n.id)})+(if(f.past.isNullOrEmpty())emptyList() else listOf("이전 버전" to {old=true}))+listOf("삭제" to {delete=true})){
        StateHead(state(f),f.origin,when(state(f)){ItemState.DRAFT->"이름과 시킬 일을 적어 주세요.";ItemState.TRY->"아직 시켜 보지 않았습니다. 먼저 계획만 볼 수 있습니다.";else->"${f.runs}번 시켰습니다."},if(f.text.isBlank()||changed)"" else "시키기"){if(f.slots.isEmpty())start(emptyMap(),false) else run=true}
        DeskHeading("내용")
        Input("이름",name,{name=it.take(40)},placeholder="예) 재료 가격 물어보기")
        Input("시킬 일",text,{text=it.take(800)},true,"예) {거래처}에 전화해서 {재료} 오늘 가격을 물어봐 줘")
        DeskInfo("시킬 때마다 달라지는 말은 {재료}처럼 중괄호로 감싸세요. 전화나 앱에서 하는 일은 실행하기 전에 다시 확인합니다.")
        if(changed)DeskButton("저장"){if(save()!=null)notify("저장했습니다.")}
        if(f.text.isNotBlank()&&!changed){DeskHeading("시험");DeskInfo("전화를 걸거나 앱을 누르지 않고 어떤 순서로 할지만 봅니다.");Plain("계획만 보기"){if(f.slots.isEmpty())start(emptyMap(),true) else run=true}}
        val chats=store.state.chats.filter{it.favor==f.id&&it.turns.isNotEmpty()}.sortedByDescending{it.updated}.take(5)
        if(chats.isNotEmpty()){DeskHeading("결과");DeskCard{chats.forEach{c->DeskRow(timeText(c.updated)+(if(c.dry)" · 계획만" else ""),c.turns.last().let{readable(it)}.take(80)){nav.go("chat",c.id)}}}}
    }
    if(run)FavorSheet(f,{run=false},::start)
    if(old)Sheet("이전 버전",{old=false}){f.past.orEmpty().reversed().forEach{t->ChoiceRow(t){store.update{it.putFavor(f.change(f.name,t).copy(runs=0))};old=false}}}
    if(delete)Confirm("부탁 삭제","이 부탁을 지웁니다. 나눈 대화는 남습니다.",{delete=false}){store.update{s->s.copy(favors=s.favors.filterNot{it.id==f.id})};nav.back()}
}

// ---- Skills ----
private fun seconds(ms:Long)="%.1f초".format(ms/1000.0)
private val jobs=listOf("택시와 길찾기" to "택시|길 ?찾|경로|지도|역까지|버스|지하철","연락" to "메시지|문자|전화|메일|보내|카톡|톡","주문과 예약" to "주문|배달|장바구니|예약|구매|쇼핑","음악과 영상" to "재생|영상|노래|음악|틀어|유튜브","일정과 메모" to "알람|일정|메모|타이머|캘린더")
private fun jobOf(s:Skill)=jobs.firstOrNull{Regex(it.second).containsMatchIn(s.goal+" "+s.app)}?.first?:"그 밖의 일"

@Composable internal fun SkillsScreen(nav:Navigation,chat:()->Unit,notify:(String)->Unit){
    val c=LocalContext.current;val scope=rememberCoroutineScope()
    var incoming by remember{mutableStateOf<Skill?>(null)}
    val pick=rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()){uri->
        if(uri!=null)scope.launch{
            val text=withContext(Dispatchers.IO){runCatching{c.contentResolver.openInputStream(uri)!!.use{s->val b=ByteArray(200_000);var n=0;while(n<b.size){val r=s.read(b,n,b.size-n);if(r<0)break;n+=r};b.decodeToString(0,n)}}.getOrNull()}
            val s=text?.let(SkillFile::read)
            if(s==null)notify("앱 조작 순서가 들어 있는 SKILL.md가 아닙니다.") else incoming=s
        }
    }
    DeskPage("액션",nav,actionTabs(nav,chat),2){
        Column(Modifier.padding(top=14.dp),verticalArrangement=Arrangement.spacedBy(12.dp)){
            DeskInfo("다른 앱에서 하는 일을 배워 두면 다음부터 AI 없이 바로 합니다. 대화에서 시키면 알아서 씁니다.")
            AppNeeds(nav)
            AppCenter.learning?.takeIf{it.running}?.let{l->NoteBox(l.app+" 배우는 중 · "+l.stage);Plain("진행 상황 보기"){nav.go("learn",l.pkg)}}
            val skills=SkillBook.skills
            if(skills.isEmpty())DeskZero("아직 배운 스킬이 없어요.","앱을 골라 가르치거나, 대화에서 시키면 하면서 배웁니다.")
            skills.groupBy(::jobOf).toSortedMap(compareBy{n->jobs.indexOfFirst{it.first==n}.let{if(it<0)99 else it}}).forEach{(name,list)->
                DeskHeading(name)
                DeskCard{list.forEach{s->key(s.id){DeskRow(s.goal,s.app+(if(s.runs>0)" · ${s.runs}번 함" else ""),{AppIcon(s.pkg)}){nav.go("skill",s.id)};StateChip(SkillBook.state(s));Spacer(Modifier.height(10.dp))}}}
            }
            DeskButton("앱 가르치기",icon=SsaiIcons.Add){nav.go("learn")}
            Plain("스킬 파일 불러오기"){pick.launch(arrayOf("*/*"))}
        }
    }
    incoming?.let{s->Confirm("이 스킬을 가져올까요?",s.app+" · "+s.goal+"\n\n"+s.steps.mapIndexed{i,x->"${i+1}. "+AppRunner.label(x,emptyMap())}.joinToString("\n")+"\n\n다른 사람이 만든 순서일 수 있으니 내용을 확인해 주세요. 보내기, 주문 같은 버튼은 그래도 누르기 전에 물어봅니다.",{incoming=null}){val k=SkillBook.keep(s.copy(id=uid(),runs=0,fails=0),Origin.TAKEN);nav.go("skill",k.id)}}
}
@Composable internal fun SkillScreen(s:Skill,nav:Navigation,start:(Skill,Map<String,String>)->Unit,notify:(String)->Unit){
    val c=LocalContext.current;val scope=rememberCoroutineScope()
    var delete by remember{mutableStateOf(false)};var run by remember{mutableStateOf(false)};var share by remember{mutableStateOf(false)}
    val save=rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("text/markdown")){uri->
        if(uri!=null)scope.launch{val ok=withContext(Dispatchers.IO){runCatching{c.contentResolver.openOutputStream(uri)!!.use{it.write(SkillBook.text(s).toByteArray())}}.isSuccess};notify(if(ok)"저장했습니다." else "저장하지 못했습니다.")}}
    val st=SkillBook.state(s);val note=SkillBook.note(s.id)
    val asks=s.steps.indexOfFirst{AppScreenText.asks(it)}
    fun go(){if(!AppCenter.ready(c))nav.go("appSettings") else if(s.slots.isEmpty())start(s,emptyMap()) else run=true}
    DetailPage(s.app,nav,listOf("파일로 내보내기" to {save.launch(SkillFile.folder(s)+"-SKILL.md")},"삭제" to {delete=true})){
        Label(s.goal,20f,760)
        StateHead(st,note.origin,when(st){
            ItemState.OFF->if(note.off)"멈춰 두었습니다. 같은 일을 시키면 AI가 처음부터 다시 해 봅니다." else "두 번 이어서 실패해 멈췄습니다. 다시 가르치는 것이 좋습니다."
            ItemState.CHECK->if(s.fails>0)"지난번에 끝내지 못했습니다." else s.app+" 앱이 배운 뒤에 업데이트됐습니다. 한 번 해 보고 확인해 주세요."
            ItemState.TRY->"아직 이 휴대폰에서 해 보지 않았습니다.";ItemState.DRAFT->"순서가 비어 있습니다.";else->"같은 일을 시키면 AI 없이 바로 합니다."
        },if(st==ItemState.OFF)"다시 사용하기" else if(st==ItemState.DRAFT)"다시 가르치기" else if(st==ItemState.ON)"" else "시험하기"){when(st){ItemState.OFF->SkillBook.use(s.id,true);ItemState.DRAFT->nav.go("learn",s.pkg);else->go()}}
        if(note.trouble.isNotBlank())NoteBox("막힌 까닭 · "+note.trouble)
        DeskHeading("내용")
        if(s.slots.isNotEmpty())DeskInfo("필요한 정보 · "+s.slots.joinToString(", "))
        DeskCard{s.steps.forEachIndexed{i,x->Row(Modifier.padding(vertical=9.dp)){Label("${i+1}",14f,700,Blue,Modifier.width(26.dp));Label(AppRunner.label(x,emptyMap()),14f,450,modifier=Modifier.weight(1f));if(AppScreenText.asks(x))Chip("누르기 전에 물어봄",Tone.ORANGE)}}}
        if(s.phrases.isNotEmpty())DeskInfo("이렇게 말하면 바로 합니다 · "+s.phrases.takeLast(3).joinToString(" / "))
        if(st==ItemState.ON){DeskHeading("시험");DeskInfo(if(asks>=0)"보내기나 호출 같은 버튼 앞에서 멈추고 물어봅니다. 그때 멈추면 실제로 보내지 않습니다." else "실제로 한 번 해 봅니다.");Plain("지금 해 보기"){go()}}
        DeskHeading("결과")
        DeskInfo((if(s.runs>0)"${s.runs}번 함 · 최근 "+seconds(s.lastMs) else "아직 없음")+(if(note.app.isNotBlank())"\n마지막으로 된 환경 · "+s.app+" "+note.app+" · "+note.phone+(if(note.model.isBlank())"" else " · "+note.model) else ""))
        Plain("이 앱 다시 가르치기"){nav.go("learn",s.pkg)}
        // Only what has really worked here, and only one's own.
        if(note.origin==Origin.MINE&&st==ItemState.ON&&s.runs>0&&Desk.on("share"))Plain("다른 사람과 공유하기"){if(Desk.account==null){notify("로그인하면 공유할 수 있습니다.");nav.go("account")} else share=true}
        if(st!=ItemState.OFF)DeskLink("이 스킬 멈추기"){SkillBook.use(s.id,false)}
    }
    if(run){
        var v by remember{mutableStateOf(emptyMap<String,String>())}
        Sheet("필요한 정보",{run=false}){Column(Modifier.padding(top=8.dp),verticalArrangement=Arrangement.spacedBy(14.dp)){
            s.slots.forEach{x->Input(x,v[x].orEmpty(),{v=v+(x to it.take(100))})}
            Primary("시작",s.slots.all{!v[it].isNullOrBlank()}){run=false;start(s,v.mapValues{it.value.trim()})}
        }}
    }
    if(share)Sheet("이 내용을 공유할까요?",{share=false}){Column(Modifier.padding(top=8.dp),verticalArrangement=Arrangement.spacedBy(12.dp)){
        Label(s.app+" · "+s.goal,16f,700,line=1.4f)
        DeskCard{s.steps.forEachIndexed{i,x->Label("${i+1}. "+AppRunner.label(x,emptyMap()),14f,450,modifier=Modifier.padding(vertical=7.dp))}}
        DeskInfo("위 순서와 앱 버전, 기종만 올라갑니다. 화면 내용과 입력했던 말은 올리지 않습니다. 이름, 주소, 전화번호가 보이면 공유하지 마세요. 관리자가 확인한 뒤 공개합니다.")
        Primary("공유 신청",!Desk.busy){Desk.share(c,s){why->notify(why.ifEmpty{"신청했습니다. 메뉴 › 계정에서 결과를 볼 수 있습니다."});if(why.isEmpty())share=false}}
    }}
    if(delete)Confirm("스킬 삭제","“"+s.goal+"” 스킬을 지웁니다.",{delete=false}){nav.back();SkillBook.forget(s.id)}
}
