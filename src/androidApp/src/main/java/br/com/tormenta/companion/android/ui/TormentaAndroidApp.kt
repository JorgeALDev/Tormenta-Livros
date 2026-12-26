package br.com.tormenta.companion.android.ui

import kotlinx.coroutines.withContext
import kotlinx.coroutines.Dispatchers
import br.com.tormenta.companion.ui.library.SharedLibraryScreen
import br.com.tormenta.companion.ui.reader.SharedReaderChrome
import br.com.tormenta.companion.ui.navigation.SharedAppNavigationBar
import br.com.tormenta.companion.ui.navigation.SharedAppNavigationRail
import br.com.tormenta.companion.ui.settings.SharedSettingsScreen
import br.com.tormenta.companion.domain.service.ReaderSessionReducer
import br.com.tormenta.companion.presentation.navigation.AppNavigationPolicy
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.ImageBitmap
import android.graphics.BitmapFactory
import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import android.content.Intent
import android.net.Uri
import androidx.activity.compose.BackHandler
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Surface
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.Saver
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import br.com.tormenta.companion.android.R
import br.com.tormenta.companion.android.data.AndroidReaderPersonalDataRepository
import br.com.tormenta.companion.android.data.AndroidSessionRepository
import br.com.tormenta.companion.android.data.AndroidSettingsRepository
import br.com.tormenta.companion.android.reader.AndroidReaderManager
import br.com.tormenta.companion.data.local.CatalogoInicial
import br.com.tormenta.companion.domain.model.AppSettings
import br.com.tormenta.companion.presentation.navigation.AppDestination
import br.com.tormenta.companion.domain.model.Book
import br.com.tormenta.companion.domain.model.ReaderAnnotation
import br.com.tormenta.companion.domain.model.ReaderLayoutPolicy
import br.com.tormenta.companion.domain.model.ReaderPersonalData
import br.com.tormenta.companion.domain.model.ReaderRuntimeSnapshot
import br.com.tormenta.companion.domain.model.SavedBrowserTab
import br.com.tormenta.companion.domain.model.SavedSession
import br.com.tormenta.companion.presentation.library.LibraryViewModel
import br.com.tormenta.companion.ui.theme.tormentaColorScheme
import br.com.tormenta.companion.ui.theme.tormentaTypography
import br.com.tormenta.companion.ui.components.LibraryCategoryRow
import br.com.tormenta.companion.ui.components.LibrarySearchField
import androidx.lifecycle.viewmodel.compose.viewModel
import java.util.UUID

