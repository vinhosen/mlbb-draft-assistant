package com.mlbb.draft.data

import android.content.Context

object OverlayAppHolder {
    @Volatile
    private var prefsStore: OverlayPreferencesStore? = null

    @Volatile
    private var dataSource: DraftDataSource? = null

    fun preferencesStore(context: Context): OverlayPreferencesStore {
        return prefsStore ?: synchronized(this) {
            prefsStore ?: OverlayPreferencesStore(context.applicationContext).also { prefsStore = it }
        }
    }

    fun dataSource(): DraftDataSource {
        return dataSource ?: synchronized(this) {
            dataSource ?: MockDraftDataSource().also { dataSource = it }
        }
    }

    fun setDataSource(source: DraftDataSource) {
        synchronized(this) {
            dataSource = source
        }
    }
}
