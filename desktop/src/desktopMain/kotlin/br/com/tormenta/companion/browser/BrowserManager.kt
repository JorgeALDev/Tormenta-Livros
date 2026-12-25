package br.com.tormenta.companion.browser

import br.com.tormenta.companion.domain.model.Book
import br.com.tormenta.companion.domain.model.ReaderRuntimeSnapshot
import br.com.tormenta.companion.domain.model.ReaderLayoutPolicy
import br.com.tormenta.companion.domain.service.ReaderNavigationPolicy
import br.com.tormenta.companion.domain.service.ReaderAdPolicy
import me.friwi.jcefmaven.CefAppBuilder
import org.cef.CefApp
import org.cef.CefClient
import org.cef.browser.CefBrowser
import org.cef.browser.CefMessageRouter
import org.cef.browser.CefFrame
import org.cef.handler.CefDisplayHandlerAdapter
import org.cef.handler.CefLifeSpanHandlerAdapter
import org.cef.handler.CefLoadHandlerAdapter
import org.cef.handler.CefRequestHandlerAdapter
import org.cef.handler.CefRequestHandler
import org.cef.handler.CefResourceRequestHandler
import org.cef.handler.CefResourceRequestHandlerAdapter
import org.cef.misc.BoolRef
import org.cef.network.CefRequest
import java.awt.BorderLayout
import java.awt.Color
import java.awt.Container
import java.io.File
import java.util.concurrent.atomic.AtomicReference
import javax.swing.BorderFactory
import javax.swing.JPanel
import javax.swing.JSplitPane
import javax.swing.SwingUtilities
import javax.swing.Timer

/**
 * Gerencia uma instância de navegador por sessão de leitura.
 *
 * Uma aba que sai da área visível NÃO é fechada. Seu CefBrowser continua vivo,
 * preservando o estado JavaScript do AnyFlip, a página atual, zoom, busca e cookies.
 * O navegador só é encerrado quando o usuário fecha aquela aba ou o aplicativo.
 *
 * Há muitas abas lógicas, mas a primeira versão exibe no máximo duas ao mesmo tempo.
 */
class BrowserManager(private val dataDirectory: File) {
    private data class RuntimeTab(
        val id: String,
        val book: Book,
        var lastUrl: String,
        var client: CefClient? = null,
        var browser: CefBrowser? = null,
        var panel: JPanel? = null,
        var messageRouter: CefMessageRouter? = null,
        var readerBridge: AnyFlipReaderBridge? = null,
        var readerSnapshot: ReaderRuntimeSnapshot? = null,
        var isActive: Boolean = false,
        var rendererRecoveryWindowStartedAt: Long = 0L,
        var rendererRecoveryAttempts: Int = 0
    ) {
        val isLoaded: Boolean get() = browser != null
    }

    companion object {
        const val MAX_VISIBLE_READERS = 2
        private val READER_BACKGROUND = Color(0x15, 0x14, 0x17)
    }

    private val host: JPanel by lazy(LazyThreadSafetyMode.SYNCHRONIZED) {
        onEdt {
            JPanel(BorderLayout()).apply {
                background = READER_BACKGROUND
                isOpaque = true
            }
        }
    }

    private val tabs = linkedMapOf<String, RuntimeTab>()
    private var visibleTabIds: List<String> = emptyList()
    private var dividerProportion: Double = 0.5

    /** Filtro compartilhado: só cancela requisições de domínios publicitários conhecidos. */
    private val adResourceHandler = object : CefResourceRequestHandlerAdapter() {
        override fun onBeforeResourceLoad(
            browser: CefBrowser?,
            frame: CefFrame?,
            request: CefRequest?
        ): Boolean = ReaderAdPolicy.shouldBlockResource(request?.getURL().orEmpty())
    }

    @Volatile
    private var cefApp: CefApp? = null

    @Volatile
    var onAddressChanged: ((String, String) -> Unit)? = null

    @Volatile
    var onNavigationBlocked: ((String, String) -> Unit)? = null

