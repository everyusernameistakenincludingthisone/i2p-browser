package com.example.core

data class SearchEngineOption(
    val id: String,
    val name: String,
    val urlTemplate: String,
    val description: String,
)

data class StarterBookmark(
    val title: String,
    val url: String,
    val subtitle: String,
)

data class SpecEntry(
    val name: String,
    val standard: String,
    val summary: String,
)

data class GuideSection(
    val title: String,
    val body: String,
)

object BrowserCatalog {
    val searchEngines = listOf(
        SearchEngineOption(
            id = "notbob",
            name = "notbob",
            urlTemplate = "http://notbob.i2p/search/?q=%s",
            description = "Community .i2p search engine",
        ),
        SearchEngineOption(
            id = "legwork",
            name = "Legwork",
            urlTemplate = "http://legwork.i2p/?q=%s",
            description = "Full-text eepsite search inside I2P",
        ),
        SearchEngineOption(
            id = "epsilon",
            name = "Epsilon",
            urlTemplate = "http://epsilon.i2p/search?q=%s",
            description = "Fast directory & eepsite lookup",
        ),
    )

    val starterSites = listOf(
        StarterBookmark("I2P Project", "http://i2p-projekt.i2p/", "Official docs & network news"),
        StarterBookmark("notbob Search", "http://notbob.i2p/", "Search & active site monitor"),
        StarterBookmark("stats.i2p", "http://stats.i2p/", "Network directory & addressbook"),
        StarterBookmark("identiguy", "http://identiguy.i2p/", "Live eepsite index"),
        StarterBookmark("legwork", "http://legwork.i2p/", "I2P search engine"),
        StarterBookmark("zzz Forum", "http://zzz.i2p/", "Developer forum & updates"),
    )

    val specifications = listOf(
        SpecEntry("I2P HTTP Proxy", "I2P Client Proxy Specification", "External loopback HTTP/HTTPS proxy tunnel (default 127.0.0.1:4444) — no bundled router."),
        SpecEntry("I2P SOCKS5 Probe", "RFC 1928 / I2P SOCKS Spec", "Local router detection on port 4447 for i2pd, Java I2P, and I2pk."),
        SpecEntry("Base32 Addresses", "I2P Naming & Base32 (.b32.i2p)", "Strict validation of 52–60 character .b32.i2p cryptographic hostnames."),
        SpecEntry("Jump Links & hosts.txt", "I2P Addressbook / Addresshelper Spec", "Explicit confirmation flow for ?i2paddresshelper= links and hosts.txt import/export."),
        SpecEntry("URI Isolation", "RFC 3986 (Uniform Resource Identifier)", "Fail-closed parser blocking clearnet domains, direct IPs, userinfo spoofing, and unsafe schemes."),
        SpecEntry("HTTP Semantics", "RFC 9110 / RFC 9112", "Hardened HTTP client pinned to loopback proxy with normalized headers and zero redirect leaks."),
        SpecEntry("Web Standards", "HTML5 / CSS3 / ECMAScript + CSP L3", "Standards-compliant rendering, Reader Mode, Force Dark, and strict offline snapshot CSP."),
        SpecEntry("Anti-Tracking & GPC", "W3C Global Privacy Control / DNT", "Sends Sec-GPC: 1 and DNT: 1 while masking WebRTC, sensors, and fingerprinting APIs."),
        SpecEntry("Encryption at Rest", "Android Keystore AES-256-GCM", "Hardware-backed symmetric authenticated encryption for sensitive settings and local secrets."),
        SpecEntry("PIN Hashing", "PBKDF2-HMAC-SHA256 (NIST SP 800-132)", "120,000-iteration salted key derivation with constant-time check and progressive lockout."),
        SpecEntry("QR Codes", "ISO/IEC 18004", "Fully offline ZXing QR encoding and camera decoding with zero external telemetry."),
        SpecEntry("Bookmark Portability", "Netscape Bookmark HTML v1 & JSON", "Cross-browser import and export via Storage Access Framework without broad storage permissions."),
        SpecEntry("In-App PDF Viewer", "PDF 1.7 (Android PdfRenderer)", "Private, zero-external-intent document rendering inside the app."),
        SpecEntry("Quick Settings & FGS", "Android TileService / Foreground Service", "2 Quick Settings tiles and persistent Kill Switch control bar with explicit specialUse type."),
        SpecEntry("UI Design System", "Material Design 3 + WCAG 2.2 AA", "True AMOLED black Cyberpunk Edgerunner styling with >= 48dp touch targets and scalable fonts."),
    )

    val userGuide = listOf(
        GuideSection(
            "1. Connect Your I2P Router",
            "i2p Browser never connects to the normal internet. Install and start a separate I2P router app on your phone (such as i2pd, Java I2P, or I2pk). Tap the status badge at the top of the screen to open the Connection Helper—it automatically checks if your router is ready and tells you in plain English what to do if it isn't.",
        ),
        GuideSection(
            "2. Browsing Safely (.i2p Only)",
            "Type any .i2p or .b32.i2p address—or type normal keywords to search using your chosen .i2p search engine. If you tap a link or type a regular website (like example.com), i2p Browser automatically blocks it so your real connection never leaks. If your router stops responding, the browser pauses instead of falling back to the open web.",
        ),
        GuideSection(
            "3. Tabs, Groups & Private Mode",
            "Tap the tab counter button at the bottom right to view all open tabs, pin your favorites, organize tabs into color-coded groups, or reopen a tab you just closed. Switch to the Private tab filter for throwaway browsing—Private tabs keep separate cookies and are wiped clean the moment you close them or tap Burn.",
        ),
        GuideSection(
            "4. Everyday Reading Tools",
            "Use the browser menu for Reader Mode (clean clutter-free text), Force Dark Mode, Page Zoom (75%–200%), Find in Page, Desktop Site view, Reading List, and Offline Saved Pages. Downloads run strictly through your I2P router and open safely inside the built-in image, text, and PDF viewer.",
        ),
        GuideSection(
            "5. Privacy Shield & Security Levels",
            "Tap the Shield icon in the address bar to choose Standard, Safer, or Strictest protection for the whole browser or just the current site. Strictest blocks scripts, third-party assets, and extra browser features that websites use to track you. Jump links (addresshelper links) always ask for your permission before saving to your Addressbook.",
        ),
        GuideSection(
            "6. Profiles, App Lock & Screenshot Block",
            "Keep work, personal, and anonymous browsing completely separate using Profiles. In Settings, you can optionally lock the whole app with a PIN and fingerprint/face unlock, or put a separate lock on any individual profile. Turn on Block Screenshots to hide your screen from screen capture and the Android app switcher.",
        ),
        GuideSection(
            "7. Burn Session & Emergency Kill Switch",
            "The flame (Burn) button clears your current session's cookies, cache, and private tabs in one tap. The red Emergency Kill Switch goes further—it cuts every active connection and download immediately, resets in-memory keys, and locks down your session. You can also trigger Kill Switch from the notification bar or Android Quick Settings.",
        ),
        GuideSection(
            "8. Backups, QR Codes & Battery Saver",
            "Export or import your bookmarks, reading list, and addressbook anytime from Settings or the Library—no broad storage access required. Tap the QR icon to share any .i2p link with another phone or scan a QR code with your camera. Choose Fast, Balanced, or Battery Saver to tune power usage and background checks.",
        ),
    )
}
