package com.marodriguezd.evertranslator.screenshot

import android.annotation.SuppressLint
import android.app.Activity
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.Point
import android.graphics.Rect
import android.hardware.display.DisplayManager
import android.hardware.display.VirtualDisplay
import android.media.Image
import android.media.ImageReader
import android.media.projection.MediaProjection
import android.media.projection.MediaProjectionManager
import android.os.Handler
import android.os.HandlerThread
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.launch
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeout
import com.marodriguezd.evertranslator.R
import com.marodriguezd.evertranslator.log.EventLog
import com.marodriguezd.evertranslator.pages.setting.SettingManager
import com.marodriguezd.evertranslator.pref.AppPref
import com.marodriguezd.evertranslator.utils.BitmapCache
import com.marodriguezd.evertranslator.utils.Constants
import com.marodriguezd.evertranslator.utils.Logger
import com.marodriguezd.evertranslator.utils.UIUtils
import com.marodriguezd.evertranslator.utils.Utils
import com.marodriguezd.evertranslator.utils.setReusable
import java.util.concurrent.atomic.AtomicBoolean
import kotlin.coroutines.resume
import kotlin.coroutines.resumeWithException

object ScreenExtractor {
    private val context: Context by lazy { Utils.context }
    private val logger: Logger by lazy { Logger(ScreenExtractor::class) }

    // Serializes every use of the projection/reader/display below: a
    // capture and a release must never interleave on the shared resources.
    private val resourceMutex = Mutex()

    private val extractorScope = CoroutineScope(SupervisorJob() + Dispatchers.Default)

    // If the system stops the projection (e.g. from its notification), the
    // cached grant is worthless: drop it so the app asks for the permission
    // again instead of failing every capture with a generic error.
    private val projectionCallback = object : MediaProjection.Callback() {
        override fun onStop() {
            val stopped = projection
            extractorScope.launch {
                resourceMutex.withLock {
                    if (projection === stopped) {
                        releaseAllResources()
                        mediaProjectionIntent = null
                    }
                }
            }
        }
    }

    @Volatile
    private var keepMediaProjection: Boolean = true

    @Volatile
    private var mediaProjectionIntent: Intent? = null

    val isGranted: Boolean
        get() = mediaProjectionIntent != null

    private val handler: Handler by lazy {
        val thread = HandlerThread("Thread-${ScreenExtractor::class.simpleName}")
        thread.start()
        Handler(thread.looper)
    }

    private var projection: MediaProjection? = null
    private var imageReader: ImageReader? = null
    private var virtualDisplay: VirtualDisplay? = null
    private var lastScreenSize: Point = Point()

    private val screenDensityDpi: Int
        get() = UIUtils.displayMetrics.densityDpi

    suspend fun onMediaProjectionGranted(intent: Intent, keepMediaProjection: Boolean) {
        resourceMutex.withLock {
            releaseAllResources()
            mediaProjectionIntent = intent.clone() as Intent
            this.keepMediaProjection = keepMediaProjection
        }
    }

    suspend fun release() {
        resourceMutex.withLock {
            releaseAllResources()
            virtualDisplay?.release()
            mediaProjectionIntent = null
        }
    }

    @Throws(
        IllegalStateException::class,
        IllegalArgumentException::class,
        TimeoutCancellationException::class
    )
    suspend fun extractBitmapFromScreen(parentRect: Rect, cropRect: Rect): Bitmap {
        logger.debug("extractBitmapFromScreen(), parentRect: $parentRect, cropRect: $cropRect")

        val fullBitmap = resourceMutex.withLock { doCaptureScreen() }

        val cropped = try {
            cropBitmap(fullBitmap, parentRect, cropRect)
        } catch (e: Throwable) {
            fullBitmap.setReusable()
            throw e
        }
        // A full-frame crop returns the source bitmap itself: recycling it
        // here would hand a bitmap that may still be on screen back to the
        // reuse pool. Only a distinct crop leaves the source free to reuse.
        if (cropped !== fullBitmap) {
            fullBitmap.setReusable()
        }
        return cropped
    }

