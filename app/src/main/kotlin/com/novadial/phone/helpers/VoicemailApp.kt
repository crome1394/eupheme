package com.novadial.phone.helpers

import android.content.Context
import android.content.Intent
import com.novadial.phone.R
import com.novadial.phone.extensions.config

/** The app the optional Voicemail tab opens, such as a carrier's visual voicemail app. */
object VoicemailApp {
    /** Every app with a launcher icon, as package to name: likely voicemail apps first, then by name. */
    fun installed(context: Context): List<Pair<String, String>> {
        val pm = context.packageManager
        val launcher = Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER)
        return pm.queryIntentActivities(launcher, 0)
            .map { it.activityInfo.packageName to it.loadLabel(pm).toString() }
            .filter { it.first.removeSuffix(".debug") != context.packageName.removeSuffix(".debug") }
            .distinctBy { it.first }
            .sortedWith(compareBy({ !looksLikeVoicemail(it) }, { it.second.lowercase() }))
    }

    private fun looksLikeVoicemail(app: Pair<String, String>) =
        listOf("voicemail", "vvm", "voice mail").any { app.first.contains(it, true) || app.second.contains(it, true) }

    /** The chosen app's launch intent, or null when none is chosen or it is no longer installed. */
    fun launchIntent(context: Context): Intent? =
        context.config.voicemailApp.takeIf { it.isNotEmpty() }
            ?.let { context.packageManager.getLaunchIntentForPackage(it) }

    fun label(context: Context): String {
        val pkg = context.config.voicemailApp
        if (pkg.isEmpty()) return context.getString(R.string.voicemail_tab_off)
        return runCatching {
            context.packageManager.getApplicationLabel(context.packageManager.getApplicationInfo(pkg, 0)).toString()
        }.getOrDefault(pkg)
    }
}
