package br.com.tormenta.companion.domain.model

import kotlinx.serialization.Serializable

@Serializable
data class AppSettings(
    val darkTheme: Boolean = true,
    val restoreSession: Boolean = true
)
