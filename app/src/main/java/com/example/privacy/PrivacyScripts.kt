package com.example.privacy

/**
 * Self-contained JavaScript injectors for Ayush Khoj Browser's privacy shield,
 * Reader Mode extractor, Smart Forced Dark Mode, Element Zapper, and DevTools inspectors.
 */
object PrivacyScripts {

    const val GPC_DNT_SCRIPT: String = """
        (function(){
            try {
                Object.defineProperty(navigator, 'globalPrivacyControl', { get: () => true, configurable: true });
                Object.defineProperty(navigator, 'doNotTrack', { get: () => '1', configurable: true });
            } catch(e){}
        })();
    """

    const val ANTI_FINGERPRINT_SCRIPT: String = """
        (function(){
            try {
                const seed = Math.floor(Math.random() * 5) + 1;
                const origToDataURL = HTMLCanvasElement.prototype.toDataURL;
                HTMLCanvasElement.prototype.toDataURL = function() {
                    try {
                        const ctx = this.getContext('2d');
                        if (ctx && this.width > 0 && this.height > 0) {
                            const d = ctx.getImageData(0, 0, Math.min(4, this.width), Math.min(4, this.height));
                            d.data[0] = (d.data[0] ^ seed) & 255;
                            ctx.putImageData(d, 0, 0);
                        }
                    } catch(e){}
                    return origToDataURL.apply(this, arguments);
                };
                if (window.WebGLRenderingContext) {
                    const origGetParam = WebGLRenderingContext.prototype.getParameter;
                    WebGLRenderingContext.prototype.getParameter = function(p) {
                        if (p === 37445) return 'Generic Privacy Renderer';
                        if (p === 37446) return 'Privacy Masked GPU';
                        return origGetParam.apply(this, arguments);
                    };
                }
            } catch(e){}
        })();
    """

    /**
     * Maximum Stealth Identity & Device-Info Masking script (activated in Stealth Onion Mode).
     * Blocks WebRTC IP leaks, Geolocation API, battery/network telemetry, real timezone,
     * CPU core count, RAM estimate, platform, GPU strings, and automation flags.
     */
    const val STEALTH_IDENTITY_DEVICE_SHIELD_SCRIPT: String = """
        (function(){
            try {
                // 1. Block WebRTC local/public IP leaks
                const blockRtc = function(){ throw new Error('WebRTC disabled by Stealth Shield'); };
                try { Object.defineProperty(window, 'RTCPeerConnection', { value: blockRtc, configurable: false }); } catch(e){}
                try { Object.defineProperty(window, 'webkitRTCPeerConnection', { value: blockRtc, configurable: false }); } catch(e){}
                try { Object.defineProperty(window, 'mozRTCPeerConnection', { value: blockRtc, configurable: false }); } catch(e){}

                // 2. Deny Geolocation API cleanly so exact location is never leaked
                if (navigator.geolocation) {
                    const denyGeo = function(ok, err){ if (typeof err === 'function') err({ code: 1, message: 'Location hidden by Stealth Mode' }); };
                    try { Object.defineProperty(navigator.geolocation, 'getCurrentPosition', { value: denyGeo, configurable: true }); } catch(e){}
                    try { Object.defineProperty(navigator.geolocation, 'watchPosition', { value: denyGeo, configurable: true }); } catch(e){}
                }

                // 3. Mask hardware, memory, platform, language & vendor telemetry
                const def = function(obj, prop, val){
                    try { Object.defineProperty(obj, prop, { get: () => val, configurable: true }); } catch(e){}
                };
                def(navigator, 'hardwareConcurrency', 4);
                def(navigator, 'deviceMemory', 4);
                def(navigator, 'platform', 'Linux x86_64');
                def(navigator, 'vendor', '');
                def(navigator, 'language', 'en-US');
                def(navigator, 'languages', ['en-US', 'en']);
                def(navigator, 'webdriver', false);
                def(navigator, 'doNotTrack', '1');
                def(navigator, 'globalPrivacyControl', true);
                def(navigator, 'maxTouchPoints', 0);
                if (navigator.connection) {
                    def(navigator, 'connection', { effectiveType: '4g', rtt: 100, downlink: 10, saveData: false });
                }
                if (navigator.getBattery) {
                    def(navigator, 'getBattery', () => Promise.resolve({ charging: true, chargingTime: 0, dischargingTime: Infinity, level: 1.0 }));
                }
                if (navigator.userAgentData) {
                    def(navigator, 'userAgentData', { mobile: false, platform: 'Linux', brands: [] });
                }

                // 4. Mask timezone to UTC so region isn't inferred from system clock
                if (window.Intl && Intl.DateTimeFormat) {
                    const origResolved = Intl.DateTimeFormat.prototype.resolvedOptions;
                    Intl.DateTimeFormat.prototype.resolvedOptions = function(){
                        const opts = origResolved.apply(this, arguments);
                        opts.timeZone = 'UTC';
                        return opts;
                    };
                }

                // 5. Genericize screen resolution hints
                def(screen, 'width', 1280);
                def(screen, 'height', 800);
                def(screen, 'availWidth', 1280);
                def(screen, 'availHeight', 800);
                def(screen, 'colorDepth', 24);
                def(screen, 'pixelDepth', 24);
            } catch(e){}
        })();
    """

