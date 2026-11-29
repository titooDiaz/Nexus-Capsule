package com.titoodev.nexuscapsule.data.media

import android.graphics.Bitmap
import android.util.LruCache
import androidx.core.graphics.scale

/**
 * Bounded in-memory cache for scaled album art bitmaps so [CapsuleActivity.MediaActivity]
 * stays lightweight and equals/hashCode friendly.
 */
object MediaArtworkStore {
    private const val MAX_ENTRY_COUNT = 16
    private const val MAX_ARTWORK_DIM_PX = 160

    private val cache = object : LruCache<String, Bitmap>(MAX_ENTRY_COUNT) {}

    fun put(key: String, source: Bitmap): String {
        val scaled = scaleDownIfNeeded(source)
        cache.put(key, scaled)
        return key
    }

    fun get(key: String?): Bitmap? {
        if (key.isNullOrBlank()) return null
        return cache.get(key)
    }

    fun clear() {
        cache.evictAll()
    }

    private fun scaleDownIfNeeded(bitmap: Bitmap): Bitmap {
        val maxSide = maxOf(bitmap.width, bitmap.height)
        if (maxSide <= MAX_ARTWORK_DIM_PX) return bitmap
        val ratio = MAX_ARTWORK_DIM_PX.toFloat() / maxSide.toFloat()
        val targetW = (bitmap.width * ratio).toInt().coerceAtLeast(1)
        val targetH = (bitmap.height * ratio).toInt().coerceAtLeast(1)
        return bitmap.scale(targetW, targetH, filter = true)
    }
}
