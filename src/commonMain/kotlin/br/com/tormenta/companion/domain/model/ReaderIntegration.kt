package br.com.tormenta.companion.domain.model

import kotlinx.serialization.Serializable

/** Única capacidade acionada pela ponte do aplicativo: restaurar a página salva. */
@Serializable
enum class ReaderCommand(val wireName: String) {
    GO_TO_PAGE("goToPage")
}

/** Estado detectado dentro de uma publicação AnyFlip. Não contém referências ao JCEF. */
@Serializable
data class ReaderRuntimeSnapshot(
    val tabId: String,
    val bookId: String,
    val currentPage: Int? = null,
    val totalPages: Int? = null,
    val pageLabel: String = "",
    val detectedTemplate: String = "unknown",
    val availableCommands: Set<String> = emptySet(),
    val textSelectionEnabled: Boolean = false,
    /** Assinaturas dos documentos/frames inspecionados pelo adaptador do leitor. */
    val frameSignatures: List<String> = emptyList(),
    /** Controles detectados no DOM para diagnóstico por publicação. */
    val toolbarDiagnostics: List<String> = emptyList(),
    val auditedFrameCount: Int = 1,
    val updatedAtEpochMillis: Long = 0L
) {
    val progressFraction: Float
        get() {
            val current = currentPage ?: return 0f
            val total = totalPages ?: return 0f
            if (total <= 1) return 0f
            return ((current - 1).toFloat() / (total - 1).toFloat()).coerceIn(0f, 1f)
        }

    fun supports(command: ReaderCommand): Boolean = command.wireName in availableCommands
}

/**
 * Dados legados de favoritos locais, mantidos apenas para ler perfis já existentes.
 * Novos favoritos ficam sob responsabilidade dos controles nativos do AnyFlip,
 * evitando duas implementações da mesma função no aplicativo.
 */
@Serializable
data class ReaderBookmark(
    val id: String,
    val bookId: String,
    val pageNumber: Int,
    val pageLabel: String = "",
    val createdAtEpochMillis: Long
)

/** Anotação local associada ao livro e à página consultada. */
@Serializable
data class ReaderAnnotation(
    val id: String,
    val bookId: String,
    val pageNumber: Int,
    val pageLabel: String = "",
    val text: String,
    val createdAtEpochMillis: Long,
    val updatedAtEpochMillis: Long = createdAtEpochMillis
)

@Serializable
data class ReaderPersonalData(
    val bookmarks: List<ReaderBookmark> = emptyList(),
    val annotations: List<ReaderAnnotation> = emptyList()
)
