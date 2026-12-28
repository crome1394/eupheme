package com.novadial.phone.helpers

import android.graphics.Color
import android.content.Context
import android.net.Uri
import android.telecom.PhoneAccountHandle
import android.telephony.PhoneNumberUtils
import android.telephony.TelephonyManager
import com.google.gson.Gson
import com.google.gson.reflect.TypeToken
import org.fossify.commons.helpers.BaseConfig
import com.novadial.phone.extensions.getPhoneAccountHandleModel
import com.novadial.phone.extensions.putPhoneAccountHandle
import com.novadial.phone.models.SpeedDial
import androidx.core.content.edit
import java.util.Locale

class Config(context: Context) : BaseConfig(context) {
    companion object {
        fun newInstance(context: Context) = Config(context)
    }

    init {
        if (!prefs.contains(NOVA_AMOLED_BLACK)) {
            prefs.edit().putBoolean(NOVA_AMOLED_BLACK, false).apply()
        }
    }

    val regionHint: String by lazy {
        val telephonyManager = context.getSystemService(TelephonyManager::class.java)
        listOf(
            telephonyManager?.simCountryIso,
            telephonyManager?.networkCountryIso,
            Locale.getDefault().country
        )
            .firstOrNull { !it.isNullOrBlank() }
            ?.uppercase(Locale.US)
            .orEmpty()
    }

    fun getSpeedDialValues(): ArrayList<SpeedDial> {
        val speedDialType = object : TypeToken<List<SpeedDial>>() {}.type
        val speedDialValues = Gson().fromJson<ArrayList<SpeedDial>>(speedDial, speedDialType) ?: ArrayList(1)

        for (i in 1..9) {
            val speedDial = SpeedDial(i, "", "")
            if (speedDialValues.firstOrNull { it.id == i } == null) {
                speedDialValues.add(speedDial)
            }
        }

        return speedDialValues
    }

    fun saveCustomSIM(number: String, handle: PhoneAccountHandle) {
        prefs.edit().putPhoneAccountHandle(
            key = getKeyForCustomSIM(number),
            parcelable = handle
        ).apply()
    }

    fun getCustomSIM(number: String): PhoneAccountHandle? {
        val key = getKeyForCustomSIM(number)
        prefs.getPhoneAccountHandleModel(key, null)?.let {
            return it.toPhoneAccountHandle()
        }

        // fallback for old unstable keys. should be removed in future versions
        val migratedHandle = prefs.all.keys
            .filterIsInstance<String>()
            .filter { it.startsWith(REMEMBER_SIM_PREFIX) }
            .firstOrNull {
                @Suppress("DEPRECATION")
                PhoneNumberUtils.compare(
                    it.removePrefix(REMEMBER_SIM_PREFIX),
                    normalizeCustomSIMNumber(number)
                )
            }?.let { legacyKey ->
                prefs.getPhoneAccountHandleModel(legacyKey, null)?.let {
                    val handle = it.toPhoneAccountHandle()
                    prefs.edit {
                        remove(legacyKey)
                        putPhoneAccountHandle(key, handle)
                    }
                    handle
                }
            }

        return migratedHandle
    }

    fun removeCustomSIM(number: String) {
        prefs.edit().remove(getKeyForCustomSIM(number)).apply()
    }

    private fun getKeyForCustomSIM(number: String): String {
        return REMEMBER_SIM_PREFIX + normalizeCustomSIMNumber(number)
    }

    private fun normalizeCustomSIMNumber(number: String): String {
        val decoded = Uri.decode(number).removePrefix("tel:")
        val formatted = PhoneNumberUtils.formatNumberToE164(decoded, regionHint)
        return formatted ?: PhoneNumberUtils.normalizeNumber(decoded)
    }

    var showTabs: Int
        get() = prefs.getInt(SHOW_TABS, ALL_TABS_MASK)
        set(showTabs) = prefs.edit().putInt(SHOW_TABS, showTabs).apply()

