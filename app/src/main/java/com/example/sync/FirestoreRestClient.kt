package com.example.sync

import android.content.Context
import android.util.Base64
import android.util.Log
import com.example.R
import com.google.firebase.FirebaseOptions
import com.google.firebase.firestore.Blob
import com.google.firebase.firestore.FieldValue
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.Dns
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONArray
import org.json.JSONObject
import java.net.Inet4Address
import java.net.InetAddress
import java.net.URLEncoder
import java.text.SimpleDateFormat
import java.util.Locale
import java.util.TimeZone
import java.util.concurrent.TimeUnit

sealed class RestGetResult {
    data class Exists(
        val fields: Map<String, Any?>,
        val serverTimeMs: Long
    ) : RestGetResult()

    data object NotFound : RestGetResult()
    data class Error(val code: Int, val message: String) : RestGetResult()
}

data class RestWriteResult(
    val success: Boolean,
    val serverTimeMs: Long = 0L,
    val httpCode: Int = 0,
    val errorMessage: String? = null
)

/**
 * Lightweight HTTPS REST fallback client for Cloud Firestore v1 API.
 *
 * Uses OkHttp with IPv4-prioritized DNS so Android devices on dual-stack carrier NAT (Jio/Airtel),
 * restrictive Wi-Fi, proxies, or emulators where gRPC HTTP/2 channels stall/timeout can still
 * create rooms, join rooms, sync playback, and stream audio chunks in ~200-400ms.
 */
class FirestoreRestClient(context: Context) {

    companion object {
        private const val TAG = "FirestoreRest"
        private val JSON_MEDIA_TYPE = "application/json; charset=utf-8".toMediaType()
    }

    private val appContext = context.applicationContext

    private val projectId: String
    private val databaseId: String
    private val apiKey: String

    init {
        val options = try {
            FirebaseOptions.fromResource(appContext)
        } catch (_: Throwable) {
            null
        }
        projectId = options?.projectId?.takeIf { it.isNotBlank() } ?: "gen-lang-client-0227299629"
        apiKey = options?.apiKey?.takeIf { it.isNotBlank() } ?: ""
        databaseId = try {
            appContext.getString(R.string.firestore_database_id).trim().ifEmpty { "(default)" }
        } catch (_: Throwable) {
            "(default)"
        }
    }

    private val ipv4FirstDns = object : Dns {
        override fun lookup(hostname: String): List<InetAddress> {
            val all = Dns.SYSTEM.lookup(hostname)
            val v4 = all.filterIsInstance<Inet4Address>()
            val rest = all.filter { it !is Inet4Address }
            return if (v4.isNotEmpty()) v4 + rest else all
        }
    }

    private val httpClient: OkHttpClient = OkHttpClient.Builder()
        .dns(ipv4FirstDns)
        .connectTimeout(6, TimeUnit.SECONDS)
        .readTimeout(8, TimeUnit.SECONDS)
        .writeTimeout(8, TimeUnit.SECONDS)
        .retryOnConnectionFailure(true)
        .build()

    private fun documentsBaseUrl(): String {
        val encodedDb = URLEncoder.encode(databaseId, "UTF-8")
        return "https://firestore.googleapis.com/v1/projects/$projectId/databases/$encodedDb/documents"
    }

    private fun appendKeyQuery(url: String, hasExistingQuery: Boolean): String {
        if (apiKey.isBlank()) return url
        val sep = if (hasExistingQuery) "&" else "?"
        return "$url${sep}key=${URLEncoder.encode(apiKey, "UTF-8")}"
    }

    suspend fun patchDocument(
        docPath: String,
        fields: Map<String, Any?>,
        updateMaskFields: Collection<String>? = null
    ): RestWriteResult = withContext(Dispatchers.IO) {
        try {
            val urlBuilder = StringBuilder("${documentsBaseUrl()}/$docPath")
            var hasQuery = false
            if (!updateMaskFields.isNullOrEmpty()) {
                for (field in updateMaskFields) {
                    urlBuilder.append(if (hasQuery) "&" else "?")
                    urlBuilder.append("updateMask.fieldPaths=").append(URLEncoder.encode(field, "UTF-8"))
                    hasQuery = true
                }
            }
            val finalUrl = appendKeyQuery(urlBuilder.toString(), hasQuery)
            val jsonBody = JSONObject().apply {
                put("fields", encodeFieldsMap(fields))
            }.toString()

            val request = Request.Builder()
                .url(finalUrl)
                .patch(jsonBody.toRequestBody(JSON_MEDIA_TYPE))
                .build()

            httpClient.newCall(request).execute().use { response ->
                val raw = response.body?.string().orEmpty()
                if (response.isSuccessful) {
                    val serverTime = parseUpdateTimeMs(raw)
                    RestWriteResult(success = true, serverTimeMs = serverTime, httpCode = response.code)
                } else {
                    val errMsg = extractErrorMessage(raw, "HTTP ${response.code}")
                    Log.w(TAG, "REST patch $docPath failed (${response.code}): $errMsg")
                    RestWriteResult(success = false, httpCode = response.code, errorMessage = errMsg)
                }
            }
        } catch (t: Throwable) {
            Log.w(TAG, "REST patch $docPath exception: ${t.message}")
            RestWriteResult(success = false, errorMessage = t.localizedMessage ?: "Network request failed")
        }
    }

