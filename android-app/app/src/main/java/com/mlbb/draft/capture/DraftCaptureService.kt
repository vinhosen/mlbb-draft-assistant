package com.mlbb.draft.capture

import android.app.Activity
import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.Context
import android.content.Intent
import android.content.pm.ServiceInfo
import android.graphics.Bitmap
import android.graphics.PixelFormat
import android.hardware.display.DisplayManager
import android.hardware.display.VirtualDisplay
import android.media.Image
import android.media.ImageReader
import android.media.projection.MediaProjection
import android.media.projection.MediaProjectionManager
import android.os.Build
import android.os.Handler
import android.os.IBinder
import android.os.Looper
import androidx.core.app.NotificationCompat
import com.mlbb.draft.MainActivity
import com.mlbb.draft.R
import com.mlbb.draft.data.OcrSlotDetection
import com.mlbb.draft.data.OverlayAppHolder
import com.mlbb.draft.data.ScanMode
import com.mlbb.draft.data.ScanState
import com.mlbb.draft.ocr.MlKitHeroOcr
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import java.nio.ByteBuffer
import java.util.concurrent.atomic.AtomicBoolean

class DraftCaptureService : Service() {

    private val serviceScope = CoroutineScope(SupervisorJob() + Dispatchers.Default)
    private val mainHandler = Handler(Looper.getMainLooper())
    private val ocr by lazy { MlKitHeroOcr() }
    private val scanInFlight = AtomicBoolean(false)

    private var mediaProjection: MediaProjection? = null
    private var virtualDisplay: VirtualDisplay? = null
    private var imageReader: ImageReader? = null
    private var captureLoopJob: Job? = null
    private var prevFrameLuma: ByteArray? = null

    override fun onCreate() {
        super.onCreate()
        createNotificationChannel()
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        when (intent?.action) {
            ACTION_STOP -> {
                OverlayAppHolder.realDataSource(this).setPaused(true)
                stopSelf()
                return START_NOT_STICKY
            }

            ACTION_SCAN_NOW -> {
                serviceScope.launch { processLatestFrame(force = true) }
                return START_STICKY
            }
        }

        val resultCode = intent?.getIntExtra(EXTRA_RESULT_CODE, Activity.RESULT_CANCELED)
            ?: Activity.RESULT_CANCELED
        val resultData: Intent? = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            intent?.getParcelableExtra(EXTRA_RESULT_DATA, Intent::class.java)
        } else {
            @Suppress("DEPRECATION")
            intent?.getParcelableExtra(EXTRA_RESULT_DATA)
        }

