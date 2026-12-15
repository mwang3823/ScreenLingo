package com.wang.screenlingo.service

import android.app.Activity
import android.app.Notification
import android.app.PendingIntent
import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.content.pm.ServiceInfo
import android.content.res.Configuration
import android.graphics.Bitmap
import android.graphics.PixelFormat
import android.os.Build
import android.os.IBinder
import android.util.Log
import android.view.Gravity
import android.view.WindowManager
import android.widget.Toast
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.ComposeView
import androidx.compose.ui.unit.dp
import androidx.core.app.NotificationCompat
import androidx.lifecycle.LifecycleService
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.setViewTreeLifecycleOwner
import androidx.savedstate.setViewTreeSavedStateRegistryOwner
import com.wang.screenlingo.MainActivity
import com.wang.screenlingo.ScreenLingoApp
import com.wang.screenlingo.capture.ColorSampler
import com.wang.screenlingo.capture.FrameDiffDetector
import com.wang.screenlingo.capture.ScreenCaptureManager
import com.wang.screenlingo.data.model.DisplayMode
import com.wang.screenlingo.data.model.TranslatedBlock
import com.wang.screenlingo.data.model.TranslationPreset
import com.wang.screenlingo.data.model.TranslationSettings
import com.wang.screenlingo.ocr.OcrEngine
import com.wang.screenlingo.ocr.SubtitleLineMerger
import com.wang.screenlingo.overlay.CopyToastPill
import com.wang.screenlingo.overlay.FloatingControlPill
import com.wang.screenlingo.overlay.MovieSubtitleOverlay
import com.wang.screenlingo.overlay.OverlayLifecycleOwner
import com.wang.screenlingo.overlay.RegionSelectorOverlay
import com.wang.screenlingo.overlay.OverlayCoordinateMapper
import com.wang.screenlingo.overlay.OverlayRect
import com.wang.screenlingo.overlay.TranslationCopyTouchTarget
import com.wang.screenlingo.overlay.TranslationReplacementPatch
import com.wang.screenlingo.overlay.TranslationOverlayLayer
import com.wang.screenlingo.translation.LanguageDetector
import com.wang.screenlingo.translation.MlKitTranslationEngine
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch

class ScreenTranslationService : LifecycleService() {

    private lateinit var windowManager: WindowManager
    private lateinit var captureManager: ScreenCaptureManager
    private val frameDiffDetector = FrameDiffDetector()
    private val ocrEngine = OcrEngine()
    private val languageDetector = LanguageDetector()
    private val translationEngine = MlKitTranslationEngine()

    private val settingsRepo by lazy { (application as ScreenLingoApp).settingsRepository }

    private var overlayLifecycleOwner: OverlayLifecycleOwner? = null
    private var resultsView: ComposeView? = null
    private var pillView: ComposeView? = null
    private var pillParams: WindowManager.LayoutParams? = null
    private var resultsParams: WindowManager.LayoutParams? = null
    private val replacementViews = mutableMapOf<String, ComposeView>()

    private var pipelineJob: Job? = null
    @Volatile
    private var currentSettings = TranslationSettings()

    private val _translatedBlocks = MutableStateFlow<List<TranslatedBlock>>(emptyList())
    private val _captureSizePx = MutableStateFlow(1080 to 1920)
    private val _displaySizePx = MutableStateFlow(1080 to 1920)
    private val _isPaused = MutableStateFlow(false)
    private val _isSelectingRegion = MutableStateFlow(false)
    private val _showCopyToast = MutableStateFlow(false)

