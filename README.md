# Eupheme

<img src="docs/icon.svg" width="96" align="right" alt="">

Eupheme is a phone and contacts app for Android: dialer, call history, favourites and a full contact editor in one app. It is a fork of [NovaDial](https://github.com/dhilipmpms/NovaDial) (itself a fork of [Fossify Phone](https://github.com/FossifyOrg/Phone)), adding a contact editor for every field, CardDAV-friendly contacts, spam warnings and a Settings screen that tells you what is missing. No ads, no tracking, no account.

[![Release](https://img.shields.io/github/v/release/crome1394/eupheme?style=flat-square)](https://github.com/crome1394/eupheme/releases)
[![License: GPL-3.0](https://img.shields.io/badge/License-GPL--3.0-green.svg?style=flat-square)](LICENSE)
![Android 8+](https://img.shields.io/badge/Android-8.0%2B-00C853?style=flat-square)
[![Fork of NovaDial](https://img.shields.io/badge/fork%20of-NovaDial-blueviolet?style=flat-square)](https://github.com/dhilipmpms/NovaDial)

| Contacts | Contact | Editor | Settings, Status |
|:-:|:-:|:-:|:-:|
| <img src="docs/images/contacts.png" width="200" alt="Contacts list"> | <img src="docs/images/contact.png" width="200" alt="Contact screen"> | <img src="docs/images/editor.png" width="200" alt="Contact editor"> | <img src="docs/images/status.png" width="200" alt="Settings Status tab"> |

## What Eupheme adds

| Area | Features |
|---|---|
| Contact editor | Every field a contact can have: emails, websites, addresses (street, city, region, postcode, country), dates with a date picker, relationships, job title, department, name prefix and suffix, labels. Saving changes only what you edited |
| Contact screen | Sections for email, address with map, dates with age, notes, company, websites, recent calls and call statistics; copy buttons; an All details sheet with every stored field |
| Contacts list | Group by company, filter by label, show company, phone or email under each name, contact count, pull to sync |
| Contact sync | Works with any CardDAV server through DAVx5: favourites sync both ways as the `starred` category, labels are CardDAV categories, edits go to the right address book |
| Calls | Spam warnings from FTC Do Not Call reports (your own free key, warning only), caller verification badge (STIR/SHAKEN), pick the video call app (Meet, WhatsApp, Telegram, Signal), show every call in Call History |
| Fixes | Missed calls no longer reappear after a reboot, watches show the caller's name, the incoming call screen stays up |
| Settings | Tabs you can swipe between, and a Status tab that checks the default phone app, permissions, notifications, network, Data Saver, battery and contact sync, with a tap to fix each |

## Install

1. Download the APK from [Releases](https://github.com/crome1394/eupheme/releases) and install it.
2. Open Eupheme and set it as the default phone app.
3. Open **Settings → Status** and fix anything marked ✗.

Releases are signed with the same key, so each one updates the last. Signing certificate SHA-256:
`14:EF:A7:4D:FA:DE:BF:04:34:75:A9:51:F9:3D:C1:77:50:9E:92:9D:4D:F3:86:F4:F2:78:E5:91:79:23:DA:01`

## Build

```sh
./gradlew assembleCoreDebug     # installs beside a release as "Eupheme Debug"
```

## Documentation

| Document | Contents |
|---|---|
| [ARCHITECTURE.md](ARCHITECTURE.md) | How the code is laid out and where Eupheme's additions live |
| [docs/FORK.md](docs/FORK.md) | Branches, merging NovaDial changes, sending fixes upstream, releases |
| [PRIVACY.md](PRIVACY.md) | What Eupheme keeps, what goes online, and what other apps get |
| [CHANGELOG.md](CHANGELOG.md) | Changes in each release |

## Credits and licence

Eupheme builds on the work of [NovaDial](https://github.com/dhilipmpms/NovaDial) and [Fossify Phone](https://github.com/FossifyOrg/Phone); general fixes are offered back to NovaDial. Licensed under the [GNU GPL v3](LICENSE).
