package br.com.mariofronza.sigabot.infrastructure.configuration.security

import java.net.Inet4Address
import java.net.Inet6Address
import java.net.InetAddress

fun clientAddress(peer: String, forwardedFor: String?): String {
    val firstHop = forwardedFor?.substringBefore(',')?.trim()?.takeIf(String::isNotEmpty)
    return if (firstHop != null && isInternal(peer)) firstHop else peer
}

private fun isInternal(peer: String): Boolean {
    if (peer == "localhost") return true
    return when (val address = ipLiteral(peer)) {
        is Inet4Address -> address.isLoopbackAddress || address.isSiteLocalAddress || address.isLinkLocalAddress
        is Inet6Address -> address.isLoopbackAddress || address.isLinkLocalAddress || address.isUniqueLocal()
        else -> false
    }
}

private fun Inet6Address.isUniqueLocal() = address[0].toInt() and 0xfe == 0xfc

private fun ipLiteral(value: String): InetAddress? {
    val literal = value.removeSurrounding("[", "]").substringBefore('%')
    val looksLikeIp = ('.' in literal || ':' in literal) && literal.all { it.isDigit() || it in "abcdefABCDEF.:" }
    return if (looksLikeIp) runCatching { InetAddress.getByName(literal) }.getOrNull() else null
}
