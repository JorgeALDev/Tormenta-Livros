package br.com.tormenta.companion.domain.model

import kotlinx.serialization.Serializable

@Serializable
data class SavedBrowserTab(
    val id: String,
    val bookId: String,
    val lastUrl: String = ""
)

@Serializable
data class SavedSession(
    val tabs: List<SavedBrowserTab> = emptyList(),
    val activeTabId: String? = null
)
