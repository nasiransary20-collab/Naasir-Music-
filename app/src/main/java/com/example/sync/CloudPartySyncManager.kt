package com.example.sync

import android.app.Activity
import android.content.Context
import android.net.ConnectivityManager
import android.net.NetworkCapabilities
import android.net.Uri
import android.os.SystemClock
import android.util.Log
import androidx.credentials.CredentialManager
import androidx.credentials.CustomCredential
import androidx.credentials.GetCredentialRequest
import androidx.credentials.exceptions.GetCredentialException
import com.example.R
import com.example.audio.AudioPlayerManager
import com.example.model.Song
import com.google.android.libraries.identity.googleid.GetGoogleIdOption
import com.google.android.libraries.identity.googleid.GoogleIdTokenCredential
import com.google.firebase.FirebaseApp
import com.google.firebase.FirebaseOptions
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.FirebaseUser
import com.google.firebase.auth.GoogleAuthProvider
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreSettings
import com.google.firebase.firestore.ListenerRegistration
import com.google.firebase.firestore.MemoryCacheSettings
import com.google.firebase.firestore.Source
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.tasks.await
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeoutOrNull
import java.net.InetSocketAddress
import java.net.Socket
import java.util.UUID
import kotlin.math.abs

data class CloudPartyState(
    val isHostingCloud: Boolean = false,
    val isJoinedCloud: Boolean = false,
    val activeRoomPin: String = "",
    val activeListeners: Int = 1,
    val syncedTitle: String = "",
    val syncedArtist: String = "",
    val syncedDurationMs: Long = 0L,
    val syncedPositionMs: Long = 0L,
    val isHostPlaying: Boolean = false,
    val statusMessage: String = "Ready",
    val hostName: String = "",
    val transportMode: String = "Cloud HD",
    val estimatedLatencyMs: Long = 0L,
    val isBufferingAudio: Boolean = false,
    val bufferingProgress: Float = 0f,
    val syncQualityLabel: String = "Standby",
    val errorMessage: String? = null,
    val isSignedIn: Boolean = false,
    val userEmail: String? = null,
    val userName: String? = null
)

/**
 * Cross-Network Cloud Party Sync Engine for Listen Together.
 *
 * Works seamlessly across ANY network (Wi-Fi <-> 4G/5G, different routers, different cities):
 * - Automatically probes if Host & Guest are genuinely reachable over LAN Direct (same router, no AP isolation).
 * - Otherwise seamlessly uses CloudAudioRelay's priority chunked stream + local loopback HTTP range proxy
 *   so Guest hears Host's exact audio within ~1-2 seconds with zero full-file wait or OOM.
 * - Calibrates both devices against Firestore ServerTimestamp + monotonic elapsedRealtime() so phone clock skew
 *   never breaks synchronization, backed by a 250ms Guest PLL drift controller.
 */
class CloudPartySyncManager private constructor(private val context: Context) {