    @SuppressLint("WrongConstant")
    @Throws(
        IllegalStateException::class,
        IllegalArgumentException::class,
        TimeoutCancellationException::class,
    )
    private suspend fun doCaptureScreen(): Bitmap {
        var bitmap: Bitmap
        withContext(Dispatchers.Default) {
            if (!keepMediaProjection) {
                releaseAllResources()
            }

            val mpIntent = mediaProjectionIntent
            if (mpIntent == null) {
                logger.warn("The mediaProjectionIntent is null")
                throw IllegalStateException("The media projection intent is not initialized")
            }

            val mpManager =
                context.getSystemService(Context.MEDIA_PROJECTION_SERVICE) as MediaProjectionManager

            try {
                if (projection == null) {
                    logger.debug("Create MediaProjection")
                    projection =
                        mpManager.getMediaProjection(Activity.RESULT_OK, mpIntent.clone() as Intent)
                    projection?.registerCallback(projectionCallback, handler)
                }

                val projection = projection
                if (projection == null) {
                    logger.warn("Retrieve projection failed, projection is null")
                    throw IllegalStateException("Retrieving media projection failed")
                }

                val screenSize = UIUtils.realSize
                val screenConfigurationChanged = lastScreenSize != screenSize
                lastScreenSize = screenSize
                val width = screenSize.x
                val height = screenSize.y

                var imageReader: ImageReader? = this@ScreenExtractor.imageReader
                if (imageReader == null || screenConfigurationChanged) {
                    logger.debug("Create ImageReader")
                    imageReader =
                        ImageReader.newInstance(width, height, AppPref.imageReaderFormat, 2)
                    imageReaderReady = false
                    this@ScreenExtractor.imageReader = imageReader
                }

                var virtualDisplay: VirtualDisplay? = virtualDisplay
                if (virtualDisplay == null) {
                    logger.debug("Create VirtualDisplay")
                    virtualDisplay = projection.createVirtualDisplay(
                        "screen-mirror",
                        width, height, screenDensityDpi,
                        DisplayManager.VIRTUAL_DISPLAY_FLAG_OWN_CONTENT_ONLY or DisplayManager.VIRTUAL_DISPLAY_FLAG_PUBLIC,
                        imageReader.surface, null, null
                    )
                    this@ScreenExtractor.virtualDisplay = virtualDisplay
                } else if (screenConfigurationChanged) {
                    logger.debug("screenConfigurationChanged: $lastScreenSize")
                    virtualDisplay.resize(width, height, screenDensityDpi)
                    virtualDisplay.surface = imageReader.surface
                }
                val captured = withTimeout(SettingManager.timeoutForCapturingScreen) {
                    logger.debug("awaitForBitmap")
                    imageReader.awaitForBitmap(screenSize)
                }

                if (captured == null) {
                    logger.warn("The captured image is null")
                    if (!keepMediaProjection) {
                        releaseAllResources()
                    }
                    throw IllegalStateException("No image data found")
                }
                bitmap = captured

                logger.debug("Bitmap size: ${bitmap.width}x${bitmap.height}, screen size: ${width}x$height")
            } catch (e: CancellationException) {
                throw e
            } catch (e: Throwable) {
                logger.warn(t = e)

                val message = e.message ?: e.localizedMessage
                if (message != null) {
                    val match = Constants.regexForImageReaderFormatError.find(message)
                    val formatValue = match?.groupValues?.get(1)?.toIntOrNull()
                    if (formatValue != null) {
                        val msg =
                            "Format not matched error found, change the image reader format from ${AppPref.imageReaderFormat} to $formatValue"
                        logger.warn(msg)
                        AppPref.imageReaderFormat = formatValue
                        EventLog.logException(Exception(msg, e))

                        throw Exception(context.getString(R.string.msg_image_reader_format_unmatched))
                    }
                }

                throw e
            } finally {
                if (!keepMediaProjection) {
                    releaseAllResources()
                }
            }
        }

        return bitmap
    }

