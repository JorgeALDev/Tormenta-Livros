package br.com.tormenta.companion.domain.model

/** Classes de largura baseadas no espaço disponível, não no modelo do aparelho. */
enum class ReaderWindowSize {
    COMPACT,
    MEDIUM,
    EXPANDED,
    LARGE
}

object ReaderLayoutPolicy {
    /** Largura mínima planejada para cada publicação quando dois livros estão visíveis. */
    const val MIN_SPLIT_PANE_WIDTH_DP = 480f
    const val SPLIT_DIVIDER_WIDTH_DP = 6f

    /** Limites do divisor: nenhum livro pode receber menos de 35% da área. */
    const val MIN_SPLIT_PROPORTION = 0.35f
    const val MAX_SPLIT_PROPORTION = 0.65f

    /** Duas publicações precisam caber lado a lado, além do divisor central. */
    const val MIN_SPLIT_WINDOW_WIDTH_DP =
        MIN_SPLIT_PANE_WIDTH_DP * 2f + SPLIT_DIVIDER_WIDTH_DP

    fun windowSize(widthDp: Float): ReaderWindowSize = when {
        widthDp < 600f -> ReaderWindowSize.COMPACT
        widthDp < 840f -> ReaderWindowSize.MEDIUM
        widthDp < 1200f -> ReaderWindowSize.EXPANDED
        else -> ReaderWindowSize.LARGE
    }

    /**
     * A divisão só é permitida quando cada livro pode manter pelo menos 480 dp
     * de largura útil. Em janelas menores, o segundo livro permanece aberto
     * como aba e volta a aparecer quando houver espaço suficiente.
     */
    fun supportsSplitView(widthDp: Float, heightDp: Float): Boolean =
        widthDp >= MIN_SPLIT_WINDOW_WIDTH_DP && heightDp >= 480f

    /** Duas publicações simultâneas; outras sessões permanecem abertas em abas. */
    fun maxVisibleReaders(widthDp: Float, heightDp: Float): Int =
        if (supportsSplitView(widthDp, heightDp)) 2 else 1

    /** Mantém proporções válidas entre 35/65 e 65/35. */
    fun clampSplitProportion(proportion: Float): Float =
        proportion.coerceIn(MIN_SPLIT_PROPORTION, MAX_SPLIT_PROPORTION)

    fun usesNavigationRail(widthDp: Float): Boolean = widthDp >= 720f
}
