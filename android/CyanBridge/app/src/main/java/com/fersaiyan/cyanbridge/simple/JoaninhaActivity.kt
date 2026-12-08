package com.fersaiyan.cyanbridge.simple

import android.os.SystemClock
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/**
 * What Joaninha is doing right now, shown on the simple home as the four dots (brand graphic
 * device, brand/01 Brand/device). The question pipeline reports it; nothing here changes behaviour.
 *
 * Reports can be missed (an error spoken instead of an answer, a cancelled question), so a state
 * the pipeline forgets ends on its own after [stalenessLimitMs].
 */
object JoaninhaActivity {
    enum class Phase { IDLE, LISTENING, THINKING, SPEAKING, DONE }

    private val state = MutableStateFlow(Phase.IDLE)
    val phase: StateFlow<Phase> = state.asStateFlow()
    @Volatile private var since = 0L

    fun listening() = set(Phase.LISTENING)
    fun thinking() = set(Phase.THINKING)
    fun speaking() = set(Phase.SPEAKING)
    /** An answer ended; the dots show "Pronto" briefly, then the home buttons return. */
    fun done() { if (state.value != Phase.IDLE) set(Phase.DONE) }
    fun idle() = set(Phase.IDLE)

    /** Called by the waiting card's clock: ends DONE after a moment and any state that was never closed. */
    fun expireIfStale(now: Long = SystemClock.elapsedRealtime()) {
        val current = state.value
        if (current != Phase.IDLE && now - since > stalenessLimitMs(current)) set(Phase.IDLE)
    }

    fun stalenessLimitMs(phase: Phase): Long = when (phase) {
        Phase.IDLE -> Long.MAX_VALUE
        Phase.DONE -> 1_500L
        Phase.LISTENING -> 30_000L
        Phase.THINKING -> 45_000L
        Phase.SPEAKING -> 120_000L
    }

    private fun set(phase: Phase) {
        since = SystemClock.elapsedRealtime()
        state.value = phase
    }
}
