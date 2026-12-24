## Get started {#getting-started}

Access Tech Screen Reader is a screen reader for Android. It reads what is on the screen with text-to-speech, plays sounds and vibrations, and changes how touch gestures work, so that you can use the device without seeing the screen. Access Tech Screen Reader can also show the screen on a braille display and take input from a braille keyboard on the screen or a physical keyboard.

### Devices and Android versions {#getting-started-devices}

Access Tech Screen Reader runs on:

- Phones and tablets with Android 8 or later.
- Wear OS watches. See [](#devices-watch).
- Android TV and Google TV. See [](#devices-tv).

Some features need a later version of Android, and some need Shizuku or root, which give Access Tech Screen Reader permissions that Android grants only through adb. The sections that describe those features say so. See [](#updates-shizuku).

### Install Access Tech Screen Reader {#getting-started-install}

Access Tech Screen Reader is published as an APK file on the [Access Tech Screen Reader releases page](https://github.com/prasanththonikkuzhiyil-png/access-tech-hub/releases/latest). `AccessTechScreenReader.apk` is for phones, tablets and TVs, and `AccessTechScreenReader-wear.apk` is for watches.

To install Access Tech Screen Reader on a phone or tablet:

1. On the phone, open the [latest release](https://github.com/prasanththonikkuzhiyil-png/access-tech-hub/releases/latest) in a browser.
2. Download `AccessTechScreenReader.apk`.
3. Open the downloaded file.
4. If Android asks, allow the browser or file manager to install apps, then go back and open the file again.
5. Choose **Install**.

Access Tech Screen Reader installs as a separate app, with settings of its own, next to any other screen reader on the device. After that, Access Tech Screen Reader installs its own updates. See [](#updates).

Note: On Android 13 and later, Android can block accessibility services that were installed from a browser or file manager. If Access Tech Screen Reader can't be turned on in the accessibility settings, open the app info for Access Tech Screen Reader in the Android settings, open the **More** menu, and choose **Allow restricted settings**. The names of these items can be different on some phones.

### Turn on Access Tech Screen Reader {#getting-started-turn-on}

Turn off any other screen reader before you turn on Access Tech Screen Reader. Two screen readers that are on at the same time both read the screen and both handle gestures.

1. Open the Android **Settings** app.
2. Go to **Accessibility**. On some phones, Access Tech Screen Reader is in a subsection such as **Installed apps** or **Downloaded apps**.
3. Choose **Access Tech Screen Reader**.
4. Turn on the switch, then confirm.

Access Tech Screen Reader says "Access Tech Screen Reader on". The first time, Access Tech Screen Reader opens the gesture layout dialog and the tutorial. See [](#getting-started-first-start).

#### Turn Access Tech Screen Reader on and off with the accessibility shortcut {#getting-started-shortcut}

Android can turn Access Tech Screen Reader on and off with an accessibility shortcut, such as holding both volume keys for a few seconds, or the accessibility button. To set one up, go to **Settings** > **Accessibility** > **Access Tech Screen Reader** in the Android settings and turn on the shortcut for Access Tech Screen Reader. The shortcuts that are available depend on the version of Android and the phone.

### What happens the first time {#getting-started-first-start}

The first time Access Tech Screen Reader is turned on, it opens these screens in order:

1. The **Choose gestures** dialog, on a device with a touch screen. See [](#getting-started-gesture-layout).
2. The Access Tech Screen Reader tutorial. See [](#getting-started-tutorial).

If you used an earlier version of Access Tech Screen Reader, Access Tech Screen Reader opens the pages about the new features of the update instead of the tutorial. See [](#getting-started-new-features).

If Backtalk Aaron is installed, Access Tech Screen Reader first copies its settings and custom labels. See [](#getting-started-backtalk).

#### Choose a gesture layout {#getting-started-gesture-layout}

The **Choose gestures** dialog has two buttons:

- **Access Tech Screen Reader gestures**: the default Access Tech Screen Reader gestures. Two-finger swipes go to the app, where they scroll.
- **VoiceOver gestures**: gestures that match VoiceOver on iPhone. Two-finger swipes run Access Tech Screen Reader commands, such as reading from the top of the screen.

Closing the dialog without a choice selects Access Tech Screen Reader gestures. If you leave the dialog with Home, it opens again the next time Access Tech Screen Reader starts. The tutorial opens after the choice and teaches the gestures of the layout you chose.

To change the layout later, go to **Gestures** > **Gesture tools** > **Gesture layout**. See [](#gestures).

#### The Access Tech Screen Reader tutorial {#getting-started-tutorial}

The Access Tech Screen Reader tutorial teaches the basic gestures with lessons that you practice on the screen. It opens the first time Access Tech Screen Reader is turned on. To open it later, go to **Help and feedback** > **Tutorial**, or use the **Open tutorial** command.

The lessons name the gestures and keys you have. A lesson that names a gesture you have changed, or one your **Gesture layout** doesn't have, is replaced by the gesture that runs the command, or, when no gesture runs it, the way to the command that still works, such as the **Actions** reading control, and the screen where a gesture can be assigned. The keyboard lessons do the same for your keymap.

The tutorial has 16 lessons in five chapters:

- **Basics**: Welcome, Exploring by touch, Moving between items, Activating items, Pausing speech.
- **Reading**: Reading controls, Headings, Reading continuously.
- **Controls and text**: Scrolling lists, Sliders, Actions, Typing.
- **Getting around**: Back, Home and notifications, Access Tech Screen Reader menu, Useful commands.
- **Practice**: Gesture practice.

Each lesson gives an instruction, waits until you have done it with your own gestures, then gives the next one. The instruction is the first item after the name of the lesson. Access Tech Screen Reader speaks each instruction, also while other audio plays, and repeats it after 25 seconds without a gesture or touch, up to three times. The instructions name the gestures that are assigned to each action in your gesture settings. If an action has no gesture, the step says so, and **Skip step** goes on without it.

When a lesson is complete, Access Tech Screen Reader says which gesture starts the next lesson and moves focus to **Next lesson**, followed by the name of the lesson. The last lesson has **Finish tutorial**.

In a lesson, gestures that would leave the tutorial, such as Back, Home, recent apps and notifications, don't leave it. Access Tech Screen Reader says what the gesture would have done. Turning speech off and pausing Access Tech Screen Reader work the same way. Back still closes the keyboard and menus. To choose another lesson or leave the tutorial, use **Contents**, which lists the lessons, says which are done, and opens any of them. **Close tutorial** in **Contents** closes the tutorial.

The tutorial opens by itself only the first time Access Tech Screen Reader starts. Opened again, it starts at the lesson you were on, or at the next lesson if that one is done.

In **Gesture practice**, each gesture says its name and the command assigned to it, without running the command. Moving to the next and previous item and activating still work, so that you can reach **End practice**. To open this lesson directly, use **Help and feedback** > **Practice gestures**, or **Practice gestures** at the top of the **Gestures** screen.

Note: The tutorial only takes gestures that Access Tech Screen Reader recognizes. If **Handle gestures in Access Tech Screen Reader** is off in **Developer settings**, Android recognizes the gestures, and the navigation gestures of Android can leave the tutorial. The lessons on sliders and actions need **Reading and verbosity** > **Reading controls** > **Change reading control automatically**, which is off by default; turn it on for those lessons.

#### Keyboard tutorial {#getting-started-keyboard-tutorial}

On a device with a physical keyboard and no touch screen, Access Tech Screen Reader opens the **Access Tech Screen Reader keyboard tutorial** the first time instead. It teaches the keyboard shortcuts of your keymap in 15 lessons, including **Keyboard shortcut list**, **Browse mode** for web pages, and **Keyboard practice**. When a device has both a touch screen and a physical keyboard, **Access Tech Screen Reader tutorial** opens a dialog with **Touch tutorial** and **Keyboard tutorial**. See [](#keyboards).

Watches and TVs have tutorials of their own. See [](#devices).

#### New features pages {#getting-started-new-features}

After an update that adds features, Access Tech Screen Reader opens pages that describe them the next time it starts. To read them again, choose **Help and feedback** > **New features**.

### Basic gestures {#getting-started-basics}

These are the gestures of the Access Tech Screen Reader layout. The VoiceOver layout assigns some of them differently. For every default gesture, see [](#appendix-gestures). To change a gesture, see [](#gestures).

- **Explore by touch**: Move one finger on the screen. Access Tech Screen Reader reads the item under your finger.
- **Move to the next or previous item**: Swipe right or swipe left.
- **Activate the item**: Double-tap anywhere on the screen. Double-tap and hold to touch and hold the item.
- **Scroll**: Swipe up or down with two fingers. Access Tech Screen Reader also scrolls a list when you swipe past the last item on the screen.
- **Stop speech**: Tap with two fingers. Tap with two fingers again to continue. Double-tap with three fingers turns speech off and on.
- **Reading controls**: Swipe down with three fingers, or turn two fingers clockwise on the screen, to choose the next reading control, such as **Words**, **Headings** or **Speech rate**. Swipe up with three fingers, or turn two fingers counterclockwise, for the previous one. Then swipe down or up to move by the chosen item or change the chosen setting. See [](#reading).
- **Access Tech Screen Reader menu**: Tap with three fingers, or swipe down then right. See [](#commands).
- **Functions menu**: Swipe up then right. See [](#commands-functions-menu).
- **Back**: Swipe down then left, or scrub back and forth with two fingers.
- **Home**: Swipe up then left, or swipe up from the bottom edge.
- **Recent apps**: Swipe left then up.
- **Notifications**: Swipe right then down.
- **Search the screen**: Swipe left then down.

For how Access Tech Screen Reader reads and how to move through text, lists and web pages, see [](#reading) and [](#web).

### Open Access Tech Screen Reader settings {#getting-started-settings}

To open the Access Tech Screen Reader settings, do one of the following:

- Open **Access Tech Screen Reader** in the apps list of the device. The app icon opens the settings whether Access Tech Screen Reader is on or off, so you can change settings before you turn Access Tech Screen Reader on.
- Choose **Access Tech Screen Reader settings** in the Access Tech Screen Reader menu.
- In the Android settings, go to **Accessibility** > **Access Tech Screen Reader** > **Settings**.

The main settings screen has thirteen rows, in this order: **Speech and audio**, **Reading and verbosity**, **Navigation and gestures**, **Menus and controls**, **Keyboards and hardware keys**, **Notifications and display**, **AI descriptions and translation**, **Braille**, **Automation and profiles**, **System backup and updates**, **Accessibility settings**, **Help and feedback** and **About**. Each of them opens a screen of its own settings, except **Braille**, which opens the braille settings directly, and **About**, which opens the version of Access Tech Screen Reader, its version history, its privacy policy and its licences. Some settings are not shown on watches and TVs, or on devices that lack the hardware a feature needs.

**Accessibility settings**, the row before **Help and feedback**, opens **Accessibility** in the Android settings. Back returns to the Access Tech Screen Reader settings.

#### Search the settings {#getting-started-search}

The **Search** field at the top of the main settings screen finds settings and commands on every settings screen. It stays in place while the list scrolls.

1. Double-tap **Search** and type one or more words.
2. Choose a result.

As you type, the list under the field shows the results in place of the settings screens, and Access Tech Screen Reader says how many it found. The **Search** key of the keyboard closes the keyboard. Clear the field to see the settings screens again.

A result has every word you typed in its title or description, also inside a word. Case and accents are ignored. Each result shows its title and the screens and categories that lead to it, such as **Speech and audio** > **Speech** > **Stopping speech**. Choosing a setting opens its screen with the setting focused. Choosing a command opens it in **Commands**. On return to the main settings screen, focus is on the result you chose.

**Gestures**, **Keyboard shortcuts**, **Commands**, the list of commands for a gesture and the **Add command** lists of menus have a **Search** field of their own, which works the same way. A result on those screens also says which category of the screen it is in. On **Gestures** and **Keyboard shortcuts**, it finds a gesture or shortcut by its name or by the command assigned to it.

### The user guide {#getting-started-user-guide}

This guide opens from **Help and feedback** > **User guide** in the Access Tech Screen Reader settings. It starts with a table of contents, and links in the text go to the sections they name. The guide is in English, like the rest of Access Tech Screen Reader.

Most Access Tech Screen Reader settings screens have **Help** in the app bar, after the screen title. **Help** opens the section of this guide about that screen. Links in the section to other sections open those sections, and **Back to contents** opens the whole guide.

### Move from Backtalk Aaron {#getting-started-backtalk}

Access Tech Screen Reader replaces Backtalk Aaron, which gets no more updates. The last build of Backtalk Aaron offers Access Tech Screen Reader as an update, with the notification or dialog **Backtalk Aaron is now Access Tech Screen Reader**.

1. In Backtalk Aaron, tap the update notification, or choose **Check for updates**, then **Install**.
2. Access Tech Screen Reader installs next to Backtalk Aaron, and the Android accessibility settings open.
3. Turn on Access Tech Screen Reader. Access Tech Screen Reader copies the settings and custom labels of Backtalk Aaron, and Backtalk Aaron turns itself off.
4. Tap the notification **Settings copied from the old screen reader** to uninstall Backtalk Aaron.

Access Tech Screen Reader gets stable releases. To get development builds as well, turn on **Updates and installation** > **Development builds**. See [](#updates-channels).

On-device AI models aren't copied. Download them again in Access Tech Screen Reader. See [](#descriptions). If you used the braille keyboard, turn it on again for Access Tech Screen Reader. See [](#braille).

If you use an accessibility shortcut, grant Access Tech Screen Reader permission to change secure settings before you turn it on. Access Tech Screen Reader then moves the accessibility shortcuts, and the braille keyboard, from Backtalk Aaron to itself. From a computer, run:

```
adb shell pm grant com.accesstechhub.screenreader android.permission.WRITE_SECURE_SETTINGS
```

Without this permission, set the shortcut again for Access Tech Screen Reader in the Android accessibility settings.

To use a settings file exported from Backtalk, see [](#profiles).
