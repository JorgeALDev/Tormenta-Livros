package br.com.tormenta.companion

import br.com.tormenta.companion.presentation.navigation.AppDestination
import br.com.tormenta.companion.presentation.navigation.AppNavigationPolicy
import br.com.tormenta.companion.domain.service.ReaderSessionReducer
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
import br.com.tormenta.companion.ui.TormentaApp
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.util.UUID
import java.awt.Desktop
import java.awt.KeyboardFocusManager
import java.awt.KeyEventDispatcher
import java.awt.event.KeyEvent
import java.net.URI

fun main() = application {
    val appIcon = remember { AssetLoader.imageBitmap("assets/branding/tormenta-logo.png")?.let(::BitmapPainter) }
    val dataDirectory = remember { AppDataDirectory.resolve() }
    val bookRepository = remember { JsonBookRepository() }
    val sessionRepository = remember { JsonSessionRepository(dataDirectory) }
    val settingsRepository = remember { JsonSettingsRepository(dataDirectory) }
    val readerPersonalDataRepository = remember { JsonReaderPersonalDataRepository(dataDirectory) }
    val browserManager = remember { BrowserManager(dataDirectory) }

    val officialBooks = remember { bookRepository.getOfficialBooks() }
    var savedSession by remember { mutableStateOf(sessionRepository.load()) }
    var settings by remember { mutableStateOf(settingsRepository.load()) }
    var readerPersonalData by remember { mutableStateOf(readerPersonalDataRepository.load()) }
    var readerSnapshots by remember { mutableStateOf<Map<String, ReaderRuntimeSnapshot>>(emptyMap()) }
    val officialBookIds = remember(officialBooks) { officialBooks.mapTo(mutableSetOf()) { it.id } }
    val restoredSession = remember {
        ReaderSessionReducer.restore(savedSession, officialBookIds, settings.restoreSession)
    }
    val initialTabs = restoredSession.tabs
    var tabs by remember { mutableStateOf(initialTabs) }
    var activeTabId by remember { mutableStateOf(restoredSession.activeTabId) }
    var page by remember {
        mutableStateOf(AppNavigationPolicy.initialDestination(settings.restoreSession, initialTabs.size))
    }
    var browserReady by remember { mutableStateOf(false) }
    var browserError by remember { mutableStateOf<String?>(null) }
    var notice by remember { mutableStateOf<String?>(null) }

    // A sessão pode ter muitas abas, mas somente uma ou duas ficam renderizadas.
    var splitView by remember { mutableStateOf(restoredSession.splitView) }
    var secondaryTabId by remember { mutableStateOf(restoredSession.secondaryTabId) }
    val restoredPageTabs = remember { mutableSetOf<String>() }
    var focusMode by remember { mutableStateOf(false) }

    val windowState = rememberWindowState(width = 1440.dp, height = 920.dp)
    var isWindowMaximized by remember {
        mutableStateOf(windowState.placement == WindowPlacement.Maximized)
    }
    var maximizedByAppCommand by remember { mutableStateOf(false) }

    /**
     * Usa o estado Maximized normal do Windows, não o fullscreen nativo/exclusivo.
     * Isso permite alternar para outras janelas sem prender a aplicação em uma
     * superfície de tela cheia. O Modo foco continua responsável por ocultar
     * os controles internos do leitor.
     */
    fun toggleWindowMaximize() {
        if (windowState.placement == WindowPlacement.Maximized) {
            windowState.placement = WindowPlacement.Floating
            maximizedByAppCommand = false
        } else {
            windowState.placement = WindowPlacement.Maximized
            maximizedByAppCommand = true
        }
    }

    // Mantém o rótulo do comando sincronizado com os botões nativos da janela.
    LaunchedEffect(windowState.placement) {
        isWindowMaximized = windowState.placement == WindowPlacement.Maximized
        if (windowState.placement != WindowPlacement.Maximized) {
            maximizedByAppCommand = false
        }
    }

    val visibleBrowserTabIds = if (page == AppDestination.READER) {
        buildList {
            activeTabId?.let(::add)
            if (
                splitView && ReaderLayoutPolicy.supportsSplitView(
                    windowState.size.width.value,
                    windowState.size.height.value
                )
            ) {
                secondaryTabId?.takeIf { it != activeTabId }?.let(::add)
            }
        }.take(
            minOf(
                BrowserManager.MAX_VISIBLE_READERS,
                ReaderLayoutPolicy.maxVisibleReaders(
                    windowState.size.width.value,
                    windowState.size.height.value
                )
            )
        )
    } else {
        emptyList()
    }

    // Escape e F11 são interceptados no nível AWT, inclusive com o foco dentro do JCEF.
    DisposableEffect(windowState) {
        val keyboard = KeyboardFocusManager.getCurrentKeyboardFocusManager()
        val dispatcher = KeyEventDispatcher { event ->
            if (event.id != KeyEvent.KEY_PRESSED) {
                false
            } else {
                when (event.keyCode) {
                    KeyEvent.VK_ESCAPE -> when {
                        maximizedByAppCommand && windowState.placement == WindowPlacement.Maximized -> {
                            windowState.placement = WindowPlacement.Floating
                            maximizedByAppCommand = false
                            true
                        }
                        focusMode -> {
                            focusMode = false
                            true
                        }
                        else -> false
                    }
                    KeyEvent.VK_F11 -> {
                        toggleWindowMaximize()
                        true
                    }
                    else -> false
                }
            }
        }
        keyboard.addKeyEventDispatcher(dispatcher)
        onDispose { keyboard.removeKeyEventDispatcher(dispatcher) }
    }

    val allBooks = officialBooks

    fun currentSession(): SavedSession = SavedSession(tabs, activeTabId, secondaryTabId, splitView)

    fun applySession(session: SavedSession) {
        val normalized = ReaderSessionReducer.normalize(session)
        tabs = normalized.tabs
        activeTabId = normalized.activeTabId
        secondaryTabId = normalized.secondaryTabId
        splitView = normalized.splitView
        savedSession = normalized
    }

    fun persistSession() {
        val urls = runCatching { browserManager.snapshotUrls() }.getOrDefault(emptyMap())
        val updated = tabs.map { tab ->
            val current = urls[tab.id]
            val snapshot = readerSnapshots[tab.id]
            tab.copy(
                lastUrl = current?.takeIf(String::isNotBlank) ?: tab.lastUrl,
                lastPage = snapshot?.currentPage ?: tab.lastPage,
                lastPageLabel = snapshot?.pageLabel?.ifBlank { tab.lastPageLabel } ?: tab.lastPageLabel
            )
        }
        applySession(SavedSession(updated, activeTabId, secondaryTabId, splitView))
        sessionRepository.save(savedSession)
    }

    DisposableEffect(browserManager) {
        browserManager.onAddressChanged = { tabId, url ->
            val updated = tabs.map { tab ->
                if (tab.id == tabId) tab.copy(lastUrl = url) else tab
            }
            applySession(SavedSession(updated, activeTabId, secondaryTabId, splitView))
            sessionRepository.save(savedSession)
        }
        browserManager.onNavigationBlocked = { _, destination ->
            notice = if (destination.isBlank()) {
                "Uma janela externa foi impedida para manter a leitura nesta sessão."
            } else {
                "Este link leva para fora do livro atual e foi bloqueado."
            }
        }
        browserManager.onReaderStateChanged = { snapshot ->
            readerSnapshots = readerSnapshots + (snapshot.tabId to snapshot)
            val savedTab = tabs.firstOrNull { it.id == snapshot.tabId }
            if (savedTab != null) {
                if (snapshot.tabId !in restoredPageTabs) {
                    restoredPageTabs += snapshot.tabId
                    val pageToRestore = savedTab.lastPage
                    if (pageToRestore != null && pageToRestore > 1 && snapshot.currentPage != pageToRestore) {
                        browserManager.restorePage(snapshot.tabId, pageToRestore)
                    }
                }
                val updatedTabs = tabs.map { tab ->
                    if (tab.id == snapshot.tabId) tab.copy(
                        lastPage = snapshot.currentPage ?: tab.lastPage,
                        lastPageLabel = snapshot.pageLabel.ifBlank { tab.lastPageLabel }
                    ) else tab
                }
                if (updatedTabs != tabs) {
                    applySession(SavedSession(updatedTabs, activeTabId, secondaryTabId, splitView))
                    sessionRepository.save(savedSession)
                }
            }
        }
        onDispose {
            browserManager.onAddressChanged = null
            browserManager.onNavigationBlocked = null
            browserManager.onReaderStateChanged = null
            persistSession()
            browserManager.shutdown()
        }
    }

    // O Chromium/JCEF só é iniciado quando existe ao menos um livro aberto.
    // Usar a biblioteca e as configurações não deve carregar o motor de leitura na RAM.
    LaunchedEffect(tabs.isNotEmpty()) {
        if (tabs.isNotEmpty() && !browserReady) {
            try {
                withContext(Dispatchers.IO) { browserManager.initialize() }

                browserReady = true
            } catch (_: Throwable) {
                browserError = "O leitor não ficou disponível. Verifique sua conexão e tente novamente."
            }
        }
    }

    // Registra as sessões antes de pedir ao host que as exiba. A chave usa apenas
    // os IDs, evitando recriar o layout quando uma URL é atualizada durante a leitura.
    val readerSessionKeys = remember(tabs) { tabs.map { it.id to it.bookId } }
    LaunchedEffect(browserReady, readerSessionKeys, visibleBrowserTabIds) {
        if (browserReady) {
            tabs.forEach { saved ->
                val book = allBooks.firstOrNull { it.id == saved.bookId }
                if (book != null && book.hasReaderUrl) {
                    browserManager.registerTab(book, saved.id, saved.lastUrl)
                }
            }
            browserManager.setVisibleTabs(visibleBrowserTabIds)
        }
    }


    fun saveCurrentAnnotation(text: String) {
        val content = text.trim()
        if (content.isBlank()) return
        val snapshot = activeTabId?.let(readerSnapshots::get) ?: return
        val pageNumber = snapshot.currentPage ?: return
        val now = System.currentTimeMillis()
        val annotation = ReaderAnnotation(
            id = UUID.randomUUID().toString(),
            bookId = snapshot.bookId,
            pageNumber = pageNumber,
            pageLabel = snapshot.pageLabel,
            text = content,
            createdAtEpochMillis = now,
            updatedAtEpochMillis = now
        )
        val updated = readerPersonalData.copy(annotations = readerPersonalData.annotations + annotation)
        readerPersonalData = updated
        readerPersonalDataRepository.save(updated)
    }

    fun deleteAnnotation(annotationId: String) {
        val updated = readerPersonalData.copy(
            annotations = readerPersonalData.annotations.filterNot { it.id == annotationId }
        )
        readerPersonalData = updated
        readerPersonalDataRepository.save(updated)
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
        browserManager.closeAllTabs()
        readerSnapshots = emptyMap()
        applySession(ReaderSessionReducer.clear())
        sessionRepository.save(savedSession)
        restoredPageTabs.clear()
        page = AppDestination.LIBRARY
    }

    fun createReaderSession(book: Book) {
        if (!book.hasReaderUrl) return
        val newTab = SavedBrowserTab(
            id = UUID.randomUUID().toString(),
            bookId = book.id,
            lastUrl = book.readerUrl
        )
        if (browserReady) browserManager.registerTab(book, newTab.id, newTab.lastUrl)
        applySession(ReaderSessionReducer.appendTab(currentSession(), newTab))
        sessionRepository.save(savedSession)
        page = AppDestination.READER
    }

    fun openBook(book: Book) {
        if (!book.hasReaderUrl) return
        val existingTab = tabs.firstOrNull { it.bookId == book.id }
        val newTab = SavedBrowserTab(
            id = UUID.randomUUID().toString(),
            bookId = book.id,
            lastUrl = book.readerUrl
        )
        applySession(ReaderSessionReducer.openBook(currentSession(), newTab))
        page = AppDestination.READER
        sessionRepository.save(savedSession)
        if (existingTab == null && browserReady) {
            browserManager.registerTab(book, newTab.id, newTab.lastUrl)
        }
    }

    fun duplicateActiveBook() {
        val current = tabs.firstOrNull { it.id == activeTabId } ?: return
        val book = allBooks.firstOrNull { it.id == current.bookId } ?: return
        createReaderSession(book)
    }

    fun activateTab(tabId: String) {
        applySession(ReaderSessionReducer.activateTab(currentSession(), tabId))
        sessionRepository.save(savedSession)
    }

    fun selectSecondaryTab(tabId: String) {
        applySession(ReaderSessionReducer.selectSecondaryTab(currentSession(), tabId))
        sessionRepository.save(savedSession)
    }

    fun toggleSplitView() {
        val updated = ReaderSessionReducer.toggleSplit(currentSession())
        if (updated == null) {
            notice = "Abra outro livro para usar a leitura lado a lado."
            return
        }
        applySession(updated)
        sessionRepository.save(savedSession)
    }

    fun closeTab(tabId: String) {
        val currentUrl = runCatching { browserManager.snapshotUrls()[tabId] }.getOrNull()
        val currentSnapshot = readerSnapshots[tabId]
        if (!currentUrl.isNullOrBlank() || currentSnapshot != null) {
            tabs = tabs.map { tab ->
                if (tab.id == tabId) tab.copy(
                    lastUrl = currentUrl?.takeIf(String::isNotBlank) ?: tab.lastUrl,
                    lastPage = currentSnapshot?.currentPage ?: tab.lastPage,
                    lastPageLabel = currentSnapshot?.pageLabel?.ifBlank { tab.lastPageLabel } ?: tab.lastPageLabel
                ) else tab
            }
        }

        browserManager.closeTab(tabId)
        restoredPageTabs.remove(tabId)
        readerSnapshots = readerSnapshots - tabId
        applySession(ReaderSessionReducer.closeTab(currentSession(), tabId))
        sessionRepository.save(savedSession)
        page = AppNavigationPolicy.afterSessionChange(page, tabs.size)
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
            splitView = splitView,
            secondaryTabId = secondaryTabId,
            focusMode = focusMode,
            isWindowMaximized = isWindowMaximized,
            readerSnapshot = activeTabId?.let(readerSnapshots::get),
            readerAnnotations = activeTabId?.let { id ->
                val bookId = tabs.firstOrNull { it.id == id }?.bookId
                readerPersonalData.annotations.filter { it.bookId == bookId }
            }.orEmpty(),
            onSaveCurrentAnnotation = ::saveCurrentAnnotation,
            onDeleteAnnotation = ::deleteAnnotation,
            onPageChange = { page = it },
            onOpenBook = ::openBook,
            onActivateTab = ::activateTab,
            onCloseTab = ::closeTab,
            onDuplicateActiveBook = ::duplicateActiveBook,
            onSelectSecondaryTab = ::selectSecondaryTab,
            onToggleSplitView = ::toggleSplitView,
            onToggleFocusMode = { focusMode = !focusMode },
            onToggleWindowMaximize = ::toggleWindowMaximize,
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
