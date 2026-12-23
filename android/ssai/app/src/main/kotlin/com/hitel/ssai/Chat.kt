package com.hitel.ssai

import androidx.compose.foundation.clickable
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.util.Base64
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.openui.compose.OpenUIActionEvent
import com.openui.compose.OpenUILibrary
import com.openui.compose.OpenUIView
import com.openui.compose.rememberOpenUIState
import com.openui.intelligentui.IntelligentUI
import com.openui.intelligentui.IntelligentUITheme
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.ByteArrayOutputStream

@Composable fun Bubble(turn:Turn){
    Box(Modifier.fillMaxWidth(),contentAlignment=if(turn.role=="user")Alignment.CenterEnd else Alignment.CenterStart){
        Surface(shape=RoundedCornerShape(18.dp),color=if(turn.role=="user")MaterialTheme.colorScheme.primaryContainer else Pale,modifier=Modifier.widthIn(max=340.dp)){
            Text(turn.label?:turn.text,Modifier.padding(14.dp))
        }
    }
}
private val settingsIcons=listOf("grid","home","phone","phone","chat","book","chat","book","star","mic","bell","bag","time")
@Composable fun SettingsScreen(store:SsaiStore,catalog:Catalog,nav:Navigation,notify:(String)->Unit){
    var reset by remember{mutableStateOf(false)}
    var testUi by remember{mutableStateOf(false)}
    val context=LocalContext.current
    Page("설정",nav){
        Select("현재 역할",listOf("개인","구직","GRB 연구소"),store.state.role,{it}){v->store.update{it.copy(role=v)}}
        Column{
            RowItem("AI 모델","전화 "+Ai.name(context,AiUse.CALL)+" · 채팅 "+Ai.name(context,AiUse.CHAT)+" · 앱 "+Ai.name(context,AiUse.APPS),SsaiIcons.Chat){nav.go("models")}
            RowItem("학습시키기","앱을 고르면 Gemma가 살펴보고 스킬을 만듭니다.",SsaiIcons.named("star")){nav.go("learn")}
            RowItem("스킬",if(AppCenter.ready(context))"배운 스킬 "+SkillBook.skills.size+"개 · 채팅으로 시키면 바로 합니다." else "채팅으로 시킨 일을 다른 앱에서 대신 합니다.",SsaiIcons.named("grid")){nav.go("appControl")}
            RowItem("음성","STT "+VoicePrefs.stt(context).title+" · TTS "+VoicePrefs.tts(context).title,SsaiIcons.Voice){nav.go("voice")}
            RowItem("전화 연결",if(CallCenter.ready(context))"준비되었습니다." else "전화 권한과 접근성을 확인해 주세요.",SsaiIcons.Phone){nav.go("phoneSetup")}
            RowItem("내 통화 글로 남기기",if(OwnCalls.enabled(context))"켜짐 · 녹음 버튼을 자동으로 누르고 글로 저장합니다." else "녹음 자동 시작과 녹음 파일 STT",SsaiIcons.Voice){nav.go("recording")}
            catalog.settings.forEachIndexed{i,t->RowItem(t.name,t.description,SsaiIcons.named(settingsIcons.getOrElse(i){"grid"})){if(i==0)nav.go("apps") else nav.go("setting",i.toString())}}
        }
        Secondary("OpenUI 화면 시험"){testUi=!testUi}
        if(testUi)IntelligentUITheme {
            OpenUIView(source="root = Col([Text(\"SSAI OpenUI 네이티브 렌더러\"), Text(\"Kotlin · Jetpack Compose\")])",isStreaming=false,library=OpenUILibrary.IntelligentUI)
        }
        Secondary("체험 데이터 초기화"){reset=true}
    }
    if(reset)Confirm("체험 데이터 초기화","이 기기의 크루, 전화 설정, 상담·대화 기록을 삭제하고 실제 전화 응대를 끕니다.",{reset=false}){store.reset();notify("초기화했습니다.")}
}
@Composable fun SettingScreen(store:SsaiStore,catalog:Catalog,nav:Navigation,id:String,notify:(String)->Unit){
    val index=id.toIntOrNull()?:-1
    val section=catalog.settings.getOrNull(index)
    if(section==null){Missing(nav);return}
    Page(section.name,nav){
        DeskZero(section.description)
        if(index==6){Primary("받기"){nav.tab("receive")};Secondary("크루 관리"){nav.tab("crews")}}
        Hint("세부 설정 항목 미리보기")
        Column{
            section.details.forEach{d->
                var expanded by rememberSaveable(d.name){mutableStateOf(false)}
                Column(Modifier.fillMaxWidth().clickable{expanded=!expanded}.padding(vertical=14.dp),verticalArrangement=Arrangement.spacedBy(8.dp)){
                    Label((if(expanded)"▾  " else "▸  ")+d.name,15f,700)
                    if(expanded){Label(d.items.joinToString(" · "),14f,400,line=1.6f);Hint(d.description)}
                }
                HorizontalDivider(color=LineColor)
            }
        }
    }
}