    companion object {
        private const val TAG = "CloudPartySync"
        private const val COLLECTION_ROOMS = "party_rooms"

        @Volatile
        private var INSTANCE: CloudPartySyncManager? = null

        fun getInstance(context: Context): CloudPartySyncManager {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: CloudPartySyncManager(context.applicationContext).also { INSTANCE = it }
            }
        }
    }

    private val scope = CoroutineScope(Dispatchers.IO + SupervisorJob())
    private val restClient = FirestoreRestClient(context)
    @Volatile
    private var preferRestTransport: Boolean = false
    private val audioRelay = CloudAudioRelay(context, restClient) { preferRestTransport }

    private fun isNetworkConnected(): Boolean {
        return try {
            val cm = context.getSystemService(Context.CONNECTIVITY_SERVICE) as? ConnectivityManager ?: return true
            val net = cm.activeNetwork ?: return false
            val caps = cm.getNetworkCapabilities(net) ?: return false
            caps.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET)
        } catch (_: Throwable) {
            true
        }
    }

    private fun ensureFirebase(context: Context): FirebaseApp? {
        return try {
            val apps = FirebaseApp.getApps(context)
            if (apps.isNotEmpty()) {
                apps[0]
            } else {
                val options = try {
                    FirebaseOptions.fromResource(context)
                } catch (_: Throwable) {
                    null
                } ?: FirebaseOptions.Builder()
                    .setApplicationId("1:616018747202:android:f9345d57af2eb303deb2db")
                    .setApiKey("AIzaSyBTDHf_T9ia5y22U5ClVSoHtDh_5kQN2nY")
                    .setProjectId("gen-lang-client-0227299629")
                    .setGcmSenderId("616018747202")
                    .setStorageBucket("gen-lang-client-0227299629.firebasestorage.app")
                    .build()

                FirebaseApp.initializeApp(context, options)
            }
        } catch (t: Throwable) {
            Log.w(TAG, "Firebase initialization fallback check: ${t.message}")
            try {
                FirebaseApp.getInstance()
            } catch (_: Throwable) {
                null
            }
        }
    }

    @Volatile
    private var configuredFirestore: FirebaseFirestore? = null

    private fun getSafeFirestore(): FirebaseFirestore? {
        configuredFirestore?.let { return it }

        val app = ensureFirebase(context) ?: try {
            FirebaseApp.getInstance()
        } catch (_: Throwable) {
            null
        }

        val databaseId = try {
            context.getString(R.string.firestore_database_id).trim()
        } catch (_: Throwable) {
            ""
        }

        val instance = try {
            when {
                app != null && databaseId.isNotEmpty() -> FirebaseFirestore.getInstance(app, databaseId)
                app != null -> FirebaseFirestore.getInstance(app)
                else -> FirebaseFirestore.getInstance()
            }
        } catch (t: Throwable) {
            Log.w(TAG, "Primary FirebaseFirestore lookup failed: ${t.message}")
            try {
                if (app != null) FirebaseFirestore.getInstance(app) else FirebaseFirestore.getInstance()
            } catch (t2: Throwable) {
                Log.e(TAG, "All FirebaseFirestore instances failed: ${t2.message}", t2)
                null
            }
        }

        if (instance != null) {
            try {
                instance.firestoreSettings = FirebaseFirestoreSettings.Builder()
                    .setLocalCacheSettings(MemoryCacheSettings.newBuilder().build())
                    .build()
            } catch (_: Throwable) {
                // Already configured or active; safe to ignore
            }
            configuredFirestore = instance
        }
        return instance
    }

    private fun getOrCreateDeviceId(): String {
        val prefs = context.getSharedPreferences("cloud_party_prefs", Context.MODE_PRIVATE)
        var id = prefs.getString("device_id", null)
        if (id.isNullOrEmpty()) {
            id = "device_" + UUID.randomUUID().toString().take(8)
            prefs.edit().putString("device_id", id).apply()
        }
        return id
    }

    private val _cloudState = MutableStateFlow(CloudPartyState())
    val cloudState: StateFlow<CloudPartyState> = _cloudState.asStateFlow()

    private var roomListenerRegistration: ListenerRegistration? = null
    private var hostHeartbeatJob: Job? = null
    private var guestSyncLoopJob: Job? = null
    private var guestRestPollJob: Job? = null
    private var lanProbeJob: Job? = null
    private var lastSnapshotDoc: DocumentSnapshot? = null
    @Volatile
    private var lastRoomStateData: RoomStateData? = null
    @Volatile
    private var lastRealtimeSnapshotMs: Long = 0L

    @Volatile
    private var activeRoomPin: String? = null
    @Volatile
    private var isHostMode: Boolean = false
    @Volatile
    private var lastHandledActionTimestamp: Long = 0L
    @Volatile
    private var hostActionSequence: Long = 0L
    @Volatile
    private var hostTrackSequence: Long = 0L
    @Volatile
    private var lastUploadedSongKey: String = ""
    @Volatile
    private var lastHandledSeq: Long = 0L

    // Server clock calibration (Firestore server time - SystemClock.elapsedRealtime())
    @Volatile
    private var serverClockOffsetMs: Long = 0L
    @Volatile
    private var isClockCalibrated: Boolean = false

    // Extrapolation anchor from host updates
    @Volatile
    private var anchorHostPosMs: Long = 0L
    @Volatile
    private var anchorHostServerTimeMs: Long = 0L
    @Volatile
    private var anchorDurationMs: Long = 0L
    @Volatile
    private var anchorIsPlaying: Boolean = false

    // LAN Direct reachability probe cache (hostIp:port -> reachable)
    @Volatile
    private var probedEndpoint: String = ""
    @Volatile
    private var probedLanReachable: Boolean = false
    @Volatile
    private var lanFailedForTrackTitle: String = ""

    init {
        try {
            getSafeAuth()?.addAuthStateListener { firebaseAuth ->
                val user = firebaseAuth.currentUser
                _cloudState.update {
                    it.copy(
                        isSignedIn = user != null,
                        userEmail = user?.email,
                        userName = user?.displayName
                    )
                }
            }
        } catch (t: Throwable) {
            Log.w(TAG, "Failed auth state listener init: ${t.message}")
        }
    }

    private fun getSafeAuth(): FirebaseAuth? {
        return try {
            val app = ensureFirebase(context)
            if (app != null) FirebaseAuth.getInstance(app) else FirebaseAuth.getInstance()
        } catch (t: Throwable) {
            Log.w(TAG, "FirebaseAuth unavailable: ${t.message}")
            null
        }
    }

    fun getCurrentUser(): FirebaseUser? = try {
        getSafeAuth()?.currentUser
    } catch (_: Throwable) {
        null
    }

    private fun currentEstimatedServerTimeMs(): Long? {
        return if (isClockCalibrated) SystemClock.elapsedRealtime() + serverClockOffsetMs else null
    }

    private suspend fun calibrateServerClock(firestore: FirebaseFirestore?, roomPin: String) {
        try {
            val deviceId = getOrCreateDeviceId()
            if (!preferRestTransport && firestore != null) {
                val clockDoc = firestore.collection(COLLECTION_ROOMS)
                    .document(roomPin)
                    .collection("chunks")
                    .document("clock_$deviceId")

                val t0 = SystemClock.elapsedRealtime()
                val ok = withTimeoutOrNull(3000L) {
                    clockDoc.set(
                        mapOf(
                            "ts" to FieldValue.serverTimestamp(),
                            "deviceId" to deviceId
                        )
                    ).await()
                    true
                } == true
                if (ok) {
                    val snap = withTimeoutOrNull(3000L) {
                        clockDoc.get(Source.SERVER).await()
                    }
                    val t1 = SystemClock.elapsedRealtime()
                    val serverTs = snap?.getTimestamp("ts")?.toDate()?.time
                    if (serverTs != null) {
                        val rtt = (t1 - t0).coerceIn(10L, 4000L)
                        serverClockOffsetMs = (serverTs + (rtt / 2L)) - t1
                        isClockCalibrated = true
                        _cloudState.update { it.copy(estimatedLatencyMs = (rtt / 2L).coerceAtLeast(1L)) }
                        Log.i(TAG, "SDK server clock calibrated: rtt=${rtt}ms, offset=${serverClockOffsetMs}ms")
                        return
                    }
                }
            }

            // REST fallback clock calibration (~200ms)
            val restCal = restClient.calibrateClockViaRest(roomPin, deviceId) ?: return
            val (serverTs, rtt) = restCal
            val t1Now = SystemClock.elapsedRealtime()
            serverClockOffsetMs = (serverTs + (rtt / 2L)) - t1Now
            isClockCalibrated = true
            _cloudState.update { it.copy(estimatedLatencyMs = (rtt / 2L).coerceAtLeast(1L)) }
            Log.i(TAG, "REST server clock calibrated: rtt=${rtt}ms, offset=${serverClockOffsetMs}ms")
        } catch (t: Throwable) {
            Log.w(TAG, "Clock calibration skipped: ${t.message}")
        }
    }

    /**
     * Start hosting a Cloud Party Room over the Internet (Any Wi-Fi / 4G / 5G / City)
     */
    fun startCloudHosting(
        roomPin: String? = null,
        currentSong: Song?,
        onComplete: ((Boolean, String) -> Unit)? = null
    ) {
        leaveOrStopSession()

        val generatedPin = if (!roomPin.isNullOrBlank()) {
            roomPin.trim()
        } else {
            String.format("%06d", (100000..999999).random())
        }

        isHostMode = true
        activeRoomPin = generatedPin
        hostTrackSequence = System.currentTimeMillis()
        lastUploadedSongKey = ""

        val user = getSafeAuth()?.currentUser
        val hostUid = (user?.uid ?: getOrCreateDeviceId()).take(80)
        val hostName = (user?.displayName?.takeIf { it.isNotBlank() } ?: "Music Host").take(80)

        val playerMgr = AudioPlayerManager.getInstance(context)
        val activeSong = currentSong ?: playerMgr.state.value.currentSong
        val isPlaying = playerMgr.state.value.isPlaying
        val positionMs = playerMgr.state.value.currentPositionMs.coerceAtLeast(0L)
        val durationMs = (activeSong?.durationMs?.takeIf { it > 0L } ?: playerMgr.state.value.durationMs).coerceAtLeast(0L)

        val now = System.currentTimeMillis()
        lastHandledActionTimestamp = now
        hostActionSequence = 1L

        val safeTitle = (activeSong?.title ?: "").take(180)
        val safeArtist = (activeSong?.artist ?: "").take(180)

        val hostIp = ListenTogetherSyncManager.getInstance(context).getDeviceLocalIp()
        val roomData = hashMapOf<String, Any>(
            "roomPin" to generatedPin,
            "hostUid" to hostUid,
            "hostName" to hostName,
            "hostIp" to hostIp,
            "hostPort" to ListenTogetherSyncManager.DEFAULT_HTTP_PORT,
            "songTitle" to safeTitle,
            "artist" to safeArtist,
            "durationMs" to durationMs.toInt(),
            "positionMs" to positionMs.toInt(),
            "isPlaying" to isPlaying,
            "action" to "INIT",
            "actionSender" to hostUid,
            "actionPositionMs" to positionMs.toInt(),
            "actionTimestamp" to now,
            "sentTimestamp" to now,
            "seq" to hostActionSequence,
            "activeListeners" to 1,
            "createdAt" to FieldValue.serverTimestamp(),
            "updatedAt" to FieldValue.serverTimestamp()
        )

        scope.launch {
            if (!isNetworkConnected()) {
                isHostMode = false
                activeRoomPin = null
                withContext(Dispatchers.Main) {
                    _cloudState.update {
                        it.copy(
                            isHostingCloud = false,
                            activeRoomPin = "",
                            errorMessage = "Internet is off. Turn on Wi-Fi or Mobile Data, or use Offline Mode."
                        )
                    }
                    onComplete?.invoke(false, "Internet is off. Turn on Wi-Fi / Mobile Data or use Offline Mode.")
                }
                return@launch
            }

            try {
                val firestore = getSafeFirestore()
                try { firestore?.enableNetwork() } catch (_: Throwable) {}

                var sdkSuccess = false
                var sdkError: String? = null
                if (!preferRestTransport && firestore != null) {
                    val res = withTimeoutOrNull(3200L) {
                        try {
                            firestore.collection(COLLECTION_ROOMS).document(generatedPin).set(roomData).await()
                            true
                        } catch (t: Throwable) {
                            sdkError = t.localizedMessage
                            Log.w(TAG, "SDK create room error, falling back to REST: ${t.message}")
                            false
                        }
                    }
                    sdkSuccess = (res == true)
                    if (!sdkSuccess) {
                        preferRestTransport = true
                    }
                }

                var writeSuccess = sdkSuccess
                var restErrMsg: String? = null
                if (!writeSuccess) {
                    val restRes = restClient.patchDocument("$COLLECTION_ROOMS/$generatedPin", roomData)
                    writeSuccess = restRes.success
                    restErrMsg = restRes.errorMessage
                    if (!writeSuccess) {
                        delay(400L)
                        val retryRes = restClient.patchDocument("$COLLECTION_ROOMS/$generatedPin", roomData)
                        writeSuccess = retryRes.success
                        restErrMsg = retryRes.errorMessage ?: restErrMsg
                    }
                }

                if (!writeSuccess) {
                    isHostMode = false
                    activeRoomPin = null
                    val detail = restErrMsg ?: sdkError
                    val msg = if (!detail.isNullOrBlank()) {
                        "Unable to reach Cloud server ($detail). Check internet or use Offline Mode."
                    } else {
                        "Connection timed out. Please check your internet or use Offline Mode."
                    }
                    withContext(Dispatchers.Main) {
                        _cloudState.update {
                            it.copy(
                                isHostingCloud = false,
                                activeRoomPin = "",
                                errorMessage = msg
                            )
                        }
                        onComplete?.invoke(false, msg)
                    }
                    return@launch
                }

                withContext(Dispatchers.Main) {
                    _cloudState.update {
                        it.copy(
                            isHostingCloud = true,
                            isJoinedCloud = false,
                            activeRoomPin = generatedPin,
                            activeListeners = 1,
                            hostName = hostName,
                            syncedTitle = safeTitle,
                            syncedArtist = safeArtist,
                            syncedDurationMs = durationMs,
                            syncedPositionMs = positionMs,
                            isHostPlaying = isPlaying,
                            transportMode = if (preferRestTransport) "Cloud Relay" else "Cloud HD + LAN Hybrid",
                            syncQualityLabel = "Room Live",
                            errorMessage = null,
                            statusMessage = "Room Active: $generatedPin"
                        )
                    }
                    onComplete?.invoke(true, generatedPin)
                }

                attachHostListener(generatedPin)
                startHostHeartbeat(generatedPin)

                // Calibrate host clock right away without blocking room creation UX
                launch { calibrateServerClock(firestore, generatedPin) }

                try {
                    ListenTogetherSyncManager.getInstance(context).startHosting(activeSong, generatedPin)
                    if (activeSong != null) {
                        ListenTogetherSyncManager.getInstance(context)
                            .notifySongChanged(activeSong, isPlaying, positionMs)
                    }
                } catch (_: Throwable) {}

                if (activeSong != null) {
                    uploadSongToCloud(firestore, generatedPin, activeSong, positionMs)
                }
                Log.i(TAG, "Created Cloud Room $generatedPin (restFallback=$preferRestTransport)")
            } catch (t: Throwable) {
                Log.e(TAG, "Failed to create cloud party: ${t.message}", t)
                isHostMode = false
                activeRoomPin = null
                withContext(Dispatchers.Main) {
                    val msg = t.localizedMessage ?: "Failed to create room. Please try again."
                    _cloudState.update {
                        it.copy(
                            isHostingCloud = false,
                            activeRoomPin = "",
                            errorMessage = msg
                        )
                    }
                    onComplete?.invoke(false, msg)
                }
            }
        }
    }

    private fun startHostHeartbeat(roomPin: String) {
        hostHeartbeatJob?.cancel()
        hostHeartbeatJob = scope.launch {
            while (isActive && isHostMode && activeRoomPin == roomPin) {
                val playerMgr = AudioPlayerManager.getInstance(context)
                val pState = playerMgr.state.value
                val playing = pState.isPlaying
                val pos = pState.currentPositionMs
                val dur = pState.durationMs

                if (pState.currentSong != null) {
                    sendHostRoomUpdate(
                        roomPin = roomPin,
                        isPlaying = playing,
                        positionMs = pos,
                        durationMs = dur,
                        action = "PROGRESS",
                        includeHostClock = true
                    )
                }
                delay(if (playing) 750L else 2500L)
            }
        }
    }

    private fun attachHostListener(roomPin: String) {
        roomListenerRegistration?.remove()
        val firestore = getSafeFirestore() ?: return

        roomListenerRegistration = firestore.collection(COLLECTION_ROOMS).document(roomPin)
            .addSnapshotListener { snapshot, error ->
                if (error != null) {
                    Log.w(TAG, "Host listener error: ${error.message}")
                    return@addSnapshotListener
                }
                if (snapshot != null && snapshot.exists()) {
                    val listeners = snapshot.getLong("activeListeners")?.toInt() ?: 1
                    _cloudState.update { it.copy(activeListeners = listeners.coerceAtLeast(1)) }
                }
            }
    }

    /**
     * Join an existing Cloud Party Room using a 6-digit OTP code (Any Wi-Fi / 4G / 5G / City)
     */
    fun joinCloudParty(roomPin: String, onComplete: (Boolean, String) -> Unit) {
        val cleanPin = roomPin.trim().filter { it.isDigit() }
        if (cleanPin.length < 4) {
            onComplete(false, "Please enter a valid 6-digit OTP code")
            return
        }

        AudioPlayerManager.getInstance(context).clearLoadedSongForParty()
        leaveOrStopSession()

        isHostMode = false
        activeRoomPin = cleanPin
        lanFailedForTrackTitle = ""
        probedEndpoint = ""
        probedLanReachable = false

        // Register stream error callback for automatic LAN -> Cloud Relay failover
        AudioPlayerManager.getInstance(context).onPartyStreamError = { failedSong ->
            if (!isHostMode && activeRoomPin == cleanPin && failedSong.uri.scheme == "http" && failedSong.uri.host != "127.0.0.1") {
                Log.w(TAG, "LAN stream failed for '${failedSong.title}'; failing over to Cloud Audio Relay")
                lanFailedForTrackTitle = failedSong.title
                probedLanReachable = false
                lastRoomStateData?.let { latest ->
                    scope.launch {
                        processRoomData(cleanPin, latest, forceAudioReload = true)
                    }
                }
            }
        }

        _cloudState.update {
            it.copy(
                isJoinedCloud = false,
                isHostingCloud = false,
                activeRoomPin = cleanPin,
                syncQualityLabel = "Connecting...",
                errorMessage = null,
                statusMessage = "Connecting to room $cleanPin..."
            )
        }

        scope.launch {
            if (!isNetworkConnected()) {
                withContext(Dispatchers.Main) {
                    leaveOrStopSession()
                    val msg = "Internet is off. Turn on Wi-Fi / Mobile Data or use Offline Mode."
                    _cloudState.update { it.copy(errorMessage = msg) }
                    onComplete(false, msg)
                }
                return@launch
            }

            try {
                val firestore = getSafeFirestore()
                try { firestore?.enableNetwork() } catch (_: Throwable) {}
                val docRef = firestore?.collection(COLLECTION_ROOMS)?.document(cleanPin)

                var roomState: RoomStateData? = null
                var roomDefinitelyMissing = false
                var sdkError: String? = null

                if (!preferRestTransport && docRef != null) {
                    val snap = withTimeoutOrNull(3200L) {
                        try {
                            docRef.get(Source.SERVER).await()
                        } catch (t: Throwable) {
                            sdkError = t.localizedMessage
                            null
                        }
                    }
                    if (snap != null) {
                        if (snap.exists()) {
                            lastSnapshotDoc = snap
                            lastRealtimeSnapshotMs = SystemClock.elapsedRealtime()
                            roomState = RoomStateData.fromSnapshot(snap)
                        } else {
                            roomDefinitelyMissing = true
                        }
                    } else {
                        preferRestTransport = true
                    }
                }

                var restErrorMsg: String? = null
                if (roomState == null && !roomDefinitelyMissing) {
                    when (val restRes = restClient.getDocument("$COLLECTION_ROOMS/$cleanPin")) {
                        is RestGetResult.Exists -> {
                            lastRealtimeSnapshotMs = SystemClock.elapsedRealtime()
                            roomState = RoomStateData.fromMap(restRes.fields)
                        }
                        is RestGetResult.NotFound -> {
                            roomDefinitelyMissing = true
                        }
                        is RestGetResult.Error -> {
                            restErrorMsg = restRes.message
                        }
                    }
                }

                if (roomDefinitelyMissing) {
                    withContext(Dispatchers.Main) {
                        leaveOrStopSession()
                        val msg = "Room $cleanPin not found. Check the OTP code."
                        _cloudState.update { it.copy(errorMessage = msg) }
                        onComplete(false, msg)
                    }
                    return@launch
                }

                if (roomState == null) {
                    withContext(Dispatchers.Main) {
                        leaveOrStopSession()
                        val detail = restErrorMsg ?: sdkError
                        val msg = if (!detail.isNullOrBlank()) {
                            "Unable to reach room ($detail). Check internet or use Offline Mode."
                        } else {
                            "Connection timed out. Please check your internet or use Offline Mode."
                        }
                        _cloudState.update { it.copy(errorMessage = msg) }
                        onComplete(false, msg)
                    }
                    return@launch
                }

                // Increment active listeners count reliably via SDK or REST
                launch {
                    val incSdk = if (!preferRestTransport && docRef != null) {
                        withTimeoutOrNull(2500L) {
                            try {
                                docRef.update("activeListeners", FieldValue.increment(1)).await()
                                true
                            } catch (_: Throwable) {
                                false
                            }
                        } == true
                    } else false
                    if (!incSdk) {
                        restClient.incrementDocumentField("$COLLECTION_ROOMS/$cleanPin", "activeListeners", 1L)
                    }
                }

                withContext(Dispatchers.Main) {
                    _cloudState.update {
                        it.copy(
                            isJoinedCloud = true,
                            isHostingCloud = false,
                            activeRoomPin = cleanPin,
                            activeListeners = roomState.activeListeners.coerceAtLeast(2),
                            hostName = roomState.hostName,
                            syncedTitle = roomState.songTitle,
                            syncedArtist = roomState.artist,
                            syncedDurationMs = roomState.durationMs,
                            syncedPositionMs = roomState.positionMs,
                            isHostPlaying = roomState.isPlaying,
                            syncQualityLabel = "Calibrating Sync...",
                            errorMessage = null,
                            statusMessage = "Connected to Room $cleanPin"
                        )
                    }
                    onComplete(true, "Connected to room $cleanPin!")
                }

                // Calibrate guest server clock so transit delay calculation is exact
                launch {
                    calibrateServerClock(firestore, cleanPin)
                    lastRoomStateData?.let { latest ->
                        processRoomData(cleanPin, latest)
                    }
                }

                startGuestSyncLoop(cleanPin)
                attachCloudListener(cleanPin)
                startGuestRestPoller(cleanPin)
                processRoomData(cleanPin, roomState)
            } catch (t: Throwable) {
                Log.e(TAG, "Error joining cloud party: ${t.message}", t)
                withContext(Dispatchers.Main) {
                    leaveOrStopSession()
                    val msg = t.localizedMessage ?: "Failed to join room. Please try again."
                    _cloudState.update { it.copy(errorMessage = msg) }
                    onComplete(false, msg)
                }
            }
        }
    }

    /**
     * Trigger an immediate re-calibration and hard position resync on Guest.
     */
    fun forceResync() {
        val pin = activeRoomPin ?: return
        if (isHostMode) return
        val firestore = getSafeFirestore()
        scope.launch {
            _cloudState.update { it.copy(syncQualityLabel = "Re-syncing...") }
            calibrateServerClock(firestore, pin)
            var roomState: RoomStateData? = null
            if (!preferRestTransport && firestore != null) {
                val snap = withTimeoutOrNull(3000L) {
                    try {
                        firestore.collection(COLLECTION_ROOMS).document(pin).get(Source.SERVER).await()
                    } catch (_: Throwable) {
                        null
                    }
                }
                if (snap != null && snap.exists()) {
                    roomState = RoomStateData.fromSnapshot(snap)
                }
            }
            if (roomState == null) {
                val restRes = restClient.getDocument("$COLLECTION_ROOMS/$pin")
                if (restRes is RestGetResult.Exists) {
                    roomState = RoomStateData.fromMap(restRes.fields)
                }
            }
            if (roomState != null) {
                lastHandledSeq = 0L
                processRoomData(pin, roomState, forceAudioReload = false, isManualResync = true)
            }
        }
    }

    internal fun isPrivateSameSlash24(ip1: String, ip2: String): Boolean {
        if (ip1.isBlank() || ip2.isBlank() || ip1 == ip2) return false
        if (ip1 == "127.0.0.1" || ip2 == "127.0.0.1" || ip1 == "0.0.0.0" || ip2 == "0.0.0.0") return false
        val p1 = ip1.split(".")
        val p2 = ip2.split(".")
        if (p1.size != 4 || p2.size != 4) return false
        // Must share the exact /24 subnet; NEVER assume 10.x.x.x carrier CGNAT networks are the same LAN!
        val isPrivate1 = (p1[0] == "192" && p1[1] == "168") ||
                (p1[0] == "10") ||
                (p1[0] == "172" && (p1[1].toIntOrNull() ?: 0) in 16..31)
        if (!isPrivate1) return false
        return p1[0] == p2[0] && p1[1] == p2[1] && p1[2] == p2[2]
    }

    private suspend fun verifyLanEndpointReachable(hostIp: String, hostPort: Int): Boolean {
        val key = "$hostIp:$hostPort"
        if (probedEndpoint == key) return probedLanReachable

        val reachable = withContext(Dispatchers.IO) {
            var socket: Socket? = null
            try {
                socket = Socket()
                socket.connect(InetSocketAddress(hostIp, hostPort), 700)
                socket.soTimeout = 700
                val out = socket.getOutputStream()
                out.write("GET /ping HTTP/1.1\r\nHost: $hostIp\r\nConnection: close\r\n\r\n".toByteArray())
                out.flush()
                val buf = ByteArray(64)
                val read = socket.getInputStream().read(buf)
                read > 0 && String(buf, 0, read).contains("200 OK")
            } catch (_: Throwable) {
                false
            } finally {
                try { socket?.close() } catch (_: Throwable) {}
            }
        }
        probedEndpoint = key
        probedLanReachable = reachable
        return reachable
    }

    private data class RoomStateData(
        val seq: Long,
        val songTitle: String,
        val artist: String,
        val hostName: String,
        val isPlaying: Boolean,
        val positionMs: Long,
        val durationMs: Long,
        val activeListeners: Int,
        val action: String,
        val actionTimestamp: Long,
        val hostServerTimeMs: Long,
        val sentTimestamp: Long,
        val hostIp: String,
        val hostPort: Int,
        val cloudAudioReady: Boolean,
        val cloudAudioSongTitle: String,
        val cloudTrackSeq: Long,
        val cloudAudioChunks: Int,
        val cloudAudioBytes: Long,
        val cloudAudioChunkSize: Int,
        val cloudAudioMime: String
    ) {
        companion object {
            fun fromSnapshot(s: DocumentSnapshot): RoomStateData = RoomStateData(
                seq = s.getLong("seq") ?: 0L,
                songTitle = s.getString("songTitle") ?: "",
                artist = s.getString("artist") ?: "",
                hostName = s.getString("hostName") ?: "Host",
                isPlaying = s.getBoolean("isPlaying") ?: false,
                positionMs = s.getLong("positionMs") ?: 0L,
                durationMs = s.getLong("durationMs") ?: 0L,
                activeListeners = s.getLong("activeListeners")?.toInt() ?: 1,
                action = s.getString("action") ?: "PROGRESS",
                actionTimestamp = s.getLong("actionTimestamp") ?: 0L,
                hostServerTimeMs = s.getLong("hostServerTimeMs") ?: 0L,
                sentTimestamp = s.getLong("sentTimestamp") ?: 0L,
                hostIp = s.getString("hostIp") ?: "",
                hostPort = s.getLong("hostPort")?.toInt() ?: ListenTogetherSyncManager.DEFAULT_HTTP_PORT,
                cloudAudioReady = s.getBoolean("cloudAudioReady") ?: false,
                cloudAudioSongTitle = s.getString("cloudAudioSongTitle") ?: "",
                cloudTrackSeq = s.getLong("cloudTrackSeq") ?: 0L,
                cloudAudioChunks = s.getLong("cloudAudioChunks")?.toInt() ?: 0,
                cloudAudioBytes = s.getLong("cloudAudioBytes") ?: 0L,
                cloudAudioChunkSize = s.getLong("cloudAudioChunkSize")?.toInt() ?: CloudAudioRelay.DEFAULT_CHUNK_SIZE,
                cloudAudioMime = s.getString("cloudAudioMime") ?: "audio/mpeg"
            )

            fun fromMap(m: Map<String, Any?>): RoomStateData {
                fun asLong(k: String, def: Long = 0L): Long = (m[k] as? Number)?.toLong() ?: def
                fun asString(k: String, def: String = ""): String = (m[k] as? String) ?: def
                fun asBool(k: String, def: Boolean = false): Boolean = (m[k] as? Boolean) ?: def
                return RoomStateData(
                    seq = asLong("seq", 0L),
                    songTitle = asString("songTitle", ""),
                    artist = asString("artist", ""),
                    hostName = asString("hostName", "Host"),
                    isPlaying = asBool("isPlaying", false),
                    positionMs = asLong("positionMs", 0L),
                    durationMs = asLong("durationMs", 0L),
                    activeListeners = asLong("activeListeners", 1L).toInt(),
                    action = asString("action", "PROGRESS"),
                    actionTimestamp = asLong("actionTimestamp", 0L),
                    hostServerTimeMs = asLong("hostServerTimeMs", 0L),
                    sentTimestamp = asLong("sentTimestamp", 0L),
                    hostIp = asString("hostIp", ""),
                    hostPort = asLong("hostPort", ListenTogetherSyncManager.DEFAULT_HTTP_PORT.toLong()).toInt(),
                    cloudAudioReady = asBool("cloudAudioReady", false),
                    cloudAudioSongTitle = asString("cloudAudioSongTitle", ""),
                    cloudTrackSeq = asLong("cloudTrackSeq", 0L),
                    cloudAudioChunks = asLong("cloudAudioChunks", 0L).toInt(),
                    cloudAudioBytes = asLong("cloudAudioBytes", 0L),
                    cloudAudioChunkSize = asLong("cloudAudioChunkSize", CloudAudioRelay.DEFAULT_CHUNK_SIZE.toLong()).toInt(),
                    cloudAudioMime = asString("cloudAudioMime", "audio/mpeg")
                )
            }
        }
    }

    private fun attachCloudListener(roomPin: String) {
        roomListenerRegistration?.remove()
        lastHandledSeq = 0L
        lastHandledActionTimestamp = 0L
        val firestore = getSafeFirestore() ?: return

        roomListenerRegistration = firestore.collection(COLLECTION_ROOMS).document(roomPin)
            .addSnapshotListener { snapshot, error ->
                if (error != null) {
                    Log.w(TAG, "Cloud listener warning: ${error.message}")
                    preferRestTransport = true
                    return@addSnapshotListener
                }

                if (snapshot == null || !snapshot.exists()) {
                    leaveOrStopSession()
                    _cloudState.update {
                        it.copy(
                            statusMessage = "Room closed by host",
                            syncQualityLabel = "Ended"
                        )
                    }
                    return@addSnapshotListener
                }

                if (!snapshot.metadata.isFromCache) {
                    lastRealtimeSnapshotMs = SystemClock.elapsedRealtime()
                }
                lastSnapshotDoc = snapshot
                val data = RoomStateData.fromSnapshot(snapshot)
                scope.launch {
                    processRoomData(roomPin, data)
                }
            }
    }

    /**
     * Keeps guest synchronized every ~950ms via HTTPS REST whenever Firestore gRPC snapshot
     * delivery stalls or is blocked by mobile carrier NAT / firewall / emulator.
     */
    private fun startGuestRestPoller(roomPin: String) {
        guestRestPollJob?.cancel()
        guestRestPollJob = scope.launch {
            while (isActive && !isHostMode && activeRoomPin == roomPin) {
                delay(950L)
                val silenceMs = SystemClock.elapsedRealtime() - lastRealtimeSnapshotMs
                if (!preferRestTransport && silenceMs < 1800L) {
                    continue
                }
                when (val res = restClient.getDocument("$COLLECTION_ROOMS/$roomPin")) {
                    is RestGetResult.Exists -> {
                        lastRealtimeSnapshotMs = SystemClock.elapsedRealtime()
                        val data = RoomStateData.fromMap(res.fields)
                        processRoomData(roomPin, data)
                    }
                    is RestGetResult.NotFound -> {
                        withContext(Dispatchers.Main) {
                            leaveOrStopSession()
                            _cloudState.update {
                                it.copy(
                                    statusMessage = "Room closed by host",
                                    syncQualityLabel = "Ended"
                                )
                            }
                        }
                        break
                    }
                    is RestGetResult.Error -> {
                        Log.d(TAG, "REST poll transient: ${res.message}")
                    }
                }
            }
        }
    }

    private suspend fun processRoomData(
        roomPin: String,
        data: RoomStateData,
        forceAudioReload: Boolean = false,
        isManualResync: Boolean = false
    ) {
        if (isHostMode || activeRoomPin != roomPin) return
        lastRoomStateData = data

        val playerMgr = AudioPlayerManager.getInstance(context)

        val seq = data.seq
        if (!forceAudioReload && !isManualResync && seq > 0L && seq < lastHandledSeq) {
            return
        }
        if (seq > 0L) {
            lastHandledSeq = seq
        }

        val title = data.songTitle
        val artist = data.artist
        val hostName = data.hostName
        val isPlaying = data.isPlaying
        val positionMs = data.positionMs
        val durationMs = data.durationMs
        val listeners = data.activeListeners
        val action = data.action
        val actionTimestamp = data.actionTimestamp

        val isExplicitAction = actionTimestamp > lastHandledActionTimestamp &&
                action in listOf("PLAY", "PAUSE", "SEEK", "SONG_CHANGED")
        if (isExplicitAction) {
            lastHandledActionTimestamp = actionTimestamp
        }

        // True clock-skew-immune transit calculation using calibrated Firestore server clock
        val hostServerTimeMs = data.hostServerTimeMs
        val guestServerNow = currentEstimatedServerTimeMs()
        val transitMs: Long = if (hostServerTimeMs > 0L && guestServerNow != null) {
            (guestServerNow - hostServerTimeMs).coerceIn(0L, 6000L)
        } else {
            val sentTimestamp = data.sentTimestamp
            val now = System.currentTimeMillis()
            if (sentTimestamp > 0L && now >= sentTimestamp) {
                ((now - sentTimestamp) / 2L).coerceIn(20L, 400L)
            } else {
                80L
            }
        }

        val effectivePositionMs = if (isPlaying && action != "SEEK") {
            (positionMs + transitMs).coerceIn(0L, if (durationMs > 0L) durationMs else Long.MAX_VALUE)
        } else {
            positionMs.coerceAtLeast(0L)
        }

        // Update extrapolation anchor for 250ms PLL guest timer
        anchorHostPosMs = effectivePositionMs
        anchorHostServerTimeMs = guestServerNow ?: SystemClock.elapsedRealtime()
        anchorDurationMs = durationMs
        anchorIsPlaying = isPlaying

        _cloudState.update {
            it.copy(
                hostName = hostName,
                syncedTitle = title,
                syncedArtist = artist,
                syncedDurationMs = durationMs,
                syncedPositionMs = effectivePositionMs,
                isHostPlaying = isPlaying,
                activeListeners = listeners.coerceAtLeast(1)
            )
        }

        if (title.isBlank()) {
            _cloudState.update {
                it.copy(
                    syncQualityLabel = "Waiting for Host",
                    statusMessage = "Waiting for $hostName to pick a song..."
                )
            }
            return
        }

        val hostIp = data.hostIp
        val hostPort = data.hostPort

        // 1. Strict local track check (exact normalized title + duration within ±2000ms)
        val matchedLocalSong = playerMgr.findSongByTitleStrict(title, durationMs)
        if (matchedLocalSong != null) {
            _cloudState.update { it.copy(transportMode = "Local Exact Match", isBufferingAudio = false, bufferingProgress = 1f) }
            syncMatchedOrStreamedTrack(
                playerMgr = playerMgr,
                targetSong = matchedLocalSong,
                isPlaying = isPlaying,
                effectivePositionMs = effectivePositionMs,
                action = action,
                isExplicitAction = isExplicitAction,
                forceReload = forceAudioReload,
                isManualResync = isManualResync
            )
            return
        }

        // 2. Check verified LAN Direct reachability (only if exact same /24 private network AND passes TCP /ping probe)
        val myLocalIp = ListenTogetherSyncManager.getInstance(context).getDeviceLocalIp()
        val lanDeniedForThisTrack = titlesMatch(lanFailedForTrackTitle, title)
        val canTryLan = !lanDeniedForThisTrack &&
                hostIp.isNotEmpty() &&
                isPrivateSameSlash24(myLocalIp, hostIp) &&
                verifyLanEndpointReachable(hostIp, hostPort)

        if (canTryLan) {
            val encodedTitle = try { java.net.URLEncoder.encode(title, "UTF-8") } catch (_: Throwable) { "stream" }
            val streamUrl = "http://$hostIp:$hostPort/audio?song=$encodedTitle"
            val streamedSong = Song(
                id = 999999L,
                title = title,
                artist = artist.ifEmpty { hostName },
                album = "Wi-Fi Direct Party",
                durationMs = durationMs,
                uri = Uri.parse(streamUrl),
                path = "",
                isDemoTrack = false
            )
            _cloudState.update {
                it.copy(
                    transportMode = "Wi-Fi Direct (LAN)",
                    isBufferingAudio = false,
                    bufferingProgress = 1f,
                    syncQualityLabel = if (isPlaying) "In Sync • LAN" else "Paused by Host",
                    statusMessage = "Streaming via Wi-Fi Direct"
                )
            }
            syncMatchedOrStreamedTrack(
                playerMgr = playerMgr,
                targetSong = streamedSong,
                isPlaying = isPlaying,
                effectivePositionMs = effectivePositionMs,
                action = action,
                isExplicitAction = isExplicitAction,
                forceReload = forceAudioReload,
                isManualResync = isManualResync
            )
            return
        }

        // 3. Cross-Network Cloud HD Stream via Local Loopback HTTP Range Proxy
        val cloudAudioReady = data.cloudAudioReady
        val cloudSongTitle = data.cloudAudioSongTitle
        val cloudTrackSeq = data.cloudTrackSeq
        val totalChunks = data.cloudAudioChunks
        val totalBytes = data.cloudAudioBytes
        val chunkSize = data.cloudAudioChunkSize
        val mimeType = data.cloudAudioMime
        val firestore = getSafeFirestore()

        if (cloudAudioReady && cloudTrackSeq > 0L && totalChunks > 0 && totalBytes > 0L && titlesMatch(cloudSongTitle, title)) {
            val localProxyUrl = audioRelay.prepareGuestStreamUrl(
                firestore = firestore,
                roomPin = roomPin,
                trackSeq = cloudTrackSeq,
                title = title,
                totalBytes = totalBytes,
                chunkSize = chunkSize,
                totalChunks = totalChunks,
                mimeType = mimeType,
                onProgress = { downloaded, total ->
                    val pct = (downloaded.toFloat() / total.coerceAtLeast(1).toFloat()).coerceIn(0f, 1f)
                    _cloudState.update {
                        it.copy(
                            bufferingProgress = pct,
                            isBufferingAudio = downloaded < total && !playerMgr.state.value.isPlaying,
                            syncQualityLabel = if (downloaded >= total) "In Sync • Cloud HD" else "Buffering ${(pct * 100).toInt()}%"
                        )
                    }
                }
            )

            if (localProxyUrl != null) {
                val relaySong = Song(
                    id = 888888L,
                    title = title,
                    artist = artist.ifEmpty { hostName },
                    album = "Cloud Party HD",
                    durationMs = durationMs,
                    uri = Uri.parse(localProxyUrl),
                    path = "",
                    isDemoTrack = false
                )
                _cloudState.update {
                    it.copy(
                        transportMode = "Cloud HD (Any Network)",
                        syncQualityLabel = if (isPlaying) "In Sync • Cloud HD" else "Paused by Host",
                        statusMessage = if (isPlaying) "Synced across Cloud HD" else "Paused by $hostName"
                    )
                }
                syncMatchedOrStreamedTrack(
                    playerMgr = playerMgr,
                    targetSong = relaySong,
                    isPlaying = isPlaying,
                    effectivePositionMs = effectivePositionMs,
                    action = action,
                    isExplicitAction = isExplicitAction,
                    forceReload = forceAudioReload,
                    isManualResync = isManualResync
                )
            }
        } else {
            _cloudState.update {
                it.copy(
                    transportMode = "Cloud HD (Any Network)",
                    isBufferingAudio = true,
                    syncQualityLabel = "Buffering Host Audio...",
                    statusMessage = "Receiving '$title' from $hostName..."
                )
            }
        }
    }

    private suspend fun syncMatchedOrStreamedTrack(
        playerMgr: AudioPlayerManager,
        targetSong: Song,
        isPlaying: Boolean,
        effectivePositionMs: Long,
        action: String,
        isExplicitAction: Boolean,
        forceReload: Boolean,
        isManualResync: Boolean
    ) {
        val alreadyPlayingOrPreparing = !forceReload &&
                playerMgr.isPlayingOrPreparingTrack(targetSong.title, targetSong.uri)

        if (!alreadyPlayingOrPreparing) {
            withContext(Dispatchers.Main) {
                playerMgr.playSong(
                    targetSong,
                    autoPlay = isPlaying,
                    initialPositionMs = effectivePositionMs,
                    isSyncCommand = true
                )
            }
            return
        }

        // If MediaPlayer is currently mid-prepare for this track, wait cleanly without canceling it!
        if (playerMgr.isPreparingAnyTrack()) return

        withContext(Dispatchers.Main) {
            if (isPlaying && !playerMgr.state.value.isPlaying) {
                playerMgr.syncPlay()
            } else if (!isPlaying && playerMgr.state.value.isPlaying) {
                playerMgr.syncPause()
            }

            if (action == "SEEK" || isManualResync || (isExplicitAction && action == "PLAY")) {
                playerMgr.syncSeekTo(effectivePositionMs)
            } else if (isPlaying) {
                playerMgr.adjustSyncTempo(effectivePositionMs)
            } else {
                val curPos = playerMgr.state.value.currentPositionMs
                if (abs(curPos - effectivePositionMs) > 450L && effectivePositionMs >= 0L) {
                    playerMgr.syncSeekTo(effectivePositionMs)
                }
            }
        }
    }

    /**
     * Smooth 250ms Guest Phase-Locked Loop:
     * Keeps extrapolated host position accurate between Firestore snapshots and snaps guest tempo back to 1.0x
     * as soon as drift drops within deadband instead of overshooting!
     */
    private fun startGuestSyncLoop(roomPin: String) {
        guestSyncLoopJob?.cancel()
        guestSyncLoopJob = scope.launch {
            val playerMgr = AudioPlayerManager.getInstance(context)
            while (isActive && !isHostMode && activeRoomPin == roomPin) {
                delay(250L)
                if (!anchorIsPlaying || anchorHostServerTimeMs <= 0L) continue

                val nowRef = currentEstimatedServerTimeMs() ?: SystemClock.elapsedRealtime()
                val elapsedSinceAnchor = (nowRef - anchorHostServerTimeMs).coerceIn(0L, 12000L)
                val durCap = if (anchorDurationMs > 0L) anchorDurationMs else Long.MAX_VALUE
                val extrapolatedPos = (anchorHostPosMs + elapsedSinceAnchor).coerceIn(0L, durCap)

                _cloudState.update {
                    if (it.isJoinedCloud && it.isHostPlaying) {
                        it.copy(syncedPositionMs = extrapolatedPos)
                    } else it
                }

                if (!playerMgr.isPreparingAnyTrack() && playerMgr.state.value.currentSong != null && playerMgr.state.value.isPlaying) {
                    withContext(Dispatchers.Main) {
                        playerMgr.adjustSyncTempo(extrapolatedPos)
                    }
                }
            }
        }
    }

    private fun titlesMatch(title1: String, title2: String): Boolean {
        val t1 = title1.trim().lowercase()
            .removeSuffix(".mp3").removeSuffix(".m4a").removeSuffix(".flac")
            .removeSuffix(".wav").removeSuffix(".aac").removeSuffix(".ogg").trim()
        val t2 = title2.trim().lowercase()
            .removeSuffix(".mp3").removeSuffix(".m4a").removeSuffix(".flac")
            .removeSuffix(".wav").removeSuffix(".aac").removeSuffix(".ogg").trim()
        if (t1.isEmpty() || t2.isEmpty()) return false
        return t1 == t2
    }

    @Volatile
    private var isProgressUpdateInProgress = false

    fun notifyHostProgress(isPlaying: Boolean, positionMs: Long, durationMs: Long? = null) {
        if (!isHostMode || activeRoomPin == null) return
        val pin = activeRoomPin ?: return
        if (isProgressUpdateInProgress) return

        scope.launch {
            try {
                isProgressUpdateInProgress = true
                sendHostRoomUpdate(
                    roomPin = pin,
                    isPlaying = isPlaying,
                    positionMs = positionMs,
                    durationMs = durationMs,
                    action = "PROGRESS",
                    includeHostClock = true
                )
            } finally {
                isProgressUpdateInProgress = false
            }
        }
    }

    fun notifyHostPlaybackChanged(
        isPlaying: Boolean,
        positionMs: Long,
        durationMs: Long? = null,
        action: String? = null
    ) {
        if (!isHostMode || activeRoomPin == null) return
        val pin = activeRoomPin ?: return
        val senderUid = getCurrentUser()?.uid ?: getOrCreateDeviceId()
        val resolvedAction = action ?: (if (isPlaying) "PLAY" else "PAUSE")

        scope.launch {
            sendHostRoomUpdate(
                roomPin = pin,
                isPlaying = isPlaying,
                positionMs = positionMs,
                durationMs = durationMs,
                action = resolvedAction,
                includeHostClock = true,
                senderUid = senderUid,
                isExplicitAction = true
            )
        }
    }

    private suspend fun applyRoomUpdateFields(roomPin: String, updateMap: Map<String, Any>) {
        var sdkOk = false
        val firestore = getSafeFirestore()
        if (!preferRestTransport && firestore != null) {
            sdkOk = withTimeoutOrNull(2500L) {
                try {
                    firestore.collection(COLLECTION_ROOMS).document(roomPin).update(updateMap).await()
                    true
                } catch (_: Throwable) {
                    false
                }
            } == true
        }
        if (!sdkOk) {
            val mask = updateMap.keys.filter { updateMap[it] !is FieldValue }
            restClient.patchDocument(
                docPath = "$COLLECTION_ROOMS/$roomPin",
                fields = updateMap,
                updateMaskFields = mask
            )
        }
    }

    private suspend fun sendHostRoomUpdate(
        roomPin: String,
        isPlaying: Boolean,
        positionMs: Long,
        durationMs: Long?,
        action: String,
        includeHostClock: Boolean,
        senderUid: String? = null,
        isExplicitAction: Boolean = false
    ) {
        try {
            val now = System.currentTimeMillis()
            val updateMap = mutableMapOf<String, Any>(
                "isPlaying" to isPlaying,
                "positionMs" to positionMs.coerceAtLeast(0L).toInt(),
                "action" to action,
                "sentTimestamp" to now,
                "seq" to ++hostActionSequence
            )
            if (includeHostClock) {
                currentEstimatedServerTimeMs()?.let { updateMap["hostServerTimeMs"] = it }
            }
            if (isExplicitAction) {
                updateMap["actionSender"] = (senderUid ?: getOrCreateDeviceId()).take(80)
                updateMap["actionPositionMs"] = positionMs.coerceAtLeast(0L).toInt()
                updateMap["actionTimestamp"] = now
                updateMap["updatedAt"] = FieldValue.serverTimestamp()
            }
            if (durationMs != null && durationMs > 0L) {
                updateMap["durationMs"] = durationMs.toInt()
            }
            applyRoomUpdateFields(roomPin, updateMap)
        } catch (t: Throwable) {
            Log.w(TAG, "Failed to update cloud room ($action): ${t.message}")
        }
    }

    private fun uploadSongToCloud(
        firestore: FirebaseFirestore?,
        roomPin: String,
        song: Song,
        positionMs: Long
    ) {
        val key = "${song.id}|${song.title}|${song.uri}"
        if (lastUploadedSongKey == key) return
        lastUploadedSongKey = key

        val seq = ++hostTrackSequence
        audioRelay.startHostTrackUpload(
            firestore = firestore,
            roomPin = roomPin,
            trackSeq = seq,
            song = song,
            startPositionMs = positionMs,
            isStillActiveRoom = { isHostMode && activeRoomPin == roomPin },
            onReadyPublished = { _, _ ->
                _cloudState.update { it.copy(syncQualityLabel = "Cloud HD Ready") }
            },
            onError = { err ->
                Log.w(TAG, "Cloud relay upload warning: $err")
                // Allow retry if track upload failed
                if (lastUploadedSongKey == key) lastUploadedSongKey = ""
            }
        )
    }

    fun notifyHostSongChanged(song: Song?, isPlaying: Boolean = true, positionMs: Long = 0L) {
        if (!isHostMode || activeRoomPin == null || song == null) return
        val pin = activeRoomPin ?: return
        val senderUid = (getCurrentUser()?.uid ?: getOrCreateDeviceId()).take(80)
        val now = System.currentTimeMillis()
        val firestore = getSafeFirestore()
        val safeTitle = song.title.take(180)
        val safeArtist = song.artist.take(180)

        _cloudState.update {
            it.copy(
                syncedTitle = safeTitle,
                syncedArtist = safeArtist,
                syncedDurationMs = song.durationMs,
                syncedPositionMs = positionMs,
                isHostPlaying = isPlaying
            )
        }

        uploadSongToCloud(firestore, pin, song, positionMs)

        scope.launch {
            try {
                val updates = mutableMapOf<String, Any>(
                    "songTitle" to safeTitle,
                    "artist" to safeArtist,
                    "durationMs" to song.durationMs.coerceAtLeast(0L).toInt(),
                    "positionMs" to positionMs.coerceAtLeast(0L).toInt(),
                    "isPlaying" to isPlaying,
                    "action" to "SONG_CHANGED",
                    "actionSender" to senderUid,
                    "actionPositionMs" to positionMs.coerceAtLeast(0L).toInt(),
                    "actionTimestamp" to now,
                    "sentTimestamp" to now,
                    "cloudAudioReady" to false,
                    "seq" to ++hostActionSequence,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
                currentEstimatedServerTimeMs()?.let { updates["hostServerTimeMs"] = it }
                applyRoomUpdateFields(pin, updates)
            } catch (t: Throwable) {
                Log.w(TAG, "Failed to update cloud song: ${t.message}")
            }
        }
    }

    fun sendPartyAction(action: String, targetPositionMs: Long = 0L, songTitle: String? = null) {
        if (!isHostMode) {
            Log.d(TAG, "sendPartyAction ignored: Only host can control party playback")
            return
        }
        val pin = activeRoomPin ?: return
        val senderUid = (getCurrentUser()?.uid ?: getOrCreateDeviceId()).take(80)
        val now = System.currentTimeMillis()

        scope.launch {
            try {
                val updates = hashMapOf<String, Any>(
                    "action" to action,
                    "actionSender" to senderUid,
                    "actionPositionMs" to targetPositionMs.coerceAtLeast(0L).toInt(),
                    "actionTimestamp" to now,
                    "sentTimestamp" to now,
                    "seq" to ++hostActionSequence,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
                currentEstimatedServerTimeMs()?.let { updates["hostServerTimeMs"] = it }
                if (songTitle != null) {
                    updates["actionSongTitle"] = songTitle.take(180)
                }
                if (action == "PLAY") {
                    updates["isPlaying"] = true
                } else if (action == "PAUSE") {
                    updates["isPlaying"] = false
                } else if (action == "SEEK") {
                    updates["positionMs"] = targetPositionMs.coerceAtLeast(0L).toInt()
                }
                applyRoomUpdateFields(pin, updates)
            } catch (t: Throwable) {
                Log.w(TAG, "Failed to send party action $action: ${t.message}")
            }
        }
    }

    fun leaveOrStopSession() {
        roomListenerRegistration?.remove()
        roomListenerRegistration = null
        hostHeartbeatJob?.cancel()
        hostHeartbeatJob = null
        guestSyncLoopJob?.cancel()
        guestSyncLoopJob = null
        guestRestPollJob?.cancel()
        guestRestPollJob = null
        lanProbeJob?.cancel()
        lanProbeJob = null
        lastSnapshotDoc = null
        lastRoomStateData = null
        lastRealtimeSnapshotMs = 0L
        lastHandledSeq = 0L
        lastHandledActionTimestamp = 0L
        lastUploadedSongKey = ""
        isClockCalibrated = false
        serverClockOffsetMs = 0L
        anchorHostServerTimeMs = 0L
        anchorIsPlaying = false
        probedEndpoint = ""
        probedLanReachable = false
        lanFailedForTrackTitle = ""

        audioRelay.cancelHostUpload()
        audioRelay.stopGuestRelay()

        try {
            AudioPlayerManager.getInstance(context).onPartyStreamError = null
        } catch (_: Throwable) {}

        val pin = activeRoomPin
        val wasHost = isHostMode
        activeRoomPin = null
        isHostMode = false

        if (pin != null) {
            if (wasHost) {
                try {
                    ListenTogetherSyncManager.getInstance(context).stopHosting()
                } catch (_: Throwable) {}
            }
            scope.launch {
                try {
                    val docRef = getSafeFirestore()?.collection(COLLECTION_ROOMS)?.document(pin)
                    if (wasHost) {
                        val sdkDeleted = if (!preferRestTransport && docRef != null) {
                            withTimeoutOrNull(2500L) {
                                try {
                                    docRef.delete().await()
                                    true
                                } catch (_: Throwable) {
                                    false
                                }
                            } == true
                        } else false
                        if (!sdkDeleted) {
                            restClient.deleteDocument("$COLLECTION_ROOMS/$pin")
                        }
                    } else {
                        val sdkDec = if (!preferRestTransport && docRef != null) {
                            withTimeoutOrNull(2500L) {
                                try {
                                    docRef.update("activeListeners", FieldValue.increment(-1)).await()
                                    true
                                } catch (_: Throwable) {
                                    false
                                }
                            } == true
                        } else false
                        if (!sdkDec) {
                            restClient.incrementDocumentField("$COLLECTION_ROOMS/$pin", "activeListeners", -1L)
                        }
                    }
                } catch (_: Throwable) {}
            }
        }

        _cloudState.update {
            it.copy(
                isHostingCloud = false,
                isJoinedCloud = false,
                activeRoomPin = "",
                activeListeners = 1,
                syncedTitle = "",
                syncedArtist = "",
                syncedDurationMs = 0L,
                syncedPositionMs = 0L,
                hostName = "",
                transportMode = "Cloud HD",
                estimatedLatencyMs = 0L,
                isBufferingAudio = false,
                bufferingProgress = 0f,
                syncQualityLabel = "Standby",
                errorMessage = null,
                statusMessage = "Ready"
            )
        }
    }

    /**
     * Optional Google Sign-In using Credential Manager
     */
    fun signInWithGoogle(activity: Activity, onComplete: (Boolean, String?) -> Unit) {
        scope.launch {
            try {
                val serverClientId = activity.getString(R.string.default_web_client_id)

                val googleIdOption = GetGoogleIdOption.Builder()
                    .setFilterByAuthorizedAccounts(false)
                    .setServerClientId(serverClientId)
                    .setAutoSelectEnabled(false)
                    .build()

                val request = GetCredentialRequest.Builder()
                    .addCredentialOption(googleIdOption)
                    .build()

                val credentialManager = CredentialManager.create(activity)
                val result = credentialManager.getCredential(activity, request)

                val credential = result.credential
                if (credential is CustomCredential && credential.type == GoogleIdTokenCredential.TYPE_GOOGLE_ID_TOKEN_CREDENTIAL) {
                    val googleIdTokenCredential = GoogleIdTokenCredential.createFrom(credential.data)
                    val authCredential = GoogleAuthProvider.getCredential(googleIdTokenCredential.idToken, null)
                    val safeAuth = getSafeAuth()
                    if (safeAuth != null) {
                        val authResult = safeAuth.signInWithCredential(authCredential).await()
                        val user = authResult.user
                        withContext(Dispatchers.Main) {
                            _cloudState.update {
                                it.copy(
                                    isSignedIn = user != null,
                                    userEmail = user?.email,
                                    userName = user?.displayName,
                                    statusMessage = "Signed in as ${user?.displayName ?: user?.email}"
                                )
                            }
                            onComplete(true, "Signed in successfully!")
                        }
                    } else {
                        withContext(Dispatchers.Main) {
                            onComplete(false, "Authentication service is currently unavailable.")
                        }
                    }
                } else {
                    withContext(Dispatchers.Main) {
                        onComplete(false, "Unsupported credential received")
                    }
                }
            } catch (e: GetCredentialException) {
                Log.w(TAG, "Credential Manager error: ${e.message}")
                withContext(Dispatchers.Main) {
                    onComplete(false, e.localizedMessage ?: "Sign-In cancelled")
                }
            } catch (t: Throwable) {
                Log.e(TAG, "Google Sign-In failed: ${t.message}", t)
                withContext(Dispatchers.Main) {
                    onComplete(false, t.localizedMessage ?: "Sign-In failed")
                }
            }
        }
    }
}