    // Recents: one row per person with their latest call (on) or every call on its own row (off).
    var groupSubsequentCalls: Boolean
        get() {
            // Eupheme 0.1.x kept Recents' "Show every call" as its own setting: carry it over once.
            if (prefs.contains(SHOW_EVERY_CALL)) {
                val group = !prefs.getBoolean(SHOW_EVERY_CALL, false)
                prefs.edit().putBoolean(GROUP_SUBSEQUENT_CALLS, group).remove(SHOW_EVERY_CALL).apply()
                return group
            }
            return prefs.getBoolean(GROUP_SUBSEQUENT_CALLS, true)
        }
        set(groupSubsequentCalls) = prefs.edit().putBoolean(GROUP_SUBSEQUENT_CALLS, groupSubsequentCalls).apply()

    // Recents' "Show every call" menu item: the same setting, seen from the other side.
    var showEveryCall: Boolean
        get() = !groupSubsequentCalls
        set(showEveryCall) {
            groupSubsequentCalls = !showEveryCall
        }
    // Recents: the label and/or number a call was on, under a contact's name (see RecentsNumberDetail).
    var recentsNumberDetail: Int
        get() = prefs.getInt(RECENTS_NUMBER_DETAIL, NUMBER_DETAIL_LABEL)
        set(recentsNumberDetail) = prefs.edit().putInt(RECENTS_NUMBER_DETAIL, recentsNumberDetail).apply()

    // Which app the video call button uses: ContactApps.ASK, ContactApps.PHONE or an app's package name.
    var videoCallApp: String
        get() = prefs.getString(VIDEO_CALL_APP, ContactApps.ASK) ?: ContactApps.ASK
        set(videoCallApp) = prefs.edit().putString(VIDEO_CALL_APP, videoCallApp).apply()
    // The app the Voicemail tab opens (a package name); empty: no Voicemail tab.
    var voicemailApp: String
        get() = prefs.getString(VOICEMAIL_APP, "") ?: ""
        set(voicemailApp) = prefs.edit().putString(VOICEMAIL_APP, voicemailApp).apply()
    // Contacts tab: contacts grouped under their company's name.
    var groupByCompany: Boolean
        get() = prefs.getBoolean(GROUP_BY_COMPANY, false)
        set(groupByCompany) = prefs.edit().putBoolean(GROUP_BY_COMPANY, groupByCompany).apply()
    // Contacts and Favorites tabs: also list contacts that have no phone number.
    var showContactsWithoutNumbers: Boolean
        get() = prefs.getBoolean(SHOW_CONTACTS_WITHOUT_NUMBERS, false)
        set(show) = prefs.edit().putBoolean(SHOW_CONTACTS_WITHOUT_NUMBERS, show).apply()
    // Contacts tab: labels whose contacts are hidden (lowercased), and whether unlabelled contacts show.
    var hiddenLabels: Set<String>
        get() = prefs.getStringSet(HIDDEN_LABELS, emptySet()) ?: emptySet()
        set(labels) = prefs.edit().putStringSet(HIDDEN_LABELS, labels).apply()

    var showUnlabelledContacts: Boolean
        get() = prefs.getBoolean(SHOW_UNLABELLED_CONTACTS, true)
        set(show) = prefs.edit().putBoolean(SHOW_UNLABELLED_CONTACTS, show).apply()
    // Contacts tab: the second line under each name (CONTACT_LIST_DETAIL_*).
    var contactListDetail: Int
        get() = prefs.getInt(CONTACT_LIST_DETAIL, CONTACT_LIST_DETAIL_NONE)
        set(detail) = prefs.edit().putInt(CONTACT_LIST_DETAIL, detail).apply()
    // Contact editor: optional fields turned off (EditorFields keys).
    // Fields added later are hidden by default (EditorFields.DEFAULT_HIDDEN) until the user picks them.
    var hiddenEditorFields: Set<String>
        get() {
            val known = prefs.getStringSet(EDITOR_FIELDS_KNOWN, emptySet()).orEmpty()
            val stored = prefs.getStringSet(HIDDEN_EDITOR_FIELDS, emptySet()).orEmpty()
            return stored + (EditorFields.DEFAULT_HIDDEN - known)
        }
        set(fields) = prefs.edit()
            .putStringSet(HIDDEN_EDITOR_FIELDS, fields)
            .putStringSet(EDITOR_FIELDS_KNOWN, EditorFields.ALL.map { it.first }.toSet())
            .apply()

