package br.com.tormenta.companion

import br.com.tormenta.companion.presentation.navigation.AppDestination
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
    var page by remember { mutableStateOf(if (tabs.isNotEmpty()) AppDestination.READER else AppDestination.LIBRARY) }
    var browserReady by remember { mutableStateOf(false) }
    var browserError by remember { mutableStateOf<String?>(null) }
    var notice by remember { mutableStateOf<String?>(null) }

    // A sessão pode ter muitas abas, mas somente uma ou duas ficam renderizadas.
    var splitView by remember { mutableStateOf(settings.restoreSession && savedSession.splitView && initialTabs.size > 1) }
    var secondaryTabId by remember {
        mutableStateOf(
            if (settings.restoreSession && splitView) savedSession.secondaryTabId?.takeIf { id ->
                initialTabs.any { it.id == id } && id != activeTabId
            }
            else null
        )
    }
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
        tabs = updated
        savedSession = SavedSession(updated, activeTabId, secondaryTabId, splitView)
        sessionRepository.save(savedSession)
    }

    DisposableEffect(browserManager) {
        browserManager.onAddressChanged = { tabId, url ->
            val updated = tabs.map { tab ->
                if (tab.id == tabId) tab.copy(lastUrl = url) else tab
            }
            tabs = updated
            savedSession = SavedSession(updated, activeTabId, secondaryTabId, splitView)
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
                    tabs = updatedTabs
                    savedSession = SavedSession(updatedTabs, activeTabId, secondaryTabId, splitView)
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
        tabs = emptyList()
        activeTabId = null
        savedSession = SavedSession()
        sessionRepository.save(savedSession)
        splitView = false
        secondaryTabId = null
        readerSnapshots = emptyMap()
        restoredPageTabs.clear()
        page = AppDestination.LIBRARY
    }

    fun createReaderSession(book: Book) {
        if (!book.hasReaderUrl) return
        val previousActive = activeTabId
        val newTab = SavedBrowserTab(
            id = UUID.randomUUID().toString(),
            bookId = book.id,
            lastUrl = book.readerUrl
        )
        if (browserReady) browserManager.registerTab(book, newTab.id, newTab.lastUrl)
        tabs = tabs + newTab
        activeTabId = newTab.id

        // Ao criar uma sessão com a divisão ativa, a sessão anterior permanece no outro painel.
        if (splitView) secondaryTabId = previousActive?.takeIf { it != newTab.id }

        sessionRepository.save(SavedSession(tabs, activeTabId, secondaryTabId, splitView))
        page = AppDestination.READER
    }

    fun openBook(book: Book) {
        if (!book.hasReaderUrl) return
        val existing = tabs.firstOrNull { it.bookId == book.id }
        if (existing != null) {
            val previousActive = activeTabId
            if (splitView && secondaryTabId == existing.id) secondaryTabId = previousActive
            activeTabId = existing.id
            page = AppDestination.READER
            sessionRepository.save(SavedSession(tabs, activeTabId, secondaryTabId, splitView))
            return
        }
        createReaderSession(book)
    }

    fun duplicateActiveBook() {
        val current = tabs.firstOrNull { it.id == activeTabId } ?: return
        val book = allBooks.firstOrNull { it.id == current.bookId } ?: return
        createReaderSession(book)
    }

    fun activateTab(tabId: String) {
        val previousActive = activeTabId
        if (splitView && secondaryTabId == tabId) {
            secondaryTabId = previousActive
        }
        activeTabId = tabId
        sessionRepository.save(SavedSession(tabs, activeTabId, secondaryTabId, splitView))
    }

    fun selectSecondaryTab(tabId: String) {
        if (tabId != activeTabId && tabs.any { it.id == tabId }) {
            secondaryTabId = tabId
            splitView = true
        }
    }

    fun toggleSplitView() {
        if (splitView) {
            splitView = false
            secondaryTabId = null
            return
        }

        val otherTab = tabs.lastOrNull { it.id != activeTabId }
        if (otherTab == null) {
            notice = "Abra outro livro para usar a leitura lado a lado."
            return
        }

        secondaryTabId = otherTab.id
        splitView = true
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
        tabs = tabs.filterNot { it.id == tabId }

        // Se um dos dois painéis for fechado, o outro passa a ser o principal.
        if (activeTabId == tabId) {
            activeTabId = secondaryTabId?.takeIf { id -> tabs.any { it.id == id } }
                ?: tabs.lastOrNull()?.id
        }
        if (secondaryTabId == tabId || secondaryTabId == activeTabId) {
            secondaryTabId = tabs.lastOrNull { it.id != activeTabId }?.id
        }
        if (tabs.size < 2 || secondaryTabId == null || secondaryTabId == activeTabId) {
            splitView = false
            secondaryTabId = null
        }

        sessionRepository.save(SavedSession(tabs, activeTabId, secondaryTabId, splitView))
        if (tabs.isEmpty()) page = AppDestination.LIBRARY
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
