package com.hitel.ssai

import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp

// 전체 업무, 맡긴 일과 대화, 연락처, 나의 앱: the web app's list pages (app.js, home.js).

@Composable private fun Scrolling(options:List<String>,current:String,choose:(String)->Unit){
    Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),horizontalArrangement=Arrangement.spacedBy(6.dp)){
        options.forEach{o->Pill(o,current==o,Blue){choose(o)}}
    }
}

@Composable fun AllTopics(catalog:Catalog,nav:Navigation,openChat:(String)->Unit){
    val categories=catalog.tasks.map{it.topic}.distinct()
    var chosen by rememberSaveable{mutableStateOf(nav.current.id.takeIf{it in categories}?:"전체")}
    val rows=catalog.tasks.filter{chosen=="전체"||it.topic==chosen}
    StudioPage("전체 업무",nav){
        Scrolling(listOf("전체")+categories,chosen){chosen=it}
        DeskHeading(if(chosen=="전체")"모든 분야" else chosen,"${rows.size}개")
        DeskCard{rows.forEach{t->DeskRow(t.name,t.topic){openChat(t.prompt)}}}
    }
}

private fun chatStatus(c:Chat)=when{c.stopped->"중단";c.choiceStatus.isNotEmpty()->c.choiceStatus;c.watched->"계속 확인";else->"SSAI 대화"}

@Composable fun ChatListScreen(store:SsaiStore,nav:Navigation,openChat:(String)->Unit){
    var filter by rememberSaveable{mutableStateOf("전체")}
    val rows=store.state.chats.filter{it.turns.isNotEmpty()||!it.draft.isNullOrBlank()}
        .filter{filter=="전체"||(if(filter=="계속 확인")it.watched else chatStatus(it)==filter)}.sortedByDescending{it.updated}
    StudioPage("맡긴 일과 대화",nav){
        Scrolling(listOf("전체","계속 확인","승인 대기","체험 완료","중단"),filter){filter=it}
        if(rows.isEmpty())DeskZero("아직 대화가 없어요.")
        else DeskCard{rows.forEach{c->DeskRow(c.title,(if(c.watched)"계속 확인 · " else "")+chatStatus(c)+" · "+timeText(c.updated),{DeskBadge(icon=SsaiIcons.Chat)}){nav.go("chat",c.id)}}}
        DeskButton("새 대화"){openChat("")}
    }
}

