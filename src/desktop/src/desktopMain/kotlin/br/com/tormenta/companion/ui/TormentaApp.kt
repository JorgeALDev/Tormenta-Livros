package br.com.tormenta.companion.ui

import br.com.tormenta.companion.presentation.navigation.AppDestination
import androidx.compose.foundation.Image
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.grid.rememberLazyGridState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.shape.CircleShape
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

    val baseTypography = Typography()
    val appTypography = baseTypography.copy(
        displayLarge = baseTypography.displayLarge.copy(fontFamily = EditorialFont),
        displayMedium = baseTypography.displayMedium.copy(fontFamily = EditorialFont),
        displaySmall = baseTypography.displaySmall.copy(fontFamily = EditorialFont),
        headlineLarge = baseTypography.headlineLarge.copy(fontFamily = EditorialFont),
        headlineMedium = baseTypography.headlineMedium.copy(fontFamily = EditorialFont),
        headlineSmall = baseTypography.headlineSmall.copy(fontFamily = EditorialFont),
        titleLarge = baseTypography.titleLarge.copy(fontFamily = EditorialFont),
        titleMedium = baseTypography.titleMedium.copy(fontFamily = InterfaceFont),
        titleSmall = baseTypography.titleSmall.copy(fontFamily = InterfaceFont),
        bodyLarge = baseTypography.bodyLarge.copy(fontFamily = InterfaceFont),
        bodyMedium = baseTypography.bodyMedium.copy(fontFamily = InterfaceFont),
        bodySmall = baseTypography.bodySmall.copy(fontFamily = InterfaceFont),
        labelLarge = baseTypography.labelLarge.copy(fontFamily = InterfaceFont),
        labelMedium = baseTypography.labelMedium.copy(fontFamily = InterfaceFont),
        labelSmall = baseTypography.labelSmall.copy(fontFamily = InterfaceFont)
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
                                AppDestination.SETTINGS -> SettingsScreen(
                                    settings = settings,
                                    onSave = onSaveSettings,
                                    onClearSession = onClearSession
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
                SidebarItem("library", "Biblioteca", page == AppDestination.LIBRARY, compact = true) {
                    onPageChange(AppDestination.LIBRARY)
                }
                SidebarItem("reader", "Leitor", page == AppDestination.READER, if (openTabs > 0) openTabs.toString() else null, compact = true) {
                    onPageChange(AppDestination.READER)
                }
            }
            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
            Spacer(Modifier.height(8.dp))
            SidebarItem("settings", "Configurações", page == AppDestination.SETTINGS, compact = true) {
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
                SidebarItem("library", "Biblioteca", page == AppDestination.LIBRARY) { onPageChange(AppDestination.LIBRARY) }
                SidebarItem("reader", "Leitor", page == AppDestination.READER, if (openTabs > 0) openTabs.toString() else null) { onPageChange(AppDestination.READER) }
            }
            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
            Spacer(Modifier.height(8.dp))
            SidebarItem("settings", "Configurações", page == AppDestination.SETTINGS) { onPageChange(AppDestination.SETTINGS) }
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
    val libraryViewModel: LibraryViewModel = viewModel { LibraryViewModel(officialBooks) }
    val libraryState by libraryViewModel.uiState.collectAsState()
    var detailsBook by remember { mutableStateOf<Book?>(null) }
    val gridState = rememberLazyGridState()

    val categories = libraryState.categories
    val filtered = libraryState.filteredBooks

    LaunchedEffect(libraryState.selectedCategory, libraryState.query) {
        gridState.scrollToItem(0)
    }

    BoxWithConstraints(Modifier.fillMaxSize()) {
        val compact = maxWidth < 760.dp
        val veryCompact = maxWidth < 480.dp
        val shortWindow = maxHeight < 680.dp
        val cardMinWidth = when {
            maxWidth < 520.dp -> 164.dp
            maxWidth < 900.dp -> 184.dp
            else -> 204.dp
        }

        Column(
            Modifier.fillMaxSize().padding(
                horizontal = if (compact) 16.dp else 28.dp,
                vertical = when {
                    shortWindow -> 9.dp
                    compact -> 14.dp
                    else -> 22.dp
                }
            )
        ) {
            // Cabeçalho compacto, deixando a maior área possível para as capas.
            Box(
                Modifier.fillMaxWidth().clip(RoundedCornerShape(17.dp))
                    .background(Brush.horizontalGradient(listOf(Color(0xFF28191E), Color(0xFF542A33), Color(0xFF342027))))
                    .padding(
                        horizontal = if (veryCompact) 15.dp else 23.dp,
                        vertical = when {
                            shortWindow -> 10.dp
                            veryCompact -> 13.dp
                            else -> 17.dp
                        }
                    )
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f)) {
                        Text(
                            "ACERVO DE TANNÁ-TOH",
                            color = Color(0xFFE1C58F),
                            fontSize = 10.sp,
                            letterSpacing = 1.65.sp,
                            fontWeight = FontWeight.Bold
                        )
                        Spacer(Modifier.height(4.dp))
                        Text(
                            "Biblioteca de Arton",
                            color = Color(0xFFFFF8F0),
                            fontFamily = EditorialFont,
                            fontWeight = FontWeight.Bold,
                            fontSize = if (veryCompact) 22.sp else 27.sp,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            "O conhecimento de Tormenta20 reunido em um só lugar.",
                            color = Color(0xFFE8D9D4),
                            fontSize = 12.sp,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    Spacer(Modifier.width(12.dp))
                    Column(horizontalAlignment = Alignment.End) {
                        Text(libraryState.filteredBooks.size.toString(), color = Color(0xFFFFF8F0), fontSize = 27.sp, fontWeight = FontWeight.Bold)
                        Text("LIVROS", color = Color(0xFFE1C58F), fontSize = 9.sp, letterSpacing = 1.2.sp, fontWeight = FontWeight.Bold)
                    }
                }
            }

            Spacer(Modifier.height(when {
                shortWindow -> 9.dp
                compact -> 16.dp
                else -> 22.dp
            }))

            if (compact) {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Text(
                            "Acervo principal",
                            style = MaterialTheme.typography.headlineSmall.copy(fontFamily = EditorialFont),
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onBackground
                        )
                        Text(
                            "Encontre uma publicação ou retome sua leitura.",
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            fontSize = 12.sp
                        )
                    }
                    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                        LibrarySearchField(
                            query = libraryState.query,
                            onQueryChange = libraryViewModel::changeQuery,
                            placeholder = "Buscar por título, autor ou categoria…",
                            leadingIcon = { AppGlyph("search", MaterialTheme.colorScheme.onSurfaceVariant) },
                            modifier = Modifier.weight(1f).widthIn(min = 100.dp)
                        )
                        if (!veryCompact) {
                            TextButton(onClick = onOpenOfficialCatalogue, contentPadding = PaddingValues(horizontal = 9.dp)) {
                                Text("Catálogo", fontSize = 12.sp)
                            }
                        }
                    }
                    if (veryCompact) {
                        TextButton(
                            onClick = onOpenOfficialCatalogue,
                            modifier = Modifier.align(Alignment.End),
                            contentPadding = PaddingValues(horizontal = 7.dp, vertical = 2.dp)
                        ) { Text("Abrir catálogo oficial", fontSize = 11.sp) }
                    }
                }
            } else {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f)) {
                        Text(
                            "Acervo principal",
                            style = MaterialTheme.typography.headlineSmall.copy(fontFamily = EditorialFont),
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onBackground
                        )
                        Text(
                            "Encontre uma publicação ou retome sua leitura.",
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            fontSize = 13.sp
                        )
                    }
                    LibrarySearchField(
                        query = libraryState.query,
                        onQueryChange = libraryViewModel::changeQuery,
                        placeholder = "Buscar por título, autor ou categoria…",
                        leadingIcon = { AppGlyph("search", MaterialTheme.colorScheme.onSurfaceVariant) },
                        modifier = Modifier.widthIn(min = 220.dp, max = 330.dp)
                    )
                    Spacer(Modifier.width(7.dp))
                    TextButton(onClick = onOpenOfficialCatalogue) {
                        Text("Catálogo oficial", fontSize = 12.sp)
                    }
                }
            }

            Spacer(Modifier.height(if (shortWindow) 7.dp else 12.dp))
            LibraryCategoryRow(
                categories = categories,
                selectedCategory = libraryState.selectedCategory,
                onCategorySelected = libraryViewModel::selectCategory,
                modifier = Modifier.fillMaxWidth(),
                labelSize = 11.sp
            )
            Spacer(Modifier.height(if (shortWindow) 6.dp else 11.dp))

            if (filtered.isEmpty()) {
                Box(Modifier.weight(1f).fillMaxWidth(), contentAlignment = Alignment.Center) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(9.dp)) {
                        Text(
                            "Nenhum livro encontrado",
                            style = MaterialTheme.typography.titleLarge.copy(fontFamily = EditorialFont),
                            fontWeight = FontWeight.SemiBold
                        )
                        Text(
                            "Tente outro termo ou escolha uma categoria diferente.",
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            fontSize = 13.sp
                        )
                    }
                }
            } else {
                LazyVerticalGrid(
                    state = gridState,
                    columns = GridCells.Adaptive(minSize = cardMinWidth),
                    modifier = Modifier.weight(1f).fillMaxWidth(),
                    contentPadding = PaddingValues(bottom = 26.dp, top = 3.dp, start = 1.dp, end = 1.dp),
                    horizontalArrangement = Arrangement.spacedBy(if (compact) 11.dp else 15.dp),
                    verticalArrangement = Arrangement.spacedBy(if (compact) 13.dp else 17.dp)
                ) {
                    items(filtered, key = { it.id }) { book ->
                        BookCard(
                            book = book,
                            onDetails = { detailsBook = book },
                            onOpen = { onOpenBook(book) }
                        )
                    }
                }
            }
        }
    }

    detailsBook?.let { book ->
        BookDetailsDialog(
            book = book,
            onDismiss = { detailsBook = null },
            onOpen = {
                detailsBook = null
                onOpenBook(book)
            },
            onOpenOfficialPage = onOpenOfficialPage
        )
    }
}

