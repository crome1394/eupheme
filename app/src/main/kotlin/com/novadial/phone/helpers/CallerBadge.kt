package com.novadial.phone.helpers

import android.os.Build
import android.telecom.Call
import android.telecom.Connection
import androidx.annotation.StringRes
import com.novadial.phone.R

/**
 * What the call screen says about a caller's number. Carriers check that a caller is allowed to use
 * the number it shows (STIR/SHAKEN) and Android passes on the result: a failed check usually means
 * the number is spoofed.
 */
object CallerBadge {
    enum class Kind { VERIFIED, WARNING }

    class Badge(@StringRes val text: Int, val kind: Kind, val args: List<Any> = emptyList())

    /** People reported the number to the FTC for unwanted calls. */
    fun forReport(report: SpamReports.Report?): Badge? = report?.let {
        Badge(R.string.caller_reported_spam, Kind.WARNING, listOf(it.count, it.lastDay.format(SHORT_DATE)))
    }

    private val SHORT_DATE = java.time.format.DateTimeFormatter.ofPattern("MMM d")

    fun forVerification(status: Int): Badge? = when (status) {
        Connection.VERIFICATION_STATUS_PASSED -> Badge(R.string.caller_verified, Kind.VERIFIED)
        Connection.VERIFICATION_STATUS_FAILED -> Badge(R.string.caller_failed_verification, Kind.WARNING)
        else -> null
    }

    /** The carrier's verdict on an incoming call's number, when it gave one (Android 11 and later). */
    fun forCall(call: Call?): Badge? {
        val details = call?.details ?: return null
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.R || details.callDirection != Call.Details.DIRECTION_INCOMING) return null
        return forVerification(details.callerNumberVerificationStatus)
    }
}