    @Volatile
    var onReaderStateChanged: ((ReaderRuntimeSnapshot) -> Unit)? = null

    fun component(): JPanel = onEdt { host }

    /** Intervalo do divisor considerando a largura mínima de cada publicação. */
    private fun allowedDividerRange(split: JSplitPane): ClosedFloatingPointRange<Double> {
        val scale = runCatching {
            split.graphicsConfiguration?.defaultTransform?.scaleX ?: 1.0
        }.getOrDefault(1.0)
        val minimumPanePixels = (ReaderLayoutPolicy.MIN_SPLIT_PANE_WIDTH_DP * scale).toInt()
        // A proporção de setDividerLocation é calculada sobre a largura total do JSplitPane.
        val availableWidth = split.width.coerceAtLeast(1)
        val minimumByWidth = (minimumPanePixels.toDouble() / availableWidth).coerceAtMost(0.5)
        val minimumAllowed = ReaderLayoutPolicy.clampSplitProportion(0f).toDouble()
        val maximumAllowed = ReaderLayoutPolicy.clampSplitProportion(1f).toDouble()
        val minimum = maxOf(minimumAllowed, minimumByWidth)
        val maximum = minOf(maximumAllowed, 1.0 - minimum)
        return minimum..maximum
    }

    fun initialize() {
        if (cefApp != null) return

        val cefDirectory = File(dataDirectory, "chromium").apply { mkdirs() }
        val builder = CefAppBuilder()
        builder.setInstallDir(File(dataDirectory, "jcef"))
        builder.getCefSettings().apply {
            windowless_rendering_enabled = false
            root_cache_path = cefDirectory.absolutePath
            cache_path = File(cefDirectory, "profile").absolutePath
        }
        cefApp = builder.build()
    }

    /** Registra uma sessão sem inicializar um navegador até que ela seja visualizada. */
    fun registerTab(book: Book, tabId: String, lastUrl: String = "") = onEdt {
        val existing = tabs[tabId]
        if (existing != null) {
            existing.lastUrl = lastUrl.ifBlank { existing.lastUrl }
        } else {
            tabs[tabId] = RuntimeTab(
                id = tabId,
                book = book,
                lastUrl = lastUrl.ifBlank { book.readerUrl }
            )
        }
    }