    /**
     * Maximum Zero-Trace Ghost Isolation script (always injected inside Ghost Mode tabs).
     * Blocks cookie/storage reads & writes in JS, beacons, credentials, USB/Bluetooth/HID/Serial,
     * clipboard reads, service workers, and WebRTC/geolocation leaks so websites get near-zero traces.
     */
    const val ZERO_TRACE_GHOST_SCRIPT: String = """
        (function(){
            try {
                // 1. Block JS cookie reads & writes inside Ghost pages
                try {
                    Object.defineProperty(document, 'cookie', {
                        get: function(){ return ''; },
                        set: function(){ return true; },
                        configurable: false
                    });
                } catch(e){}

                // 2. Replace persistent storage APIs with silent no-op memory-only stubs
                const makeNoopStorage = function(){
                    const mem = {};
                    return {
                        getItem: function(k){ return Object.prototype.hasOwnProperty.call(mem, k) ? mem[k] : null; },
                        setItem: function(k, v){ mem[String(k)] = String(v); },
                        removeItem: function(k){ delete mem[String(k)]; },
                        clear: function(){ Object.keys(mem).forEach(function(k){ delete mem[k]; }); },
                        key: function(i){ return Object.keys(mem)[i] || null; },
                        get length(){ return Object.keys(mem).length; }
                    };
                };
                try { Object.defineProperty(window, 'localStorage', { value: makeNoopStorage(), configurable: false }); } catch(e){}
                try { Object.defineProperty(window, 'sessionStorage', { value: makeNoopStorage(), configurable: false }); } catch(e){}

                // 3. Block tracking beacons, referrer leakage, service workers & device discovery APIs
                try { Object.defineProperty(document, 'referrer', { get: function(){ return ''; }, configurable: false }); } catch(e){}
                try { if (navigator.sendBeacon) navigator.sendBeacon = function(){ return false; }; } catch(e){}
                try { if (navigator.serviceWorker) navigator.serviceWorker.register = function(){ return Promise.reject('Blocked in Ghost Mode'); }; } catch(e){}
                try { Object.defineProperty(window, 'indexedDB', { value: undefined, configurable: false }); } catch(e){}
                try { Object.defineProperty(window, 'caches', { value: undefined, configurable: false }); } catch(e){}
                ['bluetooth', 'usb', 'hid', 'serial', 'credentials', 'clipboard'].forEach(function(api){
                    try { Object.defineProperty(navigator, api, { get: function(){ return undefined; }, configurable: false }); } catch(e){}
                });
            } catch(e){}
        })();
    """

    const val COSMETIC_AD_FILTER_SCRIPT: String = """
        (function(){
            if (document.getElementById('__aether_cosmetic')) return;
            const style = document.createElement('style');
            style.id = '__aether_cosmetic';
            style.textContent = `
                iframe[src*="doubleclick"], iframe[src*="googlesyndication"],
                .adsbygoogle, [id^="google_ads_"], [class*="ad-banner"], [class*="ad-container"],
                [data-ad-slot], [aria-label="Advertisement"], .sponsored-post, .taboola-widget,
                .outbrain-widget, #outbrain_widget_0 { display: none !important; height: 0 !important; }
            `;
            document.documentElement.appendChild(style);
        })();
    """

    const val COOKIE_CONSENT_DISMISS_SCRIPT: String = """
        (function(){
            if (document.getElementById('__aether_cookie_hide')) return;
            const style = document.createElement('style');
            style.id = '__aether_cookie_hide';
            style.textContent = `
                #onetrust-banner-sdk, .onetrust-pc-dark-filter, #CybotCookiebotDialog,
                .qc-cmp2-container, [id*="cookie-banner"], [class*="cookie-banner"],
                [id*="cookie-consent"], [class*="cookie-consent"], .cc-window {
                    display: none !important; opacity: 0 !important; pointer-events: none !important;
                }
            `;
            document.documentElement.appendChild(style);
        })();
    """

