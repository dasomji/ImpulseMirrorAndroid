package io.github.dasomji.impulsemirror.ui

import java.time.Instant
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flow

/** A coarse clock for screens whose copy depends on "now" (today, greetings, pause expiry). */
fun ticker(periodMillis: Long = 30_000): Flow<Instant> = flow {
    while (true) {
        emit(Instant.now())
        delay(periodMillis)
    }
}
