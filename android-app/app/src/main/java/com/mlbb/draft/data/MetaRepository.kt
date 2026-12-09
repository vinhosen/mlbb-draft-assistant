package com.mlbb.draft.data

import android.content.Context
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.net.HttpURLConnection
import java.net.URL

object MetaJsonValidator {
    private val schemaRegex = Regex(""""schema_version"\s*:\s*"([^"]+)"""")
    private val patchRegex = Regex(""""patch_version"\s*:\s*"([^"]+)"""")
    private val heroesArrayRegex = Regex(""""heroes"\s*:\s*\[(.*)]""", RegexOption.DOT_MATCHES_ALL)

    fun isValidMetaJson(raw: String): Boolean {
        val trimmed = raw.trim()
        if (!trimmed.startsWith("{") || !trimmed.endsWith("}")) return false
        val schemaMatch = schemaRegex.find(trimmed)?.groupValues?.getOrNull(1)
        if (schemaMatch.isNullOrBlank()) return false
        val heroesBody = heroesArrayRegex.find(trimmed)?.groupValues?.getOrNull(1)?.trim() ?: return false
        return heroesBody.contains("{") && heroesBody.contains("}")
    }

    fun extractPatchVersion(raw: String): String {
        return patchRegex.find(raw)?.groupValues?.getOrNull(1)?.takeIf { it.isNotBlank() } ?: "unknown"
    }
}

class MetaRepository(private val context: Context) {
    private val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
    private val cachedFile = File(context.filesDir, "heroes_meta_cached.json")

    fun loadBestAvailableMetaJson(): String {
        if (cachedFile.exists()) {
            val cached = runCatching { cachedFile.readText(Charsets.UTF_8) }.getOrNull()
            if (cached != null && MetaJsonValidator.isValidMetaJson(cached)) {
                return cached
            }
        }
        return runCatching {
            context.assets.open("heroes_meta.json").bufferedReader(Charsets.UTF_8).use { it.readText() }
        }.getOrElse {
            FALLBACK_MINIMAL_META
        }
    }

    suspend fun syncOtaIfUpdated(): String? = withContext(Dispatchers.IO) {
        val etag = prefs.getString(KEY_ETAG, null)
        for (endpoint in OTA_ENDPOINTS) {
            val result = fetchFromEndpoint(endpoint, etag)
            if (result is OtaResult.Updated) {
                if (MetaJsonValidator.isValidMetaJson(result.body)) {
                    val temp = File(context.filesDir, "heroes_meta_cached.json.tmp")
                    temp.writeText(result.body, Charsets.UTF_8)
                    if (temp.renameTo(cachedFile)) {
                        result.etag?.let { newTag ->
                            prefs.edit().putString(KEY_ETAG, newTag).apply()
                        }
                        return@withContext result.body
                    }
                }
            } else if (result is OtaResult.NotModified) {
                return@withContext null
            }
        }
        null
    }

    private sealed interface OtaResult {
        data object NotModified : OtaResult
        data object Failed : OtaResult
        data class Updated(val body: String, val etag: String?) : OtaResult
    }

    private fun fetchFromEndpoint(urlString: String, etag: String?): OtaResult {
        return runCatching {
            val conn = (URL(urlString).openConnection() as HttpURLConnection).apply {
                connectTimeout = 8_000
                readTimeout = 10_000
                requestMethod = "GET"
                if (!etag.isNullOrBlank()) {
                    setRequestProperty("If-None-Match", etag)
                }
            }
            try {
                when (conn.responseCode) {
                    HttpURLConnection.HTTP_NOT_MODIFIED -> OtaResult.NotModified
                    HttpURLConnection.HTTP_OK -> {
                        val body = conn.inputStream.bufferedReader(Charsets.UTF_8).use { it.readText() }
                        val nextTag = conn.getHeaderField("ETag")
                        OtaResult.Updated(body, nextTag)
                    }
                    else -> OtaResult.Failed
                }
            } finally {
                conn.disconnect()
            }
        }.getOrDefault(OtaResult.Failed)
    }

    companion object {
        private const val PREFS_NAME = "mlbb_meta_ota_prefs"
        private const val KEY_ETAG = "heroes_meta_etag"
        private val OTA_ENDPOINTS = listOf(
            "https://vinhosen.github.io/mlbb-draft-assistant/data/heroes_meta.json",
            "https://raw.githubusercontent.com/vinhosen/mlbb-draft-assistant/main/data/heroes_meta.json"
        )
        private const val FALLBACK_MINIMAL_META = """
            {
              "schema_version": "1.2.0",
              "updated_at": "2026-12-09T04:00:00Z",
              "patch_version": "1.9.32",
              "rank_tier": "mythic_plus",
              "heroes": [
                {
                  "id": 102,
                  "name": "Khufra",
                  "aliases": ["khufra", "kufra"],
                  "roles": ["Tank"],
                  "lanes": ["Roam"],
                  "damage_type": "Physical",
                  "power_spike": "Mid",
                  "stats": { "win_rate": 0.528, "pick_rate": 0.041, "ban_rate": 0.089 },
                  "counters": [],
                  "countered_by": [],
                  "synergies": [],
                  "mechanic_tags": ["anti_dash", "frontline_tank"]
                }
              ]
            }
        """
    }
}