private val AppDestinationSaver = Saver<AppDestination, String>(
    save = { it.name },
    restore = { stored -> AppDestination.valueOf(stored) }
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TormentaAndroidApp() {
    val context = LocalContext.current
    val sessionRepository = remember(context) { AndroidSessionRepository(context) }
    val settingsRepository = remember(context) { AndroidSettingsRepository(context) }
    val personalDataRepository = remember(context) { AndroidReaderPersonalDataRepository(context) }
    val officialBooks = remember { CatalogoInicial.livros }
    val bookById = remember(officialBooks) { officialBooks.associateBy { it.id } }
    val initialSettings = remember { settingsRepository.load() }
    val initialSession = remember { sessionRepository.load() }

    var settings by remember { mutableStateOf(initialSettings) }
    val restoredSession = remember {
        ReaderSessionReducer.restore(initialSession, bookById.keys, initialSettings.restoreSession)
    }
    var page by rememberSaveable(stateSaver = AppDestinationSaver) {
        mutableStateOf(AppNavigationPolicy.initialDestination(settings.restoreSession, restoredSession.tabs.size))
    }
    var tabs by remember { mutableStateOf(restoredSession.tabs) }
    var activeTabId by remember { mutableStateOf(restoredSession.activeTabId) }
    var secondaryTabId by remember { mutableStateOf(restoredSession.secondaryTabId) }
    var splitView by remember { mutableStateOf(restoredSession.splitView) }
    var focusMode by rememberSaveable { mutableStateOf(false) }
    var fullscreenMode by remember { mutableStateOf(false) }
    var notice by remember { mutableStateOf<String?>(null) }
    var personalData by remember { mutableStateOf(personalDataRepository.load()) }
    val snapshots = remember { mutableStateMapOf<String, ReaderRuntimeSnapshot>() }
    val loading = remember { mutableStateMapOf<String, Boolean>() }
    val loadProgress = remember { mutableStateMapOf<String, Int>() }
    val bridgeAvailable = remember { mutableStateMapOf<String, Boolean>() }

    fun currentSession(): SavedSession = SavedSession(tabs, activeTabId, secondaryTabId, splitView)

    fun applySession(session: SavedSession) {
        val normalized = ReaderSessionReducer.normalize(session)
        tabs = normalized.tabs
        activeTabId = normalized.activeTabId
        secondaryTabId = normalized.secondaryTabId
        splitView = normalized.splitView
    }

    fun saveSession() {
        val normalized = ReaderSessionReducer.normalize(currentSession())
        applySession(normalized)
        sessionRepository.save(normalized)
    }

    val readerManager = remember(context) {
        AndroidReaderManager(
            context = context,
            onSnapshot = { snapshot ->
                snapshots[snapshot.tabId] = snapshot
                tabs = tabs.map { tab ->
                    if (tab.id == snapshot.tabId) tab.copy(
                        lastPage = snapshot.currentPage ?: tab.lastPage,
                        lastPageLabel = snapshot.pageLabel.ifBlank { tab.lastPageLabel }
                    ) else tab
                }
                saveSession()
            },
            onAddressChanged = { tabId, url ->
                tabs = tabs.map { tab -> if (tab.id == tabId) tab.copy(lastUrl = url) else tab }
                saveSession()
            },
            onLoadingChanged = { tabId, isLoading, progress ->
                loading[tabId] = isLoading
                loadProgress[tabId] = progress
            },
            onBridgeAvailabilityChanged = { tabId, available -> bridgeAvailable[tabId] = available },
            onNavigationBlocked = { _, destination ->
                notice = if (destination.isBlank()) "A janela externa não foi aberta." else "A navegação para fora desta publicação foi bloqueada."
            }
        )
    }

    DisposableEffect(readerManager) {
        onDispose { readerManager.closeAll() }
    }

    fun persistPersonalData(data: ReaderPersonalData) {
        personalData = data
        personalDataRepository.save(data)
    }

    fun openBook(book: Book) {
        if (!book.hasReaderUrl) return
        val newTab = SavedBrowserTab(UUID.randomUUID().toString(), book.id, book.readerUrl)
        applySession(ReaderSessionReducer.openBook(currentSession(), newTab))
        page = AppDestination.READER
        saveSession()
    }

    fun duplicateActiveBook() {
        val active = tabs.firstOrNull { it.id == activeTabId } ?: return
        val duplicate = SavedBrowserTab(
            UUID.randomUUID().toString(),
            active.bookId,
            bookById[active.bookId]?.readerUrl.orEmpty()
        )
        applySession(ReaderSessionReducer.appendTab(currentSession(), duplicate))
        page = AppDestination.READER
        saveSession()
    }

    fun closeTab(tabId: String) {
        val tab = tabs.firstOrNull { it.id == tabId }
        val currentUrl = readerManager.currentUrl(tabId)
        if (tab != null) {
            val snapshot = snapshots[tabId]
            tabs = tabs.map { existing ->
                if (existing.id == tabId) existing.copy(
                    lastUrl = currentUrl?.takeIf { it.isNotBlank() } ?: existing.lastUrl,
                    lastPage = snapshot?.currentPage ?: existing.lastPage,
                    lastPageLabel = snapshot?.pageLabel?.ifBlank { existing.lastPageLabel } ?: existing.lastPageLabel
                ) else existing
            }
        }
        readerManager.close(tabId)
        snapshots.remove(tabId)
        loading.remove(tabId)
        loadProgress.remove(tabId)
        bridgeAvailable.remove(tabId)
        applySession(ReaderSessionReducer.closeTab(currentSession(), tabId))
        page = AppNavigationPolicy.afterSessionChange(page, tabs.size)
        saveSession()
    }

    fun toggleSplit() {
        val updated = ReaderSessionReducer.toggleSplit(currentSession())
        if (updated == null) {
            notice = "Abra outro livro para dividir a leitura."
            return
        }
        applySession(updated)
        saveSession()
    }

    fun saveAnnotation(text: String) {
        val snapshot = activeTabId?.let { snapshots[it] } ?: return
        val pageNumber = snapshot.currentPage ?: return
        val value = text.trim()
        if (value.isBlank()) return
        val now = System.currentTimeMillis()
        persistPersonalData(personalData.copy(annotations = personalData.annotations + ReaderAnnotation(
            id = UUID.randomUUID().toString(),
            bookId = snapshot.bookId,
            pageNumber = pageNumber,
            pageLabel = snapshot.pageLabel,
            text = value,
            createdAtEpochMillis = now,
            updatedAtEpochMillis = now
        )))
    }

    fun deleteAnnotation(id: String) {
        persistPersonalData(personalData.copy(annotations = personalData.annotations.filterNot { it.id == id }))
    }

    val activity = remember(context) { context.findActivity() }

    fun setFullscreen(enabled: Boolean) {
        val window = activity?.window ?: return
        val controller = WindowCompat.getInsetsController(window, window.decorView)
        controller.systemBarsBehavior = WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
        if (enabled) controller.hide(WindowInsetsCompat.Type.systemBars())
        else controller.show(WindowInsetsCompat.Type.systemBars())
        fullscreenMode = enabled
    }

    DisposableEffect(activity) {
        onDispose {
            activity?.window?.let { window ->
                WindowCompat.getInsetsController(window, window.decorView).show(WindowInsetsCompat.Type.systemBars())
            }
        }
    }

    BackHandler(enabled = page == AppDestination.READER) {
        when {
            fullscreenMode -> setFullscreen(false)
            focusMode -> focusMode = false
            else -> page = AppDestination.LIBRARY
        }
    }

    MaterialTheme(
        colorScheme = tormentaColorScheme(settings.darkTheme),
        typography = tormentaTypography()
    ) {
        BoxWithConstraints(Modifier.fillMaxSize()) {
            val expandedLayout = ReaderLayoutPolicy.usesNavigationRail(maxWidth.value)
            Scaffold(
                containerColor = MaterialTheme.colorScheme.background,
                contentColor = MaterialTheme.colorScheme.onBackground,
                bottomBar = {
                    if (!expandedLayout && page != AppDestination.READER) {
                        SharedAppNavigationBar(
                            current = page,
                            onSelect = { page = it },
                            onReaderSelected = {
                                if (AppNavigationPolicy.canOpenReader(tabs.size)) page = AppDestination.READER
                                else notice = "Abra um livro na biblioteca primeiro."
                            }
                        )
                    }
                }
            ) { innerPadding ->
                Row(Modifier.fillMaxSize().padding(innerPadding)) {
                    if (expandedLayout && page != AppDestination.READER) {
                        SharedAppNavigationRail(
                            current = page,
                            onSelect = { page = it },
                            onReaderSelected = {
                                if (AppNavigationPolicy.canOpenReader(tabs.size)) page = AppDestination.READER
                                else notice = "Abra um livro na biblioteca primeiro."
                            }
                        )
                    }
                    Box(Modifier.weight(1f).fillMaxSize()) {
                        when (page) {
                            AppDestination.LIBRARY -> AndroidLibraryScreen(
                                books = officialBooks,
                                modifier = Modifier.fillMaxSize(),
                                onOpen = ::openBook,
                                onOfficialPage = { address ->
                                    runCatching { context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(address))) }
                                        .onFailure { notice = "Não foi possível abrir a página da editora." }
                                },
                                onOfficialCatalogue = {
                                    runCatching {
                                        context.startActivity(
                                            Intent(
                                                Intent.ACTION_VIEW,
                                                Uri.parse("https://jamboeditora.com.br/produto-tag/tormenta20/")
                                            )
                                        )
                                    }.onFailure { notice = "Não foi possível abrir o catálogo oficial." }
                                }
                            )
                            AppDestination.READER -> AndroidReaderScreen(
                                tabs = tabs,
                                books = bookById,
                                activeTabId = activeTabId,
                                secondaryTabId = secondaryTabId,
                                splitView = splitView,
                                focusMode = focusMode,
                                fullscreenMode = fullscreenMode,
                                snapshots = snapshots,
                                readerManager = readerManager,
                                loading = loading,
                                loadProgress = loadProgress,
                                bridgeAvailable = bridgeAvailable,
                                annotations = personalData.annotations,
                                notice = notice,
                                onDismissNotice = { notice = null },
                                modifier = Modifier.fillMaxSize(),
                                onActivateTab = { id ->
                                    applySession(ReaderSessionReducer.activateTab(currentSession(), id))
                                    saveSession()
                                },
                                onCloseTab = ::closeTab,
                                onOpenLibrary = { setFullscreen(false); page = AppDestination.LIBRARY },
                                onOpenSettings = { setFullscreen(false); page = AppDestination.SETTINGS },
                                onDuplicateActive = ::duplicateActiveBook,
                                onSelectSecondary = { id -> applySession(ReaderSessionReducer.selectSecondaryTab(currentSession(), id)); saveSession() },
                                onToggleSplit = ::toggleSplit,
                                onToggleFocus = { focusMode = !focusMode },
                                onToggleFullscreen = { setFullscreen(!fullscreenMode) },
                                onSaveAnnotation = ::saveAnnotation,
                                onDeleteAnnotation = ::deleteAnnotation
                            )
                            AppDestination.SETTINGS -> SharedSettingsScreen(
                                settings = settings,
                                modifier = Modifier.fillMaxSize(),
                                onSave = {
                                    settings = it
                                    settingsRepository.save(it)
                                },
                                onClearSession = {
                                    readerManager.closeAll()
                                    applySession(ReaderSessionReducer.clear())
                                    snapshots.clear()
                                    loading.clear()
                                    loadProgress.clear()
                                    bridgeAvailable.clear()
                                    saveSession()
                                    page = AppDestination.LIBRARY
                                }
                            )
                        }
                    }
                }
            }
        }

        if (notice != null && page != AppDestination.READER) {
            AlertDialog(
                onDismissRequest = { notice = null },
                title = { Text("Tormenta Livros") },
                text = { Text(notice.orEmpty()) },
                confirmButton = { TextButton(onClick = { notice = null }) { Text("Fechar") } }
            )
        }
    }
}