    suspend fun getDocument(docPath: String): RestGetResult = withContext(Dispatchers.IO) {
        try {
            val url = appendKeyQuery("${documentsBaseUrl()}/$docPath", hasExistingQuery = false)
            val request = Request.Builder()
                .url(url)
                .get()
                .build()

            httpClient.newCall(request).execute().use { response ->
                val raw = response.body?.string().orEmpty()
                when {
                    response.isSuccessful -> {
                        val root = JSONObject(raw)
                        val fieldsJson = root.optJSONObject("fields") ?: JSONObject()
                        val parsed = decodeFieldsMap(fieldsJson)
                        val serverTime = parseIsoTimestampMs(root.optString("updateTime", ""))
                        RestGetResult.Exists(parsed, serverTime)
                    }
                    response.code == 404 -> RestGetResult.NotFound
                    else -> {
                        val errMsg = extractErrorMessage(raw, "HTTP ${response.code}")
                        Log.w(TAG, "REST get $docPath failed (${response.code}): $errMsg")
                        RestGetResult.Error(response.code, errMsg)
                    }
                }
            }
        } catch (t: Throwable) {
            Log.w(TAG, "REST get $docPath exception: ${t.message}")
            RestGetResult.Error(-1, t.localizedMessage ?: "Network request failed")
        }
    }

    suspend fun deleteDocument(docPath: String): Boolean = withContext(Dispatchers.IO) {
        try {
            val url = appendKeyQuery("${documentsBaseUrl()}/$docPath", hasExistingQuery = false)
            val request = Request.Builder()
                .url(url)
                .delete()
                .build()
            httpClient.newCall(request).execute().use { it.isSuccessful || it.code == 404 }
        } catch (t: Throwable) {
            Log.w(TAG, "REST delete $docPath exception: ${t.message}")
            false
        }
    }

    suspend fun incrementDocumentField(docPath: String, fieldName: String, delta: Long): Boolean =
        withContext(Dispatchers.IO) {
            try {
                val url = appendKeyQuery("${documentsBaseUrl()}:commit", hasExistingQuery = false)
                val fullDocName = "projects/$projectId/databases/$databaseId/documents/$docPath"
                val fieldTransform = JSONObject().apply {
                    put("fieldPath", fieldName)
                    put("increment", JSONObject().apply { put("integerValue", delta.toString()) })
                }
                val writeObj = JSONObject().apply {
                    put("transform", JSONObject().apply {
                        put("document", fullDocName)
                        put("fieldTransforms", JSONArray().put(fieldTransform))
                    })
                }
                val body = JSONObject().apply {
                    put("writes", JSONArray().put(writeObj))
                }.toString()

                val request = Request.Builder()
                    .url(url)
                    .post(body.toRequestBody(JSON_MEDIA_TYPE))
                    .build()

                httpClient.newCall(request).execute().use { it.isSuccessful }
            } catch (t: Throwable) {
                Log.w(TAG, "REST increment failed: ${t.message}")
                false
            }
        }

    suspend fun upsertChunk(
        roomPin: String,
        chunkDocId: String,
        songTitle: String,
        trackSeq: Long,
        chunkIndex: Int,
        totalChunks: Int,
        bytes: ByteArray
    ): Boolean {
        val fields = mapOf(
            "songTitle" to songTitle,
            "trackSeq" to trackSeq,
            "chunkIndex" to chunkIndex,
            "totalChunks" to totalChunks,
            "data" to bytes
        )
        return patchDocument("party_rooms/$roomPin/chunks/$chunkDocId", fields).success
    }

    suspend fun getChunkBytes(roomPin: String, chunkDocId: String): ByteArray? {
        return when (val res = getDocument("party_rooms/$roomPin/chunks/$chunkDocId")) {
            is RestGetResult.Exists -> res.fields["data"] as? ByteArray
            else -> null
        }
    }

