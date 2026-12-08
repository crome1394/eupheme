package com.novadial.phone.helpers

import android.annotation.SuppressLint
import android.app.Activity
import android.content.ActivityNotFoundException
import android.content.ContentUris
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.drawable.Drawable
import android.net.Uri
import android.provider.ContactsContract
import android.provider.ContactsContract.CommonDataKinds.Email
import android.provider.ContactsContract.CommonDataKinds.Phone
import android.provider.ContactsContract.Data
import android.telecom.PhoneAccount
import android.telecom.TelecomManager
import com.novadial.phone.R
import com.novadial.phone.extensions.config
import org.fossify.commons.dialogs.RadioGroupDialog
import org.fossify.commons.extensions.toast
import org.fossify.commons.models.RadioItem

/**
 * The messaging and video apps a contact can be reached in, for the Social Apps card and the
 * video call button.
 *
 * Apps that sync with the address book (WhatsApp, Telegram, Signal, Threema...) add entries to each
 * contact they know, such as "Message +1 555..." and "Video call +1 555...". Opening an entry is how
 * the system Contacts app starts them, so any such app works without being known here. Apps that
 * add no entries but can be opened with a phone number (Viber, or Google Meet with a number or an
 * email address) are known by name. Only installed apps are listed.
 */
object ContactApps {

    const val PHONE = "phone"
    const val ASK = "ask"

    /** One app for one contact: [chat] opens a conversation, [video] starts a video call. */
    class Entry(val packageName: String, val label: String, val icon: Drawable?, val chat: Intent?, val videos: List<VideoTarget>) {
        val video: Intent? get() = videos.firstOrNull()?.intent
    }

    /** One way to video call: [address] is the number or email it uses, when the app takes several. */
    class VideoTarget(val address: String?, val intent: Intent)

    /** Apps opened with the contact's phone number (or, for Meet, an email address). */
    private class Known(
        val packageName: String,
        val chat: ((String) -> Uri)? = null,
        val video: ((numbers: List<String>, emails: List<String>) -> List<VideoTarget>)? = null
    )

    private const val MEET = "com.google.android.apps.tachyon"
    private const val MEET_CALL = "com.google.android.apps.tachyon.action.CALL"

    private val KNOWN = listOf(
        Known("com.whatsapp", chat = { Uri.parse("https://wa.me/${it.trimStart('+')}") }),
        Known("com.whatsapp.w4b", chat = { Uri.parse("https://wa.me/${it.trimStart('+')}") }),
        Known("org.telegram.messenger", chat = { Uri.parse("tg://resolve?phone=${it.trimStart('+')}") }),
        Known("org.thoughtcrime.securesms", chat = { Uri.parse("sgnl://signal.me/#p/$it") }),
        Known("com.viber.voip", chat = { Uri.parse("viber://chat?number=${Uri.encode(it)}") }),
        // Meet calls only the numbers and Google accounts registered for Meet calling, and there's no
        // way to ask which, so each number and email is offered (numbers first, then Gmail).
        Known(MEET, video = { numbers, emails ->
            numbers.map { VideoTarget(it, Intent(MEET_CALL, Uri.fromParts("tel", it, null))) } +
                meetEmailOrder(emails).map { VideoTarget(it, Intent(MEET_CALL, Uri.fromParts("mailto", it, null))) }
        })
    )

    /** The contact's apps, in a stable order: apps with entries on the contact first, then known apps. */
    fun find(context: Context, contactId: Long?, fallbackNumber: String?): List<Entry> {
        val id = contactId?.takeIf { it > 0 } ?: fallbackNumber?.let { lookupContactId(context, it) }
        val numbers = mutableListOf<String>()
        val emails = mutableListOf<String>()
        val rows = mutableListOf<Triple<Long, String, String?>>()
        if (id != null) {
            query(context, id) { dataId, mime, value, accountType ->
                when (mime) {
                    Phone.CONTENT_ITEM_TYPE -> numbers += value
                    Email.CONTENT_ITEM_TYPE -> emails += value
                    else -> if (mime.startsWith(APP_MIME_PREFIX) && mime !in STANDARD_MIMES) rows += Triple(dataId, mime, accountType)
                }
            }
        }
        if (numbers.isEmpty() && !fallbackNumber.isNullOrBlank()) numbers += fallbackNumber

        val chats = LinkedHashMap<String, Intent>()
        val videos = LinkedHashMap<String, List<VideoTarget>>()
        for ((dataId, mime, accountType) in rows) {
            val intent = Intent(Intent.ACTION_VIEW).setDataAndType(ContentUris.withAppendedId(Data.CONTENT_URI, dataId), mime)
            val pkg = appForEntry(context, intent, accountType) ?: continue
            intent.setPackage(pkg)
            when (kindOf(mime)) {
                Kind.VIDEO -> videos.putIfAbsent(pkg, listOf(VideoTarget(null, intent)))
                Kind.CHAT -> chats.putIfAbsent(pkg, intent)
                Kind.VOICE -> Unit
            }
        }

        val cleanNumbers = numbers.map { n -> n.filter { it.isDigit() || it == '+' } }.filter { it.isNotEmpty() }.distinct()
        val number = cleanNumbers.firstOrNull()
        for (known in KNOWN) {
            if (!isInstalled(context, known.packageName)) continue
            if (known.packageName !in chats && number != null) {
                known.chat?.invoke(number)?.let { chats[known.packageName] = Intent(Intent.ACTION_VIEW, it).setPackage(known.packageName) }
            }
            if (known.packageName !in videos) {
                known.video?.invoke(cleanNumbers, emails.map { it.trim() }.filter { it.isNotEmpty() }.distinct())
                    ?.onEach { it.intent.setPackage(known.packageName) }
                    ?.filter { it.intent.resolveActivity(context.packageManager) != null }
                    ?.takeIf { it.isNotEmpty() }
                    ?.let { videos[known.packageName] = it }
            }
        }

        return (chats.keys + videos.keys).distinct().map { pkg ->
            Entry(pkg, appLabel(context, pkg), appIcon(context, pkg), chats[pkg], videos[pkg].orEmpty())
        }
    }

