package br.com.tormenta.companion.domain.service

/**
 * Política compartilhada para identificar recursos publicitários conhecidos e limpar
 * apenas contêineres DOM que se identificam explicitamente como publicidade.
 *
 * A política não remove anúncios sem identificação, elementos de marca, controles
 * do leitor ou conteúdo das páginas. Ela também produz um diagnóstico limitado de
 * possíveis espaços publicitários vazios para que os seletores reais possam ser
 * identificados sem recorrer a heurísticas destrutivas por posição/tamanho.
 */
object ReaderAdPolicy {
    private val blockedHosts = setOf(
        "doubleclick.net",
        "googlesyndication.com",
        "googleadservices.com",
        "amazon-adsystem.com",
        "criteo.com"
    )

    fun shouldBlockResource(url: String): Boolean {
        val normalized = url.trim().lowercase()
        val schemeSeparator = normalized.indexOf("://")
        if (schemeSeparator < 0) return normalized.contains("google.com/pagead")

        val authorityAndPath = normalized.substring(schemeSeparator + 3)
        val authority = authorityAndPath.substringBefore('/').substringBefore('?').substringBefore('#')
        if (authority.isBlank() || '@' in authority) return false

        val host = authority.substringBefore(':').trimEnd('.')
        val path = authorityAndPath.substring(authority.length).substringBefore('?').substringBefore('#')
        val knownAdService = host == "adservice.google" || host.startsWith("adservice.google.") ||
            host == "partner.googleadservices" || host.startsWith("partner.googleadservices.")
        return knownAdService || blockedHosts.any { host == it || host.endsWith(".$it") } ||
            ((host == "google.com" || host.endsWith(".google.com")) && path.startsWith("/pagead"))
    }

