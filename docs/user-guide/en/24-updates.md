## Updates, Shizuku and root {#updates}

Access Tech Screen Reader updates itself from the Access Tech Screen Reader releases on GitHub. The settings for updates are in **Updates and installation**.

Some features need permissions that Android grants only through adb, the Android Debug Bridge. Access Tech Screen Reader can get them through Shizuku, or through root on a rooted device. The setting for root is in **Shizuku and root**.

### Stable releases and beta builds {#updates-channels}

Access Tech Screen Reader is published in two kinds of builds:

- Stable releases, named by version, such as Access Tech Screen Reader 0.6.0. They are on the [Access Tech Screen Reader releases page](https://github.com/prasanththonikkuzhiyil-png/access-tech-hub-stable/releases).
- Beta builds, built from each change to Access Tech Screen Reader. They get changes sooner than stable releases, and are tested less.

Each build has a build number, which goes up with each change. **Updates and installation** > **Check for updates** shows the version and build number of the installed Access Tech Screen Reader, such as "Version 0.6.1, build 1234".

By default, Access Tech Screen Reader offers only stable releases, from the stable releases page. To get beta builds too, turn on **Updates and installation** > **Advanced** > **Beta builds**. **Beta builds** and **Simulate Google Play install** are under the **Advanced** heading at the end of **Updates and installation**, after **Check for updates** and **Auto-check for updates**. Access Tech Screen Reader then reads the beta builds' releases as well as the stable ones, offers whichever build is newer, a beta build or a stable release, and checks for updates about once an hour instead of once a day. With **Beta builds** off, only stable releases arrive.

### Check for updates {#updates-check}

1. Go to **Updates and installation**.
2. Choose **Check for updates**.

Access Tech Screen Reader shows "Checking for updates", then one of these:

- "Access Tech Screen Reader is up to date".
- A dialog **Access Tech Screen Reader build** *number* **is available**, with the changes in the new build. For a stable release, the changes are the release notes. For a beta build, they are the changes since the installed build. Choose **Download**, or **Install** when the new build is already downloaded, or **Cancel**. The dialog stays open while the new build downloads: it shows the percentage and a status line, and **Cancel** stops the download. See [](#updates-install).
- "Could not check for updates. Check the internet connection", when GitHub can't be reached.

While a new beta build is being published, the check waits for it and tries again, for up to a minute.

### Automatic update checks {#updates-automatic}

**Updates and installation** > **Auto-check for updates** is on by default. While Access Tech Screen Reader is on, it checks for a new build 30 seconds after it starts and then once a day, or once an hour with **Beta builds** on. When a new build is available, Access Tech Screen Reader shows the notification **Access Tech Screen Reader update available**, with the changes. Each build is announced once.

The notification needs permission for Access Tech Screen Reader to show notifications. If notifications are off for Access Tech Screen Reader, the build is announced when they are turned on.

Turn off **Auto-check for updates** to check only with **Check for updates**.

### Install an update {#updates-install}

1. Tap the **Access Tech Screen Reader update available** notification, or choose **Download** in the dialog of **Check for updates**.
2. The first time, Android opens the setting that allows Access Tech Screen Reader to install apps, and Access Tech Screen Reader shows "Allow Access Tech Screen Reader to install apps, then try the update again". Turn on the setting, go back, and repeat step 1.
3. The dialog stays open and shows the download: the percentage, and after a few seconds the time left, such as "40%, 1 minute, 20 seconds left", with **Cancel** to stop the download. Access Tech Screen Reader says the progress as it passes each 25%, and the same progress is in a notification, so that a download can be followed after the dialog is closed. A download that is stopped keeps what it downloaded, and **Download** continues it.
4. When the download is complete, the dialog says "Download complete" and the Android install prompt opens. Choose **Update** or **Install**.

If you cancel the Android prompt, the update stays downloaded. Choosing the update again installs that file instead of downloading it again, and its button says **Install**; the file is deleted once the update is installed, or when a newer build is offered. The dialog stays open until the install prompt opens, so it is still there with **Install** when you come back from a cancelled prompt.

From Android 10, a copy of the downloaded update is also saved in **Downloads**, in the folder **Access Tech Screen Reader**, named after the version, such as `AccessTechScreenReader-1.62.apk`, so that you can pass it to someone else. Access Tech Screen Reader installs from its own copy, not from this one. The copy in **Downloads** stays there after the update is installed, so you can pass it to someone else. When a newer update is downloaded, the older copy in that folder is deleted, so only one file sits there; the app never deletes the newest copy, so delete it yourself when you no longer need it, because it is about as large as the app. On a watch, no copy is saved.

Access Tech Screen Reader restarts with the new build, with the same settings. If the install prompt doesn't open, such as when the screen turned off during the download, tap the notification **Access Tech Screen Reader update downloaded**. The notification goes away after 10 minutes.

Access Tech Screen Reader installs only builds of Access Tech Screen Reader signed with the Access Tech Screen Reader key. If the download is something else, Access Tech Screen Reader shows "The download is not a build of this app, so it was not installed". When the connection drops, Access Tech Screen Reader retries up to five times, and continues the download where it stopped. If the download still fails, the dialog of **Check for updates** says "Could not download the update. Check the internet connection, then try again", and **Download** tries again; a download from the notification says the same in a message. Installing the same build again, before Access Tech Screen Reader restarts, continues the download.

A build of Access Tech Screen Reader that you build yourself is signed with another key. Android doesn't install a Access Tech Screen Reader release over it, or the other way around. Uninstall one before you install the other.

On a watch, see [](#devices-watch-updates).

### Simulate Google Play install {#updates-play-installer}

Some apps, such as some banking apps, turn off accessibility services that Android records as installed from anywhere other than Google Play. **Updates and installation** > **Advanced** > **Simulate Google Play install** makes Android record Google Play as the installer of Access Tech Screen Reader, so that those apps keep Access Tech Screen Reader on. The setting is off by default and needs Shizuku or root.

When you turn on the setting, Access Tech Screen Reader installs its own APK again through Shizuku, naming Google Play as the installer. Access Tech Screen Reader restarts during the install, so speech stops for a moment. The app and its settings stay the same. Only what other apps are told about the installer changes. An app can still find out in other ways that Access Tech Screen Reader wasn't installed from Google Play.

While the setting is on:

- Access Tech Screen Reader installs updates through Shizuku, so that Google Play stays the recorded installer. If that fails, Access Tech Screen Reader installs the update with the Android install prompt.
- If something records another installer, such as an update installed while Shizuku wasn't running, Access Tech Screen Reader records Google Play again the next time Shizuku allows Access Tech Screen Reader. Until then, the setting shows "On, but Google Play isn't recorded as the installer yet. Access Tech Screen Reader sets it when Shizuku is available."

Turning the setting off records the installer that Access Tech Screen Reader had before.

Without Shizuku, the setting can't change the installer. Its **Copy command** action copies an adb command that does the same from a computer, in the folder that has `AccessTechScreenReader.apk`:

```
adb install -r -i com.android.vending AccessTechScreenReader.apk
```

To record the installer as a normal install again, run `adb install -r AccessTechScreenReader.apk`.

### Shizuku and root {#updates-shizuku}

[Shizuku](https://shizuku.rikka.app) is an app that runs commands for other apps with the permissions of adb. With Shizuku running and allowing Access Tech Screen Reader, Access Tech Screen Reader grants itself permissions that Android gives only through adb, and runs commands that only adb can run. Access Tech Screen Reader needs Shizuku version 11 or later.

#### Set up Shizuku {#updates-shizuku-setup}

1. Install Shizuku and start it, as the Shizuku app describes. On Android 11 and later, Shizuku can start with wireless debugging, without a computer. On a rooted device, Shizuku can also start with root.
2. Turn on Access Tech Screen Reader, or turn it off and on again if it is on.
3. When Access Tech Screen Reader starts with Shizuku running, Shizuku shows a dialog to allow Access Tech Screen Reader. Choose to allow it.

Access Tech Screen Reader requests Shizuku access only once by itself. After that, the Shizuku dialog opens when you turn on a feature that needs Shizuku. If you chose to deny Access Tech Screen Reader and not ask again, allow Access Tech Screen Reader in the Shizuku app.

Shizuku started with wireless debugging or adb stops when the device restarts. Start it again in the Shizuku app.

#### Features that use Shizuku or root {#updates-shizuku-features}

Without Shizuku or root, these features are unavailable or work in a limited way, as described in their chapters:

- **Touch** > **Fix stuck touch exploration**, on by default, needs the DUMP permission to fix touch exploration when Android leaves a touch down. Without it, Access Tech Screen Reader says only that touch exploration may be stuck. See [](#touch).
- **Audio output** > **Switch to speaker away from ear** needs permission to manage calls. Requires Android 12 or later. See [](#sound).
- **Audio output** > **Reset accessibility audio after calls** works only through Shizuku or root. Requires Android 13 or later. See [](#sound).
- **Volume keys** > **Volume key shortcuts with the screen off** works only through Shizuku, not root. See [](#buttons).
- **Overview** > **Custom recent apps view** reads the recent apps of the system, and closes apps, through Shizuku or root. Without them, the Access Tech Screen Reader overview, **Previous app** and **Next app** use the apps that came to the front since Access Tech Screen Reader started. Alt+Tab and opening apps in split screen also need Shizuku or root. See [](#display).
- The switches of the Access Tech Screen Reader quick settings panel, such as Wi-Fi, Bluetooth, mobile data and airplane mode, and its brightness, auto-rotate, night light, extra dim, color and display size controls. Without Shizuku or root, some switches open the settings of the system instead. See [](#display).
- The clipboard history adds text copied in other apps only through Shizuku or root, with **Add copies from other apps** in **Settings** of the history. See [](#typing).
- Gboard plays its own key feedback, such as **Vibrate on keypress**, while you explore its keys only through Shizuku or root. See [](#typing).
- Commands that run the accessibility shortcut of another accessibility service. See [](#commands).
- The **App tiles** and **System tiles** commands, and **Add system tile** in the quick settings panel settings. Without Shizuku or root, a tile works only if it is in the system quick settings, and **Add system tile** looks through the system quick settings to find the tiles. See [](#commands-categories) and [](#display-quick-settings).
- App shortcuts that an app adds while it runs, and shortcuts that only the home screen app may open, are listed only through Shizuku or root. See [](#gestures-app-shortcuts).
- Scripts and macros that press keys, or type text where there is no text field, and macro steps that change the quick settings controls listed above. See [](#scripts) and [](#macros).
- **Updates and installation** > **Advanced** > **Simulate Google Play install**. See [](#updates-play-installer).

When Access Tech Screen Reader starts with Shizuku or root allowed, it grants itself the permissions that the features you have turned on need.

#### Grant permissions with adb {#updates-adb}

Without Shizuku, a setting that needs an adb permission has the command in its setup dialog, and its **Copy command** action copies the command to the clipboard. Run the command from a computer with adb, with the device connected and USB debugging or wireless debugging on, then go back to the setting.

Opening a setting whose permission is missing shows the setup dialog, which lists the commands for **Touch**, **Audio output** and **Notifications**, each with a **Copy** button, so that the commands can be copied in one visit. A command is listed only on a version of Android that has the permission it grants.

The commands are:

- For **Fix stuck touch exploration**:

  ```
  adb shell pm grant com.accesstechhub.screenreader android.permission.DUMP
  ```

- For **Switch to speaker away from ear**:

  ```
  adb shell appops set com.accesstechhub.screenreader MANAGE_ONGOING_CALLS allow
  ```

- For **Show sensitive notifications**, on Android 15 and later:

  ```
  adb shell appops set com.accesstechhub.screenreader RECEIVE_SENSITIVE_NOTIFICATIONS allow
  ```

- For moving accessibility shortcuts from Backtalk Aaron. See [](#getting-started-backtalk).

  ```
  adb shell pm grant com.accesstechhub.screenreader android.permission.WRITE_SECURE_SETTINGS
  ```

**Reset accessibility audio after calls** has no permission that adb can grant. Without Shizuku, the setting shows an adb command that resets the accessibility audio output once, for when speech plays on the earpiece after a call. The command names the installed APK, so copy it again after Access Tech Screen Reader updates.

### Use root instead of Shizuku {#updates-root}

On a rooted device, Access Tech Screen Reader can run its commands with root instead of Shizuku. Turn on **Shizuku and root** > **Use root instead of Shizuku**. The setting is off by default.

Access Tech Screen Reader then runs the commands through `su`, as the shell user, the user that adb and Shizuku use. The root manager of the device, such as Magisk or KernelSU, shows a dialog to grant root to Access Tech Screen Reader. Features that need Shizuku use root while the setting is on, except **Volume key shortcuts with the screen off**, which isn't shown in root mode. When `su` doesn't grant root, the overview and split screen say "No root access".

Note: If `su` on the device can't run commands as the shell user, Access Tech Screen Reader runs them as root. Adding copies from other apps to the clipboard history and the hotspot switch don't work then.
