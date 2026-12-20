package com.example.data.local

import com.example.data.local.entity.AdFilterListEntity
import com.example.data.local.entity.BookmarkEntity
import com.example.data.local.entity.SearchEngineEntity
import com.example.data.local.entity.UserscriptEntity
import com.example.data.local.entity.WorkspaceEntity

/**
 * Default seed records pre-populated asynchronously on launch.
 * Includes 24 real search engines spanning general, privacy, AI, developer, media, and reference.
 */
object DefaultSeeds {

    fun workspaces(): List<WorkspaceEntity> = listOf(
        WorkspaceEntity(id = 1L, name = "General", iconName = "compass", accentHex = "#F4F6F9", isDefault = true, sortOrder = 0),
        WorkspaceEntity(id = 2L, name = "Study", iconName = "book", accentHex = "#9BA4B5", sortOrder = 1),
        WorkspaceEntity(id = 3L, name = "Dev", iconName = "code", accentHex = "#CBD5E1", sortOrder = 2),
        WorkspaceEntity(id = 4L, name = "Media", iconName = "play", accentHex = "#D4D4D8", sortOrder = 3)
    )

    fun searchEngines(): List<SearchEngineEntity> = listOf(
        SearchEngineEntity(
            name = "Google",
            searchUrlTemplate = "https://www.google.com/search?q=%s",
            suggestUrlTemplate = "https://suggestqueries.google.com/complete/search?client=toolbar&q=%s",
            shortcutKeyword = "g",
            bangCommand = "!g",
            iconName = "google",
            accentHex = "#60A5FA",
            isBuiltIn = true,
            isDefaultNormal = true,
            sortOrder = 0
        ),
        SearchEngineEntity(
            name = "DuckDuckGo",
            searchUrlTemplate = "https://duckduckgo.com/?q=%s",
            suggestUrlTemplate = "https://duckduckgo.com/ac/?q=%s&type=list",
            shortcutKeyword = "ddg",
            bangCommand = "!ddg",
            iconName = "duck",
            accentHex = "#F97316",
            isBuiltIn = true,
            isDefaultGhost = true,
            sortOrder = 1
        ),
        SearchEngineEntity(
            name = "Startpage",
            searchUrlTemplate = "https://www.startpage.com/sp/search?query=%s",
            shortcutKeyword = "sp",
            bangCommand = "!sp",
            iconName = "lock",
            accentHex = "#818CF8",
            isBuiltIn = true,
            sortOrder = 3
        ),
        SearchEngineEntity(
            name = "Perplexity",
            searchUrlTemplate = "https://www.perplexity.ai/search?q=%s",
            shortcutKeyword = "p",
            bangCommand = "!p",
            iconName = "spark",
            accentHex = "#2DD4BF",
            isBuiltIn = true,
            sortOrder = 4
        ),
        SearchEngineEntity(
            name = "Kagi",
            searchUrlTemplate = "https://kagi.com/search?q=%s",
            shortcutKeyword = "k",
            bangCommand = "!k",
            iconName = "star",
            accentHex = "#FBBF24",
            isBuiltIn = true,
            sortOrder = 5
        ),
        SearchEngineEntity(
            name = "Bing",
            searchUrlTemplate = "https://www.bing.com/search?q=%s",
            shortcutKeyword = "b",
            bangCommand = "!b",
            iconName = "search",
            accentHex = "#0EA5E9",
            isBuiltIn = true,
            sortOrder = 6
        ),
        SearchEngineEntity(
            name = "Yahoo",
            searchUrlTemplate = "https://search.yahoo.com/search?p=%s",
            shortcutKeyword = "y",
            bangCommand = "!y",
            iconName = "search",
            accentHex = "#A78BFA",
            isBuiltIn = true,
            sortOrder = 7
        ),
        SearchEngineEntity(
            name = "Ecosia",
            searchUrlTemplate = "https://www.ecosia.org/search?q=%s",
            shortcutKeyword = "eco",
            bangCommand = "!eco",
            iconName = "leaf",
            accentHex = "#4ADE80",
            isBuiltIn = true,
            sortOrder = 8
        ),
        SearchEngineEntity(
            name = "Qwant",
            searchUrlTemplate = "https://www.qwant.com/?q=%s",
            shortcutKeyword = "qw",
            bangCommand = "!qw",
            iconName = "compass",
            accentHex = "#38BDF8",
            isBuiltIn = true,
            sortOrder = 9
        ),
        SearchEngineEntity(
            name = "Mojeek",
            searchUrlTemplate = "https://www.mojeek.com/search?q=%s",
            shortcutKeyword = "mj",
            bangCommand = "!mj",
            iconName = "shield",
            accentHex = "#34D399",
            isBuiltIn = true,
            sortOrder = 10
        ),
        SearchEngineEntity(
            name = "SearXNG",
            searchUrlTemplate = "https://searx.be/search?q=%s",
            shortcutKeyword = "sx",
            bangCommand = "!sx",
            iconName = "lock",
            accentHex = "#94A3B8",
            isBuiltIn = true,
            sortOrder = 11
        ),
        SearchEngineEntity(
            name = "Yandex",
            searchUrlTemplate = "https://yandex.com/search/?text=%s",
            shortcutKeyword = "ya",
            bangCommand = "!ya",
            iconName = "search",
            accentHex = "#EF4444",
            isBuiltIn = true,
            sortOrder = 12
        ),
        SearchEngineEntity(
            name = "Baidu",
            searchUrlTemplate = "https://www.baidu.com/s?wd=%s",
            shortcutKeyword = "bd",
            bangCommand = "!bd",
            iconName = "search",
            accentHex = "#3B82F6",
            isBuiltIn = true,
            isEnabledInQuickBar = false,
            sortOrder = 13
        ),
        SearchEngineEntity(
            name = "Wikipedia",
            searchUrlTemplate = "https://en.wikipedia.org/wiki/Special:Search?search=%s",
            shortcutKeyword = "w",
            bangCommand = "!w",
            iconName = "book",
            accentHex = "#E2E8F0",
            isBuiltIn = true,
            sortOrder = 14
        ),
        SearchEngineEntity(
            name = "YouTube",
            searchUrlTemplate = "https://www.youtube.com/results?search_query=%s",
            shortcutKeyword = "yt",
            bangCommand = "!yt",
            iconName = "play",
            accentHex = "#EF4444",
            isBuiltIn = true,
            sortOrder = 15
        ),
        SearchEngineEntity(
            name = "GitHub",
            searchUrlTemplate = "https://github.com/search?q=%s",
            shortcutKeyword = "gh",
            bangCommand = "!gh",
            iconName = "code",
            accentHex = "#CBD5E1",
            isBuiltIn = true,
            sortOrder = 16
        ),
        SearchEngineEntity(
            name = "Reddit",
            searchUrlTemplate = "https://www.reddit.com/search/?q=%s",
            shortcutKeyword = "r",
            bangCommand = "!r",
            iconName = "forum",
            accentHex = "#FB923C",
            isBuiltIn = true,
            sortOrder = 17
        ),
        SearchEngineEntity(
            name = "Stack Overflow",
            searchUrlTemplate = "https://stackoverflow.com/search?q=%s",
            shortcutKeyword = "so",
            bangCommand = "!so",
            iconName = "code",
            accentHex = "#F59E0B",
            isBuiltIn = true,
            sortOrder = 18
        ),
        SearchEngineEntity(
            name = "MDN Docs",
            searchUrlTemplate = "https://developer.mozilla.org/en-US/search?q=%s",
            shortcutKeyword = "mdn",
            bangCommand = "!mdn",
            iconName = "code",
            accentHex = "#60A5FA",
            isBuiltIn = true,
            isEnabledInQuickBar = false,
            sortOrder = 19
        ),
        SearchEngineEntity(
            name = "WolframAlpha",
            searchUrlTemplate = "https://www.wolframalpha.com/input?i=%s",
            shortcutKeyword = "wa",
            bangCommand = "!wa",
            iconName = "spark",
            accentHex = "#F97316",
            isBuiltIn = true,
            isEnabledInQuickBar = false,
            sortOrder = 20
        ),
        SearchEngineEntity(
            name = "Internet Archive",
            searchUrlTemplate = "https://web.archive.org/web/*/%s",
            shortcutKeyword = "ia",
            bangCommand = "!ia",
            iconName = "book",
            accentHex = "#A1A1AA",
            isBuiltIn = true,
            isEnabledInQuickBar = false,
            sortOrder = 21
        ),
        SearchEngineEntity(
            name = "Amazon",
            searchUrlTemplate = "https://www.amazon.com/s?k=%s",
            shortcutKeyword = "az",
            bangCommand = "!az",
            iconName = "bag",
            accentHex = "#F59E0B",
            isBuiltIn = true,
            isEnabledInQuickBar = false,
            sortOrder = 22
        ),
        SearchEngineEntity(
            name = "Play Store",
            searchUrlTemplate = "https://play.google.com/store/search?q=%s&c=apps",
            shortcutKeyword = "ps",
            bangCommand = "!ps",
            iconName = "store",
            accentHex = "#34D399",
            isBuiltIn = true,
            isEnabledInQuickBar = false,
            sortOrder = 23
        )
    )

