package com.mlbb.draft

data class EngineBridgeSnapshot(
    val version: String,
    val active: Boolean,
    val slotsFilled: Int,
    val nativeLoaded: Boolean,
    val errorDetail: String? = null
)

object EngineBridgeInfo {
    fun formatVersionLine(snapshot: EngineBridgeSnapshot): String {
        return "Engine Version: ${snapshot.version}"
    }

    fun formatStatusLine(snapshot: EngineBridgeSnapshot): String {
        return "Slots Filled: ${snapshot.slotsFilled} / Active: ${snapshot.active}"
    }
}
