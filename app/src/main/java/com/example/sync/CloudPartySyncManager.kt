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
import kotlin.math.abs

data class CloudPartyState(
    val isSignedIn: Boolean = false,
    val userEmail: String? = null,
    val userName: String? = null,
    val isHostingCloud: Boolean = false,
    val isJoinedCloud: Boolean = false,
    val activeRoomPin: String = "",
    val syncedTitle: String = "",
    val syncedArtist: String = "",
    val isHostPlaying: Boolean = false,
    val statusMessage: String = "Ready"
)

/**
 * Cloud Party Sync Manager for Listen Together across the INTERNET:
 * Uses Firebase Firestore real-time snapshot listeners to sync playback across cities / networks,
 * bypassing cellular carrier-grade NATs and firewalls completely.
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

    private fun ensureFirebase(context: Context) {
        try {
            if (FirebaseApp.getApps(context).isEmpty()) {
                FirebaseApp.initializeApp(context)
            }
        } catch (t: Throwable) {
            Log.w(TAG, "Firebase initialization error: ${t.message}")
        }
    }

    private fun getSafeAuth(): FirebaseAuth? {
        return try {
            ensureFirebase(context)
            FirebaseAuth.getInstance()
        } catch (t: Throwable) {
            Log.w(TAG, "FirebaseAuth unavailable: ${t.message}")
            null
        }
    }

    private fun getSafeFirestore(): FirebaseFirestore? {
        return try {
            ensureFirebase(context)
            val databaseId = try {
                context.getString(R.string.firestore_database_id)
            } catch (_: Throwable) {
                ""
            }
            if (databaseId.isNotEmpty()) {
                val app = FirebaseApp.getInstance()
                FirebaseFirestore.getInstance(app, databaseId)
            } else {
                FirebaseFirestore.getInstance()
            }
        } catch (t: Throwable) {
            Log.w(TAG, "FirebaseFirestore unavailable: ${t.message}")
            null
        }
    }

    private val _cloudState = MutableStateFlow(CloudPartyState())
    val cloudState: StateFlow<CloudPartyState> = _cloudState.asStateFlow()

    private var roomListenerRegistration: ListenerRegistration? = null
    @Volatile
    private var activeRoomPin: String? = null
    @Volatile
    private var isHostMode: Boolean = false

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
     * Interactive Google Sign-In using Credential Manager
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

    /**
     * Start hosting a Cloud Party over the Internet using Firestore
     */
    fun startCloudHosting(roomPin: String, currentSong: Song?) {
        val user = getSafeAuth()?.currentUser ?: return
        leaveOrStopSession()

        isHostMode = true
        activeRoomPin = roomPin

        val playerMgr = AudioPlayerManager.getInstance(context)
        val isPlaying = playerMgr.state.value.isPlaying
        val positionMs = playerMgr.state.value.currentPositionMs

        val roomData = hashMapOf(
            "roomPin" to roomPin,
            "hostUid" to user.uid,
            "hostName" to (user.displayName ?: "Host"),
            "songTitle" to (currentSong?.title ?: "No Song"),
            "artist" to (currentSong?.artist ?: ""),
            "durationMs" to (currentSong?.durationMs ?: 0L).toInt(),
            "positionMs" to positionMs.toInt(),
            "isPlaying" to isPlaying,
            "activeListeners" to 1,
            "createdAt" to FieldValue.serverTimestamp(),
            "updatedAt" to FieldValue.serverTimestamp()
        )

        scope.launch {
            try {
                getSafeFirestore()?.collection(COLLECTION_ROOMS)?.document(roomPin)?.set(roomData)?.await()
                _cloudState.update {
                    it.copy(
                        isHostingCloud = true,
                        isJoinedCloud = false,
                        activeRoomPin = roomPin,
                        syncedTitle = currentSong?.title ?: "",
                        syncedArtist = currentSong?.artist ?: "",
                        statusMessage = "Cloud Party Active (PIN: $roomPin)"
                    )
                }
                Log.i(TAG, "Created Cloud Party room $roomPin on Firestore")
            } catch (t: Throwable) {
                Log.e(TAG, "Failed to create cloud party: ${t.message}", t)
            }
        }
    }

    /**
     * Join an existing Cloud Party over the Internet using 4-digit PIN
     */
    fun joinCloudParty(roomPin: String, onComplete: (Boolean, String) -> Unit) {
        val user = getSafeAuth()?.currentUser
        if (user == null) {
            onComplete(false, "Please sign in with Google to use Internet Sync")
            return
        }

        leaveOrStopSession()
        isHostMode = false
        activeRoomPin = roomPin

        scope.launch {
            try {
                val firestore = getSafeFirestore()
                if (firestore == null) {
                    withContext(Dispatchers.Main) {
                        onComplete(false, "Cloud party service unavailable")
                    }
                    return@launch
                }
                val docRef = firestore.collection(COLLECTION_ROOMS).document(roomPin)
                val snapshot = docRef.get().await()

                if (!snapshot.exists()) {
                    withContext(Dispatchers.Main) {
                        onComplete(false, "Room PIN $roomPin not found on Cloud")
                    }
                    return@launch
                }

                // Increment active listeners
                try {
                    docRef.update("activeListeners", FieldValue.increment(1))
                } catch (_: Throwable) {}

                withContext(Dispatchers.Main) {
                    _cloudState.update {
                        it.copy(
                            isJoinedCloud = true,
                            isHostingCloud = false,
                            activeRoomPin = roomPin,
                            statusMessage = "Connected to Internet Party ($roomPin)"
                        )
                    }
                    onComplete(true, "Connected to Cloud Party!")
                }

                // Attach real-time snapshot listener
                attachCloudListener(roomPin)
            } catch (t: Throwable) {
                Log.e(TAG, "Error joining cloud party: ${t.message}", t)
                withContext(Dispatchers.Main) {
                    onComplete(false, "Failed to join: ${t.message}")
                }
            }
        }
    }

    private fun attachCloudListener(roomPin: String) {
        roomListenerRegistration?.remove()
        val firestore = getSafeFirestore() ?: return
        val playerMgr = AudioPlayerManager.getInstance(context)

        roomListenerRegistration = firestore.collection(COLLECTION_ROOMS).document(roomPin)
            .addSnapshotListener { snapshot, error ->
                if (error != null) {
                    Log.w(TAG, "Cloud listener error: ${error.message}")
                    return@addSnapshotListener
                }

                if (snapshot == null || !snapshot.exists()) {
                    leaveOrStopSession()
                    return@addSnapshotListener
                }

                val title = snapshot.getString("songTitle") ?: ""
                val artist = snapshot.getString("artist") ?: ""
                val isPlaying = snapshot.getBoolean("isPlaying") ?: false
                val positionMs = snapshot.getLong("positionMs") ?: 0L

                _cloudState.update {
                    it.copy(
                        syncedTitle = title,
                        syncedArtist = artist,
                        isHostPlaying = isPlaying
                    )
                }

                // Match local song with same title and synchronize playback state
                val matchedSong = playerMgr.getPlaylist().find { it.title.equals(title, ignoreCase = true) }
                if (matchedSong != null && playerMgr.state.value.currentSong?.id != matchedSong.id) {
                    playerMgr.playSong(matchedSong, autoPlay = isPlaying)
                    if (positionMs > 0) {
                        playerMgr.seekTo(positionMs)
                    }
                } else {
                    if (isPlaying && !playerMgr.state.value.isPlaying) {
                        playerMgr.play()
                    } else if (!isPlaying && playerMgr.state.value.isPlaying) {
                        playerMgr.pause()
                    }

                    val curPos = playerMgr.state.value.currentPositionMs
                    if (abs(curPos - positionMs) > 1200L && positionMs > 0L) {
                        playerMgr.seekTo(positionMs)
                    }
                }
            }
    }

    /**
     * Broadcast host playback changes to Firestore room
     */
    fun notifyHostPlaybackChanged(isPlaying: Boolean, positionMs: Long) {
        if (!isHostMode || activeRoomPin == null) return
        val pin = activeRoomPin ?: return

        scope.launch {
            try {
                getSafeFirestore()?.collection(COLLECTION_ROOMS)?.document(pin)?.update(
                    mapOf(
                        "isPlaying" to isPlaying,
                        "positionMs" to positionMs.toInt(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
            } catch (t: Throwable) {
                Log.w(TAG, "Failed to update cloud playback: ${t.message}")
            }
        }
    }

    fun notifyHostSongChanged(song: Song?) {
        if (!isHostMode || activeRoomPin == null || song == null) return
        val pin = activeRoomPin ?: return

        scope.launch {
            try {
                getSafeFirestore()?.collection(COLLECTION_ROOMS)?.document(pin)?.update(
                    mapOf(
                        "songTitle" to song.title,
                        "artist" to song.artist,
                        "durationMs" to song.durationMs.toInt(),
                        "positionMs" to 0,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
            } catch (t: Throwable) {
                Log.w(TAG, "Failed to update cloud song: ${t.message}")
            }
        }
    }

    fun leaveOrStopSession() {
        roomListenerRegistration?.remove()
        roomListenerRegistration = null

        val pin = activeRoomPin
        val wasHost = isHostMode
        activeRoomPin = null
        isHostMode = false

        if (pin != null && wasHost) {
            scope.launch {
                try {
                    getSafeFirestore()?.collection(COLLECTION_ROOMS)?.document(pin)?.delete()?.await()
                } catch (_: Throwable) {}
            }
        }

        _cloudState.update {
            it.copy(
                isHostingCloud = false,
                isJoinedCloud = false,
                activeRoomPin = "",
                statusMessage = "Ready"
            )
        }
    }
}
