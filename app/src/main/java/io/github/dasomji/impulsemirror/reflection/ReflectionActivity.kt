package io.github.dasomji.impulsemirror.reflection

import android.content.Context
import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.key
import io.github.dasomji.impulsemirror.MainActivity
import io.github.dasomji.impulsemirror.container
import io.github.dasomji.impulsemirror.data.TargetEntity
import io.github.dasomji.impulsemirror.domain.WebApp
import io.github.dasomji.impulsemirror.domain.Website
import io.github.dasomji.impulsemirror.interception.Reflections
import io.github.dasomji.impulsemirror.ui.theme.ImpulseMirrorTheme

/**
 * The intercept, in its own task so finishing it reveals the app it guarded (or, for a journal entry,
 * the mirror it was started from). Also hosts deliberate journal entries ([EXTRA_REACH] absent).
 */
class ReflectionActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        enableEdgeToEdge()
        super.onCreate(savedInstanceState)
        render(intent)
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        render(intent)
    }

    private var shownReach: Long? = null

    override fun onResume() {
        super.onResume()
        // After the first traversal: the shield over the guarded app can come off.
        window.decorView.post { Reflections.onReflectionShown?.invoke() }
    }

    override fun onDestroy() {
        if (isFinishing) shownReach?.let(Reflections.guard::resolved)
        super.onDestroy()
    }

    /** Clears the launch guard before leaving, so opening the app on purpose isn't bounced back here. */
    private fun leave() {
        shownReach?.let(Reflections.guard::resolved)
        finishAndRemoveTask()
    }

    private fun render(intent: Intent) {
        val targetId = intent.getLongExtra(EXTRA_TARGET, -1)
        val reachId = intent.getLongExtra(EXTRA_REACH, -1).takeIf { it >= 0 }
        // Re-fronted by the launch guard for the reflection already on screen: keep what was typed.
        if (reachId != null && reachId == shownReach) return
        shownReach = reachId
        setContent {
            ImpulseMirrorTheme {
                // A different request gets fresh state; the outgoing one keeps its words (see persistDraft).
                key(targetId, reachId) {
                    QuickReflectionScreen(
                        targetId = targetId,
                        reachId = reachId,
                        preview = preview(intent, targetId),
                        container = container,
                        actions = actions
                    )
                }
            }
        }
    }

    private val actions = object : ReflectionActions {
        override fun openTarget(packageName: String): Boolean {
            // A browser is right underneath, still on the page. Launching it would leave a web app, or a page opened
            // inside another app, for the browser's last tab.
            if (Website.domain(packageName) != null || WebApp.of(packageName) != null ||
                packageName in container.installedApps.browserPackages()
            ) {
                leave()
                return true
            }
            val launch = container.installedApps.launchIntent(packageName) ?: return false
            shownReach?.let(Reflections.guard::resolved)
            startActivity(launch.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
            finishAndRemoveTask()
            return true
        }

        override fun seeMirror(targetId: Long) {
            startActivity(MainActivity.mirrorIntent(this@ReflectionActivity, targetId))
            leave()
        }

        override fun closeToApp() {
            startActivity(Intent(this@ReflectionActivity, MainActivity::class.java).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
            leave()
        }

        override fun putItDown() {
            startActivity(Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_HOME).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
            leave()
        }

        override fun done() {
            leave()
        }
    }

    companion object {
        private const val EXTRA_TARGET = "targetId"
        private const val EXTRA_REACH = "reachId"
        private const val EXTRA_PACKAGE = "packageName"
        private const val EXTRA_NAME = "displayName"

        fun intent(context: Context, targetId: Long, reachId: Long?): Intent = Intent(context, ReflectionActivity::class.java)
            .putExtra(EXTRA_TARGET, targetId)
            .apply { if (reachId != null) putExtra(EXTRA_REACH, reachId) }

        /** Carries the app's name and package too, so the first frame is the question, not a blank wait for the database. */
        fun intent(context: Context, target: TargetEntity, reachId: Long): Intent = intent(context, target.id, reachId)
            .putExtra(EXTRA_PACKAGE, target.packageName)
            .putExtra(EXTRA_NAME, target.displayName)

        private fun preview(intent: Intent, targetId: Long): TargetEntity? {
            val pkg = intent.getStringExtra(EXTRA_PACKAGE) ?: return null
            val name = intent.getStringExtra(EXTRA_NAME) ?: return null
            return TargetEntity(id = targetId, packageName = pkg, displayName = name, trackedSince = 0)
        }
    }
}

interface ReflectionActions {
    /** Opens the guarded app; false when it cannot be launched any more. */
    fun openTarget(packageName: String): Boolean

    fun seeMirror(targetId: Long)

    /** Leave for Impulse Mirror itself: the guarded app couldn't be opened. */
    fun closeToApp()

    /** Back out of the intercept without opening the app: go to the home screen. */
    fun putItDown()

    fun done()
}
