package br.com.tormenta.companion.domain.model

import kotlinx.serialization.Serializable

@Serializable
data class InitiativeEntry(
    val id: String,
    val name: String,
    val initiative: Int
)

@Serializable
data class TableState(
    val notes: String = "",
    val initiative: List<InitiativeEntry> = emptyList(),
    val round: Int = 1,
    val activeInitiativeId: String? = null
)
