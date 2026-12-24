package com.hitel.ssai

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
 * The owner's own keys, typed on the phone. Each is encrypted with a key that never leaves the
 * Android Keystore, kept apart from the app state, and excluded from backups with the rest of the app.
 */
internal object DeviceKey {
    private const val alias="ssai-device-key"
    private const val prefs="ssai-secret"
    /** What CI bundles so that the app compiles; it is not a credential. */
    const val placeholder="ssai-compile-only-placeholder"

    fun clean(input:String)=input.filterNot{it.isWhitespace()}
    fun valid(key:String)=key.startsWith("sk-")&&key.length>=20&&key.none{it.isWhitespace()}
    /** A key saved on this phone wins over one bundled at build time. */
    fun resolve(saved:String,bundled:String)=saved.ifBlank{if(bundled==placeholder)"" else bundled}

    private fun secret():SecretKey {
        val store=KeyStore.getInstance("AndroidKeyStore").apply{load(null)}
        (store.getKey(alias,null) as? SecretKey)?.let{return it}
        return KeyGenerator.getInstance(KeyProperties.KEY_ALGORITHM_AES,"AndroidKeyStore").apply{
            init(KeyGenParameterSpec.Builder(alias,KeyProperties.PURPOSE_ENCRYPT or KeyProperties.PURPOSE_DECRYPT)
                .setBlockModes(KeyProperties.BLOCK_MODE_GCM).setEncryptionPaddings(KeyProperties.ENCRYPTION_PADDING_NONE).build())
        }.generateKey()
    }
    private fun storage(context:Context)=context.getSharedPreferences(prefs,Context.MODE_PRIVATE)

    fun save(context:Context,key:String,slot:String="key"):Boolean=runCatching{
        val cipher=Cipher.getInstance("AES/GCM/NoPadding").apply{init(Cipher.ENCRYPT_MODE,secret())}
        val sealed=cipher.iv+cipher.doFinal(key.toByteArray(Charsets.UTF_8))
        storage(context).edit().putString(slot,Base64.encodeToString(sealed,Base64.NO_WRAP)).commit()
    }.getOrDefault(false)

    fun load(context:Context,slot:String="key"):String=runCatching{
        val sealed=Base64.decode(storage(context).getString(slot,null)?:return "",Base64.NO_WRAP)
        val cipher=Cipher.getInstance("AES/GCM/NoPadding").apply{init(Cipher.DECRYPT_MODE,secret(),GCMParameterSpec(128,sealed,0,12))}
        String(cipher.doFinal(sealed,12,sealed.size-12),Charsets.UTF_8)
    }.getOrDefault("")

    fun clear(context:Context,slot:String="key"){storage(context).edit().remove(slot).commit()}
}
