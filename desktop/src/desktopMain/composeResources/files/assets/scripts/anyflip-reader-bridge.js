(function () {
    'use strict';

    var BRIDGE_VERSION = 8;
    if (window.__tormentaReaderBridge && window.__tormentaReaderBridge.version === BRIDGE_VERSION) {
        window.__tormentaReaderBridge.setActive(true);
        window.__tormentaReaderBridge.probe(false);
        return;
    }
    if (window.__tormentaReaderBridge && typeof window.__tormentaReaderBridge.setActive === 'function') {
        // Desliga timers de uma versão anterior antes de registrar a ponte atualizada.
        window.__tormentaReaderBridge.setActive(false);
    }

    var bridge = {
        version: BRIDGE_VERSION,
        active: true,
        timer: null,
        lastSnapshot: '',
        lastState: null,
        rootsCache: null,
        rootsCacheAt: 0,
        cachedPageInput: null,
        cachedPageLabel: null,
        lastFullProbeAt: 0
    };

    function safeText(element) {
        if (!element) return '';
        var parts = [
            element.getAttribute && element.getAttribute('aria-label'),
            element.getAttribute && element.getAttribute('title'),
            element.getAttribute && element.getAttribute('placeholder'),
            element.getAttribute && element.getAttribute('name'),
            element.id,
            typeof element.className === 'string' ? element.className : '',
            element.value,
            element.innerText,
            element.textContent
        ];
        return parts.filter(Boolean).join(' ').replace(/\s+/g, ' ').trim().toLowerCase();
    }

    function visible(element) {
        if (!element || !element.isConnected) return false;
        var view = element.ownerDocument && element.ownerDocument.defaultView;
        if (!view) return false;
        try {
            var style = view.getComputedStyle(element);
            var rect = element.getBoundingClientRect();
            return style.display !== 'none' && style.visibility !== 'hidden' &&
                Number(style.opacity || 1) > 0 && rect.width > 0 && rect.height > 0;
        } catch (_) {
            return false;
        }
    }

    function roots(forceRefresh) {
        var now = Date.now();
        if (!forceRefresh && bridge.rootsCache && now - bridge.rootsCacheAt < 6000) {
            return bridge.rootsCache;
        }
        var result = [];
        var visited = [];
        function visit(doc, depth) {
            if (!doc || depth > 4 || visited.indexOf(doc) >= 0) return;
            visited.push(doc);
            result.push(doc);
            var frames;
            try { frames = doc.querySelectorAll('iframe'); } catch (_) { return; }
            Array.prototype.forEach.call(frames, function (frame) {
                try {
                    var child = frame.contentDocument;
                    if (child && child.documentElement) visit(child, depth + 1);
                } catch (_) {
                    // Frames de outra origem são tratados pelo adaptador nativo do JCEF.
                }
            });
        }
        visit(document, 0);
        bridge.rootsCache = result;
        bridge.rootsCacheAt = now;
        return result;
    }

    function inViewerChrome(element) {
        if (!element || !element.ownerDocument) return false;
        var view = element.ownerDocument.defaultView || window;
        var width = view.innerWidth || 1;
        var height = view.innerHeight || 1;
        var node = element;
        for (var i = 0; node && i < 5; i++, node = node.parentElement) {
            var identity = ((node.id || '') + ' ' +
                (typeof node.className === 'string' ? node.className : '') + ' ' +
                (node.getAttribute && (node.getAttribute('role') || ''))).toLowerCase();
            if (/toolbar|controlbar|page.?control|pagination|viewer.?header|viewer.?footer/.test(identity)) return true;
        }
        var rect;
        try { rect = element.getBoundingClientRect(); } catch (_) { return false; }
        return rect.top <= height * 0.22 || rect.bottom >= height * 0.78 ||
            rect.left <= width * 0.10 || rect.right >= width * 0.90;
    }

    function parsePageLabel() {
        var pattern = /(?:^|\D)(\d{1,6})\s*(?:[-–]\s*(\d{1,6})\s*)?\/\s*(\d{1,7})(?:\D|$)/;
        var best = null;
        roots(false).forEach(function (root) {
            var selector = '[aria-label], [title], [class*="page" i], [id*="page" i], [role="status"]';
            var nodes;
            try { nodes = root.querySelectorAll(selector); } catch (_) { return; }
            Array.prototype.forEach.call(nodes, function (node) {
                if (!visible(node) || !inViewerChrome(node)) return;
                var text = safeText(node);
                if (!text || text.length > 100) return;
                var match = pattern.exec(text);
                if (!match) return;
                var current = parseInt(match[1], 10);
                var second = match[2] ? parseInt(match[2], 10) : null;
                var total = parseInt(match[3], 10);
                if (!Number.isFinite(current) || !Number.isFinite(total) || total < 2 || current < 1 || current > total) return;
                if (second !== null && (!Number.isFinite(second) || second < current || second > total)) return;
                var score = (/page|pagina|current|pagination|status/.test(text) ? 3 : 0) +
                    (/page|pagina|pagination/.test(String(node.className || '') + ' ' + String(node.id || '').toLowerCase()) ? 2 : 0);
                if (!best || score > best.score || (score === best.score && text.length < best.label.length)) {
                    best = { current: current, second: second, total: total, label: match[0].trim(), node: node, score: score };
                }
            });
        });
        bridge.cachedPageLabel = best ? best.node : null;
        return best;
    }

    function findPageInput() {
        if (bridge.cachedPageInput && visible(bridge.cachedPageInput)) {
            var cachedMax = parseInt(bridge.cachedPageInput.max || '0', 10);
            return { element: bridge.cachedPageInput, total: cachedMax > 1 ? cachedMax : null };
        }
        bridge.cachedPageInput = null;
        var candidates = [];
        roots(false).forEach(function (root) {
            var inputs;
            try { inputs = root.querySelectorAll('input:not([type="hidden"]), [contenteditable="true"]'); }
            catch (_) { return; }
            Array.prototype.forEach.call(inputs, function (element) {
                if (!visible(element)) return;
                var type = (element.getAttribute('type') || '').toLowerCase();
                var identity = safeText(element);
                var max = parseInt(element.max || element.getAttribute('max') || '0', 10);
                var numeric = type === 'number' || type === 'text' || type === 'tel' || element.isContentEditable;
                if (!numeric) return;
                var explicitPage = /page|pagina|p[aá]gina/.test(identity);
                // Primeiro reconhecemos rótulos explícitos. O controle pode ficar no
                // centro da barra, fora da região geométrica usada para descobrir
                // controles genéricos nas bordas do viewer.
                if (!explicitPage && (!inViewerChrome(element) || max < 2)) return;
                var currentValue = parseInt(element.value || element.textContent || '', 10);
                var score = (explicitPage ? 8 : 0) + (max > 1 ? 3 : 0) +
                    (/number/.test(type) ? 1 : 0) + (Number.isFinite(currentValue) ? 1 : 0);
                candidates.push({ element: element, score: score, total: max > 1 ? max : null });
            });
        });
        candidates.sort(function (a, b) { return b.score - a.score; });
        var chosen = candidates.length ? candidates[0] : null;
        bridge.cachedPageInput = chosen ? chosen.element : null;
        return chosen ? { element: chosen.element, total: chosen.total } : null;
    }

    function templateSignature() {
        var profile = window.__TL_READER_PROFILE_ID || 'unknown';
        var path = window.__TL_READER_PROFILE_PATH || '';
        return (profile + '|' + path + '|' + window.location.origin + window.location.pathname).slice(0, 300);
    }

    function send(type, payload) {
        var message = JSON.stringify({ type: type, payload: payload });
        if (typeof window.tlQuery === 'function') {
            try {
                window.tlQuery({
                    request: message,
                    persistent: false,
                    onSuccess: function () {},
                    onFailure: function () {}
                });
                return true;
            } catch (_) {}
        }
        try {
            if (window.TLAndroidBridge && typeof window.TLAndroidBridge.postMessage === 'function') {
                window.TLAndroidBridge.postMessage(message);
                return true;
            }
        } catch (_) {}
        return false;
    }

    function restoreLegacyStyles() {
        roots(true).forEach(function (root) {
            var selector = '[data-tl-hidden="1"], [data-tl-unselected-hidden="1"], ' +
                '[data-tl-side-arrow-hidden], [data-tl-toolbar-compact="1"]';
            var nodes;
            try { nodes = root.querySelectorAll(selector); } catch (_) { return; }
            Array.prototype.forEach.call(nodes, function (element) {
                if (!element.dataset) return;
                var data = element.dataset;
                if (data.tlHidden === '1') {
                    var display = data.tlOriginalDisplay || '';
                    var priority = data.tlOriginalDisplayPriority || '';
                    if (display) element.style.setProperty('display', display, priority);
                    else element.style.removeProperty('display');
                    delete data.tlHidden;
                    delete data.tlOriginalDisplay;
                    delete data.tlOriginalDisplayPriority;
                }
                if (data.tlUnselectedHidden === '1') {
                    var unselectedDisplay = data.tlUnselectedOriginalDisplay || '';
                    var unselectedPriority = data.tlUnselectedOriginalPriority || '';
                    if (unselectedDisplay) element.style.setProperty('display', unselectedDisplay, unselectedPriority);
                    else element.style.removeProperty('display');
                    delete data.tlUnselectedHidden;
                    delete data.tlUnselectedOriginalDisplay;
                    delete data.tlUnselectedOriginalPriority;
                }
                if (data.tlSideArrowHidden) {
                    var arrowDisplay = data.tlSideArrowOriginalDisplay || '';
                    var arrowPriority = data.tlSideArrowOriginalPriority || '';
                    if (arrowDisplay) element.style.setProperty('display', arrowDisplay, arrowPriority);
                    else element.style.removeProperty('display');
                    delete data.tlSideArrowHidden;
                    delete data.tlSideArrowOriginalDisplay;
                    delete data.tlSideArrowOriginalPriority;
                }
                if (data.tlToolbarCompact === '1') {
                    var top = data.tlOriginalPaddingTop || '';
                    var bottom = data.tlOriginalPaddingBottom || '';
                    if (top) element.style.setProperty('padding-top', top);
                    else element.style.removeProperty('padding-top');
                    if (bottom) element.style.setProperty('padding-bottom', bottom);
                    else element.style.removeProperty('padding-bottom');
                    delete data.tlToolbarCompact;
                    delete data.tlOriginalPaddingTop;
                    delete data.tlOriginalPaddingBottom;
                }
            });
        });
    }

    function currentSnapshot(fullScan) {
        var inputInfo = findPageInput();
        var parsed = parsePageLabel();
        var inputValue = inputInfo && inputInfo.element
            ? String(inputInfo.element.value || inputInfo.element.textContent || '').trim() : '';
        var inputPage = parseInt(inputValue, 10);
        var current = Number.isFinite(inputPage) && inputPage > 0 ? inputPage : (parsed ? parsed.current : null);
        var total = inputInfo && inputInfo.total ? inputInfo.total : (parsed ? parsed.total : null);
        var pageLabel = parsed ? parsed.label : (current && total ? current + ' / ' + total : (current ? String(current) : ''));
        var commands = inputInfo || parsed ? ['goToPage'] : [];
        var frameCount = fullScan ? roots(true).length : (bridge.lastState ? bridge.lastState.frameCount : 1);
        return {
            currentPage: current,
            totalPages: total,
            pageLabel: pageLabel,
            detectedTemplate: templateSignature(),
            frameUrl: window.location.href,
            frameSignature: window.location.origin + window.location.pathname,
            frameCount: frameCount,
            toolbarDiagnostics: [],
            availableCommands: commands,
            textSelectionEnabled: false
        };
    }

    bridge.probe = function (force) {
        if (!bridge.active || document.visibilityState === 'hidden') return bridge.lastState;
        var now = Date.now();
        var full = !!force || !bridge.lastState || now - bridge.lastFullProbeAt >= 12000;
        if (full) bridge.lastFullProbeAt = now;
        var state = currentSnapshot(full);
        var serialized = JSON.stringify(state);
        bridge.lastState = state;
        if (serialized !== bridge.lastSnapshot) {
            if (send('state', state)) bridge.lastSnapshot = serialized;
        }
        return state;
    };

    function dispatch(element, type, key) {
        var view = element.ownerDocument.defaultView || window;
        var event;
        try {
            if (type.indexOf('key') === 0) {
                event = new view.KeyboardEvent(type, { key: key || 'Enter', code: key || 'Enter', bubbles: true, cancelable: true });
            } else {
                event = new view.Event(type, { bubbles: true, cancelable: true });
            }
            element.dispatchEvent(event);
        } catch (_) {}
    }

    function setNativeValue(element, value) {
        var view = element.ownerDocument.defaultView || window;
        try {
            var prototype = element.tagName === 'TEXTAREA' ? view.HTMLTextAreaElement.prototype : view.HTMLInputElement.prototype;
            var descriptor = Object.getOwnPropertyDescriptor(prototype, 'value');
            if (descriptor && descriptor.set) descriptor.set.call(element, String(value));
            else element.value = String(value);
        } catch (_) {
            element.value = String(value);
        }
    }

    function findPageSubmitAction(element) {
        var rootsToTry = [];
        if (element.form) {
            rootsToTry.push(element.form);
        } else {
            var ancestor = element.parentElement;
            for (var depth = 0; ancestor && depth < 5; depth++, ancestor = ancestor.parentElement) {
                rootsToTry.push(ancestor);
            }
        }
        var labelPattern = /go(?:\s+to)?|jump|ir\s+para|\bok\b|enter|apply|confirm|page|p[aá]gina/i;
        for (var index = 0; index < rootsToTry.length; index++) {
            var root = rootsToTry[index];
            if (!root || !root.querySelectorAll) continue;
            var actions;
            try { actions = root.querySelectorAll('button, a, [role="button"], [onclick], input[type="submit"], input[type="button"]'); }
            catch (_) { continue; }
            for (var actionIndex = 0; actionIndex < actions.length; actionIndex++) {
                var action = actions[actionIndex];
                if (!visible(action) || action.disabled || action.getAttribute('aria-disabled') === 'true') continue;
                var type = (action.type || '').toLowerCase();
                if (labelPattern.test(safeText(action)) || type === 'submit') return action;
            }
        }
        return null;
    }

    function findActionableAncestor(element) {
        var node = element;
        for (var depth = 0; node && depth < 5; depth++, node = node.parentElement) {
            try {
                if (node.matches('button, a, [role="button"], [onclick]')) return node;
            } catch (_) {}
        }
        return null;
    }

    function submitPageField(field, pageNumber) {
        var element = field && field.element;
        if (!element || !element.isConnected || !visible(element)) return false;
        try { element.focus(); } catch (_) {}
        setNativeValue(element, pageNumber);
        dispatch(element, 'input');
        dispatch(element, 'change');

        var action = findPageSubmitAction(element);
        if (action) {
            try { action.click(); return true; } catch (_) {}
        }

        var form = element.form || (element.closest && element.closest('form'));
        if (form && typeof form.requestSubmit === 'function') {
            try { form.requestSubmit(); return true; } catch (_) {}
        }

        // Alguns templates escutam Enter diretamente no campo de página.
        dispatch(element, 'keydown', 'Enter');
        dispatch(element, 'keypress', 'Enter');
        dispatch(element, 'keyup', 'Enter');
        return true;
    }

    function tryRestorePageNow(page) {
        bridge.rootsCache = null;
        bridge.cachedPageInput = null;
        bridge.cachedPageLabel = null;

        var field = findPageInput();
        if (field && submitPageField(field, page)) return true;

        var labelInfo = parsePageLabel();
        var trigger = labelInfo && labelInfo.node ? findActionableAncestor(labelInfo.node) : null;
        if (trigger) {
            try { trigger.click(); } catch (_) {}
        }
        return false;
    }

    function reportRestoreResult(page, attempt, onNotReached) {
        bridge.rootsCache = null;
        bridge.probe(true);
        var label = parsePageLabel();
        var reached = !!label && (label.current === page || label.second === page);
        if (reached) {
            send('restoreResult', {
                requestedPage: page,
                success: true,
                currentPage: label.current,
                pageLabel: label.label
            });
            return true;
        }
        if (attempt < 4) {
            window.setTimeout(function () { reportRestoreResult(page, attempt + 1, onNotReached); }, 500);
            return false;
        }
        if (typeof onNotReached === 'function') {
            onNotReached(label);
            return false;
        }
        send('restoreResult', {
            requestedPage: page,
            success: false,
            currentPage: label ? label.current : (bridge.lastState ? bridge.lastState.currentPage : null),
            pageLabel: label ? label.label : (bridge.lastState ? bridge.lastState.pageLabel : '')
        });
        return false;
    }

    bridge.restorePage = function (pageNumber) {
        var page = parseInt(pageNumber, 10);
        if (!Number.isFinite(page) || page < 1 || !bridge.active) return false;

        var completed = false;
        var attempts = 0;
        function finishNotReached(label) {
            attempts++;
            if (attempts < 5 && bridge.active) {
                completed = false;
                window.setTimeout(retry, 250);
                return;
            }
            completed = true;
            send('restoreResult', {
                requestedPage: page,
                success: false,
                currentPage: label ? label.current : (bridge.lastState ? bridge.lastState.currentPage : null),
                pageLabel: label ? label.label : (bridge.lastState ? bridge.lastState.pageLabel : ''),
                reason: 'page-change-not-confirmed'
            });
        }
        function retry() {
            if (completed || !bridge.active) return;
            if (tryRestorePageNow(page)) {
                window.setTimeout(function () { reportRestoreResult(page, 0, finishNotReached); }, 700);
                return;
            }
            attempts++;
            if (attempts < 24) {
                window.setTimeout(retry, 200);
            } else {
                completed = true;
                send('restoreResult', { requestedPage: page, success: false, reason: 'page-control-not-found' });
            }
        }
        retry();
        return true;
    };

    function isAnyFlipOrigin(value) {
        try {
            var host = new URL(value).hostname.toLowerCase();
            return host === 'anyflip.com' || host.endsWith('.anyflip.com');
        } catch (_) {
            return false;
        }
    }

    bridge.requestRestorePage = function (pageNumber) {
        var page = parseInt(pageNumber, 10);
        if (!Number.isFinite(page) || page < 1 || !bridge.active) return false;

        // Primeiro tenta no documento atual e em todos os frames acessíveis por mesma origem.
        var restoredHere = tryRestorePageNow(page);
        if (restoredHere) {
            window.setTimeout(function () { reportRestoreResult(page, 0); }, 700);
            return true;
        }

        // Encaminha recursivamente a frames AnyFlip descendentes. Cada frame instalado
        // pela ponte repete a busca no próprio documento e nos seus filhos.
        var frames;
        try { frames = document.querySelectorAll('iframe'); } catch (_) { frames = []; }
        Array.prototype.forEach.call(frames, function (frame) {
            try {
                var frameUrl = new URL(frame.getAttribute('src') || frame.src, document.baseURI);
                if (!isAnyFlipOrigin(frameUrl.origin) || !frame.contentWindow) return;
                frame.contentWindow.postMessage({
                    __tormentaReaderCommand: 'restorePage',
                    pageNumber: page
                }, frameUrl.origin);
            } catch (_) {}
        });

        // Mantém a tentativa no documento atual para controles que apareçam após lazy-load.
        bridge.restorePage(page);
        return true;
    };

    window.addEventListener('message', function (event) {
        if (!isAnyFlipOrigin(event.origin) || event.source !== window.parent) return;
        var data = event.data;
        if (!data || data.__tormentaReaderCommand !== 'restorePage') return;
        bridge.requestRestorePage(data.pageNumber);
    });

    bridge.setActive = function (active) {
        var next = !!active;
        if (bridge.active === next && (!next || bridge.timer)) return;
        bridge.active = next;
        if (!next) {
            if (bridge.timer) window.clearInterval(bridge.timer);
            bridge.timer = null;
            return;
        }
        bridge.rootsCache = null;
        bridge.cachedPageInput = null;
        bridge.cachedPageLabel = null;
        restoreLegacyStyles();
        bridge.probe(true);
        if (bridge.timer) window.clearInterval(bridge.timer);
        bridge.timer = window.setInterval(function () { bridge.probe(false); }, 2500);
    };

    window.__tormentaReaderBridge = bridge;
    document.addEventListener('visibilitychange', function () {
        if (document.visibilityState === 'hidden') bridge.setActive(false);
        else bridge.setActive(true);
    });

    restoreLegacyStyles();
    bridge.setActive(true);
    bridge.probe(true);
})();
