package io.github.dasomji.impulsemirror.domain

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class BrowserWindowTest {
    private fun kind(className: String?, activity: Boolean = true) = BrowserWindow.of(className) { activity }

    @Test fun `web app activities are told from browser ones`() {
        assertEquals(BrowserWindow.WebApp, kind("org.chromium.chrome.browser.webapps.WebappActivity"))
        assertEquals(BrowserWindow.WebApp, kind("org.chromium.chrome.browser.webapps.SameTaskWebApkActivity"))
        assertEquals(BrowserWindow.WebApp, kind("org.mozilla.fenix.customtabs.ExternalAppBrowserActivity"))
        assertEquals(BrowserWindow.Browser, kind("org.chromium.chrome.browser.ChromeTabbedActivity"))
        assertEquals(BrowserWindow.Browser, kind("org.chromium.chrome.browser.customtabs.CustomTabActivity"))
        assertEquals(BrowserWindow.Browser, kind("org.mozilla.fenix.HomeActivity"))
    }

    @Test fun `dialogs and splash screens say nothing`() {
        assertEquals(BrowserWindow.Unknown, kind("android.widget.FrameLayout", activity = false))
        assertEquals(BrowserWindow.Unknown, kind(null))
    }

    @Test fun `leaving a web app for the browser is an open of the browser`() {
        val chrome = "com.android.chrome"
        val t = ForegroundTracker("own")
        fun feed(pkg: String) = t.onWindowChanged(pkg) { it == chrome }
        assertNull(feed("launcher"))
        assertNull(feed(ForegroundTracker.webApp(chrome)))
        assertEquals(chrome, feed(chrome))
    }
}
