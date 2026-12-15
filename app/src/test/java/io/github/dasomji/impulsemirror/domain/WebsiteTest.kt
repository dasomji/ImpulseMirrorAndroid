package io.github.dasomji.impulsemirror.domain

import java.io.File
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class WebsiteTest {
    @Test fun `links and bare domains reduce to a host`() {
        assertEquals("reddit.com", Website.host("reddit.com"))
        assertEquals("reddit.com", Website.host(" https://www.Reddit.com/r/all?x=1#top "))
        assertEquals("old.reddit.com", Website.host("old.reddit.com/r/all"))
        assertEquals("example.co.uk", Website.host("http://user@example.co.uk:8080/a"))
        assertEquals("news.ycombinator.com", Website.host("‎news.ycombinator.com‎"))
        assertEquals("xn--mnchen-3ya.de", Website.host("münchen.de"))
    }

    @Test fun `anything else is not a website`() {
        listOf(
            "", "reddit", "Search Google or type URL", "reddit.com login", "chrome://newtab", "about:blank",
            "192.168.1.1", "a..b", ".com", "file:///sdcard/a.html"
        ).forEach { assertNull(it, Website.host(it)) }
    }

    @Test fun `a domain covers its subdomains, the most specific one wins`() {
        val tracked = listOf("reddit.com", "old.reddit.com")
        assertEquals("reddit.com", Website.match("m.reddit.com", tracked))
        assertEquals("old.reddit.com", Website.match("old.reddit.com", tracked))
        assertNull(Website.match("notreddit.com", tracked))
        assertNull(Website.match("reddit.com.evil.io", tracked))
    }

    @Test fun `keys tell websites from apps`() {
        assertEquals("reddit.com", Website.domain(Website.key("reddit.com")))
        assertNull(Website.domain("com.reddit.frontpage"))
    }

    @Test fun `address bars show a host as text or as a spoken description`() {
        assertEquals("en.wikipedia.org", Browsers.shownHost("en.wikipedia.org/wiki/Mirror", null))
        assertEquals("en.wikipedia.org", Browsers.shownHost("", " en.wikipedia.org/wiki/Mirror. Search or enter address"))
        assertNull(Browsers.shownHost("", "reddit.com login. Search or enter address"))
        assertNull(Browsers.shownHost("Search Google or type URL", null))
        assertNull(Browsers.shownHost(null, null))
    }

    @Test fun `the website service is limited to exactly the known browsers`() {
        val xml = File("src/main/res/xml/website_service.xml").readText()
        val declared = Regex("android:packageNames=\"([^\"]+)\"").find(xml)!!.groupValues[1].split(',')
        assertEquals(Browsers.all.map { it.packageName }.sorted(), declared.sorted())
        assertTrue(Browsers.all.all { it.viewId != null || it.tag != null })
    }
}