@Composable fun DirectoryScreen(store:SsaiStore,nav:Navigation,kind:String,openChat:(String)->Unit,notify:(String)->Unit){
    val ctx=LocalContext.current
    var search by rememberSaveable{mutableStateOf("")};var adding by remember{mutableStateOf(false)}
    var name by rememberSaveable{mutableStateOf("")};var num by rememberSaveable{mutableStateOf("")}
    fun matches(value:String)=value.contains(search,true)
    fun start(action:Intent){runCatching{ctx.startActivity(action)}.onFailure{notify("연결할 앱을 열 수 없습니다.")}}
    StudioPage(when(kind){"ai"->"AI 상담사";"ars"->"보이는 ARS";"saved"->"즐겨찾기와 연락처";else->"전화·연락처"},nav){
        Input("검색",search,{search=it},placeholder="이름이나 업무")
        if(kind=="ai"){
            val samples=sampleProfiles.filter{matches(it.name+it.work)}
            val mine=store.state.crews.filter{it.operational&&it.listed&&matches(it.shown.name+it.shown.work)}
            if(samples.isEmpty()&&mine.isEmpty())DeskZero("일치하는 상담사가 없습니다.")
            else DeskCard{
                samples.forEach{p->DeskRow(p.name,"체험 · "+p.work,{DeskBadge(icon=SsaiIcons.Agent)}){openChat(p.name+"와 상담할래")}}
                mine.forEach{c->DeskRow(c.live!!.profile.name,"이 기기 · "+c.live.profile.work,{DeskBadge(icon=SsaiIcons.Agent)}){openChat(c.live.profile.name+"와 상담할래")}}
            }
        }else if(kind=="ars"){
            DeskInfo("원격 전용 웹 상담 연결 전입니다. 아래는 기기 내 수신 시험입니다.")
            val lines=store.state.lines.filter{matches(it.name)}
            if(lines.isEmpty())DeskZero("등록한 보이는 ARS가 없습니다.")
            else DeskCard{lines.forEach{l->DeskRow(l.name,"보이는 ARS 미리보기",{DeskBadge(icon=SsaiIcons.Phone)}){openChat(l.name+" 보이는 ARS")}}}
        }else{
            if(kind=="saved")store.state.pinned.orEmpty().forEach{id->
                SsaiDialogue.contacts(store.state).find{it.id==id}?.let{v->DeskCard{DeskRow(v.name,v.number,{DeskBadge(icon=SsaiIcons.Phone)}){openChat(v.name+"에 문의하고 싶어")}}}
                SsaiDialogue.advisors(store.state).find{it.first==id}?.second?.let{v->DeskCard{DeskRow(v.name,v.work,{DeskBadge(icon=SsaiIcons.Agent)}){openChat(v.name+"와 상담할래")}}}
                store.state.lines.find{it.id==id}?.let{l->DeskCard{DeskRow(l.name,"보이는 ARS",{DeskBadge(icon=SsaiIcons.Phone)}){openChat(l.name+" 보이는 ARS")}}}
            }
            val contacts=((if(kind=="saved")emptyList() else publicContacts)+store.state.contacts).filter{matches(it.name+it.number)}
            if(kind=="saved"&&contacts.isEmpty()&&store.state.pinned.orEmpty().isEmpty())DeskZero("연락처나 즐겨찾기를 추가해 보세요.")
            contacts.forEach{c->key(c.id){DeskCard{
                DeskRow(c.name,(if(c in store.state.contacts)"내 연락처 · " else "공식 안내 · ")+c.number,{DeskBadge(icon=SsaiIcons.Phone)}){openChat(c.name+"에 문의하고 싶어")}
                Row(horizontalArrangement=Arrangement.spacedBy(18.dp)){
                    DeskLink("전화 앱 열기"){start(Intent(Intent.ACTION_DIAL,Uri.parse("tel:${c.number}")))}
                    if(c.url.isNotBlank())DeskLink("공식 안내"){start(Intent(Intent.ACTION_VIEW,Uri.parse(c.url)))}
                    if(c in store.state.contacts)DeskLink("연락처 삭제"){store.update{it.copy(contacts=it.contacts.filterNot{x->x.id==c.id})}}
                }
            }}}
            Plain("연락처 추가"){adding=true}
        }
    }
    if(adding)Sheet("연락처 추가",{adding=false}){
        Column(Modifier.padding(top=8.dp),verticalArrangement=Arrangement.spacedBy(12.dp)){
            Input("이름",name,{name=it});Input("전화번호",num,{num=it})
            DeskButton("저장"){
                val n=Switchboard.number(num)
                if(n==null||name.isBlank())notify("이름과 번호를 확인해 주세요.")
                else{store.update{it.copy(contacts=it.contacts+Contact(name=name,number=n))};adding=false;name="";num=""}
            }
        }
    }
}

private val deviceApps=listOf(Triple("네이버 지도","기존 설치","맛집 위치 확인"),Triple("Gmail","기존 설치","면접 메일 작성"),
    Triple("구직 앱","AI 요청 후 설치","채용 공고 조회"),Triple("기차 예매 앱","설치 요청","부산행 열차 예매"),Triple("매장 재고 앱","관리 기기 설치","매장 재고 조회"))
private const val requestedApp=3

