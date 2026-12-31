package com.hitel.ssai

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp

/** Settings › what is filled in when signing up, to look at and to change by hand. */
@Composable internal fun MyInfoScreen(nav:Navigation,notify:(String)->Unit){
    val c=LocalContext.current
    val me=MyInfoBox.now(c).let{MyInfoBox.value}
    var open by remember{mutableStateOf<MyInfo.Item?>(null)}
    var text by remember{mutableStateOf("")};var fault by remember{mutableStateOf("")}
    // Typed in here by the owner, who sees it: nothing has to be confirmed again.
    fun put(v:MyInfo){if(!MyInfoBox.save(c,v.copy(confirmed=v.confirmed||v.missing.all{it==MyInfo.Item.EMAIL},asked=true)))notify("저장하지 못했습니다.")}
    Page("개인 인증 정보",nav){
        DeskInfo("앱에 가입하거나 본인인증을 할 때 SSAI가 대신 채워 넣습니다. 눌러서 고칠 수 있습니다.")
        Spacer(Modifier.height(10.dp))
        DeskCard{MyInfo.Item.entries.forEach{i->
            DeskRow(i.ko,me.shown(i).ifEmpty{"아직 없음"},{DeskBadge(if(me.of(i).isEmpty())"!" else "✓")}){open=if(open==i)null else i;fault="";text=when(i){MyInfo.Item.PHONE->me.shown(i);else->me.of(i)}}
            if(open==i)Column(Modifier.padding(horizontal=16.dp).padding(bottom=16.dp),verticalArrangement=Arrangement.spacedBy(10.dp)){
                fun save(raw:String){
                    val v=if(raw.isBlank())"" else MyInfo.read(i,raw)
                    if(v==null)fault=if(i==MyInfo.Item.BIRTH)"900101-1처럼 적어 주세요." else "다시 확인해 주세요." else{put(me.with(i,v));open=null}
                }
                if(i==MyInfo.Item.CARRIER)Select("통신사",MyInfo.carriers,me.carrier.ifEmpty{null},{it}){save(it)}
                else{
                    Input(if(i==MyInfo.Item.BIRTH)"생년월일 6자리-뒤 첫 숫자" else i.ko,text,{text=it.take(80)},placeholder=when(i){MyInfo.Item.BIRTH->"900101-1";MyInfo.Item.PHONE->"010-0000-0000";MyInfo.Item.EMAIL->"name@example.com";else->"신분증에 있는 이름"})
                    if(fault.isNotEmpty())DeskInfo(fault)
                    Primary("저장"){save(text)}
                }
            }
        }}
        SignIdCards(notify)
        Spacer(Modifier.height(14.dp))
        DeskInfo("이 휴대폰 안에만 암호로 잠가 저장합니다. 결제 비밀번호와 주민등록번호 뒤의 나머지 숫자는 저장하지 않습니다.")
        if(!me.empty)Danger("모두 지우기"){MyInfoBox.clear(c);open=null;notify("지웠습니다.")}
    }
}