        if (resultCode != Activity.RESULT_OK || resultData == null) {
            OverlayAppHolder.realDataSource(this)
                .updateScanState(ScanState.Failed, "MediaProjection permission denied")
            stopSelf()
            return START_NOT_STICKY
        }

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            startForeground(
                NOTIFICATION_ID,
                buildNotification(),
                ServiceInfo.FOREGROUND_SERVICE_TYPE_MEDIA_PROJECTION
            )
        } else {
            startForeground(NOTIFICATION_ID, buildNotification())
        }

        startProjectionPipeline(resultCode, resultData)
        return START_STICKY
    }

    private fun startProjectionPipeline(resultCode: Int, data: Intent) {
        teardownProjection()
        val mgr = getSystemService(Context.MEDIA_PROJECTION_SERVICE) as MediaProjectionManager
        val projection = mgr.getMediaProjection(resultCode, data) ?: run {
            stopSelf()
            return
        }
        projection.registerCallback(object : MediaProjection.Callback() {
            override fun onStop() {
                mainHandler.post {
                    OverlayAppHolder.realDataSource(this@DraftCaptureService).setPaused(true)
                    stopSelf()
                }
            }
        }, mainHandler)
        mediaProjection = projection

        val dm = resources.displayMetrics
        val width = dm.widthPixels.coerceAtLeast(720)
        val height = dm.heightPixels.coerceAtLeast(480)
        val dpi = dm.densityDpi

        val reader = ImageReader.newInstance(width, height, PixelFormat.RGBA_8888, 2)
        imageReader = reader
        virtualDisplay = projection.createVirtualDisplay(
            "MlbbDraftCapture",
            width,
            height,
            dpi,
            DisplayManager.VIRTUAL_DISPLAY_FLAG_AUTO_MIRROR,
            reader.surface,
            null,
            mainHandler
        )

        val realSource = OverlayAppHolder.realDataSource(this)
        realSource.manualScanRequestedCallback = {
            serviceScope.launch { processLatestFrame(force = true) }
        }

        captureLoopJob = serviceScope.launch {
            while (isActive) {
                val prefs = OverlayAppHolder.preferencesStore(this@DraftCaptureService).preferences.value
                val intervalMs = prefs.scanMode.intervalMs
                val minimized = OverlayAppHolder.isOverlayMinimized

                if (!prefs.isMockMode && !minimized && prefs.scanMode != ScanMode.ManualOnly && intervalMs > 0L) {
                    processLatestFrame(force = false)
                    delay(intervalMs)
                } else {
                    delay(800L)
                }
            }
        }
    }

    private suspend fun processLatestFrame(force: Boolean) {
        if (!scanInFlight.compareAndSet(false, true)) return
        val realSource = OverlayAppHolder.realDataSource(this)
        val engine = OverlayAppHolder.engineAdapter(this)
        val roiStore = OverlayAppHolder.calibrationRoiStore(this)

        var image: Image? = null
        var fullBitmap: Bitmap? = null
        try {
            val reader = imageReader ?: return
            image = reader.acquireLatestImage() ?: return
            fullBitmap = imageToBitmap(image) ?: return

            val downscaled = Bitmap.createScaledBitmap(fullBitmap, 96, 54, false)
            val lumaBuffer = ByteArray(96 * 54)
            val pixels = IntArray(96 * 54)
            downscaled.getPixels(pixels, 0, 96, 0, 0, 96, 54)
            downscaled.recycle()
            for (i in pixels.indices) {
                val p = pixels[i]
                lumaBuffer[i] = (((p shr 16 and 0xff) + (p shr 8 and 0xff) + (p and 0xff)) / 3).toByte()
            }

            val prev = prevFrameLuma
            if (!force && prev != null && !engine.hasFrameChanged(prev, lumaBuffer)) {
                return
            }
            prevFrameLuma = lumaBuffer

            realSource.updateScanState(ScanState.Scanning, "Reading calibrated draft ROIs...")
            val detections = mutableListOf<OcrSlotDetection>()
            val boxes = roiStore.loadBoxes()
            for (box in boxes) {
                val rect = box.toPixelRect(fullBitmap.width, fullBitmap.height)
                if (rect.width() <= 4 || rect.height() <= 4) continue
                val crop = Bitmap.createBitmap(
                    fullBitmap,
                    rect.left,
                    rect.top,
                    rect.width(),
                    rect.height()
                )
                val text = try {
                    ocr.recognizeText(crop)
                } finally {
                    crop.recycle()
                }
                if (!text.isNullOrBlank()) {
                    detections += OcrSlotDetection(
                        team = box.team,
                        slotIndex = box.slotIndex,
                        rawText = text
                    )
                }
            }
            realSource.applyOcrDetections(detections)
        } catch (err: Exception) {
            realSource.updateScanState(ScanState.Failed, err.message ?: "Frame capture error")
        } finally {
            fullBitmap?.recycle()
            image?.close()
            scanInFlight.set(false)
        }
    }

    private fun imageToBitmap(image: Image): Bitmap? {
        val plane = image.planes.firstOrNull() ?: return null
        val buffer: ByteBuffer = plane.buffer
        val pixelStride = plane.pixelStride
        val rowStride = plane.rowStride
        val rowPadding = rowStride - pixelStride * image.width
        val paddedWidth = image.width + rowPadding / pixelStride
        val bmp = Bitmap.createBitmap(paddedWidth, image.height, Bitmap.Config.ARGB_8888)
        bmp.copyPixelsFromBuffer(buffer)
        return if (paddedWidth == image.width) {
            bmp
        } else {
            val cropped = Bitmap.createBitmap(bmp, 0, 0, image.width, image.height)
            bmp.recycle()
            cropped
        }
    }

    private fun createNotificationChannel() {
        val channel = NotificationChannel(
            CHANNEL_ID,
            "MLBB Live Screen Capture",
            NotificationManager.IMPORTANCE_LOW
        ).apply {
            description = "Read-only MediaProjection screen capture for MLBB Draft OCR"
        }
        val nm = getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        nm.createNotificationChannel(channel)
    }

    private fun buildNotification(): Notification {
        val stopIntent = Intent(this, DraftCaptureService::class.java).apply {
            action = ACTION_STOP
        }
        val stopPending = PendingIntent.getService(
            this,
            10,
            stopIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val recalIntent = Intent(this, MainActivity::class.java).apply {
            action = ACTION_RECALIBRATE
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_SINGLE_TOP)
        }
        val recalPending = PendingIntent.getActivity(
            this,
            11,
            recalIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        return NotificationCompat.Builder(this, CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_app_logo)
            .setContentTitle("MLBB Live Draft Scanner Active")
            .setContentText("Read-only screen analysis running · Auto-pauses when minimized")
            .setPriority(NotificationCompat.PRIORITY_LOW)
            .setOngoing(true)
            .addAction(0, "Stop Monitoring", stopPending)
            .addAction(0, "Recalibrate", recalPending)
            .build()
    }

    private fun teardownProjection() {
        captureLoopJob?.cancel()
        captureLoopJob = null
        runCatching { virtualDisplay?.release() }
        virtualDisplay = null
        runCatching { imageReader?.close() }
        imageReader = null
        runCatching { mediaProjection?.stop() }
        mediaProjection = null
    }

    override fun onDestroy() {
        teardownProjection()
        ocr.close()
        serviceScope.cancel()
        super.onDestroy()
    }

    override fun onBind(intent: Intent?): IBinder? = null

    companion object {
        private const val CHANNEL_ID = "mlbb_capture_service"
        private const val NOTIFICATION_ID = 1002
        const val EXTRA_RESULT_CODE = "extra_result_code"
        const val EXTRA_RESULT_DATA = "extra_result_data"
        const val ACTION_STOP = "com.mlbb.draft.CAPTURE_STOP"
        const val ACTION_SCAN_NOW = "com.mlbb.draft.CAPTURE_SCAN_NOW"
        const val ACTION_RECALIBRATE = "com.mlbb.draft.CAPTURE_RECALIBRATE"
    }
}
