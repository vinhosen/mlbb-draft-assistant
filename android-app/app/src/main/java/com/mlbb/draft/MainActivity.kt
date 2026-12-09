package com.mlbb.draft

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
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import com.mlbb.draft.bridge.getEngineVersion
import com.mlbb.draft.bridge.getInitialDraftStatus
import com.mlbb.draft.capture.DraftCaptureService
import com.mlbb.draft.data.OverlayAppHolder
import com.mlbb.draft.data.OverlayViewMode
import com.mlbb.draft.ui.overlay.DraftHudContent
import com.mlbb.draft.ui.overlay.DraftOverlayService
import com.mlbb.draft.ui.overlay.LocalTacticalPalette
import com.mlbb.draft.ui.overlay.RoiCalibrationOverlay
import com.mlbb.draft.ui.overlay.TacticalActionButton
import com.mlbb.draft.ui.overlay.TacticalOverlayTheme
import com.mlbb.draft.ui.overlay.TacticalTokens

class MainActivity : ComponentActivity() {

    private var showCalibration by mutableStateOf(false)

    private val notificationPermLauncher = registerForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { }

    private val mediaProjectionLauncher = registerForActivityResult(
        ActivityResultContracts.StartActivityForResult()
    ) { result ->
        if (result.resultCode == Activity.RESULT_OK && result.data != null) {
            OverlayAppHolder.preferencesStore(this).update { it.copy(isMockMode = false) }
            val captureIntent = Intent(this, DraftCaptureService::class.java).apply {
                putExtra(DraftCaptureService.EXTRA_RESULT_CODE, result.resultCode)
                putExtra(DraftCaptureService.EXTRA_RESULT_DATA, result.data)
            }
            ContextCompat.startForegroundService(this, captureIntent)

            if (Settings.canDrawOverlays(this)) {
                OverlayAppHolder.isOverlayMinimized = false
                val hudIntent = Intent(this, DraftOverlayService::class.java).apply {
                    action = DraftOverlayService.ACTION_SHOW_COMPACT
                }
                ContextCompat.startForegroundService(this, hudIntent)
            }
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        if (intent?.action == DraftCaptureService.ACTION_RECALIBRATE) {
            showCalibration = true
        }
        requestNotificationPermissionIfNeeded()

        val prefsStore = OverlayAppHolder.preferencesStore(this)
        val dataSource = OverlayAppHolder.dataSource(this)
        val roiStore = OverlayAppHolder.calibrationRoiStore(this)
        val engineAdapter = OverlayAppHolder.engineAdapter(this)

        setContent {
            val snapshot = remember { loadRustSnapshot() }
            val uiState by dataSource.uiState.collectAsState()
            val prefs by prefsStore.preferences.collectAsState()
            var canDrawOverlays by remember { mutableStateOf(Settings.canDrawOverlays(this)) }
            var previewMode by remember { mutableStateOf(OverlayViewMode.Compact) }

            TacticalOverlayTheme(isDarkTheme = prefs.isDarkTheme) {
                val palette = LocalTacticalPalette.current

                if (showCalibration) {
                    RoiCalibrationOverlay(
                        initialBoxes = remember { roiStore.loadBoxes() },
                        onSave = { updated ->
                            roiStore.saveBoxes(updated)
                            showCalibration = false
                        },
                        onCancel = { showCalibration = false }
                    )
                } else {
                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(palette.surface)
                            .verticalScroll(rememberScrollState())
                            .padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        LauncherHeaderCard(
                            snapshot = snapshot,
                            heroCount = engineAdapter.getHeroCatalog().size,
                            canDrawOverlays = canDrawOverlays,
                            isMockMode = prefs.isMockMode,
                            onRefreshPermission = { canDrawOverlays = Settings.canDrawOverlays(this@MainActivity) },
                            onRequestOverlayPermission = {
                                val permIntent = Intent(
                                    Settings.ACTION_MANAGE_OVERLAY_PERMISSION,
                                    Uri.parse("package:$packageName")
                                )
                                startActivity(permIntent)
                            },
                            onStartLiveCapture = {
                                val mgr = getSystemService(Context.MEDIA_PROJECTION_SERVICE) as MediaProjectionManager
                                mediaProjectionLauncher.launch(mgr.createScreenCaptureIntent())
                            },
                            onLaunchOverlay = {
                                canDrawOverlays = Settings.canDrawOverlays(this@MainActivity)
                                if (canDrawOverlays) {
                                    OverlayAppHolder.isOverlayMinimized = false
                                    val intent = Intent(this@MainActivity, DraftOverlayService::class.java).apply {
                                        action = DraftOverlayService.ACTION_SHOW_COMPACT
                                    }
                                    ContextCompat.startForegroundService(this@MainActivity, intent)
                                }
                            },
                            onStopAll = {
                                startService(Intent(this@MainActivity, DraftOverlayService::class.java).apply {
                                    action = DraftOverlayService.ACTION_STOP
                                })
                                startService(Intent(this@MainActivity, DraftCaptureService::class.java).apply {
                                    action = DraftCaptureService.ACTION_STOP
                                })
                            },
                            onCalibrateRoi = { showCalibration = true },
                            onOpenAppSettings = {
                                startActivity(Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS).apply {
                                    data = Uri.parse("package:$packageName")
                                })
                            },
                            onOpenBatterySettings = {
                                runCatching {
                                    startActivity(Intent(Settings.ACTION_IGNORE_BATTERY_OPTIMIZATION_SETTINGS))
                                }
                            }
                        )

                        Text(
                            text = "IN-APP HUD PREVIEW (${if (prefs.isMockMode) "MOCK" else "LIVE RUST ENGINE"})",
                            color = palette.textMuted,
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Bold,
                            fontFamily = FontFamily.Monospace
                        )

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            listOf(
                                OverlayViewMode.Bubble to "BUBBLE",
                                OverlayViewMode.Compact to "COMPACT",
                                OverlayViewMode.Expanded to "EXPANDED",
                                OverlayViewMode.Settings to "SETTINGS"
                            ).forEach { (mode, label) ->
                                TacticalActionButton(
                                    label = label,
                                    accent = if (previewMode == mode) palette.electricBlue else palette.border,
                                    onClick = { previewMode = mode },
                                    modifier = Modifier.weight(1f)
                                )
                            }
                        }

                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 240.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            DraftHudContent(
                                viewMode = previewMode,
                                state = uiState,
                                preferences = prefs,
                                dataSource = dataSource,
                                onChangeViewMode = { next ->
                                    previewMode = if (next == OverlayViewMode.Hidden) OverlayViewMode.Bubble else next
                                },
                                onUpdatePreferences = { transform -> prefsStore.update(transform) },
                                onMoveDelta = { _, _ -> },
                                onMoveEnd = {},
                                onResizeDelta = { _, _ -> },
                                onCloseAndHide = { previewMode = OverlayViewMode.Bubble },
                                onCalibrateRoi = { showCalibration = true }
                            )
                        }
                    }
                }
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        if (intent.action == DraftCaptureService.ACTION_RECALIBRATE) {
            showCalibration = true
        }
    }

    private fun requestNotificationPermissionIfNeeded() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            val granted = ContextCompat.checkSelfPermission(
                this,
                Manifest.permission.POST_NOTIFICATIONS
            ) == PackageManager.PERMISSION_GRANTED
            if (!granted) {
                notificationPermLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
            }
        }
    }

    private fun loadRustSnapshot(): EngineBridgeSnapshot {
        return try {
            val version = getEngineVersion()
            val status = getInitialDraftStatus()
            EngineBridgeSnapshot(
                version = version,
                active = status.active,
                slotsFilled = status.slotsFilled.toInt(),
                nativeLoaded = true
            )
        } catch (err: UnsatisfiedLinkError) {
            EngineBridgeSnapshot(
                version = "unavailable",
                active = false,
                slotsFilled = 0,
                nativeLoaded = false,
                errorDetail = err.message
            )
        }
    }
}

