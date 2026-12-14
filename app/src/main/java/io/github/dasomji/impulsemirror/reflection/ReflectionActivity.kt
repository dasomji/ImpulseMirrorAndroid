package io.github.dasomji.impulsemirror.reflection

import android.content.Context
import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import io.github.dasomji.impulsemirror.MainActivity
import io.github.dasomji.impulsemirror.container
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

    private fun render(intent: Intent) {
        val targetId = intent.getLongExtra(EXTRA_TARGET, -1)
        val reachId = intent.getLongExtra(EXTRA_REACH, -1).takeIf { it >= 0 }
        setContent {
            ImpulseMirrorTheme {
                QuickReflectionScreen(
                    targetId = targetId,
                    reachId = reachId,
                    container = container,
                    actions = actions
                )
            }
        }
    }

    private val actions = object : ReflectionActions {
        override fun openTarget(packageName: String): Boolean {
            val launch = container.installedApps.launchIntent(packageName) ?: return false
            startActivity(launch.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
            finishAndRemoveTask()
            return true
        }

        override fun seeMirror(targetId: Long) {
            startActivity(MainActivity.mirrorIntent(this@ReflectionActivity, targetId))
            finishAndRemoveTask()
        }

        override fun closeToApp() {
            startActivity(Intent(this@ReflectionActivity, MainActivity::class.java).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
            finishAndRemoveTask()
        }

        override fun putItDown() {
            startActivity(Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_HOME).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
            finishAndRemoveTask()
        }

        override fun done() {
            finishAndRemoveTask()
        }
    }

    companion object {
        private const val EXTRA_TARGET = "targetId"
        private const val EXTRA_REACH = "reachId"

        fun intent(context: Context, targetId: Long, reachId: Long?): Intent = Intent(context, ReflectionActivity::class.java)
            .putExtra(EXTRA_TARGET, targetId)
            .apply { if (reachId != null) putExtra(EXTRA_REACH, reachId) }
    }
}

interface ReflectionActions {
    /** Opens the guarded app; false when it cannot be launched any more. */
    fun openTarget(packageName: String): Boolean

    fun seeMirror(targetId: Long)

    fun closeToApp()

    /** Back out of the intercept without opening the app: go to the home screen. */
    fun putItDown()

    fun done()
}
