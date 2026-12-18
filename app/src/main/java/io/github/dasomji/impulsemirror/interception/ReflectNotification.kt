package io.github.dasomji.impulsemirror.interception

import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.app.RemoteInput
import io.github.dasomji.impulsemirror.R
import io.github.dasomji.impulsemirror.container
import io.github.dasomji.impulsemirror.data.TargetEntity
import io.github.dasomji.impulsemirror.domain.InputMethod
import io.github.dasomji.impulsemirror.domain.ReflectionCopy
import io.github.dasomji.impulsemirror.reflection.ReflectionActivity
import kotlinx.coroutines.launch

/**
 * The Minimal style, and Smart after the screen was off: the same question as a notification with an inline reply (iOS `OpenReflectNotice`).
 * Replying writes the words onto the reach already recorded at the open.
 */
object ReflectNotification {
    const val CHANNEL = "reflect"
    private const val KEY_REPLY = "reflection"
    private const val EXTRA_REACH = "reachId"

    fun ensureChannel(context: Context) {
        val nm = context.getSystemService(NotificationManager::class.java)
        if (nm.getNotificationChannel(CHANNEL) == null) {
            nm.createNotificationChannel(
                NotificationChannel(CHANNEL, "Reflection prompts", NotificationManager.IMPORTANCE_HIGH).apply {
                    description = "Asks what brought you to an app, for mirrors set to Minimal or Smart."
                }
            )
        }
    }

    /** Whether a prompt would actually be shown: app notifications on and our channel not blocked. */
    fun canPost(context: Context): Boolean {
        val nm = NotificationManagerCompat.from(context)
        if (!nm.areNotificationsEnabled()) return false
        ensureChannel(context)
        return nm.getNotificationChannelCompat(CHANNEL)?.importance != NotificationManagerCompat.IMPORTANCE_NONE
    }

    /** Posts the prompt; false when it couldn't be shown. */
    fun post(context: Context, target: TargetEntity, reachId: Long): Boolean {
        ensureChannel(context)
        val notificationId = reachId.toInt()
        val replyIntent = PendingIntent.getBroadcast(
            context,
            notificationId,
            Intent(context, ReplyReceiver::class.java).putExtra(EXTRA_REACH, reachId),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_MUTABLE
        )
        val reply = NotificationCompat.Action.Builder(R.drawable.ic_stat_mirror, "Reflect", replyIntent)
            .addRemoteInput(RemoteInput.Builder(KEY_REPLY).setLabel(ReflectionCopy.PLACEHOLDER).build())
            .setAllowGeneratedReplies(false)
            .build()
        val open = PendingIntent.getActivity(
            context,
            notificationId,
            ReflectionActivity.intent(context, target.id, reachId).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        val notification = NotificationCompat.Builder(context, CHANNEL)
            .setSmallIcon(R.drawable.ic_stat_mirror)
            .setContentTitle(target.displayName)
            .setContentText(ReflectionCopy.prompt(target.displayName))
            .setContentIntent(open)
            .addAction(reply)
            .setAutoCancel(true)
            .setTimeoutAfter(30 * 60 * 1000L)
            .setCategory(NotificationCompat.CATEGORY_REMINDER)
            .build()
        val nm = NotificationManagerCompat.from(context)
        if (!canPost(context)) return false
        return try {
            nm.notify(notificationId, notification)
            true
        } catch (_: SecurityException) {
            // Permission revoked between the check and the post.
            false
        }
    }

    class ReplyReceiver : BroadcastReceiver() {
        override fun onReceive(context: Context, intent: Intent) {
            val reachId = intent.getLongExtra(EXTRA_REACH, -1)
            val text = RemoteInput.getResultsFromIntent(intent)?.getCharSequence(KEY_REPLY)?.toString()
            if (reachId < 0 || text.isNullOrBlank()) return
            val pending = goAsync()
            context.container.appScope.launch {
                try {
                    context.container.recorder.saveReflection(reachId, text, InputMethod.Typed.raw)
                    NotificationManagerCompat.from(context).cancel(reachId.toInt())
                } finally {
                    pending.finish()
                }
            }
        }
    }
}
