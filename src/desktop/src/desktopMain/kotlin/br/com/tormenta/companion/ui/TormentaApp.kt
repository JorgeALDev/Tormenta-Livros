package br.com.tormenta.companion.ui

import br.com.tormenta.companion.ui.library.SharedLibraryScreen
import br.com.tormenta.companion.ui.reader.SharedReaderChrome
import br.com.tormenta.companion.ui.settings.SharedSettingsScreen
import br.com.tormenta.companion.presentation.navigation.AppDestination
import androidx.compose.foundation.Image
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.grid.rememberLazyGridState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.platform.Font
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.awt.SwingPanel
import br.com.tormenta.companion.domain.model.*
import br.com.tormenta.companion.data.local.AssetLoader
import br.com.tormenta.companion.presentation.library.LibraryViewModel
import br.com.tormenta.companion.ui.theme.tormentaColorScheme
import br.com.tormenta.companion.ui.theme.tormentaTypography
import br.com.tormenta.companion.ui.components.LibraryCategoryRow
import br.com.tormenta.companion.ui.components.LibrarySearchField
import androidx.lifecycle.viewmodel.compose.viewModel
import javax.swing.JPanel
import java.util.concurrent.ConcurrentHashMap
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/** Fontes locais licenciadas sob SIL Open Font License 1.1. */
private val InterfaceFont = FontFamily(
    Font(resource = "assets/fonts/NotoSans-Regular.ttf", weight = FontWeight.Normal),
    Font(resource = "assets/fonts/NotoSans-Medium.ttf", weight = FontWeight.Medium),
    Font(resource = "assets/fonts/NotoSans-Bold.ttf", weight = FontWeight.Bold)
)

private val EditorialFont = FontFamily(
    Font(resource = "assets/fonts/NotoSerifDisplay-Regular.ttf", weight = FontWeight.Normal),
    Font(resource = "assets/fonts/NotoSerifDisplay-SemiBold.ttf", weight = FontWeight.SemiBold),
    Font(resource = "assets/fonts/NotoSerifDisplay-Bold.ttf", weight = FontWeight.Bold)
)

/** Ícones vetoriais simples desenhados no próprio aplicativo; não dependem de fontes de ícones. */
@Composable
private fun AppGlyph(name: String, tint: Color, modifier: Modifier = Modifier.size(19.dp)) {
    Canvas(modifier) {
        val stroke = 1.8.dp.toPx()
        val w = size.width
        val h = size.height
        val cx = w * 0.5f
        val cy = h * 0.5f
        fun line(x1: Float, y1: Float, x2: Float, y2: Float) {
            drawLine(tint, Offset(x1, y1), Offset(x2, y2), strokeWidth = stroke, cap = StrokeCap.Round)
        }
        when (name) {
            "library" -> {
                val top = h * 0.20f
                val bottom = h * 0.82f
                val left = w * 0.12f
                val right = w * 0.88f
                line(cx, top, cx, bottom)
                line(left, top + h * 0.06f, cx - w * 0.04f, top + h * 0.14f)
                line(cx - w * 0.04f, top + h * 0.14f, cx - w * 0.04f, bottom)
                line(cx, top + h * 0.14f, right, top + h * 0.06f)
                line(right, top + h * 0.06f, right, bottom)
                line(left, bottom, cx - w * 0.04f, bottom)
                line(cx + w * 0.04f, bottom, right, bottom)
            }
            "reader" -> {
                drawRect(tint, topLeft = Offset(w * 0.18f, h * 0.12f), size = androidx.compose.ui.geometry.Size(w * 0.64f, h * 0.76f), style = Stroke(stroke))
                line(w * 0.32f, h * 0.34f, w * 0.68f, h * 0.34f)
                line(w * 0.32f, h * 0.50f, w * 0.68f, h * 0.50f)
                line(w * 0.32f, h * 0.66f, w * 0.58f, h * 0.66f)
            }
            "settings" -> {
                val radius = minOf(w, h) * 0.30f
                drawCircle(tint, radius = radius, center = Offset(cx, cy), style = Stroke(stroke))
                drawCircle(tint, radius = radius * 0.32f, center = Offset(cx, cy), style = Stroke(stroke))
                for (index in 0 until 8) {
                    val angle = index * (Math.PI / 4.0)
                    val start = radius * 1.15f
                    val end = radius * 1.75f
                    line(
                        cx + kotlin.math.cos(angle).toFloat() * start,
                        cy + kotlin.math.sin(angle).toFloat() * start,
                        cx + kotlin.math.cos(angle).toFloat() * end,
                        cy + kotlin.math.sin(angle).toFloat() * end
                    )
                }
            }
            "search" -> {
                drawCircle(tint, radius = minOf(w, h) * 0.29f, center = Offset(w * 0.40f, h * 0.40f), style = Stroke(stroke))
                line(w * 0.61f, h * 0.61f, w * 0.86f, h * 0.86f)
            }
        }
    }
}

