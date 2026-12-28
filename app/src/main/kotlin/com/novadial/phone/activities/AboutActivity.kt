package com.novadial.phone.activities

import android.content.Intent
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import androidx.activity.compose.setContent
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import org.fossify.commons.R
import org.fossify.commons.activities.BaseComposeActivity
import org.fossify.commons.activities.FAQActivity
import org.fossify.commons.activities.LicenseActivity
import org.fossify.commons.compose.extensions.enableEdgeToEdgeSimple
import org.fossify.commons.compose.lists.SimpleColumnScaffold
import org.fossify.commons.compose.settings.SettingsGroup
import org.fossify.commons.compose.settings.SettingsListItem
import org.fossify.commons.compose.settings.SettingsTitleTextComponent
import org.fossify.commons.compose.theme.AppThemeSurface
import org.fossify.commons.compose.theme.SimpleTheme
import org.fossify.commons.extensions.baseConfig
import org.fossify.commons.extensions.launchViewIntent
import org.fossify.commons.extensions.toast
import org.fossify.commons.helpers.*
import org.fossify.commons.models.FAQItem
import com.novadial.phone.BuildConfig

class AboutActivity : BaseComposeActivity() {
    private var firstVersionClickTS = 0L
    private var clicksSinceFirstClick = 0

    companion object {
        private const val EASTER_EGG_TIME_LIMIT = 3000L
        private const val EASTER_EGG_REQUIRED_CLICKS = 7

        private const val EUPHEME_URL = "https://github.com/crome1394/eupheme"
        private const val NOVADIAL_URL = "https://github.com/dhilipmpms/NovaDial"
        private const val FOSSIFY_URL = "https://github.com/FossifyOrg/Phone"

        private val EUPHEME_ADDS = listOf(
            "Contact editor" to "Every field a contact can have, and saving changes only what you edited",
            "Contact screen" to "Address with map, dates with age, notes, recent calls and call statistics",
            "Contacts list" to "Group by company, filter by label, details under each name",
            "Contact sync" to "Favourites and labels sync with any CardDAV server through DAVx5",
            "Calls" to "Spam warnings from FTC reports, caller verification badge, choice of video call app",
            "Recents" to "Which of a contact's numbers a call was on, and every call on its own row if you like",
            "Settings" to "Tabs, and a Status page that finds what is missing and helps you fix it"
        )

        private val MERGED_UPSTREAM = listOf(
            "Missed calls no longer come back after a reboot",
            "Watches and other devices show the caller's name",
            "The incoming call pop-up stays while the phone rings",
            "Recents shows a contact's current photo",
            "The favourite star stays in step with the contact",
            "Recents no longer crashes when contacts reload while it is on screen",
            "Group subsequent calls works",
            "The contact editor keeps every email, address, nickname and note",
            "The contact editor saves to the right account, never to a messaging app's copy",
            "Save and Cancel stay above the keyboard",
            "Contacts from accounts that are switched off stay hidden",
            "Settings shows whether full-screen incoming calls are allowed",
            "Other apps need permission to place calls, and service codes in links wait for you"
        )
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdgeSimple()

        setContent {
            AppThemeSurface {
                val context = LocalContext.current
                val titleStartPadding = Modifier.padding(start = 40.dp)

                SimpleColumnScaffold(
                    title = context.getString(R.string.about),
                    goBack = ::finish
                ) {
                    val faqItems = remember {
                        intent.getSerializableExtra(APP_FAQ) as? ArrayList<FAQItem>
                    }

                    // 1. Eupheme
                    SettingsGroup(title = {
                        SettingsTitleTextComponent(text = "Eupheme", modifier = titleStartPadding)
                    }) {
                        SettingsListItem(
                            tint = SimpleTheme.colorScheme.onSurface,
                            text = "Phone and contacts in one app",
                            description = "Dialer, call history, favourites and a full contact editor. No ads, no tracking, no account. Free software under the GNU GPL v3.",
                            icon = R.drawable.ic_info_outline_vector
                        )
                        LinkRow("What's new", "Releases and changes", "$EUPHEME_URL/releases")
                        LinkRow("Source code", EUPHEME_URL, EUPHEME_URL)

                        if (!faqItems.isNullOrEmpty()) {
                            SettingsListItem(
                                tint = SimpleTheme.colorScheme.onSurface,
                                click = ::launchFAQActivity,
                                text = context.getString(R.string.frequently_asked_questions),
                                icon = R.drawable.ic_help_outline_vector
                            )
                        }
                    }

                    // 2. What Eupheme adds to NovaDial
                    SettingsGroup(title = {
                        SettingsTitleTextComponent(text = "What Eupheme adds", modifier = titleStartPadding)
                    }) {
                        EUPHEME_ADDS.forEach { (area, what) ->
                            SettingsListItem(tint = SimpleTheme.colorScheme.onSurface, text = area, description = what)
                        }
                    }

                    // 3. Fixes NovaDial has merged. Add one here once its pull request is merged.
                    SettingsGroup(title = {
                        SettingsTitleTextComponent(text = "Contributed to NovaDial", modifier = titleStartPadding)
                    }) {
                        SettingsListItem(
                            tint = SimpleTheme.colorScheme.onSurface,
                            text = "Fixes made for Eupheme, now in NovaDial too",
                            description = MERGED_UPSTREAM.joinToString("\n") { "• $it" }
                        )
                        LinkRow("All pull requests", "By crome1394, on GitHub", "$NOVADIAL_URL/pulls?q=is:pr+author:crome1394")
                    }

                    // 4. Credits
                    SettingsGroup(title = {
                        SettingsTitleTextComponent(text = "Credits", modifier = titleStartPadding)
                    }) {
                        LinkRow("NovaDial by dhilipmpms", "Eupheme is a fork of NovaDial. $NOVADIAL_URL", NOVADIAL_URL)
                        LinkRow(
                            "Fossify Phone",
                            "NovaDial is a fork of Fossify Phone. Full credit to Fossify for the original project and open-source foundation. $FOSSIFY_URL",
                            FOSSIFY_URL
                        )
                        SettingsListItem(
                            tint = SimpleTheme.colorScheme.onSurface,
                            click = { launchViewIntent("$NOVADIAL_URL/issues?q=is:open+is:issue+label:bug") },
                            text = "NovaDial's known issues",
                            description = "Some may also apply to Eupheme",
                            icon = R.drawable.ic_bug_report_outline_vector
                        )
                    }

                    // Special thanks (call recording)
                    SettingsGroup(title = {
                        SettingsTitleTextComponent(
                            text = "Special thanks",
                            modifier = titleStartPadding
                        )
                    }) {
                        SettingsListItem(
                            tint = SimpleTheme.colorScheme.onSurface,
                            click = {
                                launchViewIntent("https://github.com/kitsumed/ShizuCallRecorder")
                            },
                            text = "ShizuCallRecorder by kitsumed",
                            description = "NovaDial's call recording approach (running scrcpy-server through Shizuku) is based on ShizuCallRecorder, available at https://github.com/kitsumed/ShizuCallRecorder (GPL-3.0 with additional terms)",
                            icon = R.drawable.ic_github_vector
                        )

                        SettingsListItem(
                            tint = SimpleTheme.colorScheme.onSurface,
                            click = {
                                launchViewIntent("https://github.com/Genymobile/scrcpy")
                            },
                            text = "scrcpy by Genymobile",
                            description = "Call audio is captured with scrcpy-server v${BuildConfig.SCRCPY_VERSION}, part of scrcpy (Apache-2.0), https://github.com/Genymobile/scrcpy",
                            icon = R.drawable.ic_github_vector
                        )

                        SettingsListItem(
                            tint = SimpleTheme.colorScheme.onSurface,
                            click = {
                                launchViewIntent("https://github.com/RikkaApps/Shizuku")
                            },
                            text = "Shizuku",
                            description = "https://github.com/RikkaApps/Shizuku",
                            icon = R.drawable.ic_github_vector
                        )

                        SettingsListItem(
                            tint = SimpleTheme.colorScheme.onSurface,
                            click = {
                                launchViewIntent("https://github.com/martintobola-cz")
                            },
                            text = "Martin Tobola",
                            description = "For sharing his Shizuku call recording integration",
                            icon = R.drawable.ic_github_vector
                        )
                    }

                    // 5. Other Section
                    SettingsGroup(title = {
                        SettingsTitleTextComponent(
                            text = context.getString(R.string.other),
                            modifier = titleStartPadding
                        )
                    }) {
                        // Privacy Policy
                        SettingsListItem(
                            tint = SimpleTheme.colorScheme.onSurface,
                            click = ::onPrivacyPolicyClick,
                            text = context.getString(R.string.privacy_policy),
                            icon = R.drawable.ic_policy_outline_vector
                        )

                        // Third-party Licenses
                        SettingsListItem(
                            tint = SimpleTheme.colorScheme.onSurface,
                            click = ::onLicenseClick,
                            text = context.getString(R.string.third_party_licences),
                            icon = R.drawable.ic_article_outline_vector
                        )

                        // Version & Package info
                        SettingsListItem(
                            tint = SimpleTheme.colorScheme.onSurface,
                            click = ::onVersionClick,
                            text = "Eupheme ${BuildConfig.VERSION_NAME}, based on NovaDial 1.9.1",
                            description = BuildConfig.APPLICATION_ID,
                            icon = R.drawable.ic_info_outline_vector,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }
        }
    }

    @Composable
    private fun LinkRow(title: String, description: String, url: String) {
        SettingsListItem(
            tint = SimpleTheme.colorScheme.onSurface,
            click = { launchViewIntent(url) },
            text = title,
            description = description,
            icon = R.drawable.ic_github_vector
        )
    }

    private fun launchFAQActivity() {
        val faqItems = intent.getSerializableExtra(APP_FAQ) as? ArrayList<FAQItem> ?: return
        Intent(applicationContext, FAQActivity::class.java).apply {
            putExtra(APP_ICON_IDS, intent.getIntegerArrayListExtra(APP_ICON_IDS) ?: ArrayList<Int>())
            putExtra(APP_LAUNCHER_NAME, intent.getStringExtra(APP_LAUNCHER_NAME) ?: "")
            putExtra(APP_FAQ, faqItems)
            startActivity(this)
        }
    }

    private fun onPrivacyPolicyClick() {
        launchViewIntent("$EUPHEME_URL/blob/main/PRIVACY.md")
    }

    private fun onLicenseClick() {
        Intent(applicationContext, LicenseActivity::class.java).apply {
            putExtra(APP_ICON_IDS, intent.getIntegerArrayListExtra(APP_ICON_IDS) ?: ArrayList<Int>())
            putExtra(APP_LAUNCHER_NAME, intent.getStringExtra(APP_LAUNCHER_NAME) ?: "")
            putExtra(APP_LICENSES, intent.getLongExtra(APP_LICENSES, 0))
            startActivity(this)
        }
    }

    private fun onVersionClick() {
        if (firstVersionClickTS == 0L) {
            firstVersionClickTS = System.currentTimeMillis()
            Handler(Looper.getMainLooper()).postDelayed({
                firstVersionClickTS = 0L
                clicksSinceFirstClick = 0
            }, EASTER_EGG_TIME_LIMIT)
        }

        clicksSinceFirstClick++
        if (clicksSinceFirstClick >= EASTER_EGG_REQUIRED_CLICKS) {
            toast(R.string.hello)
            firstVersionClickTS = 0L
            clicksSinceFirstClick = 0
        }
    }
}
