package io.github.dasomji.impulsemirror.interception

import android.accessibilityservice.AccessibilityService
import android.graphics.PixelFormat
import android.os.Build
import android.os.Handler
import android.os.Looper
import android.view.View
import android.view.WindowManager
import io.github.dasomji.impulsemirror.R

/**
 * A plain sheet in the reflection's background colour, put over the screen the instant a tracked app opens
 * and lifted once the reflection is showing. Starting an activity takes a few frames (more on a cold process
 * or a slow phone); the shield keeps the guarded app's first frames out of sight meanwhile. An accessibility
 * overlay needs no extra permission. It never outlives [TIMEOUT_MILLIS], so a failed launch can't strand it.
 */
class Shield(private val service: AccessibilityService) {
    private val windows = service.getSystemService(WindowManager::class.java)
    private val main = Handler(Looper.getMainLooper())
    private val lift = Runnable { hide() }
    private var view: View? = null

    val isUp: Boolean get() = view != null

    /** The app being covered while its reflection starts. */
    var covering: String? = null
        private set

    fun show(packageName: String) {
        covering = packageName
        main.removeCallbacks(lift)
        main.postDelayed(lift, TIMEOUT_MILLIS)
        if (view != null) return
        val sheet = View(service).apply { setBackgroundColor(service.getColor(R.color.surface)) }
        val params = WindowManager.LayoutParams(
            WindowManager.LayoutParams.MATCH_PARENT,
            WindowManager.LayoutParams.MATCH_PARENT,
            WindowManager.LayoutParams.TYPE_ACCESSIBILITY_OVERLAY,
            WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN or
                WindowManager.LayoutParams.FLAG_LAYOUT_NO_LIMITS,
            PixelFormat.OPAQUE
        ).apply {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
                layoutInDisplayCutoutMode = WindowManager.LayoutParams.LAYOUT_IN_DISPLAY_CUTOUT_MODE_SHORT_EDGES
            }
            windowAnimations = 0
        }
        if (runCatching { windows.addView(sheet, params) }.isSuccess) view = sheet
    }

    /** Lift after [delayMillis], giving a window that just appeared time to draw its first frame. */
    fun hide(delayMillis: Long = 0) {
        main.removeCallbacks(lift)
        if (delayMillis > 0) {
            main.postDelayed(lift, delayMillis)
            return
        }
        view?.let { runCatching { windows.removeViewImmediate(it) } }
        view = null
        covering = null
    }

    companion object {
        const val TIMEOUT_MILLIS = 2_500L

        /** Frames for the reflection window to draw before the sheet comes off. */
        const val SETTLE_MILLIS = 48L
    }
}
