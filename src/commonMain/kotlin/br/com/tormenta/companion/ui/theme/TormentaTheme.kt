package br.com.tormenta.companion.ui.theme

import androidx.compose.material3.ColorScheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.ui.graphics.Color

/**
 * Paleta visual oficial compartilhada entre Android e Desktop.
 * Componentes de cada plataforma podem adaptar densidade e disposição,
 * mas não devem redefinir as cores principais do aplicativo.
 */
fun tormentaColorScheme(darkTheme: Boolean): ColorScheme = if (darkTheme) {
    darkColorScheme(
        primary = Color(0xFF9C4654),
        onPrimary = Color(0xFFFFFFFF),
        primaryContainer = Color(0xFF49242D),
        onPrimaryContainer = Color(0xFFFFE9E8),
        secondary = Color(0xFFD0AD6B),
        onSecondary = Color(0xFF2D2111),
        tertiary = Color(0xFF9EB79E),
        background = Color(0xFF151417),
        onBackground = Color(0xFFF0EAE4),
        surface = Color(0xFF211E22),
        onSurface = Color(0xFFF0EAE4),
        surfaceVariant = Color(0xFF302A2F),
        onSurfaceVariant = Color(0xFFC7BBC0),
        outline = Color(0xFF6B5B61),
        outlineVariant = Color(0xFF453A40),
        error = Color(0xFFE68B83)
    )
} else {
    lightColorScheme(
        primary = Color(0xFF773642),
        onPrimary = Color(0xFFFFFFFF),
        primaryContainer = Color(0xFFF0D8DC),
        onPrimaryContainer = Color(0xFF38151D),
        secondary = Color(0xFF795922),
        onSecondary = Color(0xFFFFFFFF),
        tertiary = Color(0xFF426344),
        background = Color(0xFFF3EFE8),
        onBackground = Color(0xFF2A2523),
        surface = Color(0xFFFFFCF7),
        onSurface = Color(0xFF2A2523),
        surfaceVariant = Color(0xFFEAE2D9),
        onSurfaceVariant = Color(0xFF615852),
        outline = Color(0xFF8C7E74),
        outlineVariant = Color(0xFFD8CEC3)
    )
}
