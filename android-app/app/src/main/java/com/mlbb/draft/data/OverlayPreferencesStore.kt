package com.mlbb.draft.data

import android.content.Context
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

object OverlayPreferencesMath {
    const val MIN_OPACITY = 0.30f
    const val MAX_OPACITY = 1.00f
    const val MIN_WIDTH_DP = 320f
    const val MIN_HEIGHT_DP = 240f

    fun clampOpacity(value: Float): Float = value.coerceIn(MIN_OPACITY, MAX_OPACITY)

    fun clampRatio(value: Float): Float = value.coerceIn(0.0f, 1.0f)

    fun clampSize(widthDp: Float, heightDp: Float, maxWidthDp: Float, maxHeightDp: Float): Pair<Float, Float> {
        val safeMaxW = maxWidthDp.coerceAtLeast(MIN_WIDTH_DP)
        val safeMaxH = maxHeightDp.coerceAtLeast(MIN_HEIGHT_DP)
        return widthDp.coerceIn(MIN_WIDTH_DP, safeMaxW) to heightDp.coerceIn(MIN_HEIGHT_DP, safeMaxH)
    }
}

class OverlayPreferencesStore(context: Context) {
    private val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
    private val _preferences = MutableStateFlow(load())
    val preferences: StateFlow<OverlayPreferences> = _preferences.asStateFlow()

    fun update(transform: (OverlayPreferences) -> OverlayPreferences) {
        val next = sanitize(transform(_preferences.value))
        _preferences.value = next
        save(next)
    }

    private fun sanitize(value: OverlayPreferences): OverlayPreferences = value.copy(
        xRatio = OverlayPreferencesMath.clampRatio(value.xRatio),
        yRatio = OverlayPreferencesMath.clampRatio(value.yRatio),
        widthDp = value.widthDp.coerceAtLeast(OverlayPreferencesMath.MIN_WIDTH_DP),
        heightDp = value.heightDp.coerceAtLeast(OverlayPreferencesMath.MIN_HEIGHT_DP),
        opacity = OverlayPreferencesMath.clampOpacity(value.opacity)
    )

    private fun load(): OverlayPreferences {
        val modeName = prefs.getString(KEY_SCAN_MODE, ScanMode.Auto1500ms.name)
        val scanMode = runCatching { ScanMode.valueOf(modeName ?: "") }.getOrDefault(ScanMode.Auto1500ms)
        val favRaw = prefs.getString(KEY_FAVORITES, "102,48,92").orEmpty()
        val favIds = favRaw.split(",").mapNotNull { it.trim().toIntOrNull() }.toSet()
        return sanitize(
            OverlayPreferences(
                xRatio = prefs.getFloat(KEY_X_RATIO, 0.62f),
                yRatio = prefs.getFloat(KEY_Y_RATIO, 0.08f),
                widthDp = prefs.getFloat(KEY_WIDTH_DP, 360f),
                heightDp = prefs.getFloat(KEY_HEIGHT_DP, 300f),
                opacity = prefs.getFloat(KEY_OPACITY, 0.92f),
                isDarkTheme = prefs.getBoolean(KEY_DARK_THEME, true),
                scanMode = scanMode,
                edgeSnapEnabled = prefs.getBoolean(KEY_EDGE_SNAP, true),
                isMockMode = prefs.getBoolean(KEY_MOCK_MODE, true),
                favoriteHeroIds = favIds
            )
        )
    }

    private fun save(value: OverlayPreferences) {
        prefs.edit()
            .putFloat(KEY_X_RATIO, value.xRatio)
            .putFloat(KEY_Y_RATIO, value.yRatio)
            .putFloat(KEY_WIDTH_DP, value.widthDp)
            .putFloat(KEY_HEIGHT_DP, value.heightDp)
            .putFloat(KEY_OPACITY, value.opacity)
            .putBoolean(KEY_DARK_THEME, value.isDarkTheme)
            .putString(KEY_SCAN_MODE, value.scanMode.name)
            .putBoolean(KEY_EDGE_SNAP, value.edgeSnapEnabled)
            .putBoolean(KEY_MOCK_MODE, value.isMockMode)
            .putString(KEY_FAVORITES, value.favoriteHeroIds.joinToString(","))
            .apply()
    }

    companion object {
        private const val PREFS_NAME = "mlbb_overlay_prefs"
        private const val KEY_X_RATIO = "x_ratio"
        private const val KEY_Y_RATIO = "y_ratio"
        private const val KEY_WIDTH_DP = "width_dp"
        private const val KEY_HEIGHT_DP = "height_dp"
        private const val KEY_OPACITY = "opacity"
        private const val KEY_DARK_THEME = "dark_theme"
        private const val KEY_SCAN_MODE = "scan_mode"
        private const val KEY_EDGE_SNAP = "edge_snap"
        private const val KEY_MOCK_MODE = "mock_mode"
        private const val KEY_FAVORITES = "favorites"
    }
}
