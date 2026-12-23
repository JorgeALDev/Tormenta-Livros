package br.com.tormenta.companion.browser

import br.com.tormenta.companion.domain.model.Book
import me.friwi.jcefmaven.CefAppBuilder
import org.cef.CefApp
import org.cef.CefClient
import org.cef.browser.CefBrowser
import org.cef.browser.CefFrame
import org.cef.handler.CefDisplayHandlerAdapter
import org.cef.handler.CefLifeSpanHandlerAdapter
import org.cef.handler.CefLoadHandlerAdapter
import org.cef.handler.CefRequestHandlerAdapter
import org.cef.handler.CefResourceRequestHandlerAdapter
import org.cef.misc.BoolRef
import org.cef.network.CefRequest
import java.awt.BorderLayout
import java.awt.CardLayout
import java.io.File
import java.util.concurrent.atomic.AtomicReference
import javax.swing.JPanel
import javax.swing.SwingUtilities

/**
 * Adaptador da infraestrutura JCEF.
 * Uma instância CefBrowser por aba; todas ficam montadas no CardLayout
 * para preservar memória de navegação ao alternar entre elas.
 */
class BrowserManager(private val dataDirectory: File) {
    private data class RuntimeTab(
        val id: String,
        val bookId: String,
        val client: CefClient,
        val browser: CefBrowser
    )

    // Swing components are created and accessed on the AWT event-dispatch thread.
    private val cards: JPanel by lazy(LazyThreadSafetyMode.SYNCHRONIZED) {
        onEdt { JPanel(CardLayout()) }
    }
    private val tabs = linkedMapOf<String, RuntimeTab>()
    @Volatile private var cefApp: CefApp? = null

    @Volatile var onAddressChanged: ((String, String) -> Unit)? = null
    @Volatile var onNavigationBlocked: ((String, String) -> Unit)? = null
    @Volatile var onLoadFinished: ((String) -> Unit)? = null
    @Volatile var onFullscreenModeChanged: ((Boolean) -> Unit)? = null

    fun component(): JPanel = onEdt { cards }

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

    fun hasTab(id: String): Boolean = onEdt { tabs.containsKey(id) }

    fun openTab(book: Book, tabId: String, lastUrl: String = "") {
        onEdt {
            val app = checkNotNull(cefApp) { "O Chromium ainda não foi inicializado." }
            if (tabs.containsKey(tabId)) {
                activateTab(tabId)
                return@onEdt
            }

            require(book.readerUrl.isNotBlank()) { "Este item ainda não possui endereço de leitura." }
            val allowedPrefix = NavigationPolicy.allowedPrefix(book.readerUrl)
            // Sessões antigas guardam o caminho /mobile/index.html. Ao atualizar,
            // recomeçamos pela rota principal de desktop em vez de restaurar o leitor móvel.
            val safeStartUrl = if (NavigationPolicy.shouldRestoreLastUrl(lastUrl, allowedPrefix)) {
                lastUrl
            } else {
                book.readerUrl
            }

            val client = app.createClient()

            client.addRequestHandler(object : CefRequestHandlerAdapter() {
                override fun onBeforeBrowse(
                    browser: CefBrowser?,
                    frame: CefFrame?,
                    request: CefRequest?,
                    user_gesture: Boolean,
                    is_redirect: Boolean
                ): Boolean {
                    if (frame == null || !frame.isMain()) return false
                    val target = request?.getURL() ?: return false
                    val blocked = !NavigationPolicy.isInsideBook(target, allowedPrefix)
                    if (blocked) SwingUtilities.invokeLater {
                        onNavigationBlocked?.invoke(tabId, target)
                    }
                    return blocked
                }

                override fun getResourceRequestHandler(
                    browser: CefBrowser?,
                    frame: CefFrame?,
                    request: CefRequest?,
                    isNavigation: Boolean,
                    isDownload: Boolean,
                    requestInitiator: String?,
                    disableDefaultHandling: BoolRef?
                ): org.cef.handler.CefResourceRequestHandler? {
                    return object : CefResourceRequestHandlerAdapter() {
                        override fun onBeforeResourceLoad(
                            browser: CefBrowser?,
                            frame: CefFrame?,
                            request: CefRequest?
                        ): Boolean {
                            return AdCleaner.shouldBlockResource(request?.getURL().orEmpty())
                        }
                    }
                }
            })

            client.addLifeSpanHandler(object : CefLifeSpanHandlerAdapter() {
                override fun onBeforePopup(
                    browser: CefBrowser?,
                    frame: CefFrame?,
                    target_url: String?,
                    target_frame_name: String?
                ): Boolean {
                    SwingUtilities.invokeLater {
                        onNavigationBlocked?.invoke(tabId, target_url.orEmpty())
                    }
                    return true
                }
            })

            client.addLoadHandler(object : CefLoadHandlerAdapter() {
                override fun onLoadEnd(browser: CefBrowser?, frame: CefFrame?, httpStatusCode: Int) {
                    if (browser == null || frame == null || !frame.isMain()) return
                    browser.executeJavaScript(AdCleaner.cleanupScript, browser.getURL(), 0)
                    SwingUtilities.invokeLater { onLoadFinished?.invoke(tabId) }
                }
            })

            client.addDisplayHandler(object : CefDisplayHandlerAdapter() {
                override fun onAddressChange(browser: CefBrowser?, frame: CefFrame?, url: String?) {
                    if (frame == null || !frame.isMain() || url.isNullOrBlank()) return
                    SwingUtilities.invokeLater { onAddressChanged?.invoke(tabId, url) }
                }

                override fun onFullscreenModeChange(browser: CefBrowser?, fullscreen: Boolean) {
                    // A página do livro pode solicitar tela cheia (por exemplo, o botão do leitor).
                    // A janela Compose é expandida sem recriar a aba JCEF, preservando a página atual.
                    SwingUtilities.invokeLater { onFullscreenModeChanged?.invoke(fullscreen) }
                }
            })

            val browser = client.createBrowser(safeStartUrl, false, false)
            val panel = JPanel(BorderLayout()).apply {
                name = tabId
                add(browser.getUIComponent(), BorderLayout.CENTER)
            }
            tabs[tabId] = RuntimeTab(tabId, book.id, client, browser)
            cards.add(panel, tabId)
            cards.revalidate()
            cards.repaint()
            (cards.layout as CardLayout).show(cards, tabId)
        }
    }

