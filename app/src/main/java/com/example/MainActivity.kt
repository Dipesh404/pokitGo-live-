package com.example

import android.Manifest
import android.app.Activity
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.media.projection.MediaProjectionManager
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.provider.Settings
import android.view.WindowManager
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.viewModels
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.core.app.ActivityCompat
import androidx.core.content.ContextCompat
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.studio.AudioCaptureService
import com.example.studio.BroadcastViewModel
import com.example.ui.BroadcastStudioScreen
import com.example.ui.components.PermissionGateScreen
import com.example.ui.theme.PokitGoLiveStudioTheme

class MainActivity : ComponentActivity() {

    private val viewModel: BroadcastViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        window.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        hideSystemBarsForBroadcast()

        setContent {
            PokitGoLiveStudioTheme {
                val uiState by viewModel.uiState.collectAsStateWithLifecycle()

                var hasPermissions by remember {
                    mutableStateOf(hasBroadcastPermissions(this@MainActivity))
                }
                var permanentlyDenied by remember { mutableStateOf(false) }

                val permissionLauncher = rememberLauncherForActivityResult(
                    contract = ActivityResultContracts.RequestMultiplePermissions(),
                ) { results ->
                    val cameraGranted = results[Manifest.permission.CAMERA] == true
                    val audioGranted = results[Manifest.permission.RECORD_AUDIO] == true
                    val granted = cameraGranted && audioGranted
                    hasPermissions = granted
                    viewModel.controller.setPermissionsGranted(granted)

                    if (!granted) {
                        val camRationale = ActivityCompat.shouldShowRequestPermissionRationale(
                            this@MainActivity,
                            Manifest.permission.CAMERA,
                        )
                        val micRationale = ActivityCompat.shouldShowRequestPermissionRationale(
                            this@MainActivity,
                            Manifest.permission.RECORD_AUDIO,
                        )
                        permanentlyDenied = !camRationale && !micRationale
                    }
                }

                val mediaProjectionLauncher = rememberLauncherForActivityResult(
                    contract = ActivityResultContracts.StartActivityForResult(),
                ) { result ->
                    if (result.resultCode == Activity.RESULT_OK && result.data != null) {
                        val serviceIntent = Intent(
                            this@MainActivity,
                            AudioCaptureService::class.java,
                        ).apply {
                            action = AudioCaptureService.ACTION_START
                            putExtra(AudioCaptureService.EXTRA_RESULT_CODE, result.resultCode)
                            putExtra(AudioCaptureService.EXTRA_RESULT_DATA, result.data)
                        }
                        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                            ContextCompat.startForegroundService(this@MainActivity, serviceIntent)
                        } else {
                            startService(serviceIntent)
                        }
                        viewModel.setInternalAudioActive(true)
                        viewModel.showBanner("Internal WebView ad audio enabled", false)
                    } else {
                        viewModel.setInternalAudioActive(false)
                        viewModel.showBanner("Audio capture permission declined", true)
                    }
                }

                LaunchedEffect(hasPermissions) {
                    viewModel.controller.setPermissionsGranted(hasPermissions)
                }

                if (hasPermissions) {
                    BroadcastStudioScreen(
                        uiState = uiState,
                        controller = viewModel.controller,
                        onSaveSettings = viewModel::saveSettings,
                        onStartStream = viewModel::attemptStartStream,
                        onStopStream = viewModel::stopStream,
                        onSwitchCamera = viewModel::toggleCamera,
                        onToggleMic = viewModel::toggleMicMute,
                        onRequestInternalAudio = { enable ->
                            if (!enable) {
                                AudioCaptureService.stop(this@MainActivity)
                                viewModel.setInternalAudioActive(false)
                                viewModel.showBanner("Internal WebView audio disabled", false)
                            } else if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                                val manager = getSystemService(
                                    Context.MEDIA_PROJECTION_SERVICE,
                                ) as MediaProjectionManager
                                mediaProjectionLauncher.launch(manager.createScreenCaptureIntent())
                            } else {
                                viewModel.showBanner("Requires Android 10 or higher", true)
                            }
                        },
                        onToggleOverlay = viewModel::toggleOverlayVisibility,
                        onOverlayStatusChanged = viewModel::setOverlayStatus,
                        onZoomChange = viewModel::setZoom,
                        onExposureChange = viewModel::setExposure,
                        onShowMessage = viewModel::showBanner,
                    )
                } else {
                    PermissionGateScreen(
                        permanentlyDenied = permanentlyDenied,
                        onRequestPermissions = {
                            permissionLauncher.launch(REQUIRED_PERMISSIONS)
                        },
                        onOpenAppSettings = {
                            val intent = Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS).apply {
                                data = Uri.fromParts("package", packageName, null)
                            }
                            startActivity(intent)
                        },
                    )
                }
            }
        }
    }

    override fun onResume() {
        super.onResume()
        hideSystemBarsForBroadcast()
        viewModel.controller.onResume()
    }

    override fun onPause() {
        super.onPause()
        viewModel.controller.onPause()
    }

    override fun onDestroy() {
        super.onDestroy()
        if (isFinishing) {
            AudioCaptureService.stop(this)
        }
    }

    private fun hideSystemBarsForBroadcast() {
        WindowCompat.setDecorFitsSystemWindows(window, false)
        val controller = WindowInsetsControllerCompat(window, window.decorView)
        controller.systemBarsBehavior =
            WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
        controller.hide(WindowInsetsCompat.Type.systemBars())
    }

    companion object {
        private val REQUIRED_PERMISSIONS = arrayOf(
            Manifest.permission.CAMERA,
            Manifest.permission.RECORD_AUDIO,
        )

        fun hasBroadcastPermissions(context: Context): Boolean {
            return REQUIRED_PERMISSIONS.all { permission ->
                ContextCompat.checkSelfPermission(context, permission) ==
                    PackageManager.PERMISSION_GRANTED
            }
        }
    }
}
