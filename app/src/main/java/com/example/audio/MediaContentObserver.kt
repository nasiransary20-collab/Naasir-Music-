package com.example.audio

import android.content.Context
import android.database.ContentObserver
import android.net.Uri
import android.os.Handler
import android.os.Looper
import android.provider.MediaStore
import android.util.Log
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

/**
 * Real-time MediaStore ContentObserver that automatically detects when new songs
 * are added or downloaded to device storage, debounces bursts, and triggers
 * silent incremental Room DB synchronization.
 */
class MediaContentObserver(
    private val context: Context,
    private val coroutineScope: CoroutineScope,
    private val onMediaChanged: suspend () -> Unit
) : ContentObserver(Handler(Looper.getMainLooper())) {

    private val observerLock = Any()
    private var debounceJob: Job? = null
    @Volatile
    private var isRegistered = false
    @Volatile
    private var isDisposed = false

    override fun onChange(selfChange: Boolean) {
        handleMediaChange(selfChange = selfChange, uri = null)
    }

    override fun onChange(selfChange: Boolean, uri: Uri?) {
        handleMediaChange(selfChange = selfChange, uri = uri)
    }

    private fun handleMediaChange(selfChange: Boolean, uri: Uri?) {
        if (isDisposed) return
        Log.d(TAG, "MediaStore audio change detected: uri=$uri, selfChange=$selfChange")
        // Coalesce rapid MediaStore copy/download bursts (~1.8s) so partial file writes settle first
        synchronized(observerLock) {
            if (isDisposed || !isRegistered) return
            debounceJob?.cancel()
            debounceJob = coroutineScope.launch {
                delay(1800L)
                if (isDisposed || !isRegistered) return@launch
                try {
                    onMediaChanged()
                } catch (t: Throwable) {
                    Log.e(TAG, "Error in onMediaChanged: ${t.message}", t)
                }
            }
        }
    }

    fun register() {
        synchronized(observerLock) {
            if (!isRegistered && !isDisposed) {
                try {
                    context.contentResolver.registerContentObserver(
                        MediaStore.Audio.Media.EXTERNAL_CONTENT_URI,
                        true,
                        this
                    )
                    isRegistered = true
                    Log.d(TAG, "MediaContentObserver registered successfully")
                } catch (e: Exception) {
                    Log.e(TAG, "Failed to register MediaContentObserver: ${e.message}", e)
                }
            }
        }
    }

    fun unregister() {
        synchronized(observerLock) {
            isDisposed = true
            debounceJob?.cancel()
            debounceJob = null
            if (isRegistered) {
                try {
                    context.contentResolver.unregisterContentObserver(this)
                    Log.d(TAG, "MediaContentObserver unregistered successfully")
                } catch (e: Exception) {
                    Log.e(TAG, "Failed to unregister MediaContentObserver: ${e.message}", e)
                } finally {
                    isRegistered = false
                }
            }
        }
    }

    companion object {
        private const val TAG = "MediaContentObserver"
    }
}
