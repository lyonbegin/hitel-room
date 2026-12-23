package com.hitel.ssam

import android.content.Context
import android.security.keystore.KeyGenParameterSpec
import android.security.keystore.KeyProperties
import android.util.Base64
import java.security.KeyStore
import javax.crypto.Cipher
import javax.crypto.KeyGenerator
import javax.crypto.SecretKey
import javax.crypto.spec.GCMParameterSpec

/**
 * The user's own API keys, one per AI provider, typed on the phone. It is encrypted with a key that never leaves the
 * Android Keystore, kept apart from the app state, and excluded from backups with the rest of the app.
 */
internal object DeviceKey {
    private const val alias="ssam-device-key"
    private const val prefs="ssam_secret"
    private fun slot(id:String)=if(id=="openai")"key" else "key-"+id
    fun clean(input:String)=input.filterNot{it.isWhitespace()}
    fun valid(key:String)=key.startsWith("sk-")&&key.length>=20&&key.none{it.isWhitespace()}
    /** The default OpenAI key that was put in when the app was compiled. Used only when nothing else is chosen. */
    fun bundled(context:Context)=runCatching{context.assets.open("ssam-api-key.txt").bufferedReader().use{it.readText().trim()}}.getOrDefault("").takeIf(::valid).orEmpty()

    private fun secret():SecretKey {
        val store=KeyStore.getInstance("AndroidKeyStore").apply{load(null)}
        (store.getKey(alias,null) as? SecretKey)?.let{return it}
        return KeyGenerator.getInstance(KeyProperties.KEY_ALGORITHM_AES,"AndroidKeyStore").apply{
            init(KeyGenParameterSpec.Builder(alias,KeyProperties.PURPOSE_ENCRYPT or KeyProperties.PURPOSE_DECRYPT)
                .setBlockModes(KeyProperties.BLOCK_MODE_GCM).setEncryptionPaddings(KeyProperties.ENCRYPTION_PADDING_NONE).build())
        }.generateKey()
    }
    private fun storage(context:Context)=context.getSharedPreferences(prefs,Context.MODE_PRIVATE)

    fun save(context:Context,key:String,id:String="openai"):Boolean=runCatching{
        val cipher=Cipher.getInstance("AES/GCM/NoPadding").apply{init(Cipher.ENCRYPT_MODE,secret())}
        val sealed=cipher.iv+cipher.doFinal(key.toByteArray(Charsets.UTF_8))
        storage(context).edit().putString(slot(id),Base64.encodeToString(sealed,Base64.NO_WRAP)).commit()
    }.getOrDefault(false)

    fun load(context:Context,id:String="openai"):String=runCatching{
        val sealed=Base64.decode(storage(context).getString(slot(id),null)?:return "",Base64.NO_WRAP)
        val cipher=Cipher.getInstance("AES/GCM/NoPadding").apply{init(Cipher.DECRYPT_MODE,secret(),GCMParameterSpec(128,sealed,0,12))}
        String(cipher.doFinal(sealed,12,sealed.size-12),Charsets.UTF_8)
    }.getOrDefault("")

    fun clear(context:Context,id:String="openai"){storage(context).edit().remove(slot(id)).commit()}
}
