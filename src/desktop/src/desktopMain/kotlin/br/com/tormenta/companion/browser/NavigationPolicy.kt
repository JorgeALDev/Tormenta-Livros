package br.com.tormenta.companion.browser

import br.com.tormenta.companion.domain.service.ReaderNavigationPolicy

/** Adaptador Desktop para a política de navegação compartilhada com Android. */
object NavigationPolicy {
    fun allowedPrefix(bookUrl: String): String =
        ReaderNavigationPolicy.publicationPrefix(bookUrl)
            ?: throw IllegalArgumentException("Endereço do livro não pertence a uma publicação AnyFlip válida.")

    fun isInsideBook(url: String, allowedPrefix: String): Boolean =
        ReaderNavigationPolicy.isInsidePublication(url, allowedPrefix)

    fun isLegacyMobileReaderRoute(url: String): Boolean = runCatching {
        java.net.URI(url).path.orEmpty().trimEnd('/').endsWith("/mobile/index.html", ignoreCase = true)
    }.getOrDefault(false)

    fun shouldRestoreLastUrl(lastUrl: String, allowedPrefix: String): Boolean =
        lastUrl.isNotBlank() && isInsideBook(lastUrl, allowedPrefix) && !isLegacyMobileReaderRoute(lastUrl)
}