    const val SMART_DARK_MODE_SCRIPT: String = """
        (function(){
            if (document.getElementById('__aether_smart_dark')) return;
            const style = document.createElement('style');
            style.id = '__aether_smart_dark';
            style.textContent = `
                html { filter: invert(0.92) hue-rotate(180deg) !important; background: #0d0f12 !important; }
                img, video, picture, canvas, svg, [style*="background-image"] {
                    filter: invert(1) hue-rotate(180deg) !important;
                }
            `;
            document.documentElement.appendChild(style);
        })();
    """

    const val REMOVE_DARK_MODE_SCRIPT: String = """
        (function(){ const el = document.getElementById('__aether_smart_dark'); if (el) el.remove(); })();
    """

    const val READER_MODE_EXTRACT_SCRIPT: String = """
        (function(){
            const h1 = document.querySelector('h1');
            const title = (h1 && h1.innerText) || document.title || 'Article';
            const authorEl = document.querySelector('[rel="author"], .author, meta[name="author"]');
            const byline = authorEl ? (authorEl.content || authorEl.innerText || '').trim() : '';
            const siteEl = document.querySelector('meta[property="og:site_name"]');
            const siteName = (siteEl && siteEl.content) || location.hostname.replace(/^www\./, '');
            const root = document.querySelector('article, main, [role="main"]') || document.body;
            const paras = Array.from(root.querySelectorAll('p, h2, h3, blockquote, li'))
                .map(el => (el.innerText || '').replace(/\s+/g, ' ').trim())
                .filter(t => t.length > 35)
                .slice(0, 120);
            return JSON.stringify({ title, byline, siteName, paragraphs: paras });
        })();
    """

    const val INSPECT_STORAGE_SCRIPT: String = """
        (function(){
            const ls = {};
            try { for (let i = 0; i < localStorage.length; i++) { const k = localStorage.key(i); ls[k] = localStorage.getItem(k); } } catch(e){}
            const ss = {};
            try { for (let i = 0; i < sessionStorage.length; i++) { const k = sessionStorage.key(i); ss[k] = sessionStorage.getItem(k); } } catch(e){}
            return JSON.stringify({ cookies: document.cookie || '', localStorage: ls, sessionStorage: ss });
        })();
    """

    const val PAGE_SOURCE_SCRIPT: String = """
        (function(){ return document.documentElement.outerHTML.substring(0, 32000); })();
    """

    const val DOM_SUMMARY_SCRIPT: String = """
        (function(){
            const nodes = Array.from(document.querySelectorAll('header, nav, main, article, section, h1, h2, form, footer, img, video, a'))
                .slice(0, 45)
                .map(el => ({
                    tag: el.tagName.toLowerCase(),
                    id: el.id || '',
                    cls: (typeof el.className === 'string' ? el.className : '').trim().split(/\s+/).slice(0,3).join('.'),
                    text: (el.innerText || '').trim().replace(/\s+/g, ' ').slice(0, 60)
                }));
            return JSON.stringify(nodes);
        })();
    """

    const val ENABLE_ELEMENT_ZAPPER_SCRIPT: String = """
        (function(){
            if (window.__aetherZapperActive) return;
            window.__aetherZapperActive = true;
            const handler = function(ev) {
                if (!window.__aetherZapperActive) return;
                ev.preventDefault();
                ev.stopPropagation();
                const el = ev.target;
                if (el && el.tagName !== 'HTML' && el.tagName !== 'BODY') {
                    el.style.setProperty('display', 'none', 'important');
                    window.__aetherZapperActive = false;
                    document.removeEventListener('click', handler, true);
                }
            };
            document.addEventListener('click', handler, true);
        })();
    """

    fun buildCustomHideCssScript(selectors: List<String>): String {
        val safeCss = selectors
            .map { it.trim() }
            .filter { it.isNotEmpty() && !it.contains('{') && !it.contains('}') }
            .joinToString(", ")
        if (safeCss.isEmpty()) return ""
        val escaped = safeCss.replace("\\", "\\\\").replace("'", "\\'")
        return "(function(){var s=document.createElement('style');s.textContent='$escaped{display:none!important;}';document.documentElement.appendChild(s);})();"
    }
}
