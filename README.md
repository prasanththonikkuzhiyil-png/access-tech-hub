# Access Tech Screen Reader

> **This repository is Access Tech Screen Reader, a modified version of SandFly.** Access Tech Hub
> changes the app's name, application id and signing key, sends problem reports by email instead of
> to the upstream report server, points updates and links at Access Tech Hub's repository, leaves out
> the upstream project's script and theme directory and SandFly Pro, and revises the bundled user
> guide. See [NOTICE](NOTICE) for the full list, and [privacy.md](privacy.md) for the privacy policy
> of the app as we ship it.

Access Tech Screen Reader is a screen reader for Android. It reads the screen with text-to-speech, plays sounds and vibrations, and changes how touch gestures work, so that you can use an Android device without seeing the screen. It also works with braille displays, an on-screen braille keyboard and physical keyboards.

Access Tech Screen Reader runs on phones and tablets with Android 8 or later, on Wear OS watches, and on Android TV and Google TV. It installs as a separate app, `com.accesstechhub.screenreader`, with its own settings, next to any other screen reader.

Access Tech Screen Reader started as a fork of [Backtalk](https://github.com/trypsynth/backtalk), which is a fork of [Google TalkBack](https://github.com/google/talkback). It is not affiliated with Google or with Backtalk. For what Access Tech Screen Reader does differently from TalkBack, see [Differences from TalkBack](differences.md).

- [Features](#features)
- [Install Access Tech Screen Reader](#install-access-tech-screen-reader)
- [Turn on Access Tech Screen Reader](#turn-on-access-tech-screen-reader)
- [Learn Access Tech Screen Reader](#learn-access-tech-screen-reader)
- [Updates](#updates)
- [Image descriptions with your own AI service](#image-descriptions-with-your-own-ai-service)
- [Permissions through Shizuku, root or adb](#permissions-through-shizuku-root-or-adb)
- [Report a problem](#report-a-problem)
- [Languages](#languages)
- [For developers](#for-developers)
- [Move from Backtalk Aaron](#move-from-backtalk-aaron)
- [Build Access Tech Screen Reader](#build-access-tech-screen-reader)
- [History, license and third-party components](#history-license-and-third-party-components)

## Features

Each item links to the chapter of the user guide that describes it.

- **Faster speech.** Access Tech Screen Reader reads the next item sooner after a swipe, a double-tap or a screen change, prepares the next swipe in advance, and can play speech and sounds through a low-latency audio path. See [Differences from TalkBack](differences.md).
- **Gestures.** One- to four-finger swipes and taps, back-and-forth and angle gestures, three-part and two-stroke swipes, swipe and hold, a two-finger rotor, edge gestures and a two-finger scrub, corner gestures, pinch and spread, back tap and shake. Choose the Access Tech Screen Reader gesture layout, one that matches VoiceOver on iPhone, or one similar to the BlackBerry 10 Screen Reader, and set gestures for each app or in gesture profiles. See [Gestures](docs/user-guide/en/03-gestures.md).
- **Reading and navigation.** Reading controls for characters, words, lines, headings, links, controls and more; continuous reading; screen search; tables; containers and windows; addresses and numbers in text. See [Explore and read the screen](docs/user-guide/en/02-reading.md) and [Web pages and elements](docs/user-guide/en/13-web.md).
- **Commands and menus.** Every command can have gestures and keyboard shortcuts. The Access Tech Screen Reader menu, a circle menu, custom menus, macros that record and repeat steps, and voice commands. See [Commands and menus](docs/user-guide/en/05-commands-and-menus.md), [Macros](docs/user-guide/en/16-macros.md) and [Voice commands](docs/user-guide/en/15-voice-commands.md).
- **Speech.** Voice profiles, voices by language, voice effects with an equalizer and compression, a speech dictionary and a symbol dictionary, emoji settings, and speech history. See [Speech](docs/user-guide/en/06-speech.md) and [Verbosity](docs/user-guide/en/07-verbosity.md).
- **Sound and vibration.** Sound themes, control sounds in 3D audio, a vibration for every sound, and a choice of audio output device. See [Sound, vibration and audio output](docs/user-guide/en/08-sound-and-vibration.md).
- **Typing.** Typing methods for the on-screen keyboard, granular editing, clipboard history, dictation on the phone with Whisper, Parakeet for 25 European languages and, for Russian, GigaAM, and a handwriting keyboard. See [Type and edit text](docs/user-guide/en/09-typing.md).
- **Braille.** An on-screen braille keyboard with dots that follow how you hold the device, braille commands and an app launcher, and braille displays over Bluetooth, USB and HID, or from another app. See [Braille](docs/user-guide/en/10-braille.md).
- **Physical keyboards.** Access Tech Screen Reader, VoiceOver, NVDA, JAWS and Orca keymaps, custom keymaps, browse mode with fast search, object navigation and a review cursor, keyboard practice, keymaps for keyboard phones, and the Access Tech Screen Reader keyboard input method with auto-correct and word suggestions. See [Physical keyboards](docs/user-guide/en/11-keyboards.md).
- **Notifications.** Rules for which notifications are read and how, by app, kind, time and words; repeats; schedules; and the Access Tech Screen Reader notification list. See [Notifications](docs/user-guide/en/14-notifications.md).
- **Image and screen descriptions.** Describe images, the screen and the camera view, and ask questions about them, with Access Tech Screen Reader Pro, an AI service with your own key, or a model on the phone. See [Image and screen descriptions](docs/user-guide/en/17-descriptions.md).
- **Translation.** Translate the last phrase, or translate speech and notifications automatically. See [Translation](docs/user-guide/en/19-translation.md).
- **Scripts.** Lua scripts and a script builder change how Access Tech Screen Reader reads and works in one app or in every app. See [Scripts and custom labels](docs/user-guide/en/20-scripts.md).
- **Settings profiles and backups.** Sets of changed settings that apply in chosen apps, on web pages, while reading or while editing; BlackBerry mode, which works similarly to the BlackBerry 10 Screen Reader; and backups of all settings with custom labels, profiles, scripts and sound themes in one file. See [Settings profiles and backups](docs/user-guide/en/22-profiles-and-backup.md).
- **Other tools.** Direct touch for games, touch lock, Pause Access Tech Screen Reader, the Access Tech Screen Reader overview of recent apps, the Access Tech Screen Reader quick settings panel, hide screen, and Access Tech Screen Reader as the wallpaper. See [Touch](docs/user-guide/en/04-touch.md), [Display, overview and quick settings](docs/user-guide/en/21-display.md) and [Pause and turn off Access Tech Screen Reader](docs/user-guide/en/23-pause-and-turn-off.md).

## Install Access Tech Screen Reader

Access Tech Screen Reader is published on the [releases page](https://github.com/prasanththonikkuzhiyil-png/access-tech-hub/releases/latest). Each release has two APK files:

- `AccessTechScreenReader.apk` for phones, tablets and TVs.
- `AccessTechScreenReader-wear.apk` for Wear OS watches.

To install Access Tech Screen Reader on a phone or tablet:

1. On the phone, open the [latest release](https://github.com/prasanththonikkuzhiyil-png/access-tech-hub/releases/latest) in a browser and download `AccessTechScreenReader.apk`.
2. Open the downloaded file.
3. If Android blocks the install, allow the browser or file manager to install apps, then open the file again.
4. Choose **Install**.

On Android 13 and later, Android can block accessibility services installed from a browser or file manager. If Access Tech Screen Reader can't be turned on, open the app info for Access Tech Screen Reader in the Android settings, open the **More** menu, and choose **Allow restricted settings**. The names of these items differ on some phones.

To install Access Tech Screen Reader on a watch or TV, use adb. See [Watches and TVs](docs/user-guide/en/26-watches-and-tv.md).

## Turn on Access Tech Screen Reader

1. Turn off any other screen reader.
2. Open the Android **Settings** app and go to **Accessibility**. On some phones, Access Tech Screen Reader is in a section such as **Installed apps** or **Downloaded apps**.
3. Choose **Access Tech Screen Reader**, turn on the switch, and confirm.

The first time, Access Tech Screen Reader opens the **Choose gestures** dialog, where you choose the Access Tech Screen Reader or VoiceOver gesture layout, then the Access Tech Screen Reader tutorial. On a device with a physical keyboard and no touch screen, it opens the keyboard tutorial instead.

To turn Access Tech Screen Reader on and off quickly, set up the accessibility shortcut for Access Tech Screen Reader in **Settings** > **Accessibility** > **Access Tech Screen Reader**, such as holding both volume keys.

## Learn Access Tech Screen Reader

- **Access Tech Screen Reader tutorial**: interactive lessons for the basic gestures. It opens the first time, and later from **Help & feedback** > **Access Tech Screen Reader tutorial** in Access Tech Screen Reader settings.
- **Gesture trainer**: measures gestures against the limits Access Tech Screen Reader uses and names the settings that change them. It opens from **Help & feedback** > **Gesture trainer**, on Android 13 and later.
- **Keyboard practice**: says each key pressed and the command it runs, without running it. It opens from **Help & feedback** > **Keyboard practice**.
- **Access Tech Screen Reader User Guide**: describes every feature and setting, with appendices that list every default gesture and keyboard shortcut and the developer APIs. It opens from **Help & feedback** > **User guide** in Access Tech Screen Reader settings, and **Help** in the app bar of a settings screen opens the section about that screen. Its source is in [docs/user-guide](docs/user-guide/en/01-getting-started.md).

To open Access Tech Screen Reader settings, open **Access Tech Screen Reader** in the apps list, or choose **Access Tech Screen Reader settings** in the Access Tech Screen Reader menu. **Search** at the top of the settings screen finds any setting or command.

The basic gestures of the Access Tech Screen Reader layout:

| Gesture | What it does |
| --- | --- |
| Touch and move one finger | Read the item under the finger |
| Swipe right or left | Next or previous item |
| Double-tap | Activate the item |
| Double-tap and hold | Touch and hold the item |
| Two-finger swipe up or down | Scroll |
| Two-finger tap | Pause or resume speech |
| Three-finger swipe down or up | Next or previous reading control |
| Swipe down or up | Move by the reading control, or change its setting |
| Three-finger tap | Access Tech Screen Reader menu |
| Swipe down then left | Back |
| Swipe up then left | Home |
| Swipe right then down | Notifications |

The user guide lists every default gesture, from the settings of Access Tech Screen Reader itself.

## Updates

Access Tech Screen Reader updates itself from the releases on GitHub. It checks for a new release when it starts and about once a day, and shows a notification with the changes. Choose the notification to download and install the update. The first time, Android asks you to allow Access Tech Screen Reader to install apps.

The update settings are in **Updates and installation**:

- **Check for updates** checks now, and shows the version and build number of the installed Access Tech Screen Reader.
- **Automatically check for updates** turns the automatic checks on or off.
- **Development builds** also offers development builds, which are built from each change and tested less. Access Tech Screen Reader then checks about once an hour and offers whichever build is newer. Development builds are on the [dev release](https://github.com/prasanththonikkuzhiyil-png/access-tech-hub/releases/tag/dev) page.

`AccessTechScreenReader.apk` and `AccessTechScreenReader-wear.apk` each update to builds of their own kind. On a watch, updates download over Wi-Fi when it is available. See [Updates, Shizuku and root](docs/user-guide/en/24-updates.md).

## Access Tech Screen Reader Pro

This build leaves out Access Tech Screen Reader Pro, the paid add-on of the upstream project: there is no purchase, no
code and no AI agent. Image and screen descriptions, Live recognition and translation work with your
own API key. See [Image descriptions with your own AI service](#image-descriptions-with-your-own-ai-service).

## Image descriptions with your own AI service

Without Access Tech Screen Reader Pro, **Describe image**, **Describe screen** and Live recognition can use an AI service with your own API key, or a model that runs on the phone. Without either, **Describe image** reads only the text in images.

To use an AI service:

1. Go to **Image and screen descriptions** and turn on **Detailed image descriptions**.
2. Go to **AI services** and open the settings of a service: Gemini, Claude, OpenAI (ChatGPT), Mistral, Groq, OpenRouter, Ollama Cloud, Qwen, Zhipu GLM, Baichuan, DeepSeek, Kimi, Hunyuan, SiliconFlow, or **Other service** for a service with an OpenAI-compatible API.
3. Choose the API key item. **Get a key** opens the website of the service, where the service offers one. Paste the key and choose **Save**.
4. Choose the model item, then choose a model from the list for your key, or enter its name.

Access Tech Screen Reader uses a service as soon as it is set up, if no other service is in use. **AI services** > **AI service** switches between the services that are set up. Images and screenshots that you describe are sent to the service. On the free tier of Gemini, Google can use this data to improve its products.

To describe images on the phone, with nothing sent over the network, go to **AI services** > **On-device AI**, download a model, such as Gemma 4 E2B (2.6 GB, for phones with about 6 GB of memory), and turn on **Use on-device AI**. On-device AI needs a 64-bit ARM phone. On some phones, **Processor** runs the model on the GPU or the NPU. See [Image and screen descriptions](docs/user-guide/en/17-descriptions.md).

## Permissions through Shizuku, root or adb

Some features need permissions that Android grants only through adb. With [Shizuku](https://shizuku.rikka.app) installed and running, Access Tech Screen Reader grants them itself; the first time, Shizuku shows a dialog to allow Access Tech Screen Reader. On a rooted device, turn on **Shizuku and root** > **Use root instead of Shizuku** instead.

Features that need Shizuku, root or adb:

- **Touch** > **Fix stuck touch exploration**, on by default, needs the DUMP permission.
- **Audio output** > **Speaker when away from your ear** needs permission to manage calls.
- **Audio output** > **Reset accessibility audio after calls** works only through Shizuku or root.
- **Volume keys** > **Volume key shortcuts with the screen off** works only through Shizuku.
- The Access Tech Screen Reader overview of recent apps, Alt+Tab and split screen.
- The switches and sliders of the Access Tech Screen Reader quick settings panel, and adding app tiles to the system quick settings for the **App tiles** commands.
- **Add system tile**, which reads the system tiles with the DUMP permission and usage access.
- App shortcuts that apps add while they run, and those that only the home screen app may open, from Android 12, with Shizuku started through adb or wireless debugging, or with root.
- Clipboard history of text copied in other apps, and the key vibration of Gboard versions before 18.8 while you explore the keyboard.
- **Updates and installation** > **Appear installed from Google Play**.

Without Shizuku, a setting that needs an adb permission shows the adb command, and its **Copy command** action copies it. See [Updates, Shizuku and root](docs/user-guide/en/24-updates.md).

## Report a problem

To report a problem or suggest a feature, go to **Help & feedback** > **Send feedback** in Access Tech Screen Reader settings, or choose **Send feedback** in the Access Tech Screen Reader menu. No account is needed. **Include device information** and **Include Access Tech Screen Reader log** add the Android version and device model, and the recent Access Tech Screen Reader log. Replies from the developer arrive in Access Tech Screen Reader. See [Help and feedback](docs/user-guide/en/25-help.md).

You can also open an [issue on GitHub](https://github.com/prasanththonikkuzhiyil-png/access-tech-hub/issues).

## Languages

Access Tech Screen Reader is English only. The repository keeps the translations of the project it was built from, and builds package English alone.

The user guide is in English only, and shows in English in every language. Its lists of default gestures and keyboard shortcuts are shown in the language of Access Tech Screen Reader. For the guide's sources, see [docs/user-guide/README.md](docs/user-guide/README.md).

## For developers

- [Contributing](CONTRIBUTING.md): what Access Tech Screen Reader accepts, and what a pull request must include.
- [Writing Access Tech Screen Reader scripts](https://github.com/prasanththonikkuzhiyil-png/access-tech-hub/blob/main/docs/developer/api.md#api-scripting): the Lua script API, with examples in [docs/scripting/examples](docs/scripting/examples).
- [Speaking through Access Tech Screen Reader from another app](https://github.com/prasanththonikkuzhiyil-png/access-tech-hub/blob/main/docs/developer/api.md#api-speech): other apps can speak with the Access Tech Screen Reader voice, once the user allows each app.
- [Providing a braille display from another app](https://github.com/prasanththonikkuzhiyil-png/access-tech-hub/blob/main/docs/developer/api.md#api-braille-display): an app, such as a notetaker app, can give Access Tech Screen Reader a braille display that Access Tech Screen Reader can't reach on its own.
- [Choosing where your app gets direct touch](https://github.com/prasanththonikkuzhiyil-png/access-tech-hub/blob/main/docs/developer/api.md#api-direct-touch): games can take direct touch on the whole screen or only in some areas.
- [Taking keys from Access Tech Screen Reader](https://github.com/prasanththonikkuzhiyil-png/access-tech-hub/blob/main/docs/developer/api.md#api-keyboard-input): apps can take every key or some keys, while they are in front or also while they aren't.
- [Using the braille display from another app](docs/braille-display-access-api.md): an app can drive the connected braille display with a BRLTTY of its own, and gets the display's own keys.
- [Access Tech Screen Reader item files](https://github.com/prasanththonikkuzhiyil-png/access-tech-hub/blob/main/docs/developer/api.md#api-item-files): the file format of exported macros, gesture profiles, keymaps, settings profiles and dictionaries, for writing them by hand or with an AI chat.

## Move from Backtalk Aaron

The last build of Backtalk Aaron offers Access Tech Screen Reader as an update.

1. Install Access Tech Screen Reader from the notification, or from **Check for updates** in Backtalk Aaron. Access Tech Screen Reader installs next to Backtalk Aaron, and the accessibility settings open.
2. Turn on Access Tech Screen Reader. Access Tech Screen Reader copies the settings and custom labels of Backtalk Aaron.
3. Backtalk Aaron turns itself off, and a notification offers to uninstall it.

On-device AI models aren't copied: download them again in Access Tech Screen Reader. Turn on the braille keyboard again for Access Tech Screen Reader if you used it.

If you use an accessibility shortcut, grant Access Tech Screen Reader permission to change secure settings before you turn it on, and Access Tech Screen Reader moves the shortcut to itself:

```
adb shell pm grant com.accesstechhub.screenreader android.permission.WRITE_SECURE_SETTINGS
```

Otherwise, set the shortcut again for Access Tech Screen Reader.

## Build Access Tech Screen Reader

You need JDK 17 or later, the Android SDK with platform 37, and NDK 27.3.13750724. The Gradle wrapper downloads the right version of Gradle.

SandFly Pro is in a private repository, `sandfly-ai`, which this build does not include. The app has no Pro features.

### Linux or macOS

Set `ANDROID_SDK` to the path of your SDK, then run `./build.sh`. It builds the phone and watch APKs, the Google Play build and the Access Tech Screen Reader add-on, and keeps anything else in `local.properties`, such as a Gemini API key.

To build only the phone APK:

```
./gradlew assemblePhoneFullDebug
```

### Windows

Set `ANDROID_HOME` to the path of your SDK, then run:

```
.\gradlew.bat assemblePhoneFullDebug
```

`.\deploy.ps1` builds the APK and installs it with adb. It needs PowerShell 7. To install the last build without building again, use `-SkipBuild`.

### Tests and lint

```
./gradlew :screenreader:testPhoneFullDebugUnitTest
./gradlew :lintPhoneFullDebug
```

Unit tests are in the `talkback` module. Lint fails only on issues that aren't in `lint-baseline.xml`; a new English string needs a `MissingTranslation` entry there until it is translated. GitHub Actions builds the APKs, runs the unit tests and runs lint for each change.

### Signing

Android installs an update only when it is signed with the same key as the installed app. Builds from GitHub are signed with the Access Tech Screen Reader key. A build you make yourself is signed with your own debug key, so it can't update a build from GitHub or be updated by one. Uninstall one before you install the other.

### A built-in Gemini key

A build of your own can have a Gemini key built in. Add `gemini.api.key=YOUR_KEY` to `local.properties`, then build and install Access Tech Screen Reader again. A key entered in settings replaces the built-in key. Git ignores `local.properties`, but don't share an APK that contains your key. To use another model, add `gemini.model=MODEL_NAME`. The default is `gemini-flash-latest`.

### Debug tools

Debug builds include tools to find lag:

- The `SandFlyStall` logcat tag logs each time the main thread is blocked for more than 100 ms, with the code that was running.
- The `SandFlyGesture` logcat tag logs touch state changes and each gesture that Access Tech Screen Reader detects.
- Event processing has trace sections, which show in [Perfetto](https://perfetto.dev) system traces.

### Make a release

1. Set `sandflyVersion` in `version.gradle` to the new version, such as `0.7.0`, write the release notes in `release-notes/0.7.0.md`, and push to master. List items in the notes start with `* `: the in-app updater reads lines that start with `- ` as commits.
2. Tag the commit `v0.7.0` and push the tag. GitHub Actions builds the release and publishes it with the release notes.

The build number is the number of commits since `buildNumberBase` in `version.gradle`. The version code is 100000000 plus the build number: Gboard leaves typing to the screen reader only when the version code of the screen reader is at least 60105832.

Library and plugin versions are in `gradle/libs.versions.toml`. Renovate opens pull requests for updates.

## History, license and third-party components

Access Tech Screen Reader began as Backtalk Aaron, a fork of Backtalk, and became a separate project when it had many changes that are not in Backtalk. The git history keeps every change from TalkBack, Backtalk and Access Tech Screen Reader. Files from TalkBack and Backtalk are changed in Access Tech Screen Reader.

Access Tech Screen Reader is under the Apache License 2.0, as TalkBack and Backtalk are. See [LICENSE](LICENSE).

- **Emoji names** are from the [Unicode CLDR](https://cldr.unicode.org/) and the Unicode emoji data, copyright Unicode, Inc., under the Unicode License v3, in `utils/src/main/assets/emoji_names/LICENSE`.
- **Word lists** for auto-correct and word suggestions in the Access Tech Screen Reader keyboard come from TapType, in `screenreader/src/phone/assets/word_lists`: English from Peter Norvig's [word counts](https://norvig.com/ngrams/) of the Google Web Trillion Word Corpus, the other languages from [FrequencyWords](https://github.com/hermitdave/FrequencyWords) by Hermit Dave, from OpenSubtitles, under the Creative Commons Attribution-ShareAlike 4.0 license. Details are in `LICENSE` there, which is in the APK.
- **Spelling checks** for auto-correct use [Hunspell](https://github.com/hunspell/hunspell) 1.7.6, in `hunspell`, under the MPL 1.1, GPL 2 or LGPL 2.1. Its dictionaries aren't in the APK: **Download dictionary**, in the physical keyboard settings, downloads them from this app's own release, tag `dictionary-1`, where they are copies of those of [wooorm/dictionaries](https://github.com/wooorm/dictionaries) and, for Arabic, [LibreOffice](https://github.com/LibreOffice/dictionaries), each with its licence file. With each dictionary comes a context model, which ranks corrections by the word before them: made by `tools/context_model.py` from the [Leipzig Corpora Collection](https://wortschatz.uni-leipzig.de) (D. Goldhahn, T. Eckart and U. Quasthoff, "Building Large Monolingual Dictionaries at the Leipzig Corpora Collection", LREC 2012), under the Creative Commons Attribution 4.0 license, and downloaded from the same release.
- **Scripts** run in [Lua 5.4](https://www.lua.org/), copyright Lua.org, PUC-Rio, through [LuaJava](https://github.com/gudzpoz/luajava), copyright gudzpoz, both under the MIT License. The license texts are in `screenreader/src/phone/assets/scripting/LICENSE-luajava`, which is in the APK.
- **Japanese braille** follows [libkuraji](https://github.com/nishimotz/libkuraji), copyright Takuya Nishimoto, ported to Kotlin, under the BSD 3-Clause License, in `braille/translate/src/phone/assets/japanese-braille/LICENSE-libkuraji`, in the APK. Its dictionary, the JTalk extended dictionary from [libkuraji-jtalk-dic](https://github.com/nishimotz/libkuraji-jtalk-dic) (NAIST-JDIC with the additions of NVDA Japanese, BSD 3-Clause), is downloaded when Japanese braille is first used, checked against its SHA-256, and read by a reader of the MeCab dictionary format in Access Tech Screen Reader.
- **Dictation** uses [whisper.cpp](https://github.com/ggml-org/whisper.cpp) 1.9.5, copyright the ggml authors, under the MIT License, in `whisper/src/main/cpp/whisper.cpp/LICENSE`, with only the CPU backend. The Whisper models of OpenAI, under the MIT License, are downloaded from [Hugging Face](https://huggingface.co/ggerganov/whisper.cpp) when you choose one.
- **GigaAM dictation** for Russian uses code adapted from [CrispASR](https://github.com/CrispStrobe/CrispASR), copyright the ggml authors, under the MIT License, in `whisper/src/main/cpp/gigaam/LICENSE`, built into the Whisper library with its ggml. The GigaAM v3 models of Sber, under the MIT License, are downloaded as GGUF files from [Hugging Face](https://huggingface.co/cstr/gigaam-v3-GGUF) when you choose one.
- **Parakeet dictation** uses [sherpa-onnx](https://github.com/k2-fsa/sherpa-onnx) 2.0.3, copyright Xiaomi Corporation and the sherpa-onnx authors, under the Apache License 2.0, with [ONNX Runtime](https://github.com/microsoft/onnxruntime), copyright Microsoft Corporation, under the MIT License, linked into its library, `libsherpa-onnx-jni.so`, in phone builds for 64-bit ARM only. The Android library, `sherpa-onnx-static-link-onnxruntime-2.0.3.aar`, is downloaded at build time from the sherpa-onnx GitHub releases and checked against its SHA-256 in `whisper/build.gradle`. The Parakeet TDT 0.6B v3 model of NVIDIA, under the Creative Commons Attribution 4.0 license, in its 8-bit ONNX conversion by sherpa-onnx, is downloaded from [Hugging Face](https://huggingface.co/csukuangfj/sherpa-onnx-nemo-parakeet-tdt-0.6b-v3-int8) at a fixed revision when you choose it, and checked against its SHA-256.
- **Whisper on Adreno GPUs** uses the OpenCL backend of whisper.cpp, built as a separate library, `libsandfly_whisper_opencl.so` (module `whisper-opencl`, 64-bit ARM only), loaded only when **Typing** > **Dictation** > **Processor** is GPU. It is built against the [Khronos OpenCL headers](https://github.com/KhronosGroup/OpenCL-Headers), Apache License 2.0, in `whisper-opencl/src/main/cpp/opencl`, and links against a `libOpenCL.so` made only for linking, which isn't packaged. If the library can't load, as with an OpenCL driver older than 3.0, Whisper runs on the CPU.
- **Text recognition models** uses [Tesseract OCR](https://github.com/tesseract-ocr/tesseract) 5.5.1 with Leptonica, libjpeg and libpng, through [Tesseract4Android](https://github.com/adaptech-cz/Tesseract4Android) 4.9.0, copyright Adaptech s.r.o., Robert Pösel and Google Inc., under the Apache License 2.0 (Leptonica under its BSD-2-Clause-style license, libjpeg under the IJG license, libpng under the libpng license), in phone builds only. The models, from [tessdata_fast](https://github.com/tesseract-ocr/tessdata_fast) under the Apache License 2.0, are downloaded when you choose a language in **Image and screen descriptions** > **Text recognition models**, and checked against their SHA-256.
- **On-device AI models** are downloaded from the [LiteRT community](https://huggingface.co/litert-community) on Hugging Face and checked against their SHA-256. Gemma 4 E2B and E4B are the recommended models; the other small vision models are community conversions marked experimental.
- **NPU libraries** are downloaded only on phones with a supported NPU, together with the model built for it, and checked against their SHA-256. None of them are in the APK.
  - Google Tensor G5 and G6 (Pixel 10 and 11), with Gemma 4 E2B: `libLiteRtDispatch_GoogleTensor.so` from `com.google.ai.edge.litert:litert-npu-runtime-google-tensor` 2.4.1, from the Google Maven repository.
  - Snapdragon 8 Elite (SM8750) and 8 Elite Gen 5 (SM8850), with FastVLM 0.5B (Apple research license): `libLiteRtDispatch_Qualcomm.so` from `litert-npu-runtime-qualcomm` 2.4.1, and `libQnnHtp.so`, `libQnnSystem.so` and the Hexagon v79 or v81 stub and skel from `com.qualcomm.qti:qnn-runtime` 2.52.0, from Maven Central, under the Qualcomm AI Hub Model License, which allows them in apps.
