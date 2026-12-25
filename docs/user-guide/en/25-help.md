## Help and feedback {#help}

**Help and feedback** in the Access Tech Screen Reader settings has:

- **Tutorial**: the interactive tutorial. See [](#help-tutorial).
- **Welcome screen**: the welcome screen of a fresh install, shown again. Not shown where the build has no such screen.
- **Practice gestures**: the gesture practice lesson of the tutorial. See [](#help-tutorial).
- **Gesture trainer**: exercises that measure gestures against the limits Access Tech Screen Reader uses. Not shown on watches and TVs. See [](#gestures-trainer).
- **Keyboard practice**: turns on keyboard practice. Access Tech Screen Reader says each key pressed and its command, and runs nothing. Available while Access Tech Screen Reader is on; not shown on watches. See [](#keyboards-practice).
- **User guide**: this guide. See [](#getting-started-user-guide).
- **New features**: the pages that describe what an update changed, which also open by themselves after an update.
- **Contact**: **Call, WhatsApp, or Telegram**.
- **Community**: **Social media and groups**. See [](#help-community).
- **Share your feedback**: a survey about Access Tech Screen Reader, shown when one is available.
- **Send feedback**: problem reports and suggestions to the Access Tech Screen Reader developer, which your email app sends. See [](#help-feedback).
- **Save the problem log**: saves the record of what the screen reader ran into, such as the service stopping or the speech engine failing, to Downloads, so that you can send it to us. The record is kept in memory while the screen reader is running, and it is written to a file when you save it, when you run the test, and when the screen reader stops. It covers the ten minutes before you save it, together with what was kept when the screen reader last stopped.

**About**, the last row of the main settings screen, opens a screen of its own. It has **Version**, then **Made by Access Tech Hub**, then **Copy version details**, then **Version history**: the release notes of every Access Tech Screen Reader release. See [](#help-version-history). After them are **Licenses and credits**: the licence of Access Tech Screen Reader, the projects it was built from, and the libraries it ships with, and the **Privacy policy**. See [](#help-licences).

The settings for developers and for finding problems are in **Developer settings**. See [](#help-developer).

### Tutorial and gesture practice {#help-tutorial}

**Help and feedback** > **Tutorial** opens the Access Tech Screen Reader tutorial at the lesson you were on. On a device with a touch screen and a physical keyboard, it first offers **Touch tutorial** and **Keyboard tutorial**. For the lessons and how the tutorial works, see [](#getting-started-tutorial).

**Help and feedback** > **Practice gestures** opens **Gesture practice**, where each gesture says its name and the command assigned to it without running the command. To leave it, move to **End practice** and activate it.

The **Open tutorial** and **Practice gestures** commands open the same lessons. **Practice gestures** isn't shown on watches and TVs, which have tutorials of their own. On a TV without a tutorial, **Access Tech Screen Reader tutorial** is named **Help**. See [](#devices).

### Send feedback {#help-feedback}

**Send feedback** sends a problem report or a suggestion to the Access Tech Screen Reader developer, without an account. The report goes as an email from your own email app, so it leaves your phone only when you send that email, and the developer replies to the address that you send it from. To open it, go to **Help and feedback** > **Send feedback**, or choose **Send feedback** in the Access Tech Screen Reader menu.

The **Send feedback** screen has:

- **New feedback**: a new report.
- **Test for problems**: checks the screen reader from the ground up: whether the accessibility service is running, the speech engine and a spoken test phrase, sound and vibration, storage in Downloads and inside the app, the update check and the AI service over the network, the sound theme, the script engine, settings and a backup, and the braille and keyboard paths. While it runs it also records the detail of what the screen reader does, each gesture, focus change, thing it says and screen change, so the report shows what happened during the test, and it stops recording that as soon as the test ends. It saves one report to Downloads, with the phone's and the screen reader's own details, the result of each check and the record of what the screen reader did during the test, but no text from the screen, and says where it went and whether everything passed. It takes a few seconds.
- **Drafts**: reports that you started and haven't sent.

#### Send a report {#help-feedback-send}

1. Go to **Help and feedback** > **Send feedback**.
2. Choose **New feedback**.
3. Fill in the form:
   - **Type of feedback**: **Incorrect behavior**, **Crash**, **Slow or unresponsive**, or **Suggestion**. The default is **Incorrect behavior**.
   - **Area**: the part of Access Tech Screen Reader, such as **Speech**, **Gestures**, **Braille display** or **Updates**.
   - **Title**: a short summary. Required.
   - **App where it happens**: the name of the app, if the problem happens in one app.
   - **Description**: what happens and what you expected. Required.
   - **Steps to reproduce**: what to do to make the problem happen. Not shown for suggestions.
   - **Email for replies**: optional. Replies come to Access Tech Screen Reader whether or not you enter an address.
   - **Include device information**: on by default. See [](#help-feedback-contents).
   - **Include Access Tech Screen Reader log**: off by default. See [](#help-feedback-contents).
4. Choose **Send**.

Your email app opens with the report written into an email to the Access Tech Screen Reader developer. Read it, then send the email to send the report. Access Tech Screen Reader says "Your email app opened with the feedback. Send the email to send it." If the device has no app that sends email, Access Tech Screen Reader says so, and the report stays a draft.

What you type is kept as a draft until you choose **Send**, so that you can finish it later. **Delete draft** deletes it. The email address and the two **Include** switches are kept for the next report.

#### What a report includes {#help-feedback-contents}

A report always includes the fields you filled in and the version and build number of Access Tech Screen Reader. The email has a line for each field, then the version, the device and the log, so that you can read the whole report before you send it.

**Include device information** adds the Android version and the manufacturer and model of the device. The switch shows the information that it adds.

**Include Access Tech Screen Reader log** adds the recent log of Access Tech Screen Reader, which helps the developer find the cause of a problem. The log can include text from the screen. It includes:

- The log of Access Tech Screen Reader from the time you opened **Send feedback**, so that the problem you want to report is still in it. In split screen, the log is read when you choose **Send**, so that you can make the problem happen in the other app first.
- The last gestures that Access Tech Screen Reader recognized, and the last tries in the gesture trainer, with where each finger landed and lifted, its time on the screen and its largest contact area.
- The last crash and the last time Access Tech Screen Reader turned off, and times that Access Tech Screen Reader stopped responding for a moment.
- The accessibility services that are on, and the last volume key and Enter key presses.
- The last announcements, notifications, toasts and window names that apps sent, with the app that sent each and the start of its text.
- The windows on the screen each time Report a problem was opened from the Access Tech Screen Reader menu or by its command, with the number of items in the windows of apps, not their text.
- Where focus moved after Back, the time taken to check the **Show in Actions only when** conditions of macros, what plays and records audio, and typing from the Gboard popup of alternative characters.
- The logs of the other Access Tech Screen Reader processes, such as on-device AI.

To report a problem soon after it happens, open **Send feedback** before you do anything else, so that the log still has it. The report keeps the end of the log, about 1,500 lines.

#### Report an AI response {#help-feedback-ai-response}

The **Report AI response** command opens a new report with the last text that an AI model gave, such as an image or screen description, or a live recognition result. Use it to report a response that is wrong or offensive. Access Tech Screen Reader keeps only the last response, until Access Tech Screen Reader stops. If there has been no AI response, Access Tech Screen Reader says so. Assign the command to a gesture or key in **Commands**. See [](#commands) and [](#descriptions).

### Community {#help-community}

**Community** has **Social media and groups**: **WhatsApp group**, **Telegram channel**, **YouTube**, **Facebook** and **Instagram**. Choosing a row opens that page in the browser. No address is shown on screen.

### Version history and privacy policy {#help-version-history}

**Version history** opens the [Access Tech Screen Reader releases page](https://github.com/prasanththonikkuzhiyil-png/access-tech-hub/releases) in the browser. It has the release notes of each release. **Privacy policy** opens the Access Tech Screen Reader privacy policy in the app, so that it is read with no connection. The dialog has **Open in browser** for the published policy at https://github.com/prasanththonikkuzhiyil-png/access-tech-hub/blob/main/privacy.md, and on a watch without a browser Access Tech Screen Reader shows that address instead.

### Licenses and credits {#help-licences}

**About** > **Licenses and credits** has:

- **Apache License 2.0**: the licence of Access Tech Screen Reader and of the projects it was built from.
- **Attribution**: SandFly, Backtalk and TalkBack, with the copyright of each and the address of each project.
- **LuaJava**, **Word lists**, **Emoji names** and **libkuraji**: the licences of the libraries that ship with Access Tech Screen Reader.
- **Spelling dictionaries**: where each spell-check dictionary comes from and the licence of each, including the Bengali, Hindi, Malayalam, Tamil and Telugu dictionaries, which are downloaded when one is chosen.

Choose one to read its text. Each opens in a dialog that Access Tech Screen Reader reads from the top, and the text can be selected and copied. The texts are in the app, so they are read without a connection. The same files are in the app's repository, and the Apache License 2.0 is in the LICENSE file of each release.

### Developer settings {#help-developer}

**Developer settings** has settings for finding problems and for development. Some of them write the content of the screen to the system log, which other apps with log access can read. Leave them off unless you need them.

- **Version code**: the version of Access Tech Screen Reader and its version code. On Android 11 and earlier, the version is shown under the title of the screen instead.
- **Diagnosis mode**: off by default. A four-finger tap writes the screen contents to the system log. While the mode is on, **Display speech output**, **Echo recognized speech**, **Node tree debugging** and **Debug log overlay** work as if they are on, and they and **Log output level** can't be changed. Access Tech Screen Reader shows a confirmation dialog.
- **Display speech output**: off by default. Shows the text that Access Tech Screen Reader speaks on the screen.
- **Handle gestures in Access Tech Screen Reader**: on by default. Access Tech Screen Reader recognizes gestures itself instead of leaving it to Android. Many Access Tech Screen Reader gesture features need it. Turn Access Tech Screen Reader off and on again after you change it. Not shown on TVs.
- **Ignore on-device AI memory limits**: off by default. Lists every on-device AI model, also models that need more memory than the device has, and loads a model without checking for free memory. See [](#descriptions).
- **Echo recognized speech**: off by default. Access Tech Screen Reader speaks the text that it recognized from a voice command. See [](#voice-commands).
- **Performance stats**: off by default. Access Tech Screen Reader collects timing statistics, which the **Print performance statistics** command writes to the system log. Uses more memory and power. Access Tech Screen Reader shows a confirmation dialog.
- **Explore by touch**: on by default. Turning it off makes Access Tech Screen Reader stop reading items you touch and stop handling gestures. Access Tech Screen Reader shows a confirmation dialog. Not shown on TVs.
- **Node tree debugging**: off by default. The **Print node tree** command writes the tree of items on the screen to the system log. When you turn it on, a dialog offers to assign **Print node tree** to a four-finger triple-tap. On a TV, the search button of the remote prints the tree.
- **Debug log overlay**: off by default. Shows the log of Access Tech Screen Reader on the screen.
- **Log output level**: how much Access Tech Screen Reader writes to the system log, from **NONE** to **VERBOSE**. The default is **ERROR**. Verbose logging, which can put personal information in the log, needs confirmation.
- **Filter accessibility event logging**: the types of accessibility events that Access Tech Screen Reader writes to the system log.

To inspect a single item, and to copy the details of an item or the tree of the screen, use the commands described in [](#scripts).