    /**
     * Script executado em documentos AnyFlip. A remoção é baseada em identidade
     * explícita de anúncio, não em posição, dimensões ou cor do elemento.
     *
     * Diferença importante em relação à versão anterior: um anúncio identificado
     * dentro do contêiner geral `.flipbook` pode ser removido. Só são protegidos o
     * contêiner do livro, as páginas, as áreas de navegação e os controles nativos.
     */
    val cleanupScript: String = """
        (function () {
            'use strict';
            var VERSION = 6;
            if (window.__tormentaAdCleaner && window.__tormentaAdCleaner.version === VERSION) {
                window.__tormentaAdCleaner.scan(document);
                window.__tormentaAdCleaner.reportDiagnostics();
                return;
            }
            if (window.__tormentaAdCleaner && typeof window.__tormentaAdCleaner.disconnect === 'function') {
                window.__tormentaAdCleaner.disconnect();
            }

            var blockedHosts = [
                'doubleclick.net', 'googlesyndication.com', 'googleadservices.com',
                'amazon-adsystem.com', 'criteo.com'
            ];
            var candidateSelector = 'iframe[src], [id], [class], [data-ad], [data-ad-slot], [data-ad-client], [data-google-query-id], ins.adsbygoogle';
            var adIdentity = /(^|[\s_-])(ad|ads|advert|advertisement|advertising|adcontainer|ad-container|adbanner|ad-banner|adpopup|ad-popup|adslot|ad-slot|adunit|ad-unit|adsbygoogle|sponsored)([\s_-]|$)|doubleclick|googlesyndication|googleadservices|adservice|amazon-adsystem|criteo/i;
            var brandIdentity = /(^|[\s_-])(logo|brand|branding|attribution|copyright|watermark)([\s_-]|$)|anyflip/i;
            var protectedContentSelector = [
                '.page', '.page-wrapper', '.page-content', '.book-page', '.turn-page',
                '[data-page]', '[data-page-number]', 'canvas',
                '.toolbar', '#toolbar', '[role="toolbar"]', '.viewer-controls',
                '.navigation-controls', '.nav-controls', '.pagination-controls'
            ].join(',');
            var flipbookSelector = '#flipbook, .flipbook, [data-flipbook], [data-role="flipbook"]';
            var pending = false;
            var lastDiagnosticSignature = '';
            var lastDiagnosticAt = 0;

            function identityOf(element) {
                return ((element.id || '') + ' ' +
                    (typeof element.className === 'string' ? element.className : '') + ' ' +
                    (element.getAttribute('aria-label') || '') + ' ' +
                    (element.getAttribute('title') || '') + ' ' +
                    (element.getAttribute('data-testid') || '')).toLowerCase();
            }

            function isBlockedUrl(value) {
                if (!value) return false;
                try {
                    var parsed = new URL(value, document.baseURI);
                    var host = parsed.hostname.toLowerCase();
                    var knownAdService = host === 'adservice.google' || host.startsWith('adservice.google.') ||
                        host === 'partner.googleadservices' || host.startsWith('partner.googleadservices.');
                    return knownAdService || blockedHosts.some(function (domain) {
                        return host === domain || host.endsWith('.' + domain);
                    }) || ((host === 'google.com' || host.endsWith('.google.com')) && parsed.pathname.toLowerCase().startsWith('/pagead'));
                } catch (_) {
                    return /doubleclick\.net|googlesyndication\.com|googleadservices\.com|adservice\.google|partner\.googleadservices|amazon-adsystem\.com|criteo\.com/i.test(value);
                }
            }

            function belongsToFlipbook(element) {
                try { return !!element.closest(flipbookSelector); }
                catch (_) { return false; }
            }

            function containsFlipbook(element) {
                try { return !!element.querySelector(flipbookSelector); }
                catch (_) { return false; }
            }

            function isPlatformBrand(element) {
                return brandIdentity.test(identityOf(element));
            }

            function hasAdMetadata(element) {
                if (!element || !element.getAttribute) return false;
                return element.hasAttribute('data-ad') || element.hasAttribute('data-ad-slot') ||
                    element.hasAttribute('data-ad-client') || element.hasAttribute('data-google-query-id') ||
                    (element.matches && element.matches('ins.adsbygoogle, .adsbygoogle, [id^="google_ads_iframe"]'));
            }

            function isExplicitAdElement(element) {
                if (!element || !element.matches) return false;
                if (element.tagName === 'IFRAME' && isBlockedUrl(element.getAttribute('src'))) return true;
                return hasAdMetadata(element) || adIdentity.test(identityOf(element));
            }

            function isProtectedReaderContent(element) {
                if (!element || !element.matches) return true;
                if (element.matches(flipbookSelector)) return true;
                try {
                    if (element.matches(protectedContentSelector) || element.closest(protectedContentSelector)) return true;
                } catch (_) {}
                return false;
            }

            function shouldRemove(element) {
                if (!element || element.nodeType !== 1 || !element.isConnected) return false;
                if (element === document.documentElement || element === document.body) return false;
                if (containsFlipbook(element) || isPlatformBrand(element)) return false;

                // Sem identidade publicitária explícita, nada é removido.
                if (!isExplicitAdElement(element)) return false;

                // Protege páginas e ferramentas mesmo quando estão dentro do contêiner
                // global do flipbook. Um slot identificado como anúncio, que seja irmão
                // das páginas/controles, pode ser removido sem ocultar a publicação.
                if (isProtectedReaderContent(element)) return false;
                return true;
            }

            function inspect(element) {
                if (shouldRemove(element)) {
                    var identity = identityOf(element).slice(0, 160);
                    element.remove();
                    try { console.info('[TL_AD_CLEANUP] Removido elemento identificado como anúncio:', identity); }
                    catch (_) {}
                }
            }

            function scan(root) {
                if (!root) return;
                if (root.nodeType === 1) inspect(root);
                var nodes;
                try { nodes = root.querySelectorAll(candidateSelector); } catch (_) { return; }
                for (var i = 0; i < nodes.length; i++) inspect(nodes[i]);
            }

            function elementPath(element) {
                var parts = [];
                var current = element;
                for (var depth = 0; current && depth < 4 && current !== document.body; depth++, current = current.parentElement) {
                    var part = current.tagName.toLowerCase();
                    if (current.id) part += '#' + current.id;
                    if (typeof current.className === 'string' && current.className.trim()) {
                        part += '.' + current.className.trim().replace(/\s+/g, '.').slice(0, 90);
                    }
                    parts.push(part);
                }
                return parts.join(' < ');
            }

            function hasCloseControl(element) {
                try {
                    var closeIdentity = /(^|[\s_-])(close|dismiss|fechar|fechamento)([\s_-]|$)/i;
                    var controlSelector = 'button, [role="button"], a';
                    var controls = [];
                    // Inclui o próprio elemento: o botão X do anúncio pode ser irmão
                    // do retângulo vazio, e querySelectorAll não inclui o nó consultado.
                    if (element.matches && element.matches(controlSelector)) controls.push(element);
                    var descendants = element.querySelectorAll(controlSelector);
                    for (var index = 0; index < descendants.length; index++) controls.push(descendants[index]);
                    for (var controlIndex = 0; controlIndex < controls.length; controlIndex++) {
                        var control = controls[controlIndex];
                        var description = identityOf(control) + ' ' +
                            (control.getAttribute('aria-label') || '') + ' ' +
                            (control.getAttribute('title') || '') + ' ' +
                            (control.innerText || control.textContent || '').trim();
                        if (closeIdentity.test(description) || /^[x×✕]$/i.test(description.trim())) return true;
                    }
                    return false;
                } catch (_) { return false; }
            }

            function hasNearbyCloseControl(element) {
                if (hasCloseControl(element)) return true;
                var parent = element && element.parentElement;
                if (!parent) return false;
                if (hasCloseControl(parent)) return true;
                var siblings = parent.children || [];
                for (var index = 0; index < siblings.length; index++) {
                    var sibling = siblings[index];
                    if (sibling !== element && hasCloseControl(sibling)) return true;
                }
                return false;
            }

            function isEmptyLightSlot(element, style) {
                var text = (element.innerText || element.textContent || '').replace(/\s+/g, '').trim();
                if (text) return false;
                try {
                    if (element.querySelector('img, svg, canvas, iframe, video, object, embed')) return false;
                } catch (_) { return false; }
                var channels = (style.backgroundColor || '').match(/[0-9.]+/g);
                if (!channels || channels.length < 3) return false;
                var red = Number(channels[0]);
                var green = Number(channels[1]);
                var blue = Number(channels[2]);
                var alpha = channels.length > 3 ? Number(channels[3]) : 1;
                return alpha > 0.1 && red > 225 && green > 225 && blue > 225;
            }

            function reportDiagnostics() {
                if (!document.body) return;
                var now = Date.now();
                if (now - lastDiagnosticAt < 1200) return;
                lastDiagnosticAt = now;
                var nodes;
                try { nodes = document.body.querySelectorAll('div, iframe, aside, section, article, a'); }
                catch (_) { return; }
                var candidates = [];
                // O anúncio/slot costuma ser anexado ao fim do body, depois do leitor.
                // Inspecionamos a cauda para não gastar o limite com milhares de nós das páginas.
                var startIndex = Math.max(0, nodes.length - 1800);
                var viewportWidth = window.innerWidth || document.documentElement.clientWidth || 0;
                var viewportHeight = window.innerHeight || document.documentElement.clientHeight || 0;

                for (var i = startIndex; i < nodes.length; i++) {
                    var element = nodes[i];
                    if (!element.isConnected) continue;
                    var rect;
                    var style;
                    try {
                        rect = element.getBoundingClientRect();
                        style = window.getComputedStyle(element);
                    } catch (_) { continue; }

                    if (rect.width < 200 || rect.height < 32 || rect.height > 280) continue;
                    if (rect.bottom < viewportHeight - 320 || rect.top > viewportHeight + 80) continue;
                    if (rect.right < 0 || rect.left > viewportWidth) continue;

                    var identity = identityOf(element);
                    var iframe = element.tagName === 'IFRAME' ? element : element.querySelector('iframe');
                    var hasFrame = !!iframe;
                    var closeControl = hasNearbyCloseControl(element);
                    var explicitAd = isExplicitAdElement(element);
                    var emptyLightSlot = rect.width >= 260 && isEmptyLightSlot(element, style);
                    var fixedPosition = style.position === 'fixed' || style.position === 'sticky';
                    var centered = Math.abs((rect.left + rect.width / 2) - viewportWidth / 2) < viewportWidth * 0.28;
                    if (!(explicitAd || hasFrame || closeControl || emptyLightSlot || (fixedPosition && centered))) continue;

                    var frameSource = '';
                    if (iframe) frameSource = (iframe.getAttribute('src') || iframe.src || '').slice(0, 260);
                    candidates.push({
                        tag: element.tagName.toLowerCase(),
                        id: (element.id || '').slice(0, 100),
                        className: (typeof element.className === 'string' ? element.className : '').slice(0, 180),
                        rect: [Math.round(rect.left), Math.round(rect.top), Math.round(rect.width), Math.round(rect.height)],
                        position: style.position,
                        zIndex: style.zIndex,
                        background: style.backgroundColor,
                        border: style.border,
                        text: (element.innerText || element.textContent || '').replace(/\s+/g, ' ').trim().slice(0, 90),
                        iframeSrc: frameSource,
                        hasCloseControl: closeControl,
                        explicitAdIdentity: explicitAd,
                        emptyLightSlot: emptyLightSlot,
                        insideFlipbook: belongsToFlipbook(element),
                        path: elementPath(element).slice(0, 300)
                    });
                }

                candidates.sort(function (a, b) {
                    return (b.rect[2] * b.rect[3]) - (a.rect[2] * a.rect[3]);
                });
                candidates = candidates.slice(0, 12);
                var signature = JSON.stringify(candidates);
                if (signature === lastDiagnosticSignature) return;
                lastDiagnosticSignature = signature;

                var message = JSON.stringify({
                    type: 'adDiagnostics',
                    payload: {
                        url: String(window.location.href).slice(0, 260),
                        viewport: [viewportWidth, viewportHeight],
                        candidates: candidates
                    }
                });
                try {
                    if (typeof window.tlQuery === 'function') {
                        window.tlQuery({ request: message, persistent: false, onSuccess: function () {}, onFailure: function () {} });
                        return;
                    }
                } catch (_) {}
                try {
                    if (window.TLAndroidBridge && typeof window.TLAndroidBridge.postMessage === 'function') {
                        window.TLAndroidBridge.postMessage(message);
                    }
                } catch (_) {}
            }

            function scheduleScan(nodes) {
                if (pending) return;
                pending = true;
                window.requestAnimationFrame(function () {
                    pending = false;
                    for (var i = 0; i < nodes.length; i++) scan(nodes[i]);
                    reportDiagnostics();
                });
            }

            var observer = new MutationObserver(function (mutations) {
                var added = [];
                for (var i = 0; i < mutations.length; i++) {
                    var nodes = mutations[i].addedNodes;
                    for (var j = 0; j < nodes.length; j++) {
                        if (nodes[j] && nodes[j].nodeType === 1) added.push(nodes[j]);
                    }
                }
                if (added.length) scheduleScan(added);
            });
            observer.observe(document.documentElement || document.body, { childList: true, subtree: true });
            window.__tormentaAdCleaner = {
                version: VERSION,
                scan: scan,
                reportDiagnostics: reportDiagnostics,
                disconnect: function () { observer.disconnect(); }
            };
            scan(document);
            reportDiagnostics();
            window.setTimeout(function () { scan(document); reportDiagnostics(); }, 1500);
            window.setTimeout(function () { scan(document); reportDiagnostics(); }, 4500);
        })();
    """.trimIndent()
}