@Composable
private fun BookCard(
    book: Book,
    onDetails: () -> Unit,
    onOpen: () -> Unit
) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(15.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
    ) {
        Column {
            Box(
                Modifier.fillMaxWidth().aspectRatio(0.735f)
                    .background(Brush.verticalGradient(listOf(Color(0xFF35282D), Color(0xFF1A171A))))
            ) {
                val image = rememberAsset(book.coverAsset)
                if (image != null) {
                    Image(
                        bitmap = image,
                        contentDescription = "Capa: ${book.title}",
                        modifier = Modifier.fillMaxSize().padding(5.dp).clip(RoundedCornerShape(7.dp)),
                        contentScale = ContentScale.Fit
                    )
                } else {
                    Column(
                        Modifier.fillMaxSize().padding(13.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Center
                    ) {
                        BrandEmblem(modifier = Modifier.size(58.dp), alpha = 0.84f)
                        Spacer(Modifier.height(10.dp))
                        Text(book.coverLabel.uppercase(), color = Color(0xFFF2E6D4), fontFamily = EditorialFont, fontWeight = FontWeight.Bold, fontSize = 13.sp, letterSpacing = 0.7.sp, maxLines = 3, overflow = TextOverflow.Ellipsis)
                        Spacer(Modifier.height(5.dp))
                        Text("TORMENTA20", color = Color(0xFFE2C58F), fontSize = 9.sp, letterSpacing = 1.6.sp)
                    }
                }
                if (book.id == "livro-base") {
                    Surface(
                        modifier = Modifier.align(Alignment.TopEnd).padding(9.dp),
                        color = Color(0xFFD4B16D),
                        contentColor = Color(0xFF30200E),
                        shape = RoundedCornerShape(6.dp)
                    ) {
                        Text(
                            "JOGO DO ANO",
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                            fontSize = 9.sp,
                            fontWeight = FontWeight.Bold,
                            letterSpacing = 0.45.sp
                        )
                    }
                }
            }
            Column(
                Modifier.fillMaxWidth().height(178.dp).padding(horizontal = 12.dp, vertical = 11.dp)
            ) {
                Text(
                    book.title,
                    color = MaterialTheme.colorScheme.onSurface,
                    fontFamily = EditorialFont,
                    fontWeight = FontWeight.SemiBold,
                    fontSize = 15.sp,
                    lineHeight = 19.sp,
                    maxLines = 2,
                    minLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
                Spacer(Modifier.height(6.dp))
                Text(
                    book.category,
                    color = MaterialTheme.colorScheme.secondary,
                    fontSize = 11.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Spacer(Modifier.weight(1f))
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    OutlinedButton(
                        onClick = onDetails,
                        modifier = Modifier.weight(0.88f).height(36.dp),
                        shape = RoundedCornerShape(9.dp),
                        contentPadding = PaddingValues(horizontal = 4.dp, vertical = 0.dp)
                    ) {
                        Text("Detalhes", fontSize = 11.sp, maxLines = 1)
                    }
                    Button(
                        onClick = onOpen,
                        modifier = Modifier.weight(1.12f).height(36.dp),
                        shape = RoundedCornerShape(9.dp),
                        contentPadding = PaddingValues(horizontal = 4.dp, vertical = 0.dp)
                    ) {
                        Text("Abrir livro", fontSize = 11.sp, maxLines = 1)
                    }
                }
            }
        }
    }
}

@Composable
private fun BookDetailsDialog(
    book: Book,
    onDismiss: () -> Unit,
    onOpen: () -> Unit,
    onOpenOfficialPage: (String) -> Unit
) {
    val cover = rememberAsset(book.coverAsset)
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(book.title, color = MaterialTheme.colorScheme.onSurface, fontFamily = EditorialFont, fontWeight = FontWeight.Bold) },
        text = {
            Column(
                modifier = Modifier.widthIn(min = 280.dp, max = 500.dp).heightIn(max = 470.dp).verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(11.dp)
            ) {
                if (cover != null) {
                    Image(
                        bitmap = cover,
                        contentDescription = "Capa: ${book.title}",
                        modifier = Modifier.heightIn(max = 215.dp).fillMaxWidth(),
                        contentScale = ContentScale.Fit
                    )
                }
                Text(book.category, color = MaterialTheme.colorScheme.secondary, fontWeight = FontWeight.SemiBold, fontSize = 13.sp)
                if (book.editionInfo.isNotBlank()) {
                    Text(
                        book.editionInfo,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Medium
                    )
                }
                Text(book.description.ifBlank { "Publicação do acervo Tormenta20." }, color = MaterialTheme.colorScheme.onSurface, fontSize = 14.sp, lineHeight = 21.sp)
                if (book.authors.isNotBlank()) {
                    Text("Autores: ${book.authors}", color = MaterialTheme.colorScheme.onSurfaceVariant, fontSize = 12.sp, lineHeight = 18.sp)
                }
                Text("Disponível para leitura neste aplicativo.", color = MaterialTheme.colorScheme.tertiary, fontSize = 12.sp)
            }
        },
        confirmButton = {
            Button(onClick = onOpen) { Text("Abrir livro") }
        },
        dismissButton = {
            Row(verticalAlignment = Alignment.CenterVertically) {
                if (book.officialPageUrl.isNotBlank()) {
                    TextButton(onClick = { onOpenOfficialPage(book.officialPageUrl) }) { Text("Página da editora") }
                }
                TextButton(onClick = onDismiss) { Text("Fechar") }
            }
        }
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
    val bookById = books.associateBy { it.id }
    val canRead = browserReady && activeTabId != null

    Column(
        Modifier.fillMaxWidth().background(MaterialTheme.colorScheme.surface)
            .padding(horizontal = 10.dp, vertical = 5.dp)
    ) {
        if (notice != null) {
            Surface(
                modifier = Modifier.fillMaxWidth().padding(bottom = 5.dp),
                color = MaterialTheme.colorScheme.tertiaryContainer,
                contentColor = MaterialTheme.colorScheme.onTertiaryContainer,
                shape = RoundedCornerShape(8.dp)
            ) {
                Row(
                    Modifier.fillMaxWidth().padding(horizontal = 10.dp, vertical = 5.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(notice, modifier = Modifier.weight(1f), fontSize = 12.sp)
                    TextButton(onClick = onDismissNotice) { Text("Fechar") }
                }
            }
        }
        if (focusMode) {
            Row(
                Modifier.fillMaxWidth().padding(vertical = 5.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("Modo foco ativo", modifier = Modifier.weight(1f), color = MaterialTheme.colorScheme.onSurfaceVariant, fontSize = 12.sp)
                TextButton(onClick = onToggleFocusMode) { Text("Sair do foco") }
            }
        } else {
        Row(
            Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
            verticalAlignment = Alignment.CenterVertically
        ) {
            tabs.forEach { tab ->
                val bookName = bookById[tab.bookId]?.title ?: "Livro removido"
                val sameBookSessions = tabs.filter { it.bookId == tab.bookId }
                val displayName = if (sameBookSessions.size > 1) {
                    "$bookName ${sameBookSessions.indexOfFirst { it.id == tab.id } + 1}"
                } else bookName
                Surface(
                    color = if (tab.id == activeTabId) MaterialTheme.colorScheme.primaryContainer
                    else if (splitView && splitAllowed && tab.id == secondaryTabId) MaterialTheme.colorScheme.secondaryContainer
                    else MaterialTheme.colorScheme.surfaceVariant,
                    contentColor = if (tab.id == activeTabId) MaterialTheme.colorScheme.onPrimaryContainer
                    else MaterialTheme.colorScheme.onSurfaceVariant,
                    shape = RoundedCornerShape(topStart = 9.dp, topEnd = 9.dp),
                    modifier = Modifier.padding(end = 5.dp)
                ) {
                    Row(
                        Modifier.padding(start = 11.dp, end = 4.dp, top = 3.dp, bottom = 3.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            displayName,
                            fontSize = 13.sp,
                            maxLines = 1,
                            modifier = Modifier.clickable { onActivateTab(tab.id) }.padding(vertical = 5.dp)
                        )
                        Spacer(Modifier.width(5.dp))
                        ReaderIconAction(
                            icon = "close",
                            tooltip = "Fechar $bookName",
                            size = 28.dp,
                            onClick = { onCloseTab(tab.id) }
                        )
                    }
                }
            }
        }
        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
        Row(
            Modifier.fillMaxWidth().padding(top = 4.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            val status = when {
                !browserReady -> "Preparando a leitura…"
                readerSnapshot == null -> "Conectando ao leitor…"
                else -> readerSnapshot.pageLabel.ifBlank { "Leitura ativa" }
            }
            Text(
                status,
                modifier = Modifier.fillMaxWidth(),
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                fontSize = 11.sp,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
        ReaderAppMenu(
            books = books,
            tabs = tabs,
            activeTabId = activeTabId,
            splitView = splitView,
            splitAllowed = splitAllowed,
            focusMode = focusMode,
            isWindowMaximized = isWindowMaximized,
            snapshot = readerSnapshot,
            annotations = readerAnnotations,
            canRead = canRead,
            onSaveAnnotation = onSaveCurrentAnnotation,
            onDeleteAnnotation = onDeleteAnnotation,
            onOpenLibrary = { onPageChange(AppDestination.LIBRARY) },
            onOpenSettings = { onPageChange(AppDestination.SETTINGS) },
            onDuplicate = onDuplicateActiveBook,
            onSelectSecondary = onSelectSecondaryTab,
            onToggleSplit = onToggleSplitView,
            onToggleFocus = onToggleFocusMode,
            onToggleWindowMaximize = onToggleWindowMaximize
        )
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun ReaderIconAction(
    icon: String,
    tooltip: String,
    enabled: Boolean = true,
    selected: Boolean = false,
    size: androidx.compose.ui.unit.Dp = 32.dp,
    onClick: () -> Unit
) {
    Box(
        Modifier.size(size)
            .clip(CircleShape)
            .combinedClickable(enabled = enabled, onClick = onClick)
            .semantics { contentDescription = tooltip },
        contentAlignment = Alignment.Center
    ) {
        Box(
            Modifier.size(if (size < 34.dp) size - 6.dp else 32.dp).clip(CircleShape)
                .background(
                    when {
                        selected -> MaterialTheme.colorScheme.primaryContainer
                        else -> Color.Transparent
                    }
                ),
            contentAlignment = Alignment.Center
        ) {
            ReaderGlyph(
                name = icon,
                tint = when {
                    !enabled -> MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.38f)
                    selected -> MaterialTheme.colorScheme.onPrimaryContainer
                    else -> MaterialTheme.colorScheme.onSurfaceVariant
                },
                modifier = Modifier.size(if (size < 34.dp) 15.dp else 19.dp)
            )
        }
    }
}

/** Ícones vetoriais leves desenhados no Canvas; não adicionam dependência de pacote de ícones. */
@Composable
private fun ReaderGlyph(name: String, tint: Color, modifier: Modifier = Modifier.size(19.dp)) {
    Canvas(modifier) {
        val stroke = 1.8.dp.toPx()
        val centerY = size.height / 2f
        fun line(x1: Float, y1: Float, x2: Float, y2: Float) {
            drawLine(tint, Offset(x1, y1), Offset(x2, y2), strokeWidth = stroke, cap = StrokeCap.Round)
        }
        when (name) {
            "close" -> {
                line(size.width * 0.28f, size.height * 0.28f, size.width * 0.72f, size.height * 0.72f)
                line(size.width * 0.72f, size.height * 0.28f, size.width * 0.28f, size.height * 0.72f)
            }
            "more" -> {
                val radius = minOf(size.width, size.height) * 0.075f
                listOf(0.22f, 0.50f, 0.78f).forEach { x ->
                    drawCircle(tint, radius, Offset(size.width * x, centerY))
                }
            }
            else -> drawCircle(tint, minOf(size.width, size.height) * 0.30f, Offset(size.width / 2f, centerY), style = Stroke(stroke))
        }
    }
}

@Composable
private fun ReaderAppMenu(
    books: List<Book>,
    tabs: List<SavedBrowserTab>,
    activeTabId: String?,
    splitView: Boolean,
    splitAllowed: Boolean,
    focusMode: Boolean,
    isWindowMaximized: Boolean,
    snapshot: ReaderRuntimeSnapshot?,
    annotations: List<ReaderAnnotation>,
    canRead: Boolean,
    onSaveAnnotation: (String) -> Unit,
    onDeleteAnnotation: (String) -> Unit,
    onOpenLibrary: () -> Unit,
    onOpenSettings: () -> Unit,
    onDuplicate: () -> Unit,
    onSelectSecondary: (String) -> Unit,
    onToggleSplit: () -> Unit,
    onToggleFocus: () -> Unit,
    onToggleWindowMaximize: () -> Unit
) {
    var activePanel by remember { mutableStateOf<ReaderAppCommand?>(null) }
    var menuExpanded by remember { mutableStateOf(false) }
    var annotationText by remember { mutableStateOf("") }
    val currentPage = snapshot?.currentPage
    val otherTabs = tabs.filter { it.id != activeTabId }

    Card(Modifier.fillMaxWidth().padding(top = 5.dp, bottom = 2.dp)) {
        Column(Modifier.fillMaxWidth().padding(horizontal = 6.dp, vertical = 4.dp)) {
            if (activePanel == null) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(5.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    TextButton(
                        onClick = onOpenLibrary,
                        contentPadding = PaddingValues(horizontal = 9.dp, vertical = 4.dp)
                    ) { Text("Biblioteca", fontSize = 12.sp, maxLines = 1) }
                    TextButton(
                        enabled = splitView || (otherTabs.isNotEmpty() && splitAllowed),
                        onClick = onToggleSplit,
                        contentPadding = PaddingValues(horizontal = 9.dp, vertical = 4.dp)
                    ) {
                        Text(
                            if (splitView) "Encerrar divisão" else "Dividir leitura",
                            fontSize = 12.sp,
                            maxLines = 1
                        )
                    }
                    Spacer(Modifier.weight(1f))
                    TextButton(
                        onClick = { menuExpanded = !menuExpanded },
                        contentPadding = PaddingValues(horizontal = 9.dp, vertical = 4.dp)
                    ) { Text(if (menuExpanded) "Fechar opções" else "Mais opções", fontSize = 12.sp, maxLines = 1) }
                }

                // O painel ocupa espaço no cabeçalho em vez de abrir um Popup.
                // No Desktop, isso impede a sobreposição do popup pela superfície Swing/JCEF.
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
                                            ReaderAppCommand.TOGGLE_FULLSCREEN -> if (isWindowMaximized) "Restaurar janela" else "Maximizar janela"
                                            ReaderAppCommand.SHOW_ANNOTATIONS -> "Anotações (${annotations.size})"
                                            else -> command.label
                                        }
                                        TextButton(
                                            modifier = Modifier.weight(1f),
                                            enabled = enabled,
                                            contentPadding = PaddingValues(horizontal = 6.dp, vertical = 4.dp),
                                            onClick = {
                                                menuExpanded = false
                                                when (command) {
                                                    ReaderAppCommand.DUPLICATE_SESSION -> onDuplicate()
                                                    ReaderAppCommand.CHOOSE_SECONDARY -> activePanel = command
                                                    ReaderAppCommand.ANNOTATE_PAGE -> {
                                                        annotationText = ""
                                                        activePanel = command
                                                    }
                                                    ReaderAppCommand.SHOW_ANNOTATIONS -> activePanel = command
                                                    ReaderAppCommand.TOGGLE_FOCUS -> onToggleFocus()
                                                    ReaderAppCommand.TOGGLE_FULLSCREEN -> onToggleWindowMaximize()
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

            if (activePanel != null) {
                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                Row(
                    Modifier.fillMaxWidth().padding(top = 5.dp),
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
                        Column(
                            Modifier.fillMaxWidth().heightIn(max = 150.dp).verticalScroll(rememberScrollState())
                        ) {
                            otherTabs.forEach { tab ->
                                val title = books.firstOrNull { it.id == tab.bookId }?.title ?: "Livro removido"
                                TextButton(
                                    modifier = Modifier.fillMaxWidth(),
                                    onClick = { onSelectSecondary(tab.id); activePanel = null }
                                ) { Text(title, maxLines = 1, overflow = TextOverflow.Ellipsis) }
                            }
                        }
                    }
                    ReaderAppCommand.ANNOTATE_PAGE -> {
                        Column(
                            Modifier.fillMaxWidth().padding(bottom = 4.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            OutlinedTextField(
                                value = annotationText,
                                onValueChange = { annotationText = it },
                                modifier = Modifier.fillMaxWidth(),
                                minLines = 2,
                                maxLines = 4,
                                placeholder = { Text("Escreva sua anotação") }
                            )
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                Button(
                                    enabled = annotationText.isNotBlank(),
                                    onClick = {
                                        onSaveAnnotation(annotationText)
                                        activePanel = null
                                    }
                                ) { Text("Salvar anotação") }
                                TextButton(onClick = { activePanel = null }) { Text("Cancelar") }
                            }
                        }
                    }
                    ReaderAppCommand.SHOW_ANNOTATIONS -> {
                        Column(
                            Modifier.fillMaxWidth().heightIn(max = 180.dp).verticalScroll(rememberScrollState()),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            annotations.sortedBy { it.pageNumber }.forEach { item ->
                                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                    Text(
                                        "Página ${item.pageLabel.ifBlank { item.pageNumber.toString() }}",
                                        fontWeight = FontWeight.SemiBold,
                                        fontSize = 12.sp
                                    )
                                    Text(item.text, color = MaterialTheme.colorScheme.onSurfaceVariant, fontSize = 12.sp)
                                    Row {
                                        TextButton(onClick = { onDeleteAnnotation(item.id) }) { Text("Excluir") }
                                    }
                                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                                }
                            }
                        }
                    }
                    ReaderAppCommand.ABOUT -> {
                        Text(
                            "Versão 1.2.0 · Biblioteca e sessões de leitura para publicações Tormenta20. " +
                                "Os controles de leitura e a apresentação do livro pertencem ao AnyFlip.",
                            modifier = Modifier.fillMaxWidth().padding(bottom = 6.dp),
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
private fun SettingsScreen(
    settings: AppSettings,
    onSave: (AppSettings) -> Unit,
    onClearSession: () -> Unit
) {
    var confirmClearSession by remember { mutableStateOf(false) }

    BoxWithConstraints(Modifier.fillMaxSize()) {
        val narrow = maxWidth < 620.dp
        Column(
            Modifier.fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = if (narrow) 14.dp else 34.dp, vertical = if (narrow) 14.dp else 28.dp)
        ) {
            Text(
                "Configurações",
                style = MaterialTheme.typography.headlineMedium.copy(fontFamily = EditorialFont),
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onBackground
            )
            Text("Preferências de leitura e aparência.", color = MaterialTheme.colorScheme.onSurfaceVariant, fontSize = 15.sp)
            Spacer(Modifier.height(22.dp))

            Card(Modifier.widthIn(max = 820.dp).fillMaxWidth()) {
                Column(Modifier.padding(22.dp), verticalArrangement = Arrangement.spacedBy(18.dp)) {
                    Text("Aparência", fontSize = 18.sp, fontWeight = FontWeight.SemiBold, color = MaterialTheme.colorScheme.onSurface)
                    Text("Escolha como a Biblioteca de Arton aparece.", fontSize = 14.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        FilterChip(
                            selected = settings.darkTheme,
                            onClick = { onSave(settings.copy(darkTheme = true)) },
                            label = { Text("Tema escuro") }
                        )
                        FilterChip(
                            selected = !settings.darkTheme,
                            onClick = { onSave(settings.copy(darkTheme = false)) },
                            label = { Text("Tema claro") }
                        )
                    }
                    HorizontalDivider()
                    if (narrow) {
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Text("Continuar de onde parei", fontWeight = FontWeight.SemiBold, fontSize = 16.sp, color = MaterialTheme.colorScheme.onSurface)
                            Text("Ao abrir o aplicativo, restaura os livros que estavam em suas abas.", color = MaterialTheme.colorScheme.onSurfaceVariant, fontSize = 14.sp)
                            Switch(checked = settings.restoreSession, onCheckedChange = { onSave(settings.copy(restoreSession = it)) })
                        }
                    } else Row(verticalAlignment = Alignment.CenterVertically) {
                        Column(Modifier.weight(1f)) {
                            Text("Continuar de onde parei", fontWeight = FontWeight.SemiBold, fontSize = 16.sp, color = MaterialTheme.colorScheme.onSurface)
                            Spacer(Modifier.height(3.dp))
                            Text("Ao abrir o aplicativo, restaura os livros que estavam em suas abas.", color = MaterialTheme.colorScheme.onSurfaceVariant, fontSize = 14.sp)
                        }
                        Switch(checked = settings.restoreSession, onCheckedChange = { onSave(settings.copy(restoreSession = it)) })
                    }
                    HorizontalDivider()
                    if (narrow) {
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Text("Limpar sessão de leitura", fontWeight = FontWeight.SemiBold, fontSize = 15.sp, color = MaterialTheme.colorScheme.onSurface)
                            Text("Fecha as abas salvas neste computador.", color = MaterialTheme.colorScheme.onSurfaceVariant, fontSize = 14.sp)
                            OutlinedButton(onClick = { confirmClearSession = true }) { Text("Limpar sessão") }
                        }
                    } else Row(verticalAlignment = Alignment.CenterVertically) {
                        Column(Modifier.weight(1f)) {
                            Text("Limpar sessão de leitura", fontWeight = FontWeight.SemiBold, fontSize = 15.sp, color = MaterialTheme.colorScheme.onSurface)
                            Text("Fecha as abas salvas neste computador.", color = MaterialTheme.colorScheme.onSurfaceVariant, fontSize = 14.sp)
                        }
                        OutlinedButton(onClick = { confirmClearSession = true }) { Text("Limpar sessão") }
                    }
                }
            }
        }
    }

    if (confirmClearSession) {
        AlertDialog(
            onDismissRequest = { confirmClearSession = false },
            title = { Text("Limpar a sessão de leitura?") },
            text = { Text("As abas salvas serão fechadas. O catálogo de livros não será alterado.") },
            confirmButton = {
                Button(onClick = {
                    onClearSession()
                    confirmClearSession = false
                }) { Text("Limpar sessão") }
            },
            dismissButton = { TextButton(onClick = { confirmClearSession = false }) { Text("Cancelar") }
            }
        )
    }
}
