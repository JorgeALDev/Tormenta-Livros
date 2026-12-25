package br.com.tormenta.companion.domain.repository

import br.com.tormenta.companion.domain.model.ReaderPersonalData

/** Persistência local de favoritos e anotações, independente da plataforma. */
interface ReaderPersonalDataRepository {
    fun load(): ReaderPersonalData
    fun save(data: ReaderPersonalData)
}
