# Access Tech Screen Reader Privacy Policy

Access Tech Hub builds Access Tech Screen Reader, a screen reader for Android. This page explains what the app does with your information. It is written to be clear and easy to read with a screen reader.

Last updated: December 13, 2026.

## The short version

Access Tech Screen Reader reads your screen directly on your phone. Reading your screen does not send anything anywhere.

Nothing about you, your screen, or what you type is collected, sold, or shared. The app contains no advertising, no analytics, and no automatic crash reporting.

Only two things connect to the internet, and only one of them runs on its own:

- Once a day, or once an hour if you turn on development builds, unless you turn it off in Settings, the app checks our releases page on GitHub to see whether a newer version is available.
- When you choose to use an online feature, such as an AI service you set up with your own key, online translation, a dictionary or model download, or a feedback email, the app connects only to the service you chose.

## What stays on your phone

The app stores the following information in its own private storage on your phone. None of it is uploaded automatically:

- Your settings, and any AI service API keys you enter. API keys are kept in the app's settings. They are not encrypted separately; Android protects them as it protects the rest of the app's data.
- Your clipboard history, if you use it, which keeps items you copy until you clear it.
- Your notification list, if you use it, which keeps notifications the app has read along with their text until you clear it.
- Phrases that voice commands did not understand, which the app saves on your phone by default. Turning off Save phrases not understood deletes them.
- Your scripts, sound themes, custom labels, spelling dictionaries, and any on-device AI or translation models you download.
- The latest crash trace, if the app crashes, which stays on your phone until you clear it or choose to send a feedback report.

## Backups you export

If you use Back up and restore to export your settings, the app saves a backup file to the folder you choose, outside the app's private storage. Your API keys are not included in a backup. Because you control that file, store it safely and be careful if you share or upload it elsewhere.

## What leaves the phone, and when

Whenever the app connects to the internet, the receiving server sees your IP address and standard network request details, just like any web connection, under that service's own privacy policy.

### Automatic update check

Once a day, or once an hour if you turn on development builds, unless you turn it off in Settings, the app checks our releases page on GitHub to see whether a newer version of Access Tech Screen Reader is available. The app does not include your name, device ID, usage data, or screen content in this request.

### Features that connect only when you choose to use them

**AI services:** If you set up an online AI service with your own API key, for describing an image or screen, asking a question, dictation, live recognition, or understanding voice commands with AI, your API key and the relevant image, audio, screen text, or question are sent to the service you chose under its own terms. Do not use online AI screen description while sensitive information such as passwords, one-time codes, or banking screens is visible. If you do not set up an online AI service, none of this leaves your phone.

**Translation:** On-device translation runs on your phone. The language models come from Google Play services, so a model is downloaded once; the text itself does not leave your phone. If you choose an online translation service, the text you translate is sent to that service under its own terms. If you turn on automatic online translation, screen text and notifications, including any sensitive text on screen, are sent to that service as they are read, which is why automatic translation stays off until you enable it.

**Speech engines and system dictation:** If you choose a cloud-based text-to-speech engine, or use Android's system speech recognizer for dictation, the text or audio is processed by that provider under its own privacy policy.

**Spelling dictionaries and on-device models:** If you choose to download a spelling dictionary, context model, or on-device AI model, the app downloads it from its public host.

**Scripts and sound themes:** If you fetch or update scripts or sound themes, the app connects to the source you configured. The two default sources included with the app are public GitHub pages.

**Feedback:** If you choose to send a feedback report, your message, app version, device details, and, if a crash occurred, the crash trace are placed into an email in your own mail app addressed to accesstechhub@gmail.com. You can review and edit the entire email before sending it.

## Permissions, and why the app asks for them

The accessibility permission is the core permission of the app. It allows Access Tech Screen Reader to read what is shown on your screen and perform actions for you, because that is how a screen reader works. It is used only for screen reading, and nothing it reads leaves your phone unless you actively use one of the online features listed above.

- **Accessibility:** reading the screen, moving focus, gestures, and keyboard control.
- **Notification access:** reading notifications aloud and keeping the notification list, if you use it.
- **Keyboard:** when you use the braille or physical keyboard feature, the app sees what you type while it is active, including passwords. That input stays on your phone.
- **Microphone:** dictation, voice commands, and live recognition, only while you use them.
- **Camera:** describing what the camera sees, only while you use it.
- **Phone state and calls:** pausing or managing speech during calls, announcing incoming calls, and answering or ending calls with commands.
- **Contacts:** used only when you run a command that calls a contact.
- **Location:** not used to track your physical location. Android requires this permission only so the app can read the name of your connected Wi-Fi network for status announcements and notification rules.
- **Bluetooth:** connecting to braille displays and other Bluetooth devices.
- **Notifications and background running:** showing the app's own notifications, staying active in the background, and downloading updates.
- **Alarms and timers:** time announcements, daily summaries, and alarm or timer actions.
- **Settings access, usage access, and screen capture:** used only if you manually grant them through ADB or Shizuku, for optional advanced features that require them.

## What we do not do

- We do not collect analytics or usage statistics.
- We do not report crashes automatically. A crash trace stays on your phone unless you choose to send it.
- We do not show advertising.
- We do not sell, rent, or share your information.
- We do not require an account to use the app.

## Deleting your data

You can clear data stored on your phone, such as clipboard history, the notification list, or saved voice phrases, inside the app at any time. Clearing the app's data in Android Settings or uninstalling the app removes all information stored in the app's private storage. It does not remove files you exported or shared, or the copy of the log that the system keeps.

If you send us a feedback email, we use it only to reply to you and to work out the problem you reported. You can email accesstechhub@gmail.com at any time to ask us to delete your messages.

## About the app itself

Access Tech Screen Reader is built on SandFly, which is built on Backtalk, which is built on Google TalkBack. All three are licensed under the Apache License 2.0, and their copyright notices are preserved. You can read all licences and third-party notices inside the app, under Settings, Help and feedback, Licences.

## Changes

If this privacy policy changes, the date at the top will be updated and the new version will be published at the same address.

## Contact

accesstechhub@gmail.com