/** Carrega as imagens do classpath JVM e mantém cache de bitmaps durante a sessão. */
private object ArtAssets {
    private val cache = ConcurrentHashMap<String, ImageBitmap>()

    fun cached(path: String): ImageBitmap? = cache[path]

    suspend fun load(path: String): ImageBitmap? {
        if (path.isBlank()) return null
        cache[path]?.let { return it }
        val bitmap = AssetLoader.imageBitmap("assets/$path")
        if (bitmap != null) cache[path] = bitmap
        return bitmap
    }
}

@Composable
private fun rememberAsset(path: String): ImageBitmap? {
    val cached = ArtAssets.cached(path)
    val bitmap by produceState<ImageBitmap?>(initialValue = cached, key1 = path) {
        if (value == null) {
            value = withContext(Dispatchers.IO) { ArtAssets.load(path) }
        }
    }
    return bitmap
}

@Composable
private fun BrandEmblem(modifier: Modifier = Modifier, alpha: Float = 1f) {
    val bitmap = rememberAsset("branding/tormenta-logo.png")
    if (bitmap != null) {
        Image(
            bitmap = bitmap,
            contentDescription = "Emblema do acervo",
            modifier = modifier,
            contentScale = ContentScale.Fit,
            alpha = alpha
        )
    } else {
        Box(
            modifier = modifier.clip(RoundedCornerShape(18.dp))
                .background(Brush.linearGradient(listOf(Color(0xFF8E2937), Color(0xFF3B2029), Color(0xFFB28A4D)))),
            contentAlignment = Alignment.Center
        ) {
            Text("TL", color = Color(0xFFFFF2D8), fontWeight = FontWeight.Black, fontSize = 24.sp, letterSpacing = 1.sp)
        }
    }
}

@Composable
private fun AssetImage(
    path: String,
    description: String,
    modifier: Modifier = Modifier,
    contentScale: ContentScale = ContentScale.Fit,
    alpha: Float = 1f
) {
    val bitmap = rememberAsset(path)
    if (bitmap != null) {
        Image(
            bitmap = bitmap,
            contentDescription = description,
            modifier = modifier,
            contentScale = contentScale,
            alpha = alpha
        )
    }
}

