package io.ntole.kvizic.core.network

import kotlinx.cinterop.BetaInteropApi
import kotlinx.cinterop.ExperimentalForeignApi
import kotlinx.cinterop.alloc
import kotlinx.cinterop.convert
import kotlinx.cinterop.memScoped
import kotlinx.cinterop.ptr
import kotlinx.cinterop.value
import platform.CoreFoundation.CFDictionaryAddValue
import platform.CoreFoundation.CFDictionaryCreateMutable
import platform.CoreFoundation.CFDictionaryRef
import platform.CoreFoundation.CFRelease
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
import platform.Foundation.create
import platform.Foundation.dataUsingEncoding
import platform.Security.SecItemAdd
import platform.Security.SecItemCopyMatching
import platform.Security.SecItemDelete
import platform.Security.SecItemUpdate
import platform.Security.errSecItemNotFound
import platform.Security.errSecSuccess
import platform.Security.kSecAttrAccessible
import platform.Security.kSecAttrAccessibleAfterFirstUnlock
import platform.Security.kSecAttrAccount
import platform.Security.kSecAttrService
import platform.Security.kSecClass
import platform.Security.kSecClassGenericPassword
import platform.Security.kSecMatchLimit
import platform.Security.kSecMatchLimitOne
import platform.Security.kSecReturnData
import platform.Security.kSecValueData

/**
 * iOS-backed [TokenStorage]: the Keychain, one generic password a key, so the guest outlives the app being
 * deleted and installed again, which `NSUserDefaults` does not. A write has reached the Keychain when it
 * returns, as [TokenStorage.write] requires, and one that fails throws. Items are readable after the
 * phone's first unlock and go with an encrypted backup to a new phone.
 */
@OptIn(ExperimentalForeignApi::class, BetaInteropApi::class)
public class IosTokenStorage : TokenStorage {
    override fun read(key: String): String? =
        memScoped {
            val found = alloc<CFTypeRefVar>()
            val status =
                item(key, kSecReturnData to kCFBooleanTrue, kSecMatchLimit to kSecMatchLimitOne) {
                    SecItemCopyMatching(it, found.ptr)
                }
            if (status != errSecSuccess) return null
            val data = CFBridgingRelease(found.value) as? NSData ?: return null
            NSString.create(data = data, encoding = NSUTF8StringEncoding) as String?
        }

    override suspend fun write(
        key: String,
        value: String,
    ) {
        val data = CFBridgingRetain(NSString.create(string = value).dataUsingEncoding(NSUTF8StringEncoding))
        try {
            var status = item(key) { query -> dictionaryOf(kSecValueData to data) { SecItemUpdate(query, it) } }
            if (status == errSecItemNotFound) {
                status =
                    item(key, kSecValueData to data, kSecAttrAccessible to kSecAttrAccessibleAfterFirstUnlock) {
                        SecItemAdd(it, null)
                    }
            }
            check(status == errSecSuccess) { "the Keychain did not keep $key: $status" }
        } finally {
            CFRelease(data)
        }
    }

    override suspend fun remove(key: String) {
        val status = item(key) { SecItemDelete(it) }
        check(status == errSecSuccess || status == errSecItemNotFound) { "the Keychain did not remove $key: $status" }
    }

    private inline fun <T> item(
        key: String,
        vararg more: Pair<CFTypeRef?, CFTypeRef?>,
        block: (CFDictionaryRef?) -> T,
    ): T {
        val service = CFBridgingRetain(SERVICE)
        val account = CFBridgingRetain(key)
        try {
            return dictionaryOf(
                kSecClass to kSecClassGenericPassword,
                kSecAttrService to service,
                kSecAttrAccount to account,
                *more,
                block = block,
            )
        } finally {
            CFRelease(account)
            CFRelease(service)
        }
    }

    private inline fun <T> dictionaryOf(
        vararg entries: Pair<CFTypeRef?, CFTypeRef?>,
        block: (CFDictionaryRef?) -> T,
    ): T {
        val dictionary =
            CFDictionaryCreateMutable(
                null,
                entries.size.convert(),
                kCFTypeDictionaryKeyCallBacks.ptr,
                kCFTypeDictionaryValueCallBacks.ptr,
            )
        try {
            entries.forEach { (key, value) -> CFDictionaryAddValue(dictionary, key, value) }
            return block(dictionary)
        } finally {
            CFRelease(dictionary)
        }
    }

    private companion object {
        const val SERVICE = "kvizic"
    }
}