    // Callers must hold resourceMutex.
    private fun releaseAllResources() {
        logger.debug("releaseAllResources()")
        try {
            imageReader?.setOnImageAvailableListener(null, null)
        } catch (e: Exception) {
        }
        try {
            imageReader?.close()
        } catch (e: Exception) {
        }
        imageReader = null
        try {
            virtualDisplay?.release()
        } catch (e: Exception) {
        }
        virtualDisplay = null
        try {
            projection?.unregisterCallback(projectionCallback)
        } catch (e: Exception) {
        }
        try {
            projection?.stop()
        } catch (e: Exception) {
        }
        projection = null
    }

    @Throws(IllegalArgumentException::class)
    private fun cropBitmap(bitmap: Bitmap, parentRect: Rect, cropRect: Rect): Bitmap {
        logger.debug(
            "cropBitmap(), " +
                    "bitmap: ${bitmap.width}x${bitmap.height}, " +
                    "parentRect: $parentRect, cropRect: $cropRect"
        )

        val top = parentRect.top + cropRect.top
        val bottom = parentRect.top + cropRect.bottom

        val left = parentRect.left + cropRect.left
        val right = parentRect.left + cropRect.right

        val rect = Rect(left, top, right, bottom)

        val width = rect.width().coerceAtMost(bitmap.width - rect.left)
        val height = rect.height().coerceAtMost(bitmap.height - rect.top)

        @Suppress("ComplexCondition")
        if (width <= 0 || height <= 0 || rect.left < 0 || rect.top < 0) {
            val msg = "Crop attributes are illegal, " +
                    "bitmap size: ${bitmap.width}x${bitmap.height}, " +
                    "parentRect: $parentRect, cropRect: $cropRect, rect: $rect, " +
                    "width: $width, height: $height"
            logger.warn(msg)
            EventLog.logException(IllegalStateException(msg))
            throw IllegalArgumentException(msg)
        }

        val cropped = Bitmap.createBitmap(bitmap, rect.left, rect.top, width, height)
        logger.debug("cropped bitmap: ${cropped.width}x${cropped.height}")

        return cropped
    }

    private var imageReaderReady = false
    private suspend fun ImageReader.awaitForBitmap(screenSize: Point): Bitmap? =
        suspendCancellableCoroutine {
            if (imageReaderReady) {
                logger.debug("reader is ready, acquireLatestImage directly")
                val image = try {
                    acquireLatestImage()
                } catch (e: Exception) {
                    logger.warn("acquireLatestImage failed", t = e)
                    null
                }
                if (image != null) {
                    try {
                        val bitmap = image.decodeBitmap(screenSize)
                        if (!bitmap.isWholeBlack()) {
                            logger.debug("Latest bitmap: $bitmap")
                            it.resume(bitmap)
                            return@suspendCancellableCoroutine
                        }
                        bitmap.setReusable()
                    } catch (e: Exception) {
                        logger.warn("Error decoding bitmap from acquired image", t = e)
                    } finally {
                        try {
                            image.close()
                        } catch (e: Exception) {
                            logger.warn("Error closing image", t = e)
                        }
                    }
                }
                logger.debug("acquireLatestImage returned null or wholeBlack, fallback to setOnImageAvailableListener")
            }

            logger.debug("suspendCancellableCoroutine: Started")
            var counter = 0
            val resumed = AtomicBoolean(false)
            val processing = AtomicBoolean(false)
            setOnImageAvailableListener({ reader ->
                logger.info("onImageAvailable()")
                if (resumed.get()) {
                    reader.setOnImageAvailableListener(null, null)
                    return@setOnImageAvailableListener
                }
                // Decoding and the black-frame scan are comparatively slow:
                // they run on a background dispatcher, never on this reader
                // thread, and frames arriving meanwhile are skipped (the
                // next callback picks up the latest one).
                if (!processing.compareAndSet(false, true)) {
                    return@setOnImageAvailableListener
                }
                val image = try {
                    reader.acquireLatestImage()
                } catch (@Suppress("TooGenericExceptionCaught") e: Throwable) {
                    logger.warn("Error when acquire image", t = e)
                    reader.setOnImageAvailableListener(null, null)
                    processing.set(false)
                    if (resumed.getAndSet(true))
                        return@setOnImageAvailableListener
                    it.resumeWithException(e)
                    return@setOnImageAvailableListener
                }
                if (image == null) {
                    processing.set(false)
                    return@setOnImageAvailableListener
                }
                extractorScope.launch {
                    try {
                        val bitmap = image.decodeBitmap(screenSize)
                        if (!bitmap.isWholeBlack()) {
                            reader.setOnImageAvailableListener(null, null)
                            if (resumed.getAndSet(true)) {
                                bitmap.setReusable()
                                return@launch
                            }
                            if (keepMediaProjection) {
                                imageReaderReady = true
                            }
                            it.resume(bitmap)
                        } else {
                            logger.info("Image is whole black, increase counter: $counter")
                            bitmap.setReusable()
                            if (counter >= Constants.EXTRACT_SCREEN_MAX_RETRY) {
                                reader.setOnImageAvailableListener(null, null)
                                if (resumed.getAndSet(true))
                                    return@launch
                                it.resume(null)
                            } else {
                                counter++
                            }
                        }
                    } catch (@Suppress("TooGenericExceptionCaught") e: Throwable) {
                        logger.warn("Error when acquire image", t = e)
                        reader.setOnImageAvailableListener(null, null)
                        if (resumed.getAndSet(true))
                            return@launch
                        it.resumeWithException(e)
                    } finally {
                        try {
                            image.close()
                        } catch (@Suppress("TooGenericExceptionCaught") e: Throwable) {
                            logger.warn("Error while closing image", e)
                            EventLog.logException(e)
                        }
                        processing.set(false)
                    }
                }
            }, handler)
            it.invokeOnCancellation {
                logger.warn("awaitForBitmap cancelled")
                resumed.set(true)
                setOnImageAvailableListener(null, null)
            }
        }