@Composable
private fun AndroidToolButton(label: String, glyph: String, onClick: () -> Unit) {
    IconButton(onClick = onClick, modifier = Modifier.semantics { contentDescription = label }) {
        Text(glyph, fontSize = 22.sp)
    }
}


private tailrec fun Context.findActivity(): Activity? = when (this) {
    is Activity -> this
    is ContextWrapper -> baseContext.findActivity()
    else -> null
}

private suspend fun loadAndroidLibraryImage(context: Context, path: String): ImageBitmap? =
    withContext(Dispatchers.IO) {
        runCatching {
            context.assets.open(path).use { stream ->
                BitmapFactory.decodeStream(stream)?.asImageBitmap()
            }
        }.getOrNull()
    }

@Composable
private fun AndroidLibraryScreen(
    books: List<Book>,
    modifier: Modifier = Modifier,
    onOpen: (Book) -> Unit,
    onOfficialPage: (String) -> Unit,
    onOfficialCatalogue: () -> Unit
) {
    val context = LocalContext.current
    SharedLibraryScreen(
        books = books,
        onOpenBook = onOpen,
        onOpenOfficialCatalogue = onOfficialCatalogue,
        onOpenOfficialPage = onOfficialPage,
        loadImage = { path -> loadAndroidLibraryImage(context, path) },
        modifier = modifier,
        editorialFontFamily = FontFamily.Serif
    )
}
@Composable
private fun AndroidReaderScreen(
    tabs: List<SavedBrowserTab>,
    books: Map<String, Book>,
    activeTabId: String?,
    secondaryTabId: String?,
    splitView: Boolean,
    focusMode: Boolean,
    fullscreenMode: Boolean,
    snapshots: Map<String, ReaderRuntimeSnapshot>,
    readerManager: AndroidReaderManager,
    loading: Map<String, Boolean>,
    loadProgress: Map<String, Int>,
    bridgeAvailable: Map<String, Boolean>,
    annotations: List<ReaderAnnotation>,
    notice: String?,
    onDismissNotice: () -> Unit,
    modifier: Modifier = Modifier,
    onActivateTab: (String) -> Unit,
    onCloseTab: (String) -> Unit,
    onOpenLibrary: () -> Unit,
    onOpenSettings: () -> Unit,
    onDuplicateActive: () -> Unit,
    onSelectSecondary: (String) -> Unit,
    onToggleSplit: () -> Unit,
    onToggleFocus: () -> Unit,
    onToggleFullscreen: () -> Unit,
    onSaveAnnotation: (String) -> Unit,
    onDeleteAnnotation: (String) -> Unit
) {
    val book = tabs.firstOrNull { it.id == activeTabId }?.let { books[it.bookId] }
    val snapshot = activeTabId?.let { snapshots[it] }

    BoxWithConstraints(modifier.fillMaxSize()) {
        val availableWidth = this.maxWidth
        val availableHeight = this.maxHeight
        val splitAllowed = ReaderLayoutPolicy.supportsSplitView(availableWidth.value, availableHeight.value)
        // A barra compacta deve entrar antes de os três comandos disputarem espaço
        // em telefones comuns (largura útil típica entre 360 e 430 dp).
        val compactReaderMode = availableWidth < 600.dp
        Column(Modifier.fillMaxSize()) {
            SharedReaderChrome(
                books = books.values.toList(),
                tabs = tabs,
                activeTabId = activeTabId,
                splitView = splitView,
                splitAllowed = splitAllowed,
                secondaryTabId = secondaryTabId,
                focusMode = focusMode,
                windowModeActive = fullscreenMode,
                windowModeActiveLabel = "Sair da tela cheia",
                windowModeInactiveLabel = "Tela cheia",
                snapshot = snapshot,
                annotations = annotations,
                canRead = activeTabId != null,
                statusText = snapshot?.pageLabel?.ifBlank { "Leitor AnyFlip" } ?: "Leitor AnyFlip",
                notice = notice,
                compactMode = compactReaderMode,
                modifier = Modifier.fillMaxWidth(),
                onDismissNotice = onDismissNotice,
                onActivateTab = onActivateTab,
                onCloseTab = onCloseTab,
                onOpenLibrary = onOpenLibrary,
                onOpenSettings = onOpenSettings,
                onDuplicateActive = onDuplicateActive,
                onSelectSecondary = onSelectSecondary,
                onToggleSplit = onToggleSplit,
                onToggleFocus = onToggleFocus,
                onToggleWindowMode = onToggleFullscreen,
                onSaveAnnotation = onSaveAnnotation,
                onDeleteAnnotation = onDeleteAnnotation
            )

            if (tabs.isEmpty() || book == null || activeTabId == null) {
                Box(Modifier.weight(1f).fillMaxWidth(), contentAlignment = Alignment.Center) {
                    Text(
                        "Abra um livro na biblioteca para começar.",
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            } else {
                BoxWithConstraints(Modifier.weight(1f).fillMaxWidth()) {
                    val showSplit = splitView && splitAllowed && secondaryTabId != null
                    if (showSplit) {
                        Row(Modifier.fillMaxSize()) {
                            ReaderWebViewPane(
                                tab = tabs.first { it.id == activeTabId },
                                book = book,
                                manager = readerManager,
                                modifier = Modifier.weight(1f).fillMaxSize()
                            )
                            HorizontalDivider(modifier = Modifier.width(1.dp).fillMaxSize())
                            val secondTab = tabs.firstOrNull { it.id == secondaryTabId }
                            val secondBook = secondTab?.let { books[it.bookId] }
                            if (secondTab != null && secondBook != null) {
                                ReaderWebViewPane(
                                    secondTab,
                                    secondBook,
                                    readerManager,
                                    Modifier.weight(1f).fillMaxSize()
                                )
                            }
                        }
                    } else {
                        ReaderWebViewPane(
                            tab = tabs.first { it.id == activeTabId },
                            book = book,
                            manager = readerManager,
                            modifier = Modifier.fillMaxSize()
                        )
                    }
                }

                if (loading[activeTabId] == true) {
                    Row(
                        Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 5.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            "Carregando publicação",
                            fontSize = 11.sp,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Spacer(Modifier.weight(1f))
                        Text(
                            "${loadProgress[activeTabId] ?: 0}%",
                            fontSize = 11.sp,
                            color = MaterialTheme.colorScheme.secondary
                        )
                    }
                }
                if (bridgeAvailable[activeTabId] == false) {
                    Text(
                        "A leitura está disponível; a restauração de páginas depende de uma versão compatível do WebView.",
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 4.dp),
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        fontSize = 11.sp
                    )
                }
            }
        }
    }
}

@Composable
private fun ReaderWebViewPane(
    tab: SavedBrowserTab,
    book: Book,
    manager: AndroidReaderManager,
    modifier: Modifier
) {
    AndroidView(
        factory = { context -> manager.getOrCreate(tab, book) },
        modifier = modifier,
        onRelease = { view -> manager.detach(view) }
    )
}
