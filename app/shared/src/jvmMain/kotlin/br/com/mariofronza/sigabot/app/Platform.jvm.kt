package br.com.mariofronza.sigabot.app

import br.com.mariofronza.sigabot.api.ApiJson
import br.com.mariofronza.sigabot.api.Session
import br.com.mariofronza.sigabot.api.TokenStore
import io.ktor.client.engine.HttpClientEngine
import io.ktor.client.engine.cio.CIO
import java.nio.file.FileSystems
import java.nio.file.Files
import java.nio.file.Path
import java.nio.file.attribute.FileAttribute
import java.nio.file.attribute.PosixFilePermissions
import java.util.Properties
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

internal actual fun httpEngine(): HttpClientEngine = CIO.create()

class FilePreferences(private val file: Path = FileTokenStore.defaultFile().resolveSibling("preferences.properties")) : DevicePreferences {
    private val values = Properties().apply { if (Files.exists(file)) Files.newBufferedReader(file).use(::load) }

    override fun get(key: String): String? = values.getProperty(key)

    override fun set(key: String, value: String?) {
        if (value == null) values.remove(key) else values.setProperty(key, value)
        Files.createDirectories(file.parent)
        Files.newBufferedWriter(file).use { values.store(it, null) }
    }
}

class FileTokenStore(private val file: Path = defaultFile()) : TokenStore {

    override suspend fun load(): Session? = withContext(Dispatchers.IO) {
        if (!Files.exists(file)) return@withContext null
        runCatching { ApiJson.decodeFromString<Session>(Files.readString(file)) }.getOrNull()
    }

    override suspend fun save(session: Session) {
        withContext(Dispatchers.IO) {
            if (!Files.exists(file.parent)) Files.createDirectories(file.parent, *permissions("rwx------"))
            if (!Files.exists(file)) Files.createFile(file, *permissions("rw-------"))
            Files.writeString(file, ApiJson.encodeToString(session))
        }
    }

    override suspend fun clear() {
        withContext(Dispatchers.IO) { Files.deleteIfExists(file) }
    }

    companion object {
        fun defaultFile(): Path {
            val config = System.getenv("XDG_CONFIG_HOME") ?: Path.of(System.getProperty("user.home"), ".config").toString()
            return Path.of(config, "siga-bot", "session.json")
        }

        private fun permissions(mode: String): Array<FileAttribute<*>> =
            if ("posix" in FileSystems.getDefault().supportedFileAttributeViews()) {
                arrayOf(PosixFilePermissions.asFileAttribute(PosixFilePermissions.fromString(mode)))
            } else {
                emptyArray()
            }
    }
}