@Composable
private fun LauncherHeaderCard(
    snapshot: EngineBridgeSnapshot,
    heroCount: Int,
    canDrawOverlays: Boolean,
    isMockMode: Boolean,
    onRefreshPermission: () -> Unit,
    onRequestOverlayPermission: () -> Unit,
    onStartLiveCapture: () -> Unit,
    onLaunchOverlay: () -> Unit,
    onStopAll: () -> Unit,
    onCalibrateRoi: () -> Unit,
    onOpenAppSettings: () -> Unit,
    onOpenBatterySettings: () -> Unit
) {
    val palette = LocalTacticalPalette.current
    Surface(
        modifier = Modifier.fillMaxWidth(),
        color = palette.panel,
        shape = TacticalTokens.ShapeLarge,
        border = BorderStroke(1.dp, palette.border)
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "MLBB DRAFT ASSISTANT",
                    color = palette.textHigh,
                    fontSize = 16.sp,
                    fontWeight = FontWeight.ExtraBold
                )
                Surface(
                    color = if (canDrawOverlays) palette.synergyGreen.copy(alpha = 0.2f) else palette.crimson.copy(alpha = 0.2f),
                    shape = TacticalTokens.ShapeSmall,
                    border = BorderStroke(1.dp, if (canDrawOverlays) palette.synergyGreen else palette.crimson)
                ) {
                    Text(
                        text = if (canDrawOverlays) "OVERLAY OK" else "NEED OVERLAY PERM",
                        color = if (canDrawOverlays) palette.synergyGreen else palette.crimson,
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Bold,
                        fontFamily = FontFamily.Monospace,
                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 3.dp)
                    )
                }
            }

            Text(
                text = "${EngineBridgeInfo.formatVersionLine(snapshot)} · Heroes: $heroCount · Mode: ${if (isMockMode) "MOCK" else "LIVE"}",
                color = palette.electricBlueBright,
                fontSize = 11.sp,
                fontFamily = FontFamily.Monospace
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                if (!canDrawOverlays) {
                    TacticalActionButton(
                        label = "GRANT OVERLAY",
                        accent = palette.crimson,
                        onClick = onRequestOverlayPermission,
                        modifier = Modifier.weight(1f)
                    )
                    TacticalActionButton(
                        label = "RECHECK",
                        accent = palette.border,
                        onClick = onRefreshPermission,
                        modifier = Modifier.weight(0.7f)
                    )
                } else {
                    TacticalActionButton(
                        label = "LIVE SCAN + HUD",
                        accent = palette.synergyGreen,
                        onClick = onStartLiveCapture,
                        modifier = Modifier.weight(1.2f)
                    )
                    TacticalActionButton(
                        label = "HUD ONLY",
                        accent = palette.electricBlue,
                        onClick = onLaunchOverlay,
                        modifier = Modifier.weight(0.9f)
                    )
                    TacticalActionButton(
                        label = "STOP",
                        accent = palette.crimson,
                        onClick = onStopAll,
                        modifier = Modifier.weight(0.6f)
                    )
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                TacticalActionButton(
                    label = "CALIBRATE ROI",
                    accent = palette.electricBlue,
                    onClick = onCalibrateRoi,
                    modifier = Modifier.weight(1f)
                )
                TacticalActionButton(
                    label = "MIUI/HYPEROS POPUP",
                    accent = palette.warningAmber,
                    onClick = onOpenAppSettings,
                    modifier = Modifier.weight(1f)
                )
                TacticalActionButton(
                    label = "BATTERY",
                    accent = palette.border,
                    onClick = onOpenBatterySettings,
                    modifier = Modifier.weight(0.7f)
                )
            }
        }
    }
}