    /**
     * The app that opens a contact entry. An app keeps its entries in its own account, named after
     * its package (org.telegram.messenger), so that is tried first; otherwise the app that handles
     * the entry's type. When several apps do, Android answers with its chooser, which isn't an app.
     */
    private fun appForEntry(context: Context, intent: Intent, accountType: String?): String? {
        val handlers = context.packageManager.queryIntentActivities(intent, 0)
            .map { it.activityInfo.packageName }
            .filter { it != context.packageName && it != "android" }
            .distinct()
        return accountType?.takeIf { it in handlers } ?: handlers.singleOrNull()
    }

    /** Meet reaches Google accounts by email: a Gmail address is surely one, so it goes first. */
    fun meetEmailOrder(emails: List<String>): List<String> {
        val trimmed = emails.map { it.trim() }.filter { it.isNotEmpty() }
        val (gmail, other) = trimmed.partition { it.lowercase().endsWith("@gmail.com") || it.lowercase().endsWith("@googlemail.com") }
        return gmail + other
    }

    internal enum class Kind { CHAT, VOICE, VIDEO }

    /** What an app's contact entry does, read from its type, e.g. vnd.com.whatsapp.video.call. */
    internal fun kindOf(mime: String): Kind {
        val type = mime.lowercase()
        return when {
            "video" in type -> Kind.VIDEO
            "call" in type || "voip" in type || "audio" in type || "voice" in type -> Kind.VOICE
            else -> Kind.CHAT
        }
    }

    /** True when a SIM can place video calls (many carriers' accounts can't). */
    @SuppressLint("MissingPermission")
    fun carrierVideoSupported(context: Context): Boolean = try {
        val telecom = context.getSystemService(TelecomManager::class.java)
        telecom.callCapablePhoneAccounts.any {
            telecom.getPhoneAccount(it)?.hasCapabilities(PhoneAccount.CAPABILITY_VIDEO_CALLING) == true
        }
    } catch (ignored: SecurityException) {
        false
    }

    /** A video call option: an app, or the carrier's video call. */
    class VideoOption(val id: String, val label: String, val start: () -> Unit)

    fun videoOptions(activity: Activity, entries: List<Entry>, carrierVideoCall: () -> Unit): List<VideoOption> {
        val options = entries.flatMap { entry -> videoOptionsFor(activity, entry) }
        return if (carrierVideoSupported(activity)) {
            options + VideoOption(PHONE, activity.getString(R.string.video_call_carrier), carrierVideoCall)
        } else {
            options
        }
    }

    /** An app's video options, one per address when it takes several ("Meet · +1 555..."). */
    fun videoOptionsFor(activity: Activity, entry: Entry): List<VideoOption> = entry.videos.map { target ->
        val label = if (entry.videos.size > 1 && target.address != null) "${entry.label} · ${target.address}" else entry.label
        VideoOption(entry.packageName, label) { launch(activity, target.intent) }
    }

    /** Starts a video call in the app chosen in Settings, or asks when there's a choice to make. */
    fun startVideoCall(activity: Activity, options: List<VideoOption>) {
        val chosen = options.filter { it.id == activity.config.videoCallApp }
        choose(activity, chosen.ifEmpty { options })
    }

    /** Starts the only option, or asks which. */
    fun choose(activity: Activity, options: List<VideoOption>) {
        when {
            options.isEmpty() -> activity.toast(R.string.no_video_call_app)
            options.size == 1 -> options.first().start()
            else -> {
                val items = ArrayList(options.mapIndexed { index, option -> RadioItem(index, option.label) })
                RadioGroupDialog(activity, items, -1, R.string.video_call) { options[it as Int].start() }
            }
        }
    }

