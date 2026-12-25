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

// 전체 업무, 맡긴 일과 대화, 연락처: the web app's list pages (app.js, home.js).

@Composable private fun Scrolling(options:List<String>,current:String,choose:(String)->Unit){
    Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),horizontalArrangement=Arrangement.spacedBy(6.dp)){
        options.forEach{o->Pill(o,current==o,Blue){choose(o)}}
    }
}

@Composable fun AllTopics(nav:Navigation,openChat:(String)->Unit){
    val topics=HomeFeed.doc.topics;val categories=topics.map{it.name}
    var chosen by rememberSaveable{mutableStateOf(nav.current.id.takeIf{it in categories}?:"전체")}
    val rows=topics.filter{chosen=="전체"||it.name==chosen}.flatMap{t->t.items.map{t.name to it}}
    StudioPage("전체 업무",nav){
        Scrolling(listOf("전체")+categories,chosen){chosen=it}
        DeskHeading(if(chosen=="전체")"모든 분야" else chosen,"${rows.size}개")
        DeskCard{rows.forEach{(t,d)->DeskRow(d.say[0],listOf(t,HomeFeed.doc.uses(d).joinToString(", "){it.first.app}).filter{it.isNotEmpty()}.joinToString(" · ")){openChat(d.say[0])}}}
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