    fun activateTab(tabId: String) = onEdt {
        if (tabs.containsKey(tabId)) {
            (cards.layout as CardLayout).show(cards, tabId)
            cards.revalidate()
            cards.repaint()
        }
    }

    fun closeTab(tabId: String) = onEdt {
        val session = tabs.remove(tabId) ?: return@onEdt
        runCatching { session.browser.close(true) }
        runCatching { session.client.dispose() }
        val panel = cards.components.firstOrNull { it.name == tabId }
        if (panel != null) cards.remove(panel)
        cards.revalidate()
        cards.repaint()
    }

    fun goBack(tabId: String) = onEdt {
        tabs[tabId]?.browser?.let { if (it.canGoBack()) it.goBack() }
    }

    fun goForward(tabId: String) = onEdt {
        tabs[tabId]?.browser?.let { if (it.canGoForward()) it.goForward() }
    }

    fun reload(tabId: String) = onEdt { tabs[tabId]?.browser?.reload() }

    fun find(tabId: String, query: String, matchCase: Boolean = false, next: Boolean = false) = onEdt {
        if (query.isNotBlank()) tabs[tabId]?.browser?.find(query, true, matchCase, next)
    }

    fun findNext(tabId: String, query: String, matchCase: Boolean = false) = onEdt {
        if (query.isNotBlank()) tabs[tabId]?.browser?.find(query, true, matchCase, true)
    }

    fun findPrevious(tabId: String, query: String, matchCase: Boolean = false) = onEdt {
        if (query.isNotBlank()) tabs[tabId]?.browser?.find(query, false, matchCase, true)
    }

    fun clearFind(tabId: String) = onEdt { tabs[tabId]?.browser?.stopFinding(true) }

    fun snapshotUrls(): Map<String, String> = onEdt {
        tabs.mapValues { (_, tab) -> tab.browser.getURL().orEmpty() }
    }

    fun shutdown() {
        onEdt {
            tabs.values.toList().forEach { tab ->
                runCatching { tab.browser.close(true) }
                runCatching { tab.client.dispose() }
            }
            tabs.clear()
            runCatching { cefApp?.dispose() }
            cefApp = null
            cards.removeAll()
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
