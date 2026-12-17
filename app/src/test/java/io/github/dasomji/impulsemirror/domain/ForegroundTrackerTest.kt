package io.github.dasomji.impulsemirror.domain

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class ForegroundTrackerTest {
    private val tracked = setOf("com.reddit.frontpage")
    private val own = "io.github.dasomji.impulsemirror"
    private val t = ForegroundTracker(own).apply {
        transparentPackages =
            ForegroundTracker.DEFAULT_TRANSPARENT + "com.google.android.inputmethod.latin"
    }

    private fun feed(pkg: String?, ownVisit: Boolean = false, hidden: Boolean = false, at: Long = 0L) =
        t.onWindowChanged(pkg, ownVisit, hidden, at) { it in tracked }

    @Test
    fun unlockingBackIntoTheAppIsNotAnOpen() {
        feed("launcher")
        feed("com.reddit.frontpage")
        t.onScreenOff()
        // The lock screen, and on some phones the launcher or an always-on display.
        assertNull(feed("com.samsung.android.app.aodservice", hidden = true))
        assertNull(feed("launcher", hidden = true))
        t.onAwake(10_000)
        assertNull(feed("launcher", at = 10_200)) // the unlock animation
        assertNull(feed("com.reddit.frontpage", at = 10_400))
        assertEquals("com.reddit.frontpage", t.current)
        // Leaving it afterwards and coming back is a real open.
        feed("launcher", at = 10_500)
        assertEquals("com.reddit.frontpage", feed("com.reddit.frontpage", at = 10_600))
    }

    @Test
    fun afterTheUnlockMomentHomeIsAChoice() {
        feed("launcher")
        feed("com.reddit.frontpage")
        t.onScreenOff()
        t.onAwake(10_000)
        assertNull(feed("launcher", at = 11_500))
        assertEquals("com.reddit.frontpage", feed("com.reddit.frontpage", at = 12_000))
    }

    @Test
    fun wakingOnAnotherAppStillCountsTheTrackedOne() {
        feed("launcher")
        t.onScreenOff()
        t.onAwake(10_000)
        assertNull(feed("launcher", at = 10_100)) // the screen went off on Home: Home is where it resumes
        assertEquals("com.reddit.frontpage", feed("com.reddit.frontpage", at = 10_400))
    }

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

    @Test
    fun reflectionHandsBackButOpeningTheAppIsAVisit() {
        assertEquals("com.reddit.frontpage", feed("com.reddit.frontpage"))
        assertNull(feed(own)) // the reflection, or a sheet over it
        assertNull(feed("com.reddit.frontpage"))
        assertNull(feed(own, ownVisit = true))
        assertEquals("com.reddit.frontpage", feed("com.reddit.frontpage"))
    }

    @Test
    fun permissionDialogsAreNotDepartures() {
        assertEquals("com.reddit.frontpage", feed("com.reddit.frontpage"))
        assertNull(feed("com.google.android.permissioncontroller"))
        assertNull(feed("com.reddit.frontpage"))
    }
}
