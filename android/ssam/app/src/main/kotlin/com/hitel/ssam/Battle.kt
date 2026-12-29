package com.hitel.ssam

// 맞힌 문제에서 기다리는 몬 고르기. 수업에서 고르지 않고 나갔을 때 내 몬에서 연다
import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.*
import androidx.compose.foundation.shape.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.*
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.*
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.*

/** 맞힌 문제의 몬 고르기. 닫아도 사라지지 않고 마을에서 다시 고를 수 있다 */
@Composable internal fun PickSheet(vm:TutorModel){
    val town=Town.book;val o=town.offers.lastOrNull()?:return
    val homes=town.villages.filter{v->v.id==o.village||vm.book.classes.any{it.course.id==v.id}}
    var to by remember(o.key){mutableStateOf(o.village)}
    var on by remember(o.key){mutableIntStateOf(-1)}
    val need=town.need(to)
    Sheet("맞았어요! 누구를 데려갈까요?",{vm.pickOpen=false}){
        Row(Modifier.fillMaxWidth().testTag("pick-row"),horizontalArrangement=Arrangement.spacedBy(8.dp)){o.picks.forEachIndexed{i,p->
            Column(Modifier.weight(1f).clip(RoundedCornerShape(18.dp)).background(if(on==i)Color(0xFFEAF4F0) else Color(0xFFF7F7F9)).border(if(on==i)2.dp else 1.dp,if(on==i)green else webRule,RoundedCornerShape(18.dp)).clickable{on=i}.testTag("mon-pick$i").padding(horizontal=6.dp,vertical=14.dp),horizontalAlignment=Alignment.CenterHorizontally){
                MonPic(p.kind,Modifier.size(88.dp));Para(monName(p.kind),15,21,600,align=TextAlign.Center)
                Para(traits[p.trait],19,27,700,green,align=TextAlign.Center);Para(traitSay[p.trait],13,18,400,webMuted,align=TextAlign.Center)
            }}}
        Para("이 마을에 필요한 일: ${traits[need]}",15,22,600,modifier=Modifier.padding(top=14.dp))
        if(homes.size>1){
            Muted13("보낼 마을",Modifier.padding(top=12.dp,bottom=6.dp))
            Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),horizontalArrangement=Arrangement.spacedBy(8.dp)){homes.forEach{v->Chip(v.name,v.id==to){to=v.id}}}
        }
        Spacer(Modifier.height(16.dp))
        Btn(if(on<0)"한 마리를 골라 주세요" else "${monName(o.picks[on].kind)} 데려가기",Modifier.testTag("mon-take"),enabled=on>=0){vm.takeMon(o.key,on,to)}
    }
}
