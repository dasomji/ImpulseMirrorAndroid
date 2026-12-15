package io.github.dasomji.impulsemirror.data

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Rect
import android.graphics.drawable.BitmapDrawable
import android.graphics.drawable.Drawable
import androidx.compose.runtime.mutableStateMapOf
import androidx.core.graphics.alpha
import androidx.core.graphics.createBitmap
import androidx.core.graphics.get
import androidx.core.graphics.scale
import io.github.dasomji.impulsemirror.domain.SiteIconLinks
import java.io.File
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/** The icons of mirrored websites: one small PNG per domain in the app's private files. */
class SiteIcons(private val context: Context) {
    private val dir = File(context.filesDir, "site-icons")

    /** Icons saved since the app started. Snapshot state, so a row on screen picks up its new icon. */
    private val fresh = mutableStateMapOf<String, Drawable>()
    private val cache = HashMap<String, Drawable?>()

    fun icon(domain: String): Drawable? = fresh[domain] ?: synchronized(cache) {
        cache.getOrPut(domain) {
            BitmapFactory.decodeFile(file(domain).path)?.let { BitmapDrawable(context.resources, it) }
        }
    }

    suspend fun save(domain: String, icon: Bitmap) {
        withContext(Dispatchers.IO) {
            runCatching {
                dir.mkdirs()
                file(domain).outputStream().use { icon.compress(Bitmap.CompressFormat.PNG, 100, it) }
            }
        }
        fresh[domain] = BitmapDrawable(context.resources, icon)
    }

    private fun file(domain: String) = File(dir, "$domain.png")

    companion object {
        private const val SIZE = SiteIconLinks.TARGET_PX
        private const val MIN_PX = 16
        private const val PROBE = 16

        /** Reads a downloaded icon and draws it on a white tile, as dark logos vanish on the dark theme. */
        fun decode(bytes: ByteArray): Bitmap? {
            val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
            BitmapFactory.decodeByteArray(bytes, 0, bytes.size, bounds)
            val px = minOf(bounds.outWidth, bounds.outHeight)
            if (px < MIN_PX) return null
            val options = BitmapFactory.Options().apply { inSampleSize = (px / SIZE).coerceAtLeast(1) }
            val source = BitmapFactory.decodeByteArray(bytes, 0, bytes.size, options) ?: return null
            // A full square fills the tile; a logo with see-through edges gets some air around it.
            val side = if (isSolid(source)) SIZE else SIZE * 2 / 3
            val scale = side.toFloat() / maxOf(source.width, source.height)
            val w = (source.width * scale).toInt()
            val h = (source.height * scale).toInt()
            val left = (SIZE - w) / 2
            val top = (SIZE - h) / 2
            return createBitmap(SIZE, SIZE).also {
                Canvas(it).apply {
                    drawColor(Color.WHITE)
                    drawBitmap(source, null, Rect(left, top, left + w, top + h), Paint(Paint.FILTER_BITMAP_FLAG))
                }
            }
        }

        private fun isSolid(icon: Bitmap): Boolean {
            val probe = icon.scale(PROBE, PROBE)
            val opaque = (0 until PROBE * PROBE).count { probe[it % PROBE, it / PROBE].alpha > 200 }
            return opaque >= PROBE * PROBE * 9 / 10
        }
    }
}