/** The accounts by app. A password is shown only after the phone's own lock, and then the screen cannot be captured. */
@Composable private fun SignIdCards(notify:(String)->Unit){
    val c=LocalContext.current;val ids=SignIds.now(c).let{SignIds.all}
    if(ids.isEmpty())return
    var open by remember{mutableStateOf("")};var free by remember{mutableStateOf(false)};var edit by remember{mutableStateOf(false)};var id by remember{mutableStateOf("")};var pass by remember{mutableStateOf("")}
    val asked=androidx.activity.compose.rememberLauncherForActivityResult(androidx.activity.result.contract.ActivityResultContracts.StartActivityForResult()){if(it.resultCode==android.app.Activity.RESULT_OK)free=true}
    val window=(c as? android.app.Activity)?.window
    DisposableEffect(open){
        if(open.isNotEmpty())window?.addFlags(android.view.WindowManager.LayoutParams.FLAG_SECURE)
        onDispose{window?.clearFlags(android.view.WindowManager.LayoutParams.FLAG_SECURE)}
    }
    // Left alone, or when another app comes up, it is closed again.
    androidx.lifecycle.compose.LifecycleEventEffect(androidx.lifecycle.Lifecycle.Event.ON_STOP){free=false;edit=false;pass=""}
    Spacer(Modifier.height(14.dp))
    DeskInfo("앱마다 가입할 때 쓴 아이디와 비밀번호입니다.")
    Spacer(Modifier.height(10.dp))
    DeskCard{ids.entries.sortedBy{it.value.app}.forEach{(pkg,v)->
        DeskRow(v.app,v.id.ifEmpty{"아이디 없음"}+(if(v.done)"" else " · 가입 확인 전"),{DeskBadge(if(v.done)"✓" else "!")}){open=if(open==pkg)"" else pkg;edit=false;pass="";id=v.id}
        if(open==pkg)Column(Modifier.padding(horizontal=16.dp).padding(bottom=16.dp),verticalArrangement=Arrangement.spacedBy(10.dp)){
            if(!free)Secondary("비밀번호 보기"){
                @Suppress("DEPRECATION") val i=c.getSystemService(android.app.KeyguardManager::class.java).createConfirmDeviceCredentialIntent("SSAI",v.app+" 비밀번호를 보려면 잠금을 풀어 주세요.")
                if(i==null)free=true else asked.launch(i)
            } else if(!edit){
                Label("비밀번호",14f,650);Label(v.pass.ifEmpty{"저장된 것이 없어요. 직접 정하셨으면 ‘고치기’에서 적어 둘 수 있어요."},if(v.pass.isEmpty())14f else 20f,600)
                if(v.next.isNotEmpty()){Label("바꾸는 중이던 비밀번호: "+v.next,15f,600);DeskInfo("앱이 바뀌었다고 말하지 않았어요. 둘 중 하나로 로그인돼요.");Secondary("새 비밀번호가 맞아요"){SignIds.pass(c,pkg,v.app,v.id,v.next);SignIds.done(c,pkg)};Secondary("예전 비밀번호가 맞아요"){SignIds.put(c,pkg,v.copy(next=""))}}
                if(v.past.orEmpty().isNotEmpty())DeskInfo("예전 것: "+v.past!!.joinToString("  "))
                Secondary("고치기"){edit=true;pass=v.pass}
                Danger("이 앱 지우기"){SignIds.drop(c,pkg);open="";notify("여기 적힌 것만 지웠어요. 앱의 계정은 그대로예요.")}
            } else {
                Input("아이디",id,{id=it.take(80)})
                Input("비밀번호",pass,{pass=it.take(64)})
                Secondary("새 비밀번호 만들기"){pass=PassMaker.make()}
                if(StartTables.all.firstOrNull{it.pkg==pkg}?.change.orEmpty().isNotEmpty())Primary("앱에서도 바꾸기",pass.length>=8&&pass!=v.pass){
                    edit=false;AppCenter.changePass(pkg,pass){notify(it.text)}
                } else DeskInfo("이 앱은 비밀번호를 바꾸는 길을 아직 몰라요. 앱에서 직접 바꾼 뒤 여기에 적어 주세요.")
                Secondary("여기 적힌 것만 고치기"){if(SignIds.pass(c,pkg,v.app,id.trim(),pass)){if(v.done)SignIds.done(c,pkg);edit=false;notify("고쳤어요.")} else notify("저장하지 못했습니다.")}
            }
        }
    }}
}

/** The same details as a card in the conversation. It fills up while the owner answers, and is confirmed there. */
@Composable internal fun MyInfoCard(info:String,busy:Boolean,pick:(MyInfo.Item)->Unit,confirm:()->Unit){
    val c=LocalContext.current;val me=MyInfoBox.now(c).let{MyInfoBox.value}
    val full=MyInfoTalk.full(info);val asked=MyInfoTalk.items(info).firstOrNull()
    val ko=java.util.Locale.getDefault().language=="ko"
    Column(Modifier.fillMaxWidth().testTag("my-info-card").border(1.dp,Color(0xffc9d6f5),RoundedCornerShape(20.dp)).padding(14.dp)){
        Label(if(ko)"개인 인증 정보" else "Your details",16f,750)
        Spacer(Modifier.height(6.dp))
        MyInfo.Item.entries.forEach{i->
            val now=i==asked;val hint=if(now)remember(i){MyInfoBox.guess(c,i)} else ""
            // What the phone found out by itself is shown here only, not written into the conversation.
            val v=me.shown(i).ifEmpty{if(hint.isEmpty())"" else "$hint ?"}
            Row(Modifier.fillMaxWidth().heightIn(min=38.dp).background(if(now)Color(0xffeef2ff) else Color.Transparent,RoundedCornerShape(10.dp)).clickable(enabled=!busy){pick(i)}.padding(horizontal=8.dp,vertical=6.dp),
                verticalAlignment=Alignment.CenterVertically,horizontalArrangement=Arrangement.spacedBy(8.dp)){
                Label(if(ko)(if(i==MyInfo.Item.BIRTH)"생년월일·성별" else i.ko) else i.en,13f,600,Color(0xff586477),Modifier.width(92.dp))
                Label(v.ifEmpty{if(now)(if(ko)"말씀해 주세요" else "Tell me") else if(full)(if(ko)"없음" else "None") else "—"},15f,if(v.isEmpty())400 else 650,if(v.isEmpty())(if(now)Blue else Color(0xff586477)) else Ink,Modifier.weight(1f))
            }
        }
        Spacer(Modifier.height(8.dp))
        if(full)Primary(if(ko)"확인" else "Confirm",!busy,confirm) else DeskInfo(if(ko)"다 채우면 여기에 확인 단추가 나와요. 휴대폰 안에만 저장해요." else "A Confirm button appears here when it is full. Kept on this phone only.")
    }
}
