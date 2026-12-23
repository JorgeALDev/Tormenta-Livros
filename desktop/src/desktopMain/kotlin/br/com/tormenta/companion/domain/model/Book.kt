package br.com.tormenta.companion.domain.model

import kotlinx.serialization.Serializable

@Serializable
data class Book(
    val id: String,
    val title: String,
    val category: String,
    val description: String = "",
    val readerUrl: String = "",
    val coverLabel: String = "T20",
    val coverAsset: String = "",
    val officialPageUrl: String = "",
    val editionInfo: String = "",
    val authors: String = ""
) {
    val hasReaderUrl: Boolean get() = readerUrl.isNotBlank()
}
