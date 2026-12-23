package br.com.tormenta.companion

import androidx.compose.runtime.*
import androidx.compose.ui.unit.dp
import androidx.compose.ui.graphics.painter.BitmapPainter
import androidx.compose.ui.window.Window
import androidx.compose.ui.window.WindowPlacement
import androidx.compose.ui.window.application
import androidx.compose.ui.window.rememberWindowState
import br.com.tormenta.companion.browser.BrowserManager
import br.com.tormenta.companion.data.local.*
import br.com.tormenta.companion.domain.model.*
import br.com.tormenta.companion.ui.AppPage
import br.com.tormenta.companion.ui.TormentaApp
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.util.UUID
import java.awt.Desktop
import java.net.URI

fun main() = application {
    val appIcon = remember {
        AssetLoader.imageBitmap("assets/branding/tormenta-logo.png")?.let(::BitmapPainter)
    }
    val dataDirectory = remember { AppDataDirectory.resolve() }
    val bookRepository = remember { JsonBookRepository() }
    val sessionRepository = remember { JsonSessionRepository(dataDirectory) }
    val settingsRepository = remember { JsonSettingsRepository(dataDirectory) }
    val browserManager = remember { BrowserManager(dataDirectory) }

    val officialBooks = remember { bookRepository.getOfficialBooks() }
    var savedSession by remember { mutableStateOf(sessionRepository.load()) }
    var settings by remember { mutableStateOf(settingsRepository.load()) }
    val officialBookIds = remember(officialBooks) { officialBooks.mapTo(mutableSetOf()) { it.id } }
    val initialTabs = remember {
        if (settings.restoreSession) savedSession.tabs.filter { it.bookId in officialBookIds } else emptyList()
    }
    var tabs by remember { mutableStateOf(initialTabs) }
    var activeTabId by remember {
        mutableStateOf(
            if (settings.restoreSession) {
                savedSession.activeTabId?.takeIf { id -> initialTabs.any { it.id == id } } ?: initialTabs.lastOrNull()?.id
            } else null
        )
    }
    var page by remember { mutableStateOf(if (tabs.isNotEmpty()) AppPage.READER else AppPage.LIBRARY) }
    var browserReady by remember { mutableStateOf(false) }
    var browserError by remember { mutableStateOf<String?>(null) }
    var notice by remember { mutableStateOf<String?>(null) }

    val windowState = rememberWindowState(width = 1440.dp, height = 920.dp)
    var placementBeforeBookFullscreen by remember { mutableStateOf(WindowPlacement.Floating) }

    fun setBookFullscreen(fullscreen: Boolean) {
        if (fullscreen) {
            if (windowState.placement != WindowPlacement.Fullscreen) {
                placementBeforeBookFullscreen = windowState.placement
                windowState.placement = WindowPlacement.Fullscreen
            }
        } else if (windowState.placement == WindowPlacement.Fullscreen) {
            windowState.placement = if (placementBeforeBookFullscreen == WindowPlacement.Fullscreen) {
                WindowPlacement.Maximized
            } else {
                placementBeforeBookFullscreen
            }
        }
    }

    val allBooks = officialBooks

    fun persistSession() {
        val urls = runCatching { browserManager.snapshotUrls() }.getOrDefault(emptyMap())
        val updated = tabs.map { tab ->
            val current = urls[tab.id]
            if (current.isNullOrBlank()) tab else tab.copy(lastUrl = current)
        }
        tabs = updated
        savedSession = SavedSession(updated, activeTabId)
        sessionRepository.save(savedSession)
    }

    DisposableEffect(browserManager) {
        browserManager.onAddressChanged = { tabId, url ->
            val updated = tabs.map { tab ->
                if (tab.id == tabId) tab.copy(lastUrl = url) else tab
            }
            tabs = updated
            savedSession = SavedSession(updated, activeTabId)
            sessionRepository.save(savedSession)
        }
        browserManager.onNavigationBlocked = { _, destination ->
            notice = if (destination.isBlank()) {
                "Uma nova janela foi impedida para manter sua leitura organizada."
            } else {
                "Este link leva para fora do livro atual e foi bloqueado."
            }
        }
        browserManager.onFullscreenModeChanged = ::setBookFullscreen
        onDispose {
            browserManager.onAddressChanged = null
            browserManager.onNavigationBlocked = null
            browserManager.onLoadFinished = null
            browserManager.onFullscreenModeChanged = null
            persistSession()
            browserManager.shutdown()
        }
    }

    LaunchedEffect(Unit) {
        try {
            withContext(Dispatchers.IO) { browserManager.initialize() }
            browserReady = true

            tabs.toList().forEach { saved ->
                val book = allBooks.firstOrNull { it.id == saved.bookId }
                if (book != null && book.hasReaderUrl) {
                    runCatching { browserManager.openTab(book, saved.id, saved.lastUrl) }
                        .onFailure { notice = "Não foi possível reabrir ${book.title}. Verifique sua conexão." }
                }
            }
            activeTabId?.let(browserManager::activateTab)
        } catch (_: Throwable) {
            browserError = "O leitor não ficou disponível. Verifique sua conexão e tente novamente."
        }
    }


    fun openExternalPage(address: String) {
        runCatching {
            val uri = URI(address)
            require(uri.scheme == "https" || uri.scheme == "http")
            require(Desktop.isDesktopSupported())
            Desktop.getDesktop().browse(uri)
        }.onFailure {
            notice = "Não foi possível abrir a página no navegador do computador."
        }
    }


    fun clearSession() {
        tabs.map { it.id }.forEach(browserManager::closeTab)
        tabs = emptyList()
        activeTabId = null
        savedSession = SavedSession()
        sessionRepository.save(savedSession)
        page = AppPage.LIBRARY
    }

    fun openBook(book: Book) {
        if (!book.hasReaderUrl) return
        if (!browserReady) {
            notice = "O leitor está sendo preparado. Tente novamente em instantes."
            return
        }

        val existing = tabs.firstOrNull { it.bookId == book.id }
        if (existing != null) {
            activeTabId = existing.id
            browserManager.activateTab(existing.id)
            page = AppPage.READER
            sessionRepository.save(SavedSession(tabs, activeTabId))
            return
        }

        val newTab = SavedBrowserTab(
            id = UUID.randomUUID().toString(),
            bookId = book.id,
            lastUrl = book.readerUrl
        )
        tabs = tabs + newTab
        activeTabId = newTab.id
        browserManager.openTab(book, newTab.id, newTab.lastUrl)
        browserManager.activateTab(newTab.id)
        sessionRepository.save(SavedSession(tabs, activeTabId))
        page = AppPage.READER
    }

    fun activateTab(tabId: String) {
        activeTabId = tabId
        browserManager.activateTab(tabId)
        sessionRepository.save(SavedSession(tabs, activeTabId))
    }

    fun closeTab(tabId: String) {
        val currentUrl = runCatching { browserManager.snapshotUrls()[tabId] }.getOrNull()
        if (!currentUrl.isNullOrBlank()) {
            tabs = tabs.map { if (it.id == tabId) it.copy(lastUrl = currentUrl) else it }
        }
        browserManager.closeTab(tabId)
        tabs = tabs.filterNot { it.id == tabId }
        if (activeTabId == tabId) activeTabId = tabs.lastOrNull()?.id
        activeTabId?.let(browserManager::activateTab)
        sessionRepository.save(SavedSession(tabs, activeTabId))
        if (tabs.isEmpty()) page = AppPage.LIBRARY
    }


    Window(
        onCloseRequest = {
            persistSession()
            browserManager.shutdown()
            exitApplication()
        },
        title = "Tormenta Livros",
        icon = appIcon,
        state = windowState,
        resizable = true
    ) {
        TormentaApp(
            officialBooks = officialBooks,
            tabs = tabs,
            activeTabId = activeTabId,
            browserPanel = browserManager.component(),
            browserReady = browserReady,
            browserError = browserError,
            notice = notice,
            page = page,
            settings = settings,
            onPageChange = { page = it },
            onOpenBook = ::openBook,
            onActivateTab = ::activateTab,
            onCloseTab = ::closeTab,
            onBack = { activeTabId?.let(browserManager::goBack) },
            onForward = { activeTabId?.let(browserManager::goForward) },
            onReload = { activeTabId?.let(browserManager::reload) },
            onFind = { query, matchCase -> activeTabId?.let { browserManager.find(it, query, matchCase) } },
            onFindNext = { query, matchCase -> activeTabId?.let { browserManager.findNext(it, query, matchCase) } },
            onFindPrevious = { query, matchCase -> activeTabId?.let { browserManager.findPrevious(it, query, matchCase) } },
            onClearFind = { activeTabId?.let(browserManager::clearFind) },
            onToggleWindowMaximize = {
                windowState.placement = if (windowState.placement == WindowPlacement.Maximized) {
                    WindowPlacement.Floating
                } else {
                    WindowPlacement.Maximized
                }
            },
            onCloseNotice = { notice = null },
            onSaveSettings = {
                settings = it
                settingsRepository.save(it)
            },
            onOpenOfficialCatalogue = { openExternalPage("https://jamboeditora.com.br/produto-tag/tormenta20/") },
            onOpenOfficialPage = ::openExternalPage,
            onClearSession = ::clearSession
        )

    }
}
