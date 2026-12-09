package com.mlbb.draft

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.mlbb.draft.bridge.getEngineVersion
import com.mlbb.draft.bridge.getInitialDraftStatus

private val SurfaceDark = Color(0xFF09090B)
private val PanelDark = Color(0xFF121214)
private val BorderDark = Color(0xFF27272A)
private val CrimsonAccent = Color(0xFFE11D48)
private val ElectricBlue = Color(0xFF0284C7)
private val SynergyGreen = Color(0xFF10B981)
private val TextHigh = Color(0xFFF4F4F5)
private val TextMuted = Color(0xFFA1A1AA)

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            val snapshot = remember { loadRustSnapshot() }
            PhaseZeroScreen(snapshot = snapshot)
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
private fun PhaseZeroScreen(snapshot: EngineBridgeSnapshot) {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(SurfaceDark)
            .padding(20.dp),
        contentAlignment = Alignment.Center
    ) {
        Surface(
            modifier = Modifier.fillMaxWidth(),
            color = PanelDark,
            shape = RoundedCornerShape(4.dp),
            border = BorderStroke(1.dp, BorderDark)
        ) {
            Column(
                modifier = Modifier.padding(20.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Surface(
                        color = CrimsonAccent,
                        shape = RoundedCornerShape(2.dp)
                    ) {
                        Text(
                            text = "PHASE 0 // UNIFFI BRIDGE",
                            color = TextHigh,
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Bold,
                            fontFamily = FontFamily.Monospace,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                        )
                    }

                    Surface(
                        color = if (snapshot.nativeLoaded) SynergyGreen else ElectricBlue,
                        shape = RoundedCornerShape(2.dp)
                    ) {
                        Text(
                            text = if (snapshot.nativeLoaded) "NATIVE OK" else "FALLBACK",
                            color = TextHigh,
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Bold,
                            fontFamily = FontFamily.Monospace,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                        )
                    }
                }

                Text(
                    text = "MLBB Draft Assistant",
                    color = TextHigh,
                    fontSize = 18.sp,
                    fontWeight = FontWeight.Bold
                )

                Text(
                    text = EngineBridgeInfo.formatVersionLine(snapshot),
                    color = ElectricBlue,
                    fontSize = 14.sp,
                    fontFamily = FontFamily.Monospace
                )

                Text(
                    text = EngineBridgeInfo.formatStatusLine(snapshot),
                    color = TextMuted,
                    fontSize = 12.sp,
                    fontFamily = FontFamily.Monospace
                )

                if (snapshot.errorDetail != null) {
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = snapshot.errorDetail,
                        color = CrimsonAccent,
                        fontSize = 11.sp,
                        fontFamily = FontFamily.Monospace
                    )
                }
            }
        }
    }
}
