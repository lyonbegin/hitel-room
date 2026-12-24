package com.hitel.ssai

import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

/** The inner menu of the crew tab. */
internal fun crewTabs(nav:Navigation)=listOf<Pair<String,()->Unit>>("우리 팀" to {nav.tab("crews")},"채용" to {nav.tab("create")})

private fun templateProfile(t:CrewTemplate)=Academy.suggest(t.work).copy(name=t.name+" 크루",keywords=t.keywords,
    kind=when{"보험" in t.name->"보험";"은행" in t.name->"기타";else->t.kind})

/** "채용": describe the calls to hand over, or start from an example. */
@Composable fun CrewBuilderScreen(store:SsaiStore,catalog:Catalog,nav:Navigation,notify:(String)->Unit){
    var work by rememberSaveable{mutableStateOf("")}
    var sector by rememberSaveable{mutableIntStateOf(-1)}
    var choosing by remember{mutableStateOf(false)}
    var advanced by rememberSaveable{mutableStateOf(false)}
    val fromReceive=nav.stack.any{it.page in listOf("set","flow","keypad")}
    fun start(){openCrewChat(store,nav,Academy.suggest(work).copy(name="내 크루"))}
    DeskPage("AI 크루",nav,if(fromReceive)emptyList() else crewTabs(nav),1,back=fromReceive){
        Spacer(Modifier.height(20.dp))
        if(fromReceive)Row(Modifier.fillMaxWidth().padding(bottom=18.dp).background(Color(0xffeef3ff),RoundedCornerShape(14.dp)).padding(horizontal=13.dp,vertical=4.dp),
            verticalAlignment=Alignment.CenterVertically,horizontalArrangement=Arrangement.spacedBy(10.dp)){
            Icon(SsaiIcons.Receive,null,Modifier.size(20.dp),tint=Color(0xff274ddb))
            Label(store.state.line().name,14f,700,Color(0xff274ddb),Modifier.weight(1f))
        }
        Label("어떤 문의를 대신 받을까요?",22f,800,Color(0xff142138))
        Label("맡길 일을 말하면 그 일을 할 크루를 만듭니다.",14f,400,Color(0xff58677e),Modifier.padding(top=6.dp,bottom=15.dp))
        Row(Modifier.fillMaxWidth().heightIn(min=60.dp).border(1.dp,Color(0xffccd6e5),RoundedCornerShape(22.dp)).padding(start=14.dp,end=8.dp),
            verticalAlignment=Alignment.CenterVertically){
            BasicTextField(work,{work=it.take(300)},Modifier.weight(1f).padding(end=8.dp).testTag("crew-work"),
                textStyle=TextStyle(fontFamily=Pretendard,color=Ink,fontSize=16.sp),cursorBrush=SolidColor(Blue),maxLines=4,
                keyboardOptions=KeyboardOptions(imeAction=ImeAction.Done),keyboardActions=KeyboardActions(onDone={start()}),
                decorationBox={inner->Box{if(work.isEmpty())Label("예: 학부모에게 과외비와 시간 안내",15f,400,Color(0xff737f93));inner()}})
            Box(Modifier.size(38.dp).clip(CircleShape).background(Blue).clickable{start()},contentAlignment=Alignment.Center){
                Icon(SsaiIcons.Arrow,"액션에서 내 크루 만들기",Modifier.size(20.dp),tint=Color.White)
            }
        }
        val team=Packs.all.filter{it.sector==store.state.shop.sector}.ifEmpty{Packs.all}.flatMap{p->p.crews.map{p to it}}
        if(!fromReceive){
            DeskHeading("SSAI 추천 크루")
            DeskCard{team.forEach{(p,k)->
                val has=store.state.crews.any{it.shown.name==k.profile.name}
                DeskRow(k.profile.name,p.sector+" · "+k.profile.work,{DeskBadge(icon=SsaiIcons.Agent)},!has){
                    if(has)store.state.crews.first{it.shown.name==k.profile.name}.let{nav.go("crew",it.id)}
                    else{store.update{Packs.apply(it,p,set=false,favors=false)};store.state.crews.find{it.shown.name==k.profile.name}?.let{nav.go("crew",it.id)};notify("채용했습니다. 응대 세트의 용건 메뉴에 연결하면 전화를 받습니다.")}
                }
            }}
        }
        if(sector==-1){
            val width=LocalConfiguration.current.screenWidthDp.coerceAtMost(520)-36
            LazyRow(Modifier.padding(top=20.dp),horizontalArrangement=Arrangement.spacedBy(10.dp)){
                itemsIndexed(catalog.sectors.take(4)){i,s->
                    val t=s.templates.first()
                    Box(Modifier.width((width*.89f).dp).height((width*.89f/1.78f).coerceAtLeast(175f).dp).clip(RoundedCornerShape(22.dp)).background(Color(0xff283e66))
                        .testTag("crew-featured-$i").clickable{openCrewChat(store,nav,templateProfile(t))}){
                        Photo(t.photo,Modifier.matchParentSize())
                        Box(Modifier.matchParentSize().background(Brush.verticalGradient(.07f to Color.Transparent,1f to Color(0xde061125))))
                        Column(Modifier.align(Alignment.BottomStart).fillMaxWidth().padding(18.dp),verticalArrangement=Arrangement.spacedBy(5.dp)){
                            Row(verticalAlignment=Alignment.CenterVertically){
                                Label(t.name+" 크루 만들기",20f,700,Color.White,Modifier.weight(1f))
                                Icon(SsaiIcons.Arrow,null,Modifier.size(20.dp),tint=Color.White)
                            }
                            Label(t.work,14f,400,Color.White,line=1.45f)
                        }
                    }
                }
            }
        }
        Row(Modifier.fillMaxWidth().padding(top=20.dp,bottom=8.dp),verticalAlignment=Alignment.CenterVertically){
            Label("업종별 응대 예시",18f,750,modifier=Modifier.weight(1f))
            Row(Modifier.heightIn(min=38.dp).clip(RoundedCornerShape(8.dp)).clickable{choosing=true},verticalAlignment=Alignment.CenterVertically){
                Label("전체 업종",13f,600,Blue);Spacer(Modifier.width(5.dp));Icon(SsaiIcons.Grid,null,Modifier.size(17.dp),tint=Blue)
            }
        }
        Row(Modifier.horizontalScroll(rememberScrollState()),horizontalArrangement=Arrangement.spacedBy(10.dp)){
            Pill("전체",sector==-1,Blue){sector=-1}
            catalog.sectors.forEachIndexed{i,s->Pill(s.name,sector==i,Blue){sector=i}}
        }
        catalog.sectors.forEachIndexed{i,s->
            if(sector==-1||sector==i){
                Label(s.name,14f,750,Blue,Modifier.padding(top=26.dp))
                s.templates.forEachIndexed{j,t->
                    Row(Modifier.fillMaxWidth().heightIn(min=70.dp).testTag("crew-template-$i-$j").clickable{openCrewChat(store,nav,templateProfile(t))}.padding(vertical=13.dp),
                        verticalAlignment=Alignment.CenterVertically,horizontalArrangement=Arrangement.spacedBy(10.dp)){
                        if(j==0)Box(Modifier.size(68.dp,72.dp).clip(RoundedCornerShape(14.dp))){Photo(t.photo,Modifier.matchParentSize())}
                        Column(Modifier.weight(1f),verticalArrangement=Arrangement.spacedBy(4.dp)){
                            Label(t.name+" 크루 만들기",16f,700)
                            Label(t.work,13f,400,Color(0xff5a6981),line=1.45f)
                        }
                        Icon(SsaiIcons.Next,null,Modifier.size(20.dp),tint=Color(0xff8390a6))
                    }
                    HorizontalDivider(color=Color(0xffebeff6))
                }
            }
        }
        if(!fromReceive){
            Column(Modifier.fillMaxWidth().padding(top=24.dp).border(1.dp,LineColor,RoundedCornerShape(14.dp)).padding(horizontal=12.dp)){
                Row(Modifier.fillMaxWidth().heightIn(min=48.dp).clickable{advanced=!advanced},verticalAlignment=Alignment.CenterVertically){
                    Label("고급 설정",14f,650,modifier=Modifier.weight(1f))
                    Icon(SsaiIcons.Down,if(advanced)"접기" else "펼치기",Modifier.size(17.dp),tint=Muted)
                }
                if(advanced)DeskRow("직접 적어서 만들기","이름, 할 일, 첫인사를 직접 적습니다.",{DeskBadge(icon=SsaiIcons.Edit)}){nav.go("createForm")}
            }
        }
    }
    if(choosing)Sheet("업종별 크루",{choosing=false}){
        catalog.sectors.forEachIndexed{i,s->ChoiceRow(s.name,SsaiIcons.Next,sector==i){sector=i;choosing=false}}
    }
}

