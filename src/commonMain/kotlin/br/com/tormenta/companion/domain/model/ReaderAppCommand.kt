package br.com.tormenta.companion.domain.model

/**
 * Comandos que pertencem ao Tormenta Livros, não ao leitor AnyFlip.
 * Busca, zoom, navegação de páginas, sumário e favoritos permanecem sob
 * responsabilidade dos controles nativos da publicação para não duplicar funções.
 */
enum class ReaderAppCommand(val label: String) {
    LIBRARY("Biblioteca"),
    DUPLICATE_SESSION("Duplicar sessão"),
    CHOOSE_SECONDARY("Segundo livro"),
    TOGGLE_SPLIT("Dividir leitura"),
    ANNOTATE_PAGE("Anotar página"),
    SHOW_ANNOTATIONS("Anotações"),
    TOGGLE_FOCUS("Modo foco"),
    TOGGLE_FULLSCREEN("Tela cheia"),
    SETTINGS("Configurações"),
    ABOUT("Sobre")
}