    fun launch(activity: Activity, intent: Intent) {
        try {
            activity.startActivity(intent)
        } catch (ignored: ActivityNotFoundException) {
            activity.toast(R.string.no_app_found)
        } catch (ignored: SecurityException) {
            activity.toast(R.string.no_app_found)
        }
    }

    /** Video apps for the Settings choice: the known ones plus any app with video entries on contacts. */
    fun installedVideoApps(context: Context): List<Pair<String, String>> {
        val packages = linkedSetOf<String>()
        KNOWN.filter { it.video != null }.map { it.packageName }.filterTo(packages) { isInstalled(context, it) }
        context.contentResolver.query(
            Data.CONTENT_URI, arrayOf(Data.MIMETYPE), "${Data.MIMETYPE} LIKE ?", arrayOf("$APP_MIME_PREFIX%video%"), null
        )?.use { cursor ->
            val mimes = HashSet<String>()
            while (cursor.moveToNext()) mimes += cursor.getString(0)
            for (mime in mimes) {
                context.packageManager.queryIntentActivities(Intent(Intent.ACTION_VIEW).setType(mime), 0)
                    .map { it.activityInfo.packageName }
                    .filterTo(packages) { it != context.packageName && it != "android" }
            }
        }
        return packages.map { it to appLabel(context, it) }
    }

    fun label(context: Context, choice: String): String = when (choice) {
        PHONE -> context.getString(R.string.video_call_carrier)
        ASK -> context.getString(R.string.video_call_ask)
        else -> if (isInstalled(context, choice)) appLabel(context, choice) else context.getString(R.string.video_call_ask)
    }

    private const val APP_MIME_PREFIX = "vnd.android.cursor.item/"
    private val STANDARD_MIMES = setOf(
        Phone.CONTENT_ITEM_TYPE, Email.CONTENT_ITEM_TYPE,
        ContactsContract.CommonDataKinds.StructuredName.CONTENT_ITEM_TYPE,
        ContactsContract.CommonDataKinds.StructuredPostal.CONTENT_ITEM_TYPE,
        ContactsContract.CommonDataKinds.Photo.CONTENT_ITEM_TYPE,
        ContactsContract.CommonDataKinds.Organization.CONTENT_ITEM_TYPE,
        ContactsContract.CommonDataKinds.Im.CONTENT_ITEM_TYPE,
        ContactsContract.CommonDataKinds.Nickname.CONTENT_ITEM_TYPE,
        ContactsContract.CommonDataKinds.Note.CONTENT_ITEM_TYPE,
        ContactsContract.CommonDataKinds.Website.CONTENT_ITEM_TYPE,
        ContactsContract.CommonDataKinds.Event.CONTENT_ITEM_TYPE,
        ContactsContract.CommonDataKinds.Relation.CONTENT_ITEM_TYPE,
        ContactsContract.CommonDataKinds.SipAddress.CONTENT_ITEM_TYPE,
        ContactsContract.CommonDataKinds.GroupMembership.CONTENT_ITEM_TYPE,
        ContactsContract.CommonDataKinds.Identity.CONTENT_ITEM_TYPE
    )

    private fun query(context: Context, contactId: Long, row: (Long, String, String, String?) -> Unit) {
        val projection = arrayOf(Data._ID, Data.MIMETYPE, Data.DATA1, ContactsContract.RawContacts.ACCOUNT_TYPE)
        context.contentResolver.query(Data.CONTENT_URI, projection, "${Data.CONTACT_ID} = ?", arrayOf(contactId.toString()), null)
            ?.use { cursor ->
                while (cursor.moveToNext()) {
                    val mime = cursor.getString(1) ?: continue
                    row(cursor.getLong(0), mime, cursor.getString(2).orEmpty(), cursor.getString(3))
                }
            }
    }

    private fun isInstalled(context: Context, packageName: String) = try {
        context.packageManager.getPackageInfo(packageName, 0)
        true
    } catch (ignored: PackageManager.NameNotFoundException) {
        false
    }

    private fun appLabel(context: Context, packageName: String): String = try {
        context.packageManager.getApplicationLabel(context.packageManager.getApplicationInfo(packageName, 0)).toString()
    } catch (ignored: PackageManager.NameNotFoundException) {
        packageName
    }

    private fun appIcon(context: Context, packageName: String): Drawable? = try {
        context.packageManager.getApplicationIcon(packageName)
    } catch (ignored: PackageManager.NameNotFoundException) {
        null
    }

    private fun lookupContactId(context: Context, phoneNumber: String): Long? {
        if (phoneNumber.isBlank()) return null
        val uri = Uri.withAppendedPath(ContactsContract.PhoneLookup.CONTENT_FILTER_URI, Uri.encode(phoneNumber))
        return context.contentResolver.query(uri, arrayOf(ContactsContract.PhoneLookup._ID), null, null, null)?.use { cursor ->
            if (cursor.moveToFirst()) cursor.getLong(0) else null
        }
    }
}
