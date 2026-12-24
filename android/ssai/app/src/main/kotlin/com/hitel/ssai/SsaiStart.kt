package com.hitel.ssai

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.delay

// 처음 시작: one trade is chosen and everything it needs is prepared, one step at a time.

internal object Start{const val DONE=9;val names=listOf("업종","우리 가게","맡길 일","권한","시험 전화","켜기")}

@Composable internal fun StartScreen(store:SsaiStore,nav:Navigation,notify:(String)->Unit){
    val c=LocalContext.current;val s=store.state;val step=s.start.coerceIn(0,5)
    val pack=Packs.of(s.startSector)
    fun to(n:Int)=store.update{it.copy(start=n)}
    DeskPage(Start.names[step],nav,emptyList(),0,back=true){Column(Modifier.padding(top=16.dp),verticalArrangement=Arrangement.spacedBy(12.dp)){
        Row(horizontalArrangement=Arrangement.spacedBy(5.dp)){Start.names.indices.forEach{Box(Modifier.weight(1f).height(4.dp).background(if(it<=step)Blue else LineColor,RoundedCornerShape(3.dp)))}}
        when(if(pack==null)0 else step){
            0->{
                Label("어떤 일을 하시나요?",22f,780)
                DeskInfo("고르면 크루와 전화 응대, 자주 쓰는 부탁을 한 벌로 준비합니다. 나중에 모두 바꿀 수 있습니다.")
                Packs.all.forEach{p->Row(Modifier.fillMaxWidth().clip(RoundedCornerShape(22.dp)).background(Color(0xfff1f4fa)).clickable{store.update{it.copy(start=1,startSector=p.sector,shop=it.shop.copy(sector=if(p.personal)"" else p.sector,personal=p.personal))}}.padding(12.dp),
                    verticalAlignment=Alignment.CenterVertically,horizontalArrangement=Arrangement.spacedBy(12.dp)){
                    Box(Modifier.size(62.dp).clip(RoundedCornerShape(14.dp))){Photo(p.photo,Modifier.matchParentSize())}
                    Column(Modifier.weight(1f),verticalArrangement=Arrangement.spacedBy(3.dp)){Label(p.sector,16f,700);DeskInfo(p.detail)}
                }}
            }
            1->{
                var p by remember{mutableStateOf(s.shop)}
                Label(if(pack!!.personal)"전화를 받을 수 있는 시간을 알려 주세요" else "가게를 알려 주세요",22f,780)
                Input(if(pack.personal)"이름 (선택)" else "가게 이름",p.name,{p=p.copy(name=it.take(40))},placeholder=if(pack.personal)"" else "예) 하늘미용실")
                DayPicker(p.days){p=p.copy(days=it)}
                TimeRow(p.open,p.close,"시작","끝"){a,b->p=p.copy(open=a,close=b)}
                DeskInfo("주소, 주차, 가격은 메뉴 › 우리 가게에서 더 적을 수 있습니다. 적은 만큼 크루가 직접 답합니다.")
                Primary("다음"){
                    val ok=p.checked()
                    if(!pack.personal&&p.name.isBlank())notify("가게 이름을 적어 주세요.") else if(ok==null)notify("시간을 09:00처럼 적어 주세요.") else if(ok.days.isEmpty())notify("요일을 하나 이상 골라 주세요.")
                    else store.update{it.copy(shop=ok,start=2)}
                }
                DeskLink("업종 다시 고르기"){to(0)}
            }
            2->{
                var set by rememberSaveable{mutableStateOf(true)};var crews by rememberSaveable{mutableStateOf(true)};var favors by rememberSaveable{mutableStateOf(true)}
                Label("무엇을 맡길까요?",22f,780)
                DeskCard{
                    Check("전화 응대 · "+pack!!.set.name,set){set=it};DeskInfo(Situation.entries.filter{it!=Situation.HOLD}.joinToString("\n"){it.label+" · "+pack.set.rule(it).by.label},Modifier.padding(bottom=10.dp))
                    pack.crews.forEach{k->Check("크루 · "+k.profile.name,crews){crews=it};DeskInfo(k.profile.work+"\n수습으로 시작합니다. 확정하지 않고 접수만 합니다.",Modifier.padding(bottom=10.dp))}
                    Check("부탁 · "+pack.favors.joinToString(", "){it.name},favors){favors=it}
                }
                Primary("이대로 준비하기",set||crews||favors){store.update{Packs.apply(it,pack!!,set,crews,favors).copy(start=3)}}
            }
            3->{
                var needs by remember{mutableStateOf(Needs.all(c))}
                LaunchedEffect(Unit){while(true){needs=Needs.all(c);delay(1000)}}
                val ask=rememberLauncherForActivityResult(ActivityResultContracts.RequestMultiplePermissions()){needs=Needs.all(c)}
                val wanted=needs.filter{it.must||it.key=="number"||it.key=="notice"}
                Label("필요한 권한만 받을게요",22f,780)
                DeskCard{wanted.forEach{n->DeskRow(n.title,n.why,{DeskBadge(if(n.ok)"✓" else "!")}){openNeed(c,n.key){ask.launch(it)}}}}
                if(wanted.any{it.key=="access"&&!it.ok})DeskInfo("접근성에서 SSAI가 눌리지 않으면 한 번 누른 뒤, 휴대폰의 SSAI 앱 정보 오른쪽 위 점 세 개에서 ‘제한된 설정 허용’을 선택하고 다시 켜 주세요.")
                if(wanted.none{it.must&&!it.ok})Primary("다음"){to(4)} else Secondary("나중에 할게요, 먼저 시험해 보기"){to(4)}
            }
            4->{
                Label("손님처럼 말해 보세요",22f,780)
                DeskInfo("실제 전화는 걸지 않습니다. 크루가 어떻게 답하고 어떤 업무 카드가 생기는지 볼 수 있습니다.")
                val tested=s.line().tested
                if(tested){NoteBox("시험을 마쳤습니다.");Primary("다음"){to(5)};Secondary("한 번 더 하기"){nav.go("trial",s.line().id)}}
                else{Primary("시험 전화 하기"){nav.go("trial",s.line().id)};Secondary("건너뛰기"){to(5)}}
            }
            else->{
                val ready=CallCenter.ready(c)
                Label("이제 켤까요?",22f,780)
                NoteBox(Situation.entries.filter{it!=Situation.HOLD}.joinToString("\n"){it.label+" · "+s.line().rule(it).by.label})
                if(ready)Primary("전화 응대 켜기"){CallCenter.setLive(c,true);to(Start.DONE);nav.tab("receive");notify("이제 크루가 전화를 받습니다.")}
                else{DeskInfo("권한이 남아 있어 아직 켤 수 없습니다.");Primary("권한 확인하기"){to(3)}}
                Secondary("나중에 켤게요"){to(Start.DONE);nav.tab("home")}
            }
        }
    }}
}