@Composable fun AppsScreen(store:SsaiStore,catalog:Catalog,nav:Navigation,openChat:(String)->Unit,notify:(String)->Unit){
    val role=store.state.role
    var filter by rememberSaveable{mutableStateOf("전체")}
    var picked by rememberSaveable{mutableStateOf(listOf<Int>())}
    var opened by rememberSaveable{mutableStateOf(-1)}
    var bulk by rememberSaveable{mutableStateOf("")}
    fun key(i:Int)=role+"-"+deviceApps[i].first
    fun permission(i:Int)=store.state.permissions[key(i)]?:"매번 확인"
    val declined=store.state.permissions["declined-request"]=="1"
    StudioPage("나의 앱",nav){
        DeskHeading("$role · 앱 관리")
        Scrolling(listOf("전체","기존 설치","AI 요청 후 설치","설치 요청","관리 기기 설치","차단"),filter){filter=it;picked=emptyList()}
        val shown=deviceApps.indices.filter{i->(filter=="전체"||filter==deviceApps[i].second||(filter=="차단"&&permission(i)=="차단"))&&!(i==requestedApp&&declined)}
        if(shown.isEmpty())DeskZero("해당하는 앱이 없습니다.")
        else DeskCard{shown.forEach{i->
            val (name,source,use)=deviceApps[i]
            Row(Modifier.fillMaxWidth().padding(vertical=10.dp),verticalAlignment=Alignment.CenterVertically,horizontalArrangement=Arrangement.spacedBy(8.dp)){
                if(i!=requestedApp)Checkbox(i in picked,{on->picked=if(on)picked+i else picked-i},Modifier.semantics{contentDescription="$name 선택"})
                else Spacer(Modifier.width(48.dp))
                Column(Modifier.weight(1f),verticalArrangement=Arrangement.spacedBy(4.dp)){
                    Label(name,15f,650);Label("$source · $use",13f,400,Muted)
                    if(i!=requestedApp)Chip(permission(i),if(permission(i)=="차단")Tone.ORANGE else Tone.GRAY)
                }
                DeskLink(if(i==requestedApp)"검토" else "열기"){opened=i}
            }
        }}
        DeskInfo("${picked.size}개 선택")
        Row(horizontalArrangement=Arrangement.spacedBy(8.dp)){
            DeskButton("AI 사용 차단",Modifier.weight(1f)){if(picked.isEmpty())notify("먼저 앱을 선택해 주세요.") else bulk="차단"}
            DeskButton("매번 확인",Modifier.weight(1f),background=Tone.GRAY.back,color=Ink){if(picked.isEmpty())notify("먼저 앱을 선택해 주세요.") else bulk="매번 확인"}
        }
        DeskInfo("가상 기기 목록입니다. 역할별 앱 권한을 바꿔도 별도 서버 계정은 유지됩니다.")
        DeskLink("설치 및 권한 항목 보기 ›"){nav.go("setting","0")}
    }
    if(opened>=0)Sheet(deviceApps[opened].first,{opened=-1}){
        Column(Modifier.padding(top=8.dp),verticalArrangement=Arrangement.spacedBy(12.dp)){
            DeskZero(deviceApps[opened].third)
            if(opened==requestedApp){
                Plain("요청 거절"){store.update{it.copy(permissions=it.permissions+("declined-request" to "1"))};opened=-1}
                DeskButton("기차 예매 요청 작성"){opened=-1;openChat(catalog.tasks.getOrNull(requestedApp)?.prompt?:deviceApps[requestedApp].third)}
            }else DeskInfo("직접 실행 미리보기 · AI 권한은 ${permission(opened)}입니다.")
        }
    }
    if(bulk.isNotEmpty())Sheet("$role · $bulk",{bulk=""}){
        Column(Modifier.padding(top=8.dp),verticalArrangement=Arrangement.spacedBy(12.dp)){
            picked.forEach{DeskInfo(deviceApps[it].first+" · "+deviceApps[it].third)}
            DeskButton("선택한 앱에 적용"){
                val value=bulk
                store.update{it.copy(permissions=it.permissions+picked.map{i->key(i) to value})}
                picked=emptyList();bulk=""
            }
        }
    }
}
