package com.mlbb.draft.ui.overlay

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.Context
import android.content.Intent
import android.graphics.PixelFormat
import android.os.Build
import android.os.IBinder
import android.provider.Settings
import android.view.Gravity
import android.view.WindowManager
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.ComposeView
import androidx.compose.ui.platform.ViewCompositionStrategy
import androidx.compose.ui.unit.dp
import androidx.core.app.NotificationCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleOwner
import androidx.lifecycle.LifecycleRegistry
import androidx.lifecycle.ViewModelStore
import androidx.lifecycle.ViewModelStoreOwner
import androidx.lifecycle.setViewTreeLifecycleOwner
import androidx.lifecycle.setViewTreeViewModelStoreOwner
import androidx.savedstate.SavedStateRegistry
import androidx.savedstate.SavedStateRegistryController
import androidx.savedstate.SavedStateRegistryOwner
import androidx.savedstate.setViewTreeSavedStateRegistryOwner
import com.mlbb.draft.MainActivity
import com.mlbb.draft.R
import com.mlbb.draft.capture.DraftCaptureService
import com.mlbb.draft.data.OverlayAppHolder
import com.mlbb.draft.data.OverlayPreferencesMath
import com.mlbb.draft.data.OverlayViewMode
import kotlin.math.roundToInt

class DraftOverlayService : Service(), LifecycleOwner, ViewModelStoreOwner, SavedStateRegistryOwner {

    private val lifecycleRegistry = LifecycleRegistry(this)
    private val store = ViewModelStore()
    private val savedStateController = SavedStateRegistryController.create(this)

    override val lifecycle: Lifecycle get() = lifecycleRegistry
    override val viewModelStore: ViewModelStore get() = store
    override val savedStateRegistry: SavedStateRegistry get() = savedStateController.savedStateRegistry

    private lateinit var windowManager: WindowManager
    private var overlayView: ComposeView? = null
    private var layoutParams: WindowManager.LayoutParams? = null
    private var viewMode by mutableStateOf(OverlayViewMode.Bubble)

    override fun onCreate() {
        super.onCreate()
        savedStateController.performRestore(null)
        lifecycleRegistry.handleLifecycleEvent(Lifecycle.Event.ON_CREATE)
        windowManager = getSystemService(Context.WINDOW_SERVICE) as WindowManager
        createNotificationChannel()
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        when (intent?.action) {
            ACTION_STOP -> {
                OverlayAppHolder.isOverlayMinimized = true
                stopSelf()
                return START_NOT_STICKY
            }
            ACTION_RESTORE -> {
                setViewModeAndSyncPause(OverlayViewMode.Compact)
                attachOverlayIfPermitted()
                updateWindowSizeForMode(viewMode)
                return START_STICKY
            }
            ACTION_SHOW_COMPACT -> setViewModeAndSyncPause(OverlayViewMode.Compact)
            else -> setViewModeAndSyncPause(viewMode)
        }

        if (!Settings.canDrawOverlays(this)) {
            stopSelf()
            return START_NOT_STICKY
        }

        startForeground(NOTIFICATION_ID, buildNotification(isHidden = false))
        attachOverlayIfPermitted()
        lifecycleRegistry.handleLifecycleEvent(Lifecycle.Event.ON_START)
        lifecycleRegistry.handleLifecycleEvent(Lifecycle.Event.ON_RESUME)
        return START_STICKY
    }

    private fun setViewModeAndSyncPause(next: OverlayViewMode) {
        viewMode = next
        val minimized = next == OverlayViewMode.Bubble || next == OverlayViewMode.Hidden
        OverlayAppHolder.isOverlayMinimized = minimized
        if (!OverlayAppHolder.preferencesStore(this).preferences.value.isMockMode) {
            OverlayAppHolder.realDataSource(this).setPaused(minimized)
        }
    }

