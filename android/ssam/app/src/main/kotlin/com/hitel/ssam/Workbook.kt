package com.hitel.ssam

// 문제 하나를 문제집에 찍힌 모양으로 그린다: 명조 글씨, 책처럼 쌓은 수식, 테두리 상자, 그림, 나란한 보기
import android.annotation.SuppressLint
import android.content.Context
import android.os.*
import android.view.MotionEvent
import android.webkit.*
import androidx.compose.foundation.layout.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.*
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import kotlinx.coroutines.*
import java.io.File
import java.util.Base64

private const val PAPER="file:///android_asset/problem/page.html"
/** 한 번 그린 문제의 높이. 올렸다 내려와도 대화가 출렁이지 않는다 */
private val heights=object:LinkedHashMap<String,Int>(16,.75f,true){override fun removeEldestEntry(e:MutableMap.MutableEntry<String,Int>?)=size>60}

@SuppressLint("SetJavaScriptEnabled")
private class PaperView(c:Context,private val tall:(Int)->Unit,private val broken:()->Unit):WebView(c){
    private var ready=false;private var data="";private var shown="";var gone=false
    private val main=Handler(Looper.getMainLooper())
    init{
        settings.apply{javaScriptEnabled=true;allowFileAccess=false;allowContentAccess=false;blockNetworkLoads=true;setSupportZoom(false)}
        setBackgroundColor(0);overScrollMode=OVER_SCROLL_NEVER;isVerticalScrollBarEnabled=false;isHorizontalScrollBarEnabled=false;isFocusable=false
        importantForAccessibility=IMPORTANT_FOR_ACCESSIBILITY_NO_HIDE_DESCENDANTS
        addJavascriptInterface(object{@JavascriptInterface fun tall(h:Int){main.post{if(!gone&&h in 1..20000)this@PaperView.tall(h)}}},"ssam")
        webViewClient=object:WebViewClient(){
            override fun shouldOverrideUrlLoading(v:WebView,r:WebResourceRequest)=true
            override fun onPageFinished(v:WebView,url:String){ready=true;draw()}
            override fun onRenderProcessGone(v:WebView,d:RenderProcessGoneDetail):Boolean{gone=true;broken();return true}
        }
        loadUrl(PAPER)
    }
    fun show(d:String){data=d;draw()}
    private fun draw(){if(ready&&!gone&&data.isNotEmpty()&&data!=shown){shown=data;evaluateJavascript("show($data)",null)}}
    // 손가락은 대화가 받는다. 문제 위에서도 위아래로 넘길 수 있다
    @SuppressLint("ClickableViewAccessibility") override fun onTouchEvent(e:MotionEvent)=false
}
/** 다른 말과 섞이지 않는 문제 한 칸. 문제 전체를 자르지 않고 다 보인다 */
@Composable internal fun Workbook(vm:TutorModel,book:String,page:Int,x:SheetItem){
    val key=remember(book,page,x){"$book|$page|"+x.hashCode()}
    var high by remember(key){mutableIntStateOf(heights[key]?:0)}
    var dead by remember(key){mutableStateOf(false)}
    val data by produceState("",key){
        val pics=runCatching{Sheets.figures(vm,book,page,x)}.getOrElse{if(it is CancellationException)throw it;emptyList()}
        value=withContext(Dispatchers.IO){
            var n=0
            fun src(f:File?)=f?.let{runCatching{"data:image/jpeg;base64,"+Base64.getEncoder().encodeToString(it.readBytes())}.getOrNull()}.orEmpty()
            json.toJson(mapOf("no" to x.no,"points" to x.points,"choices" to x.choices,"body" to x.parts.map{p->if(p.kind=="fig")mapOf("t" to "fig","src" to src(pics.getOrNull(n++))) else mapOf("t" to p.kind,"title" to p.title,"v" to p.text)}))
        }
    }
    if(dead){Mo(x.name+"\n"+x.text,17,androidx.compose.ui.graphics.Color(0xFF111111),Modifier.testTag("problem"));return}
    AndroidView({c->PaperView(c,{h->if(h!=high){high=h;heights[key]=h}},{dead=true})},Modifier.fillMaxWidth().height(if(high>0)high.dp else 160.dp).testTag("problem").clearAndSetSemantics{contentDescription=x.name+" "+x.text},
        onRelease={it.gone=true;it.destroy()},update={if(data.isNotEmpty())it.show(data)})
}
