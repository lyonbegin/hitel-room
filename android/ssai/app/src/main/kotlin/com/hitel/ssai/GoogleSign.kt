package com.hitel.ssai

import android.content.Context
import android.content.Intent
import android.util.Log
import com.google.android.gms.auth.api.signin.GoogleSignIn
import com.google.android.gms.auth.api.signin.GoogleSignInOptions
import com.google.android.gms.common.api.ApiException
import com.google.gson.JsonObject
import com.google.gson.JsonParser

/** Signing in with the phone's Google account, set up in the same Firebase project as the calls. The server checks what Google signed. */
internal object GoogleSign {
    /** The project's web client, which Google names in google-services.json once Google sign-in is turned on. */
    fun client(raw:String,pkg:String):String = runCatching{
        val all=JsonParser.parseString(raw).asJsonObject.getAsJsonArray("client").map{it.asJsonObject}
        fun ids(o:JsonObject):List<JsonObject> = (o.getAsJsonArray("oauth_client")?.toList().orEmpty()+o.getAsJsonObject("services")?.getAsJsonObject("appinvite_service")?.getAsJsonArray("other_platform_oauth_client")?.toList().orEmpty()).map{it.asJsonObject}
        val mine=all.first{it.getAsJsonObject("client_info").getAsJsonObject("android_client_info").get("package_name").asString==pkg}
        (ids(mine)+all.flatMap(::ids)).firstOrNull{it.get("client_type")?.asInt==3}?.get("client_id")?.asString
    }.getOrNull().orEmpty()
    private var found:String?=null
    fun client(c:Context)=found?:runCatching{c.assets.open("google-services.json").bufferedReader().use{it.readText()}}.getOrNull()?.let{client(it,c.packageName)}.orEmpty().also{found=it}
    /** Tests put their own Google here. */
    internal var fake:(suspend (String)->String)?=null
    /**
     * The phone's own list of Google accounts, the way most apps sign in. The newer sheet of Credential Manager is not used: on the owner's phone it
     * said that there was no network while every other app signed in.
     */
    private fun ask(c:Context,id:String)=GoogleSignIn.getClient(c,GoogleSignInOptions.Builder(GoogleSignInOptions.DEFAULT_SIGN_IN).requestIdToken(id).requestEmail().build())
    /** Opens the list. An account chosen before is let go first, so that another one can be chosen. */
    fun start(c:Context,open:(Intent)->Unit,no:(String)->Unit){
        val id=client(c);if(id.isEmpty()){no("이 APK에는 구글 로그인 설정이 들어 있지 않습니다.");return}
        val g=ask(c,id);g.signOut().addOnCompleteListener{runCatching{open(g.signInIntent)}.onFailure{e->Log.w("GoogleSign","not opened",e);no("구글 계정 목록을 열지 못했습니다.")}}
    }
    /** The signed token, or why there is none; both empty when the owner closed the list. */
    fun read(data:Intent?):Pair<String,String> = try{
        val t=GoogleSignIn.getSignedInAccountFromIntent(data).getResult(ApiException::class.java).idToken.orEmpty()
        t to if(t.isEmpty())"구글에서 로그인 정보를 받지 못했습니다." else ""
    }catch(e:ApiException){Log.w("GoogleSign","failed "+e.statusCode,e);"" to why(e.statusCode)}
    /** The number stays in the words, so that a picture of the screen tells what happened. */
    fun why(code:Int)=when(code){
        12501->""
        7->"구글에 연결하지 못했습니다. 다시 눌러 주세요. (번호 7)"
        10->"구글에 등록된 앱 정보와 맞지 않습니다. (번호 10)"
        12502->"구글 로그인이 이미 열려 있습니다. (번호 12502)"
        else->"구글 로그인을 마치지 못했습니다. (번호 $code)"
    }
}
