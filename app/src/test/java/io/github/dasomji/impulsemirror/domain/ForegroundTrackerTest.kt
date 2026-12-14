package io.github.dasomji.impulsemirror.domain

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class ForegroundTrackerTest {
    private val tracked = setOf("com.reddit.frontpage")
    private val t = ForegroundTracker("io.github.dasomji.impulsemirror").apply {
        transparentPackages =
            ForegroundTracker.DEFAULT_TRANSPARENT + "com.google.android.inputmethod.latin"
    }

    private fun feed(pkg: String?) = t.onWindowChanged(pkg) { it in tracked }

    @Test
    fun opensFireOnceOnTransition() {
        assertNull(feed("com.google.android.apps.nexuslauncher"))
        assertEquals("com.reddit.frontpage", feed("com.reddit.frontpage"))
        assertNull(feed("com.reddit.frontpage")) // navigation inside the app
    }

    @Test
    fun ourOwnReflectionScreenIsTransparent() {
        feed("launcher")
        assertEquals("com.reddit.frontpage", feed("com.reddit.frontpage"))
        assertNull(feed("io.github.dasomji.impulsemirror"))
        assertNull(feed("com.reddit.frontpage")) // continuing into the app is not a new open
    }

    @Test
    fun shadeAndKeyboardDoNotCountAsLeaving() {
        feed("launcher")
        feed("com.reddit.frontpage")
        assertNull(feed("com.android.systemui"))
        assertNull(feed("com.google.android.inputmethod.latin"))
        assertNull(feed("com.reddit.frontpage"))
    }

    @Test
    fun leavingAndComingBackIsANewOpen() {
        feed("launcher")
        feed("com.reddit.frontpage")
        feed("launcher")
        assertEquals("com.reddit.frontpage", feed("com.reddit.frontpage"))
    }

    @Test
    fun untrackedAppsNeverFire() {
        assertNull(feed("com.android.chrome"))
        assertNull(feed(null))
    }
}
