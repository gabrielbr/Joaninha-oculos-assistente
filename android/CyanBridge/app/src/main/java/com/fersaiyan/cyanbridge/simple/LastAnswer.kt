package com.fersaiyan.cyanbridge.simple

import android.os.SystemClock
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/**
 * The last answer she heard, kept in memory for a few minutes so "Ouvir de novo" can repeat it
 * without a new photo or a new question. Never written to disk.
 */
object LastAnswer {
    data class Answer(val text: String, val at: Long)

    private val state = MutableStateFlow<Answer?>(null)
    val answer: StateFlow<Answer?> = state.asStateFlow()

    fun record(text: String, now: Long = SystemClock.elapsedRealtime()) {
        if (text.isNotBlank()) state.value = Answer(text, now)
    }

    /** The answer while it is still fresh; null after [KEEP_MS]. */
    fun fresh(now: Long = SystemClock.elapsedRealtime()): String? =
        state.value?.takeIf { now - it.at <= KEEP_MS }?.text

    fun clear() { state.value = null }

    const val KEEP_MS = 3 * 60 * 1000L
}
