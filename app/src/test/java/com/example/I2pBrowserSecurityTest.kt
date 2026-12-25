package com.example

import com.example.core.DataPortability
import com.example.core.I2pUrlPolicy
import com.example.core.RouterConsolePolicy
import com.example.core.SecureVault
import com.example.core.UrlDecisionKind
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class I2pBrowserSecurityTest {

    @Test
    fun `allows valid i2p and b32 addresses`() {
        val normal = I2pUrlPolicy.evaluate("http://i2p-projekt.i2p/en/")
        assertTrue(normal.isAllowed)
        assertEquals(UrlDecisionKind.ALLOWED_I2P, normal.kind)

        val b32Host = "a".repeat(52) + ".b32.i2p"
        val b32 = I2pUrlPolicy.evaluate("http://$b32Host/index.html")
        assertTrue(b32.isAllowed)
        assertTrue(b32.isB32)
    }

    @Test
    fun `blocks clearnet domains direct IPs and unsafe schemes`() {
        assertFalse(I2pUrlPolicy.evaluate("https://example.com").isAllowed)
        assertFalse(I2pUrlPolicy.evaluate("http://1.1.1.1").isAllowed)
        assertFalse(I2pUrlPolicy.evaluate("http://[2606:4700:4700::1111]/").isAllowed)
        assertFalse(I2pUrlPolicy.evaluate("javascript:alert(1)").isAllowed)
        assertFalse(I2pUrlPolicy.evaluate("data:text/html,hi").isAllowed)
        assertFalse(I2pUrlPolicy.evaluate("file:///etc/passwd").isAllowed)
        assertFalse(I2pUrlPolicy.evaluate("intent://scan/#Intent;end").isAllowed)
    }

    @Test
    fun `blocks host confusion and userinfo spoofing`() {
        assertFalse(I2pUrlPolicy.evaluate("http://safe.i2p@evil.com/").isAllowed)
        assertFalse(I2pUrlPolicy.evaluate("http://evil.com\\@safe.i2p/").isAllowed)
        assertFalse(I2pUrlPolicy.evaluate("http://evil.com%40safe.i2p/").isAllowed)
    }

    @Test
    fun `loopback router console only allowed when opted in`() {
        val blocked = I2pUrlPolicy.evaluate("http://127.0.0.1:7657/home", RouterConsolePolicy(allowed = false))
        assertFalse(blocked.isAllowed)

        val allowed = I2pUrlPolicy.evaluate("http://127.0.0.1:7657/home", RouterConsolePolicy(allowed = true))
        assertTrue(allowed.isAllowed)
        assertEquals(UrlDecisionKind.ALLOWED_ROUTER_CONSOLE, allowed.kind)

        val wrongPort = I2pUrlPolicy.evaluate("http://127.0.0.1:9999/", RouterConsolePolicy(allowed = true))
        assertFalse(wrongPort.isAllowed)
    }

    @Test
    fun `omnibox resolves keywords to i2p search and rejects typed clearnet domains`() {
        val template = "http://notbob.i2p/search/?q=%s"
        val search = I2pUrlPolicy.resolveOmniboxInput("privacy news", template)
        assertTrue(search.isAllowed)
        assertTrue(search.normalizedUrl.startsWith("http://notbob.i2p/search/?q=privacy+news"))

        val clearnet = I2pUrlPolicy.resolveOmniboxInput("example.com", template)
        assertFalse(clearnet.isAllowed)
        assertEquals(UrlDecisionKind.BLOCKED_CLEARNET, clearnet.kind)
    }

    @Test
    fun `parses i2paddresshelper jump link safely`() {
        val dest = "A".repeat(64)
        val info = I2pUrlPolicy.parseJumpLink("http://newhost.i2p/?i2paddresshelper=$dest&ref=dir")
        assertNotNull(info)
        assertEquals("newhost.i2p", info!!.hostname)
        assertEquals("http://newhost.i2p/?ref=dir", info.cleanUrl)
        assertNull(I2pUrlPolicy.parseJumpLink("http://evil.com/?i2paddresshelper=$dest"))
    }

    @Test
    fun `import filters out non-i2p bookmarks and parses hosts txt`() {
        val html = """
            <DT><A HREF="http://valid.i2p/">Valid</A>
            <DT><A HREF="https://evil.com/">Clearnet</A>
        """.trimIndent()
        val parsedHtml = DataPortability.importAny(html)
        assertEquals(1, parsedHtml.bookmarks.size)
        assertEquals("http://valid.i2p/", parsedHtml.bookmarks.first().second)

        val hosts = """
            # comment
            alpha.i2p=aaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaa.b32.i2p
            bad.com=bbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbb
        """.trimIndent()
        val parsedHosts = DataPortability.importAny(hosts)
        assertEquals(1, parsedHosts.addressbookEntries.size)
        assertEquals("alpha.i2p", parsedHosts.addressbookEntries.first().first)
    }

    @Test
    fun `progressive pin lockout escalates after 3 failed attempts`() {
        assertEquals(0L, SecureVault.lockoutDurationMs(1))
        assertEquals(0L, SecureVault.lockoutDurationMs(2))
        assertEquals(15_000L, SecureVault.lockoutDurationMs(3))
        assertEquals(30_000L, SecureVault.lockoutDurationMs(4))
        assertEquals(60_000L, SecureVault.lockoutDurationMs(5))
    }

    @Test
    fun `blocks multi-label clearnet subdomains in omnibox`() {
        val template = "http://notbob.i2p/search/?q=%s"
        assertFalse(I2pUrlPolicy.resolveOmniboxInput("www.example.com", template).isAllowed)
        assertFalse(I2pUrlPolicy.resolveOmniboxInput("news.ycombinator.com/item", template).isAllowed)
        assertFalse(I2pUrlPolicy.evaluate("http://safe.i2p%40evil.org/").isAllowed)
    }

    @Test
    fun `qr codec handles invalid row stride safely without crashing`() {
        assertNull(com.example.core.QrCodec.decodeYuv(ByteArray(10), width = 8, height = 8, rowStride = 8))
        assertNull(com.example.core.QrCodec.decodeYuv(ByteArray(64), width = 8, height = 8, rowStride = 4))
    }
}