    fun speedDialBookmarks(): List<BookmarkEntity> = listOf(
        BookmarkEntity(title = "Wikipedia", url = "https://en.wikipedia.org", isSpeedDial = true, iconColorHex = "#E2E8F0", sortOrder = 0),
        BookmarkEntity(title = "GitHub", url = "https://github.com", isSpeedDial = true, iconColorHex = "#CBD5E1", sortOrder = 1),
        BookmarkEntity(title = "YouTube", url = "https://m.youtube.com", isSpeedDial = true, iconColorHex = "#F87171", sortOrder = 2),
        BookmarkEntity(title = "Reddit", url = "https://www.reddit.com", isSpeedDial = true, iconColorHex = "#FB923C", sortOrder = 3),
        BookmarkEntity(title = "MDN Docs", url = "https://developer.mozilla.org", isSpeedDial = true, iconColorHex = "#93C5FD", sortOrder = 4),
        BookmarkEntity(title = "Hacker News", url = "https://news.ycombinator.com", isSpeedDial = true, iconColorHex = "#FBBF24", sortOrder = 5),
        BookmarkEntity(title = "Stack Overflow", url = "https://stackoverflow.com", isSpeedDial = true, iconColorHex = "#F97316", sortOrder = 6),
        BookmarkEntity(title = "Arch Wiki", url = "https://wiki.archlinux.org", isSpeedDial = true, iconColorHex = "#38BDF8", sortOrder = 7)
    )

