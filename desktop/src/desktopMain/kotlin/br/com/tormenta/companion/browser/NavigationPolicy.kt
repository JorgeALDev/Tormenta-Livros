package br.com.tormenta.companion.browser

import java.net.URI

object NavigationPolicy {
    fun allowedPrefix(bookUrl: String): String {
        val uri = URI(bookUrl)
        require(uri.scheme == "https" || uri.scheme == "http") {
            "O endereço do livro precisa usar HTTP ou HTTPS."
        }
        require(!uri.host.isNullOrBlank()) { "Endereço do livro inválido." }
        val segments = uri.path.orEmpty().split('/').filter(String::isNotBlank).take(2)
        val path = if (segments.isEmpty()) "/" else "/${segments.joinToString("/")}/"
        return "${uri.scheme}://${uri.host}${if (uri.port > 0) ":${uri.port}" else ""}$path"
    }

    fun isInsideBook(url: String, allowedPrefix: String): Boolean =
        url.startsWith(allowedPrefix, ignoreCase = true)

    fun isLegacyMobileReaderRoute(url: String): Boolean = runCatching {
        URI(url).path.orEmpty().trimEnd('/').endsWith("/mobile/index.html", ignoreCase = true)
    }.getOrDefault(false)

    fun shouldRestoreLastUrl(lastUrl: String, allowedPrefix: String): Boolean =
        lastUrl.isNotBlank() &&
            isInsideBook(lastUrl, allowedPrefix) &&
            !isLegacyMobileReaderRoute(lastUrl)
}
