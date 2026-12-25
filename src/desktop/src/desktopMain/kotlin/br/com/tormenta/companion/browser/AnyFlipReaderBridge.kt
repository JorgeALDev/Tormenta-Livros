package br.com.tormenta.companion.browser

import br.com.tormenta.companion.domain.model.ReaderRuntimeSnapshot
import kotlinx.serialization.builtins.serializer
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import org.cef.CefClient
import org.cef.browser.CefBrowser
import org.cef.browser.CefFrame
import org.cef.browser.CefMessageRouter
import org.cef.callback.CefQueryCallback
import org.cef.handler.CefMessageRouterHandlerAdapter
import java.net.URI
import java.util.concurrent.ConcurrentHashMap

/** Ponte assíncrona entre os frames AnyFlip e o código Kotlin. */
class AnyFlipReaderBridge(
    private val tabId: String,
    private val bookId: String,
    private val onSnapshot: (ReaderRuntimeSnapshot) -> Unit
) {
    private data class FrameState(
        val id: String,
        val isMain: Boolean,
        val url: String,
        val signature: String,
        val commands: Set<String>,
        val toolbarDiagnostics: List<String>,
        val currentPage: Int?,
        val totalPages: Int?,
        val pageLabel: String,
        val textSelectionEnabled: Boolean,
        val accessibleFrameCount: Int
    )

    private val json = Json { ignoreUnknownKeys = true }
    private val frameStates = ConcurrentHashMap<String, FrameState>()
    @Volatile private var active = true

    fun attach(client: CefClient): CefMessageRouter {
        val config = CefMessageRouter.CefMessageRouterConfig("tlQuery", "tlQueryCancel")
        val router = CefMessageRouter.create(config)
        router.addHandler(object : CefMessageRouterHandlerAdapter() {
            override fun onQuery(
                browser: CefBrowser,
                frame: CefFrame,
                queryId: Long,
                request: String,
                persistent: Boolean,
                callback: CefQueryCallback
            ): Boolean {
                val requestObject = runCatching { json.parseToJsonElement(request).jsonObject }.getOrNull()
                    ?: return false
                val messageType = runCatching { requestObject["type"]?.jsonPrimitive?.content }.getOrNull()
                val payload = runCatching { requestObject["payload"]?.jsonObject }.getOrNull()
                    ?: return false

                fun content(key: String): String? = runCatching {
                    payload[key]?.jsonPrimitive?.content
                }.getOrNull()

                when (messageType) {
                    "state" -> {
                        val commands = runCatching {
                            payload["availableCommands"]?.jsonArray
                                ?.mapNotNull { element -> runCatching { element.jsonPrimitive.content }.getOrNull() }
                                ?.toSet()
                        }.getOrNull().orEmpty()
                        val diagnostics = runCatching {
                            payload["toolbarDiagnostics"]?.jsonArray
                                ?.mapNotNull { element -> runCatching { element.jsonPrimitive.content }.getOrNull() }
                        }.getOrNull().orEmpty()
                        val frameId = frame.identifier
                        frameStates[frameId] = FrameState(
                            id = frameId,
                            isMain = frame.isMain,
                            url = frame.url.orEmpty().ifBlank { content("frameUrl").orEmpty() },
                            signature = content("frameSignature").orEmpty(),
                            commands = commands,
                            toolbarDiagnostics = diagnostics,
                            currentPage = content("currentPage")?.toIntOrNull(),
                            totalPages = content("totalPages")?.toIntOrNull(),
                            pageLabel = content("pageLabel").orEmpty(),
                            textSelectionEnabled = content("textSelectionEnabled")?.toBooleanStrictOrNull() ?: false,
                            accessibleFrameCount = content("frameCount")?.toIntOrNull() ?: 1
                        )
                        publishMergedSnapshot()
                        callback.success("received")
                        return true
                    }
                    "restoreResult" -> {
                        val requestedPage = content("requestedPage") ?: "?"
                        val success = content("success") ?: "false"
                        val currentPage = content("currentPage") ?: "?"
                        val pageLabel = content("pageLabel").orEmpty()
                        println("[Tormenta Livros / AnyFlip] ${bookId}: ir à página $requestedPage " +
                            if (success.toBooleanStrictOrNull() == true) "confirmado ($pageLabel)" else "não confirmado; página atual=$currentPage")
                        callback.success("received")
                        return true
                    }
                    "adDiagnostics" -> {
                        val url = content("url").orEmpty()
                        val viewport = runCatching {
                            payload["viewport"]?.jsonArray?.joinToString(prefix = "[", postfix = "]") { it.toString() }
                        }.getOrNull().orEmpty()
                        val candidates = runCatching { payload["candidates"]?.jsonArray }.getOrNull().orEmpty()
                        println("[Tormenta Livros / AnyFlip / anúncios] livro=$bookId url=$url viewport=$viewport candidatos=${candidates.size}")
                        candidates.forEachIndexed { index, candidate ->
                            println("[Tormenta Livros / AnyFlip / anúncios] candidato ${index + 1}: ${candidate}")
                        }
                        callback.success("received")
                        return true
                    }
                    else -> return false
                }
            }
        }, true)
        client.addMessageRouter(router)
        return router
    }

    /** Reinicia os diagnósticos e instala a ponte no documento principal. */
    fun installMain(browser: CefBrowser, profile: AnyFlipReaderProfile) {
        frameStates.clear()
        val frame = browser.mainFrame ?: return
        frame.executeJavaScript(buildScript(profile) + activationScript(), frame.url, 0)
        // Alguns leitores criam iframes depois da primeira pintura.
        installCrossOriginFrames(browser, profile)
    }

    /**
     * Examina os frames reais do JCEF. O documento principal já percorre iframes
     * acessíveis por mesma origem; aqui instalamos a ponte apenas em frames AnyFlip
     * que não podem ser inspecionados pelo DOM principal.
     */
    fun installCrossOriginFrames(browser: CefBrowser, profile: AnyFlipReaderProfile) {
        val mainUrl = browser.mainFrame?.url.orEmpty()
        val mainOrigin = origin(mainUrl)
        // O JCEF pode ainda não ter criado os frames quando o navegador é inicializado.
        // Em algumas situações a API Java retorna null, apesar da assinatura não nula.
        frameIdentifiersSafely(browser).forEach { identifier ->
            val frame = runCatching { browser.getFrameByIdentifier(identifier) }.getOrNull()
                ?: return@forEach
            val isValid = runCatching { frame.isValid }.getOrDefault(false)
            if (!isValid || frame.isMain) return@forEach
            val frameUrl = runCatching { frame.url.orEmpty() }.getOrDefault("")
            if (!isAnyFlipOrigin(frameUrl)) return@forEach
            if (origin(frameUrl) == mainOrigin) return@forEach
            runCatching {
                frame.executeJavaScript(buildScript(profile) + activationScript(), frameUrl, 0)
            }
        }
    }

    /** Suspende a ponte de inspeção em abas ocultas sem fechar nem recriar o navegador. */
    fun setActive(browser: CefBrowser, isActive: Boolean) {
        active = isActive
        val script = activationScript()
        var executed = false
        // setVisibleTabs pode chamar setActive logo após createBrowser(), antes do
        // primeiro onLoadEnd. Nesse intervalo getFrameIdentifiers() pode retornar null.
        // Não encerramos a aplicação: guardamos o estado active e installMain() o
        // aplica quando o documento principal terminar de carregar.
        frameIdentifiersSafely(browser).forEach { identifier ->
            val frame = runCatching { browser.getFrameByIdentifier(identifier) }.getOrNull()
                ?: return@forEach
            val isValid = runCatching { frame.isValid }.getOrDefault(false)
            if (isValid) {
                val frameUrl = runCatching { frame.url.orEmpty() }.getOrDefault("")
                val didExecute = runCatching {
                    frame.executeJavaScript(script, frameUrl, 0)
                }.isSuccess
                if (didExecute) executed = true
            }
        }
        if (!executed) {
            val mainFrame = runCatching { browser.mainFrame }.getOrNull()
            mainFrame?.let { frame ->
                val isValid = runCatching { frame.isValid }.getOrDefault(false)
                if (isValid) {
                    val frameUrl = runCatching { frame.url.orEmpty() }.getOrDefault("")
                    runCatching { frame.executeJavaScript(script, frameUrl, 0) }
                }
            }
        }
    }

    /**
     * Solicita a navegação até a página anotada no frame que realmente expõe o controle
     * do AnyFlip. O JavaScript faz tentativas curtas para aguardar a barra nativa e,
     * quando necessário, encaminha o comando a frames AnyFlip filhos.
     */
    fun restorePage(browser: CefBrowser, pageNumber: Int): Boolean {
        if (pageNumber < 1) return false
        val frame = runCatching { browser.mainFrame }.getOrNull() ?: return false
        if (!runCatching { frame.isValid }.getOrDefault(false)) return false
        val frameUrl = runCatching { frame.url.orEmpty() }.getOrDefault("")
        val script = "if(window.__tormentaReaderBridge) " +
            "window.__tormentaReaderBridge.requestRestorePage(${pageNumber});"
        return runCatching {
            frame.executeJavaScript(script, frameUrl, 0)
            true
        }.getOrDefault(false)
    }

    /** Consulta IDs de frames sem derrubar o app antes da criação do frame principal. */
    private fun frameIdentifiersSafely(browser: CefBrowser): List<String> =
        runCatching { browser.frameIdentifiers.toList() }.getOrDefault(emptyList())

    private fun publishMergedSnapshot() {
        val states = frameStates.values.sortedWith(compareByDescending<FrameState> { it.isMain }.thenBy { it.id })
        if (states.isEmpty()) return
        val mainState = states.firstOrNull { it.isMain }
        val pageState = mainState?.takeIf { it.currentPage != null || it.totalPages != null } ?: states.first()
        val commands = states.flatMapTo(linkedSetOf()) { it.commands }
        val frameSignatures = states.map { state ->
            "${if (state.isMain) "principal" else "frame"}:${state.url}:${state.signature}".take(480)
        }
        val diagnostics = states.flatMap { state -> state.toolbarDiagnostics }.distinct().take(80)
        val snapshot = ReaderRuntimeSnapshot(
            tabId = tabId,
            bookId = bookId,
            currentPage = pageState.currentPage,
            totalPages = pageState.totalPages,
            pageLabel = pageState.pageLabel,
            detectedTemplate = frameSignatures.joinToString(" || ").take(1600).ifBlank { "unknown" },
            availableCommands = commands,
            textSelectionEnabled = states.any { it.textSelectionEnabled },
            frameSignatures = frameSignatures,
            toolbarDiagnostics = diagnostics,
            auditedFrameCount = maxOf(states.size, states.maxOfOrNull { it.accessibleFrameCount } ?: 1),
            updatedAtEpochMillis = System.currentTimeMillis()
        )
        onSnapshot(snapshot)
    }

    private fun buildScript(profile: AnyFlipReaderProfile): String {
        val profileId = Json.encodeToString(String.serializer(), profile.bookId)
        val path = Json.encodeToString(String.serializer(), profile.publicationPath)
        return "window.__TL_READER_PROFILE_ID=$profileId;\n" +
            "window.__TL_READER_PROFILE_PATH=$path;\n" + loadScript()
    }

    private fun activationScript(): String =
        "if(window.__tormentaReaderBridge) window.__tormentaReaderBridge.setActive($active);"

    private fun loadScript(): String {
        val loader = Thread.currentThread().contextClassLoader ?: javaClass.classLoader
        return loader.getResourceAsStream("assets/scripts/anyflip-reader-bridge.js")
            ?.bufferedReader(Charsets.UTF_8)
            ?.use { it.readText() }
            ?: error("Script de integração AnyFlip não encontrado nos recursos do aplicativo.")
    }

    private fun origin(value: String): String = runCatching {
        val uri = URI(value)
        "${uri.scheme}://${uri.host?.lowercase().orEmpty()}${if (uri.port > 0) ":${uri.port}" else ""}"
    }.getOrDefault("")

    private fun isAnyFlipOrigin(value: String): Boolean = runCatching {
        val host = URI(value).host?.lowercase().orEmpty()
        host == "anyflip.com" || host.endsWith(".anyflip.com")
    }.getOrDefault(false)
}
