package com.mlbb.draft.capture

import android.content.Context
import android.graphics.Rect
import com.mlbb.draft.data.TeamSide
import org.json.JSONArray
import org.json.JSONObject
import kotlin.math.roundToInt

data class RoiBox(
    val key: String,
    val team: TeamSide,
    val slotIndex: Int,
    val left: Float,
    val top: Float,
    val right: Float,
    val bottom: Float
) {
    fun clamped(): RoiBox {
        val l = left.coerceIn(0.0f, 0.96f)
        val t = top.coerceIn(0.0f, 0.96f)
        val r = right.coerceIn(l + 0.02f, 1.0f)
        val b = bottom.coerceIn(t + 0.02f, 1.0f)
        return copy(left = l, top = t, right = r, bottom = b)
    }

    fun toPixelRect(bitmapWidth: Int, bitmapHeight: Int): Rect {
        val safe = clamped()
        val x1 = (safe.left * bitmapWidth).roundToInt().coerceIn(0, (bitmapWidth - 1).coerceAtLeast(0))
        val y1 = (safe.top * bitmapHeight).roundToInt().coerceIn(0, (bitmapHeight - 1).coerceAtLeast(0))
        val x2 = (safe.right * bitmapWidth).roundToInt().coerceIn(x1 + 1, bitmapWidth.coerceAtLeast(1))
        val y2 = (safe.bottom * bitmapHeight).roundToInt().coerceIn(y1 + 1, bitmapHeight.coerceAtLeast(1))
        return Rect(x1, y1, x2, y2)
    }
}

object CalibrationRoiDefaults {
    fun defaultBoxes(): List<RoiBox> {
        val list = mutableListOf<RoiBox>()
        // 5 Ally Pick Hero Name Slots (left side column in MLBB landscape draft HUD)
        for (i in 0 until 5) {
            val yTop = 0.22f + i * 0.125f
            list += RoiBox("ALLY_${i + 1}", TeamSide.Ally, i, 0.03f, yTop, 0.17f, yTop + 0.055f)
        }
        // 5 Enemy Pick Hero Name Slots (right side column in MLBB landscape draft HUD)
        for (i in 0 until 5) {
            val yTop = 0.22f + i * 0.125f
            list += RoiBox("ENEMY_${i + 1}", TeamSide.Enemy, i, 0.83f, yTop, 0.97f, yTop + 0.055f)
        }
        // 10 Ban Slots along top header bar (5 Blue left + 5 Red right)
        for (i in 0 until 5) {
            val xLeft = 0.06f + i * 0.065f
            list += RoiBox("BAN_B${i + 1}", TeamSide.Ban, i, xLeft, 0.03f, xLeft + 0.055f, 0.10f)
        }
        for (i in 0 until 5) {
            val xLeft = 0.61f + i * 0.065f
            list += RoiBox("BAN_R${i + 1}", TeamSide.Ban, i + 5, xLeft, 0.03f, xLeft + 0.055f, 0.10f)
        }
        return list
    }
}

class CalibrationRoiStore(context: Context) {
    private val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    fun loadBoxes(): List<RoiBox> {
        val raw = prefs.getString(KEY_ROIS, null) ?: return CalibrationRoiDefaults.defaultBoxes()
        return runCatching {
            val arr = JSONArray(raw)
            val loaded = (0 until arr.length()).map { idx ->
                val obj = arr.getJSONObject(idx)
                RoiBox(
                    key = obj.getString("key"),
                    team = TeamSide.valueOf(obj.getString("team")),
                    slotIndex = obj.getInt("slotIndex"),
                    left = obj.getDouble("left").toFloat(),
                    top = obj.getDouble("top").toFloat(),
                    right = obj.getDouble("right").toFloat(),
                    bottom = obj.getDouble("bottom").toFloat()
                ).clamped()
            }
            if (loaded.size == 20) loaded else CalibrationRoiDefaults.defaultBoxes()
        }.getOrElse { CalibrationRoiDefaults.defaultBoxes() }
    }

    fun saveBoxes(boxes: List<RoiBox>) {
        val arr = JSONArray()
        boxes.forEach { box ->
            val safe = box.clamped()
            arr.put(
                JSONObject().apply {
                    put("key", safe.key)
                    put("team", safe.team.name)
                    put("slotIndex", safe.slotIndex)
                    put("left", safe.left.toDouble())
                    put("top", safe.top.toDouble())
                    put("right", safe.right.toDouble())
                    put("bottom", safe.bottom.toDouble())
                }
            )
        }
        prefs.edit().putString(KEY_ROIS, arr.toString()).apply()
    }

    fun resetDefaults(): List<RoiBox> {
        val defaults = CalibrationRoiDefaults.defaultBoxes()
        saveBoxes(defaults)
        return defaults
    }

    companion object {
        private const val PREFS_NAME = "mlbb_roi_calibration_prefs"
        private const val KEY_ROIS = "calibrated_rois_v1"
    }
}
