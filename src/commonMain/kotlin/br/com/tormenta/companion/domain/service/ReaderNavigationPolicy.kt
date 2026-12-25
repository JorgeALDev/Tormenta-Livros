package br.com.tormenta.companion.domain.service

/**
 * Política única para navegação de primeiro nível dentro de uma publicação AnyFlip.
 * Recursos e frames internos continuam livres para carregar; somente a navegação
 * que substituiria a publicação principal é limitada ao livro atualmente aberto.
 */
object ReaderNavigationPolicy {
    private const val ALLOWED_SCHEME = "https"
    private const val ALLOWED_HOST = "online.anyflip.com"

    /** Retorna o prefixo canônico da publicação ou null para URLs que não são AnyFlip válidos. */
    fun publicationPrefix(bookUrl: String): String? {
        val parsed = parse(bookUrl) ?: return null
        if (parsed.scheme != ALLOWED_SCHEME || parsed.host != ALLOWED_HOST) return null
        if (parsed.port != null && parsed.port != "443") return null

        val segments = pathSegments(parsed.path)
        if (segments.size < 2 || segments.take(2).any(::isUnsafePathSegment)) return null
        return "$ALLOWED_SCHEME://$ALLOWED_HOST/${segments[0]}/${segments[1]}/"
    }

    /** Permite somente destinos da mesma publicação, sem confundir prefixos parecidos. */
    fun isInsidePublication(destinationUrl: String, allowedPrefix: String): Boolean {
        val destination = parse(destinationUrl) ?: return false
        val allowed = parse(allowedPrefix) ?: return false
        if (destination.scheme != ALLOWED_SCHEME || destination.host != ALLOWED_HOST) return false
        if (allowed.scheme != ALLOWED_SCHEME || allowed.host != ALLOWED_HOST) return false
        if (destination.port != null && destination.port != "443") return false
        if (allowed.port != null && allowed.port != "443") return false

        val allowedSegments = pathSegments(allowed.path)
        val destinationSegments = pathSegments(destination.path)
        if (allowedSegments.size < 2 || destinationSegments.size < 2) return false
        if (allowedSegments.any(::isUnsafePathSegment)) return false
        if (destinationSegments.any(::isUnsafePathSegment)) return false
        return destinationSegments[0] == allowedSegments[0] &&
            destinationSegments[1] == allowedSegments[1]
    }

    /**
     * Decide de forma idêntica nas duas plataformas quando uma navegação precisa ser
     * interrompida. Frames automáticos podem carregar recursos e conteúdo incorporado;
     * navegação principal ou gesto do usuário para fora do livro são bloqueados.
     */
    fun shouldBlockNavigation(
        destinationUrl: String,
        allowedPrefix: String,
        isMainFrame: Boolean,
        userGesture: Boolean
    ): Boolean = !isInsidePublication(destinationUrl, allowedPrefix) &&
        (isMainFrame || userGesture)

    /** Pop-ups e novas janelas nunca fazem parte do fluxo do leitor incorporado. */
    fun allowNewWindow(): Boolean = false

    private data class ParsedUrl(
        val scheme: String,
        val host: String,
        val port: String?,
        val path: String
    )

    private fun parse(value: String): ParsedUrl? {
        val input = value.trim()
        val schemeEnd = input.indexOf("://")
        if (schemeEnd <= 0) return null
        val scheme = input.substring(0, schemeEnd).lowercase()
        val afterScheme = input.substring(schemeEnd + 3)
        val authorityEnd = afterScheme.indexOfAny(charArrayOf('/', '?', '#')).let {
            if (it < 0) afterScheme.length else it
        }
        val authority = afterScheme.substring(0, authorityEnd)
        if (authority.isBlank() || '@' in authority) return null

        val host: String
        val port: String?
        val colon = authority.lastIndexOf(':')
        if (colon >= 0) {
            host = authority.substring(0, colon).lowercase()
            port = authority.substring(colon + 1).takeIf(String::isNotBlank)
            if (port == null || port.any { !it.isDigit() }) return null
        } else {
            host = authority.lowercase()
            port = null
        }

        val remainder = afterScheme.substring(authorityEnd)
        val pathEnd = remainder.indexOfAny(charArrayOf('?', '#')).let {
            if (it < 0) remainder.length else it
        }
        val path = remainder.substring(0, pathEnd).ifBlank { "/" }
        return ParsedUrl(scheme, host, port, path)
    }

    private fun pathSegments(path: String): List<String> =
        path.split('/').filter(String::isNotBlank)

    private fun isUnsafePathSegment(segment: String): Boolean {
        val normalized = segment.lowercase()
        return normalized == "." || normalized == ".." ||
            "%2e" in normalized || "%2f" in normalized || "%5c" in normalized ||
            "%252e" in normalized || "%252f" in normalized || "%255c" in normalized ||
            '\\' in segment
    }
}