    // The Settings tab last open (a SettingsTabs.Tab name).
    var lastSettingsTab: String
        get() = prefs.getString(LAST_SETTINGS_TAB, "").orEmpty()
        set(tab) = prefs.edit().putString(LAST_SETTINGS_TAB, tab).apply()

    // Spam warnings from FTC reports: on or off, the api.data.gov key, and the last update.
    var spamWarnings: Boolean
        get() = prefs.getBoolean(SPAM_WARNINGS, false)
        set(on) = prefs.edit().putBoolean(SPAM_WARNINGS, on).apply()

    // The key is kept encrypted in SecretStore, not here; a copy saved here by an earlier version moves there.
    private val appContext = context.applicationContext

    /** Moves a key saved in plain text by an earlier version into SecretStore. */
    fun moveSecretsToStore() {
        if (prefs.contains(FTC_API_KEY)) ftcApiKey
    }

    var ftcApiKey: String
        get() {
            prefs.getString(FTC_API_KEY, null)?.let { plain ->
                SecretStore.put(appContext, FTC_API_KEY, plain)
                prefs.edit().remove(FTC_API_KEY).apply()
            }
            return SecretStore.get(appContext, FTC_API_KEY)
        }
        set(key) {
            prefs.edit().remove(FTC_API_KEY).apply()
            SecretStore.put(appContext, FTC_API_KEY, key)
        }

    var spamListUpdatedAt: Long
        get() = prefs.getLong(SPAM_LIST_UPDATED_AT, 0L)
        set(time) = prefs.edit().putLong(SPAM_LIST_UPDATED_AT, time).apply()

    var spamListLastResult: String
        get() = prefs.getString(SPAM_LIST_LAST_RESULT, "").orEmpty()
        set(result) = prefs.edit().putString(SPAM_LIST_LAST_RESULT, result).apply()

    var showFrequentContactsShortcuts: Boolean
        get() = prefs.getBoolean(SHOW_FREQUENT_CONTACTS_SHORTCUTS, true)
        set(showFrequentContactsShortcuts) = prefs.edit().putBoolean(SHOW_FREQUENT_CONTACTS_SHORTCUTS, showFrequentContactsShortcuts).apply()

    var lastFrequentShortcutsSignature: String
        get() = prefs.getString(LAST_FREQUENT_SHORTCUTS_SIGNATURE, "") ?: ""
        set(lastFrequentShortcutsSignature) = prefs.edit().putString(LAST_FREQUENT_SHORTCUTS_SIGNATURE, lastFrequentShortcutsSignature).apply()

    var openDialPadAtLaunch: Boolean
        get() = prefs.getBoolean(OPEN_DIAL_PAD_AT_LAUNCH, false)
        set(openDialPad) = prefs.edit().putBoolean(OPEN_DIAL_PAD_AT_LAUNCH, openDialPad).apply()

    var disableProximitySensor: Boolean
        get() = prefs.getBoolean(DISABLE_PROXIMITY_SENSOR, false)
        set(disableProximitySensor) = prefs.edit().putBoolean(DISABLE_PROXIMITY_SENSOR, disableProximitySensor).apply()

    var disableSwipeToAnswer: Boolean
        get() = prefs.getBoolean(DISABLE_SWIPE_TO_ANSWER, false)
        set(disableSwipeToAnswer) = prefs.edit().putBoolean(DISABLE_SWIPE_TO_ANSWER, disableSwipeToAnswer).apply()

    var showAudioRouteButtons: Boolean
        get() = prefs.getBoolean(SHOW_AUDIO_ROUTE_BUTTONS, false)
        set(showAudioRouteButtons) = prefs.edit().putBoolean(SHOW_AUDIO_ROUTE_BUTTONS, showAudioRouteButtons).apply()

