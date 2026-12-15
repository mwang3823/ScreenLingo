package com.wang.screenlingo.capture

import android.annotation.SuppressLint
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.PixelFormat
import android.hardware.display.DisplayManager
import android.hardware.display.VirtualDisplay
import android.media.ImageReader
import android.media.projection.MediaProjection
import android.media.projection.MediaProjectionManager
import android.os.Handler
import android.os.Looper
import android.util.DisplayMetrics
import android.util.Log
import android.view.WindowManager

class ScreenCaptureManager(
    private val context: Context,
    private val onProjectionStopped: () -> Unit,
    private val onCaptureSizeChanged: () -> Unit = {},
    private val onCaptureFailure: (Exception) -> Unit = {}
) {
    private val projectionManager =
        context.getSystemService(Context.MEDIA_PROJECTION_SERVICE) as MediaProjectionManager
    private val windowManager =
        context.getSystemService(Context.WINDOW_SERVICE) as WindowManager

    private var mediaProjection: MediaProjection? = null
    private var virtualDisplay: VirtualDisplay? = null
    private var imageReader: ImageReader? = null

    var screenWidth: Int = 1080
        private set
    var screenHeight: Int = 1920
        private set
    private var densityDpi: Int = DisplayMetrics.DENSITY_DEFAULT
    var displayWidthPx: Int = 1080
        private set
    var displayHeightPx: Int = 1920
        private set
    private var displayDensityDpi: Int = DisplayMetrics.DENSITY_DEFAULT
    private var hasCapturedContentSize = false

    @get:Synchronized
    val isActive: Boolean
        get() = mediaProjection != null && virtualDisplay != null

    private val projectionCallback = object : MediaProjection.Callback() {
        override fun onStop() {
            release(stopProjection = false)
            onProjectionStopped()
        }

        override fun onCapturedContentResize(width: Int, height: Int) {
            if (width <= 0 || height <= 0) return
            hasCapturedContentSize = true
            try {
                resizeCapture(width, height, densityDpi)
            } catch (exception: Exception) {
                Log.e(TAG, "Unable to resize capture to the selected app's dimensions", exception)
                onCaptureFailure(exception)
            }
        }
    }

    @Synchronized
    fun start(resultCode: Int, data: Intent) {
        release()
        updateDisplayMetrics()
        hasCapturedContentSize = false
        mediaProjection = requireNotNull(projectionManager.getMediaProjection(resultCode, data)) {
            "MediaProjection could not be created from the user's consent result"
        }.apply {
            registerCallback(projectionCallback, Handler(Looper.getMainLooper()))
        }
        resizeCapture(displayWidthPx, displayHeightPx, displayDensityDpi)
    }

    @Synchronized
    fun onConfigurationChanged() {
        if (mediaProjection == null) return
        updateDisplayMetrics()
        if (!hasCapturedContentSize) {
            resizeCapture(displayWidthPx, displayHeightPx, displayDensityDpi)
        }
    }

    @SuppressLint("WrongConstant")
    @Synchronized
    private fun resizeCapture(width: Int, height: Int, density: Int) {
        if (width <= 0 || height <= 0) return
        if (
            virtualDisplay != null &&
            width == screenWidth &&
            height == screenHeight &&
            density == densityDpi
        ) return

        val newReader = ImageReader.newInstance(width, height, PixelFormat.RGBA_8888, 2)
        val projection = mediaProjection
        if (projection == null) {
            newReader.close()
            return
        }

        val existingDisplay = virtualDisplay
        try {
            if (existingDisplay == null) {
                val newDisplay = projection.createVirtualDisplay(
                    "ScreenLingoDisplay",
                    width,
                    height,
                    density,
                    DisplayManager.VIRTUAL_DISPLAY_FLAG_AUTO_MIRROR,
                    newReader.surface,
                    null,
                    null
                )
                if (newDisplay == null) {
                    throw IllegalStateException("MediaProjection did not create a virtual display")
                }
                virtualDisplay = newDisplay
            } else {
                existingDisplay.resize(width, height, density)
                existingDisplay.setSurface(newReader.surface)
            }
        } catch (exception: Exception) {
            newReader.close()
            throw exception
        }

        val oldReader = imageReader
        imageReader = newReader
        screenWidth = width
        screenHeight = height
        densityDpi = density
        oldReader?.close()
        onCaptureSizeChanged()
    }

    @Synchronized
    fun captureLatestBitmap(): Bitmap? {
        val reader = imageReader ?: return null
        val image = try {
            reader.acquireLatestImage()
        } catch (exception: IllegalStateException) {
            Log.w(TAG, "Capture reader is no longer available", exception)
            return null
        } ?: return null
        var fullBitmap: Bitmap? = null
        return try {
            val plane = image.planes[0]
            val buffer = plane.buffer
            val pixelStride = plane.pixelStride
            val rowStride = plane.rowStride
            if (pixelStride <= 0 || rowStride < pixelStride * screenWidth) {
                throw IllegalStateException("Invalid ImageReader plane stride")
            }
            val rowPadding = rowStride - pixelStride * screenWidth

            val bitmap = Bitmap.createBitmap(
                screenWidth + rowPadding / pixelStride,
                screenHeight,
                Bitmap.Config.ARGB_8888
            )
            fullBitmap = bitmap
            bitmap.copyPixelsFromBuffer(buffer)
            if (rowPadding == 0) {
                fullBitmap = null
                bitmap
            } else {
                val cropped = Bitmap.createBitmap(bitmap, 0, 0, screenWidth, screenHeight)
                bitmap.recycle()
                fullBitmap = null
                cropped
            }
        } catch (exception: Exception) {
            Log.e(TAG, "Unable to convert captured screen image to bitmap", exception)
            null
        } finally {
            image.close()
            fullBitmap?.let { bitmap ->
                if (!bitmap.isRecycled) bitmap.recycle()
            }
        }
    }

    private fun updateDisplayMetrics() {
        val metrics = DisplayMetrics()
        @Suppress("DEPRECATION")
        windowManager.defaultDisplay.getRealMetrics(metrics)
        displayWidthPx = metrics.widthPixels.coerceAtLeast(1)
        displayHeightPx = metrics.heightPixels.coerceAtLeast(1)
        displayDensityDpi = metrics.densityDpi
    }

    @Synchronized
    fun release() {
        release(stopProjection = true)
    }

    private fun release(stopProjection: Boolean) {
        virtualDisplay?.release()
        virtualDisplay = null
        imageReader?.close()
        imageReader = null
        mediaProjection?.let { projection ->
            projection.unregisterCallback(projectionCallback)
            if (stopProjection) projection.stop()
        }
        mediaProjection = null
        hasCapturedContentSize = false
    }

    private companion object {
        const val TAG = "ScreenCaptureManager"
    }
}