    @Throws(IllegalArgumentException::class)
    private fun Image.decodeBitmap(screenSize: Point): Bitmap =
        with(planes[0]) {
            val screenWidth = screenSize.x
            val screenHeight = screenSize.y
            val bufferedBitmap = BitmapCache.getReusableBitmapOrCreate(
                width = rowStride / pixelStride,
                height = screenHeight,
                config = Bitmap.Config.ARGB_8888,
                fixedSize = true,
            ).apply {
                // rewind() before using the buffer to fix:
                // RuntimeException: Buffer not large enough for pixels
                buffer.rewind()
                copyPixelsFromBuffer(buffer)
            }

            if (bufferedBitmap.width > screenWidth) {
                Bitmap.createBitmap(bufferedBitmap, 0, 0, screenWidth, screenHeight).also {
                    bufferedBitmap.setReusable()
                }
            } else {
                if (bufferedBitmap.width < screenWidth) {
                    val msg =
                        "BufferedBitmap is less than screenWidth, " +
                                "buffer size: ${bufferedBitmap.width}x${bufferedBitmap.height}, " +
                                "screenSize: ${screenWidth}x$screenHeight "
                    logger.warn(msg)
                    EventLog.logException(IllegalStateException(msg))
                }
                bufferedBitmap
            }
        }

    private fun Bitmap.isWholeBlack(): Boolean {
        if (isRecycled) return false
        val w = width
        val h = height
        if (w <= 0 || h <= 0) return true

        // Fast grid sampling: non-black screens return false within first few samples
        val stepX = (w / 32).coerceAtLeast(1)
        val stepY = (h / 32).coerceAtLeast(1)
        for (x in 0 until w step stepX) {
            for (y in 0 until h step stepY) {
                if (getPixel(x, y) != 0) return false
            }
        }

        // Full scan fallback using row array buffers to eliminate JNI getPixel overhead
        val pixels = IntArray(w)
        for (y in 0 until h) {
            getPixels(pixels, 0, w, 0, y, w, 1)
            for (i in 0 until w) {
                if (pixels[i] != 0) return false
            }
        }

        return true
    }
}
