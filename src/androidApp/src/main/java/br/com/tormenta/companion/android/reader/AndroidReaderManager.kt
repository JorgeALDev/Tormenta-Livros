package br.com.tormenta.companion.android.reader

import android.content.Context
import android.graphics.Color
import android.net.Uri
import android.os.Build
import android.view.ViewGroup
import android.webkit.WebChromeClient
import android.webkit.WebResourceRequest
import android.webkit.WebResourceResponse
import android.webkit.WebView
import android.webkit.WebViewClient
import androidx.webkit.WebMessageCompat
import androidx.webkit.WebViewCompat
import androidx.webkit.WebViewFeature
import br.com.tormenta.companion.domain.model.Book
import br.com.tormenta.companion.domain.model.ReaderRuntimeSnapshot
import br.com.tormenta.companion.domain.service.ReaderNavigationPolicy
import br.com.tormenta.companion.domain.service.ReaderAdPolicy
import br.com.tormenta.companion.domain.model.SavedBrowserTab
import org.json.JSONArray
import org.json.JSONObject
import java.io.ByteArrayInputStream

/**
 * Gerencia uma instância WebView por sessão de leitura.
 * WebViews são apenas destacados do layout ao trocar de aba; só são destruídos quando
 * o usuário fecha a sessão ou encerra explicitamente a biblioteca.
 */
