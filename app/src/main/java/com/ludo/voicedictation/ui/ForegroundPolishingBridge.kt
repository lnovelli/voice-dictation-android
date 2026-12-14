package com.ludo.voicedictation.ui

import android.app.Activity
import android.content.Context
import android.content.Intent
import androidx.annotation.MainThread
import com.ludo.voicedictation.asr.SpeechEngine
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.withTimeoutOrNull
import java.lang.ref.WeakReference
import java.util.UUID

/** Opens the one visible foreground surface required by on-device polishing. */
object ForegroundPolishingBridge {
    private const val TOKEN_EXTRA = "com.ludo.voicedictation.ui.foreground_polishing_token"
    private const val FOCUS_TIMEOUT_MS = 2_000L
    private const val STOP_TIMEOUT_MS = 1_000L

    class Handle internal constructor(internal val token: String)

    private class Request(val token: String, val appContext: Context) {
        val focused = CompletableDeferred<Unit>()
        val stopped = CompletableDeferred<Unit>()
        var activity: WeakReference<ForegroundPolishingActivity>? = null
        var bridgeClosing = false
        var cancellationDelivered = false
        var resumed = false
        var windowFocused = false
    }

    private var request: Request? = null

    @MainThread
    suspend fun open(context: Context): Handle? {
        if (request != null) return null

        val current = Request(UUID.randomUUID().toString(), context.applicationContext)
        request = current
        val intent = Intent(context, ForegroundPolishingActivity::class.java).apply {
            putExtra(TOKEN_EXTRA, current.token)
            if (context !is Activity) addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }

        try {
            context.startActivity(intent)
        } catch (_: RuntimeException) {
            current.stopped.complete(Unit)
            clear(current)
            return null
        }

        val ready = try {
            withTimeoutOrNull(FOCUS_TIMEOUT_MS) {
                current.focused.await()
                Unit
            } != null
        } catch (cancelled: CancellationException) {
            abandon(current)
            throw cancelled
        }
        if (ready && request === current) return Handle(current.token)

        abandon(current)
        return null
    }

    @MainThread
    suspend fun close(handle: Handle) {
        val current = request?.takeIf { it.token == handle.token } ?: return
        current.bridgeClosing = true
        current.activity?.get()?.finish()
            ?: run {
                current.stopped.complete(Unit)
                clear(current)
                return
            }
        withTimeoutOrNull(STOP_TIMEOUT_MS) { current.stopped.await() }
        // Tokens make any late lifecycle callbacks harmless; never leave the bridge wedged.
        clear(current)
    }

    internal fun token(intent: Intent): String? = intent.getStringExtra(TOKEN_EXTRA)

    internal fun attach(activity: ForegroundPolishingActivity, token: String): Boolean {
        val current = request?.takeIf { it.token == token && !it.bridgeClosing } ?: return false
        current.activity = WeakReference(activity)
        updateReady(current)
        return true
    }

    internal fun resumed(activity: ForegroundPolishingActivity, token: String) {
        val current = request?.takeIf { it.token == token } ?: return
        if (current.activity?.get() !== activity) return
        current.resumed = true
        updateReady(current)
    }

    internal fun focusChanged(activity: ForegroundPolishingActivity, token: String, focused: Boolean) {
        val current = request?.takeIf { it.token == token } ?: return
        if (current.activity?.get() !== activity) return
        current.windowFocused = focused
        updateReady(current)
    }

    internal fun cancelFromUser(activity: ForegroundPolishingActivity, token: String) {
        val current = request?.takeIf { it.token == token } ?: return
        if (current.activity?.get() !== activity) return
        cancelActiveRecording(current)
        activity.finish()
    }

    internal fun stopped(activity: ForegroundPolishingActivity, token: String) {
        val current = request?.takeIf { it.token == token } ?: return
        if (current.activity?.get() !== activity) return
        if (!current.bridgeClosing) cancelActiveRecording(current)
        current.stopped.complete(Unit)
        clear(current)
    }

    private fun updateReady(current: Request) {
        if (current.resumed && current.windowFocused && !current.bridgeClosing) {
            current.focused.complete(Unit)
        }
    }

    private fun cancelActiveRecording(current: Request) {
        if (current.cancellationDelivered || request !== current) return
        current.cancellationDelivered = true
        SpeechEngine.getInstance(current.appContext).cancelRecording()
    }

    private fun abandon(current: Request) {
        current.bridgeClosing = true
        current.activity?.get()?.finish()
        current.focused.completeExceptionally(IllegalStateException())
        current.stopped.complete(Unit)
        clear(current)
    }

    private fun clear(current: Request) {
        if (request === current) request = null
    }
}
