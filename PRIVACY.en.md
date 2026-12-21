# Cangxia Privacy Policy

Version: 1.6.2
Effective date: December 2, 2026
Developer: zilo1002
Contact email: 898298758m@gmail.com

This policy is available in Simplified Chinese, Traditional Chinese, English, Japanese and Korean. If the language versions differ, the Simplified Chinese version prevails.

Cangxia (仓匣) is a local-first app for keeping your own writing and diary. We have tried to make this policy as concrete as possible: it explains what Cangxia stores on your device, why it needs certain system permissions, when data can leave the app, and how you delete it. In one sentence: **Cangxia goes online only to check for updates, to download Chinese fonts, and — when you enable the location/weather features — to look up that day's weather, has no accounts, collects no personal information on the developer's servers, and everything you write stays on your own device.**

## 1. Scope

1. This policy applies to the Android app Cangxia (package name com.zilo1002.cangxia), version 1.6.2 and later, until it is replaced by a newer version of this policy.
2. "We" means Cangxia's developer, zilo1002. "You" means the person who installs and uses Cangxia.
3. This policy does not cover other apps or services you choose to hand content to — for example a chat app you share to through the system share sheet, a cloud-drive or sync app you use to keep backup files, or your email app. How those apps handle data is governed by their own privacy policies.

## 2. Information we collect

**We collect no information at all.**

1. Cangxia has no account system. You never sign up or sign in, and you are never asked for your name, phone number, email address or any other identity information.
2. Cangxia requests the **network permission (android.permission.INTERNET)** only for "Check for updates" on the "About Cangxia" screen: only when you tap it does Cangxia read the latest version from Cangxia's public release page (Gitee, gitee.com, in mainland China; GitHub, github.com, elsewhere, each the fallback for the other; decided by the mobile network the phone is on), and, if you agree, download the new install package. The request carries none of your data, no account and no device identifier; what you write is never uploaded. In addition, since 1.7.1 the Chinese fonts are no longer inside the install package: the first time you choose one, or open a letter that uses it, Cangxia downloads that one font file from the same public release page, verifies it and keeps it on the device for offline use. This request carries none of your data either. In addition, when you enable "Sync phone location for the timeline", choose to use the phone's location or enter a place by hand on the timeline, or choose to insert a photo's location, Cangxia sends the relevant latitude, longitude and date to the weather service Open-Meteo (https://archive-api.open-meteo.com) to fetch only that day's weather code and maximum temperature, and caches the result on the note on this device; offline or failed lookups invent nothing and never block saving. We do not run any servers.
3. Cangxia contains no advertising, analytics, crash reporting, push messaging, social login or any other third-party SDK. It does not read device identifiers (such as IMEI, Android ID or the advertising ID), accesses your location only when you turn on "Sync phone location for the timeline" in settings or tap the timeline weather/place row and choose to use the phone's location; a place name you type by hand is handed to Android's system geocoding service to resolve to coordinates (that system service may query online), and the result is kept only on this device — it is not sent to Open-Meteo or any developer server — and does not read your contacts, messages or call log.
4. We cannot see, and have no way of obtaining, anything you write in Cangxia.

## 3. Data stored on your device

To work, Cangxia stores the following on your device, all inside the **app-private storage** that Android assigns to Cangxia (other apps cannot normally read it):

1. **Letters / diary entries**: title, text, creation and modification times, mood, tags, paper background, font, size, colour, alignment, fold style and so on, kept in a local database (cangxia.db).
2. **Drafts**: what you are writing is saved automatically as a local draft while you type (including styles and the position of media). The draft is deleted once the letter is saved.
3. **Version history**: each save keeps a previous version so you can restore older content. Versions are stored in the same local database and are deleted together with the letter.
4. **Media files**: photos and videos you insert (copied from the files you select in the system photo picker), drawings, voice recordings and paper-background images, kept in the media folder of the app-private storage.
5. **Imported fonts**: .ttf / .otf font files you import under "My fonts", copied into the fonts folder of the app-private storage, plus a small index file with the font names.
6. **Settings**: interface colours, eye comfort mode, whether the diary lock is on, the "Two-pane reading" switch, the access grant and last-backup times for the auto-backup folder, the backup-reminder state, the access grant for the install-package folder and its daily-check record, and so on, kept in the app's local preferences (SharedPreferences).
7. **Temporary files**: share-card images, files unpacked while restoring a backup, and temporary copies made while checking install packages are kept briefly in the app's cache for that operation.