class AndroidReaderManager(
    private val context: Context,
    private val onSnapshot: (ReaderRuntimeSnapshot) -> Unit,
    private val onAddressChanged: (String, String) -> Unit,
    private val onLoadingChanged: (String, Boolean, Int) -> Unit,
    private val onBridgeAvailabilityChanged: (String, Boolean) -> Unit,
    private val onNavigationBlocked: (String, String) -> Unit
) {
    private data class ReaderSession(
        val tab: SavedBrowserTab,
        val book: Book,
        val webView: WebView,
        val allowedPathPrefix: String,
        var bridgeAvailable: Boolean,
        var restorePagePending: Boolean,
        var lastAllowedUrl: String,
        var isActive: Boolean = true
    )

    private val sessions = linkedMapOf<String, ReaderSession>()
    private val bridgeScript: String by lazy {
        context.assets.open("anyflip-reader-bridge.js").bufferedReader(Charsets.UTF_8).use { it.readText() }
    }

    @Synchronized
    fun getOrCreate(tab: SavedBrowserTab, book: Book): WebView {
        sessions[tab.id]?.let { session ->
            session.webView.onResume()
            setSessionActive(session, true)
            return session.webView
        }

        val prefix = ReaderNavigationPolicy.publicationPrefix(book.readerUrl)
            ?: error("Endereço de leitura não pertence ao leitor AnyFlip esperado.")
        val webView = WebView(context).apply {
            setBackgroundColor(Color.rgb(235, 233, 229))
            overScrollMode = WebView.OVER_SCROLL_NEVER
            settings.javaScriptEnabled = true
            settings.domStorageEnabled = true
            settings.loadsImagesAutomatically = true
            settings.javaScriptCanOpenWindowsAutomatically = false
            settings.setSupportMultipleWindows(false)
            settings.mediaPlaybackRequiresUserGesture = true
            settings.cacheMode = android.webkit.WebSettings.LOAD_DEFAULT
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                settings.safeBrowsingEnabled = true
            }
            webChromeClient = object : WebChromeClient() {
                override fun onProgressChanged(view: WebView?, newProgress: Int) {
                    onLoadingChanged(tab.id, newProgress < 100, newProgress)
                }

                override fun onCreateWindow(
                    view: WebView?,
                    isDialog: Boolean,
                    isUserGesture: Boolean,
                    resultMsg: android.os.Message?
                ): Boolean = ReaderNavigationPolicy.allowNewWindow()
            }
        }

        val bridgeSupported = installMessageBridge(webView, tab, book)
        val session = ReaderSession(
            tab = tab,
            book = book,
            webView = webView,
            allowedPathPrefix = prefix,
            bridgeAvailable = bridgeSupported,
            restorePagePending = (tab.lastPage ?: 0) > 1,
            lastAllowedUrl = tab.lastUrl.takeIf { ReaderNavigationPolicy.isInsidePublication(it, prefix) }
                ?: book.readerUrl
        )
        sessions[tab.id] = session
        onBridgeAvailabilityChanged(tab.id, bridgeSupported)

        webView.webViewClient = object : WebViewClient() {
            override fun shouldOverrideUrlLoading(view: WebView?, request: WebResourceRequest?): Boolean {
                if (request == null) return false
                val destination = request.url.toString()
                // A mesma regra de navegação é compartilhada com o JCEF do Desktop.
                val blocked = ReaderNavigationPolicy.shouldBlockNavigation(
                    destinationUrl = destination,
                    allowedPrefix = session.allowedPathPrefix,
                    isMainFrame = request.isForMainFrame,
                    userGesture = request.hasGesture()
                )
                if (blocked) {
                    onNavigationBlocked(tab.id, destination)
                    return true
                }
                return false
            }

            override fun shouldInterceptRequest(
                view: WebView?,
                request: WebResourceRequest?
            ): WebResourceResponse? {
                val resourceUrl = request?.url?.toString().orEmpty()
                if (ReaderAdPolicy.shouldBlockResource(resourceUrl)) {
                    return WebResourceResponse(
                        "text/plain",
                        "utf-8",
                        ByteArrayInputStream(ByteArray(0))
                    )
                }
                return super.shouldInterceptRequest(view, request)
            }

            override fun onPageStarted(view: WebView?, url: String?, favicon: android.graphics.Bitmap?) {
                if (!url.isNullOrBlank() && isInsidePublication(url, session.allowedPathPrefix)) {
                    session.lastAllowedUrl = url
                    onAddressChanged(tab.id, url)
                } else if (!url.isNullOrBlank()) {
                    // Defesa adicional para redirecionamentos que escapem da interceptação inicial.
                    view?.stopLoading()
                    onNavigationBlocked(tab.id, url)
                    view?.post { view.loadUrl(session.lastAllowedUrl) }
                    return
                }
                onLoadingChanged(tab.id, true, 0)
            }

            override fun onPageFinished(view: WebView?, url: String?) {
                if (url.isNullOrBlank() || !isInsidePublication(url, session.allowedPathPrefix)) return
                view?.evaluateJavascript(ReaderAdPolicy.cleanupScript, null)
                installReaderScript(session)
                onLoadingChanged(tab.id, false, 100)
            }
        }

        val startUrl = if (isInsidePublication(tab.lastUrl, prefix)) tab.lastUrl else book.readerUrl
        webView.loadUrl(startUrl)
        return webView
    }

    private fun installMessageBridge(webView: WebView, tab: SavedBrowserTab, book: Book): Boolean {
        if (!WebViewFeature.isFeatureSupported(WebViewFeature.WEB_MESSAGE_LISTENER)) return false

        WebViewCompat.addWebMessageListener(
            webView,
            "TLAndroidBridge",
            setOf("https://*.anyflip.com"),
            object : WebViewCompat.WebMessageListener {
                override fun onPostMessage(
                    view: WebView,
                    message: WebMessageCompat,
                    sourceOrigin: Uri,
                    isMainFrame: Boolean,
                    replyProxy: androidx.webkit.JavaScriptReplyProxy
                ) {
                    val host = sourceOrigin.host?.lowercase().orEmpty()
                    if (sourceOrigin.scheme != "https" || (host != "anyflip.com" && !host.endsWith(".anyflip.com"))) return
                    handleBridgeMessage(tab, book, message.data)
                }
            }
        )
        return true
    }

    private fun installReaderScript(session: ReaderSession) {
        val segments = Uri.parse(session.book.readerUrl).pathSegments.take(2)
        val path = "/${segments.joinToString("/")}/"
        val prefix = "window.__TL_READER_PROFILE_ID=${JSONObject.quote(session.book.id)};" +
            "window.__TL_READER_PROFILE_PATH=${JSONObject.quote(path)};"
        val activation = "\nif(window.__tormentaReaderBridge) window.__tormentaReaderBridge.setActive(${session.isActive});"
        session.webView.evaluateJavascript(prefix + bridgeScript + activation, null)
    }

    private fun setSessionActive(session: ReaderSession, active: Boolean) {
        if (session.isActive == active) return
        session.isActive = active
        val script = "if(window.__tormentaReaderBridge) window.__tormentaReaderBridge.setActive($active);"
        session.webView.evaluateJavascript(script, null)
    }

    private fun handleBridgeMessage(tab: SavedBrowserTab, book: Book, data: String?) {
        if (data.isNullOrBlank()) return
        runCatching {
            val root = JSONObject(data)
            val payload = root.optJSONObject("payload") ?: return
            when (root.optString("type")) {
                "restoreResult" -> {
                    val requestedPage = payload.optInt("requestedPage", -1)
                    val success = payload.optBoolean("success", false)
                    val currentPage = payload.optInt("currentPage", -1)
                    android.util.Log.i(
                        "TormentaReader",
                        "Ir à página $requestedPage: ${if (success) "confirmado" else "não confirmado"}; página atual=$currentPage"
                    )
                }
                "adDiagnostics" -> {
                    val url = payload.optString("url", "")
                    val viewport = payload.optJSONArray("viewport")?.toString().orEmpty()
                    val candidates = payload.optJSONArray("candidates") ?: JSONArray()
                    android.util.Log.i(
                        "TormentaAds",
                        "livro=${book.title}; url=$url; viewport=$viewport; candidatos=${candidates.length()}"
                    )
                    for (index in 0 until candidates.length()) {
                        android.util.Log.i("TormentaAds", "candidato ${index + 1}: ${candidates.optJSONObject(index)}")
                    }
                }
                "state" -> {
                    val commandsJson = payload.optJSONArray("availableCommands") ?: JSONArray()
                    val commands = buildSet {
                        for (index in 0 until commandsJson.length()) add(commandsJson.optString(index))
                    }
                    val snapshot = ReaderRuntimeSnapshot(
                        tabId = tab.id,
                        bookId = book.id,
                        currentPage = payload.optNullableInt("currentPage"),
                        totalPages = payload.optNullableInt("totalPages"),
                        pageLabel = payload.optString("pageLabel"),
                        detectedTemplate = payload.optString("detectedTemplate", "unknown"),
                        availableCommands = commands,
                        textSelectionEnabled = payload.optBoolean("textSelectionEnabled", false),
                        updatedAtEpochMillis = System.currentTimeMillis()
                    )
                    onSnapshot(snapshot)
                    val session = sessions[tab.id]
                    if (session != null && session.restorePagePending && snapshot.currentPage != null) {
                        session.restorePagePending = false
                        val savedPage = tab.lastPage
                        if (savedPage != null && savedPage > 1 && savedPage != snapshot.currentPage) {
                            restorePage(tab.id, savedPage)
                        }
                    }
                }

            }
        }.onFailure { error ->
            android.util.Log.w("TormentaReader", "Não foi possível interpretar uma mensagem da ponte JavaScript.", error)
        }
    }

    /** Restaura a página salva sem substituir os controles nativos do AnyFlip. */
    fun restorePage(tabId: String, pageNumber: Int) {
        if (pageNumber < 1) return
        val session = sessions[tabId] ?: return
        session.webView.evaluateJavascript(
            "if(window.__tormentaReaderBridge){window.__tormentaReaderBridge.requestRestorePage($pageNumber);}",
            null
        )
    }

    fun currentUrl(tabId: String): String? = sessions[tabId]?.webView?.url

    fun detach(webView: WebView) {
        sessions.values.firstOrNull { it.webView === webView }?.let { session ->
            setSessionActive(session, false)
            webView.onPause()
        }
        (webView.parent as? ViewGroup)?.removeView(webView)
    }

    @Synchronized
    fun close(tabId: String) {
        val session = sessions.remove(tabId) ?: return
        runCatching {
            session.webView.stopLoading()
            session.webView.webChromeClient = null
            session.webView.webViewClient = WebViewClient()
            detach(session.webView)
            session.webView.removeAllViews()
            session.webView.destroy()
        }.onFailure { error ->
            android.util.Log.w("TormentaReader", "Falha ao encerrar a WebView da sessão $tabId.", error)
        }
    }

    @Synchronized
    fun closeAll() {
        sessions.keys.toList().forEach(::close)
    }

    private fun isInsidePublication(url: String, prefix: String): Boolean =
        ReaderNavigationPolicy.isInsidePublication(url, prefix)
}

private fun JSONObject.optNullableInt(key: String): Int? {
    if (!has(key) || isNull(key)) return null
    val value = opt(key)
    return when (value) {
        is Number -> value.toInt()
        else -> value?.toString()?.toIntOrNull()
    }
}
