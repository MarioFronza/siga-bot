package br.com.mariofronza.sigabot.http.security

import java.net.Inet4Address
import java.net.Inet6Address
import java.net.InetAddress

/**
 * The address a request comes from, as Tomcat's RemoteIpValve resolved it for the Spring app: the first
 * X-Forwarded-For hop when the direct [peer] is a proxy on a loopback, private or link-local network, and
 * the peer itself otherwise. Anyone can send the header, so trusting it from a public peer would let a
 * client pick its own rate limit key.
 */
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

/** fc00::/7 */
private fun Inet6Address.isUniqueLocal() = address[0].toInt() and 0xfe == 0xfc

/** Parses an IP literal without ever resolving a host name. */
private fun ipLiteral(value: String): InetAddress? {
    val literal = value.removeSurrounding("[", "]").substringBefore('%')
    val looksLikeIp = ('.' in literal || ':' in literal) && literal.all { it.isDigit() || it in "abcdefABCDEF.:" }
    return if (looksLikeIp) runCatching { InetAddress.getByName(literal) }.getOrNull() else null
}