Cangxia sets allowBackup="false" in its manifest, so its data is not included in Android / Google cloud auto-backup. (Whether a device maker's phone-to-phone migration tool copies app data is decided by the system and the manufacturer.)

## 4. Permissions

Cangxia requests only the following permissions, and uses each one only when you actively use the related feature:

1. **Record audio (RECORD_AUDIO)**: to record voice notes in a letter. The system asks for this only when you tap the record button. You can refuse; everything else keeps working. Recordings are stored only on your device.
2. **Foreground service / media-projection foreground service (FOREGROUND_SERVICE, FOREGROUND_SERVICE_MEDIA_PROJECTION)**: for the "Record system audio" feature, which records the sound your device is playing after you agree. Every time before recording starts, Android shows its own confirmation dialog and you decide whether to allow it. While recording, a foreground service runs (the system may show a notification "Cangxia is recording system audio"). The result is stored only on your device.
3. **Install apps (REQUEST_INSTALL_PACKAGES)**: for "Install update package" on the "About Cangxia" screen, which lets you update Cangxia from a newer APK file. The first time, you allow it yourself in system settings. Cangxia only hands the package to Android's own installer, and only to update Cangxia itself (it checks the package name; Android also checks the signature). After a successful install, Cangxia tries to delete the package file it used, so it doesn't take up space.
4. **Notifications, exact alarms, start after boot (POST_NOTIFICATIONS, SCHEDULE_EXACT_ALARM / USE_EXACT_ALARM, RECEIVE_BOOT_COMPLETED) and calendar (READ_CALENDAR, WRITE_CALENDAR)**: since 2.3.0, for the Countdown template — a reminder notification on this device at the set time, set again after a restart, a clock change or an update. Calendar access is requested only when you turn on "Sync to calendar"; Cangxia writes just that one event (title, time, text) into the device's own calendar and reads nothing else from it. The calendar app may sync it to your calendar account according to your own settings; that is done by the calendar app, not by Cangxia. You can refuse; the countdown still shows, without reminders or a calendar entry. Since 2.3.1 the countdown can also ask to be left out of battery optimisation (REQUEST_IGNORE_BATTERY_OPTIMIZATIONS); the system asks only when you tap that button, so reminders can ring on time while 仓匣 is closed. You can say no and keep using the app.
5. **Location (ACCESS_COARSE_LOCATION, ACCESS_FINE_LOCATION)**: since 2.5.1.1, for "Sync phone location for the timeline". The system asks for location permission only when you turn that switch on in settings, or when you tap the weather/place row on the timeline and choose "Use phone location"; merely opening the timeline never pops the request up. You can refuse; the switch then stays off, the timeline never keeps asking, and you can still enter a place by hand on the timeline (see above). When refused or off, a photo's own location can still be inserted when you choose it at insert time (reading the EXIF location stored in the file you selected needs no location permission); when no place name can be found it falls back to latitude/longitude text. A current position obtained after you enable sync is stored only on this device, used to show weather and city on the timeline, and — as described in item 2 of section 2 — the day's weather is looked up from Open-Meteo and cached.

Cangxia **does not need and does not request** storage, camera or contacts permissions:

- Photos and videos are chosen with the Android system photo picker; you grant access only to the files you select.
- Importing fonts, exporting / restoring backups, choosing the auto-backup folder, saving as text, saving as PDF and choosing an update package all go through the Android system file picker (Storage Access Framework). Cangxia can only access the file or folder you select there yourself.
- **Install-package folder**: the first time you use "Install update package", you can choose the folder where you keep install packages (usually Download), and Cangxia remembers the access grant for that folder. The grant is **used only to find Cangxia's own update packages**: each time you tap "Install update package" (and, once you have granted access, at most once a day when the app starts), Cangxia lists the .apk and .zip file names in that folder and its direct subfolders and reads the package name, version and signing information of the APKs in it (for that it makes a temporary copy in the app cache that is deleted right after reading; a Cangxia package taken out of a .zip is kept in the cache so it can be installed). It keeps only packages whose package name is Cangxia's, does not read the content of any other file, and uploads nothing. To avoid reading the same files again, Cangxia records on the device the names, sizes, modification times and results of the files it has checked. You can change the folder in "Install update package" or revoke the grant in system settings.
- When the app is built, AndroidX components may add a signature-level internal permission that only Cangxia itself can use (to protect the app's internal broadcasts). It involves no personal data.

## 5. Backup, export and sharing

Data leaves Cangxia's private storage only when you act:

1. **Manual backup**: when you export under "Backup & restore", Cangxia packs all letters, attachments, version history and the imported fonts your letters use into one zip file and writes it to the location you choose in the system file picker.
2. **Automatic backup**: if you turn on "Auto-backup to a folder", Cangxia checks when it starts and, about once a week, writes a backup in the same format to the folder you chose, keeping only the 5 newest backups made by this feature. Other files in that folder are never read or changed. You can turn auto-backup off at any time; existing backup files are kept.
3. **Restore**: Cangxia reads only the backup file you select and shows a conflict preview first, so you decide whether to skip or replace.
4. **Save as text / Save as PDF / Share as image card**: these create a .txt, a .pdf or an image and write it to the location you choose, or hand it to the app you pick in the system share sheet.
5. **Please note**: backup zip files are **not encrypted and not password-protected**. Anyone or any app that gets the file can read its content. If you keep backups in a folder that is synced to the cloud (for example a cloud-drive folder), the sync app will upload them under its own rules. You are responsible for keeping backups, exports and shared files safe; Cangxia has no control over them.

## 6. Diary lock

1. With the diary lock on, opening Cangxia requires verification with your device's own screen lock (pattern, PIN, password or biometrics supported by the system). Verification is done by Android; **Cangxia never reads or stores your screen-lock credentials or biometric data**.
2. While the diary lock is on, Cangxia sets FLAG_SECURE on its window: the content is hidden in the Recents screen and screenshots and screen recording are blocked.
3. If you are away from Cangxia for more than 2 minutes you need to verify again; rotating the screen or folding / unfolding the device does not count as leaving. After the system ends the app's process, you also need to verify again.
4. The diary lock is a barrier against casual snooping. It does not add extra encryption to the database or files.

## 7. Third-party components

1. Cangxia uses the following open-source components. They are bundled as code libraries and run inside the app, and **send no data to any third party**: the Kotlin standard library and AndroidX / Jetpack (including Jetpack Compose, Material3, Room, Navigation, Lifecycle, androidx.window and others), all under the Apache License 2.0.
2. The "Envelope draw" and "Envelope pile" screens use the Android system WebView to show a local web page bundled with the app. The page can only load the app's own resources; all external requests are blocked, and it does not read or write any other files on the device.
3. The Chinese and English fonts bundled with the app are open-source fonts under the SIL Open Font License 1.1 or the Apache License 2.0; the full licence texts are bundled with the app. Fonts are display resources only and contain no data-collection functions.

## 8. Children's privacy

Cangxia is not aimed at any particular age group and collects no personal information from anyone, including children. If you are under 14, please use the app with the company and guidance of a parent or guardian; a guardian can view or delete Cangxia's data on the device at any time.

## 9. Viewing, correcting and deleting data

1. You can view, edit, restore earlier versions of, or delete any letter in the app at any time. Deleting a letter also deletes its attachments and the local media files referenced by its earlier versions.
2. Deleting an imported font under "My fonts" deletes its font file.
3. **Uninstalling Cangxia, or "Clear data / storage" in system settings, deletes everything in Cangxia's private storage** (letters, drafts, versions, media, imported fonts, settings). This cannot be undone; export a backup first.
4. Backups, text files, PDFs and shared images you exported yourself, and the backup files in the auto-backup folder, **are not deleted when you uninstall**. Remove them yourself with a file manager if you wish.
5. Because we hold none of your data, we cannot look up, export or delete data for you, and we cannot recover content that was deleted without a backup.

## 10. Data security and its limits

1. Cangxia's data lives in the Android app sandbox and is protected by the device's own storage encryption (if enabled). Cangxia itself **does not add extra encryption to its database or media files**.
2. If the device is rooted, has malware installed, has no screen lock, or you hand it to someone else, local data may be read by others. Set a screen lock on your device and keep backup files safe.
3. No security measure is absolute. Data can be lost through device damage or loss, system failure, mistakes or uninstalling. Back up regularly.

## 11. Changes to this policy

If changes to Cangxia's features affect this policy (for example a future feature that would let data leave the device), we will update this policy and its version number and effective date on the "About Cangxia" screen and in the release notes. Significant changes will be listed prominently in that version's release notes. Continuing to use a new version means you have read the updated policy.

## 12. Contact us

If you have any questions, comments or suggestions about this policy or how Cangxia handles data, please email the developer:

- Developer: zilo1002
- Email: 898298758m@gmail.com

We will reply as soon as we can.
