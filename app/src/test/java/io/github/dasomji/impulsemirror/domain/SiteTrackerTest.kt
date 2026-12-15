package io.github.dasomji.impulsemirror.domain

import io.github.dasomji.impulsemirror.domain.SiteTracker.Page
import org.junit.Assert.assertEquals
import org.junit.Test

class SiteTrackerTest {
    private val chrome = "com.android.chrome"
    private val t = SiteTracker()
    private val reddit = Page.Opened("reddit.com")

    private fun page(host: String, at: Long, browser: String = chrome) =
        t.onPage(browser, host, at) { Website.match(it, listOf("reddit.com", "x.com")) }

    @Test fun `navigating to a tracked site opens it once`() {
        t.onForeground(chrome)
        assertEquals(Page.Nothing, page("example.com", 10))
        assertEquals(reddit, page("reddit.com", 20))
        assertEquals(Page.Nothing, page("www.reddit.com", 30)) // redirect within the site
        assertEquals(Page.Opened("x.com"), page("x.com", 40))
        assertEquals(reddit, page("reddit.com", 50))
    }

    @Test fun `a link straight to a tracked site does not wait when the browser was left elsewhere`() {
        t.onForeground(chrome)
        page("example.com", 0)
        t.onForeground("mail")
        t.onForeground(chrome)
        assertEquals(reddit, page("reddit.com", 1_000))
    }

    @Test fun `a browser not seen before settles first, since its old tab may show`() {
        t.onForeground(chrome)
        assertEquals(Page.Settling(SiteTracker.SETTLE_MILLIS), page("reddit.com", 5_000)) // however long it took to start
        assertEquals(Page.Nothing, page("example.com", 5_200))
        assertEquals(reddit, page("reddit.com", 5_300))
    }

    @Test fun `coming back to a tracked site is a new open, after it settles`() {
        t.onForeground(chrome)
        page("example.com", 5)
        page("reddit.com", 10)
        t.onForeground("launcher")
        t.onForeground(chrome)
        assertEquals(Page.Settling(SiteTracker.SETTLE_MILLIS), page("reddit.com", 2_050))
        assertEquals(Page.Settling(SiteTracker.SETTLE_MILLIS - 50), page("reddit.com", 2_100))
        assertEquals(reddit, page("reddit.com", 2_050 + SiteTracker.SETTLE_MILLIS))
    }

    @Test fun `the old tab flashing by on the way to another page is not an open`() {
        t.onForeground(chrome)
        page("example.com", 5)
        page("reddit.com", 10)
        t.onForeground("mail")
        t.onForeground(chrome)
        page("reddit.com", 2_050)
        assertEquals(Page.Nothing, page("example.com", 2_120))
    }

    @Test fun `reports from a browser that is not in front are ignored`() {
        t.onForeground("launcher")
        assertEquals(Page.Nothing, page("reddit.com", 10))
        t.onForeground(ForegroundTracker.webApp(chrome))
        assertEquals(Page.Nothing, page("reddit.com", 30))
        t.onForeground("org.mozilla.firefox")
        assertEquals(Page.Nothing, page("reddit.com", 50))
    }
}