    override fun onCreate() {
        super.onCreate()
        windowManager = getSystemService(Context.WINDOW_SERVICE) as WindowManager
        captureManager = ScreenCaptureManager(
            context = this,
            onProjectionStopped = { stopSelf() },
            onCaptureSizeChanged = {
                frameDiffDetector.reset()
                _translatedBlocks.value = emptyList()
                _captureSizePx.value = captureManager.screenWidth to captureManager.screenHeight
                _displaySizePx.value =
                    captureManager.displayWidthPx to captureManager.displayHeightPx
            },
            onCaptureFailure = ::handleCaptureStartFailure
        )

        lifecycleScope.launch {
            settingsRepo.settingsFlow.collect { settings ->
                currentSettings = settings
            }
        }

        lifecycleScope.launch {
            combine(
                _translatedBlocks,
                settingsRepo.settingsFlow,
                _isSelectingRegion,
                _captureSizePx,
                _displaySizePx
            ) { blocks, settings, selectingRegion, _, _ ->
                Triple(blocks, settings, selectingRegion)
            }.collect { (blocks, settings, selectingRegion) ->
                updateReplacementViews(blocks, settings, selectingRegion)
            }
        }
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        super.onStartCommand(intent, flags, startId)
        when (intent?.action) {
            ACTION_STOP -> {
                stopSelf()
                return START_NOT_STICKY
            }
            ACTION_START -> {
                if (captureManager.isActive) return START_NOT_STICKY
                try {
                    startForegroundCompat()
                    val resultCode = intent.getIntExtra(
                        EXTRA_RESULT_CODE,
                        Activity.RESULT_CANCELED
                    )
                    val data = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                        intent.getParcelableExtra(EXTRA_RESULT_DATA, Intent::class.java)
                    } else {
                        @Suppress("DEPRECATION")
                        intent.getParcelableExtra(EXTRA_RESULT_DATA)
                    }
                    if (resultCode == Activity.RESULT_OK && data != null) {
                        captureManager.start(resultCode, data)
                        setupOverlays()
                        startPipeline()
                        _isRunning.value = true
                    } else {
                        Log.e(
                            TAG,
                            "Screen capture consent data is invalid (resultCode=$resultCode, dataPresent=${data != null})"
                        )
                        Toast.makeText(
                            this,
                            "Không nhận được quyền chia sẻ màn hình. Hãy thử cấp quyền lại.",
                            Toast.LENGTH_LONG
                        ).show()
                        stopSelf()
                    }
                } catch (exception: SecurityException) {
                    handleCaptureStartFailure(exception)
                } catch (exception: IllegalStateException) {
                    handleCaptureStartFailure(exception)
                } catch (exception: IllegalArgumentException) {
                    handleCaptureStartFailure(exception)
                } catch (exception: WindowManager.BadTokenException) {
                    handleCaptureStartFailure(exception)
                }
            }
        }
        return START_NOT_STICKY
    }

    private fun startForegroundCompat() {
        val notification = buildNotification()
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            startForeground(
                NOTIFICATION_ID,
                notification,
                ServiceInfo.FOREGROUND_SERVICE_TYPE_MEDIA_PROJECTION
            )
        } else {
            startForeground(NOTIFICATION_ID, notification)
        }
    }

    private fun buildNotification(): Notification {
        val openIntent = PendingIntent.getActivity(
            this,
            0,
            Intent(this, MainActivity::class.java),
            PendingIntent.FLAG_IMMUTABLE
        )
        val stopIntent = PendingIntent.getService(
            this,
            1,
            Intent(this, ScreenTranslationService::class.java).apply { action = ACTION_STOP },
            PendingIntent.FLAG_IMMUTABLE
        )

        return NotificationCompat.Builder(this, ScreenLingoApp.CHANNEL_ID)
            .setContentTitle("ScreenLingo đang dịch màn hình")
            .setContentText("Chạm để mở cài đặt hoặc dừng")
            .setSmallIcon(android.R.drawable.ic_menu_search)
            .setContentIntent(openIntent)
            .addAction(android.R.drawable.ic_menu_close_clear_cancel, "Dừng", stopIntent)
            .setOngoing(true)
            .build()
    }

    private fun setupOverlays() {
        if (overlayLifecycleOwner != null) return
        val owner = OverlayLifecycleOwner().apply { onCreate() }
        overlayLifecycleOwner = owner

        val resultWindowParams = WindowManager.LayoutParams(
            WindowManager.LayoutParams.MATCH_PARENT,
            WindowManager.LayoutParams.MATCH_PARENT,
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O)
                WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY
            else
                @Suppress("DEPRECATION") WindowManager.LayoutParams.TYPE_PHONE,
            WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or
                WindowManager.LayoutParams.FLAG_NOT_TOUCH_MODAL or
                WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN or
                WindowManager.LayoutParams.FLAG_NOT_TOUCHABLE,
            PixelFormat.TRANSLUCENT
        ).apply {
            alpha = 0.75f
            gravity = Gravity.TOP or Gravity.START
        }
        resultsParams = resultWindowParams

        resultsView = ComposeView(this).apply {
            setViewTreeLifecycleOwner(owner)
            setViewTreeSavedStateRegistryOwner(owner)
            setContent {
                val blocks by _translatedBlocks.collectAsState()
                val settings by settingsRepo.settingsFlow.collectAsState(initial = currentSettings)
                val selectingRegion by _isSelectingRegion.collectAsState()
                val showCopyToast by _showCopyToast.collectAsState()
                val captureSize by _captureSizePx.collectAsState()
                val displaySize by _displaySizePx.collectAsState()

                Box(modifier = Modifier.fillMaxSize()) {
                    if (selectingRegion) {
                        RegionSelectorOverlay(
                            initialRect = settings.roiRect,
                            onConfirm = { newRect ->
                                lifecycleScope.launch {
                                    settingsRepo.updateRoiRect(newRect)
                                    _isSelectingRegion.value = false
                                    setResultsTouchable(false)
                                    frameDiffDetector.reset()
                                }
                            },
                            onCancel = {
                                _isSelectingRegion.value = false
                                setResultsTouchable(false)
                            }
                        )
                    } else if (!_isPaused.collectAsState().value) {
                        if (settings.displayMode == DisplayMode.SUBTITLE_BAR) {
                            MovieSubtitleOverlay(
                                blocks = blocks,
                                showBilingual = settings.showBilingual,
                                tapToCopy = settings.tapToCopy,
                                opacity = settings.subtitleOpacity,
                                fontSizeSp = settings.subtitleFontSizeSp,
                                onCopyText = ::copyToClipboard,
                                modifier = Modifier
                                    .align(Alignment.BottomCenter)
                                    .padding(bottom = 36.dp)
                            )
                        } else {
                            TranslationOverlayLayer(
                                blocks = blocks,
                                displayMode = settings.displayMode,
                                showBilingual = settings.showBilingual,
                                captureWidthPx = captureSize.first,
                                captureHeightPx = captureSize.second,
                                displayWidthPx = displaySize.first,
                                displayHeightPx = displaySize.second
                            )
                        }
                    }

                    CopyToastPill(
                        visible = showCopyToast,
                        modifier = Modifier
                            .align(Alignment.TopCenter)
                            .padding(top = 48.dp)
                    )
                }
            }
        }
        windowManager.addView(resultsView, resultWindowParams)

        val pParams = WindowManager.LayoutParams(
            WindowManager.LayoutParams.WRAP_CONTENT,
            WindowManager.LayoutParams.WRAP_CONTENT,
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O)
                WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY
            else
                @Suppress("DEPRECATION") WindowManager.LayoutParams.TYPE_PHONE,
            WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE,
            PixelFormat.TRANSLUCENT
        ).apply {
            gravity = Gravity.TOP or Gravity.START
            x = 24
            y = 280
        }
        pillParams = pParams

        pillView = ComposeView(this).apply {
            setViewTreeLifecycleOwner(owner)
            setViewTreeSavedStateRegistryOwner(owner)
            setContent {
                val paused by _isPaused.collectAsState()
                val settings by settingsRepo.settingsFlow.collectAsState(initial = currentSettings)

                FloatingControlPill(
                    isPaused = paused,
                    displayMode = settings.displayMode,
                    isMovieMode = settings.preset == TranslationPreset.MOVIE_REALTIME,
                    onTogglePause = {
                        _isPaused.value = !_isPaused.value
                        if (_isPaused.value) _translatedBlocks.value = emptyList()
                    },
                    onCycleDisplayMode = {
                        val modes = DisplayMode.entries
                        val next = modes[(modes.indexOf(settings.displayMode) + 1) % modes.size]
                        lifecycleScope.launch { settingsRepo.updateDisplayMode(next) }
                    },
                    onToggleMovieMode = {
                        val nextPreset = if (settings.preset == TranslationPreset.MOVIE_REALTIME) {
                            TranslationPreset.APP_READER
                        } else {
                            TranslationPreset.MOVIE_REALTIME
                        }
                        lifecycleScope.launch { settingsRepo.applyPreset(nextPreset) }
                    },
                    onOpenRegionSelector = {
                        setResultsTouchable(true)
                        _isSelectingRegion.value = true
                    },
                    onStopService = { stopSelf() },
                    onDrag = { dx, dy ->
                        pillParams?.let { lp ->
                            lp.x += dx.toInt()
                            lp.y += dy.toInt()
                            windowManager.updateViewLayout(pillView, lp)
                        }
                    }
                )
            }
        }
        windowManager.addView(pillView, pParams)
    }

    private fun handleCaptureStartFailure(exception: Exception) {
        Log.e(TAG, "Unable to start screen capture service", exception)
        Toast.makeText(this, "Không thể chia sẻ màn hình. Hãy cấp quyền lại và thử lần nữa.", Toast.LENGTH_LONG).show()
        pipelineJob?.cancel()
        captureManager.release()
        removeOverlays()
        _isRunning.value = false
        stopSelf()
    }

    private fun setResultsTouchable(touchable: Boolean) {
        val view = resultsView ?: return
        val params = resultsParams ?: return
        params.flags = if (touchable) {
            params.flags and WindowManager.LayoutParams.FLAG_NOT_TOUCHABLE.inv()
        } else {
            params.flags or WindowManager.LayoutParams.FLAG_NOT_TOUCHABLE
        }
        params.alpha = if (touchable) 1f else 0.75f
        windowManager.updateViewLayout(view, params)
    }

    private fun updateReplacementViews(
        blocks: List<TranslatedBlock>,
        settings: TranslationSettings,
        selectingRegion: Boolean
    ) {
        val root = resultsView ?: return
        if (!root.isAttachedToWindow) return
        if (root.width <= 0 || root.height <= 0) {
            root.post { updateReplacementViews(blocks, settings, selectingRegion) }
            return
        }
        if (selectingRegion || settings.displayMode != DisplayMode.OVERLAY_REPLACE) {
            removeReplacementViews()
            return
        }

        val location = IntArray(2)
        root.getLocationOnScreen(location)
        val captureSize = _captureSizePx.value
        val expectedIds = blocks.mapTo(mutableSetOf()) { it.id }
        (replacementViews.keys - expectedIds).forEach { id ->
            replacementViews.remove(id)?.let { view ->
                if (view.isAttachedToWindow) windowManager.removeViewImmediate(view)
            }
        }

        blocks.forEach { block ->
            val sourceBox = block.boundingBox
            val mapped = OverlayCoordinateMapper.mapToWindow(
                rect = OverlayRect(
                    sourceBox.left,
                    sourceBox.top,
                    sourceBox.right,
                    sourceBox.bottom
                ),
                captureWidth = captureSize.first,
                captureHeight = captureSize.second,
                displayWidth = _displaySizePx.value.first,
                displayHeight = _displaySizePx.value.second,
                windowScreenX = location[0],
                windowScreenY = location[1]
            )
            val inset = 2
            val left = mapped.left - inset
            val top = mapped.top - inset
            val width = (mapped.width + inset * 2).coerceAtLeast(1)
            val height = (mapped.height + inset * 2).coerceAtLeast(1)
            val flags = WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or
                WindowManager.LayoutParams.FLAG_NOT_TOUCH_MODAL or
                WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN or
                if (!settings.tapToCopy) {
                    WindowManager.LayoutParams.FLAG_NOT_TOUCHABLE
                } else {
                    0
                }
            val params = WindowManager.LayoutParams(
                width,
                height,
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                    WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY
                } else {
                    @Suppress("DEPRECATION")
                    WindowManager.LayoutParams.TYPE_PHONE
                },
                flags,
                PixelFormat.TRANSLUCENT
            ).apply {
                gravity = Gravity.TOP or Gravity.START
                x = (location[0] + left).coerceAtLeast(0)
                y = (location[1] + top).coerceAtLeast(0)
            }

            val view = replacementViews.getOrPut(block.id) {
                ComposeView(this).also { copyView ->
                    overlayLifecycleOwner?.let { owner ->
                        copyView.setViewTreeLifecycleOwner(owner)
                        copyView.setViewTreeSavedStateRegistryOwner(owner)
                    }
                }
            }
            view.setContent {
                Box(modifier = Modifier.fillMaxSize()) {
                    TranslationReplacementPatch(block)
                    if (settings.tapToCopy) {
                        TranslationCopyTouchTarget(
                            block = block,
                            onCopyText = ::copyToClipboard
                        )
                    }
                }
            }

            if (view.isAttachedToWindow) {
                windowManager.updateViewLayout(view, params)
            } else {
                windowManager.addView(view, params)
            }
        }
    }

    private fun removeReplacementViews() {
        replacementViews.values.forEach { view ->
            if (view.isAttachedToWindow) windowManager.removeViewImmediate(view)
        }
        replacementViews.clear()
    }

    private fun startPipeline() {
        pipelineJob?.cancel()
        pipelineJob = lifecycleScope.launch(Dispatchers.Default) {
            while (isActive) {
                val settings = currentSettings
                val intervalMs = if (settings.preset == TranslationPreset.MOVIE_REALTIME) 180L else 380L

                if (_isPaused.value || _isSelectingRegion.value) {
                    delay(intervalMs)
                    continue
                }

                val fullBitmap = captureManager.captureLatestBitmap()
                if (fullBitmap == null) {
                    delay(intervalMs)
                    continue
                }

                var targetBitmap: Bitmap? = null
                try {
                    val useRoi = settings.preset != TranslationPreset.APP_READER
                    val roi = settings.roiRect
                    val cropX = if (useRoi) (roi.left * fullBitmap.width).toInt().coerceIn(0, fullBitmap.width - 1) else 0
                    val cropY = if (useRoi) (roi.top * fullBitmap.height).toInt().coerceIn(0, fullBitmap.height - 1) else 0
                    val cropW = if (useRoi) ((roi.right - roi.left) * fullBitmap.width).toInt().coerceIn(1, fullBitmap.width - cropX) else fullBitmap.width
                    val cropH = if (useRoi) ((roi.bottom - roi.top) * fullBitmap.height).toInt().coerceIn(1, fullBitmap.height - cropY) else fullBitmap.height

                    targetBitmap = if (useRoi) {
                        Bitmap.createBitmap(fullBitmap, cropX, cropY, cropW, cropH)
                    } else {
                        fullBitmap
                    }

                    val bitmapForOcr = requireNotNull(targetBitmap)
                    val changed = frameDiffDetector.hasSignificantChange(bitmapForOcr)
                    if (changed) {
                        val rawBlocks = ocrEngine.recognize(
                            bitmap = bitmapForOcr,
                            sourceLang = settings.sourceLang,
                            offsetX = cropX,
                            offsetY = cropY
                        )
                        val processedBlocks = if (settings.displayMode == DisplayMode.SUBTITLE_BAR) {
                            SubtitleLineMerger.mergeForSubtitles(rawBlocks)
                        } else {
                            rawBlocks
                        }

                        val translated = processedBlocks.mapIndexedNotNull { index, block ->
                            val detectedSource = if (settings.sourceLang == "auto") {
                                languageDetector.detectLanguage(block.text) ?: "en"
                            } else {
                                settings.sourceLang
                            }
                            if (detectedSource == settings.targetLang) return@mapIndexedNotNull null

                            val outText = translationEngine.translate(
                                text = block.text,
                                sourceLang = detectedSource,
                                targetLang = settings.targetLang
                            )
                            val (bgArgb, txtArgb) = ColorSampler.sampleColorsForRect(fullBitmap, block.boundingBox)
                            TranslatedBlock(
                                id = "${index}_${block.boundingBox.top}_${block.boundingBox.left}",
                                originalText = block.text,
                                translatedText = outText,
                                boundingBox = block.boundingBox,
                                backgroundColorArgb = bgArgb,
                                textColorArgb = txtArgb
                            )
                        }
                        _translatedBlocks.value = translated
                    }
                } catch (exception: CancellationException) {
                    throw exception
                } catch (exception: Exception) {
                    Log.e(TAG, "Screen translation pipeline failed for a captured frame", exception)
                } finally {
                    targetBitmap?.takeUnless { it === fullBitmap || it.isRecycled }?.recycle()
                    if (!fullBitmap.isRecycled) fullBitmap.recycle()
                }

                delay(intervalMs)
            }
        }
    }

    private fun copyToClipboard(text: String) {
        val clipboard = getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
        clipboard.setPrimaryClip(ClipData.newPlainText("ScreenLingo", text))
        lifecycleScope.launch {
            _showCopyToast.value = true
            delay(1200)
            _showCopyToast.value = false
        }
    }

    override fun onConfigurationChanged(newConfig: Configuration) {
        super.onConfigurationChanged(newConfig)
        captureManager.onConfigurationChanged()
        _displaySizePx.value =
            captureManager.displayWidthPx to captureManager.displayHeightPx
        frameDiffDetector.reset()
        resultsView?.post {
            updateReplacementViews(
                _translatedBlocks.value,
                currentSettings,
                _isSelectingRegion.value
            )
        }
    }

    override fun onDestroy() {
        _isRunning.value = false
        pipelineJob?.cancel()
        captureManager.release()
        ocrEngine.close()
        languageDetector.close()
        translationEngine.close()
        removeOverlays()
        super.onDestroy()
    }

    private fun removeOverlays() {
        removeReplacementViews()
        resultsView?.takeIf { it.isAttachedToWindow }?.let(windowManager::removeViewImmediate)
        pillView?.takeIf { it.isAttachedToWindow }?.let(windowManager::removeViewImmediate)
        overlayLifecycleOwner?.onDestroy()
        resultsView = null
        pillView = null
        overlayLifecycleOwner = null
        pillParams = null
        resultsParams = null
    }

    override fun onBind(intent: Intent): IBinder? {
        super.onBind(intent)
        return null
    }

    companion object {
        const val ACTION_START = "com.wang.screenlingo.action.START"
        const val ACTION_STOP = "com.wang.screenlingo.action.STOP"
        const val EXTRA_RESULT_CODE = "extra_result_code"
        const val EXTRA_RESULT_DATA = "extra_result_data"
        private const val NOTIFICATION_ID = 1001
        private const val TAG = "ScreenTranslationService"

        private val _isRunning = MutableStateFlow(false)
        val isRunning = _isRunning.asStateFlow()
    }
}