    var showFloatingCallButton: Boolean
        get() = prefs.getBoolean(SHOW_FLOATING_CALL_BUTTON, true)
        set(showFloatingCallButton) = prefs.edit().putBoolean(SHOW_FLOATING_CALL_BUTTON, showFloatingCallButton).apply()

    var useSystemCallNotification: Boolean
        get() = prefs.getBoolean(USE_SYSTEM_CALL_NOTIFICATION, false)
        set(useSystemCallNotification) = prefs.edit().putBoolean(USE_SYSTEM_CALL_NOTIFICATION, useSystemCallNotification).apply()

    var wasOverlaySnackbarConfirmed: Boolean
        get() = prefs.getBoolean(WAS_OVERLAY_SNACKBAR_CONFIRMED, false)
        set(wasOverlaySnackbarConfirmed) = prefs.edit().putBoolean(WAS_OVERLAY_SNACKBAR_CONFIRMED, wasOverlaySnackbarConfirmed).apply()

    var dialpadVibration: Boolean
        get() = prefs.getBoolean(DIALPAD_VIBRATION, true)
        set(dialpadVibration) = prefs.edit().putBoolean(DIALPAD_VIBRATION, dialpadVibration).apply()

    var hideDialpadNumbers: Boolean
        get() = prefs.getBoolean(HIDE_DIALPAD_NUMBERS, false)
        set(hideDialpadNumbers) = prefs.edit().putBoolean(HIDE_DIALPAD_NUMBERS, hideDialpadNumbers).apply()

    var dialpadBeeps: Boolean
        get() = prefs.getBoolean(DIALPAD_BEEPS, true)
        set(dialpadBeeps) = prefs.edit().putBoolean(DIALPAD_BEEPS, dialpadBeeps).apply()

    var novaDynamicColors: Boolean
        get() = prefs.getBoolean(NOVA_DYNAMIC_COLORS, true)
        set(novaDynamicColors) = prefs.edit().putBoolean(NOVA_DYNAMIC_COLORS, novaDynamicColors).apply()

    var novaAmoledBlack: Boolean
        get() = prefs.getBoolean(NOVA_AMOLED_BLACK, false)
        set(novaAmoledBlack) = prefs.edit().putBoolean(NOVA_AMOLED_BLACK, novaAmoledBlack).apply()

    var alwaysShowFullscreen: Boolean
        get() = prefs.getBoolean(ALWAYS_SHOW_FULLSCREEN, false)
        set(alwaysShowFullscreen) = prefs.edit().putBoolean(ALWAYS_SHOW_FULLSCREEN, alwaysShowFullscreen).apply()

    var cachedRecentCalls: String
        get() = prefs.getString("cached_recent_calls", "") ?: ""
        set(value) = prefs.edit().putString("cached_recent_calls", value).apply()

    var defaultDialerPromptDismissed: Boolean
        get() = prefs.getBoolean(DEFAULT_DIALER_PROMPT_DISMISSED, false)
        set(value) = prefs.edit().putBoolean(DEFAULT_DIALER_PROMPT_DISMISSED, value).apply()

    var maxRingtoneVolumeIncoming: Boolean
        get() = prefs.getBoolean(MAX_RINGTONE_VOLUME_INCOMING, false)
        set(maxRingtoneVolumeIncoming) = prefs.edit().putBoolean(MAX_RINGTONE_VOLUME_INCOMING, maxRingtoneVolumeIncoming).apply()

    var previousRingtoneVolume: Int
        get() = prefs.getInt(PREVIOUS_RINGTONE_VOLUME, -1)
        set(previousRingtoneVolume) = prefs.edit().putInt(PREVIOUS_RINGTONE_VOLUME, previousRingtoneVolume).apply()

    var isRingtoneVolumeBoosted: Boolean
        get() = prefs.getBoolean(IS_RINGTONE_VOLUME_BOOSTED, false)
        set(isRingtoneVolumeBoosted) = prefs.edit().putBoolean(IS_RINGTONE_VOLUME_BOOSTED, isRingtoneVolumeBoosted).apply()

