package com.novadial.phone.helpers

import android.provider.CallLog.Calls

/** Call totals for one contact, counted the same way as the call details screen. */
object CallStats {
    data class Counts(val total: Int, val incoming: Int, val outgoing: Int, val missed: Int, val talkedSeconds: Int)

    /** [calls] are (CallLog type, duration in seconds) pairs. */
    fun count(calls: List<Pair<Int, Int>>): Counts = Counts(
        total = calls.size,
        incoming = calls.count { it.first == Calls.INCOMING_TYPE || it.first == Calls.ANSWERED_EXTERNALLY_TYPE },
        outgoing = calls.count { it.first == Calls.OUTGOING_TYPE },
        missed = calls.count { it.first == Calls.MISSED_TYPE || it.first == Calls.REJECTED_TYPE || it.first == Calls.BLOCKED_TYPE },
        talkedSeconds = calls.sumOf { it.second.coerceAtLeast(0) }
    )
}
