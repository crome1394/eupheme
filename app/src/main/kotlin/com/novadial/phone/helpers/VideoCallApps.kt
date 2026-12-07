package com.novadial.phone.helpers

import android.app.Activity
import android.content.ActivityNotFoundException
import android.content.ContentUris
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.provider.ContactsContract
import android.provider.ContactsContract.Data
import com.novadial.phone.R
import com.novadial.phone.extensions.config
import org.fossify.commons.dialogs.RadioGroupDialog
import org.fossify.commons.extensions.toast
import org.fossify.commons.models.RadioItem

/**
 * Starts the video-call button's call in the app chosen in Settings.
 *
 * Messaging apps that sync with the address book (WhatsApp, Telegram, Signal) add a "video call"
 * data row to each contact they know. Opening that row is how the system Contacts app starts their
 * video calls, and it works the same whichever account (Google, CardDAV, device) holds the contact.
 */
object VideoCallApps {

    const val PHONE = "phone"
    const val ASK = "ask"

    data class App(val id: String, val name: String, val packageName: String, val mimeType: String)

    val APPS = listOf(
        App("whatsapp", "WhatsApp", "com.whatsapp", "vnd.android.cursor.item/vnd.com.whatsapp.video.call"),
        App("whatsapp_business", "WhatsApp Business", "com.whatsapp.w4b", "vnd.android.cursor.item/vnd.com.whatsapp.w4b.video.call"),
        App("telegram", "Telegram", "org.telegram.messenger", "vnd.android.cursor.item/vnd.org.telegram.messenger.android.call.video"),
        App("signal", "Signal", "org.thoughtcrime.securesms", "vnd.android.cursor.item/vnd.org.thoughtcrime.securesms.videocall")
    )

    fun installed(context: Context): List<App> = APPS.filter { app ->
        try {
            context.packageManager.getPackageInfo(app.packageName, 0)
            true
        } catch (ignored: PackageManager.NameNotFoundException) {
            false
        }
    }

    fun label(context: Context, choice: String): String = when (choice) {
        PHONE -> context.getString(R.string.video_call_carrier)
        ASK -> context.getString(R.string.video_call_ask)
        else -> APPS.firstOrNull { it.id == choice }?.name ?: context.getString(R.string.video_call_carrier)
    }

    /**
     * Starts a video call with [phoneNumber] (and the contact [contactId], when known) in the chosen
     * app. [carrierVideoCall] is the phone's own video call, used for "Phone".
     */
    fun start(activity: Activity, contactId: Long?, phoneNumber: String, carrierVideoCall: () -> Unit) {
        val choice = activity.config.videoCallApp
        if (choice == PHONE) {
            carrierVideoCall()
            return
        }
        val id = contactId?.takeIf { it > 0 } ?: lookupContactId(activity, phoneNumber)
        val rows = if (id != null) videoRows(activity, id) else emptyList()
        if (choice == ASK) {
            askAndStart(activity, rows, carrierVideoCall)
            return
        }
        val app = APPS.firstOrNull { it.id == choice }
        val row = rows.firstOrNull { it.first.id == choice }
        when {
            app == null -> carrierVideoCall()
            row == null -> activity.toast(activity.getString(R.string.video_call_unavailable, app.name))
            else -> open(activity, row.first, row.second)
        }
    }

    private fun askAndStart(activity: Activity, rows: List<Pair<App, Long>>, carrierVideoCall: () -> Unit) {
        val items = arrayListOf(RadioItem(0, activity.getString(R.string.video_call_carrier)))
        rows.forEachIndexed { index, (app, _) -> items.add(RadioItem(index + 1, app.name)) }
        RadioGroupDialog(activity, items, -1) { selected ->
            val index = selected as Int
            if (index == 0) carrierVideoCall() else rows[index - 1].let { (app, dataId) -> open(activity, app, dataId) }
        }
    }

    private fun open(activity: Activity, app: App, dataId: Long) {
        val intent = Intent(Intent.ACTION_VIEW).apply {
            setDataAndType(ContentUris.withAppendedId(Data.CONTENT_URI, dataId), app.mimeType)
            setPackage(app.packageName)
        }
        try {
            activity.startActivity(intent)
        } catch (ignored: ActivityNotFoundException) {
            activity.toast(activity.getString(R.string.video_call_unavailable, app.name))
        }
    }

    /** The video-call rows each installed app added to the contact, one per app. */
    private fun videoRows(context: Context, contactId: Long): List<Pair<App, Long>> {
        val apps = installed(context)
        if (apps.isEmpty()) return emptyList()
        val found = LinkedHashMap<String, Pair<App, Long>>()
        val selection = "${Data.CONTACT_ID} = ? AND ${Data.MIMETYPE} IN (${apps.joinToString { "?" }})"
        val args = arrayOf(contactId.toString()) + apps.map { it.mimeType }
        context.contentResolver.query(Data.CONTENT_URI, arrayOf(Data._ID, Data.MIMETYPE), selection, args, null)?.use { cursor ->
            while (cursor.moveToNext()) {
                val app = apps.first { it.mimeType == cursor.getString(1) }
                found.putIfAbsent(app.id, app to cursor.getLong(0))
            }
        }
        return apps.mapNotNull { found[it.id] }
    }

    private fun lookupContactId(context: Context, phoneNumber: String): Long? {
        if (phoneNumber.isBlank()) return null
        val uri = Uri.withAppendedPath(ContactsContract.PhoneLookup.CONTENT_FILTER_URI, Uri.encode(phoneNumber))
        return context.contentResolver.query(uri, arrayOf(ContactsContract.PhoneLookup._ID), null, null, null)?.use { cursor ->
            if (cursor.moveToFirst()) cursor.getLong(0) else null
        }
    }
}