/** Whether a crew is at work, and what keeps it from working. */
internal fun state(s:AppState,c:Crew,live:Boolean)=when{
    c.shown.name.isBlank()||c.shown.work.isBlank()->ItemState.DRAFT
    c.live==null->ItemState.TRY
    !c.active->ItemState.OFF
    c.draft!=null||s.cards.any{it.crew==c.id&&it.questions.isNotEmpty()}->ItemState.CHECK
    s.lines.none{l->l.partner==c.id||l.assignments.any{it.crewId==c.id}||l.exceptions.any{it.crewId==c.id}}||!live->ItemState.OFF
    else->ItemState.ON
}
/** "우리 팀" */
@Composable fun CrewsScreen(store:SsaiStore,nav:Navigation){
    val state=store.state;val on=CallPrefs.live(androidx.compose.ui.platform.LocalContext.current)
    DeskPage("AI 크루",nav,crewTabs(nav),0){
        if(state.crews.isEmpty())Column(Modifier.fillMaxWidth().padding(top=70.dp),horizontalAlignment=Alignment.CenterHorizontally){
            Box(Modifier.size(84.dp).background(Color(0xffedf3ff),RoundedCornerShape(22.dp)),contentAlignment=Alignment.Center){Icon(SsaiIcons.Agent,null,Modifier.size(43.dp),tint=Blue)}
            Label("아직 채용한 크루가 없어요",21f,750,modifier=Modifier.padding(top=22.dp),align=TextAlign.Center)
            Label("손님 전화를 받아 줄\n첫 크루를 채용해 보세요.",15f,400,Muted,Modifier.padding(top=9.dp,bottom=22.dp),line=1.6f,align=TextAlign.Center)
            DeskButton("크루 채용하기",Modifier.width(240.dp),SsaiIcons.Add){nav.tab("create")}
        }else{
            Spacer(Modifier.height(14.dp))
            DeskCard{state.crews.forEach{c->key(c.id){
                val calls=state.records.count{it.crewId==c.id&&it.channel==Record.INCOMING}
                DeskRow(c.shown.name.ifBlank{"새 크루"},c.shown.work+"\n받은 전화 ${calls}통 · 확인할 일 ${state.cards.count{it.crew==c.id&&it.open}}건",{DeskBadge(icon=SsaiIcons.Agent,size=48.dp)}){nav.go("crew",c.id)}
                Chips{StateChip(state(state,c,on));Chip("수습 · 접수만",Tone.GRAY)};Spacer(Modifier.height(12.dp))
            }}}
            Spacer(Modifier.height(12.dp));DeskButton("크루 채용하기",icon=SsaiIcons.Add){nav.tab("create")}
        }
    }
}