    /**
     * Exibe uma ou duas sessões. As outras são apenas retiradas da hierarquia visual;
     * seus navegadores permanecem vivos e serão reutilizados quando voltarem à tela.
     */
    fun setVisibleTabs(requestedIds: List<String>) = onEdt {
        val desiredIds = requestedIds
            .distinct()
            .filter { tabs.containsKey(it) }
            .take(MAX_VISIBLE_READERS)

        val desiredSet = desiredIds.toSet()
        tabs.values.forEach { tab ->
            val shouldBeActive = tab.id in desiredSet
            if (tab.isActive != shouldBeActive) {
                tab.isActive = shouldBeActive
                // Além de suspender a ponte de diagnóstico, oculta o contêiner Swing
                // do navegador inativo para evitar pintura nativa fora da área visível.
                tab.panel?.isVisible = shouldBeActive
                val browser = tab.browser
                if (browser != null) {
                    if (!shouldBeActive) browser.setFocus(false)
                    tab.readerBridge?.setActive(browser, shouldBeActive)
                }
            }
        }

        host.removeAll()
        // Desanexa também sessões que ficaram dentro do JSplitPane anterior.
        // Sem isso, um split antigo pode continuar retendo painéis nativos invisíveis.
        tabs.values.forEach { tab ->
            tab.panel?.let { panel -> (panel.parent as? Container)?.remove(panel) }
        }

        desiredIds.forEach { id ->
            val tab = tabs.getValue(id)
            ensureBrowserLoaded(tab)
            tab.panel?.isVisible = true
            val browser = tab.browser ?: return@forEach
            tab.readerBridge?.setActive(browser, true)
        }
        visibleTabIds = desiredIds

        val panels = desiredIds.mapNotNull { tabs[it]?.panel }
        panels.forEach { panel ->
            (panel.parent as? Container)?.remove(panel)
        }

        when (panels.size) {
            0 -> Unit
            1 -> host.add(panels.single(), BorderLayout.CENTER)
            else -> {
                val split = JSplitPane(
                    JSplitPane.HORIZONTAL_SPLIT,
                    panels[0],
                    panels[1]
                ).apply {
                    resizeWeight = 0.5
                    isContinuousLayout = true
                    isOneTouchExpandable = false
                    dividerSize = 6
                    border = BorderFactory.createEmptyBorder()
                    background = READER_BACKGROUND
                }
                split.addPropertyChangeListener(JSplitPane.DIVIDER_LOCATION_PROPERTY) {
                    if (split.width > 0) {
                        val range = allowedDividerRange(split)
                        val requested = split.dividerLocation.toDouble() / split.width
                        val constrained = requested.coerceIn(range.start, range.endInclusive)
                        dividerProportion = constrained
                        if (kotlin.math.abs(requested - constrained) > 0.001) {
                            split.setDividerLocation(constrained)
                        }
                    }
                }
                host.add(split, BorderLayout.CENTER)
                SwingUtilities.invokeLater {
                    if (split.width > 0) {
                        val range = allowedDividerRange(split)
                        split.setDividerLocation(dividerProportion.coerceIn(range.start, range.endInclusive))
                    }
                }
            }
        }

        host.background = READER_BACKGROUND
        host.revalidate()
        host.repaint()
        panels.forEach { panel ->
            tabs.values.firstOrNull { it.panel === panel }?.let(::refreshNativeBrowserSurface)
        }
        SwingUtilities.invokeLater {
            host.doLayout()
            panels.forEach { panel ->
                panel.doLayout()
                panel.components.forEach { component ->
                    component.invalidate()
                    component.validate()
                    component.repaint()
                }
                panel.repaint()
            }
            host.repaint()
        }
    }

    /** Fecha exclusivamente a sessão solicitada pelo usuário. */
    fun closeTab(tabId: String) = onEdt {
        val wasVisible = tabId in visibleTabIds
        if (wasVisible) host.removeAll()

        val removed = tabs.remove(tabId)
        if (removed != null) disposeTab(removed)

        if (wasVisible) {
            visibleTabIds = visibleTabIds.filterNot { it == tabId }
            setVisibleTabs(visibleTabIds)
        }
    }

    /** Último endereço conhecido, inclusive para abas ainda não inicializadas. */
    fun snapshotUrls(): Map<String, String> = onEdt {
        tabs.mapValues { (_, tab) ->
            tab.browser?.getURL()?.takeIf(String::isNotBlank) ?: tab.lastUrl
        }
    }

    fun goBack(tabId: String) = onEdt {
        tabs[tabId]?.browser?.let { browser -> if (browser.canGoBack()) browser.goBack() }
    }

    fun goForward(tabId: String) = onEdt {
        tabs[tabId]?.browser?.let { browser -> if (browser.canGoForward()) browser.goForward() }
    }

    fun reload(tabId: String) = onEdt { tabs[tabId]?.browser?.reload() }

    /** Restaura a página salva na sessão sem substituir os controles nativos do AnyFlip. */
    fun restorePage(tabId: String, pageNumber: Int) = onEdt {
        val tab = tabs[tabId] ?: return@onEdt
        val browser = tab.browser ?: return@onEdt
        tab.readerBridge?.restorePage(browser, pageNumber)
    }

    fun readerSnapshot(tabId: String): ReaderRuntimeSnapshot? = onEdt {
        tabs[tabId]?.readerSnapshot
    }

