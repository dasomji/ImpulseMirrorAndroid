package io.github.dasomji.impulsemirror

import android.content.Context
import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import io.github.dasomji.impulsemirror.ui.nav.AppNavHost
import io.github.dasomji.impulsemirror.ui.theme.ImpulseMirrorTheme

class MainActivity : ComponentActivity() {
    private var pendingMirror by mutableStateOf<Long?>(null)

    override fun onCreate(savedInstanceState: Bundle?) {
        enableEdgeToEdge()
        super.onCreate(savedInstanceState)
        pendingMirror = intent.mirrorExtra()
        setContent {
            ImpulseMirrorTheme {
                AppNavHost(container, openMirror = pendingMirror, onMirrorOpened = { pendingMirror = null })
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        pendingMirror = intent.mirrorExtra()
    }

    private fun Intent.mirrorExtra(): Long? = getLongExtra(EXTRA_MIRROR, -1).takeIf { it >= 0 }

    companion object {
        const val EXTRA_MIRROR = "mirrorTargetId"

        /** Opens the app on one mirror. */
        fun mirrorIntent(context: Context, targetId: Long): Intent = Intent(context, MainActivity::class.java)
            .putExtra(EXTRA_MIRROR, targetId)
            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP)
    }
}
