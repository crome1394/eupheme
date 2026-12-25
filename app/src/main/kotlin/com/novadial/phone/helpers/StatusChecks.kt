package com.novadial.phone.helpers

import android.Manifest
import android.accounts.AccountManager
import android.annotation.SuppressLint
import android.app.Activity
import android.app.NotificationManager
import android.app.role.RoleManager
import android.content.ContentResolver
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.ConnectivityManager
import android.net.Uri
import android.os.Build
import android.os.PowerManager
import android.provider.ContactsContract
import android.provider.Settings
import android.telecom.TelecomManager
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import com.novadial.phone.R
import com.novadial.phone.extensions.config

/**
 * What the app depends on, checked for the Settings Status tab: the phone role, permissions, the
 * system settings that stop calls or background work, contact sync, and the optional apps.
 */
object StatusChecks {
    enum class State {
        /** Set up. */
        OK,

        /** Needed and not set up: something will not work. */
        PROBLEM,

        /** Not set up, and only some features need it. */
        OPTIONAL,

        /** Information only. */
        INFO
    }

    class Check(val title: String, val state: State, val detail: String, val fix: (() -> Unit)? = null)

    private const val DAVX5_PACKAGE = "at.bitfire.davdroid"
    private const val DAVX5_ADDRESS_BOOK = "at.bitfire.davdroid.address_book"
    private val OPTIONAL_APPS = listOf(
        "com.google.android.apps.tachyon" to "Meet",
        "com.whatsapp" to "WhatsApp",
        "org.telegram.messenger" to "Telegram",
        "org.thoughtcrime.securesms" to "Signal"
    )

    /** All checks, in the order shown. [spamSummary] is the Spam warnings row's text; [openSpam] its dialog. */
    fun all(activity: Activity, spamSummary: String, openSpam: () -> Unit): List<Check> = listOf(
        { defaultDialer(activity) },
        { permissions(activity) },
        { notifications(activity) },
        { fullScreen(activity) },
        { overlay(activity) },
        { battery(activity) },
        { network(activity) },
        { dataSaver(activity) },
        { contactSync(activity) },
        { spam(activity, spamSummary, openSpam) },
        { apps(activity) },
        { carrierVideo(activity) }
    ).mapNotNull { check ->
        // A system that refuses a query (a permission, a missing service) must not break Settings.
        try {
            check()
        } catch (e: RuntimeException) {
            android.util.Log.w("StatusChecks", "A status check failed", e)
            null
        }
    }

    private fun Activity.open(intent: Intent) = try {
        startActivity(intent)
    } catch (e: android.content.ActivityNotFoundException) {
        // Some systems lack a screen; the app's own page has most of these switches.
        startActivity(appDetails())
    }

