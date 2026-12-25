package com.hitel.ssai

import android.app.Activity
import android.content.Context
import android.util.Log
import androidx.credentials.CredentialManager
import androidx.credentials.CustomCredential
import androidx.credentials.GetCredentialRequest
import androidx.credentials.exceptions.GetCredentialCancellationException
import androidx.credentials.exceptions.NoCredentialException
import com.google.android.libraries.identity.googleid.GetSignInWithGoogleOption
import com.google.android.libraries.identity.googleid.GoogleIdTokenCredential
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
    fun ready(c:Context)=fake!=null||client(c).isNotEmpty()
    /** The signed token, or why there is none; both empty when the owner closed the sheet. [nonce] ties the token to this phone. */
    suspend fun token(a:Activity,nonce:String):Pair<String,String> {
        fake?.let{return it(nonce) to ""}
        val id=client(a);if(id.isEmpty())return "" to "이 APK에는 구글 로그인 설정이 들어 있지 않습니다."
        return try{
            val r=CredentialManager.create(a).getCredential(a,GetCredentialRequest.Builder().addCredentialOption(GetSignInWithGoogleOption.Builder(id).setNonce(nonce).build()).build())
            val k=r.credential
            if(k is CustomCredential&&k.type==GoogleIdTokenCredential.TYPE_GOOGLE_ID_TOKEN_CREDENTIAL)GoogleIdTokenCredential.createFrom(k.data).idToken to "" else "" to "구글 계정을 받지 못했습니다."
        }catch(e:GetCredentialCancellationException){
            Log.i("GoogleSign","cancelled: "+e.message)
            // Play services also says "cancelled" when the certificate is not registered in the project.
            "" to if(e.message?.contains("[16]")==true)"구글 로그인을 마치지 못했습니다. 계정을 다시 고르거나, 계속되면 Firebase의 인증서 지문을 확인해 주세요." else ""
        }catch(e:NoCredentialException){"" to "이 휴대폰에 구글 계정이 없습니다. 휴대폰 설정에서 계정을 추가해 주세요."}
        catch(e:kotlinx.coroutines.CancellationException){throw e}
        catch(e:Exception){Log.w("GoogleSign","failed",e);"" to if(e.message?.contains("28444")==true)"Firebase에 이 앱의 인증서 지문이 등록되지 않았습니다." else "구글 로그인을 열지 못했습니다. Google Play 서비스와 인터넷을 확인해 주세요."}
    }
}
