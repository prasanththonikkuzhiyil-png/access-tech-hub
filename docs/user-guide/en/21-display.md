## Display, overview and quick settings {#display}

**Display** in Access Tech Screen Reader settings sets the focus indicator, screen animations and the Access Tech Screen Reader wallpaper. This chapter also covers hiding the screen, the screen brightness, the Access Tech Screen Reader overview of recent apps (**Overview**), split screen, and the Access Tech Screen Reader quick settings panel (**Quick settings**).

### Change the focus indicator {#display-focus-indicator}

The focus indicator is the border that Access Tech Screen Reader draws around the item with accessibility focus. Its settings are in **Display** > **Focus indicator**, on Android 12 and later:

- **Show the focus indicator**: draws the border. On by default.
- **Thick borders**: draws a wider border.
- **Color**: the color of the border: **Default**, **Red**, **Orange**, **Yellow**, **Green**, **Blue** or **Gray**.

The **Show the focus indicator** command, in the **Access Tech Screen Reader** group of commands, turns the focus indicator on or off. See [](#commands).

### Turn off animations {#display-animations}

**Display** > **Turn off animations** turns off window animations for the whole phone, so that Access Tech Screen Reader reads new screens sooner. It is on by default. Access Tech Screen Reader turns animations off on Android 13 and later, and sets them back as they were when you turn the setting off or turn Access Tech Screen Reader off.

### Hide the screen {#display-hide-screen}

Hide screen turns the display black, including the navigation bar, so that people near you can't see what is on it. Access Tech Screen Reader and the apps keep working as usual.

To hide the screen:

1. Open the Access Tech Screen Reader menu. See [](#commands).
2. Select **Hide or show screen**.
3. In the **Hide screen?** dialog, select **OK**.

Access Tech Screen Reader says "Screen hidden" and plays a sound. To show the screen again, select **Hide or show screen** in the Access Tech Screen Reader menu again. Access Tech Screen Reader says "Showing screen".

You can also hide and show the screen with:

- The **Hide or show screen** command, in the **Access Tech Screen Reader** group of commands, which you can assign to a gesture or keyboard shortcut. See [](#commands).
- The **Hide screen** reading control, off by default. Turn it on in **Reading controls**, then swipe up or down to hide or show the screen.

To stop the dialog from opening each time, turn off **Always show this warning** in the dialog. Access Tech Screen Reader then says only "Screen hidden", without the instructions for showing the screen.

While the screen is hidden, Access Tech Screen Reader sets the display to its lowest brightness.

Note: The screen stays hidden after Access Tech Screen Reader restarts. Hide screen isn't available while the phone is locked. Before Android 14, image descriptions aren't available while the screen is hidden.

To change the sounds for hiding and showing the screen, see [](#sound). To have Access Tech Screen Reader say "Screen hidden" when the screen turns on, see [](#verbosity).

### Keep the screen on {#display-keep-screen-on}

The **Keep screen on or allow screen timeout** command, in the **Access Tech Screen Reader** group of commands, stops the screen from turning off after the Android screen timeout, and starts the timeout again. Access Tech Screen Reader says "Screen kept on" or "Screen timeout allowed". Assign the command to a gesture, a keyboard shortcut, a volume key press, Quick Tasks or the Access Tech Screen Reader menu; see [](#commands).

While the screen is kept on, the power key still turns the screen off. On the lock screen, the screen times out as usual; after you unlock the device, the screen is kept on again, until you run the command again, pause Access Tech Screen Reader or turn Access Tech Screen Reader off. No permission is needed.

### Change the screen brightness {#display-brightness}

The **Brightness** reading control changes the system screen brightness, even while the screen is hidden. It is on by default in **Reading controls**.

1. Swipe up or down to choose the reading control, until Access Tech Screen Reader says "Brightness". See [](#reading).
2. Swipe up to make the screen brighter, or swipe down to make it dimmer.

Each step changes the brightness by 10 percent of the system brightness slider, and Access Tech Screen Reader says the new level, such as "Brightness 40 percent." Access Tech Screen Reader needs the **Modify system settings** permission to change the brightness, and opens the Android screen to allow it the first time. While adaptive brightness is on, Access Tech Screen Reader says "Turn off adaptive brightness to change brightness."

### Use Access Tech Screen Reader as the wallpaper {#display-wallpaper}

Some phones, such as Vivo phones, stop Access Tech Screen Reader in the background even when it is exempt from battery optimization. Android keeps the current wallpaper running, and restarts it if it stops. Access Tech Screen Reader has a live wallpaper that runs in Access Tech Screen Reader itself, so on these phones Access Tech Screen Reader keeps running while it is the wallpaper.

1. Go to **Display** > **Use Access Tech Screen Reader as the wallpaper**.
2. On the Android wallpaper screen that opens, set the wallpaper.

While Access Tech Screen Reader is the wallpaper, the setting says "Access Tech Screen Reader is the wallpaper". The wallpaper is black. To show an image instead, go to **Display** > **Wallpaper image** and choose an image. Access Tech Screen Reader says "Wallpaper image set", or "Can't use this image".

These settings are on phones and tablets only.

### The Access Tech Screen Reader overview {#display-overview}

The Access Tech Screen Reader overview lists the recent apps in a column or grid that Access Tech Screen Reader reads in order. It opens in place of the system overview when you turn on **Overview** > **Use Access Tech Screen Reader's overview**. The setting is off by default.

With Shizuku or root, the Access Tech Screen Reader overview lists the recent apps of the system. See [](#updates). Without them, it lists the last 20 apps that came to the front since Access Tech Screen Reader started, and opens the app you choose. Apps that have no icon on the home screen aren't in this list, and an app in the work profile opens in the personal profile. Access Tech Screen Reader keeps the list on the device, in memory only, and clears it when you turn off Access Tech Screen Reader. While there are fewer than two apps in the list, the system overview opens, and Access Tech Screen Reader says "Shizuku not running" or "Shizuku doesn't allow Access Tech Screen Reader". On the lock screen, the system overview opens.

The other settings in **Overview** are:

- **Most recent app at the bottom**: lists the most recent app last, and opens the list scrolled to the end. Off by default.
- **Columns**: 1 shows a list. 2, 3 or 4 show a grid with that number of columns. The default is 1.

These settings aren't on TVs.

#### Use the overview {#display-overview-use}

With **Use Access Tech Screen Reader's overview** on, the **Overview** command, in **System actions**, opens the Access Tech Screen Reader overview instead of the system overview. The Access Tech Screen Reader overview also opens over the system overview when you open the system overview with the navigation gesture or the Recents button.

In the overview:

- Double-tap an app to switch to it.
- Open the Actions menu on an app for **Close**, **Split screen** and **App info**. **Split screen** shows the app in split screen beside the app the overview was opened from. **App info** opens the Android App info page of the app.
- On a physical keyboard, press Delete to close the focused app.
- **Close all**, at the bottom left, closes all recent apps.
- **System overview**, at the bottom right, opens the system overview.

**Close**, **Split screen**, the Delete key and **Close all** need Shizuku or root.

Run the **Overview** command again while the overview is open to switch to the previous app. The **System overview** command opens the system overview even when **Use Access Tech Screen Reader's overview** is on.

#### Switch between recent apps {#display-switch-apps}

These commands are in **System actions**, unassigned by default. See [](#commands).

- **Previous app**: opens the app used before the current one. Run it again to go further back. Access Tech Screen Reader says the name of each app, and "No previous app" at the end of the list.
- **Next app**: goes forward again, after **Previous app**. Access Tech Screen Reader says "No next app" at the most recent app.
- **Go to last app**: switches to the app used before the current one. Run it again to switch back.

The order of the apps stays the same until you go to the home screen or open an app another way. The app in front then becomes the most recent one.

Without Shizuku or root, the commands use the list of apps described in [](#display-overview). When that list has no previous app, such as after Access Tech Screen Reader starts, **Previous app** and **Go to last app** open the system overview and switch to the previous app there.

**Previous app** was named **Older app** in some versions, and **Next app** was named **Newer app**. Gestures, keyboard shortcuts and voice commands that use these names still work.

With **Use Access Tech Screen Reader's overview** on and Shizuku running, Alt+Tab on a physical keyboard switches apps without opening a window:

1. Hold Alt and press Tab. Access Tech Screen Reader says the name of the app before the current one.
2. Press Tab again to move to older apps, or Shift+Tab to move back.
3. Release Alt to switch to the app Access Tech Screen Reader said. To stay in the current app, press Escape before you release Alt.

Alt+Tab isn't available when Alt is the Access Tech Screen Reader key. See [](#keyboards).

Access Tech Screen Reader screens, such as Access Tech Screen Reader settings, leave the recent apps when you go to the home screen or open the recent apps after using another app. On many phones, **Close all** in the system recent apps ends every app it closes, which would end Access Tech Screen Reader until Android starts it again. A Access Tech Screen Reader screen that was the last app used stays, and so do windows that scripts open.

#### Split screen {#display-split-screen}

To open two apps in split screen, use **Split screen** in the Actions menu of an app in the Access Tech Screen Reader overview. See [](#display-overview-use).

While split screen is shown, the Access Tech Screen Reader menu has a **Split screen** item, with **Go to divider** and the actions of the divider, such as its sizes and swapping the apps. The **Split screen** command, in **System actions**, opens the same menu, and says "Not in split screen" when no split screen is shown. In split screen, the Back key and typed keys go to the app that you last moved focus in.

### The Access Tech Screen Reader quick settings panel {#display-quick-settings}

The Access Tech Screen Reader quick settings panel is a grid of switches, sliders and buttons that you choose and arrange. It opens in place of the system quick settings when you turn on **Quick settings** > **Use Access Tech Screen Reader's quick settings**. The setting is off by default.

#### Use the quick settings panel {#display-quick-settings-use}

The **Quick Settings** command, in **System actions**, opens the panel. The **Quick settings** button in the Access Tech Screen Reader notification list also opens it. See [](#notifications). On the lock screen, the system quick settings open instead.

In the panel:

- Access Tech Screen Reader says the row and column of each item, its name and its state, such as what Wi-Fi is connected to.
- Double-tap a switch to turn it on or off. Double-tap an item with a few values, such as **Sound mode** or **Screen timeout**, to move to the next value.
- Swipe up or down on a slider, such as **Brightness** or **Media volume**, to move it one step.
- Double-tap and hold an item, or use its **Open settings** action, to open the Android settings for it.
- **Edit** opens the screen that chooses the items. See [](#display-quick-settings-edit).
- **System quick settings** opens the system quick settings.

The **System quick settings** command opens the system quick settings even when **Use Access Tech Screen Reader's quick settings** is on.

Android lets only the system and the shell change some settings. With Shizuku running, Access Tech Screen Reader turns Wi-Fi, Bluetooth, mobile data, the hotspot, airplane mode, location, NFC, battery saver, dark theme, data saver, and microphone and camera access on and off itself, and gives itself the permissions it needs for the other controls. Without Shizuku, these switches open the Android settings for them. See [](#updates).

Access Tech Screen Reader activates app tiles and system tiles in the system quick settings: it opens them, activates the tile, closes them without reading them, and then says the new state of the tile. Without Shizuku, a tile works only if it is in the system quick settings, and Access Tech Screen Reader says "<name> isn't in the system's quick settings" when it can't find the tile. With Shizuku running, Access Tech Screen Reader first adds an app tile to the system quick settings when it isn't there, and activates it through Shizuku when it isn't found there.

#### Choose what the panel shows {#display-quick-settings-edit}

Go to **Quick settings** > **Quick settings panel**, or select **Edit** in the panel. The screen lists the items in the panel, each with its row and column.

- **Add control**: lists the controls of Access Tech Screen Reader that aren't in the panel: Wi-Fi, Bluetooth, mobile data, hotspot, airplane mode, data saver, Do Not Disturb, sound mode, flashlight, flashlight brightness, location, auto-rotate, battery saver, dark theme, Night Light, Extra dim, color inversion, color correction, NFC, microphone access, camera access, brightness, adaptive brightness, screen timeout, font size, display size, media, media output, the media, call, ring, notification, alarm, accessibility and system volumes, next alarm, battery, Settings and power menu. Controls that the phone doesn't have aren't listed.
- **Add app tile**: lists the quick settings tiles that installed apps offer.
- **Add system tile**: lists the tiles of the system quick settings. A system tile that Access Tech Screen Reader has a control for, such as Hotspot, is added as that control. With Shizuku running, Access Tech Screen Reader gives itself DUMP and usage access and reads the list from the system; otherwise it looks through the system quick settings, which takes a few seconds.
- **Columns**: the number of columns in the grid, from 1 to 4. The default is 2.

To move or remove an item, double-tap it, or use its actions:

- **Move**: lists the cells of the grid. The item takes the cell you choose, and the items between move one cell to make room. Access Tech Screen Reader says how many items moved.
- **Remove**: removes the item from the panel.

By default, the panel has Wi-Fi, Bluetooth, mobile data, airplane mode, Do Not Disturb, sound mode, flashlight, location, auto-rotate, battery saver, brightness, media volume, ring volume, accessibility volume, media and battery.
