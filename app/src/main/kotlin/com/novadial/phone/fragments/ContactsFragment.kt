package com.novadial.phone.fragments

import com.novadial.phone.helpers.ListCountFooter
import com.reddit.indicatorfastscroll.FastScrollItemIndicator
import com.novadial.phone.helpers.CompanyGroups
import com.novadial.phone.helpers.ListHeadings
import org.fossify.commons.helpers.ensureBackgroundThread
import com.novadial.phone.helpers.ContactLabels
import android.content.Context
import android.util.AttributeSet
import org.fossify.commons.adapters.MyRecyclerViewAdapter
import org.fossify.commons.extensions.adjustAlpha
import org.fossify.commons.extensions.areSystemAnimationsEnabled
import org.fossify.commons.extensions.baseConfig
import org.fossify.commons.extensions.beGone
import org.fossify.commons.extensions.beVisible
import org.fossify.commons.extensions.beVisibleIf
import org.fossify.commons.extensions.getColorStateList
import org.fossify.commons.extensions.getContrastColor
import org.fossify.commons.extensions.getMyContactsCursor
import org.fossify.commons.extensions.hasPermission
import org.fossify.commons.extensions.normalizeString
import org.fossify.commons.extensions.underlineText
import org.fossify.commons.helpers.ContactsHelper
import org.fossify.commons.helpers.MyContactsContentProvider
import org.fossify.commons.helpers.PERMISSION_READ_CONTACTS
import org.fossify.commons.helpers.SMT_PRIVATE
import org.fossify.commons.helpers.getProperText
import org.fossify.commons.models.contacts.Contact
import org.fossify.commons.helpers.ON_CLICK_VIEW_CONTACT
import com.novadial.phone.R
import com.novadial.phone.activities.MainActivity
import com.novadial.phone.activities.SimpleActivity
import com.novadial.phone.adapters.ContactsAdapter
import com.novadial.phone.databinding.FragmentContactsBinding
import com.novadial.phone.databinding.FragmentLettersLayoutBinding
import com.novadial.phone.extensions.config
import com.novadial.phone.extensions.getNameToDisplay
import com.novadial.phone.extensions.handleGenericContactClick
import com.novadial.phone.extensions.launchCreateNewContactIntent
import com.novadial.phone.extensions.setupWithContacts
import com.novadial.phone.extensions.startContactDetailsIntent
import com.novadial.phone.extensions.startNovaContactDetailsIntent
import com.novadial.phone.interfaces.RefreshItemsListener