    private fun Context.appDetails() =
        Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, Uri.fromParts("package", packageName, null))

    private fun Context.packageUri() = Uri.fromParts("package", packageName, null)

    private fun defaultDialer(activity: Activity): Check {
        val telecom = activity.getSystemService(TelecomManager::class.java)
        val ok = telecom?.defaultDialerPackage == activity.packageName
        return Check(
            activity.getString(R.string.status_default_dialer),
            if (ok) State.OK else State.PROBLEM,
            activity.getString(if (ok) R.string.status_default_dialer_ok else R.string.status_default_dialer_missing)
        ) {
            // Roles came with Android 10; before that the phone app was changed through Telecom.
            val request = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                activity.getSystemService(RoleManager::class.java).createRequestRoleIntent(RoleManager.ROLE_DIALER)
            } else {
                Intent(TelecomManager.ACTION_CHANGE_DEFAULT_DIALER)
                    .putExtra(TelecomManager.EXTRA_CHANGE_DEFAULT_DIALER_PACKAGE_NAME, activity.packageName)
            }
            activity.open(request)
        }
    }

    private fun permissions(activity: Activity): Check {
        val needed = listOfNotNull(
            Manifest.permission.READ_CONTACTS to R.string.status_permission_contacts,
            Manifest.permission.WRITE_CONTACTS to R.string.status_permission_contacts,
            Manifest.permission.READ_CALL_LOG to R.string.status_permission_call_log,
            Manifest.permission.WRITE_CALL_LOG to R.string.status_permission_call_log,
            Manifest.permission.CALL_PHONE to R.string.status_permission_phone,
            Manifest.permission.READ_PHONE_STATE to R.string.status_permission_phone,
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                Manifest.permission.POST_NOTIFICATIONS to R.string.status_permission_notifications
            } else {
                null
            }
        )
        val missing = needed.filter { (permission, _) ->
            ContextCompat.checkSelfPermission(activity, permission) != PackageManager.PERMISSION_GRANTED
        }.map { activity.getString(it.second) }.distinct()
        return Check(
            activity.getString(R.string.status_permissions),
            if (missing.isEmpty()) State.OK else State.PROBLEM,
            if (missing.isEmpty()) {
                activity.getString(R.string.status_permissions_ok)
            } else {
                activity.getString(R.string.status_permissions_missing, missing.joinToString(", "))
            }
        ) { activity.open(activity.appDetails()) }
    }

    private fun notifications(activity: Activity): Check {
        val ok = NotificationManagerCompat.from(activity).areNotificationsEnabled()
        return Check(
            activity.getString(R.string.status_notifications),
            if (ok) State.OK else State.PROBLEM,
            activity.getString(if (ok) R.string.status_on else R.string.status_notifications_off)
        ) {
            activity.open(
                Intent(Settings.ACTION_APP_NOTIFICATION_SETTINGS)
                    .putExtra(Settings.EXTRA_APP_PACKAGE, activity.packageName)
            )
        }
    }

    private fun fullScreen(activity: Activity): Check? {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.UPSIDE_DOWN_CAKE) return null
        val ok = activity.getSystemService(NotificationManager::class.java).canUseFullScreenIntent()
        return Check(
            activity.getString(R.string.full_screen_incoming_calls),
            if (ok) State.OK else State.PROBLEM,
            activity.getString(if (ok) R.string.status_allowed else R.string.status_full_screen_off)
        ) { activity.open(Intent(Settings.ACTION_MANAGE_APP_USE_FULL_SCREEN_INTENT, activity.packageUri())) }
    }

    private fun overlay(activity: Activity): Check {
        val ok = Settings.canDrawOverlays(activity)
        return Check(
            activity.getString(R.string.status_overlay),
            if (ok) State.OK else State.OPTIONAL,
            activity.getString(if (ok) R.string.status_allowed else R.string.status_overlay_off)
        ) { activity.open(Intent(Settings.ACTION_MANAGE_OVERLAY_PERMISSION, activity.packageUri())) }
    }

    private fun battery(activity: Activity): Check {
        val power = activity.getSystemService(PowerManager::class.java)
        val ignoring = power.isIgnoringBatteryOptimizations(activity.packageName)
        // Android's battery page locks the default phone app at Unrestricted (greyed out),
        // though it is not on the list isIgnoringBatteryOptimizations reads.
        val defaultApp = activity.getSystemService(TelecomManager::class.java)?.defaultDialerPackage == activity.packageName
        val text = when {
            ignoring -> R.string.status_battery_ok
            defaultApp -> R.string.status_battery_default_app
            else -> R.string.status_battery_off
        }
        return Check(
            activity.getString(R.string.status_battery),
            if (ignoring || defaultApp) State.OK else State.OPTIONAL,
            activity.getString(text)
        ) { activity.open(Intent(Settings.ACTION_IGNORE_BATTERY_OPTIMIZATION_SETTINGS)) }
    }

    /** True when this app can reach the network: false offline, or when a firewall blocks it. */
    fun hasNetwork(context: Context): Boolean =
        context.getSystemService(ConnectivityManager::class.java)?.activeNetwork != null

    private fun network(activity: Activity): Check {
        val ok = hasNetwork(activity)
        val needed = activity.config.spamWarnings
        return Check(
            activity.getString(R.string.status_network),
            when {
                ok -> State.OK
                needed -> State.PROBLEM
                else -> State.OPTIONAL
            },
            activity.getString(if (ok) R.string.status_network_ok else R.string.status_network_off)
        ) { activity.open(activity.appDetails()) }
    }

    private fun dataSaver(activity: Activity): Check {
        val status = activity.getSystemService(ConnectivityManager::class.java)?.restrictBackgroundStatus
        val ok = status != ConnectivityManager.RESTRICT_BACKGROUND_STATUS_ENABLED
        return Check(
            activity.getString(R.string.status_data_saver),
            when {
                ok -> State.OK
                activity.config.spamWarnings -> State.PROBLEM
                else -> State.OPTIONAL
            },
            activity.getString(if (ok) R.string.status_data_saver_ok else R.string.status_data_saver_off)
        ) {
            activity.open(Intent(Settings.ACTION_IGNORE_BACKGROUND_DATA_RESTRICTIONS_SETTINGS, activity.packageUri()))
        }
    }

    @SuppressLint("MissingPermission")
    private fun contactSync(activity: Activity): Check {
        val title = activity.getString(R.string.status_contact_sync)
        val launch = activity.packageManager.getLaunchIntentForPackage(DAVX5_PACKAGE)
            ?: return Check(title, State.INFO, activity.getString(R.string.status_davx5_missing))
        val books = try {
            AccountManager.get(activity).getAccountsByType(DAVX5_ADDRESS_BOOK).toList()
        } catch (e: SecurityException) {
            emptyList()
        }
        val autoSync = runCatching { ContentResolver.getMasterSyncAutomatically() }.getOrDefault(true)
        val waiting = waitingChanges(activity)
        val syncing = runCatching {
            books.any { ContentResolver.isSyncActive(it, ContactsContract.AUTHORITY) }
        }.getOrDefault(false)
        val parts = listOfNotNull(
            activity.resources.getQuantityString(R.plurals.status_address_books, books.size, books.size),
            activity.getString(if (autoSync) R.string.status_auto_sync_on else R.string.status_auto_sync_off),
            when {
                syncing -> activity.getString(R.string.status_syncing)
                waiting > 0 -> activity.resources.getQuantityString(R.plurals.status_changes_waiting, waiting, waiting)
                else -> activity.getString(R.string.status_nothing_waiting)
            }
        )
        return Check(
            title,
            if (books.isNotEmpty() && autoSync) State.OK else State.PROBLEM,
            "DAVx5: " + parts.joinToString(" · ")
        ) { activity.open(launch) }
    }

    /** Contact changes made on the phone that DAVx5 has not sent to the server yet. */
    private fun waitingChanges(context: Context): Int = try {
        context.contentResolver.query(
            ContactsContract.RawContacts.CONTENT_URI, arrayOf(ContactsContract.RawContacts._ID),
            "${ContactsContract.RawContacts.ACCOUNT_TYPE} = ? AND ${ContactsContract.RawContacts.DIRTY} = 1",
            arrayOf(DAVX5_ADDRESS_BOOK), null
        )?.use { it.count } ?: 0
    } catch (e: SecurityException) {
        0
    }

    private fun spam(activity: Activity, summary: String, openSpam: () -> Unit): Check {
        val config = activity.config
        val state = when {
            !config.spamWarnings -> State.INFO
            config.spamListLastResult == FtcReports.Result.BAD_KEY.name -> State.PROBLEM
            !hasNetwork(activity) || config.spamListLastResult == FtcReports.Result.NETWORK_ERROR.name -> State.PROBLEM
            config.spamListUpdatedAt == 0L -> State.OPTIONAL
            else -> State.OK
        }
        return Check(activity.getString(R.string.spam_warnings), state, summary, openSpam)
    }

    private fun apps(activity: Activity): Check {
        val (have, missing) = OPTIONAL_APPS.partition { (pkg, _) ->
            activity.packageManager.getLaunchIntentForPackage(pkg) != null
        }
        val parts = listOfNotNull(
            have.takeIf { it.isNotEmpty() }?.let {
                activity.getString(R.string.status_apps_installed, it.joinToString(", ") { app -> app.second })
            },
            missing.takeIf { it.isNotEmpty() }?.let {
                activity.getString(R.string.status_apps_missing, it.joinToString(", ") { app -> app.second })
            }
        )
        return Check(activity.getString(R.string.status_apps), State.INFO, parts.joinToString("\n"))
    }

    private fun carrierVideo(activity: Activity): Check {
        val ok = ContactApps.carrierVideoSupported(activity)
        return Check(
            activity.getString(R.string.status_carrier_video),
            State.INFO,
            activity.getString(if (ok) R.string.status_carrier_video_ok else R.string.status_carrier_video_off)
        )
    }
}
