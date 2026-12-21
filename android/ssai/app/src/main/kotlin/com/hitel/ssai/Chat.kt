package com.hitel.ssai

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
            Text(turn.text,Modifier.padding(14.dp))
        }
    }
}
@Composable fun ChatScreen(store:SsaiStore,chat:Chat,nav:Navigation,notify:(String)->Unit){
    val ctx=LocalContext.current;val coroutine=rememberCoroutineScope();val uriHandler=LocalUriHandler.current
    var input by rememberSaveable(chat.id){mutableStateOf("")}
    var busy by remember{mutableStateOf(false)};var responseError by remember{mutableStateOf("")}
    var job by remember{mutableStateOf<Job?>(null)}
    var photo by remember{mutableStateOf<Bitmap?>(null)}
    var sorter by rememberSaveable{mutableStateOf(false)}
    var effort by rememberSaveable{mutableStateOf("기본")}
    var tts by remember{mutableStateOf<TextToSpeech?>(null)}
    DisposableEffect(ctx){val engine=TextToSpeech(ctx){};tts=engine;onDispose{engine.stop();engine.shutdown()}}
    val pick=rememberLauncherForActivityResult(ActivityResultContracts.GetContent()){uri->
        if(uri!=null)coroutine.launch{try{photo=withContext(Dispatchers.IO){
            val opts=BitmapFactory.Options().apply{inJustDecodeBounds=true}
            ctx.contentResolver.openInputStream(uri)?.use{BitmapFactory.decodeStream(it,null,opts)}
            var sample=1;while(maxOf(opts.outWidth,opts.outHeight)/sample>1600)sample*=2
            ctx.contentResolver.openInputStream(uri)?.use{BitmapFactory.decodeStream(it,null,BitmapFactory.Options().apply{inSampleSize=sample})}
        };if(photo==null)notify("사진을 읽지 못했습니다.")}catch(e:Exception){notify("사진을 읽지 못했습니다.")}}
    }
    val camera=rememberLauncherForActivityResult(ActivityResultContracts.TakePicturePreview()){bitmap->if(bitmap!=null)photo=bitmap}
    val voice=rememberLauncherForActivityResult(ActivityResultContracts.StartActivityForResult()){r->r.data?.getStringArrayListExtra(RecognizerIntent.EXTRA_RESULTS)?.firstOrNull()?.let{input=it}}
    fun current()=store.state.chats.first{it.id==chat.id}
    fun update(change:(Chat)->Chat){store.update{s->s.putChat(change(s.chats.first{it.id==chat.id}).copy(updated=System.currentTimeMillis()))}}
    fun send(text:String){
        if(busy||text.isBlank()&&photo==null)return
        val prompt=text.ifBlank{"사진 속 내용을 설명해 주세요."}
        val bmp=photo
        val turn=Turn("user",prompt)
        val history=current().turns+turn
        update{it.copy(title=if(it.turns.isEmpty())prompt else it.title,turns=history)}
        input="";photo=null;responseError=""
        val endpoint=store.state.endpoint
        if(endpoint.isBlank()){
            update{it.copy(turns=history+Turn("assistant",if(bmp!=null)"사진 입력을 받았습니다. 실제 이미지 분석은 AI 서버를 연결한 후 지원합니다." else Discovery.localReply(prompt)))}
            return
        }
        busy=true
        job=coroutine.launch{
            var output=""
            try {
                val encoded=withContext(Dispatchers.Default){bmp?.let{b->ByteArrayOutputStream().use{out->b.compress(Bitmap.CompressFormat.JPEG,80,out);"data:image/jpeg;base64,"+Base64.encodeToString(out.toByteArray(),Base64.NO_WRAP)}}}
                update{it.copy(turns=history+Turn("assistant","",openUi=true))}
                SseChatBackend(endpoint).reply(history,encoded).collect{delta->output+=delta
                    // A backend may return ordinary text rather than an OpenUI program.
                    update{c->c.copy(turns=history+Turn("assistant",output,openUi=output.trimStart().startsWith("root")||output.contains("\nroot =")))}
                }
                if(output.isBlank())throw IllegalStateException("빈 AI 응답")
            }catch(e:Exception){
                if(e is kotlinx.coroutines.CancellationException)throw e
                responseError=e.message?:"AI 서버 연결 실패"
                if(output.isBlank())update{it.copy(turns=history)}
            }finally{busy=false}
        }
    }
    val list=rememberLazyListState()
    LaunchedEffect(chat.turns.size,chat.turns.lastOrNull()?.text?.length){if(chat.turns.isNotEmpty())list.scrollToItem(chat.turns.lastIndex)}
    Column(Modifier.fillMaxSize()){
        Header("SSAI",nav,true){
            IconButton(onClick={val text=chat.turns.lastOrNull{it.role=="assistant"}?.text.orEmpty();tts?.speak(text,TextToSpeech.QUEUE_FLUSH,null,"reply")}){Icon(Icons.Default.VolumeUp,"답변 읽기")}
            IconButton(onClick={nav.go("settings")}){Icon(Icons.Default.Settings,"설정")}
        }
        Row(Modifier.fillMaxWidth().padding(horizontal=16.dp),horizontalArrangement=Arrangement.SpaceBetween){
            Badge(if(store.state.endpoint.isBlank())"기기 내 체험" else "AI 서버 연결 설정됨")
            TextButton(onClick={update{it.copy(watched=!it.watched,stopped=false)}}){Text(if(chat.watched)"계속 확인 중지" else "계속 확인")}
        }
        LazyColumn(Modifier.weight(1f).fillMaxWidth(),state=list,contentPadding=PaddingValues(16.dp),verticalArrangement=Arrangement.spacedBy(12.dp)){
            if(chat.turns.isEmpty())item{Text("무엇을 도와드릴까요?",style=MaterialTheme.typography.headlineSmall);Hint("사진이나 음성으로 질문하거나 직접 입력하세요.")}
            itemsIndexed(chat.turns,key={i,_->i}){i,t->
                if(t.openUi&&t.role=="assistant"&&t.text.isNotBlank()){
                    val renderState=rememberOpenUIState(t.state)
                    IntelligentUITheme {
                        OpenUIView(source=t.text,isStreaming=busy&&i==chat.turns.lastIndex,library=OpenUILibrary.IntelligentUI,
                            modifier=Modifier.fillMaxWidth(),state=renderState,onAction={event->when(event){
                                is OpenUIActionEvent.ContinueConversation->send(buildString{append(event.message);event.context?.let{append("\nContext: ${it.toJson()}")};event.formState?.let{append("\nForm state: ${it.toJson()}")}})
                                is OpenUIActionEvent.OpenUrl->if(event.url.startsWith("https://")||event.url.startsWith("http://"))runCatching{uriHandler.openUri(event.url)}.onFailure{notify("주소를 열 수 없습니다.")}.let{} else notify("지원되지 않는 주소입니다.")
                                is OpenUIActionEvent.Custom->notify("외부 도구는 아직 연결되지 않았습니다.")
                            }},onStateUpdate={val json=renderState.toJson();val c=current();if(i<c.turns.size&&c.turns[i].state!=json)update{old->old.copy(turns=old.turns.mapIndexed{j,x->if(j==i)x.copy(state=json)else x})}})
                    }
                }else if(t.text.isNotBlank())Bubble(t)
            }
            val lastPrompt=chat.turns.lastOrNull{it.role=="user"}?.text.orEmpty()
            val rows=Discovery.rows(lastPrompt)
            if(store.state.endpoint.isBlank()&&rows.isNotEmpty())item{
                CardBlock{Section("비교 예시 · ${rows.size}건");Hint("실시간 검색 결과가 아닙니다.")
                    Row{TextButton(onClick={sorter=false}){Text("금액순")};TextButton(onClick={sorter=true}){Text("거리·시간순")}}
                    (if(sorter)rows.sortedBy{it.other}else rows).forEach{r->RowItem(r.name,"${r.detail} · ${r.price}원"){update{it.copy(choice=r.name+" · "+r.price+"원",choiceStatus="승인 대기")}}}
                    Secondary("후속 문의 문구 작성"){input="선택한 조건으로 문의 문구를 작성해 줘."}
                }
            }
            if(chat.choice.isNotBlank())item{
                CardBlock{
                    Badge(chat.choiceStatus);Text(chat.choice)
                    if(chat.choiceStatus=="승인 대기"){
                        Primary("승인 체험"){update{it.copy(choiceStatus="체험 완료 · 실제 미실행")}}
                        Secondary("보류"){update{it.copy(choiceStatus="보류")}}
                    }
                    if(chat.choiceStatus=="보류")Secondary("다시 검토"){update{it.copy(choiceStatus="승인 대기")}}
                    Secondary("선택 취소"){update{it.copy(choice="",choiceStatus="")}}
                    Hint("실제 주문·호출·예약·발신은 수행되지 않습니다.")
                }
            }
            if(busy)item{LinearProgressIndicator(Modifier.fillMaxWidth())}
            if(responseError.isNotBlank())item{Text(responseError,color=MaterialTheme.colorScheme.error)}
        }
        if(photo!=null)Row(Modifier.padding(horizontal=16.dp),verticalAlignment=Alignment.CenterVertically){Image(photo!!.asImageBitmap(),"첨부 사진",Modifier.size(76.dp));IconButton(onClick={photo=null}){Icon(Icons.Default.Close,"첨부 제거")}}
        HorizontalDivider(color=LineColor)
        Column(Modifier.fillMaxWidth().imePadding().padding(12.dp)){
            Row(verticalAlignment=Alignment.CenterVertically){
                IconButton(onClick={pick.launch("image/*")}){Icon(Icons.Default.Image,"갤러리 사진")}
                IconButton(onClick={runCatching{camera.launch(null)}.onFailure{notify("카메라 앱을 열 수 없습니다.")}}){Icon(Icons.Default.PhotoCamera,"사진 촬영")}
                IconButton(onClick={runCatching{voice.launch(Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply{putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL,RecognizerIntent.LANGUAGE_MODEL_FREE_FORM);putExtra(RecognizerIntent.EXTRA_LANGUAGE,"ko-KR")})}.onFailure{notify("음성 입력 앱을 찾을 수 없습니다.")}}){Icon(Icons.Default.Mic,"음성 입력")}
                var expanded by remember{mutableStateOf(false)}
                Box{TextButton(onClick={expanded=true}){Text("답변 $effort")};DropdownMenu(expanded,{expanded=false}){listOf("기본","낮음","중간","높음","최대").forEach{label->DropdownMenuItem(text={Text(label)},onClick={effort=label;expanded=false})}}}
            }
            Row(verticalAlignment=Alignment.CenterVertically){OutlinedTextField(input,{input=it},modifier=Modifier.weight(1f),placeholder={Text("이어서 말씀하세요")},maxLines=5,shape=RoundedCornerShape(22.dp))
                IconButton(onClick={if(busy)job?.cancel()else send(if(effort=="기본")input else input+"\n답변 자세함: "+effort)},enabled=busy||input.isNotBlank()||photo!=null){Icon(if(busy)Icons.Default.Stop else Icons.Default.ArrowUpward,if(busy)"응답 중단" else "전송",tint=Blue)}}
            if(store.state.endpoint.isNotBlank())Hint("전송을 누르면 질문과 선택한 사진이 설정된 서버로 전달됩니다.")
        }
    }
}

