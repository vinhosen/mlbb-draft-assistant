package com.mlbb.draft

import android.content.Intent
import android.net.Uri
import android.os.Bundle
import android.provider.Settings
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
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
import com.mlbb.draft.data.OverlayAppHolder
import com.mlbb.draft.data.OverlayViewMode
import com.mlbb.draft.ui.overlay.DraftHudContent
import com.mlbb.draft.ui.overlay.DraftOverlayService
import com.mlbb.draft.ui.overlay.LocalTacticalPalette
import com.mlbb.draft.ui.overlay.TacticalActionButton
import com.mlbb.draft.ui.overlay.TacticalOverlayTheme
import com.mlbb.draft.ui.overlay.TacticalTokens

class MainActivity : ComponentActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val prefsStore = OverlayAppHolder.preferencesStore(this)
        val dataSource = OverlayAppHolder.dataSource()

        setContent {
            val snapshot = remember { loadRustSnapshot() }
            val uiState by dataSource.uiState.collectAsState()
            val prefs by prefsStore.preferences.collectAsState()
            var canDrawOverlays by remember { mutableStateOf(Settings.canDrawOverlays(this)) }
            var previewMode by remember { mutableStateOf(OverlayViewMode.Compact) }

            TacticalOverlayTheme(isDarkTheme = prefs.isDarkTheme) {
                val palette = LocalTacticalPalette.current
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
                        canDrawOverlays = canDrawOverlays,
                        onRefreshPermission = { canDrawOverlays = Settings.canDrawOverlays(this@MainActivity) },
                        onRequestOverlayPermission = {
                            val intent = Intent(
                                Settings.ACTION_MANAGE_OVERLAY_PERMISSION,
                                Uri.parse("package:$packageName")
                            )
                            startActivity(intent)
                        },
                        onLaunchOverlay = {
                            canDrawOverlays = Settings.canDrawOverlays(this@MainActivity)
                            if (canDrawOverlays) {
                                val intent = Intent(this@MainActivity, DraftOverlayService::class.java).apply {
                                    action = DraftOverlayService.ACTION_SHOW_COMPACT
                                }
                                ContextCompat.startForegroundService(this@MainActivity, intent)
                            }
                        },
                        onStopOverlay = {
                            val intent = Intent(this@MainActivity, DraftOverlayService::class.java).apply {
                                action = DraftOverlayService.ACTION_STOP
                            }
                            startService(intent)
                        }
                    )

                    Text(
                        text = "IN-APP HUD PREVIEW (MOCK-DRIVEN)",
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
                            onCloseAndHide = { previewMode = OverlayViewMode.Bubble }
                        )
                    }
                }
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
    canDrawOverlays: Boolean,
    onRefreshPermission: () -> Unit,
    onRequestOverlayPermission: () -> Unit,
    onLaunchOverlay: () -> Unit,
    onStopOverlay: () -> Unit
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
                text = "${EngineBridgeInfo.formatVersionLine(snapshot)} · ${EngineBridgeInfo.formatStatusLine(snapshot)}",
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
                        label = "START FLOATING HUD",
                        accent = palette.synergyGreen,
                        onClick = onLaunchOverlay,
                        modifier = Modifier.weight(1.2f)
                    )
                    TacticalActionButton(
                        label = "STOP HUD",
                        accent = palette.crimson,
                        onClick = onStopOverlay,
                        modifier = Modifier.weight(0.8f)
                    )
                }
            }
        }
    }
}
