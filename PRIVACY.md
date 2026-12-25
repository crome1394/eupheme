# Eupheme privacy policy

Applies to Eupheme 0.1.6 and later. Last changed: 24 December 2026.

**In short:** your contacts, calls and recordings stay on your phone. Eupheme has no ads, no analytics, no accounts and no server of its own, and its developer receives nothing from it. It goes online for one thing only, and only if you turn it on: downloading a public list of reported spam numbers.

## What Eupheme uses, and why

| On your phone | What for |
|---|---|
| Contacts | Showing, searching, editing, importing and exporting them |
| Call history | Recents, call statistics, missed calls, and your most called contacts when you hold the app icon |
| Calls and phone state | Making, answering and showing calls, as your phone app |
| Accounts and their sync status | Choosing where a contact is saved, and asking those accounts to sync |

Contacts and call history are Android's own, shared with every app you allow. Changes you make in Eupheme are made there, and the accounts your contacts belong to (Google, DAVx5 and others) sync them under their own policies.

## What Eupheme keeps itself

In its private storage, which other apps can't read:

- your settings, including speed dial
- a copy of your recent calls, so Recents opens quickly
- names your carrier sent with calls, up to 300, so Recents can name numbers that aren't in your contacts
- the numbers you block in Eupheme and when, since 0.1.7; unblocking one deletes its date
- contacts you choose to save only in the app
- call recordings, if you make any, and the number each belongs to
- the spam list and your key for it, if you use them (the key is encrypted)
- your Shizuku key, if you enter one for call recording

Deleting your whole call history in Eupheme also deletes its copy of recent calls and the saved caller names. Uninstalling Eupheme, or clearing its storage in Android's settings, deletes everything on this list. Files you exported yourself stay where you saved them.

**Android's backup.** If backup is on in your phone's settings, Android may copy the items above to your backup account or to a new phone. Call recordings are left out of the backup account; on Android 12 and later, moving directly to a new phone brings them along. The spam list and its key are always left out, and since 0.1.7 so is your Shizuku key. To prevent it, turn backup off in Android's settings.

## When Eupheme goes online

Only for **Spam warnings**, which are off until you turn them on and enter your own free key from [api.data.gov](https://api.data.gov/signup/). Then, about once a day, Eupheme downloads numbers reported to the US Federal Trade Commission's Do Not Call list from `api.ftc.gov`, over HTTPS.

- **Sent:** your key and the dates wanted. As with any connection, the service also sees your IP address.
- **Never sent:** your calls, contacts or phone number. Callers are checked against the list on your phone.

Those requests are handled under the privacy policies of the [FTC](https://www.ftc.gov) and of [GSA](https://www.gsa.gov/website-information/website-policies#privacy), which runs api.data.gov. Turn Spam warnings off to stop.

## What goes to other apps

Only when you ask, or as part of being a phone app:

- Tapping a video, chat, map, email or website button opens another app with that number, address or link.
- Sharing or exporting a contact, call history or recording sends it where you choose.
- Call notifications show the caller's name or number. Android passes them to devices and apps you have given notification access, such as a watch.
- Your most called contacts appear in your launcher when you hold the app icon.
- Calls themselves are carried by your phone company.

What those apps and companies do with it is covered by their own policies.

## Call recording

Off until you set it up, with Shizuku and scrcpy on your phone. Recordings are saved in Eupheme's private storage and go nowhere unless you share them or move to a new phone. They are not in Android's cloud backup. The law where you live may require telling the other person, or asking them.

## Permissions

| Permission | Used for |
|---|---|
| Contacts, call log, phone, accounts | The features above |
| Internet, network state | The spam list, and the network check in Settings → Status |
| Notifications, full-screen, display over other apps | Showing calls |
| Audio settings, vibration, wake lock, run at startup, foreground service | Speaker and mute, haptics, and keeping calls and missed-call notices working |
| Microphone | Not asked for or listed since 0.1.7. Android handles the sound of your calls |
| Shizuku | Call recording |
| Storage (Android 9 and older) | Saving exported files |

## Contact

Questions about privacy: open an [issue](https://github.com/crome1394/eupheme/issues). Issues are public, so leave out names and phone numbers. For a security problem, only say that you found one, without the details.

## Changes

Changes to this policy are made in this file, and its [history](https://github.com/crome1394/eupheme/commits/main/PRIVACY.md) shows each one. The [source code](https://github.com/crome1394/eupheme) is public, so all of this can be checked.
