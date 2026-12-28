package com.marodriguezd.evertranslator.utils

import android.graphics.Bitmap
import android.graphics.Bitmap.Config
import java.lang.ref.SoftReference
import java.util.Collections

fun Bitmap.setReusable() = BitmapCache.addToReusableSet(this)

object BitmapCache {
    private val reusableBitmaps: MutableSet<SoftReference<Bitmap>> =
        Collections.synchronizedSet(HashSet<SoftReference<Bitmap>>())

    fun addToReusableSet(bitmap: Bitmap) {
        reusableBitmaps.add(SoftReference(bitmap))
    }

    fun getReusableBitmapOrCreate(
        width: Int, height: Int, config: Config, fixedSize: Boolean,
    ): Bitmap = getBitmapFromReusableSet(
        width = width,
        height = height,
        config = config,
        fixedSize = fixedSize,
    ) ?: Bitmap.createBitmap(width, height, config)

    fun getBitmapFromReusableSet(
        width: Int, height: Int, config: Config?, fixedSize: Boolean,
    ): Bitmap? {
        synchronized(reusableBitmaps) {
            val iterator = reusableBitmaps.iterator()
            while (iterator.hasNext()) {
                val softRef = iterator.next()
                val item = softRef.get()
                if (item == null || item.isRecycled) {
                    iterator.remove()
                    continue
                }
                if (item.isMutable && item.canUseForInBitmap(
                        width = width,
                        height = height,
                        config = config,
                        fixedSize = fixedSize,
                    )
                ) {
                    iterator.remove()
                    return item
                }
            }
        }

        return null
    }

    private fun Bitmap.canUseForInBitmap(
        width: Int, height: Int, config: Config?, fixedSize: Boolean,
    ): Boolean {
        if (fixedSize && (this.width != width || this.height != height)) {
            return false
        }

        // Bitmap.getConfig() is @Nullable in the SDK 37 stubs: with no
        // requested config and no config of its own, the bitmap's byte
        // size cannot be computed, so it cannot serve as the reuse target.
        val targetConfig = config ?: this.config ?: return false
        val byteCount = width * height * targetConfig.getBytesPerPixel()
        return byteCount <= this.allocationByteCount
    }

    private fun Config.getBytesPerPixel(): Int =
        when (this) {
            Config.ARGB_8888 -> 4
            Config.RGB_565, Config.ARGB_4444 -> 2
            Config.ALPHA_8 -> 1
            else -> 1
        }
}
