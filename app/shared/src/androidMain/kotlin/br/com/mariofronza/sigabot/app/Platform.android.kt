package br.com.mariofronza.sigabot.app

import android.content.Context
import android.security.keystore.KeyGenParameterSpec
import android.security.keystore.KeyProperties
import android.util.Base64
import br.com.mariofronza.sigabot.api.ApiJson
import br.com.mariofronza.sigabot.api.Session
import br.com.mariofronza.sigabot.api.TokenStore
import io.ktor.client.engine.HttpClientEngine
import io.ktor.client.engine.cio.CIO
import java.security.KeyStore
import javax.crypto.Cipher
import javax.crypto.KeyGenerator
import javax.crypto.SecretKey
import javax.crypto.spec.GCMParameterSpec
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

internal actual fun httpEngine(): HttpClientEngine = CIO.create()

class AndroidPreferences(context: Context) : DevicePreferences {
    private val preferences = context.getSharedPreferences("preferences", Context.MODE_PRIVATE)

    override fun get(key: String): String? = preferences.getString(key, null)

    override fun set(key: String, value: String?) {
        preferences.edit().apply { if (value == null) remove(key) else putString(key, value) }.apply()
    }
}

class AndroidTokenStore(context: Context) : TokenStore {
    private val preferences = context.getSharedPreferences("session", Context.MODE_PRIVATE)

    override suspend fun load(): Session? = withContext(Dispatchers.IO) {
        preferences.getString(KEY, null)?.let { stored ->
            runCatching { ApiJson.decodeFromString<Session>(decrypt(stored)) }.getOrNull()
        }
    }

    override suspend fun save(session: Session) {
        withContext(Dispatchers.IO) {
            preferences.edit().putString(KEY, encrypt(ApiJson.encodeToString(session))).commit()
        }
    }

    override suspend fun clear() {
        withContext(Dispatchers.IO) { preferences.edit().remove(KEY).commit() }
    }

    private fun encrypt(plain: String): String {
        val cipher = Cipher.getInstance(TRANSFORMATION).apply { init(Cipher.ENCRYPT_MODE, key()) }
        return Base64.encodeToString(cipher.iv + cipher.doFinal(plain.encodeToByteArray()), Base64.NO_WRAP)
    }

    private fun decrypt(stored: String): String {
        val bytes = Base64.decode(stored, Base64.NO_WRAP)
        val cipher = Cipher.getInstance(TRANSFORMATION).apply {
            init(Cipher.DECRYPT_MODE, key(), GCMParameterSpec(TAG_BITS, bytes, 0, IV_BYTES))
        }
        return cipher.doFinal(bytes, IV_BYTES, bytes.size - IV_BYTES).decodeToString()
    }

    private fun key(): SecretKey {
        val keyStore = KeyStore.getInstance(KEYSTORE).apply { load(null) }
        (keyStore.getKey(ALIAS, null) as SecretKey?)?.let { return it }
        val spec = KeyGenParameterSpec.Builder(ALIAS, KeyProperties.PURPOSE_ENCRYPT or KeyProperties.PURPOSE_DECRYPT)
            .setBlockModes(KeyProperties.BLOCK_MODE_GCM)
            .setEncryptionPaddings(KeyProperties.ENCRYPTION_PADDING_NONE)
            .build()
        return KeyGenerator.getInstance(KeyProperties.KEY_ALGORITHM_AES, KEYSTORE).apply { init(spec) }.generateKey()
    }

    private companion object {
        const val KEY = "session"
        const val KEYSTORE = "AndroidKeyStore"
        const val ALIAS = "siga-bot-session"
        const val TRANSFORMATION = "AES/GCM/NoPadding"
        const val IV_BYTES = 12
        const val TAG_BITS = 128
    }
}
