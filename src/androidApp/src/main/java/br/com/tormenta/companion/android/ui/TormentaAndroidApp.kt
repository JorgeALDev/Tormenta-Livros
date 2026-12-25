package br.com.tormenta.companion.android.ui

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
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.foundation.layout.heightIn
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CenterAlignedTopAppBar
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Surface
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.collectAsState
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
import br.com.tormenta.companion.domain.model.ReaderAppCommand
import br.com.tormenta.companion.domain.model.ReaderLayoutPolicy
import br.com.tormenta.companion.domain.model.ReaderPersonalData
import br.com.tormenta.companion.domain.model.ReaderRuntimeSnapshot
import br.com.tormenta.companion.domain.model.SavedBrowserTab
import br.com.tormenta.companion.domain.model.SavedSession
import br.com.tormenta.companion.presentation.library.LibraryViewModel
import br.com.tormenta.companion.ui.theme.tormentaColorScheme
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
    var page by rememberSaveable(stateSaver = AppDestinationSaver) {
        mutableStateOf(if (settings.restoreSession && initialSession.tabs.isNotEmpty()) AppDestination.READER else AppDestination.LIBRARY)
    }
    var tabs by remember {
        mutableStateOf(
            if (initialSettings.restoreSession) initialSession.tabs.filter { it.bookId in bookById } else emptyList()
        )
    }
    var activeTabId by remember {
        mutableStateOf(initialSession.activeTabId?.takeIf { id -> tabs.any { it.id == id } } ?: tabs.lastOrNull()?.id)
    }
    var secondaryTabId by remember {
        mutableStateOf(initialSession.secondaryTabId?.takeIf { id -> tabs.any { it.id == id } && id != activeTabId })
    }
    var splitView by remember { mutableStateOf(initialSettings.restoreSession && initialSession.splitView && tabs.size > 1) }
    var focusMode by rememberSaveable { mutableStateOf(false) }
    var fullscreenMode by remember { mutableStateOf(false) }
    var notice by remember { mutableStateOf<String?>(null) }
    var personalData by remember { mutableStateOf(personalDataRepository.load()) }
    val snapshots = remember { mutableStateMapOf<String, ReaderRuntimeSnapshot>() }
    val loading = remember { mutableStateMapOf<String, Boolean>() }
    val loadProgress = remember { mutableStateMapOf<String, Int>() }
    val bridgeAvailable = remember { mutableStateMapOf<String, Boolean>() }

    fun saveSession() {
        sessionRepository.save(SavedSession(tabs, activeTabId, secondaryTabId, splitView))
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
        val existing = tabs.firstOrNull { it.bookId == book.id }
        if (existing != null) {
            val previous = activeTabId
            if (splitView && secondaryTabId == existing.id) secondaryTabId = previous
            activeTabId = existing.id
        } else {
            val previous = activeTabId
            val newTab = SavedBrowserTab(UUID.randomUUID().toString(), book.id, book.readerUrl)
            tabs = tabs + newTab
            activeTabId = newTab.id
            if (splitView) secondaryTabId = previous?.takeIf { it != newTab.id }
        }
        page = AppDestination.READER
        saveSession()
    }

    fun duplicateActiveBook() {
        val active = tabs.firstOrNull { it.id == activeTabId } ?: return
        val previous = activeTabId
        val duplicate = SavedBrowserTab(UUID.randomUUID().toString(), active.bookId, bookById[active.bookId]?.readerUrl.orEmpty())
        tabs = tabs + duplicate
        activeTabId = duplicate.id
        if (splitView) secondaryTabId = previous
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
        tabs = tabs.filterNot { it.id == tabId }
        if (activeTabId == tabId) activeTabId = secondaryTabId?.takeIf { id -> tabs.any { it.id == id } } ?: tabs.lastOrNull()?.id
        if (secondaryTabId == tabId || secondaryTabId == activeTabId) secondaryTabId = tabs.lastOrNull { it.id != activeTabId }?.id
        if (tabs.size < 2 || secondaryTabId == null || secondaryTabId == activeTabId) {
            splitView = false
            secondaryTabId = null
        }
        if (tabs.isEmpty()) page = AppDestination.LIBRARY
        saveSession()
    }

    fun toggleSplit() {
        if (splitView) {
            splitView = false
            secondaryTabId = null
        } else {
            val other = tabs.lastOrNull { it.id != activeTabId }
            if (other == null) notice = "Abra outro livro para dividir a leitura."
            else {
                secondaryTabId = other.id
                splitView = true
            }
        }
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

    MaterialTheme(colorScheme = tormentaColorScheme(settings.darkTheme)) {
        BoxWithConstraints(Modifier.fillMaxSize()) {
            val expandedLayout = ReaderLayoutPolicy.usesNavigationRail(maxWidth.value)
            Scaffold(
                topBar = {
                    if (page != AppDestination.READER) {
                        CenterAlignedTopAppBar(
                            title = {
                                Text(
                                    if (page == AppDestination.READER) "LEITURA" else "TORMENTA LIVROS",
                                    fontWeight = FontWeight.Bold,
                                    letterSpacing = 1.3.sp
                                )
                            },
                            navigationIcon = {
                                Image(
                                    painter = painterResource(R.drawable.tormenta_logo),
                                    contentDescription = "Emblema Tormenta Livros",
                                    modifier = Modifier.padding(start = 12.dp).size(38.dp)
                                )
                            }
                        )
                    }
                },
                bottomBar = {
                    if (!expandedLayout && page != AppDestination.READER) {
                        NavigationBar {
                            NavigationBarItem(
                                selected = page == AppDestination.LIBRARY,
                                onClick = { page = AppDestination.LIBRARY },
                                icon = { Text("▦", fontSize = 20.sp) },
                                label = { Text("Biblioteca") }
                            )
                            NavigationBarItem(
                                selected = page == AppDestination.READER,
                                onClick = { if (tabs.isNotEmpty()) page = AppDestination.READER else notice = "Abra um livro na biblioteca primeiro." },
                                icon = { Text("▤", fontSize = 20.sp) },
                                label = { Text("Leitor") }
                            )
                            NavigationBarItem(
                                selected = page == AppDestination.SETTINGS,
                                onClick = { page = AppDestination.SETTINGS },
                                icon = { Text("⚙", fontSize = 20.sp) },
                                label = { Text("Configurações") }
                            )
                        }
                    }
                }
            ) { innerPadding ->
                Row(Modifier.fillMaxSize().padding(innerPadding)) {
                    if (expandedLayout && page != AppDestination.READER) {
                        NavigationRail {
                            NavigationRailItem(
                                selected = page == AppDestination.LIBRARY,
                                onClick = { page = AppDestination.LIBRARY },
                                icon = { Text("▦", fontSize = 20.sp) },
                                label = { Text("Biblioteca") },
                                alwaysShowLabel = true
                            )
                            NavigationRailItem(
                                selected = page == AppDestination.READER,
                                onClick = { if (tabs.isNotEmpty()) page = AppDestination.READER else notice = "Abra um livro na biblioteca primeiro." },
                                icon = { Text("▤", fontSize = 20.sp) },
                                label = { Text("Leitor") },
                                alwaysShowLabel = true
                            )
                            NavigationRailItem(
                                selected = page == AppDestination.SETTINGS,
                                onClick = { page = AppDestination.SETTINGS },
                                icon = { Text("⚙", fontSize = 20.sp) },
                                label = { Text("Configurações") },
                                alwaysShowLabel = true
                            )
                        }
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
                                    val previous = activeTabId
                                    if (splitView && id == secondaryTabId) secondaryTabId = previous
                                    activeTabId = id
                                    saveSession()
                                },
                                onCloseTab = ::closeTab,
                                onOpenLibrary = { setFullscreen(false); page = AppDestination.LIBRARY },
                                onOpenSettings = { setFullscreen(false); page = AppDestination.SETTINGS },
                                onDuplicateActive = ::duplicateActiveBook,
                                onSelectSecondary = { secondaryTabId = it; splitView = true; saveSession() },
                                onToggleSplit = ::toggleSplit,
                                onToggleFocus = { focusMode = !focusMode },
                                onToggleFullscreen = { setFullscreen(!fullscreenMode) },
                                onSaveAnnotation = ::saveAnnotation,
                                onDeleteAnnotation = ::deleteAnnotation
                            )
                            AppDestination.SETTINGS -> AndroidSettingsScreen(
                                settings = settings,
                                modifier = Modifier.fillMaxSize(),
                                onSave = {
                                    settings = it
                                    settingsRepository.save(it)
                                },
                                onClearSession = {
                                    readerManager.closeAll()
                                    tabs = emptyList()
                                    activeTabId = null
                                    secondaryTabId = null
                                    splitView = false
                                    snapshots.clear()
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

@Composable
private fun AndroidLibraryScreen(
    books: List<Book>,
    modifier: Modifier = Modifier,
    onOpen: (Book) -> Unit,
    onOfficialPage: (String) -> Unit,
    onOfficialCatalogue: () -> Unit
) {
    val libraryViewModel: LibraryViewModel = viewModel { LibraryViewModel(books) }
    val libraryState by libraryViewModel.uiState.collectAsState()
    var details by remember { mutableStateOf<Book?>(null) }
    val categories = libraryState.categories
    val filtered = libraryState.filteredBooks

    Column(modifier.fillMaxSize().padding(horizontal = 16.dp)) {
        Spacer(Modifier.height(12.dp))
        Text("Biblioteca de Arton", style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold)
        Text("Livros e referências para consulta durante suas sessões.", color = MaterialTheme.colorScheme.onSurfaceVariant)
        Spacer(Modifier.height(14.dp))
        LibrarySearchField(
            query = libraryState.query,
            onQueryChange = libraryViewModel::changeQuery,
            modifier = Modifier.fillMaxWidth(),
            label = "Pesquisar livros",
            leadingIcon = { Text("⌕", fontSize = 22.sp) }
        )
        Spacer(Modifier.height(8.dp))
        LibraryCategoryRow(
            categories = categories,
            selectedCategory = libraryState.selectedCategory,
            onCategorySelected = libraryViewModel::selectCategory,
            modifier = Modifier.fillMaxWidth()
        )
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
            TextButton(onClick = onOfficialCatalogue) { Text("Catálogo oficial da Jambô") }
        }
        Spacer(Modifier.height(4.dp))
        if (filtered.isEmpty()) {
            Box(Modifier.weight(1f).fillMaxWidth(), contentAlignment = Alignment.Center) {
                Text(
                    "Nenhum livro encontrado. Ajuste a pesquisa ou a categoria.",
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        } else {
            LazyVerticalGrid(
                columns = GridCells.Adaptive(minSize = 280.dp),
                modifier = Modifier.weight(1f).fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(12.dp),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                contentPadding = androidx.compose.foundation.layout.PaddingValues(bottom = 16.dp)
            ) {
                items(filtered, key = { it.id }) { book ->
                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant)
                    ) {
                        Column(Modifier.padding(15.dp), verticalArrangement = Arrangement.spacedBy(7.dp)) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Box(
                                    Modifier.size(42.dp).clip(RoundedCornerShape(9.dp)).background(MaterialTheme.colorScheme.primaryContainer),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(book.coverLabel.take(2).uppercase(), color = MaterialTheme.colorScheme.onPrimaryContainer, fontWeight = FontWeight.Bold)
                                }
                                Spacer(Modifier.width(11.dp))
                                Column(Modifier.weight(1f)) {
                                    Text(book.title, fontWeight = FontWeight.SemiBold, maxLines = 2, overflow = TextOverflow.Ellipsis)
                                    Text(book.category, color = MaterialTheme.colorScheme.secondary, fontSize = 12.sp)
                                }
                            }
                            Text(book.description, color = MaterialTheme.colorScheme.onSurfaceVariant, fontSize = 13.sp, maxLines = 3, overflow = TextOverflow.Ellipsis)
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                Button(onClick = { onOpen(book) }, modifier = Modifier.weight(1f)) { Text("Abrir livro") }
                                OutlinedButton(onClick = { details = book }) { Text("Detalhes") }
                            }
                        }
                    }
                }
            }
        }
    }

    details?.let { book ->
        AlertDialog(
            onDismissRequest = { details = null },
            title = { Text(book.title) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(book.category, color = MaterialTheme.colorScheme.secondary, fontWeight = FontWeight.SemiBold)
                    if (book.editionInfo.isNotBlank()) Text(book.editionInfo, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Text(book.description)
                    if (book.authors.isNotBlank()) Text("Autores: ${book.authors}", color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            },
            confirmButton = { Button(onClick = { onOpen(book); details = null }) { Text("Abrir") } },
            dismissButton = {
                Row {
                    if (book.officialPageUrl.isNotBlank()) TextButton(onClick = { onOfficialPage(book.officialPageUrl) }) { Text("Editora") }
                    TextButton(onClick = { details = null }) { Text("Fechar") }
                }
            }
        )
    }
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
    val currentAnnotations = annotations.filter { it.bookId == book?.id }

    BoxWithConstraints(modifier.fillMaxSize()) {
        val splitAllowed = ReaderLayoutPolicy.supportsSplitView(maxWidth.value, maxHeight.value)
        Column(Modifier.fillMaxSize()) {
        if (focusMode) {
            Row(
                Modifier.fillMaxWidth().padding(horizontal = 8.dp, vertical = 5.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("Modo foco ativo", modifier = Modifier.weight(1f), color = MaterialTheme.colorScheme.onSurfaceVariant, fontSize = 12.sp)
                TextButton(onClick = onToggleFocus) { Text("Sair do foco") }
            }
        } else {
            if (tabs.isNotEmpty()) {
                Row(
                    Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()).padding(horizontal = 8.dp, vertical = 5.dp),
                    horizontalArrangement = Arrangement.spacedBy(5.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    tabs.forEach { tab ->
                        val name = books[tab.bookId]?.title ?: "Livro"
                        Card(
                            onClick = { onActivateTab(tab.id) },
                            colors = CardDefaults.cardColors(
                                containerColor = if (tab.id == activeTabId) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceVariant
                            )
                        ) {
                            Row(Modifier.padding(start = 11.dp, end = 2.dp), verticalAlignment = Alignment.CenterVertically) {
                                Text(name, modifier = Modifier.padding(vertical = 9.dp), maxLines = 1, overflow = TextOverflow.Ellipsis, fontSize = 12.sp)
                                IconButton(onClick = { onCloseTab(tab.id) }) { Text("×") }
                            }
                        }
                    }
                }
                HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.4f))
            }

            Row(
                Modifier.fillMaxWidth().padding(horizontal = 8.dp, vertical = 3.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                val pageLabel = snapshot?.pageLabel?.ifBlank { "Leitura ativa" } ?: "Leitor AnyFlip"
                Text(
                    pageLabel,
                    modifier = Modifier.fillMaxWidth(),
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    fontSize = 11.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            AndroidReaderAppMenu(
                tabs = tabs,
                books = books,
                activeTabId = activeTabId,
                splitView = splitView,
                splitAllowed = splitAllowed,
                focusMode = focusMode,
                fullscreenMode = fullscreenMode,
                snapshot = snapshot,
                annotations = currentAnnotations,
                onOpenLibrary = onOpenLibrary,
                onOpenSettings = onOpenSettings,
                onDuplicateActive = onDuplicateActive,
                onSelectSecondary = onSelectSecondary,
                onToggleSplit = onToggleSplit,
                onToggleFocus = onToggleFocus,
                onToggleFullscreen = onToggleFullscreen,
                onSaveAnnotation = onSaveAnnotation,
                onDeleteAnnotation = onDeleteAnnotation
            )
        }
        if (notice != null) {
            Card(
                modifier = Modifier.fillMaxWidth().padding(horizontal = 8.dp, vertical = 3.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.tertiaryContainer)
            ) {
                Row(
                    Modifier.fillMaxWidth().padding(horizontal = 10.dp, vertical = 4.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        notice,
                        modifier = Modifier.weight(1f),
                        color = MaterialTheme.colorScheme.onTertiaryContainer,
                        fontSize = 12.sp
                    )
                    TextButton(onClick = onDismissNotice) { Text("Fechar") }
                }
            }
        }

        if (tabs.isEmpty() || book == null || activeTabId == null) {
            Box(Modifier.weight(1f).fillMaxWidth(), contentAlignment = Alignment.Center) {
                Text("Abra um livro na biblioteca para começar.", color = MaterialTheme.colorScheme.onSurfaceVariant)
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
                            ReaderWebViewPane(secondTab, secondBook, readerManager, Modifier.weight(1f).fillMaxSize())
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
                Row(Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 5.dp), verticalAlignment = Alignment.CenterVertically) {
                    Text("Carregando publicação", fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Spacer(Modifier.weight(1f))
                    Text("${loadProgress[activeTabId] ?: 0}%", fontSize = 11.sp, color = MaterialTheme.colorScheme.secondary)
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
private fun AndroidReaderAppMenu(
    tabs: List<SavedBrowserTab>,
    books: Map<String, Book>,
    activeTabId: String?,
    splitView: Boolean,
    splitAllowed: Boolean,
    focusMode: Boolean,
    fullscreenMode: Boolean,
    snapshot: ReaderRuntimeSnapshot?,
    annotations: List<ReaderAnnotation>,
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
    var activePanel by remember { mutableStateOf<ReaderAppCommand?>(null) }
    var menuExpanded by remember { mutableStateOf(false) }
    var annotationText by remember { mutableStateOf("") }
    val currentPage = snapshot?.currentPage
    val otherTabs = tabs.filter { it.id != activeTabId }
    val canRead = activeTabId != null

    Card(
        modifier = Modifier.fillMaxWidth().padding(horizontal = 8.dp, vertical = 3.dp)
    ) {
        Column(Modifier.fillMaxWidth().padding(horizontal = 5.dp, vertical = 3.dp)) {
            if (activePanel == null) {
                BoxWithConstraints(Modifier.fillMaxWidth()) {
                    val compactLabels = maxWidth < 360.dp
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        TextButton(
                            onClick = onOpenLibrary,
                            contentPadding = PaddingValues(horizontal = 8.dp, vertical = 3.dp)
                        ) { Text(if (compactLabels) "Acervo" else "Biblioteca", fontSize = 12.sp, maxLines = 1) }
                        TextButton(
                            enabled = splitView || (otherTabs.isNotEmpty() && splitAllowed),
                            onClick = onToggleSplit,
                            contentPadding = PaddingValues(horizontal = 8.dp, vertical = 3.dp)
                        ) {
                            Text(
                                when {
                                    splitView && compactLabels -> "Encerrar"
                                    splitView -> "Encerrar divisão"
                                    compactLabels -> "Comparar"
                                    else -> "Dividir leitura"
                                },
                                fontSize = 12.sp,
                                maxLines = 1
                            )
                        }
                        Spacer(Modifier.weight(1f))
                        TextButton(
                            onClick = { menuExpanded = !menuExpanded },
                            contentPadding = PaddingValues(horizontal = 8.dp, vertical = 3.dp)
                        ) { Text(if (menuExpanded) "Fechar" else if (compactLabels) "Mais" else "Mais opções", fontSize = 12.sp, maxLines = 1) }
                    }

                    // O painel faz parte do cabeçalho e reserva sua própria altura.
                    // Isso evita que o popup fique atrás da superfície nativa do WebView.
                    if (menuExpanded) {
                        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                        val commands = ReaderAppCommand.entries.filter {
                            it != ReaderAppCommand.LIBRARY && it != ReaderAppCommand.TOGGLE_SPLIT
                        }
                        Surface(
                            modifier = Modifier.fillMaxWidth().padding(top = 3.dp),
                            color = MaterialTheme.colorScheme.surfaceVariant,
                            shape = RoundedCornerShape(9.dp)
                        ) {
                            Column(
                                Modifier.fillMaxWidth()
                                    .heightIn(max = 220.dp)
                                    .verticalScroll(rememberScrollState())
                                    .padding(horizontal = 5.dp, vertical = 3.dp)
                            ) {
                                commands.chunked(2).forEach { commandRow ->
                                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                        commandRow.forEach { command ->
                                            val enabled = when (command) {
                                                ReaderAppCommand.DUPLICATE_SESSION -> canRead
                                                ReaderAppCommand.CHOOSE_SECONDARY -> otherTabs.isNotEmpty() && splitAllowed
                                                ReaderAppCommand.ANNOTATE_PAGE -> canRead && currentPage != null
                                                ReaderAppCommand.SHOW_ANNOTATIONS -> annotations.isNotEmpty()
                                                else -> true
                                            }
                                            val label = when (command) {
                                                ReaderAppCommand.CHOOSE_SECONDARY -> "Escolher segundo livro"
                                                ReaderAppCommand.TOGGLE_FOCUS -> if (focusMode) "Sair do foco" else command.label
                                                ReaderAppCommand.TOGGLE_FULLSCREEN -> if (fullscreenMode) "Sair da tela cheia" else command.label
                                                ReaderAppCommand.SHOW_ANNOTATIONS -> "Anotações (${annotations.size})"
                                                else -> command.label
                                            }
                                            TextButton(
                                                modifier = Modifier.weight(1f),
                                                enabled = enabled,
                                                contentPadding = PaddingValues(horizontal = 5.dp, vertical = 3.dp),
                                                onClick = {
                                                    menuExpanded = false
                                                    when (command) {
                                                        ReaderAppCommand.DUPLICATE_SESSION -> onDuplicateActive()
                                                        ReaderAppCommand.CHOOSE_SECONDARY -> activePanel = command
                                                        ReaderAppCommand.ANNOTATE_PAGE -> {
                                                            annotationText = ""
                                                            activePanel = command
                                                        }
                                                        ReaderAppCommand.SHOW_ANNOTATIONS -> activePanel = command
                                                        ReaderAppCommand.TOGGLE_FOCUS -> onToggleFocus()
                                                        ReaderAppCommand.TOGGLE_FULLSCREEN -> onToggleFullscreen()
                                                        ReaderAppCommand.SETTINGS -> onOpenSettings()
                                                        ReaderAppCommand.ABOUT -> activePanel = command
                                                        else -> Unit
                                                    }
                                                }
                                            ) {
                                                Text(label, fontSize = 12.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                            }
                                        }
                                        if (commandRow.size == 1) Spacer(Modifier.weight(1f))
                                    }
                                }
                            }
                        }
                    }
                }
            }

            if (activePanel != null) {
                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                Row(
                    Modifier.fillMaxWidth().padding(top = 4.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        when (activePanel) {
                            ReaderAppCommand.CHOOSE_SECONDARY -> "Escolher segundo livro"
                            ReaderAppCommand.ANNOTATE_PAGE -> "Anotação da página ${snapshot?.pageLabel ?: currentPage ?: ""}"
                            ReaderAppCommand.SHOW_ANNOTATIONS -> "Anotações deste livro"
                            ReaderAppCommand.ABOUT -> "Sobre o Tormenta Livros"
                            else -> "Comandos do aplicativo"
                        },
                        modifier = Modifier.weight(1f),
                        fontWeight = FontWeight.SemiBold,
                        fontSize = 13.sp
                    )
                    TextButton(onClick = { activePanel = null }) { Text("Fechar painel") }
                }
                when (activePanel) {
                    ReaderAppCommand.CHOOSE_SECONDARY -> {
                        Column(Modifier.fillMaxWidth().heightIn(max = 150.dp).verticalScroll(rememberScrollState())) {
                            otherTabs.forEach { tab ->
                                TextButton(
                                    modifier = Modifier.fillMaxWidth(),
                                    onClick = { onSelectSecondary(tab.id); activePanel = null }
                                ) {
                                    Text(books[tab.bookId]?.title ?: "Livro removido", maxLines = 1, overflow = TextOverflow.Ellipsis)
                                }
                            }
                        }
                    }
                    ReaderAppCommand.ANNOTATE_PAGE -> {
                        Column(Modifier.fillMaxWidth().padding(bottom = 4.dp), verticalArrangement = Arrangement.spacedBy(5.dp)) {
                            OutlinedTextField(
                                value = annotationText,
                                onValueChange = { annotationText = it },
                                modifier = Modifier.fillMaxWidth(),
                                minLines = 2,
                                maxLines = 4,
                                label = { Text("Sua anotação") }
                            )
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                Button(
                                    enabled = annotationText.isNotBlank(),
                                    onClick = { onSaveAnnotation(annotationText); activePanel = null }
                                ) { Text("Salvar") }
                                TextButton(onClick = { activePanel = null }) { Text("Cancelar") }
                            }
                        }
                    }
                    ReaderAppCommand.SHOW_ANNOTATIONS -> {
                        Column(Modifier.fillMaxWidth().heightIn(max = 180.dp).verticalScroll(rememberScrollState())) {
                            annotations.sortedBy { it.pageNumber }.forEach { item ->
                                Column(Modifier.fillMaxWidth().padding(vertical = 3.dp)) {
                                    Text("Página ${item.pageLabel.ifBlank { item.pageNumber.toString() }}", fontWeight = FontWeight.SemiBold, fontSize = 12.sp)
                                    Text(item.text, color = MaterialTheme.colorScheme.onSurfaceVariant, fontSize = 12.sp)
                                    Row {
                                        TextButton(onClick = { onDeleteAnnotation(item.id) }) { Text("Excluir") }
                                    }
                                    HorizontalDivider()
                                }
                            }
                        }
                    }
                    ReaderAppCommand.ABOUT -> {
                        Text(
                            "Versão 1.2.0 · Biblioteca e sessões de leitura para publicações Tormenta20. " +
                                "Os controles da publicação pertencem ao AnyFlip.",
                            modifier = Modifier.fillMaxWidth().padding(bottom = 5.dp),
                            fontSize = 12.sp,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    else -> Unit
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

@Composable
private fun AndroidSettingsScreen(
    settings: AppSettings,
    modifier: Modifier = Modifier,
    onSave: (AppSettings) -> Unit,
    onClearSession: () -> Unit
) {
    Column(
        modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(18.dp),
        verticalArrangement = Arrangement.spacedBy(18.dp)
    ) {
        Text("Configurações", style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold)
        Card(Modifier.fillMaxWidth()) {
            Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f)) {
                        Text("Tema escuro", fontWeight = FontWeight.SemiBold)
                        Text("Usar a paleta vinho e grafite.", color = MaterialTheme.colorScheme.onSurfaceVariant, fontSize = 12.sp)
                    }
                    Switch(checked = settings.darkTheme, onCheckedChange = { onSave(settings.copy(darkTheme = it)) })
                }
                HorizontalDivider()
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f)) {
                        Text("Restaurar sessão", fontWeight = FontWeight.SemiBold)
                        Text("Reabrir as abas na próxima inicialização.", color = MaterialTheme.colorScheme.onSurfaceVariant, fontSize = 12.sp)
                    }
                    Switch(checked = settings.restoreSession, onCheckedChange = { onSave(settings.copy(restoreSession = it)) })
                }
                HorizontalDivider()
                OutlinedButton(onClick = onClearSession) { Text("Limpar abas salvas") }
            }
        }
        Text("As informações ficam armazenadas localmente neste dispositivo.", color = MaterialTheme.colorScheme.onSurfaceVariant, fontSize = 12.sp)
    }
}
