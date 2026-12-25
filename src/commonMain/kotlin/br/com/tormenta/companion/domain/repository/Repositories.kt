package br.com.tormenta.companion.domain.repository

import br.com.tormenta.companion.domain.model.*

interface BookRepository {
    fun getOfficialBooks(): List<Book>
}
interface SessionRepository {
    fun load(): SavedSession
    fun save(session: SavedSession)
}
interface SettingsRepository {
    fun load(): AppSettings
    fun save(settings: AppSettings)
}
