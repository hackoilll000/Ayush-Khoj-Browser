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
                if (window.__ayushAntiFpInit) return;
                window.__ayushAntiFpInit = true;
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
                if (window.__ayushStealthShieldInit) return;
                window.__ayushStealthShieldInit = true;

                // 1. Block WebRTC local/public IP leaks
                const blockRtc = function(){ throw new Error('WebRTC disabled by Stealth Shield'); };
                try { Object.defineProperty(window, 'RTCPeerConnection', { value: blockRtc, configurable: true }); } catch(e){}
                try { Object.defineProperty(window, 'webkitRTCPeerConnection', { value: blockRtc, configurable: true }); } catch(e){}
                try { Object.defineProperty(window, 'mozRTCPeerConnection', { value: blockRtc, configurable: true }); } catch(e){}

                // 2. Deny Geolocation API cleanly so exact location is never leaked
                if (navigator.geolocation) {
                    const denyGeo = function(ok, err){ if (typeof err === 'function') err({ code: 1, PERMISSION_DENIED: 1, message: 'Location hidden by Stealth Mode' }); };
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
                    const maskedBrands = [{ brand: 'Chromium', version: '131' }, { brand: 'Khoj', version: '2' }];
                    def(navigator, 'userAgentData', {
                        mobile: false,
                        platform: 'Linux',
                        brands: maskedBrands,
                        getHighEntropyValues: function(){
                            return Promise.resolve({
                                architecture: 'x86',
                                bitness: '64',
                                brands: maskedBrands,
                                mobile: false,
                                model: '',
                                platform: 'Linux',
                                platformVersion: '6.0.0',
                                uaFullVersion: '131.0.0.0'
                            });
                        },
                        toJSON: function(){ return { mobile: false, platform: 'Linux', brands: maskedBrands }; }
                    });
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
     * Blocks cookie/storage persistence in JS with safe in-memory stubs so modern SPAs
     * never crash or black-screen on undefined globals, while leaving zero traces on disk.
     */
    const val ZERO_TRACE_GHOST_SCRIPT: String = """
        (function(){
            try {
                if (window.__ayushGhostInit) return;
                window.__ayushGhostInit = true;

                // 1. Keep cookies in memory-isolated empty stub without crashing re-navigation
                try {
                    Object.defineProperty(document, 'cookie', {
                        get: function(){ return ''; },
                        set: function(){ return true; },
                        configurable: true
                    });
                } catch(e){}

                // 2. Replace persistent storage APIs with safe in-memory stubs
                const makeNoopStorage = function(){
                    const mem = Object.create(null);
                    return {
                        getItem: function(k){ return Object.prototype.hasOwnProperty.call(mem, k) ? mem[k] : null; },
                        setItem: function(k, v){ mem[String(k)] = String(v); },
                        removeItem: function(k){ delete mem[String(k)]; },
                        clear: function(){ Object.keys(mem).forEach(function(k){ delete mem[k]; }); },
                        key: function(i){ return Object.keys(mem)[i] || null; },
                        get length(){ return Object.keys(mem).length; }
                    };
                };
                try { Object.defineProperty(window, 'localStorage', { value: makeNoopStorage(), configurable: true }); } catch(e){}
                try { Object.defineProperty(window, 'sessionStorage', { value: makeNoopStorage(), configurable: true }); } catch(e){}

                // 3. Block tracking beacons, referrer leakage, service workers & device discovery APIs safely
                try { Object.defineProperty(document, 'referrer', { get: function(){ return ''; }, configurable: true }); } catch(e){}
                try { if (navigator.sendBeacon) navigator.sendBeacon = function(){ return false; }; } catch(e){}
                try {
                    if (navigator.serviceWorker) {
                        navigator.serviceWorker.register = function(){ return Promise.reject(new Error('Blocked in Ghost Mode')); };
                    }
                } catch(e){}
                try {
                    const noopIdb = {
                        open: function(){
                            var req = { result: null, error: new Error('Blocked in Ghost Mode'), onerror: null, onsuccess: null, onupgradeneeded: null };
                            setTimeout(function(){ if (typeof req.onerror === 'function') req.onerror({ target: req }); }, 0);
                            return req;
                        },
                        deleteDatabase: function(){ return {}; }
                    };
                    Object.defineProperty(window, 'indexedDB', { value: noopIdb, configurable: true });
                } catch(e){}
                try {
                    const noopCaches = {
                        open: function(){ return Promise.reject(new Error('Blocked in Ghost Mode')); },
                        match: function(){ return Promise.resolve(undefined); },
                        has: function(){ return Promise.resolve(false); },
                        delete: function(){ return Promise.resolve(false); },
                        keys: function(){ return Promise.resolve([]); }
                    };
                    Object.defineProperty(window, 'caches', { value: noopCaches, configurable: true });
                } catch(e){}
                ['bluetooth', 'usb', 'hid', 'serial', 'credentials'].forEach(function(api){
                    try { Object.defineProperty(navigator, api, { get: function(){ return undefined; }, configurable: true }); } catch(e){}
                });
            } catch(e){}
        })();
    """

    const val MASKED_IDENTITY_FULL_NAME = "खोज यूजर"
    const val MASKED_IDENTITY_SHORT_NAME = "खोज"

    /**
     * Force-Stops Camera, Microphone, Geolocation, Motion/Orientation Sensors,
     * and Device Enumeration while masking device specs & personal identity to "खोज यूजर" ("खोज").
     */
    const val FORCE_HARDWARE_AND_IDENTITY_LOCKDOWN_SCRIPT: String = """
        (function(){
            try {
                if (window.__ayushHardwareLockInit) return;
                window.__ayushHardwareLockInit = true;

                // Exposed masked client identity (zero real name, email, or phone model)
                try {
                    Object.defineProperty(window, '__ayushKhojIdentity', {
                        value: Object.freeze({
                            name: 'खोज यूजर',
                            shortName: 'खोज',
                            alias: 'Khoj User',
                            hardwareLockdown: true
                        }),
                        configurable: true
                    });
                } catch(e){}

                const blockError = function(label){
                    return new DOMException(label + ' force-stopped by खोज यूजर Privacy Shield', 'NotAllowedError');
                };

                // 1. Force-Stop Camera, Microphone & Screen Capture APIs
                const deniedMediaDevices = {
                    getUserMedia: function(){ return Promise.reject(blockError('Camera & Microphone')); },
                    getDisplayMedia: function(){ return Promise.reject(blockError('Screen Capture')); },
                    enumerateDevices: function(){ return Promise.resolve([]); },
                    getSupportedConstraints: function(){ return {}; },
                    addEventListener: function(){},
                    removeEventListener: function(){}
                };
                try { Object.defineProperty(navigator, 'mediaDevices', { get: function(){ return deniedMediaDevices; }, configurable: true }); } catch(e){}
                try {
                    const legacyDeny = function(constraints, ok, err){
                        if (typeof err === 'function') err(blockError('Camera & Microphone'));
                    };
                    Object.defineProperty(navigator, 'getUserMedia', { value: legacyDeny, configurable: true });
                    Object.defineProperty(navigator, 'webkitGetUserMedia', { value: legacyDeny, configurable: true });
                    Object.defineProperty(navigator, 'mozGetUserMedia', { value: legacyDeny, configurable: true });
                } catch(e){}
                try { Object.defineProperty(window, 'SpeechRecognition', { value: undefined, configurable: true }); } catch(e){}
                try { Object.defineProperty(window, 'webkitSpeechRecognition', { value: undefined, configurable: true }); } catch(e){}

                // 2. Force-Stop Geolocation & Watch Position
                const deniedGeo = {
                    getCurrentPosition: function(ok, err){
                        if (typeof err === 'function') err({ code: 1, PERMISSION_DENIED: 1, message: 'Location force-stopped by खोज यूजर' });
                    },
                    watchPosition: function(ok, err){
                        if (typeof err === 'function') err({ code: 1, PERMISSION_DENIED: 1, message: 'Location force-stopped by खोज यूजर' });
                        return 0;
                    },
                    clearWatch: function(){}
                };
                try { Object.defineProperty(navigator, 'geolocation', { get: function(){ return deniedGeo; }, configurable: true }); } catch(e){}

                // 3. Force Permissions API to report 'denied' for camera/mic/geolocation/sensors
                if (navigator.permissions && navigator.permissions.query) {
                    const origQuery = navigator.permissions.query.bind(navigator.permissions);
                    navigator.permissions.query = function(desc){
                        const name = desc && desc.name ? String(desc.name).toLowerCase() : '';
                        if (name === 'camera' || name === 'microphone' || name === 'geolocation' ||
                            name === 'notifications' || name === 'midi' || name === 'speaker-selection' ||
                            name === 'accelerometer' || name === 'gyroscope' || name === 'magnetometer') {
                            return Promise.resolve({ state: 'denied', name: name, onchange: null, addEventListener: function(){}, removeEventListener: function(){} });
                        }
                        return origQuery(desc);
                    };
                }

                // 4. Mask real device specs & prevent personal credential/hardware leaks
                const def = function(obj, prop, val){
                    try { Object.defineProperty(obj, prop, { get: function(){ return val; }, configurable: true }); } catch(e){}
                };
                def(navigator, 'hardwareConcurrency', 4);
                def(navigator, 'deviceMemory', 4);
                def(navigator, 'vendor', '');
                def(navigator, 'webdriver', false);
                if (navigator.userAgentData) {
                    def(navigator, 'userAgentData', {
                        mobile: true,
                        platform: 'Android',
                        brands: [{ brand: 'Chromium', version: '131' }, { brand: 'Khoj', version: '2' }],
                        getHighEntropyValues: function(){
                            return Promise.resolve({
                                architecture: '',
                                bitness: '64',
                                brands: [{ brand: 'Chromium', version: '131' }],
                                mobile: true,
                                model: 'Khoj Generic',
                                platform: 'Android',
                                platformVersion: '10.0.0',
                                uaFullVersion: '131.0.0.0'
                            });
                        }
                    });
                }
                if (navigator.getBattery) {
                    def(navigator, 'getBattery', function(){
                        return Promise.resolve({ charging: true, chargingTime: 0, dischargingTime: Infinity, level: 1.0 });
                    });
                }
                ['bluetooth', 'usb', 'hid', 'serial', 'nfc'].forEach(function(api){
                    try { Object.defineProperty(navigator, api, { get: function(){ return undefined; }, configurable: true }); } catch(e){}
                });
            } catch(e){}
        })();
    """

    const val COSMETIC_AD_FILTER_SCRIPT: String = """
        (function(){
            try {
                const root = document.documentElement;
                if (!root || document.getElementById('__aether_cosmetic')) return;
                const style = document.createElement('style');
                style.id = '__aether_cosmetic';
                style.textContent = `
                    iframe[src*="doubleclick"], iframe[src*="googlesyndication"],
                    .adsbygoogle, [id^="google_ads_"], [class*="ad-banner"], [class*="ad-container"],
                    [data-ad-slot], [aria-label="Advertisement"], .sponsored-post, .taboola-widget,
                    .outbrain-widget, #outbrain_widget_0 { display: none !important; height: 0 !important; }
                `;
                root.appendChild(style);
            } catch(e){}
        })();
    """

    const val COOKIE_CONSENT_DISMISS_SCRIPT: String = """
        (function(){
            try {
                const root = document.documentElement;
                if (!root || document.getElementById('__aether_cookie_hide')) return;
                const style = document.createElement('style');
                style.id = '__aether_cookie_hide';
                style.textContent = `
                    #onetrust-banner-sdk, .onetrust-pc-dark-filter, #CybotCookiebotDialog,
                    .qc-cmp2-container, [id*="cookie-banner"], [class*="cookie-banner"],
                    [id*="cookie-consent"], [class*="cookie-consent"], .cc-window {
                        display: none !important; opacity: 0 !important; pointer-events: none !important;
                    }
                `;
                root.appendChild(style);
            } catch(e){}
        })();
    """

    const val SMART_DARK_MODE_SCRIPT: String = """
        (function(){
            try {
                const root = document.documentElement;
                if (!root || document.getElementById('__aether_smart_dark')) return;
                const style = document.createElement('style');
                style.id = '__aether_smart_dark';
                style.textContent = `
                    html { filter: invert(0.92) hue-rotate(180deg) !important; background: #0d0f12 !important; }
                    img, video, picture, canvas, svg, [style*="background-image"] {
                        filter: invert(1) hue-rotate(180deg) !important;
                    }
                `;
                root.appendChild(style);
            } catch(e){}
        })();
    """

    const val REMOVE_DARK_MODE_SCRIPT: String = """
        (function(){ try { const el = document.getElementById('__aether_smart_dark'); if (el) el.remove(); } catch(e){} })();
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
        return "(function(){try{var r=document.documentElement;if(r){var s=document.createElement('style');s.textContent='$escaped{display:none!important;}';r.appendChild(s);}}catch(e){}})();"
    }
}