class ContactsFragment(context: Context, attributeSet: AttributeSet) : MyViewPagerFragment<MyViewPagerFragment.LettersInnerBinding>(context, attributeSet),
    RefreshItemsListener {
    private lateinit var binding: FragmentLettersLayoutBinding
    private var allContacts = ArrayList<Contact>()
    private var isSearching = false

    private val isGrouped get() = context.config.groupByCompany && !isSearching

    private fun company(contact: Contact) = contact.organization.company

    /** The contacts in the order the list shows them: grouped by company when that's on. */
    private fun ordered(contacts: List<Contact>): ArrayList<Contact> =
        ArrayList(if (isGrouped) CompanyGroups.sort(contacts, ::company) else contacts)

    private val companyHeadings by lazy {
        ListHeadings(context) { position ->
            val contacts = (binding.fragmentList.adapter as? ContactsAdapter)?.contacts
            if (!isGrouped || contacts == null) {
                null
            } else {
                CompanyGroups.headingAt(contacts, position, ::company)?.ifEmpty { context.getString(R.string.no_company) }
            }
        }.also { binding.fragmentList.addItemDecoration(it) }
    }

    private var listedContacts = ArrayList<Contact>()

    /** The contacts the list shows when not searching: those whose labels are chosen under Labels. */
    private fun byLabel(contacts: List<Contact>): ArrayList<Contact> {
        val config = context.config
        if (config.hiddenLabels.isEmpty() && config.showUnlabelledContacts) return ArrayList(contacts)
        val labels = ContactLabels.load(context)
        return ArrayList(contacts.filter {
            ContactLabels.isShown(labels.of(it.contactId), config.hiddenLabels, config.showUnlabelledContacts)
        })
    }

    override fun onFinishInflate() {
        super.onFinishInflate()
        binding = FragmentLettersLayoutBinding.bind(FragmentContactsBinding.bind(this).contactsFragment)
        innerBinding = LettersInnerBinding(binding)
    }

    override fun setupFragment() {
        val placeholderResId = if (context.hasPermission(PERMISSION_READ_CONTACTS)) {
            R.string.no_contacts_found
        } else {
            R.string.could_not_access_contacts
        }

        binding.fragmentPlaceholder.text = context.getString(placeholderResId)

        val placeholderActionResId = if (context.hasPermission(PERMISSION_READ_CONTACTS)) {
            R.string.create_new_contact
        } else {
            R.string.request_access
        }

        binding.fragmentPlaceholder2.apply {
            text = context.getString(placeholderActionResId)
            underlineText()
            setOnClickListener {
                if (context.hasPermission(PERMISSION_READ_CONTACTS)) {
                    activity?.launchCreateNewContactIntent()
                } else {
                    requestReadContactsPermission()
                }
            }
        }
    }

    private val countFooter by lazy {
        ListCountFooter(context) { count -> resources.getQuantityString(R.plurals.contacts_count, count, count) }
            .also { binding.fragmentList.addItemDecoration(it) }
    }

    override fun setupColors(textColor: Int, primaryColor: Int, properPrimaryColor: Int) {
        countFooter.textColor = textColor.adjustAlpha(COUNT_ALPHA)
        companyHeadings.textColor = properPrimaryColor
        binding.fragmentList.invalidateItemDecorations()
        binding.fragmentSwipeRefresh.apply {
            isEnabled = true
            setColorSchemeColors(properPrimaryColor)
            setOnRefreshListener {
                (activity as? MainActivity)?.syncContacts()
                // The request returns at once; the list refreshes itself when the synced contacts arrive.
                postDelayed({ isRefreshing = false }, SYNC_SPINNER_MS)
            }
        }
        binding.apply {
            (fragmentList.adapter as? MyRecyclerViewAdapter)?.updateTextColor(textColor)
            fragmentPlaceholder.setTextColor(textColor)
            fragmentPlaceholder2.setTextColor(properPrimaryColor)

            letterFastscroller.textColor = textColor.getColorStateList()
            letterFastscroller.pressedTextColor = properPrimaryColor
            letterFastscrollerThumb.setupWithFastScroller(letterFastscroller)
            letterFastscrollerThumb.textColor = properPrimaryColor.getContrastColor()
            letterFastscrollerThumb.thumbColor = properPrimaryColor.getColorStateList()
        }
    }

    override fun refreshItems(invalidate: Boolean, callback: (() -> Unit)?) {
        com.novadial.phone.helpers.ContactsCache.getContacts(context, forceRefresh = invalidate, includeWithoutNumbers = true) { contacts ->
            ensureBackgroundThread {
                allContacts = ArrayList(com.novadial.phone.helpers.ContactsCache.visibleOnly(context, contacts))
                listedContacts = byLabel(allContacts)
                (activity as? MainActivity)?.cacheContacts()

                activity?.runOnUiThread {
                    gotContacts(ordered(listedContacts))
                    callback?.invoke()
                }
            }
        }
    }

    private fun gotContacts(contacts: ArrayList<Contact>) {
        setupLetterFastScroller(contacts)
        if (contacts.isEmpty()) {
            binding.apply {
                fragmentPlaceholder.beVisible()
                fragmentPlaceholder2.beVisible()
                fragmentList.beGone()
            }
        } else {
            binding.apply {
                fragmentPlaceholder.beGone()
                fragmentPlaceholder2.beGone()
                fragmentList.beVisible()
            }

            if (binding.fragmentList.adapter == null) {
                ContactsAdapter(
                    activity = activity as SimpleActivity,
                    contacts = contacts,
                    recyclerView = binding.fragmentList,
                    refreshItemsListener = this,
                    showListDetails = true,
                    itemClick = {
                        val contact = it as Contact
                        if (context.config.onContactClick == ON_CLICK_VIEW_CONTACT || contact.phoneNumbers.isEmpty()) {
                            activity?.startNovaContactDetailsIntent(contact)
                        } else {
                            activity?.handleGenericContactClick(contact)
                        }
                    },
                    profileIconClick = {
                        activity?.startNovaContactDetailsIntent(it as Contact)
                    }
                ).apply {
                    binding.fragmentList.adapter = this
                }

                if (context.areSystemAnimationsEnabled) {
                    binding.fragmentList.scheduleLayoutAnimation()
                }
            } else {
                (binding.fragmentList.adapter as ContactsAdapter).updateItems(contacts)
            }
        }
    }

    private fun setupLetterFastScroller(contacts: ArrayList<Contact>) {
        if (isGrouped) {
            // Grouped: jump by company initial; contacts with no company come last, under "–".
            binding.letterFastscroller.setupWithRecyclerView(binding.fragmentList, { position ->
                val initial = contacts.getOrNull(position)?.let(::company)?.trim()?.firstOrNull()?.uppercaseChar()?.toString() ?: "–"
                FastScrollItemIndicator.Text(initial)
            })
        } else {
            binding.letterFastscroller.setupWithContacts(binding.fragmentList, contacts)
        }
    }

    override fun onSearchClosed() {
        binding.fragmentPlaceholder.beVisibleIf(allContacts.isEmpty())
        isSearching = false
        val shown = ordered(listedContacts)
        (binding.fragmentList.adapter as? ContactsAdapter)?.updateItems(shown)
        setupLetterFastScroller(shown)
    }

    override fun onSearchQueryChanged(text: String) {
        // Switching tabs sends an empty query: that is no search, so show the usual list.
        if (text.isBlank()) {
            onSearchClosed()
            return
        }
        isSearching = true
        val fixedText = text.trim().replace("\\s+".toRegex(), " ")
        val shouldNormalize = fixedText.normalizeString() == fixedText
        val filtered = allContacts.filter { contact ->
            getProperText(contact.getNameToDisplay(context), shouldNormalize).contains(fixedText, true) ||
                getProperText(contact.nickname, shouldNormalize).contains(fixedText, true) ||
                (fixedText.toLongOrNull() != null && contact.doesContainPhoneNumber(fixedText, true)) ||
                contact.emails.any { it.value.contains(fixedText, true) } ||
                contact.addresses.any { getProperText(it.value, shouldNormalize).contains(fixedText, true) } ||
                contact.IMs.any { it.value.contains(fixedText, true) } ||
                getProperText(contact.notes, shouldNormalize).contains(fixedText, true) ||
                getProperText(contact.organization.company, shouldNormalize).contains(fixedText, true) ||
                getProperText(contact.organization.jobPosition, shouldNormalize).contains(fixedText, true) ||
                contact.websites.any { it.contains(fixedText, true) }
        } as ArrayList

        filtered.sortBy {
            val nameToDisplay = it.getNameToDisplay(context)
            !getProperText(nameToDisplay, shouldNormalize).startsWith(fixedText, true) && !nameToDisplay.contains(fixedText, true)
        }

        binding.fragmentPlaceholder.beVisibleIf(filtered.isEmpty())
        (binding.fragmentList.adapter as? ContactsAdapter)?.updateItems(filtered, fixedText)
        setupLetterFastScroller(filtered)
    }

    private fun requestReadContactsPermission() {
        activity?.handlePermission(PERMISSION_READ_CONTACTS) {
            if (it) {
                binding.fragmentPlaceholder.text = context.getString(R.string.no_contacts_found)
                binding.fragmentPlaceholder2.text = context.getString(R.string.create_new_contact)
                ContactsHelper(context).getContacts(showOnlyContactsWithNumbers = true) { contacts ->
                    activity?.runOnUiThread {
                        gotContacts(contacts)
                    }
                }
            }
        }
    }

    private companion object {
        const val COUNT_ALPHA = 0.6f
        const val SYNC_SPINNER_MS = 1500L
    }
}
