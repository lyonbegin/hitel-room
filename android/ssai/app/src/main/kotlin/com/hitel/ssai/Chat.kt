package com.hitel.ssai

import androidx.compose.foundation.clickable
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.speech.RecognizerIntent
import android.speech.tts.TextToSpeech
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
            RowItem("AI 연결 키",if(DeviceKey.load(context).isEmpty())"내 OpenAI 키를 입력하면 액션이 답합니다." else "이 휴대폰에 저장되어 있습니다.",SsaiIcons.Chat){nav.go("key")}
            catalog.settings.forEachIndexed{i,t->RowItem(t.name,t.description,SsaiIcons.named(settingsIcons.getOrElse(i){"grid"})){nav.go("setting",i.toString())}}
        }
        Secondary("OpenUI 화면 시험"){testUi=!testUi}
        if(testUi)IntelligentUITheme {
            OpenUIView(source="root = Col([Text(\"SSAI OpenUI 네이티브 렌더러\"), Text(\"Kotlin · Jetpack Compose\")])",isStreaming=false,library=OpenUILibrary.IntelligentUI)
        }
        Secondary("체험 데이터 초기화"){reset=true}
    }
    if(reset)Confirm("체험 데이터 초기화","이 기기의 크루, 전화 설정, 상담·대화 기록을 삭제합니다.",{reset=false}){store.reset();notify("초기화했습니다.")}
}
@Composable fun SettingScreen(store:SsaiStore,catalog:Catalog,nav:Navigation,id:String,notify:(String)->Unit){
    val index=id.toIntOrNull()?:-1
    val section=catalog.settings.getOrNull(index)
    if(section==null){Missing(nav);return}
    Page(section.name,nav){
        DeskZero(section.description)
        if(index==0){
            val apps=listOf("네이버 지도","Gmail","구직 앱","기차 예매 앱","매장 재고 앱")
            Hint("가상 기기 목록입니다. 실제 설치·권한 상태를 변경하지 않습니다.")
            apps.forEach{app->val key=store.state.role+"-"+app;Select(app,listOf("매번 확인","차단","허용"),store.state.permissions[key]?:"매번 확인",{it}){v->store.update{it.copy(permissions=it.permissions+(key to v))}}}
        }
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
