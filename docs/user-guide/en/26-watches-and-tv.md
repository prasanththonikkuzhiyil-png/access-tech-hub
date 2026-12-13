## Watches and TVs {#devices}

Access Tech Screen Reader runs on Wear OS watches and on Android TV and Google TV. This chapter describes how Access Tech Screen Reader differs on them from phones. Everything else in this guide applies to them as well, except features that need a touch screen, a phone, or hardware that the device lacks.

### Wear OS watches {#devices-watch}

Watches have a Access Tech Screen Reader build of their own, `sandfly-wear.apk`. It has the same settings as phones, except settings for features that watches don't support.

#### Install Access Tech Screen Reader on a watch {#devices-watch-install}

You install `sandfly-wear.apk` from a computer with adb.

1. Download `sandfly-wear.apk` from the [latest release](https://github.com/prasanththonikkuzhiyil-png/access-tech-hub/releases/latest) to the computer.
2. On the watch, turn on the developer options, then turn on **ADB debugging** and wireless debugging. The steps depend on the watch. On most watches, tap the build number in the **About** settings seven times to show the developer options.
3. On the computer, connect to the watch with `adb connect` and the address that the wireless debugging setting of the watch shows. Some watches first need to be paired with `adb pair`.
4. Run:

   ```
   adb install sandfly-wear.apk
   ```

5. On the watch, turn on Access Tech Screen Reader in the accessibility settings.

To open the Access Tech Screen Reader settings on a watch, open **Access Tech Screen Reader** in the apps list of the watch. The first time Access Tech Screen Reader is turned on, it opens the watch tutorial.

#### Gestures on watches {#devices-watch-gestures}

Watch screens track at most two fingers, so gestures with three or four fingers aren't available. Two-finger swipes go to the app, where they scroll.

Watches use the default gestures of phones, except:

| Gesture | Command on watches |
| --- | --- |
| Double-tap and hold with 2 fingers | Open Access Tech Screen Reader menu |
| Triple-tap and hold with 2 fingers | Turn speech on or off |
| Swipe left then up | Repeat last spoken phrase |
| Swipe right then up | Increase volume |
| Swipe right then down | Decrease volume |
| Swipe left then down | Unassigned |

For the default gestures of phones, see [](#appendix-gestures). To change a gesture, go to **Gestures**. See [](#gestures).

#### Settings and features on watches {#devices-watch-settings}

On watches:

- The reading controls include **Scroll** and **Accessibility volume** by default. See [](#reading).
- The Access Tech Screen Reader menu scrolls, so that every item can be reached. **Describe screen** isn't in the menu by default. The item that turns off Access Tech Screen Reader is named **Turn off**. See [](#commands).
- **New features in Access Tech Screen Reader** is named **What's new**.
- Pause Access Tech Screen Reader isn't available, and **Resume Access Tech Screen Reader** isn't shown. See [](#pause).
- **Practice gestures** isn't in **Help & feedback**. Use **Practice gestures** at the top of **Gestures**, which opens the gesture practice of the watch tutorial.
- **Gesture trainer** and **Keyboard practice** aren't in **Help & feedback**.
- **Version history** and **Privacy policy** show the address of the page when the watch has no browser.

These features aren't available on watches, and their settings aren't shown: scripts, macros, custom menus, custom reading controls, voice commands, direct touch, back tap, shake, edge and corner gesture settings, the braille keyboard, the handwriting keyboard, the Access Tech Screen Reader keyboard, on-device AI, **Use Access Tech Screen Reader as the wallpaper**, **Speaker when away from your ear**, **Reset accessibility audio after calls**, **Volume key shortcuts with the screen off**, and **Show instructions for turning off Access Tech Screen Reader**.

For notifications on Samsung watches, see [](#notifications).

#### Updates on watches {#devices-watch-updates}

A watch updates to new builds of `sandfly-wear.apk`, as described in [](#updates). The watch downloads the update over its own Wi-Fi when Wi-Fi is available, not through the phone, and shows the progress in a notification. If the install prompt doesn't open, such as when the screen turned off during the download, tap the notification **Access Tech Screen Reader update downloaded**.

### Android TV {#devices-tv}

The same `AccessTechScreenReader.apk` as for phones installs on Android TV and Google TV.

#### Install Access Tech Screen Reader on a TV {#devices-tv-install}

1. On the TV, turn on the developer options and network debugging. The steps depend on the TV.
2. On a computer on the same network, connect to the TV with `adb connect` and the IP address of the TV.
3. Download `AccessTechScreenReader.apk` from the [latest release](https://github.com/prasanththonikkuzhiyil-png/access-tech-hub/releases/latest) and run:

   ```
   adb install sandfly.apk
   ```

4. On the TV, turn on Access Tech Screen Reader in the accessibility settings. On most TVs, they are in **Settings** > **Device Preferences** > **Accessibility**.

On many TVs, pressing and holding Back and Down on the remote together for 3 seconds turns Access Tech Screen Reader on or off. This is the accessibility shortcut of the TV, which you can also set in the settings of the TV.

To open the Access Tech Screen Reader settings, choose **Access Tech Screen Reader settings** in the apps on the TV home screen.

#### Use the remote {#devices-tv-remote}

On a TV, the remote moves focus:

- The arrow buttons move focus to the next item up, down, left or right.
- Select activates the focused item. When the focused item can't be activated, select goes to the app.
- Press and hold select to touch and hold the focused item.
- On a slider, select starts slider mode, and Access Tech Screen Reader says "Slider mode started". The arrow buttons then change the value. Press select again to end slider mode.
- With **Developer settings** > **Enable node tree debugging** on, the search button writes the tree of items on the screen to the system log. See [](#help-developer).

Access Tech Screen Reader doesn't handle the arrow and select buttons while the on-screen keyboard is shown. For physical keyboards, see [](#keyboards).

#### Settings and features on TVs {#devices-tv-settings}

On TVs:

- Settings for features that need a touch screen or a phone aren't shown, such as **Gestures**, **Gesture trainer**, **Direct touch**, **Status readout**, **Use Access Tech Screen Reader's overview**, **Use Access Tech Screen Reader's notification list**, **Speaker when away from your ear** and **Image and screen descriptions**. The **Access Tech Screen Reader menu** and **Reading controls** settings screens aren't shown either.
- Pause Access Tech Screen Reader isn't available, and **Resume Access Tech Screen Reader** isn't shown. See [](#pause).
- The first item in **Help & feedback** opens the TV tutorial where the TV has one. Otherwise it is named **Help**.
- TVs often don't show notifications, so the update notification may not appear. To update, go to **Updates and installation** > **Check for updates**. See [](#updates-check).
