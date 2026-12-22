package br.com.mariofronza.sigabot.app

import br.com.mariofronza.sigabot.api.ApiJson
import br.com.mariofronza.sigabot.api.Session
import br.com.mariofronza.sigabot.api.TokenStore
import io.ktor.client.engine.HttpClientEngine
import io.ktor.client.engine.darwin.Darwin
import kotlinx.cinterop.BetaInteropApi
import kotlinx.cinterop.ExperimentalForeignApi
import kotlinx.cinterop.alloc
import kotlinx.cinterop.memScoped
import kotlinx.cinterop.ptr
import kotlinx.cinterop.value
import platform.CoreFoundation.CFDictionaryAddValue
import platform.CoreFoundation.CFDictionaryCreateMutable
import platform.CoreFoundation.CFMutableDictionaryRef
import platform.CoreFoundation.CFRelease
import platform.CoreFoundation.CFStringRef
import platform.CoreFoundation.CFTypeRef
import platform.CoreFoundation.CFTypeRefVar
import platform.CoreFoundation.kCFBooleanTrue
import platform.CoreFoundation.kCFTypeDictionaryKeyCallBacks
import platform.CoreFoundation.kCFTypeDictionaryValueCallBacks
import platform.Foundation.CFBridgingRelease
import platform.Foundation.CFBridgingRetain
import platform.Foundation.NSData
import platform.Foundation.NSString
import platform.Foundation.NSUTF8StringEncoding
import platform.Foundation.NSUserDefaults
import platform.Foundation.create
import platform.Foundation.dataUsingEncoding
import platform.Security.SecItemAdd
import platform.Security.SecItemCopyMatching
import platform.Security.SecItemDelete
import platform.Security.errSecSuccess
import platform.Security.kSecAttrAccessible
import platform.Security.kSecAttrAccessibleAfterFirstUnlockThisDeviceOnly
import platform.Security.kSecAttrAccount
import platform.Security.kSecAttrService
import platform.Security.kSecClass
import platform.Security.kSecClassGenericPassword
import platform.Security.kSecMatchLimit
import platform.Security.kSecMatchLimitOne
import platform.Security.kSecReturnData
import platform.Security.kSecValueData

internal actual fun httpEngine(): HttpClientEngine = Darwin.create()

class UserDefaultsPreferences : DevicePreferences {
    private val defaults = NSUserDefaults.standardUserDefaults

    override fun get(key: String): String? = defaults.stringForKey(key)

    override fun set(key: String, value: String?) = if (value == null) defaults.removeObjectForKey(key) else defaults.setObject(value, key)
}

@OptIn(ExperimentalForeignApi::class, BetaInteropApi::class)
class KeychainTokenStore(private val service: String = "br.com.mariofronza.sigabot") : TokenStore {

    override suspend fun load(): Session? {
        val json = memScoped {
            val query = query(kSecReturnData to kCFBooleanTrue, kSecMatchLimit to kSecMatchLimitOne)
            val result = alloc<CFTypeRefVar>()
            val status = SecItemCopyMatching(query, result.ptr)
            CFRelease(query)
            if (status != errSecSuccess) return@memScoped null
            val data = CFBridgingRelease(result.value) as NSData
            NSString.create(data = data, encoding = NSUTF8StringEncoding)?.toString()
        } ?: return null
        return runCatching { ApiJson.decodeFromString<Session>(json) }.getOrNull()
    }

    override suspend fun save(session: Session) {
        clear()
        val data = NSString.create(string = ApiJson.encodeToString(session)).dataUsingEncoding(NSUTF8StringEncoding) ?: return
        val value = CFBridgingRetain(data)
        val query = query(kSecValueData to value, kSecAttrAccessible to kSecAttrAccessibleAfterFirstUnlockThisDeviceOnly)
        SecItemAdd(query, null)
        CFRelease(query)
        CFRelease(value)
    }

    override suspend fun clear() {
        val query = query()
        SecItemDelete(query)
        CFRelease(query)
    }

    private fun query(vararg extra: Pair<CFStringRef?, CFTypeRef?>): CFMutableDictionaryRef? {
        val serviceName = CFBridgingRetain(service)
        val account = CFBridgingRetain("session")
        val dictionary = CFDictionaryCreateMutable(null, 0, kCFTypeDictionaryKeyCallBacks.ptr, kCFTypeDictionaryValueCallBacks.ptr)
        CFDictionaryAddValue(dictionary, kSecClass, kSecClassGenericPassword)
        CFDictionaryAddValue(dictionary, kSecAttrService, serviceName)
        CFDictionaryAddValue(dictionary, kSecAttrAccount, account)
        extra.forEach { (key, value) -> CFDictionaryAddValue(dictionary, key, value) }
        CFRelease(serviceName)
        CFRelease(account)
        return dictionary
    }
}