    private fun ensureBrowserLoaded(tab: RuntimeTab) {
        if (tab.browser != null) return

        val app = checkNotNull(cefApp) { "O Chromium ainda não foi inicializado." }
        val allowedPrefix = NavigationPolicy.allowedPrefix(tab.book.readerUrl)
        val safeStartUrl = if (
            NavigationPolicy.shouldRestoreLastUrl(tab.lastUrl, allowedPrefix)
        ) {
            tab.lastUrl
        } else {
            tab.book.readerUrl
        }
        val minimeTestEnabled = System.getenv("TORMENTA_ANYFLIP_MINIME_TEST") == "true" ||
            System.getProperty("tormenta.anyflip.minimeStyle.test") == "true"
        val startUrl = AnyFlipReaderProfiles.applyMinimeStyleTrial(tab.book.id, safeStartUrl, minimeTestEnabled)

        val client = app.createClient()
        var lastAuditSignature = ""

        val bridge = AnyFlipReaderBridge(
            tabId = tab.id,
            bookId = tab.book.id,
            onSnapshot = { snapshot ->
                val auditSignature = snapshot.frameSignatures.joinToString("|") + snapshot.availableCommands.sorted().joinToString(",")
                if (auditSignature != lastAuditSignature) {
                    lastAuditSignature = auditSignature
                    println("[Tormenta Livros / AnyFlip] ${tab.book.title}: ${snapshot.auditedFrameCount} frame(s); comandos=${snapshot.availableCommands.sorted().joinToString(", ")}")
                    snapshot.toolbarDiagnostics.take(18).forEach { println("  [toolbar] $it") }
                }
                SwingUtilities.invokeLater {
                    tab.readerSnapshot = snapshot
                    onReaderStateChanged?.invoke(snapshot)
                }
            }
        )
        val messageRouter = bridge.attach(client)

        client.addRequestHandler(object : CefRequestHandlerAdapter() {
            override fun getResourceRequestHandler(
                browser: CefBrowser?,
                frame: CefFrame?,
                request: CefRequest?,
                isNavigation: Boolean,
                isDownload: Boolean,
                requestInitiator: String?,
                disableDefaultHandling: BoolRef?
            ): CefResourceRequestHandler? {
                val resourceUrl = request?.getURL().orEmpty()
                return if (ReaderAdPolicy.shouldBlockResource(resourceUrl)) adResourceHandler else null
            }

            override fun onRenderProcessTerminated(
                browser: CefBrowser?,
                status: CefRequestHandler.TerminationStatus?,
                errorCode: Int,
                errorString: String?
            ) {
                if (browser == null || browser !== tab.browser) return
                scheduleRendererRecovery(tab, browser, status?.name ?: "UNKNOWN", errorCode, errorString.orEmpty())
            }

            @Suppress("UNUSED_PARAMETER")
            override fun onBeforeBrowse(
                browser: CefBrowser?,
                frame: CefFrame?,
                request: CefRequest?,
                user_gesture: Boolean,
                is_redirect: Boolean
            ): Boolean {
                if (frame == null) return false
                val target = request?.getURL() ?: return false
                // A mesma regra usada pelo WebView decide quando interromper a navegação.
                val blocked = ReaderNavigationPolicy.shouldBlockNavigation(
                    destinationUrl = target,
                    allowedPrefix = allowedPrefix,
                    isMainFrame = frame.isMain(),
                    userGesture = user_gesture
                )
                if (blocked) {
                    SwingUtilities.invokeLater { onNavigationBlocked?.invoke(tab.id, target) }
                    return true
                }
                return false
            }
        })

        client.addLifeSpanHandler(object : CefLifeSpanHandlerAdapter() {
            override fun onBeforePopup(
                browser: CefBrowser?,
                frame: CefFrame?,
                target_url: String?,
                target_frame_name: String?
            ): Boolean {
                if (!ReaderNavigationPolicy.allowNewWindow()) {
                    SwingUtilities.invokeLater {
                        onNavigationBlocked?.invoke(tab.id, target_url.orEmpty())
                    }
                    return true
                }
                return false
            }
        })

        client.addLoadHandler(object : CefLoadHandlerAdapter() {
            override fun onLoadEnd(browser: CefBrowser?, frame: CefFrame?, httpStatusCode: Int) {
                if (browser == null || frame == null) return
                val frameUrl = runCatching { frame.url.orEmpty() }.getOrDefault("")
                installAdCleaner(frame, frameUrl)
                val profile = AnyFlipReaderProfiles.forBook(tab.book)
                if (frame.isMain()) {
                    bridge.installMain(browser, profile)
                    if (!tab.isActive) bridge.setActive(browser, false)
                    tab.lastUrl = browser.getURL().orEmpty().ifBlank { tab.lastUrl }
                    SwingUtilities.invokeLater {
                        bridge.installCrossOriginFrames(browser, profile)
                        if (!tab.isActive) bridge.setActive(browser, false)
                    }
                    SwingUtilities.invokeLater { onAddressChanged?.invoke(tab.id, tab.lastUrl) }
                } else {
                    // A auditoria de frames é feita pelo JCEF, sem depender da política
                    // same-origin do DOM principal. Só instalamos a ponte em frames AnyFlip.
                    bridge.installCrossOriginFrames(browser, profile)
                }
            }

            override fun onLoadError(
                browser: CefBrowser?,
                frame: CefFrame?,
                errorCode: org.cef.handler.CefLoadHandler.ErrorCode?,
                errorText: String?,
                failedUrl: String?
            ) {
                if (browser == null || frame == null || errorCode == null) return
                if (errorCode == org.cef.handler.CefLoadHandler.ErrorCode.ERR_ABORTED) return
                val frameType = if (frame.isMain()) "principal" else "secundário"
                println("[Tormenta Livros / JCEF] ${tab.book.title}: falha no frame $frameType; " +
                    "erro=$errorCode; url=${failedUrl.orEmpty()}; detalhe=${errorText.orEmpty()}")
                if (frame.isMain() && failedUrl?.let { NavigationPolicy.isInsideBook(it, allowedPrefix) } == true &&
                    errorCode != org.cef.handler.CefLoadHandler.ErrorCode.ERR_BLOCKED_BY_CLIENT) {
                    scheduleRendererRecovery(tab, browser, "MAIN_FRAME_LOAD_ERROR:$errorCode", errorCode.getCode(), errorText.orEmpty())
                }
            }
        })

        client.addDisplayHandler(object : CefDisplayHandlerAdapter() {
            override fun onAddressChange(browser: CefBrowser?, frame: CefFrame?, url: String?) {
                if (frame == null || url.isNullOrBlank() || browser == null) return
                if (!frame.isMain()) {
                    bridge.installCrossOriginFrames(browser, AnyFlipReaderProfiles.forBook(tab.book))
                    return
                }
                tab.lastUrl = url
                SwingUtilities.invokeLater { onAddressChanged?.invoke(tab.id, url) }
            }
        })

        val browser = client.createBrowser(startUrl, false, false)
        val panel = JPanel(BorderLayout()).apply {
            name = tab.id
            background = READER_BACKGROUND
            isOpaque = true
            add(browser.getUIComponent(), BorderLayout.CENTER)
        }

        tab.client = client
        tab.browser = browser
        tab.panel = panel
        tab.messageRouter = messageRouter
        tab.readerBridge = bridge
    }

