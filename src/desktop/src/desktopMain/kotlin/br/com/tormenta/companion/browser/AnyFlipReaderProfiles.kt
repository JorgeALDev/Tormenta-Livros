package br.com.tormenta.companion.browser

import br.com.tormenta.companion.domain.model.Book
import java.net.URI

/**
 * Identificação das publicações conhecidas. O template real é detectado em tempo de execução
 * pelo DOM, pois as URLs públicas não expõem um identificador de template estável.
 */
data class AnyFlipReaderProfile(
    val bookId: String,
    val publicationPath: String,
    val templateHint: String = "auto"
)

object AnyFlipReaderProfiles {
    private val profiles = listOf(
        AnyFlipReaderProfile("livro-base", "/jbukt/ljji/"),
        AnyFlipReaderProfile("ameacas-de-arton", "/arbyd/nccd/"),
        AnyFlipReaderProfile("atlas-de-arton", "/ntfeh/tpky/"),
        AnyFlipReaderProfile("deuses-de-arton", "/gjwhv/cfnx/"),
        AnyFlipReaderProfile("herois-de-arton", "/gjwhv/zugl/"),
        AnyFlipReaderProfile("guia-de-deuses-menores", "/gjwhv/lxau/"),
        AnyFlipReaderProfile("voz-das-mares", "/ltqmw/soyl/"),
        AnyFlipReaderProfile("guia-de-npcs", "/jdxne/tdhs/"),
        AnyFlipReaderProfile("libertacao-de-valkaria", "/yfsba/eiav/"),
        AnyFlipReaderProfile("coracao-de-rubi", "/fnvlm/zvox/")
    ).associateBy { it.bookId }

    fun registeredProfiles(): List<AnyFlipReaderProfile> = profiles.values.toList()

    /**
     * Aplica Minime Style apenas em uma execução explícita de teste e somente
     * nos dois livros de referência. O catálogo normal nunca recebe o parâmetro.
     */
    fun applyMinimeStyleTrial(bookId: String, url: String, enabled: Boolean): String {
        val trialAllowed = bookId == "livro-base" || bookId == "ameacas-de-arton"
        return runCatching {
            val fragment = url.substringAfter('#', "").takeIf(String::isNotBlank)?.let { "#$it" }.orEmpty()
            val base = url.substringBefore('#').substringBefore('?')
            val existingQuery = url.substringBefore('#').substringAfter('?', "")
            val query = existingQuery.split('&')
                .filter { it.isNotBlank() && !it.substringBefore('=').equals("alwaysMinimeStyle", ignoreCase = true) }
                .toMutableList()
            if (enabled && trialAllowed) query += "alwaysMinimeStyle=true"
            if (query.isEmpty()) base + fragment else "$base?${query.joinToString("&")}$fragment"
        }.getOrDefault(url)
    }

    fun forBook(book: Book): AnyFlipReaderProfile {
        val known = profiles[book.id]
        if (known != null) return known
        val path = runCatching { URI(book.readerUrl).path.orEmpty() }
            .getOrDefault("")
            .let { if (it.endsWith('/')) it else "$it/" }
        return AnyFlipReaderProfile(book.id, path)
    }
}
