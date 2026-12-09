package com.mlbb.draft.data

import android.content.Context
import com.mlbb.draft.capture.CalibrationRoiStore
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch

object OverlayAppHolder {
    private val appScope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)

    @Volatile
    private var prefsStore: OverlayPreferencesStore? = null

    @Volatile
    private var metaRepo: MetaRepository? = null

    @Volatile
    private var engineAdapter: RustEngineAdapter? = null

    @Volatile
    private var mockSource: MockDraftDataSource? = null

    @Volatile
    private var realSource: RealDraftDataSource? = null

    @Volatile
    private var switchableSource: SwitchableDraftDataSource? = null

    @Volatile
    private var roiStore: CalibrationRoiStore? = null

    @Volatile
    var isOverlayMinimized: Boolean = true

    @Volatile
    var isOtaSyncStarted: Boolean = false

    fun preferencesStore(context: Context): OverlayPreferencesStore {
        return prefsStore ?: synchronized(this) {
            prefsStore ?: OverlayPreferencesStore(context.applicationContext).also { prefsStore = it }
        }
    }

    fun calibrationRoiStore(context: Context): CalibrationRoiStore {
        return roiStore ?: synchronized(this) {
            roiStore ?: CalibrationRoiStore(context.applicationContext).also { roiStore = it }
        }
    }

    fun metaRepository(context: Context): MetaRepository {
        return metaRepo ?: synchronized(this) {
            metaRepo ?: MetaRepository(context.applicationContext).also { metaRepo = it }
        }
    }

    fun engineAdapter(context: Context): RustEngineAdapter {
        return engineAdapter ?: synchronized(this) {
            engineAdapter ?: RustEngineAdapter(metaRepository(context).loadBestAvailableMetaJson()).also {
                engineAdapter = it
                triggerBackgroundOtaSync(context.applicationContext)
            }
        }
    }

    fun realDataSource(context: Context): RealDraftDataSource {
        return realSource ?: synchronized(this) {
            realSource ?: RealDraftDataSource(
                engineAdapter = engineAdapter(context),
                preferencesStore = preferencesStore(context)
            ).also { realSource = it }
        }
    }

    fun dataSource(context: Context): DraftDataSource {
        return switchableSource ?: synchronized(this) {
            val prefs = preferencesStore(context)
            val mock = mockSource ?: MockDraftDataSource(appScope).also { mockSource = it }
            val real = realDataSource(context)
            SwitchableDraftDataSource(
                preferencesStore = prefs,
                mockSource = mock,
                realSource = real,
                scope = appScope
            ).also { switchableSource = it }
        }
    }

    private fun triggerBackgroundOtaSync(appContext: Context) {
        if (isOtaSyncStarted) return
        isOtaSyncStarted = true
        appScope.launch(Dispatchers.IO) {
            val updatedJson = metaRepository(appContext).syncOtaIfUpdated() ?: return@launch
            if (engineAdapter(appContext).hotReload(updatedJson)) {
                launch(Dispatchers.Main.immediate) {
                    realDataSource(appContext).refreshAfterMetaReload()
                }
            }
        }
    }
}