    private fun installAdCleaner(frame: CefFrame, frameUrl: String) {
        if (!isAnyFlipUrl(frameUrl)) return
        runCatching { frame.executeJavaScript(ReaderAdPolicy.cleanupScript, frameUrl, 0) }
    }

    private fun isAnyFlipUrl(value: String): Boolean = runCatching {
        val host = java.net.URI(value).host?.lowercase().orEmpty()
        host == "anyflip.com" || host.endsWith(".anyflip.com")
    }.getOrDefault(false)

    /**
     * Reanexa a superfície nativa após trocar de aba/dividir a leitura.
     * O JCEF usa um componente AWT nativo; revalidate/repaint no contêiner Swing,
     * seguido de uma segunda passagem no EDT, evita manter uma superfície branca.
     */
    private fun refreshNativeBrowserSurface(tab: RuntimeTab) {
        val browser = tab.browser ?: return
        val panel = tab.panel ?: return
        val surface = browser.uiComponent
        surface.isVisible = tab.isActive
        panel.isVisible = tab.isActive
        panel.revalidate()
        panel.repaint()
        surface.invalidate()
        surface.validate()
        surface.repaint()
        SwingUtilities.invokeLater {
            if (tab.browser !== browser || tab.panel !== panel) return@invokeLater
            host.doLayout()
            panel.doLayout()
            surface.invalidate()
            surface.validate()
            surface.repaint()
            if (tab.isActive) browser.setFocus(true)
            panel.repaint()
            host.repaint()
        }
    }

