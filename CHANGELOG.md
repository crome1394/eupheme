# Changelog

## Eupheme

### 0.1.9 - unreleased
- Recents can show the phone number under every contact's name, also for contacts with one number: Settings → Calls → Call history: show under a contact's name.
- Take photo for a contact now works when the camera app was installed separately, as on phones with a custom Android.
- Choosing a contact photo no longer holds up the screen while the photo is read and saved.
- Updated libraries and build tools: newer place names for phone numbers and a smaller app.

### 0.1.8 - 2026-12-27
- From NovaDial 1.9.1: debug logging is removed from release builds.
- From NovaDial: updated German, Dutch and Swedish translations.
- About lists the seven more fixes NovaDial has taken from Eupheme.

### 0.1.7 - 2026-12-27
- The floating call button's menu can also mute, turn on the speaker, open the dial pad, hold the call, add a call and end the call.
- Block every number of a contact at once: ⋮ → Block contact on the contact screen, or Block number in Recents when the contact has several.
- Undo appears for a few seconds after blocking, and says where to unblock later. A contact with only some numbers blocked can be unblocked from its screen too.
- Blocked numbers shows the date each one was blocked, newest first, with an Unblock button. Android doesn't keep these dates, so numbers blocked before 0.1.7 or in another app say Unknown.
- Recents shows the number under a name your carrier sent, such as "Spam Risk", when the caller isn't in your contacts.
- Security: another app on the phone could place a call through Eupheme without the permission to make calls. Android now refuses it.
- Security: a service code in a phone link (`*#*#…#*#*`) ran as soon as the link was opened. It now waits in the dial pad; codes you type work as before.
- Security: other apps can no longer change what the call notification opens.
- The Shizuku key for call recording stays out of Android's backups.
- Fixed: a contact with a slash in its name could not be shared.
- Contact cards you share are deleted from Eupheme's storage after an hour, the next time the app opens or shares.
- Eupheme no longer lists the microphone permission, which it never used. Call recording has not been tested on a phone since this change.
- One notification during a call instead of two when the floating call button is on.
- Fixed: calls and contacts picked by a long press were counted but not highlighted.
- Fixed: the floating call button's menu was black on black in light mode.
- Fixed: the call screen's buttons could hardly be seen in light mode.
- Fixed: after cancelling Block or Delete from a call's ⋮ menu, the next Block or Delete included that call too.
- Fixed: Block number in Recents was labelled "(Locked)" although it always worked.
- The privacy policy says how to get in touch, and Eupheme has its own issue forms.

### 0.1.6 - 2026-12-24
- A privacy policy of its own (About → Privacy policy): what stays on the phone, and the one optional download.
- Call recordings stay out of Android's cloud backup. On Android 12 and later, moving directly to a new phone still brings them along.
- Fixed: phone numbers, dialled service codes and the carrier's replies to them were written to Android's system log.
- Fixed: on Android 8 and 9, tapping Default phone app in Settings → Status closed the app.
- Fixed: clearing the whole call history left the caller names Eupheme had saved from your carrier.
- The About screen is about Eupheme: what it adds, the fixes NovaDial has taken from it, and credit to NovaDial and Fossify.

### 0.1.5 - 2026-12-24
- Fixed: the app could crash while Recents was on screen and contacts were reloading. During a call, Android then handed the call to the phone's built-in dialer.
- Fixed: Settings → "Group subsequent calls" did nothing. It is now the same setting as Recents ⋮ "Show every call" (switch off = every call on its own row).
- Recents keeps the caller name your carrier sends (CNAP) for numbers that aren't in your contacts, and search finds it. Not yet confirmed on a real call; without a name from the carrier, Recents shows the number as before.
- Recents shows which of a contact's numbers a call was on, under the name: its label, the number, or both (Settings → Calls). The label never appeared before when the call log wrote the number differently from the contact.
- Favourites from your CardDAV server (the `starred` category) also get Android's star, so Android Auto and other apps that only read the star show the same favourites.

### 0.1.4 - 2026-12-10
- From NovaDial 1.9.0: the caller name your carrier sends (CNAP) on the incoming call screen; deleting a contact from the list deletes the whole contact.

### 0.1.3 - 2026-12-09
- Voicemail tab: Settings → General → Visual voicemail tab adds a tab that opens the app you choose, such as a carrier's visual voicemail app.

### 0.1.2 - 2026-12-09
- From NovaDial: contacts kept in private phone storage can be opened, starred and deleted.
- Contact editor: "Custom label…" in every type picker, for a label of your own (like Other with a name in Davit).
- Contact editor: each number, email and other value has the full width, with its type above it.
- Fixed: a phone number with a custom label or Fax turned into Other when the contact was saved.
- Settings Status: battery shows ✓ for the default phone app, which Android keeps unrestricted.

### 0.1.1 - 2026-12-08
- Fixed: an error on first launch, and icon colours that could not be changed.

### 0.1.0 - 2026-12-08
First Eupheme release, based on NovaDial 1.8.1.
- Contact editor for every field: emails, websites, addresses in parts, dates with a date picker, relationships, job title, department, name prefix and suffix, labels; saving changes only what was edited.
- Contact screen sections (email, address with map, dates, notes, company, websites, recent calls, call statistics), copy buttons and an All details sheet.
- Contacts list: group by company, label filter, details under each name, contact count, pull to sync.
- Two-way favourites with CardDAV (`starred` category); edits go to the right address book.
- Spam warnings from FTC Do Not Call reports, caller verification badge, choice of video call app, show every call.
- Fixed: missed calls returning after a reboot, watches showing the app name instead of the caller, the incoming call screen closing.
- Settings in tabs, with a Status tab that checks what the app depends on.

## NovaDial

NovaDial is a fork of Fossify Phone.

For changes prior to the fork, see the Fossify Phone project history.

## [28] - 1.3.1

### Improved
- Enhanced data synchronization and cache updates
- Metadata and readme documentation updates

### Fixed
- Fixed screen flickering in the recent calls log
- Fixed ringer issue where sound played in vibrate mode

## [27] - 1.3.0

### Changed
- Suppressed Fossify donation prompts and badges

### Improved
- Improved call duration display formatting
- Updated default contact avatar generation
- Enhanced theme and UI styling consistency

### Fixed
- Fixed incoming call screen dismissal delay
- Resolved call history display lag upon call termination

## [26] - 1.2.0

### Added
- Added QR code contact sharing option
- Support custom ringtones for individual contacts
- Added maximum ringtone volume override feature

### Improved
- Redesigned call details and history layout

## [25] - 1.1.0

### Added
- Added persistent in-call notifications
- Added quick Speaker toggle directly from the notification
- Added quick Mute toggle directly from the notification

### Changed
- Active call notifications can no longer be accidentally dismissed
- Outgoing answered calls now remain clearly identified

## [24] - 1.0.2

### Performance
- Performance optimizations and bug fixes

### Fixed
- Fixed default dialer permission handling
- Fixed issues affecting dialer usability on some devices

## [23] - 1.0.1

### Changed
- Updated application icon and brand logo
- Removed legacy setups and popups

### Improved
- UI refinements and stability improvements

## [22] - 1.0.0 - Initial NovaDial Release

Initial NovaDial release.

### Added
- Forked from Fossify Phone

### Improved
- Optimized Recents performance
- Faster contact loading in Recents
- Better contact matching
- Enhanced UI responsiveness
- Multiple NovaDial customizations
