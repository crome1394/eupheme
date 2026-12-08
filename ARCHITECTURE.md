# Architecture

Eupheme is a single-module Android app (`app/`) in Kotlin, built on the [Fossify commons](https://github.com/FossifyOrg/commons) library. The code keeps NovaDial's package, `com.novadial.phone`, so NovaDial's changes merge cleanly; only the installed app id is Eupheme's (`io.github.crome1394.eupheme`, set in `gradle.properties`).

## Layout

| Path | Contents |
|---|---|
| `activities/` | Screens: `MainActivity` (tabs), `ContactDetailsActivity` (contact screen and editor), `CallActivity`, `SettingsActivity` |
| `fragments/`, `adapters/` | The Favourites, Call History and Contacts tabs and their lists |
| `services/` | `CallService` (Telecom in-call service), `SpamListJobService` (daily spam list download) |
| `helpers/` | Logic without UI, most of it unit-tested |
| `res/` | Layouts, strings (57 languages from NovaDial), icons |

## Eupheme's helpers

| Helper | Does |
|---|---|
| `DetailEdits`, `EditorList`, `EditorListView`, `EditorLabels`, `OrganizationParts`, `PostalAddress` | The contact editor: loads every field, works out the smallest change and writes only that |
| `ContactSections`, `CallStats` | The contact screen's sections and call statistics |
| `StarredGroups` | Two-way favourites: `STARRED` plus the account's `starred` group (a CardDAV category) |
| `ContactApps`, `ContactSync` | Video and chat apps per contact; asking every contacts account to sync |
| `SpamReports`, `FtcReports`, `CallerBadge`, `SecretStore` | Spam warnings: the local report database, the FTC API download, the call screen badge, the API key kept encrypted with the Android Keystore |
| `SettingsTabs`, `StatusChecks` | Settings split into tabs at runtime, and the Status tab's checks |

## Data

Contacts and calls are read from and written to Android's own providers (`ContactsContract`, `CallLog`), using standard fields only, so any sync app (DAVx5, Google) keeps working. The app's own files: preferences, `spam_reports.db`, and `secrets.xml` (encrypted key); the last two are excluded from backups.