    fun adFilterLists(): List<AdFilterListEntity> = listOf(
        AdFilterListEntity(
            name = "EasyList",
            url = "https://easylist.to/easylist/easylist.txt",
            category = "ads",
            isEnabled = true,
            isBuiltIn = true,
            ruleCount = 824
        ),
        AdFilterListEntity(
            name = "EasyPrivacy",
            url = "https://easylist.to/easylist/easyprivacy.txt",
            category = "privacy",
            isEnabled = true,
            isBuiltIn = true,
            ruleCount = 412
        ),
        AdFilterListEntity(
            name = "Peter Lowe's Ad & Tracking List",
            url = "https://pgl.yoyo.org/adservers/serverlist.php?hostformat=adblockplus&showintro=0&mimetype=plaintext",
            category = "ads",
            isEnabled = true,
            isBuiltIn = true,
            ruleCount = 340
        ),
        AdFilterListEntity(
            name = "Fanboy's Cookie Consent List",
            url = "https://secure.fanboy.co.nz/fanboy-cookiemonster.txt",
            category = "annoyances",
            isEnabled = true,
            isBuiltIn = true,
            ruleCount = 190
        )
    )

    fun builtInUserscripts(): List<UserscriptEntity> = listOf(
        UserscriptEntity(
            name = "Force Text Selection & Copy",
            version = "1.2.0",
            description = "Re-enables text selection, long-press copy, and context menus on restricted pages.",
            matchPatterns = "*://*/*",
            runAt = "document-end",
            cssCode = "*, *::before, *::after { -webkit-user-select: text !important; user-select: text !important; -webkit-touch-callout: default !important; }",
            jsCode = "['copy','cut','selectstart','contextmenu'].forEach(e=>document.addEventListener(e,ev=>ev.stopPropagation(),true));",
            isEnabled = false,
            isBuiltIn = true
        ),
        UserscriptEntity(
            name = "Bypass Paste Block",
            version = "1.0.0",
            description = "Allows pasting into password and form fields that disable paste events.",
            matchPatterns = "*://*/*",
            runAt = "document-end",
            jsCode = "document.addEventListener('paste',e=>e.stopImmediatePropagation(),true);",
            isEnabled = true,
            isBuiltIn = true
        ),
        UserscriptEntity(
            name = "Force Pinch-to-Zoom",
            version = "1.1.0",
            description = "Overrides restrictive viewport meta tags so you can zoom freely on any site.",
            matchPatterns = "*://*/*",
            runAt = "document-end",
            jsCode = "(function(){const m=document.querySelector('meta[name=viewport]');if(m){m.setAttribute('content','width=device-width,initial-scale=1.0,maximum-scale=5.0,user-scalable=yes');}})();",
            isEnabled = true,
            isBuiltIn = true
        ),
        UserscriptEntity(
            name = "Auto-Expand Spoilers & Details",
            version = "1.0.0",
            description = "Automatically opens collapsed HTML <details> blocks for distraction-free reading.",
            matchPatterns = "*://*/*",
            runAt = "document-idle",
            jsCode = "document.querySelectorAll('details:not([open])').forEach(d=>d.setAttribute('open',''));",
            isEnabled = false,
            isBuiltIn = true
        ),
        UserscriptEntity(
            name = "Video Playback Enhancer",
            version = "1.0.0",
            description = "Hooks HTML5 video elements for smooth variable playback speed control (0.25x–4.0x).",
            matchPatterns = "*://*/*",
            runAt = "document-idle",
            jsCode = "window.__aetherSetVideoSpeed=(r)=>{document.querySelectorAll('video').forEach(v=>{v.playbackRate=Math.max(0.25,Math.min(4.0,r));});};",
            isEnabled = true,
            isBuiltIn = true
        )
    )
}