@Composable fun SettingsScreen(store:SsaiStore,catalog:Catalog,nav:Navigation,notify:(String)->Unit){
    var endpoint by rememberSaveable{mutableStateOf(store.state.endpoint)}
    var reset by remember{mutableStateOf(false)}
    var testUi by remember{mutableStateOf(false)}
    Page("설정",nav){
        Select("현재 역할",listOf("개인","구직","GRB 연구소"),store.state.role,{it}){v->store.update{it.copy(role=v)}}
        Section("AI 연결")
        Input("AI 서버 HTTPS SSE 주소",endpoint,{endpoint=it})
        Hint("OpenUI Lang SSE 엔드포인트. API 키는 APK에 넣지 않으며 미설정 시 로컬 체험만 사용합니다.")
        Primary("서버 연결 설정 저장"){
            if(endpoint.isNotBlank()&&(!endpoint.startsWith("https://")||runCatching{java.net.URI(endpoint).host}.getOrNull().isNullOrBlank()))notify("올바른 HTTPS 주소를 입력해 주세요.")
            else{store.update{it.copy(endpoint=endpoint.trim())};notify("설정 저장 완료")}
        }
        Select("언어",listOf("한국어","English","Tiếng Việt"),store.state.language,{it}){v->store.update{it.copy(language=v)}}
        Input("주변 지역",store.state.area,{v->store.update{it.copy(area=v)}})
        Secondary("OpenUI 화면 시험"){testUi=!testUi}
        if(testUi)IntelligentUITheme {
            OpenUIView(source="root = Col([Text(\"SSAI OpenUI 네이티브 렌더러\"), Text(\"Kotlin · Jetpack Compose\")])",isStreaming=false,library=OpenUILibrary.IntelligentUI)
        }
        Section("기기 연결 상태")
        CardBlock{Hint("전화 엔진: 미연결");Hint("Gallery AI Core: 미연결");Hint("로컬 상담 및 기록: 사용 가능");Hint("OpenUI 네이티브 렌더러: 사용")}
        catalog.settings.forEachIndexed{i,t->RowItem(t.name,t.description){nav.go("setting",i.toString())}}
        Secondary("체험 데이터 초기화"){reset=true}
    }
    if(reset)Confirm("체험 데이터 초기화","이 기기의 크루, 전화 설정, 상담·대화 기록을 삭제합니다.",{reset=false}){store.reset();endpoint="";notify("초기화했습니다.")}
}
@Composable fun SettingScreen(store:SsaiStore,catalog:Catalog,nav:Navigation,id:String,notify:(String)->Unit){
    val index=id.toIntOrNull()?:-1
    val section=catalog.settings.getOrNull(index)
    if(section==null){Missing(nav);return}
    Page(section.name,nav){
        Hint(section.description)
        if(index==0){
            val apps=listOf("네이버 지도","Gmail","구직 앱","기차 예매 앱","매장 재고 앱")
            Hint("가상 기기 목록입니다. 실제 설치·권한 상태를 변경하지 않습니다.")
            apps.forEach{app->val key=store.state.role+"-"+app;Select(app,listOf("매번 확인","차단","허용"),store.state.permissions[key]?:"매번 확인",{it}){v->store.update{it.copy(permissions=it.permissions+(key to v))}}}
        }
        if(index==6){Primary("받기"){nav.tab("receive")};Secondary("크루 관리"){nav.tab("crews")}}
        section.details.forEach{d->var expanded by remember{mutableStateOf(false)};CardBlock{RowItem(d.name){expanded=!expanded};if(expanded){Text(d.items.joinToString(" · "));Hint(d.description)}}}
        Hint("세부 설정은 기존 웹 기획의 미리보기 항목입니다. 시스템 권한·계정·외부 앱 변경은 엔진 통합 후 구현합니다.")
    }
}
