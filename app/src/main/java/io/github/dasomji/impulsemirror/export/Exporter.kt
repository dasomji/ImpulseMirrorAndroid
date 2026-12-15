package io.github.dasomji.impulsemirror.export

import android.content.Context
import android.content.Intent
import androidx.core.content.FileProvider
import io.github.dasomji.impulsemirror.AppContainer
import io.github.dasomji.impulsemirror.domain.ReflectionsExport
import java.io.File
import java.time.Instant
import java.time.ZoneId
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/** Writes the export to app-private cache and hands it to the share sheet; nothing is uploaded by the app. */
class Exporter(private val context: Context, private val container: AppContainer) {
    data class Written(val reaches: Int, val withWords: Int, val share: Intent)

    suspend fun write(zone: ZoneId = ZoneId.systemDefault(), now: Instant = Instant.now()): Written = withContext(Dispatchers.IO) {
        val targets = container.db.targets().all()
        val byId = targets.associateBy { it.id }
        val periods = container.db.targets().allPeriods().groupBy { it.targetId }
        val reaches = container.db.reaches().all().map { r ->
            val t = r.targetId?.let(byId::get)
            ReflectionsExport.Source(
                id = r.uuid,
                at = Instant.ofEpochMilli(r.atMillis),
                app = t?.displayName ?: "—",
                appKey = t?.let { it.site ?: it.packageName },
                surface = r.surface,
                intercepted = r.intercepted,
                reflection = r.reflection,
                inputMethod = r.inputMethod
            )
        }
        val apps = targets.map { t ->
            ReflectionsExport.SourceApp(
                t.displayName,
                t.site ?: t.packageName,
                periods[t.id].orEmpty().map { Instant.ofEpochMilli(it.startMillis) to it.endMillis?.let(Instant::ofEpochMilli) }
            )
        }
        val payload = ReflectionsExport.build(reaches, apps, zone, now)
        val dir = File(context.cacheDir, "exports").apply { mkdirs() }
        val file = File(dir, FILE_NAME)
        file.writeText(ReflectionsExport.encode(payload))
        val uri = FileProvider.getUriForFile(context, "${context.packageName}.exports", file)
        val send = Intent(Intent.ACTION_SEND)
            .setType("application/json")
            .putExtra(Intent.EXTRA_STREAM, uri)
            .putExtra(Intent.EXTRA_SUBJECT, "Impulse Mirror reflections")
            .addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        Written(
            reaches = payload.reaches.count { it.counted },
            withWords = payload.reaches.count { it.text != null },
            share = Intent.createChooser(send, "Export reflections")
        )
    }

    companion object {
        const val FILE_NAME = "impulse-mirror-export.json"
    }
}