    /** Recupera até duas falhas do processo Chromium por janela de um minuto. */
    private fun scheduleRendererRecovery(
        tab: RuntimeTab,
        browser: CefBrowser,
        status: String,
        errorCode: Int,
        errorText: String
    ) {
        val now = System.currentTimeMillis()
        if (now - tab.rendererRecoveryWindowStartedAt > 60_000L) {
            tab.rendererRecoveryWindowStartedAt = now
            tab.rendererRecoveryAttempts = 0
        }
        if (tab.rendererRecoveryAttempts >= 2) {
            println("[Tormenta Livros / JCEF] ${tab.book.title}: renderer falhou repetidamente; " +
                "recuperação automática suspensa. status=$status; código=$errorCode; detalhe=$errorText")
            return
        }

        tab.rendererRecoveryAttempts++
        val attempt = tab.rendererRecoveryAttempts
        val allowedPrefix = NavigationPolicy.allowedPrefix(tab.book.readerUrl)
        val reloadUrl = browser.getURL()
            ?.takeIf { NavigationPolicy.isInsideBook(it, allowedPrefix) }
            ?.ifBlank { null }
            ?: tab.lastUrl.takeIf { NavigationPolicy.isInsideBook(it, allowedPrefix) }
            ?: tab.book.readerUrl

        println("[Tormenta Livros / JCEF] ${tab.book.title}: renderer terminou ($status, $errorCode). " +
            "Tentativa automática de recuperação $attempt/2.")

        SwingUtilities.invokeLater {
            Timer(800) {
                if (tab.browser !== browser) return@Timer
                browser.loadURL(reloadUrl)
                refreshNativeBrowserSurface(tab)
            }.apply {
                isRepeats = false
                start()
            }
        }
    }

    private fun disposeTab(tab: RuntimeTab) {
        val browser = tab.browser
        if (browser != null) {
            runCatching { browser.close(true) }
            tab.panel?.let { panel ->
                (panel.parent as? Container)?.remove(panel)
                panel.removeAll()
            }
        }
        tab.messageRouter?.let { router ->
            runCatching { tab.client?.removeMessageRouter(router) }
            runCatching { router.dispose() }
        }
        runCatching { tab.client?.dispose() }
        tab.browser = null
        tab.client = null
        tab.panel = null
        tab.messageRouter = null
        tab.readerBridge = null
        tab.readerSnapshot = null
    }

    /** Limpa todas as sessões somente em uma ação explícita de limpeza/encerramento. */
    fun closeAllTabs() = onEdt {
        host.removeAll()
        tabs.values.toList().forEach(::disposeTab)
        tabs.clear()
        visibleTabIds = emptyList()
        host.revalidate()
        host.repaint()
    }

    fun shutdown() {
        onEdt {
            closeAllTabs()
            runCatching { cefApp?.dispose() }
            cefApp = null
        }
    }

    private fun <T> onEdt(block: () -> T): T {
        if (SwingUtilities.isEventDispatchThread()) return block()

        val result = AtomicReference<T>()
        val failure = AtomicReference<Throwable?>()
        SwingUtilities.invokeAndWait {
            try {
                result.set(block())
            } catch (error: Throwable) {
                failure.set(error)
            }
        }
        failure.get()?.let { throw it }
        return result.get()
    }
}
