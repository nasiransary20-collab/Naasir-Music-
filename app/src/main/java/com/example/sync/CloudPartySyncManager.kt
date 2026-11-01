package com.example.sync

import android.app.Activity
import android.content.Context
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
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.ListenerRegistration
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.tasks.await
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeoutOrNull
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
    val isSignedIn: Boolean = false,
    val userEmail: String? = null,
    val userName: String? = null
)

/**
 * Cloud Party Sync Manager for Listen Together across the INTERNET:
 * Works across different Wi-Fi networks, mobile data, cities, and countries.
 * Uses a 6-digit Room OTP and Firestore real-time snapshots.
 * Does NOT require mandatory sign-in.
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

    private val scope = CoroutineScope(Dispatchers.IO + Job())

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

    private fun getSafeAuth(): FirebaseAuth? {
        return try {
            val app = ensureFirebase(context)
            if (app != null) FirebaseAuth.getInstance(app) else FirebaseAuth.getInstance()
        } catch (t: Throwable) {
            Log.w(TAG, "FirebaseAuth unavailable: ${t.message}")
            null
        }
    }

    private fun getSafeFirestore(): FirebaseFirestore? {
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

        // 1. Try named database if configured and app is available
        if (app != null && databaseId.isNotEmpty()) {
            try {
                return FirebaseFirestore.getInstance(app, databaseId)
            } catch (t: Throwable) {
                Log.w(TAG, "FirebaseFirestore with custom dbId $databaseId failed: ${t.message}")
            }
        }

        // 2. Try default database with app
        if (app != null) {
            try {
                return FirebaseFirestore.getInstance(app)
            } catch (t: Throwable) {
                Log.w(TAG, "FirebaseFirestore.getInstance(app) failed: ${t.message}")
            }
        }

        // 3. Try parameterless getInstance
        try {
            return FirebaseFirestore.getInstance()
        } catch (t: Throwable) {
            Log.e(TAG, "All FirebaseFirestore instances failed: ${t.message}", t)
        }

        return null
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
    @Volatile
    private var activeRoomPin: String? = null
    @Volatile
    private var isHostMode: Boolean = false
    @Volatile
    private var lastHandledActionTimestamp: Long = 0L
    @Volatile
    private var hostActionSequence: Long = 0L
    @Volatile
    private var lastHandledSeq: Long = 0L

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

    fun getCurrentUser(): FirebaseUser? = try { getSafeAuth()?.currentUser } catch (_: Throwable) { null }

    /**
     * Start hosting a Cloud Party Room over the Internet (Any Wi-Fi / City / Country)
     * Generates a 6-digit OTP code if no roomPin is passed.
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

        val user = getSafeAuth()?.currentUser
        val hostUid = user?.uid ?: getOrCreateDeviceId()
        val hostName = user?.displayName ?: "Music Host"

        val playerMgr = AudioPlayerManager.getInstance(context)
        val isPlaying = playerMgr.state.value.isPlaying
        val positionMs = playerMgr.state.value.currentPositionMs

        val now = System.currentTimeMillis()
        lastHandledActionTimestamp = now

        val hostIp = ListenTogetherSyncManager.getInstance(context).getDeviceLocalIp()
        val roomData = hashMapOf(
            "roomPin" to generatedPin,
            "hostUid" to hostUid,
            "hostName" to hostName,
            "hostIp" to hostIp,
            "hostPort" to ListenTogetherSyncManager.DEFAULT_HTTP_PORT,
            "songTitle" to (currentSong?.title ?: "No Song"),
            "artist" to (currentSong?.artist ?: ""),
            "durationMs" to (currentSong?.durationMs ?: 0L).toInt(),
            "positionMs" to positionMs.coerceAtLeast(0L).toInt(),
            "isPlaying" to isPlaying,
            "action" to "INIT",
            "actionSender" to hostUid,
            "actionPositionMs" to positionMs.coerceAtLeast(0L).toInt(),
            "actionTimestamp" to now,
            "sentTimestamp" to now,
            "activeListeners" to 1,
            "createdAt" to FieldValue.serverTimestamp(),
            "updatedAt" to FieldValue.serverTimestamp()
        )

        scope.launch {
            try {
                val firestore = getSafeFirestore()
                if (firestore == null) {
                    withContext(Dispatchers.Main) {
                        _cloudState.update { it.copy(isHostingCloud = false, activeRoomPin = "") }
                        onComplete?.invoke(false, "Cloud connection failed. Please check internet connection.")
                    }
                    return@launch
                }

                // Write with 10 second network timeout
                val writeSuccess = withTimeoutOrNull(10000L) {
                    firestore.collection(COLLECTION_ROOMS).document(generatedPin).set(roomData).await()
                    true
                }

                if (writeSuccess != true) {
                    withContext(Dispatchers.Main) {
                        _cloudState.update { it.copy(isHostingCloud = false, activeRoomPin = "") }
                        onComplete?.invoke(false, "Connection timed out. Please check your internet.")
                    }
                    return@launch
                }

                val durationMs = currentSong?.durationMs ?: playerMgr.state.value.durationMs

                withContext(Dispatchers.Main) {
                    _cloudState.update {
                        it.copy(
                            isHostingCloud = true,
                            isJoinedCloud = false,
                            activeRoomPin = generatedPin,
                            activeListeners = 1,
                            syncedTitle = currentSong?.title ?: "",
                            syncedArtist = currentSong?.artist ?: "",
                            syncedDurationMs = durationMs,
                            syncedPositionMs = positionMs,
                            isHostPlaying = isPlaying,
                            statusMessage = "Room Active: $generatedPin"
                        )
                    }
                    onComplete?.invoke(true, generatedPin)
                }

                // Listen for guest listener count updates and live actions
                attachHostListener(generatedPin)
                try {
                    ListenTogetherSyncManager.getInstance(context).startHosting(currentSong ?: playerMgr.state.value.currentSong, generatedPin)
                } catch (_: Throwable) {}
                Log.i(TAG, "Created Cloud Room $generatedPin on Firestore")
            } catch (t: Throwable) {
                Log.e(TAG, "Failed to create cloud party: ${t.message}", t)
                withContext(Dispatchers.Main) {
                    _cloudState.update { it.copy(isHostingCloud = false, activeRoomPin = "") }
                    onComplete?.invoke(false, t.localizedMessage ?: "Failed to create room. Please try again.")
                }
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
                    // Host-only control architecture: Host is the sole source of truth!
                    // Actions from guests/listeners are strictly ignored.
                }
            }
    }

    /**
     * Join an existing Cloud Party Room using a 6-digit OTP code (Any Wi-Fi / City / Country)
     * No sign-in required!
     */
    fun joinCloudParty(roomPin: String, onComplete: (Boolean, String) -> Unit) {
        val cleanPin = roomPin.trim().filter { it.isDigit() }
        if (cleanPin.length < 4) {
            onComplete(false, "Please enter a valid 6-digit OTP code")
            return
        }

        // Stop any previous playback and clear any loaded song immediately so no local music can play
        AudioPlayerManager.getInstance(context).clearLoadedSongForParty()

        leaveOrStopSession()
        isHostMode = false
        activeRoomPin = cleanPin

        // Activate party state immediately so the app enters party mode before network delay
        _cloudState.update {
            it.copy(
                isJoinedCloud = true,
                isHostingCloud = false,
                activeRoomPin = cleanPin,
                statusMessage = "Connecting to room $cleanPin..."
            )
        }

        scope.launch {
            try {
                val firestore = getSafeFirestore()
                if (firestore == null) {
                    withContext(Dispatchers.Main) {
                        leaveOrStopSession()
                        onComplete(false, "Cloud connection failed. Please check internet connection.")
                    }
                    return@launch
                }
                val docRef = firestore.collection(COLLECTION_ROOMS).document(cleanPin)
                val snapshot = withTimeoutOrNull(10000L) {
                    docRef.get().await()
                }

                if (snapshot == null) {
                    withContext(Dispatchers.Main) {
                        leaveOrStopSession()
                        onComplete(false, "Connection timed out. Please check your internet.")
                    }
                    return@launch
                }

                if (!snapshot.exists()) {
                    withContext(Dispatchers.Main) {
                        leaveOrStopSession()
                        onComplete(false, "Room $cleanPin not found. Check the OTP code.")
                    }
                    return@launch
                }

                // Increment active listeners
                try {
                    docRef.update("activeListeners", FieldValue.increment(1))
                } catch (_: Throwable) {}

                val initialTitle = snapshot.getString("songTitle") ?: ""
                val initialArtist = snapshot.getString("artist") ?: ""
                val initialIsPlaying = snapshot.getBoolean("isPlaying") ?: false
                val initialDurationMs = snapshot.getLong("durationMs") ?: 0L
                val initialPositionMs = snapshot.getLong("positionMs") ?: 0L
                val listeners = snapshot.getLong("activeListeners")?.toInt() ?: 2

                withContext(Dispatchers.Main) {
                    _cloudState.update {
                        it.copy(
                            isJoinedCloud = true,
                            isHostingCloud = false,
                            activeRoomPin = cleanPin,
                            activeListeners = listeners,
                            syncedTitle = initialTitle,
                            syncedArtist = initialArtist,
                            syncedDurationMs = initialDurationMs,
                            syncedPositionMs = initialPositionMs,
                            isHostPlaying = initialIsPlaying,
                            statusMessage = "Connected to Room $cleanPin"
                        )
                    }
                    onComplete(true, "Connected to room $cleanPin!")
                }

                // Attach real-time snapshot listener
                attachCloudListener(cleanPin)
            } catch (t: Throwable) {
                Log.e(TAG, "Error joining cloud party: ${t.message}", t)
                withContext(Dispatchers.Main) {
                    onComplete(false, t.localizedMessage ?: "Failed to join room. Please try again.")
                }
            }
        }
    }

    private fun isSameSubnet(ip1: String, ip2: String): Boolean {
        if (ip1.isBlank() || ip2.isBlank() || ip1 == "127.0.0.1" || ip2 == "127.0.0.1") return false
        val p1 = ip1.split(".")
        val p2 = ip2.split(".")
        if (p1.size == 4 && p2.size == 4) {
            return p1[0] == p2[0] && p1[1] == p2[1] && p1[2] == p2[2]
        }
        return false
    }

    private fun attachCloudListener(roomPin: String) {
        roomListenerRegistration?.remove()
        lastHandledSeq = 0L
        lastHandledActionTimestamp = 0L
        val firestore = getSafeFirestore() ?: return
        val playerMgr = AudioPlayerManager.getInstance(context)

        roomListenerRegistration = firestore.collection(COLLECTION_ROOMS).document(roomPin)
            .addSnapshotListener { snapshot, error ->
                if (error != null) {
                    Log.w(TAG, "Cloud listener error: ${error.message}")
                    return@addSnapshotListener
                }

                if (snapshot == null || !snapshot.exists()) {
                    // Room ended by host
                    leaveOrStopSession()
                    _cloudState.update { it.copy(statusMessage = "Room closed by host") }
                    return@addSnapshotListener
                }

                // Monotonic packet sequence check to discard delayed out-of-order packets
                val seq = snapshot.getLong("seq") ?: 0L
                if (seq > 0L && seq < lastHandledSeq) {
                    Log.d(TAG, "Ignoring outdated cloud snapshot seq=$seq, lastHandledSeq=$lastHandledSeq")
                    return@addSnapshotListener
                }
                if (seq > 0L) {
                    lastHandledSeq = seq
                }

                val title = snapshot.getString("songTitle") ?: ""
                val artist = snapshot.getString("artist") ?: ""
                val isPlaying = snapshot.getBoolean("isPlaying") ?: false
                val positionMs = snapshot.getLong("positionMs") ?: 0L
                val durationMs = snapshot.getLong("durationMs") ?: 0L
                val listeners = snapshot.getLong("activeListeners")?.toInt() ?: 1
                val action = snapshot.getString("action") ?: "PROGRESS"
                val actionTimestamp = snapshot.getLong("actionTimestamp") ?: 0L

                val isExplicitAction = actionTimestamp > lastHandledActionTimestamp &&
                        action in listOf("PLAY", "PAUSE", "SEEK", "SONG_CHANGED")
                if (isExplicitAction) {
                    lastHandledActionTimestamp = actionTimestamp
                }

                // Smooth latency compensation:
                // Only compensate slight transit time (+80ms) when playing continuous audio.
                // For SEEK and PAUSE, keep position exact.
                val effectivePositionMs = if (isPlaying && positionMs > 0L && action != "SEEK") {
                    (positionMs + 80L).coerceAtMost(if (durationMs > 0L) durationMs else Long.MAX_VALUE)
                } else {
                    positionMs.coerceAtLeast(0L)
                }

                _cloudState.update {
                    it.copy(
                        syncedTitle = title,
                        syncedArtist = artist,
                        syncedDurationMs = durationMs,
                        syncedPositionMs = effectivePositionMs,
                        isHostPlaying = isPlaying,
                        activeListeners = listeners
                    )
                }

                if (title.isBlank()) return@addSnapshotListener

                val hostIp = snapshot.getString("hostIp") ?: ""
                val hostPort = snapshot.getLong("hostPort")?.toInt() ?: ListenTogetherSyncManager.DEFAULT_HTTP_PORT

                // 1. Strict exact title matching (Never loosely match other personal tracks from local library!)
                val playlist = playerMgr.getPlaylist()
                val matchedSong = playlist.find { titlesMatch(it.title, title) }

                if (matchedSong != null) {
                    val curSong = playerMgr.state.value.currentSong
                    val isTrackDifferent = curSong == null || curSong.id != matchedSong.id || !titlesMatch(curSong.title, matchedSong.title)

                    if (isTrackDifferent) {
                        playerMgr.playSong(matchedSong, autoPlay = isPlaying, initialPositionMs = effectivePositionMs, isSyncCommand = true)
                    } else {
                        if (isPlaying && !playerMgr.state.value.isPlaying) {
                            playerMgr.syncPlay()
                        } else if (!isPlaying && playerMgr.state.value.isPlaying) {
                            playerMgr.syncPause()
                        }

                        if (action == "SEEK" || (isExplicitAction && action == "PLAY")) {
                            playerMgr.syncSeekTo(effectivePositionMs)
                        } else {
                            val curPos = playerMgr.state.value.currentPositionMs
                            val drift = abs(curPos - effectivePositionMs)
                            if (drift > 1000L && effectivePositionMs >= 0L) {
                                playerMgr.syncSeekTo(effectivePositionMs)
                            }
                        }
                    }
                } else {
                    val myLocalIp = ListenTogetherSyncManager.getInstance(context).getDeviceLocalIp()
                    val sameSubnet = isSameSubnet(myLocalIp, hostIp)

                    if (sameSubnet && hostIp.isNotEmpty()) {
                        // 2. Stream directly from host if on local Wi-Fi or Hotspot network
                        val encodedTitle = try { java.net.URLEncoder.encode(title, "UTF-8") } catch (_: Throwable) { "stream" }
                        val streamUrl = "http://$hostIp:$hostPort/audio?song=$encodedTitle"
                        val streamedSong = Song(
                            id = 999999L,
                            title = title.ifEmpty { "Host Stream" },
                            artist = artist.ifEmpty { "Party Host" },
                            album = "Cloud Party",
                            durationMs = durationMs,
                            uri = android.net.Uri.parse(streamUrl),
                            path = "",
                            isDemoTrack = false
                        )

                        val curSong = playerMgr.state.value.currentSong
                        val isTrackDifferent = curSong == null || curSong.id != 999999L || !titlesMatch(curSong.title, title) || curSong.uri.toString() != streamUrl

                        if (isTrackDifferent) {
                            playerMgr.playSong(streamedSong, autoPlay = isPlaying, initialPositionMs = effectivePositionMs, isSyncCommand = true)
                        } else {
                            if (isPlaying && !playerMgr.state.value.isPlaying) {
                                playerMgr.syncPlay()
                            } else if (!isPlaying && playerMgr.state.value.isPlaying) {
                                playerMgr.syncPause()
                            }

                            if (action == "SEEK" || (isExplicitAction && action == "PLAY")) {
                                playerMgr.syncSeekTo(effectivePositionMs)
                            } else {
                                val curPos = playerMgr.state.value.currentPositionMs
                                val drift = abs(curPos - effectivePositionMs)
                                if (drift > 1000L && effectivePositionMs >= 0L) {
                                    playerMgr.syncSeekTo(effectivePositionMs)
                                }
                            }
                        }
                    } else {
                        // 3. Update synchronized virtual player (never plays an unrelated local song from friend's phone)
                        playerMgr.setVirtualSyncedSong(
                            title = title,
                            artist = artist,
                            durationMs = durationMs,
                            positionMs = effectivePositionMs,
                            isPlaying = isPlaying
                        )
                    }
                }
            }
    }

    private fun titlesMatch(title1: String, title2: String): Boolean {
        val t1 = title1.trim().lowercase().removeSuffix(".mp3").removeSuffix(".m4a").removeSuffix(".flac").removeSuffix(".wav").trim()
        val t2 = title2.trim().lowercase().removeSuffix(".mp3").removeSuffix(".m4a").removeSuffix(".flac").removeSuffix(".wav").trim()
        if (t1.isEmpty() || t2.isEmpty()) return false
        if (t1 == t2) return true
        if (t1.length >= 3 && t2.length >= 3) {
            if (t1.contains(t2) || t2.contains(t1)) return true
        }
        return false
    }

    @Volatile
    private var isProgressUpdateInProgress = false

    /**
     * Broadcast host periodic progress to Firestore room without altering user action
     */
    fun notifyHostProgress(isPlaying: Boolean, positionMs: Long, durationMs: Long? = null) {
        if (!isHostMode || activeRoomPin == null) return
        val pin = activeRoomPin ?: return
        if (isProgressUpdateInProgress) return
        val now = System.currentTimeMillis()

        scope.launch {
            try {
                isProgressUpdateInProgress = true
                val updateMap = mutableMapOf<String, Any>(
                    "isPlaying" to isPlaying,
                    "positionMs" to positionMs.coerceAtLeast(0L).toInt(),
                    "action" to "PROGRESS",
                    "sentTimestamp" to now,
                    "seq" to ++hostActionSequence
                )
                if (durationMs != null && durationMs > 0L) {
                    updateMap["durationMs"] = durationMs.toInt()
                }
                getSafeFirestore()?.collection(COLLECTION_ROOMS)?.document(pin)?.update(updateMap)
            } catch (t: Throwable) {
                Log.w(TAG, "Failed to update cloud progress: ${t.message}")
            } finally {
                isProgressUpdateInProgress = false
            }
        }
    }

    /**
     * Broadcast host playback changes to Firestore room
     */
    fun notifyHostPlaybackChanged(
        isPlaying: Boolean,
        positionMs: Long,
        durationMs: Long? = null,
        action: String? = null
    ) {
        if (!isHostMode || activeRoomPin == null) return
        val pin = activeRoomPin ?: return
        val senderUid = getCurrentUser()?.uid ?: getOrCreateDeviceId()
        val now = System.currentTimeMillis()
        val resolvedAction = action ?: (if (isPlaying) "PLAY" else "PAUSE")

        scope.launch {
            try {
                val updateMap = mutableMapOf<String, Any>(
                    "isPlaying" to isPlaying,
                    "positionMs" to positionMs.coerceAtLeast(0L).toInt(),
                    "action" to resolvedAction,
                    "actionSender" to senderUid,
                    "actionPositionMs" to positionMs.coerceAtLeast(0L).toInt(),
                    "actionTimestamp" to now,
                    "sentTimestamp" to now,
                    "seq" to ++hostActionSequence
                )
                if (durationMs != null && durationMs > 0L) {
                    updateMap["durationMs"] = durationMs.toInt()
                }
                getSafeFirestore()?.collection(COLLECTION_ROOMS)?.document(pin)?.update(updateMap)
            } catch (t: Throwable) {
                Log.w(TAG, "Failed to update cloud playback: ${t.message}")
            }
        }
    }

    fun notifyHostSongChanged(song: Song?, isPlaying: Boolean = true, positionMs: Long = 0L) {
        if (!isHostMode || activeRoomPin == null || song == null) return
        val pin = activeRoomPin ?: return
        val senderUid = getCurrentUser()?.uid ?: getOrCreateDeviceId()
        val now = System.currentTimeMillis()

        scope.launch {
            try {
                getSafeFirestore()?.collection(COLLECTION_ROOMS)?.document(pin)?.update(
                    mapOf(
                        "songTitle" to song.title,
                        "artist" to song.artist,
                        "durationMs" to song.durationMs.toInt(),
                        "positionMs" to positionMs.coerceAtLeast(0L).toInt(),
                        "isPlaying" to isPlaying,
                        "action" to "SONG_CHANGED",
                        "actionSender" to senderUid,
                        "actionPositionMs" to positionMs.coerceAtLeast(0L).toInt(),
                        "actionTimestamp" to now,
                        "sentTimestamp" to now,
                        "seq" to ++hostActionSequence
                    )
                )
            } catch (t: Throwable) {
                Log.w(TAG, "Failed to update cloud song: ${t.message}")
            }
        }
    }

    /**
     * Send party playback action across the cloud (HOST ONLY)
     */
    fun sendPartyAction(action: String, targetPositionMs: Long = 0L, songTitle: String? = null) {
        if (!isHostMode) {
            Log.d(TAG, "sendPartyAction ignored: Only host can control party playback")
            return
        }
        val pin = activeRoomPin ?: return
        val senderUid = getCurrentUser()?.uid ?: getOrCreateDeviceId()

        scope.launch {
            try {
                val updates = hashMapOf<String, Any>(
                    "action" to action,
                    "actionSender" to senderUid,
                    "actionPositionMs" to targetPositionMs.coerceAtLeast(0L).toInt(),
                    "actionTimestamp" to System.currentTimeMillis(),
                    "seq" to ++hostActionSequence,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
                if (songTitle != null) {
                    updates["actionSongTitle"] = songTitle
                }
                if (action == "PLAY") {
                    updates["isPlaying"] = true
                } else if (action == "PAUSE") {
                    updates["isPlaying"] = false
                } else if (action == "SEEK") {
                    updates["positionMs"] = targetPositionMs.coerceAtLeast(0L).toInt()
                }
                getSafeFirestore()?.collection(COLLECTION_ROOMS)?.document(pin)?.update(updates)
                Log.d(TAG, "Sent party action: $action to room $pin")
            } catch (t: Throwable) {
                Log.w(TAG, "Failed to send party action $action: ${t.message}")
            }
        }
    }

    fun leaveOrStopSession() {
        roomListenerRegistration?.remove()
        roomListenerRegistration = null
        lastHandledSeq = 0L
        lastHandledActionTimestamp = 0L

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
                        docRef?.delete()?.await()
                    } else {
                        docRef?.update("activeListeners", FieldValue.increment(-1))?.await()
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
                val resId = activity.resources.getIdentifier("default_web_client_id", "string", activity.packageName)
                val serverClientId = if (resId != 0) {
                    try { activity.getString(resId) } catch (t: Throwable) { "616018747202-4qddud4uvrd14qb7ja23br47rpgt7fuj.apps.googleusercontent.com" }
                } else {
                    "616018747202-4qddud4uvrd14qb7ja23br47rpgt7fuj.apps.googleusercontent.com"
                }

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
