package br.com.tormenta.companion.browser

/**
 * Adaptado de LivroWebViewFragment.kt do Tormenta-App Android.
 * Os seletores originais foram mantidos, incluindo as exceções do flipbook.
 */
object AdCleaner {
    private val blockedDomains = setOf(
        "doubleclick.net", "googlesyndication.com", "googleadservices.com",
        "adservice.google", "partner.googleadservices", "amazon-adsystem.com", "criteo.com"
    )

    fun shouldBlockResource(url: String): Boolean {
        val host = runCatching { java.net.URI(url).host?.lowercase().orEmpty() }.getOrDefault("")
        return blockedDomains.any { host == it || host.endsWith(".$it") } ||
            url.contains("google.com/pagead", ignoreCase = true)
    }

    val cleanupScript = """
(function() {
    if (window.__tormentaAdCleanupInstalled) return;
    window.__tormentaAdCleanupInstalled = true;

    function removerSobrepostos() {
        var fixos = document.querySelectorAll(
            '[style*="position: fixed"][style*="bottom"], [style*="position: sticky"][style*="bottom"]'
        );
        fixos.forEach(function(el) {
            var pertenceAoLeitor = el.closest('#flipbook') || el.closest('.flipbook');
            if (!pertenceAoLeitor) el.remove();
        });

        var overlays = document.querySelectorAll(
            '[style*="position: fixed"][style*="z-index"], [style*="position: absolute"][style*="z-index"]'
        );
        overlays.forEach(function(el) {
            var bg = window.getComputedStyle(el).backgroundColor;
            var isOverlay = bg.includes('rgba(0,0,0,') || bg.includes('#000') ||
                bg.includes('black') || bg.includes('white');
            var pertenceAoLeitor = el.closest('#flipbook') || el.closest('.flipbook');
            if (!pertenceAoLeitor && isOverlay && el.offsetHeight > 100 && el.offsetWidth > 100) el.remove();
        });

        var popups = document.querySelectorAll(
            '[class*="modal"], [class*="popup"], [class*="overlay"], ' +
            '[id*="modal"], [id*="popup"], [id*="overlay"]'
        );
        popups.forEach(function(el) {
            if (!el.closest('#flipbook') && !el.closest('.flipbook')) el.remove();
        });

        var banners = document.querySelectorAll(
            'div[style*="height: 60px"], div[style*="height: 90px"], div[style*="height: 250px"]'
        );
        banners.forEach(function(el) {
            var pertenceAoLeitor = el.closest('#flipbook') || el.closest('.flipbook');
            if (el.offsetParent !== null && !pertenceAoLeitor) el.remove();
        });

        var iframes = document.querySelectorAll(
            'iframe[src*="doubleclick"], iframe[src*="googlesyndication"], iframe[src*="google.com/pagead"]'
        );
        iframes.forEach(function(el) { el.remove(); });
    }

    removerSobrepostos();
    var observer = new MutationObserver(function() { removerSobrepostos(); });
    observer.observe(document.documentElement || document.body, { childList: true, subtree: true });
    setTimeout(removerSobrepostos, 2000);
    setTimeout(removerSobrepostos, 5000);
})();
    """.trimIndent()
}
