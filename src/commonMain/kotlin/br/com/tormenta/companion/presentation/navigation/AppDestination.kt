package br.com.tormenta.companion.presentation.navigation

/** Destinos principais comuns às versões Android e Desktop. */
enum class AppDestination(
    val label: String,
    /** Chave sem dependência de plataforma para desenhar o ícone. */
    val iconKey: String,
    /** Símbolo simples usado nos componentes Material de navegação Android. */
    val iconSymbol: String
) {
    LIBRARY("Biblioteca", "library", "▦"),
    READER("Leitor", "reader", "▤"),
    SETTINGS("Configurações", "settings", "⚙")
}
