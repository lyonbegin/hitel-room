package com.hitel.ssai

import androidx.compose.foundation.layout.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp

/** Settings › what is filled in when signing up. [chatId] is the conversation it was opened from. */
@Composable internal fun MyInfoScreen(store:SsaiStore,nav:Navigation,chatId:String,notify:(String)->Unit){
    val c=LocalContext.current
    val me=MyInfoBox.now(c).let{MyInfoBox.value}
    var open by remember{mutableStateOf<MyInfo.Item?>(null)}
    var text by remember{mutableStateOf("")};var fault by remember{mutableStateOf("")}
    fun put(v:MyInfo){if(!MyInfoBox.save(c,v))notify("저장하지 못했습니다.")}
    fun confirm(){
        val v=me.copy(confirmed=true,asked=true)
        if(!MyInfoBox.save(c,v)){notify("저장하지 못했습니다.");return}
        val chat=store.state.chats.find{it.id==chatId}
        val app=chat?.info?.let(MyInfoTalk::app).orEmpty()
        if(chat!=null&&app.isNotEmpty())store.update{it.putChat(chat.copy(info=null,turns=chat.turns+Turn("user","내 정보를 확인했어요. $app 가입을 이어서 도와줘."),awaitingReply=true,queued=true,updated=System.currentTimeMillis()))}
        else if(chat!=null)store.update{it.putChat(chat.copy(info=null,turns=chat.turns+Turn("assistant","확인했어요. 이제 앱에 가입할 때 제가 채워 넣을게요.")))}
        notify("확인했습니다. 다시 묻지 않을게요.")
        if(chat!=null)nav.back()
    }
    Page("개인 인증 정보",nav){
        val first=!me.confirmed&&!me.empty
        if(first)DeskHeading("이대로 맞나요?")
        DeskInfo(if(first)"처음 한 번만 확인하면 됩니다. 틀린 것은 눌러서 고치세요." else "앱에 가입하거나 본인인증을 할 때 SSAI가 대신 채워 넣습니다. 눌러서 고칠 수 있습니다.")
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
        Spacer(Modifier.height(14.dp))
        if(first)Primary("맞아요, 이대로 쓸게요"){confirm()}
        if(chatId.isEmpty()&&me.missing.isNotEmpty())Plain(if(me.empty)"대화로 채우기" else "빈 것만 대화로 채우기"){
            val items=me.missing
            val chat=Chat(title="개인 인증 정보",info=MyInfoTalk.begin(items),turns=listOf(Turn("assistant",MyInfoTalk.question(items.first(),true,MyInfoBox.guess(c,items.first())))))
            store.update{it.putChat(chat)};nav.go("chat",chat.id)
        }
        DeskInfo("이 휴대폰 안에만 저장합니다. 비밀번호와 주민등록번호 뒤의 나머지 숫자는 저장하지 않습니다.")
        if(!me.empty)Danger("모두 지우기"){MyInfoBox.clear(c);open=null;notify("지웠습니다.")}
    }
}
