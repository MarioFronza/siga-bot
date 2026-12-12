package br.com.mariofronza.sigabot.infrastructure.configuration.security

import br.com.mariofronza.sigabot.domain.user.User
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import java.security.MessageDigest
import java.time.Clock
import javax.crypto.Mac
import javax.crypto.spec.SecretKeySpec
import kotlin.io.encoding.Base64

@Serializable
data class AccessTokenClaims(val sub: String, val exp: Long, val iss: String, val roles: List<String>, val type: String)

@Serializable
private data class Header(val alg: String, val typ: String)

class JWTUtil(secret: String, private val clock: Clock = Clock.systemUTC()) {

    init {
        require(secret.toByteArray().size >= MIN_SECRET_BYTES) { "jwt.secret must have at least $MIN_SECRET_BYTES bytes" }
    }

    private val key = SecretKeySpec(secret.toByteArray(), HMAC_SHA256)

    fun generateAccessToken(user: User): String {
        val claims = AccessTokenClaims(
            sub = user.email.value,
            exp = clock.instant().epochSecond + ACCESS_TOKEN_LIFETIME_SECONDS,
            iss = ISSUER,
            roles = user.roles.map { it.name },
            type = ACCESS,
        )
        val content = "$HEADER.${encode(json.encodeToString(AccessTokenClaims.serializer(), claims).encodeToByteArray())}"
        return "$content.${encode(sign(content))}"
    }

    fun decodeAccessToken(token: String): AccessTokenClaims? {
        val parts = token.split('.')
        if (parts.size != 3) return null
        val (header, payload, signature) = parts
        val expected = sign("$header.$payload")
        val actual = runCatching { decode(signature) }.getOrNull() ?: return null
        if (!MessageDigest.isEqual(expected, actual)) return null
        return runCatching {
            check(json.decodeFromString(Header.serializer(), decode(header).decodeToString()).alg == ALGORITHM)
            json.decodeFromString(AccessTokenClaims.serializer(), decode(payload).decodeToString())
        }.getOrNull()?.takeIf { it.type == ACCESS && it.exp > clock.instant().epochSecond }
    }

    private fun sign(content: String): ByteArray =
        Mac.getInstance(HMAC_SHA256).apply { init(key) }.doFinal(content.encodeToByteArray())

    companion object {
        const val ACCESS = "access"
        const val ISSUER = "siga-bot"
        const val MIN_SECRET_BYTES = 32
        private const val ALGORITHM = "HS256"
        private const val HMAC_SHA256 = "HmacSHA256"
        private const val ACCESS_TOKEN_LIFETIME_SECONDS = 10 * 60L
        private val base64 = Base64.UrlSafe.withPadding(Base64.PaddingOption.ABSENT)
        private val json = Json { ignoreUnknownKeys = true }
        private val HEADER = encode(json.encodeToString(Header.serializer(), Header(ALGORITHM, "JWT")).encodeToByteArray())

        private fun encode(bytes: ByteArray) = base64.encode(bytes)
        private fun decode(text: String) = base64.decode(text)
    }
}
