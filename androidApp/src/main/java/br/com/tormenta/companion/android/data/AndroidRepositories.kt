package br.com.tormenta.companion.android.data

import android.content.Context
import br.com.tormenta.companion.domain.model.AppSettings
import br.com.tormenta.companion.domain.model.ReaderPersonalData
import br.com.tormenta.companion.domain.model.SavedSession
import br.com.tormenta.companion.domain.repository.ReaderPersonalDataRepository
import br.com.tormenta.companion.domain.repository.SessionRepository
import br.com.tormenta.companion.domain.repository.SettingsRepository
import kotlinx.serialization.decodeFromString
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import java.io.File

private val appJson = Json {
    prettyPrint = true
    ignoreUnknownKeys = true
    encodeDefaults = true
}

private inline fun <reified T> readJson(file: File, fallback: T): T {
    if (!file.isFile) return fallback
    return runCatching { appJson.decodeFromString<T>(file.readText(Charsets.UTF_8)) }
        .getOrElse { fallback }
}

private inline fun <reified T> writeJson(file: File, value: T) {
    file.parentFile?.mkdirs()
    val temporary = File(file.parentFile, "${file.name}.tmp")
    temporary.writeText(appJson.encodeToString(value), Charsets.UTF_8)
    if (!temporary.renameTo(file)) {
        file.writeText(temporary.readText(Charsets.UTF_8), Charsets.UTF_8)
        temporary.delete()
    }
}

class AndroidSessionRepository(context: Context) : SessionRepository {
    private val file = File(context.filesDir, "session.json")
    override fun load(): SavedSession = readJson(file, SavedSession())
    override fun save(session: SavedSession) = writeJson(file, session)
}

class AndroidSettingsRepository(context: Context) : SettingsRepository {
    private val file = File(context.filesDir, "settings.json")
    override fun load(): AppSettings = readJson(file, AppSettings())
    override fun save(settings: AppSettings) = writeJson(file, settings)
}

class AndroidReaderPersonalDataRepository(context: Context) : ReaderPersonalDataRepository {
    private val file = File(context.filesDir, "reader-personal-data.json")
    override fun load(): ReaderPersonalData = readJson(file, ReaderPersonalData())
    override fun save(data: ReaderPersonalData) = writeJson(file, data)
}
