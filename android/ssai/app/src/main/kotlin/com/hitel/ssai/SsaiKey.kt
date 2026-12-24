package com.hitel.ssai

import androidx.compose.runtime.*
import androidx.compose.ui.platform.LocalContext

/** Where the owner connects an AI of their own. The typed key is never put into saved instance state. */
@Composable internal fun KeyScreen(nav:Navigation,id:String,notify:(String)->Unit){
    val context=LocalContext.current
    val p=AiRoute.providers.find{it.id==id}?:AiRoute.providers.first()
    var saved by remember{mutableStateOf(AiRoute.key(context,p.id))}
    var typed by remember{mutableStateOf("")}
    var model by remember{mutableStateOf(AiRoute.model(context,p))}
    var url by remember{mutableStateOf(AiRoute.url(context,p))}
    var confirm by remember{mutableStateOf(false)}
    val key=DeviceKey.clean(typed)
    Page(p.title+" 연결",nav){
        if(saved.isNotEmpty())Chips{Chip("저장된 키 ····"+saved.takeLast(4),Tone.GREEN)}
        if(p.url.isEmpty())Input("주소",url,{url=it},placeholder="https://example.com/v1")
        Input(p.title+" API 키",typed,{typed=it},placeholder=p.keys,secret=true)
        Input("모델 이름",model,{model=it.take(100)})
        Primary("이 휴대폰에 저장",(if(typed.isBlank())saved.isNotEmpty() else AiRoute.valid(p.id,key))&&model.isNotBlank()){
            if(p.url.isEmpty()&&AiRoute.address(url)==null)notify("https://로 시작하는 주소를 적어 주세요.")
            else if(typed.isNotBlank()&&!AiRoute.save(context,p.id,key))notify("저장하지 못했습니다. 다시 시도해 주세요.")
            else{
                AiRoute.setModel(context,p,model);if(p.url.isEmpty())AiRoute.setUrl(context,p,url)
                saved=AiRoute.key(context,p.id);typed="";notify("저장했습니다. AI 화면에서 이 AI를 골라 주세요.")
            }
        }
        if(saved.isNotEmpty())Danger("저장한 키 지우기"){confirm=true}
        Hint("키는 요금이 청구되는 비밀번호입니다. 다른 사람에게 보내지 마세요. 메시지나 대화에 적은 적이 있는 키는 폐기하고 새로 발급해 주세요.\n\n이 키를 쓰는 동안 대화와 통화 글은 "+(if(p.id=="custom")"적은 주소로" else p.title+"로")+" 전송됩니다.")
        if(p.id!="openai")Hint("녹음과 말소리를 글로 바꾸는 일은 이 AI가 아니라 설정 › 음성에서 고른 방식으로 합니다.")
    }
    if(confirm)Confirm("키 지우기","이 휴대폰에 저장한 키를 지웁니다. 이 AI를 쓰던 곳은 다른 AI를 고를 때까지 답하지 못합니다.",{confirm=false}){AiRoute.clear(context,p.id);saved=""}
}