    suspend fun calibrateClockViaRest(roomPin: String, deviceId: String): Pair<Long, Long>? {
        val t0 = android.os.SystemClock.elapsedRealtime()
        val res = patchDocument(
            docPath = "party_rooms/$roomPin/chunks/clock_$deviceId",
            fields = mapOf("deviceId" to deviceId)
        )
        val t1 = android.os.SystemClock.elapsedRealtime()
        if (!res.success || res.serverTimeMs <= 0L) return null
        val rtt = (t1 - t0).coerceIn(10L, 4000L)
        return res.serverTimeMs to rtt
    }

    private fun encodeFieldsMap(fields: Map<String, Any?>): JSONObject {
        val out = JSONObject()
        for ((k, v) in fields) {
            if (v is FieldValue) continue // FieldValue sentinels aren't serialized as raw REST values
            encodeValue(v)?.let { out.put(k, it) }
        }
        return out
    }

    private fun encodeValue(value: Any?): JSONObject? {
        return when (value) {
            null -> JSONObject().apply { put("nullValue", JSONObject.NULL) }
            is Boolean -> JSONObject().apply { put("booleanValue", value) }
            is Int -> JSONObject().apply { put("integerValue", value.toString()) }
            is Long -> JSONObject().apply { put("integerValue", value.toString()) }
            is Float -> JSONObject().apply { put("doubleValue", value.toDouble()) }
            is Double -> JSONObject().apply { put("doubleValue", value) }
            is String -> JSONObject().apply { put("stringValue", value) }
            is ByteArray -> JSONObject().apply {
                put("bytesValue", Base64.encodeToString(value, Base64.NO_WRAP))
            }
            is Blob -> JSONObject().apply {
                put("bytesValue", Base64.encodeToString(value.toBytes(), Base64.NO_WRAP))
            }
            else -> JSONObject().apply { put("stringValue", value.toString()) }
        }
    }

    private fun decodeFieldsMap(fieldsJson: JSONObject): Map<String, Any?> {
        val map = HashMap<String, Any?>()
        val keys = fieldsJson.keys()
        while (keys.hasNext()) {
            val key = keys.next()
            val obj = fieldsJson.optJSONObject(key) ?: continue
            map[key] = decodeValue(obj)
        }
        return map
    }

    private fun decodeValue(obj: JSONObject): Any? {
        return when {
            obj.has("stringValue") -> obj.optString("stringValue", "")
            obj.has("booleanValue") -> obj.optBoolean("booleanValue", false)
            obj.has("integerValue") -> obj.optString("integerValue", "0").toLongOrNull() ?: 0L
            obj.has("doubleValue") -> obj.optDouble("doubleValue", 0.0)
            obj.has("bytesValue") -> {
                val b64 = obj.optString("bytesValue", "")
                if (b64.isNotEmpty()) Base64.decode(b64, Base64.DEFAULT) else ByteArray(0)
            }
            obj.has("timestampValue") -> parseIsoTimestampMs(obj.optString("timestampValue", ""))
            else -> null
        }
    }

    private fun parseUpdateTimeMs(rawJson: String): Long {
        return try {
            val iso = JSONObject(rawJson).optString("updateTime", "")
            parseIsoTimestampMs(iso)
        } catch (_: Throwable) {
            0L
        }
    }

    internal fun parseIsoTimestampMs(iso: String): Long {
        if (iso.isBlank()) return 0L
        return try {
            // Format: 2026-11-15T12:35:56.462018Z
            val clean = iso.trim().removeSuffix("Z")
            val dotIdx = clean.indexOf('.')
            val basePart = if (dotIdx >= 0) clean.substring(0, dotIdx) else clean
            val fracMs = if (dotIdx >= 0 && dotIdx + 1 < clean.length) {
                val frac = clean.substring(dotIdx + 1).padEnd(3, '0').take(3)
                frac.toLongOrNull() ?: 0L
            } else 0L

            val sdf = SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ss", Locale.US).apply {
                timeZone = TimeZone.getTimeZone("UTC")
            }
            val baseMs = sdf.parse(basePart)?.time ?: 0L
            baseMs + fracMs
        } catch (_: Throwable) {
            0L
        }
    }

    private fun extractErrorMessage(rawJson: String, fallback: String): String {
        return try {
            JSONObject(rawJson).optJSONObject("error")?.optString("message")?.takeIf { it.isNotBlank() } ?: fallback
        } catch (_: Throwable) {
            fallback
        }
    }
}
