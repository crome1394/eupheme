package com.novadial.phone.helpers

import android.app.Activity
import android.graphics.Color
import android.view.View
import android.view.ViewGroup
import android.widget.LinearLayout
import androidx.annotation.StringRes
import androidx.core.widget.NestedScrollView
import androidx.viewpager.widget.PagerAdapter
import androidx.viewpager.widget.ViewPager
import com.google.android.material.appbar.AppBarLayout
import com.google.android.material.tabs.TabLayout
import android.widget.TextView
import com.novadial.phone.R
import com.novadial.phone.databinding.ItemStatusCheckBinding
import com.novadial.phone.extensions.config
import org.fossify.commons.extensions.getProperPrimaryColor
import org.fossify.commons.extensions.getProperTextColor
import org.fossify.commons.views.MyViewPager

/**
 * Splits the Settings screen into tabs that can be swiped between. The rows stay the views the
 * layout declares (so all of SettingsActivity keeps working on them); they are only moved into one
 * scrolling page per tab. A row goes to the tab of the section it sits in, unless [MOVED] says
 * otherwise; a row added later to a section follows that section without any change here.
 */
class SettingsTabs private constructor(
    private val activity: Activity,
    private val tabLayout: TabLayout,
    private val pager: ViewPager,
    private val tabs: List<Tab>,
    val pages: List<NestedScrollView>
) {
    private val statusList: LinearLayout =
        (pages[tabs.indexOf(Tab.STATUS)].getChildAt(0) as LinearLayout).getChildAt(1) as LinearLayout

    fun select(tab: Tab) {
        tabs.indexOf(tab).takeIf { it >= 0 }?.let { pager.currentItem = it }
    }

    /** Shows [checks] on the Status tab; its title counts what needs fixing. */
    fun showStatus(checks: List<StatusChecks.Check>) {
        statusList.removeAllViews()
        val textColor = activity.getProperTextColor()
        for (check in checks) {
            val row = ItemStatusCheckBinding.inflate(activity.layoutInflater, statusList, false)
            val (symbol, color) = when (check.state) {
                StatusChecks.State.OK -> "✓" to OK_COLOR
                StatusChecks.State.PROBLEM -> "✗" to PROBLEM_COLOR
                StatusChecks.State.OPTIONAL -> "!" to OPTIONAL_COLOR
                StatusChecks.State.INFO -> "•" to textColor
            }
            row.statusCheckIcon.text = symbol
            row.statusCheckIcon.setTextColor(color)
            row.statusCheckTitle.text = check.title
            row.statusCheckTitle.setTextColor(textColor)
            row.statusCheckDetail.text = check.detail
            row.statusCheckDetail.setTextColor(textColor)
            row.root.contentDescription = "${check.title}: ${check.detail}"
            val fix = check.fix
            if (fix != null) row.root.setOnClickListener { fix() } else row.root.background = null
            statusList.addView(row.root)
        }
        val problems = checks.count { it.state == StatusChecks.State.PROBLEM }
        val title = activity.getString(Tab.STATUS.title)
        tabLayout.getTabAt(tabs.indexOf(Tab.STATUS))?.text = if (problems > 0) "$title ($problems)" else title
    }

    enum class Tab(@StringRes val title: Int) {
        APPEARANCE(R.string.settings_tab_appearance),
        GENERAL(R.string.settings_tab_general),
        CONTACTS(R.string.settings_tab_contacts),
        CALLS(R.string.settings_tab_calls),
        DIALPAD(R.string.settings_tab_dialpad),
        BACKUP(R.string.settings_tab_backup),
        STATUS(R.string.settings_tab_status)
    }

    /** Colours the tab bar like the rest of the screen; call whenever the theme may have changed. */
    fun updateColors() {
        val primary = activity.getProperPrimaryColor()
        tabLayout.setBackgroundColor(Color.TRANSPARENT)
        tabLayout.setSelectedTabIndicatorColor(primary)
        tabLayout.setTabTextColors(activity.getProperTextColor(), primary)
    }

    companion object {
        private const val OK_COLOR = 0xFF2E9D4F.toInt()
        private const val PROBLEM_COLOR = 0xFFE5533D.toInt()
        private const val OPTIONAL_COLOR = 0xFFE09A1F.toInt()
        private const val INTRO_ALPHA = 0.6f

        /** Opens Settings on a tab: a [Tab] name. */
        const val EXTRA_TAB = "settings_tab"

        // Section labels (by id name) and the tab their rows go to. The labels themselves are dropped:
        // the tab names say the same.
        private val SECTIONS = mapOf(
            "settings_color_customization_section_label" to Tab.APPEARANCE,
            "settings_general_settings_label" to Tab.GENERAL,
            "settings_startup_label" to Tab.GENERAL,
            "settings_calls_label" to Tab.CALLS,
            "settings_avatar_section_label" to Tab.APPEARANCE,
            "settings_dialpad_section_label" to Tab.DIALPAD,
            "settings_migration_section_label" to Tab.BACKUP
        )

        // Rows that belong to a different tab than their section's.
        private val MOVED = mapOf(
            "settings_change_date_time_format_holder" to Tab.APPEARANCE,
            "settings_font_size_holder" to Tab.APPEARANCE,
            "settings_full_screen_calls_holder" to Tab.CALLS,
            "settings_manage_blocked_numbers_holder" to Tab.CALLS,
            "settings_spam_warnings_holder" to Tab.CALLS,
            "settings_call_recording_setup_holder" to Tab.CALLS,
            "settings_manage_speed_dial_holder" to Tab.DIALPAD,
            "settings_start_name_with_surname_holder" to Tab.CONTACTS,
            "settings_show_contacts_without_numbers_holder" to Tab.CONTACTS,
            "settings_contact_list_detail_holder" to Tab.CONTACTS,
            "settings_editor_fields_holder" to Tab.CONTACTS,
            "settings_custom_contact_name_format_holder" to Tab.CONTACTS,
            "settings_contact_name_format_holder" to Tab.CONTACTS,
            "settings_format_phone_numbers_holder" to Tab.CONTACTS,
            "settings_default_contact_account_holder" to Tab.CONTACTS,
            "settings_contact_sections_holder" to Tab.CONTACTS,
            "settings_on_contact_click_holder" to Tab.CONTACTS,
            "settings_video_call_app_holder" to Tab.CONTACTS
        )

        /**
         * Moves the rows of [holder] (inside [scroll]) into tab pages, puts a pager in place of
         * [scroll] and the tab bar under the toolbar in [appBar]. [onPageShown] is called with the
         * page on screen, at the start and after every change.
         */
        fun install(
            activity: Activity,
            appBar: AppBarLayout,
            scroll: NestedScrollView,
            holder: LinearLayout,
            onPageShown: (NestedScrollView) -> Unit
        ): SettingsTabs {
            val rows = LinkedHashMap<Tab, MutableList<View>>()
            var section = Tab.GENERAL
            for (child in (0 until holder.childCount).map(holder::getChildAt)) {
                val name = if (child.id == View.NO_ID) null else activity.resources.getResourceEntryName(child.id)
                when {
                    name != null && name in SECTIONS -> section = SECTIONS.getValue(name)
                    name == null || name.endsWith("_divider") -> Unit
                    else -> rows.getOrPut(MOVED[name] ?: section) { mutableListOf() }.add(child)
                }
            }
            holder.removeAllViews()

            // The Status tab is filled by showStatus.
            rows[Tab.STATUS] = mutableListOf(TextView(activity).apply {
                text = activity.getString(R.string.status_intro)
                alpha = INTRO_ALPHA
                val padding = activity.resources
                    .getDimensionPixelSize(org.fossify.commons.R.dimen.settings_label_start_margin)
                setPadding(padding, padding / 2, padding, 0)
            }, LinearLayout(activity).apply { orientation = LinearLayout.VERTICAL })
            val tabs = Tab.entries.filter { !rows[it].isNullOrEmpty() }
            val pages = tabs.map { tab ->
                NestedScrollView(activity).apply {
                    isFillViewport = true
                    isVerticalScrollBarEnabled = false
                    addView(LinearLayout(activity).apply {
                        orientation = LinearLayout.VERTICAL
                        setPadding(holder.paddingLeft, holder.paddingTop, holder.paddingRight, holder.paddingBottom)
                        rows.getValue(tab).forEach { addView(it) }
                    })
                }
            }

            val pager = MyViewPager(activity).apply {
                id = View.generateViewId()
                offscreenPageLimit = pages.size
                adapter = object : PagerAdapter() {
                    override fun getCount() = pages.size
                    override fun isViewFromObject(view: View, item: Any) = view === item
                    override fun getPageTitle(position: Int) = activity.getString(tabs[position].title)
                    override fun instantiateItem(container: ViewGroup, position: Int): Any =
                        pages[position].also { container.addView(it) }

                    override fun destroyItem(container: ViewGroup, position: Int, item: Any) =
                        container.removeView(item as View)
                }
            }
            val parent = scroll.parent as ViewGroup
            val params = scroll.layoutParams.apply { height = ViewGroup.LayoutParams.MATCH_PARENT }
            parent.addView(pager, parent.indexOfChild(scroll), params)
            parent.removeView(scroll)

            val tabLayout = TabLayout(activity).apply {
                tabMode = TabLayout.MODE_SCROLLABLE
                setupWithViewPager(pager)
            }
            val barParams = ViewGroup.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT)
            appBar.addView(tabLayout, barParams)

            // Open on the tab asked for, else the one used last.
            val wanted = activity.intent.getStringExtra(EXTRA_TAB) ?: activity.config.lastSettingsTab
            pager.currentItem = tabs.indexOfFirst { it.name == wanted }.coerceAtLeast(0)
            pager.addOnPageChangeListener(object : ViewPager.SimpleOnPageChangeListener() {
                override fun onPageSelected(position: Int) {
                    activity.config.lastSettingsTab = tabs[position].name
                    onPageShown(pages[position])
                }
            })
            onPageShown(pages[pager.currentItem])
            return SettingsTabs(activity, tabLayout, pager, tabs, pages).also { it.updateColors() }
        }
    }
}