    var useCustomContactNameFormat: Boolean
        get() = prefs.getBoolean(com.novadial.phone.extensions.USE_CUSTOM_CONTACT_NAME_FORMAT, false)
        set(useCustomContactNameFormat) = prefs.edit().putBoolean(com.novadial.phone.extensions.USE_CUSTOM_CONTACT_NAME_FORMAT, useCustomContactNameFormat).apply()

    var customContactNameFormat: Int
        get() = prefs.getInt(com.novadial.phone.extensions.CUSTOM_CONTACT_NAME_FORMAT, com.novadial.phone.extensions.FORMAT_FIRST_SURNAME)
        set(customContactNameFormat) = prefs.edit().putInt(com.novadial.phone.extensions.CUSTOM_CONTACT_NAME_FORMAT, customContactNameFormat).apply()

    var vibrateOnConnect: Boolean
        get() = prefs.getBoolean("vibrate_on_connect", true)
        set(value) = prefs.edit().putBoolean("vibrate_on_connect", value).apply()

    var vibrateOnDisconnect: Boolean
        get() = prefs.getBoolean("vibrate_on_disconnect", true)
        set(value) = prefs.edit().putBoolean("vibrate_on_disconnect", value).apply()

    var avatarShape: Int
        get() = prefs.getInt("avatar_shape", 0)
        set(value) = prefs.edit().putInt("avatar_shape", value).apply()

    var colorfulAvatars: Boolean
        get() = prefs.getBoolean("colorful_avatars", true)
        set(value) = prefs.edit().putBoolean("colorful_avatars", value).apply()

    var gradientAvatars: Boolean
        get() = prefs.getBoolean("gradient_avatars", false)
        set(value) = prefs.edit().putBoolean("gradient_avatars", value).apply()

    var showPictures: Boolean
        get() = prefs.getBoolean("show_pictures", true)
        set(value) = prefs.edit().putBoolean("show_pictures", value).apply()

    // Empty name and type mean device-local storage.
    var defaultContactAccountName: String
        get() = prefs.getString(DEFAULT_CONTACT_ACCOUNT_NAME, "") ?: ""
        set(value) = prefs.edit().putString(DEFAULT_CONTACT_ACCOUNT_NAME, value).apply()

    var defaultContactAccountType: String
        get() = prefs.getString(DEFAULT_CONTACT_ACCOUNT_TYPE, "") ?: ""
        set(value) = prefs.edit().putString(DEFAULT_CONTACT_ACCOUNT_TYPE, value).apply()

    // False until the user picks an account in Settings; the empty default alone cannot tell
    // "chose device storage" apart from "never chose".
    val hasDefaultContactAccount: Boolean
        get() = prefs.contains(DEFAULT_CONTACT_ACCOUNT_TYPE)

    fun getContactCustomBackground(contactId: Long): String? {
        return prefs.getString("contact_custom_bg_$contactId", null)
    }

    fun setContactCustomBackground(contactId: Long, uriString: String?) {
        if (uriString.isNullOrEmpty()) {
            prefs.edit().remove("contact_custom_bg_$contactId").apply()
        } else {
            prefs.edit().putString("contact_custom_bg_$contactId", uriString).apply()
        }
    }

    /** Keys of the optional contact screen sections to show; see [ContactSections.Section]. */
    /** The sections switched on; a section added since the choice was saved takes its default. */
    var contactSections: Set<String>
        get() {
            val saved = prefs.getStringSet(CONTACT_SECTIONS, null) ?: return ContactSections.defaultKeys()
            val known = prefs.getStringSet(CONTACT_SECTIONS_KNOWN, null) ?: ContactSections.LEGACY_KEYS
            return saved + ContactSections.Section.entries.filter { it.defaultOn && it.key !in known }.map { it.key }
        }
        set(value) = prefs.edit()
            .putStringSet(CONTACT_SECTIONS, value)
            .putStringSet(CONTACT_SECTIONS_KNOWN, ContactSections.Section.entries.map { it.key }.toSet())
            .apply()

    fun isContactSectionShown(section: ContactSections.Section) = section.key in contactSections
}
