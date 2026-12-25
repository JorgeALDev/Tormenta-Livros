package br.com.tormenta.companion.data.local

import br.com.tormenta.companion.domain.model.ReaderPersonalData
import br.com.tormenta.companion.domain.repository.ReaderPersonalDataRepository
import kotlinx.serialization.decodeFromString
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import java.io.File

/** Salva favoritos e anotações em um único arquivo pequeno por usuário. */
class JsonReaderPersonalDataRepository(directory: File) : ReaderPersonalDataRepository {
    private val file = File(directory, "reader-personal-data.json")
    private val json = Json {
        prettyPrint = true
        ignoreUnknownKeys = true
        encodeDefaults = true
    }

    override fun load(): ReaderPersonalData {
        if (!file.isFile) return ReaderPersonalData()
        return runCatching {
            json.decodeFromString<ReaderPersonalData>(file.readText(Charsets.UTF_8))
        }.getOrDefault(ReaderPersonalData())
    }

    override fun save(data: ReaderPersonalData) {
        file.parentFile?.mkdirs()
        val temporary = File(file.parentFile, file.name + ".tmp")
        temporary.writeText(json.encodeToString(data), Charsets.UTF_8)
        if (!temporary.renameTo(file)) {
            file.writeText(temporary.readText(Charsets.UTF_8), Charsets.UTF_8)
            temporary.delete()
        }
    }
}
