package com.hitel.ssai

import androidx.compose.runtime.*
import androidx.compose.ui.platform.LocalContext

/** Where the owner types their own OpenAI key. The typed text is never put into saved instance state. */
@Composable fun KeyScreen(nav:Navigation,notify:(String)->Unit){
    val context=LocalContext.current
    var saved by remember{mutableStateOf(DeviceKey.load(context))}
    var typed by remember{mutableStateOf("")}
    var confirm by remember{mutableStateOf(false)}
    val key=DeviceKey.clean(typed)
    Page("AI 연결 키",nav){
        Hint("내 OpenAI API 키를 입력하면 이 휴대폰에만 암호화해 저장합니다. 액션 채팅과 크루 만들기 대화가 이 키로 OpenAI에 직접 연결합니다.")
        if(saved.isNotEmpty())Badge("저장된 키 ····"+saved.takeLast(4))
        Input("OpenAI API 키",typed,{typed=it},placeholder="sk-로 시작하는 키 붙여넣기",secret=true)
        Primary("이 휴대폰에 저장",DeviceKey.valid(key)){
            if(DeviceKey.save(context,key)){saved=key;typed="";notify("저장했습니다. 이제 액션에서 질문해 보세요.")}
            else notify("저장하지 못했습니다. 다시 시도해 주세요.")
        }
        if(saved.isNotEmpty())Secondary("저장한 키 지우기"){confirm=true}
        Hint("키는 사용 요금이 청구되는 비밀번호입니다. 다른 사람에게 보내지 마세요. 메시지나 대화에 적은 적이 있는 키는 폐기하고 새로 발급해 사용해 주세요.")
    }
    if(confirm)Confirm("키 지우기","이 휴대폰에 저장한 키를 지웁니다.",{confirm=false}){DeviceKey.clear(context);saved=""}
}