    private fun attachOverlayIfPermitted() {
        if (overlayView != null) return
        val prefsStore = OverlayAppHolder.preferencesStore(this)
        val dataSource = OverlayAppHolder.dataSource(this)
        val prefs = prefsStore.preferences.value
        val displayMetrics = resources.displayMetrics
        val density = displayMetrics.density

        val params = WindowManager.LayoutParams(
            WindowManager.LayoutParams.WRAP_CONTENT,
            WindowManager.LayoutParams.WRAP_CONTENT,
            WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY,
            WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN,
            PixelFormat.TRANSLUCENT
        ).apply {
            gravity = Gravity.TOP or Gravity.START
            x = (prefs.xRatio * (displayMetrics.widthPixels - 80 * density)).roundToInt().coerceAtLeast(0)
            y = (prefs.yRatio * (displayMetrics.heightPixels - 80 * density)).roundToInt().coerceAtLeast(0)
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
                layoutInDisplayCutoutMode =
                    WindowManager.LayoutParams.LAYOUT_IN_DISPLAY_CUTOUT_MODE_SHORT_EDGES
            }
        }
        layoutParams = params

        val composeView = ComposeView(this).apply {
            setViewCompositionStrategy(ViewCompositionStrategy.DisposeOnDetachedFromWindow)
            setViewTreeLifecycleOwner(this@DraftOverlayService)
            setViewTreeViewModelStoreOwner(this@DraftOverlayService)
            setViewTreeSavedStateRegistryOwner(this@DraftOverlayService)
            setContent {
                val uiState by dataSource.uiState.collectAsState()
                val currentPrefs by prefsStore.preferences.collectAsState()

                val sizeModifier = if (viewMode == OverlayViewMode.Bubble || viewMode == OverlayViewMode.Hidden) {
                    Modifier
                } else {
                    val maxW = (displayMetrics.widthPixels / density) * 0.90f
                    val maxH = (displayMetrics.heightPixels / density) * 0.90f
                    val (wDp, hDp) = OverlayPreferencesMath.clampSize(
                        currentPrefs.widthDp,
                        currentPrefs.heightDp,
                        maxW,
                        maxH
                    )
                    Modifier
                        .width(wDp.dp)
                        .height(hDp.dp)
                }

                DraftHudContent(
                    viewMode = viewMode,
                    state = uiState,
                    preferences = currentPrefs,
                    dataSource = dataSource,
                    onChangeViewMode = { next ->
                        setViewModeAndSyncPause(next)
                        updateWindowSizeForMode(next)
                    },
                    onUpdatePreferences = { transform -> prefsStore.update(transform) },
                    onMoveDelta = { dx, dy -> moveOverlayBy(dx, dy) },
                    onMoveEnd = { snapOverlayToEdgeIfEnabled() },
                    onResizeDelta = { dw, dh ->
                        val maxW = (displayMetrics.widthPixels / density) * 0.90f
                        val maxH = (displayMetrics.heightPixels / density) * 0.90f
                        prefsStore.update { old ->
                            val (w, h) = OverlayPreferencesMath.clampSize(
                                old.widthDp + (dw / density),
                                old.heightDp + (dh / density),
                                maxW,
                                maxH
                            )
                            old.copy(widthDp = w, heightDp = h)
                        }
                    },
                    onCloseAndHide = {
                        setViewModeAndSyncPause(OverlayViewMode.Hidden)
                        val nm = getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
                        nm.notify(NOTIFICATION_ID, buildNotification(isHidden = true))
                    },
                    onCalibrateRoi = {
                        val calIntent = Intent(this@DraftOverlayService, MainActivity::class.java).apply {
                            action = DraftCaptureService.ACTION_RECALIBRATE
                            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_SINGLE_TOP)
                        }
                        startActivity(calIntent)
                    },
                    modifier = sizeModifier
                )
            }
        }

        overlayView = composeView
        windowManager.addView(composeView, params)
    }

    private fun updateWindowSizeForMode(mode: OverlayViewMode) {
        val view = overlayView ?: return
        val params = layoutParams ?: return
        if (mode == OverlayViewMode.Expanded) {
            params.flags = params.flags and WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE.inv()
        } else {
            params.flags = params.flags or WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE
        }
        windowManager.updateViewLayout(view, params)
    }

    private fun moveOverlayBy(dx: Float, dy: Float) {
        val view = overlayView ?: return
        val params = layoutParams ?: return
        val dm = resources.displayMetrics
        val maxX = (dm.widthPixels - view.width.coerceAtLeast(120)).coerceAtLeast(0)
        val maxY = (dm.heightPixels - view.height.coerceAtLeast(120)).coerceAtLeast(0)
        params.x = (params.x + dx.roundToInt()).coerceIn(0, maxX)
        params.y = (params.y + dy.roundToInt()).coerceIn(0, maxY)
        windowManager.updateViewLayout(view, params)
    }

    private fun snapOverlayToEdgeIfEnabled() {
        val view = overlayView ?: return
        val params = layoutParams ?: return
        val prefsStore = OverlayAppHolder.preferencesStore(this)
        val dm = resources.displayMetrics
        val maxX = (dm.widthPixels - view.width.coerceAtLeast(120)).coerceAtLeast(1)
        val maxY = (dm.heightPixels - view.height.coerceAtLeast(120)).coerceAtLeast(1)

        if (prefsStore.preferences.value.edgeSnapEnabled) {
            val edgeThreshold = (dm.widthPixels * 0.15f).roundToInt()
            if (params.x < edgeThreshold) {
                params.x = 0
            } else if (maxX - params.x < edgeThreshold) {
                params.x = maxX
            }
            windowManager.updateViewLayout(view, params)
        }

        prefsStore.update {
            it.copy(
                xRatio = params.x.toFloat() / maxX.toFloat(),
                yRatio = params.y.toFloat() / maxY.toFloat()
            )
        }
    }

    private fun createNotificationChannel() {
        val channel = NotificationChannel(
            CHANNEL_ID,
            "MLBB Draft HUD Overlay",
            NotificationManager.IMPORTANCE_LOW
        ).apply {
            description = "Keeps the Tactical Draft HUD ready over Mobile Legends"
        }
        val manager = getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        manager.createNotificationChannel(channel)
    }

    private fun buildNotification(isHidden: Boolean): Notification {
        val restoreIntent = Intent(this, DraftOverlayService::class.java).apply {
            action = ACTION_RESTORE
        }
        val restorePending = PendingIntent.getService(
            this,
            1,
            restoreIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val stopIntent = Intent(this, DraftOverlayService::class.java).apply {
            action = ACTION_STOP
        }
        val stopPending = PendingIntent.getService(
            this,
            2,
            stopIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        return NotificationCompat.Builder(this, CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_app_logo)
            .setContentTitle("MLBB Draft Assistant HUD")
            .setContentText(
                if (isHidden) "HUD hidden — tap Restore to reopen"
                else "Floating Draft HUD active"
            )
            .setPriority(NotificationCompat.PRIORITY_LOW)
            .setOngoing(true)
            .addAction(0, "Restore HUD", restorePending)
            .addAction(0, "Stop", stopPending)
            .build()
    }

    override fun onDestroy() {
        OverlayAppHolder.isOverlayMinimized = true
        lifecycleRegistry.handleLifecycleEvent(Lifecycle.Event.ON_PAUSE)
        lifecycleRegistry.handleLifecycleEvent(Lifecycle.Event.ON_STOP)
        lifecycleRegistry.handleLifecycleEvent(Lifecycle.Event.ON_DESTROY)
        overlayView?.let { view ->
            runCatching { windowManager.removeView(view) }
        }
        overlayView = null
        store.clear()
        super.onDestroy()
    }

    override fun onBind(intent: Intent?): IBinder? = null

    companion object {
        private const val CHANNEL_ID = "mlbb_draft_overlay"
        private const val NOTIFICATION_ID = 1001
        const val ACTION_SHOW_COMPACT = "com.mlbb.draft.ACTION_SHOW_COMPACT"
        const val ACTION_RESTORE = "com.mlbb.draft.ACTION_RESTORE"
        const val ACTION_STOP = "com.mlbb.draft.ACTION_STOP"
    }
}
