package com.wang.screenlingo

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.media.projection.MediaProjectionManager
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.provider.Settings
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.viewModels
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.core.content.ContextCompat
import com.wang.screenlingo.service.ScreenTranslationService
import com.wang.screenlingo.ui.components.PermissionOnboardingSheet
import com.wang.screenlingo.ui.home.HomeScreen
import com.wang.screenlingo.ui.home.HomeViewModel
import com.wang.screenlingo.ui.theme.ScreenLingoTheme

class MainActivity : ComponentActivity() {

    private val viewModel: HomeViewModel by viewModels()
    private var showPermissionSheet by mutableStateOf(false)
    private var hasTriggeredAutoStart = false

    private val notificationPermissionLauncher =
        registerForActivityResult(ActivityResultContracts.RequestPermission()) {
            launchScreenCapturePrompt()
        }

    private val mediaProjectionLauncher =
        registerForActivityResult(ActivityResultContracts.StartActivityForResult()) { result ->
            if (result.resultCode == RESULT_OK && result.data != null) {
                val serviceIntent = Intent(this, ScreenTranslationService::class.java).apply {
                    action = ScreenTranslationService.ACTION_START
                    putExtra(ScreenTranslationService.EXTRA_RESULT_CODE, result.resultCode)
                    putExtra(ScreenTranslationService.EXTRA_RESULT_DATA, result.data)
                }
                ContextCompat.startForegroundService(this, serviceIntent)
                moveTaskToBack(true)
            }
        }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        setContent {
            ScreenLingoTheme {
                val settings by viewModel.settings.collectAsState()
                val isRunning by viewModel.isServiceRunning.collectAsState()

                LaunchedEffect(settings.autoStartOnOpen, isRunning) {
                    val forceStart = intent?.getBooleanExtra(EXTRA_TRIGGER_START, false) == true
                    if (!hasTriggeredAutoStart && !isRunning && (settings.autoStartOnOpen || forceStart)) {
                        hasTriggeredAutoStart = true
                        startTranslationFlow()
                    }
                }

                HomeScreen(
                    viewModel = viewModel,
                    onToggleTranslation = {
                        if (isRunning) {
                            startService(Intent(this, ScreenTranslationService::class.java).apply {
                                action = ScreenTranslationService.ACTION_STOP
                            })
                        } else {
                            startTranslationFlow()
                        }
                    }
                )

                if (showPermissionSheet) {
                    PermissionOnboardingSheet(
                        hasOverlayPermission = Settings.canDrawOverlays(this),
                        onRequestOverlay = {
                            val overlayIntent = Intent(
                                Settings.ACTION_MANAGE_OVERLAY_PERMISSION,
                                Uri.parse("package:$packageName")
                            )
                            startActivity(overlayIntent)
                        },
                        onStartCapture = {
                            showPermissionSheet = false
                            requestNotificationThenCapture()
                        },
                        onDismiss = { showPermissionSheet = false }
                    )
                }
            }
        }
    }

    private fun startTranslationFlow() {
        if (!Settings.canDrawOverlays(this)) {
            showPermissionSheet = true
            return
        }
        requestNotificationThenCapture()
    }

    private fun requestNotificationThenCapture() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
            ContextCompat.checkSelfPermission(this, Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED
        ) {
            notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
        } else {
            launchScreenCapturePrompt()
        }
    }

    private fun launchScreenCapturePrompt() {
        val projectionManager = getSystemService(MEDIA_PROJECTION_SERVICE) as MediaProjectionManager
        mediaProjectionLauncher.launch(projectionManager.createScreenCaptureIntent())
    }

    companion object {
        const val EXTRA_TRIGGER_START = "extra_trigger_start"
    }
}
