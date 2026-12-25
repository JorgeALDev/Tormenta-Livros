package br.com.tormenta.companion.data.local

import br.com.tormenta.companion.domain.model.*
import br.com.tormenta.companion.domain.repository.*
import kotlinx.serialization.decodeFromString
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import java.io.File

private val json = Json {
    prettyPrint = true
    ignoreUnknownKeys = true
    encodeDefaults = true
}

private inline fun <reified T> readJson(file: File, defaultValue: T): T {
    if (!file.exists()) return defaultValue
    return runCatching { json.decodeFromString<T>(file.readText(Charsets.UTF_8)) }
        .getOrElse { defaultValue }
}

private inline fun <reified T> writeJson(file: File, value: T) {
    file.parentFile?.mkdirs()
    val temporary = File(file.parentFile, file.name + ".tmp")
    temporary.writeText(json.encodeToString(value), Charsets.UTF_8)
    if (!temporary.renameTo(file)) {
        file.writeText(temporary.readText(Charsets.UTF_8), Charsets.UTF_8)
        temporary.delete()
    }
}

class JsonBookRepository : BookRepository {
    /**
     * O catálogo de leitura é somente leitura e vem do aplicativo.
     * Arquivos `books.json` de versões antigas não são mais carregados,
     * para que o usuário não consiga substituir endereços do catálogo.
     */
    override fun getOfficialBooks(): List<Book> = CatalogoInicial.livros
}

class JsonSessionRepository(private val directory: File) : SessionRepository {
    private val file = File(directory, "session.json")
    override fun load(): SavedSession = readJson(file, SavedSession())
    override fun save(session: SavedSession) = writeJson(file, session)
}

class JsonSettingsRepository(private val directory: File) : SettingsRepository {
    private val file = File(directory, "settings.json")
    override fun load(): AppSettings = readJson(file, AppSettings())
    override fun save(settings: AppSettings) = writeJson(file, settings)
}
