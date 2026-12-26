package com.personal.candadoweb.service

import android.os.SystemClock

// En memoria: si el proceso muere, vuelve a quedar bloqueado.
object GraceWindow {
    private var until = 0L
    fun open() { until = SystemClock.elapsedRealtime() + 60_000 }
    fun remaining() = (until - SystemClock.elapsedRealtime()).coerceAtLeast(0)
}