@Composable
fun TormentaApp(
    officialBooks: List<Book>,
    tabs: List<SavedBrowserTab>,
    activeTabId: String?,
    browserPanel: JPanel,
    browserReady: Boolean,
    browserError: String?,
    notice: String?,
    page: AppDestination,
    settings: AppSettings,
    splitView: Boolean,
    secondaryTabId: String?,
    focusMode: Boolean,
    isWindowMaximized: Boolean,
    readerSnapshot: ReaderRuntimeSnapshot?,
    readerAnnotations: List<ReaderAnnotation>,
    onSaveCurrentAnnotation: (String) -> Unit,
    onDeleteAnnotation: (String) -> Unit,
    onPageChange: (AppDestination) -> Unit,
    onOpenBook: (Book) -> Unit,
    onActivateTab: (String) -> Unit,
    onCloseTab: (String) -> Unit,
    onDuplicateActiveBook: () -> Unit,
    onSelectSecondaryTab: (String) -> Unit,
    onToggleSplitView: () -> Unit,
    onToggleFocusMode: () -> Unit,
    onToggleWindowMaximize: () -> Unit,
    onCloseNotice: () -> Unit,
    onSaveSettings: (AppSettings) -> Unit,
    onOpenOfficialCatalogue: () -> Unit,
    onOpenOfficialPage: (String) -> Unit,
    onClearSession: () -> Unit
) {
    val scheme = tormentaColorScheme(settings.darkTheme)

    val allBooks = officialBooks
    var sidebarCollapsed by remember { mutableStateOf(false) }

    val appTypography = tormentaTypography(
        editorialFontFamily = EditorialFont,
        interfaceFontFamily = InterfaceFont
    )

    MaterialTheme(colorScheme = scheme, typography = appTypography) {
        Surface(
            modifier = Modifier.fillMaxSize(),
            color = MaterialTheme.colorScheme.background,
            contentColor = MaterialTheme.colorScheme.onBackground
        ) {
            BoxWithConstraints(Modifier.fillMaxSize()) {
                // Em janelas menores, a navegação vira uma barra compacta e libera espaço aos livros.
                val autoCompactSidebar = ReaderLayoutPolicy.windowSize(maxWidth.value) <= ReaderWindowSize.MEDIUM
                val compactSidebar = autoCompactSidebar || sidebarCollapsed
                val splitAllowed = ReaderLayoutPolicy.supportsSplitView(maxWidth.value, maxHeight.value)
                Row(
                    modifier = Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background)
                ) {
                    if (page != AppDestination.READER) {
                        Sidebar(
                            page = page,
                            openTabs = tabs.size,
                            onPageChange = onPageChange,
                            compact = compactSidebar,
                            canToggleCompact = !autoCompactSidebar,
                            onToggleCompact = { sidebarCollapsed = !sidebarCollapsed }
                        )
                        Box(Modifier.width(1.dp).fillMaxHeight().background(MaterialTheme.colorScheme.outlineVariant))
                    }

                    Column(Modifier.weight(1f).fillMaxHeight()) {
                        if (page == AppDestination.READER) {
                            ReaderHeader(
                                books = allBooks,
                                tabs = tabs,
                                activeTabId = activeTabId,
                                browserReady = browserReady,
                                splitView = splitView,
                                splitAllowed = splitAllowed,
                                secondaryTabId = secondaryTabId,
                                focusMode = focusMode,
                                isWindowMaximized = isWindowMaximized,
                                onActivateTab = onActivateTab,
                                onCloseTab = onCloseTab,
                                onDuplicateActiveBook = onDuplicateActiveBook,
                                onSelectSecondaryTab = onSelectSecondaryTab,
                                onToggleSplitView = onToggleSplitView,
                                onToggleFocusMode = onToggleFocusMode,
                                onToggleWindowMaximize = onToggleWindowMaximize,
                                onPageChange = onPageChange,
                                readerSnapshot = readerSnapshot,
                                readerAnnotations = readerAnnotations,
                                                    onSaveCurrentAnnotation = onSaveCurrentAnnotation,
                                onDeleteAnnotation = onDeleteAnnotation,
                                notice = notice,
                                onDismissNotice = onCloseNotice
                            )
                        }

                        // SwingPanel é nativo AWT; mantemos a mesma instância ao redimensionar a janela.
                        Box(Modifier.weight(1f).fillMaxWidth()) {
                            when (page) {
                                AppDestination.LIBRARY -> LibraryScreen(
                                    officialBooks = officialBooks,
                                    onOpenBook = onOpenBook,
                                    onOpenOfficialCatalogue = onOpenOfficialCatalogue,
                                    onOpenOfficialPage = onOpenOfficialPage
                                )
                                AppDestination.SETTINGS -> SharedSettingsScreen(
                                    settings = settings,
                                    onSave = onSaveSettings,
                                    onClearSession = onClearSession,
                                    editorialFontFamily = EditorialFont,
                                    storageDescription = "As informações ficam armazenadas localmente neste computador."
                                )
                                AppDestination.READER -> {
                                    if (browserReady && browserError == null && tabs.isNotEmpty()) {
                                        SwingPanel(
                                            factory = { browserPanel },
                                            modifier = Modifier.fillMaxSize()
                                        )
                                    } else {
                                        ReaderPlaceholder(
                                            browserReady = browserReady,
                                            browserError = browserError,
                                            hasTabs = tabs.isNotEmpty(),
                                            onBackToLibrary = { onPageChange(AppDestination.LIBRARY) }
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }

        if (notice != null && page != AppDestination.READER) {
            AlertDialog(
                onDismissRequest = onCloseNotice,
                title = { Text("Atenção") },
                text = { Text(notice) },
                confirmButton = { TextButton(onClick = onCloseNotice) { Text("Fechar") } }
            )
        }
    }
}

@Composable
private fun ReaderPlaceholder(
    browserReady: Boolean,
    browserError: String?,
    hasTabs: Boolean,
    onBackToLibrary: () -> Unit
) {
    Box(Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background), contentAlignment = Alignment.Center) {
        Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.padding(28.dp)) {
            Text(
                when {
                    browserError != null -> "Não foi possível iniciar o leitor"
                    !browserReady -> "Preparando a leitura…"
                    else -> "Nenhum livro aberto"
                },
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.SemiBold
            )
            Spacer(Modifier.height(8.dp))
            Text(
                if (browserError != null) "Confira sua conexão e tente abrir o leitor novamente."
                else if (!browserReady) "Estamos preparando seus livros."
                else "Abra um livro na biblioteca para começar.",
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                fontSize = 14.sp
            )
            if (!hasTabs) {
                Spacer(Modifier.height(16.dp))
                Button(onClick = onBackToLibrary) { Text("Ir para a biblioteca") }
            }
        }
    }
}

@Composable
private fun Sidebar(
    page: AppDestination,
    openTabs: Int,
    onPageChange: (AppDestination) -> Unit,
    compact: Boolean,
    canToggleCompact: Boolean,
    onToggleCompact: () -> Unit
) {
    val navigationScroll = rememberScrollState()
    Column(
        Modifier.width(if (compact) 72.dp else 236.dp).fillMaxHeight()
            .background(MaterialTheme.colorScheme.surface)
            .padding(horizontal = if (compact) 8.dp else 17.dp, vertical = 16.dp)
    ) {
        if (compact) {
            Column(Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally) {
                BrandEmblem(modifier = Modifier.size(48.dp))
                if (canToggleCompact) {
                    IconButton(
                        onClick = onToggleCompact,
                        modifier = Modifier.size(32.dp).semantics { contentDescription = "Expandir menu lateral" }
                    ) { Text("»", fontSize = 21.sp, color = MaterialTheme.colorScheme.onSurfaceVariant) }
                }
            }
            Column(
                Modifier.weight(1f).fillMaxWidth().verticalScroll(navigationScroll),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Spacer(Modifier.height(18.dp))
                SidebarItem(AppDestination.LIBRARY.iconKey, AppDestination.LIBRARY.label, page == AppDestination.LIBRARY, compact = true) {
                    onPageChange(AppDestination.LIBRARY)
                }
                SidebarItem(AppDestination.READER.iconKey, AppDestination.READER.label, page == AppDestination.READER, if (openTabs > 0) openTabs.toString() else null, compact = true) {
                    onPageChange(AppDestination.READER)
                }
            }
            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
            Spacer(Modifier.height(8.dp))
            SidebarItem(AppDestination.SETTINGS.iconKey, AppDestination.SETTINGS.label, page == AppDestination.SETTINGS, compact = true) {
                onPageChange(AppDestination.SETTINGS)
            }
        } else {
            Row(verticalAlignment = Alignment.CenterVertically) {
                BrandEmblem(modifier = Modifier.size(48.dp))
                Spacer(Modifier.width(8.dp))
                Column(Modifier.weight(1f)) {
                    Text("TORMENTA", color = MaterialTheme.colorScheme.onSurface, fontSize = 13.sp, fontWeight = FontWeight.Black, letterSpacing = 1.1.sp)
                    Text("LIVROS", color = MaterialTheme.colorScheme.secondary, fontSize = 11.sp, letterSpacing = 2.sp, fontWeight = FontWeight.Bold)
                }
                if (canToggleCompact) {
                    IconButton(
                        onClick = onToggleCompact,
                        modifier = Modifier.size(30.dp).semantics { contentDescription = "Recolher menu lateral" }
                    ) { Text("«", fontSize = 21.sp, color = MaterialTheme.colorScheme.onSurfaceVariant) }
                }
            }
            Column(
                Modifier.weight(1f).fillMaxWidth().verticalScroll(navigationScroll),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Spacer(Modifier.height(24.dp))
                Text("SUA BIBLIOTECA", color = MaterialTheme.colorScheme.onSurfaceVariant, fontSize = 10.sp, letterSpacing = 1.7.sp, fontWeight = FontWeight.Bold)
                Spacer(Modifier.height(5.dp))
                SidebarItem(AppDestination.LIBRARY.iconKey, AppDestination.LIBRARY.label, page == AppDestination.LIBRARY) { onPageChange(AppDestination.LIBRARY) }
                SidebarItem(AppDestination.READER.iconKey, AppDestination.READER.label, page == AppDestination.READER, if (openTabs > 0) openTabs.toString() else null) { onPageChange(AppDestination.READER) }
            }
            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
            Spacer(Modifier.height(8.dp))
            SidebarItem(AppDestination.SETTINGS.iconKey, AppDestination.SETTINGS.label, page == AppDestination.SETTINGS) { onPageChange(AppDestination.SETTINGS) }
        }
    }
}

@Composable
private fun SidebarItem(
    icon: String,
    title: String,
    selected: Boolean,
    trailing: String? = null,
    compact: Boolean = false,
    onClick: () -> Unit
) {
    Surface(
        modifier = Modifier.fillMaxWidth().padding(vertical = 3.dp).clickable(onClick = onClick),
        color = if (selected) MaterialTheme.colorScheme.primaryContainer else Color.Transparent,
        contentColor = if (selected) MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.onSurface,
        shape = RoundedCornerShape(12.dp)
    ) {
        if (compact) {
            Column(
                Modifier.fillMaxWidth().padding(horizontal = 2.dp, vertical = 8.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                AppGlyph(icon, if (selected) MaterialTheme.colorScheme.secondary else MaterialTheme.colorScheme.onSurfaceVariant)
                Text(
                    when (title) {
                        "Biblioteca" -> "Acervo"
                        "Configurações" -> "Ajustes"
                        else -> title
                    },
                    color = MaterialTheme.colorScheme.onSurface,
                    fontSize = 9.sp,
                    fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
                    maxLines = 1,
                    softWrap = false
                )
                if (trailing != null) {
                    Surface(color = MaterialTheme.colorScheme.primary, contentColor = Color.White, shape = RoundedCornerShape(20.dp)) {
                        Text(trailing, fontSize = 9.sp, modifier = Modifier.padding(horizontal = 6.dp, vertical = 1.dp))
                    }
                }
            }
        } else {
            Row(
                Modifier.fillMaxWidth().padding(horizontal = 13.dp, vertical = 13.dp),
                horizontalArrangement = Arrangement.Start,
                verticalAlignment = Alignment.CenterVertically
            ) {
                AppGlyph(icon, if (selected) MaterialTheme.colorScheme.secondary else MaterialTheme.colorScheme.onSurfaceVariant)
                Spacer(Modifier.width(13.dp))
                Text(
                    title,
                    color = MaterialTheme.colorScheme.onSurface,
                    fontSize = 13.sp,
                    fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
                    modifier = Modifier.weight(1f)
                )
                if (trailing != null) {
                    Surface(color = MaterialTheme.colorScheme.primary, contentColor = Color.White, shape = RoundedCornerShape(20.dp)) {
                        Text(trailing, fontSize = 10.sp, modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp))
                    }
                }
            }
        }
    }
}

@Composable
private fun LibraryScreen(
    officialBooks: List<Book>,
    onOpenBook: (Book) -> Unit,
    onOpenOfficialCatalogue: () -> Unit,
    onOpenOfficialPage: (String) -> Unit
) {
    SharedLibraryScreen(
        books = officialBooks,
        onOpenBook = onOpenBook,
        onOpenOfficialCatalogue = onOpenOfficialCatalogue,
        onOpenOfficialPage = onOpenOfficialPage,
        loadImage = { path -> AssetLoader.imageBitmap("assets/$path") },
        modifier = Modifier.fillMaxSize(),
        editorialFontFamily = EditorialFont
    )
}
@Composable
private fun ReaderHeader(
    books: List<Book>,
    tabs: List<SavedBrowserTab>,
    activeTabId: String?,
    browserReady: Boolean,
    splitView: Boolean,
    splitAllowed: Boolean,
    secondaryTabId: String?,
    focusMode: Boolean,
    isWindowMaximized: Boolean,
    onActivateTab: (String) -> Unit,
    onCloseTab: (String) -> Unit,
    onDuplicateActiveBook: () -> Unit,
    onSelectSecondaryTab: (String) -> Unit,
    onToggleSplitView: () -> Unit,
    onToggleFocusMode: () -> Unit,
    onToggleWindowMaximize: () -> Unit,
    onPageChange: (AppDestination) -> Unit,
    readerSnapshot: ReaderRuntimeSnapshot?,
    readerAnnotations: List<ReaderAnnotation>,
    onSaveCurrentAnnotation: (String) -> Unit,
    onDeleteAnnotation: (String) -> Unit,
    notice: String?,
    onDismissNotice: () -> Unit
) {
    val statusText = when {
        !browserReady -> "Preparando a leitura…"
        readerSnapshot == null -> "Conectando ao leitor…"
        else -> readerSnapshot.pageLabel.ifBlank { "Leitura ativa" }
    }

    SharedReaderChrome(
        books = books,
        tabs = tabs,
        activeTabId = activeTabId,
        splitView = splitView,
        splitAllowed = splitAllowed,
        secondaryTabId = secondaryTabId,
        focusMode = focusMode,
        windowModeActive = isWindowMaximized,
        windowModeActiveLabel = "Restaurar janela",
        windowModeInactiveLabel = "Maximizar janela",
        snapshot = readerSnapshot,
        annotations = readerAnnotations,
        canRead = browserReady && activeTabId != null,
        statusText = statusText,
        notice = notice,
        compactMode = false,
        modifier = Modifier.fillMaxWidth(),
        onDismissNotice = onDismissNotice,
        onActivateTab = onActivateTab,
        onCloseTab = onCloseTab,
        onOpenLibrary = { onPageChange(AppDestination.LIBRARY) },
        onOpenSettings = { onPageChange(AppDestination.SETTINGS) },
        onDuplicateActive = onDuplicateActiveBook,
        onSelectSecondary = onSelectSecondaryTab,
        onToggleSplit = onToggleSplitView,
        onToggleFocus = onToggleFocusMode,
        onToggleWindowMode = onToggleWindowMaximize,
        onSaveAnnotation = onSaveCurrentAnnotation,
        onDeleteAnnotation = onDeleteAnnotation
    )
}
