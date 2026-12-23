package com.hitel.ssam

// AI 연결: 컴파일할 때 넣은 기본 키를 쓰고, 원하면 이 폰에서 다른 키로 바꾼다
import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.*
import java.net.URL
import javax.net.ssl.HttpsURLConnection

@Composable fun KeySheet(close:()->Unit){
    val ctx=LocalContext.current
    val scope=rememberCoroutineScope()
    var typed by remember{mutableStateOf("")}
    var note by remember{mutableStateOf("")}
    var mine by remember{mutableStateOf(DeviceKey.load(ctx).isNotEmpty())}
    val base=remember{DeviceKey.bundled(ctx).isNotEmpty()}
    Sheet("AI 연결",close){
        Para(when{mine->"이 폰에 저장한 API 키를 쓰고 있어요.";base->"앱에 들어 있는 기본 API 키를 쓰고 있어요.";else->"API 키가 없어서 쌤이 답할 수 없어요. OpenAI API 키를 넣어 주세요."},16,24,600,modifier=Modifier.padding(vertical=8.dp).testTag("key-state"))
        OutlinedTextField(typed,{typed=it.take(400);note=""},Modifier.fillMaxWidth().testTag("key-input"),singleLine=true,visualTransformation=PasswordVisualTransformation(),label={Text(if(mine||base)"다른 키로 바꾸기" else "OpenAI API 키")})
        Muted13("키는 이 폰 안에 암호화해서 저장하고 OpenAI에 연결할 때만 써요.",Modifier.padding(vertical=8.dp))
        Btn("저장",Modifier.testTag("key-save")){
            val key=DeviceKey.clean(typed)
            if(!DeviceKey.valid(key))note="sk-로 시작하는 키를 확인해 주세요."
            else if(DeviceKey.save(ctx,key)){typed="";mine=true;note="저장했어요."} else note="저장하지 못했어요."
        }
        Row(horizontalArrangement=Arrangement.spacedBy(8.dp)){
            TextButton({
                val key=DeviceKey.current(ctx)
                if(key.isEmpty())note="먼저 키를 저장해 주세요." else{
                    note="확인하고 있어요…"
                    scope.launch{note=when(val code=withContext(Dispatchers.IO){ping(key)}){200->"잘 연결됐어요.";401->"키가 올바르지 않아요.";403,404->"이 키로는 쌤의 AI 모델을 쓸 수 없어요.";429->"이용 한도에 도달했어요.";-1->"인터넷 연결을 확인해 주세요.";else->"연결 오류 ($code)"}}
                }
            }){Text("연결 확인",color=green)}
            if(mine)TextButton({DeviceKey.clear(ctx);mine=false;note=if(base)"기본 키로 돌아왔어요." else "키를 지웠어요."}){Text("이 폰의 키 지우기",color=gray)}
        }
        if(note.isNotEmpty())Para(note,14,20,400,if(note.startsWith("잘")||note.startsWith("저장했"))green else Color(0xFF555555),Modifier.testTag("key-note"))
    }
}
// 모델 정보만 물어보므로 요금이 들지 않는다
private fun ping(key:String):Int{
    var c:HttpsURLConnection?=null
    return try{
        c=URL("https://api.openai.com/v1/models/gpt-6-luna").openConnection() as HttpsURLConnection
        c.connectTimeout=12000;c.readTimeout=12000;c.instanceFollowRedirects=false;c.setRequestProperty("Authorization","Bearer $key");c.responseCode
    }catch(_:Exception){-1}finally{c?.disconnect()}
}
