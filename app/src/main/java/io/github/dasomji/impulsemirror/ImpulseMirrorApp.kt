package io.github.dasomji.impulsemirror

import android.app.Application
import android.content.Context
import androidx.core.app.NotificationManagerCompat
import io.github.dasomji.impulsemirror.data.AppDatabase
import io.github.dasomji.impulsemirror.data.InstalledApps
import io.github.dasomji.impulsemirror.data.ReachRecorder
import io.github.dasomji.impulsemirror.data.Settings
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob

/** Manual dependency container: one database, one settings store, one recorder per process. */
class AppContainer(context: Context) {
    val db: AppDatabase = AppDatabase.build(context)
    val settings = Settings(context)
    val installedApps = InstalledApps(context)
    val recorder = ReachRecorder(db, settings) { NotificationManagerCompat.from(context).areNotificationsEnabled() }
    val appScope = CoroutineScope(SupervisorJob() + Dispatchers.Default)
}

class ImpulseMirrorApp : Application() {
    lateinit var container: AppContainer
        private set

    override fun onCreate() {
        super.onCreate()
        container = AppContainer(this)
    }
}

val Context.container: AppContainer get() = (applicationContext as ImpulseMirrorApp).container
