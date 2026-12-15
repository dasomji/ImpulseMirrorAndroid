package io.github.dasomji.impulsemirror.domain

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class WebAppTest {
    private val brave = "com.brave.browser"
    private val chromiumWindow = "org.chromium.chrome.browser.webapps.WebappActivity"
    private val firefoxLaunch = "mozilla.components.feature.pwa.WebAppLauncherActivity"
    private val firefoxWindow = "org.mozilla.fenix.customtabs.ExternalAppBrowserActivity"
    private val names = WebAppNames()

    @Test fun `keys round-trip and never match an app or a website`() {
        val app = WebApp(brave, "AC/DC: live")
        assertEquals(app, WebApp.of(app.key))
        listOf(null, brave, Website.key("reddit.com"), "webapp:", "webapp:$brave", "webapp:$brave/").forEach {
            assertNull(it, WebApp.of(it))
        }
    }

    @Test fun `chromium windows carry the name`() {
        assertEquals("Squoosh", names.nameOf(chromiumWindow, "Squoosh", "Brave", 0))
        assertNull(names.nameOf(chromiumWindow, "Brave", "Brave", 0))
        assertNull(names.nameOf(chromiumWindow, null, "Brave", 0))
    }

    @Test fun `firefox web apps are named by the icon tapped to start them`() {
        names.onHomeTap("Squoosh", 1_000)
        assertEquals("Squoosh", names.nameOf(firefoxLaunch, "Firefox", "Firefox", 1_200))
        // One tap starts one web app; the window that follows adds nothing.
        assertNull(names.nameOf(firefoxWindow, "Firefox", "Firefox", 1_300))
    }

    @Test fun `the tap may be reported after the launch`() {
        assertNull(names.nameOf(firefoxLaunch, "Firefox", "Firefox", 1_000))
        names.onHomeTap("Squoosh", 1_050)
        assertEquals("Squoosh", names.nameOf(firefoxWindow, "Firefox", "Firefox", 1_100))
    }

    @Test fun `a link opened in firefox after some tap is not a web app`() {
        names.onHomeTap("Gmail", 1_000)
        assertNull(names.nameOf(firefoxWindow, "Firefox", "Firefox", 2_000))
        assertNull(names.nameOf(firefoxLaunch, "Firefox", "Firefox", 20_000))
    }

    private fun mirrors(tracked: Boolean = false, counts: Boolean = false, vararg apps: String) =
        BrowserMirrors(brave, tracked, counts, apps.map { WebApp(brave, it).key }.toSet())

    private val squoosh = WebApp(brave, "Squoosh")
    private val other = WebApp(brave, "Other")
    private val standIn = ForegroundTracker.webApp(brave)

    @Test fun `a mirrored web app is itself, whatever its browser's mirror does`() {
        listOf(mirrors(apps = arrayOf("Squoosh")), mirrors(true, false, "Squoosh"), mirrors(true, true, "Squoosh")).forEach {
            assertEquals(squoosh.key, it.inFront(BrowserWindow.WebApp, "launcher", squoosh))
            assertEquals(squoosh.key, it.inFront(BrowserWindow.WebApp, squoosh.key, null))
            assertEquals(squoosh.key, it.inFront(BrowserWindow.Unknown, squoosh.key, null))
            assertEquals(brave, it.inFront(BrowserWindow.Browser, squoosh.key, null))
        }
    }

    @Test fun `other web apps follow the browser's mirror`() {
        assertEquals(brave, mirrors(apps = arrayOf("Squoosh")).inFront(BrowserWindow.WebApp, squoosh.key, other))
        assertEquals(standIn, mirrors(true, false, "Squoosh").inFront(BrowserWindow.WebApp, squoosh.key, other))
        assertEquals(brave, mirrors(true, true, "Squoosh").inFront(BrowserWindow.WebApp, "launcher", other))
        assertEquals(standIn, mirrors(tracked = true).inFront(BrowserWindow.WebApp, "launcher", null))
    }

    @Test fun `a splash screen is waited out only when it matters`() {
        assertNull(mirrors(tracked = true).inFront(BrowserWindow.Unknown, "launcher", null))
        assertNull(mirrors(true, true, "Squoosh").inFront(BrowserWindow.Unknown, "launcher", null))
        assertEquals(brave, mirrors(true, true).inFront(BrowserWindow.Unknown, "launcher", null))
        assertEquals(brave, mirrors(apps = arrayOf("Squoosh")).inFront(BrowserWindow.Unknown, "launcher", null))
    }
}
