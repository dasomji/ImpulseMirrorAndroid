package io.github.dasomji.impulsemirror.data

import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.drawable.Drawable
import android.net.Uri
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/** A launchable app on this device. */
data class InstalledApp(val packageName: String, val label: String)

/**
 * Reads launchable apps through the launcher intent (declared in the manifest's `<queries>`, so no
 * QUERY_ALL_PACKAGES permission is needed). Icons are loaded lazily and cached.
 */
class InstalledApps(private val context: Context) {
    private val pm: PackageManager = context.packageManager
    private val iconCache = HashMap<String, Drawable?>()
    private val labelCache = HashMap<String, String>()

    suspend fun launchable(): List<InstalledApp> = withContext(Dispatchers.IO) {
        val intent = Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER)
        pm.queryIntentActivities(intent, 0)
            .asSequence()
            .map { it.activityInfo.packageName to it.loadLabel(pm).toString() }
            .filter { (pkg, _) -> pkg != context.packageName }
            .distinctBy { it.first }
            .map { (pkg, label) -> InstalledApp(pkg, label).also { labelCache[pkg] = label } }
            .sortedBy { it.label.lowercase() }
            .toList()
    }

    fun icon(packageName: String): Drawable? = synchronized(iconCache) {
        iconCache.getOrPut(packageName) { runCatching { pm.getApplicationIcon(packageName) }.getOrNull() }
    }

    fun label(packageName: String): String? = labelCache[packageName]
        ?: runCatching { pm.getApplicationLabel(pm.getApplicationInfo(packageName, 0)).toString() }.getOrNull()

    fun isInstalled(packageName: String): Boolean = runCatching { pm.getApplicationInfo(packageName, 0) }.isSuccess

    fun launchIntent(packageName: String): Intent? = pm.getLaunchIntentForPackage(packageName)

    /** The web browsers on this device: apps that open any web link. */
    fun browserPackages(): Set<String> {
        val intent = Intent(Intent.ACTION_VIEW, Uri.parse("https://")).addCategory(Intent.CATEGORY_BROWSABLE)
        return pm.queryIntentActivities(intent, PackageManager.MATCH_ALL).map { it.activityInfo.packageName }.toSet()
    }

    /** The packages of the device's home screens, which are never intercepted. */
    fun homePackages(): Set<String> {
        val intent = Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_HOME)
        return pm.queryIntentActivities(intent, PackageManager.MATCH_DEFAULT_ONLY).map { it.activityInfo.packageName }.toSet()
    }
}
