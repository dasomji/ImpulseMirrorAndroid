package io.github.dasomji.impulsemirror.domain

import org.junit.Assert.assertEquals
import org.junit.Test

class SiteIconLinksTest {
    private val fallback = "https://example.com/favicon.ico"

    @Test fun `the smallest icon that is big enough comes first, then the biggest of the rest`() {
        val html = """
            <link rel="stylesheet" href="/a.css">
            <link rel="icon" sizes="16x16" href="/16.png">
            <link rel='shortcut icon' sizes='32x32 96x96' href='/96.png'>
            <LINK HREF=/512.png REL=icon SIZES=512x512>
            <link rel="apple-touch-icon" href="/touch.png"/>
        """
        assertEquals(
            listOf("touch.png", "512.png", "96.png", "16.png").map { "https://example.com/$it" } + fallback,
            SiteIconLinks.find(html, "https://example.com/")
        )
    }

    @Test fun `relative, protocol-relative and escaped addresses resolve against the final page`() {
        val html = """<link rel="icon" href="img/i.png?a=1&amp;b=2"><link rel="icon" href="//cdn.example.net/i.png">"""
        assertEquals(
            listOf(
                "https://www.example.com/home/img/i.png?a=1&b=2",
                "https://cdn.example.net/i.png",
                "https://www.example.com/favicon.ico"
            ),
            SiteIconLinks.find(html, "https://www.example.com/home/")
        )
    }

    @Test fun `icons that can't or shouldn't be fetched are left out`() {
        val html = """
            <!-- <link rel="icon" href="/old.png"> -->
            <link rel="icon" href="/i.svg"><link rel="icon" type="image/svg+xml" href="/i">
            <link rel="mask-icon" href="/mask.png"><link rel="icon" href="http://example.com/plain.png">
            <link rel="icon" href="data:image/png;base64,AAAA"><link rel="icon" href=""><link rel="icon">
            <link rel="icon" href="/bad path.png">
        """
        assertEquals(listOf(fallback), SiteIconLinks.find(html, "https://example.com/"))
    }

    @Test fun `a page without links still has the well-known address`() {
        assertEquals(listOf(fallback), SiteIconLinks.find("", "https://example.com/some/page"))
    }
}
