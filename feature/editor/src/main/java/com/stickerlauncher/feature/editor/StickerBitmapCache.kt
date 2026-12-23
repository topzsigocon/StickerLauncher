package com.stickerlauncher.feature.editor

import android.graphics.Bitmap
import android.util.LruCache

/** Small process-local bitmap cache. The database remains the source of truth. */
class StickerBitmapCache(maxMemoryKb: Int = (Runtime.getRuntime().maxMemory() / 1024L / 8L).toInt()) {
    private val cache = object : LruCache<String, Bitmap>(maxMemoryKb.coerceAtLeast(1024)) {
        override fun sizeOf(key: String, value: Bitmap): Int =
            (value.allocationByteCount / 1024).coerceAtLeast(1)

        override fun entryRemoved(evicted: Boolean, key: String, oldValue: Bitmap, newValue: Bitmap?) {
            if (evicted && oldValue !== newValue && !oldValue.isRecycled) oldValue.recycle()
        }
    }

    operator fun get(assetId: String): Bitmap? = cache.get(assetId)
    fun put(assetId: String, bitmap: Bitmap) { cache.put(assetId, bitmap) }
    fun clear() = cache.evictAll()
}
