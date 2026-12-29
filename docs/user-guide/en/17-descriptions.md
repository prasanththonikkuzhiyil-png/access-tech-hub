## Image and screen descriptions {#descriptions}

Access Tech Screen Reader can describe the focused image, the whole screen and the view of the rear camera, and answer questions about them. Descriptions come from one of these:

- An AI service, such as Gemini, Claude or OpenAI, with your own API key. See [](#descriptions-ai-services).

Text in images is recognized on the phone and needs none of these.

Settings for descriptions are on two screens: **Image and screen descriptions** turns descriptions on and opens Live recognition; **AI services** chooses what makes the descriptions. Descriptions need a phone or tablet: they aren't available on watches and TVs.

### Set up image and screen descriptions {#descriptions-set-up}

1. Set up an AI service. See [](#descriptions-set-up-service).
2. Go to **Image and screen descriptions** and turn on **Detailed image descriptions**.
3. Read the dialog about what is sent and to whom, then choose **Turn on**.

If you run **Describe image** while **Detailed image descriptions** is off, Access Tech Screen Reader shows the dialog **Get detailed image descriptions?**. **Turn on** turns the setting on and describes the image; **No thanks** leaves it off, and Access Tech Screen Reader reads only the text in the image.

The first time you run **Describe screen**, Access Tech Screen Reader shows the **Screen description** dialog about the screenshot that is sent. Choose **Turn on** to describe the screen.

### Image and screen descriptions settings {#descriptions-settings}

**Image and screen descriptions** has these settings:

- **Detailed image descriptions** (off by default): **Describe image** sends the focused image to the AI service for descriptions for a full description.
- **AI service for descriptions**: the AI service and model that describe images and screens, answer questions about them and describe the camera view in Live recognition. See [](#descriptions-service-per-use).
- **Automatic descriptions for text in images**: Access Tech Screen Reader reads the text in an image when focus moves to it. Choose **All images**, **Unlabeled images only** (the default) or **Don't describe images**. Text is recognized on the phone.
- **Text recognition models**: downloads and deletes the text recognition models for languages written in Cyrillic, Arabic, Hebrew, Greek, Thai and other scripts. See [](#descriptions-text-models). Not on watches.
- **Live recognition**: opens the Live recognition screen. See [](#descriptions-live-recognition). Only on devices with a camera.
- **Document Vision**: reads a document aloud a page at a time, with its own voice, speed and volume. See [](#descriptions-document-vision).
- **Take picture and describe** > **Framing guidance** (off by default) and **Flashlight when dark** (off by default): see [](#descriptions-take-picture-framing). Only on devices with a camera.

### Text recognition models {#descriptions-text-models}

Text recognition on the phone reads Latin letters and Devanagari. Chinese, Japanese and Korean text is read only online, by the AI services. For other scripts, it uses a model for the language, which you download first. Models are available for:

- Cyrillic: Russian, Ukrainian, Belarusian, Bulgarian, Serbian, Macedonian, Kazakh, Kyrgyz, Tajik, Mongolian, Tatar, and Uzbek and Azerbaijani in Cyrillic. Other languages written in Cyrillic use the Russian model.
- Arabic script: Arabic, Persian, Urdu, Pashto, Sindhi and Uyghur.
- Hebrew script: Hebrew and Yiddish.
- Scripts of South and Southeast Asia: Bangla, Assamese, Punjabi, Gujarati, Odia, Tamil, Telugu, Kannada, Malayalam, Sinhala, Thai, Lao, Khmer, Burmese, Tibetan, Dzongkha and Dhivehi.
- Other scripts: Greek, Armenian, Georgian, Amharic, Tigrinya, Syriac, Cherokee and Inuktitut.

Access Tech Screen Reader uses the model of the speech language, or of the first phone language, that is written in one of these scripts. Without the model, only Latin letters are read, and Access Tech Screen Reader says once that the model isn't downloaded.

1. Go to **Image and screen descriptions** > **Text recognition models**.
2. Choose the language. The size of its model is shown under it. The model is downloaded, with the model of Latin letters the first time, so that text in both is read. On mobile data, a confirmation dialog with the size opens first.

To stop a download, choose the language again. To delete a model, choose a downloaded language, then **Delete**. The model of Latin letters is deleted with the last language.

The models come from the Tesseract OCR project and are read by Tesseract on the phone. Recognition is slower than for other scripts.

### Describe an image {#descriptions-describe-image}

1. Move focus to an image.
2. Run **Describe image**. It is in the Access Tech Screen Reader menu, and you can assign it to a gesture or a key. See [](#descriptions-commands).

Access Tech Screen Reader opens the **Image description** window with the description, and the text found in the image. In the window you can copy the description, rate it, and ask questions about the image. See [](#descriptions-questions).

When no detailed description can be made, Access Tech Screen Reader reads the text in the image and says why, for example "Can't get a more detailed image description" with the reason, or "Connect to the internet for a more detailed image description."

To have the description read aloud without the window, run **Speak image description** instead.

### Describe the screen {#descriptions-describe-screen}

Run **Describe screen**. Access Tech Screen Reader takes a screenshot, sends it with the items on the screen, and opens the **Screen description** window with a description of the screen. You can ask questions about the screen in the window. See [](#descriptions-questions).

To have the description read aloud without the window, run **Speak screen description** instead.

**Describe screen** is available only in phone languages that it supports. Screenshots of secure windows, such as some banking apps, can't be taken.

### Read the text in an image or on the screen {#descriptions-read-text}

**Read text in image** reads the text in the focused item, and **Read text on screen** the text on the whole screen. Access Tech Screen Reader takes a screenshot, reads the text and speaks it, from top to bottom. Text in Cyrillic, Arabic, Hebrew, Greek, Thai and other scripts needs the model of the language. See [](#descriptions-text-models).

When an AI service that reads images has a key, it reads the screenshot first: Sarvam, then Gemini, then any other AI service with a key. Malayalam is sent as Malayalam, and everything else as English. When none of them can, the text is recognized on the phone.

The AI service for descriptions transcribes the screenshot instead:

- when no text is recognized on the phone
- first, when the speech language, the language of Access Tech Screen Reader or the phone language is written in a script that isn't recognized on the phone: a script with a model that isn't downloaded, such as Arabic before its model is downloaded, or a script without a model

Access Tech Screen Reader plays progress sounds until the text is read. The screenshot is sent only after you have agreed to send images, for **Read text in image**, or screenshots, for **Read text on screen**: turn on **Detailed image descriptions**, or choose **Turn on** in the **Screen description** dialog. See [](#descriptions-set-up). When there is no text, or none of these can transcribe it, Access Tech Screen Reader says "No text found".

Both commands need Android 11 or later. Screenshots of secure windows, such as some banking apps, can't be taken.

### Read subtitles {#descriptions-subtitles}

**Read subtitles** turns subtitle reading on or off. While it is on, Access Tech Screen Reader takes a screenshot about once a second, reads the text in the bottom third of the screen, and reads the lines that weren't there in the previous screenshot. An AI service that reads images, as for **Read text on screen**, reads the screenshot first when it has a key, and the text is recognized on the phone when none can, so a line may take a second or two longer to be read. Text that is the same as before, or differs only in a few letters, isn't read again. Lines without letters, such as the time of a video, aren't read.

**Read subtitles in focused item** does the same in the focused item, such as a video player that doesn't fill the screen. Move focus to the item first.

Access Tech Screen Reader says "Subtitle reading on" and "Subtitle reading off". Subtitle reading stops when you run either command again, when another app comes to the front or when the screen turns off. With **Automatic translation** on, the subtitles are translated. See [](#translation-automatic).

The text is read as for **Read text on screen**. Both commands need Android 11 or later. Apps that block screenshots, such as some video streaming apps, show no text.

### Read a document {#descriptions-document-vision}

**Document Vision** reads a document aloud a page at a time. It reads PDF, Word, text, Excel, PowerPoint, OpenDocument text, RTF, HTML and EPUB documents, scanned pages and photographs of pages, printed or handwritten.

1. Run **Document Vision**. It is a command like any other: assign it to a gesture or a key, or add it to a menu with **Commands**. To add the whole Vision group at once, use **Add the Vision folder** in a menu's editor. See [](#descriptions-commands).
2. Choose a document. In another app, you can also share a document to Access Tech Screen Reader, or open one with it.

A document is read online, where the accuracy is. The AI services set up on the phone are asked in turn: Sarvam first, because it reads Malayalam and handwriting; Gemini next, because it reads a whole document, charts and pictures included; then any other service with a key, which is given each page as a picture. A service that cannot read the document, refuses it or has run out of credits is passed over for the next one.

A PDF, a picture and a Word file are sent as they are; every other format is laid out as a PDF on the phone first and sent then. The line above the page names the service that read it, in words.

Gemini, or another service that reads pictures, also looks at every page and says what the page shows, so that a chart, a table, a diagram or a picture is heard and not only its caption. What the page shows is said after the page's words, and is shown under them. A document needs an AI service key and an internet connection for this.

Without a connection, or if no service can read them, the phone itself reads Word, Excel, PowerPoint, OpenDocument text, RTF, HTML, EPUB and text files. PDFs, pictures and scans need a connection. The line above the page names what read it, such as "Page 3 of 12, read by Sarvam AI" or "Page 3 of 12, read by the phone". Pages read by the phone have no descriptions of their pictures.

The page is shown as text, so any screen reader reads it, and its words can be selected and copied. The line above it says the page and what read it, such as "Page 3 of 12, read by Sarvam AI".

- **Previous** and **Next** move a page back or forward.
- **Play** reads the page aloud and carries on with the next page. **Pause** stops reading.
- **More** holds **Translate**, **Copy**, **Share** and **Settings**.
  - **Translate** shows the page in the language set in Translation settings. Moving to another page shows that page in its own language.
  - **Copy** copies the page shown, and **Share** shares it as text.

When no AI service has a key, the screen says so and offers **Settings**. A document that the service can't take, such as one that is too large, and a connection that fails, are said the same way.

#### Document Vision settings {#descriptions-document-vision-settings}

**Document Vision**, in **Image and screen descriptions**, has these settings, which are its own and not the reader's:

- **Reading service**: the AI service that reads documents, or **Automatic**, which asks the services set up on the phone in turn. Choose one to try it first and still fall back on the others.
- **Voice**: the voice Document Vision speaks with, or **The screen reader's voice**. It uses the phone's text-to-speech engine and voices. Document Vision has its own voice, speed and volume settings, separate from the screen reader's. The voices of the AI service are not available yet.
- **Speed**: how fast a page is read, from 50% to 200%.
- **Volume**: how loud a page is read, from 0% to 100%.
- **Pictures, videos and recordings**: a note, not a setting. It says that Media Vision reads them with the same reading service. See [](#descriptions-media-vision).

### Describe a picture, video or recording {#descriptions-media-vision}

**Media Vision** describes a picture, describes a video and transcribes what it says, and transcribes a recording word for word. It opens the same screen as Document Vision, and each page is read aloud as it arrives, so a long recording is heard while the rest is still being transcribed.

1. Run **Media Vision**. It is a command like any other: assign it to a gesture or a key, or add it to a menu with **Commands**, where the Vision folder holds it beside **Document Vision**. See [](#descriptions-commands).
2. Choose a picture, a video or a recording. In another app, you can also share one to Access Tech Screen Reader, or open one with it.

A picture is shrunk to 1536 pixels across, so it is sent quickly, and described by an AI service that reads pictures.

A video is sent whole, picture and sound together, to a service that takes a video, when one is set up and the file is under 15 MB. Otherwise twelve pictures are taken from across the video and described, and its sound is transcribed, so a long video takes longer and is described from pictures.

A recording is decoded on the phone and sent in pieces: six minutes at a time, or 30 seconds at a time with Sarvam, which takes no more. Reading starts with the first piece, and each page after the first begins "Transcript continues". A piece that could not be transcribed is named where it would have been, such as "Part 3 could not be transcribed", so nothing is joined silently.

The service is the reading service chosen in Document Vision settings, or **Automatic** when none is chosen. A service that cannot read that kind of file is passed over, and when none of the services set up can read it, the screen says so. With only a service that reads 30 seconds at a time set up, the screen says before it starts that a long file will take a while.

**Previous**, **Next**, **Play**, **Pause** and **More** work as they do for a document. **More** holds **Translate**, **Copy**, **Share** and **Settings**.

### Ask questions about an image or the screen {#descriptions-questions}

Questions go to the same AI service as the description.

In the **Image description** or **Screen description** window:

- **Ask by voice** records a question with the speech recognizer chosen in **Keyboards and hardware keys** > **Typing** > **Dictation**, sends it and reads the answer. **Stop listening** ends the recording. See [](#typing).
- **Type a question** opens a text field. Type the question and choose **Ask**.

Each answer stays in the window, so you can ask follow-up questions about the same image or screen.

To ask without opening a description first, run **Ask about image** or **Ask about screen**:

1. Move focus to an image, for **Ask about image**.
2. Run the command. Access Tech Screen Reader takes a screenshot of the image or the screen and starts recording.
3. Say the question. Recording stops after a pause in speech, or when you run the command again.

Access Tech Screen Reader sends the question and reads the answer. When recording can't start, a text field opens instead: type the question and choose **Ask**. Until you have agreed to send screenshots to the AI service, these commands run **Describe image** or **Describe screen** instead, which show the dialog for that agreement.

### Commands for descriptions {#descriptions-commands}

These commands are in the **Image and screen descriptions** category in **Commands**, where you can assign them to gestures and keys and add them to the Access Tech Screen Reader menu. See [](#commands).

- **Take picture and describe**: takes a picture with the rear camera and describes it. See [](#descriptions-take-picture).
- **Describe image**, **Speak image description** and **Ask about image**: describe the focused image in a window, describe it aloud, or answer a spoken question about it.
- **Describe screen**, **Speak screen description** and **Ask about screen**: the same for the whole screen.
- **Read text in image** and **Read text on screen**: read the text in the focused item or on the whole screen. See [](#descriptions-read-text).
- **Read subtitles** and **Read subtitles in focused item**: turn subtitle reading on or off. See [](#descriptions-subtitles).
- **Share image of focused item** and **Share screenshot**: take a screenshot of the focused item or the whole screen and open the Android share sheet with it, to send it to another app. Needs Android 11 or later. Secure windows are black in the screenshot.
- **Document Vision**: opens a document, or asks for one, and reads it aloud a page at a time. See [](#descriptions-document-vision).
- **Media Vision**: opens a picture, a video or a recording, or asks for one, and describes it or transcribes it. See [](#descriptions-media-vision).
- **Report AI response**: opens a problem report with the last text an AI model gave, such as a description or an answer. See [](#help).

The **Live recognition** category has a command for each Live recognition mode, such as **Live recognition: Scenes**, and **Stop Live recognition**. See [](#descriptions-live-recognition).

For default gestures and keyboard shortcuts, see [](#appendix-gestures) and [](#appendix-keyboard-shortcuts).

#### AI actions reading control {#descriptions-ai-actions}

The **AI actions** reading control runs **Describe screen**, **Speak screen description**, **Ask about screen**, **Describe image**, **Speak image description**, **Ask about image**, **Read text in image**, **Read text on screen**, **Share image of focused item** and **Share screenshot**. It needs Android 11 or later.

1. Choose the **AI actions** reading control.
2. Swipe up or down to choose an action.
3. Double-tap to run it.

Double-tap runs the action that the reading control announced until focus moves. **AI actions to include**, in **Reading controls**, chooses which actions the reading control offers; all are included by default. Actions that aren't available are left out. For reading controls, see [](#commands).

### Take a picture and describe it {#descriptions-take-picture}

**Take picture and describe** opens a screen that takes one picture with the rear camera and describes it as **Describe image** does, with the same window for questions. It is available only on devices with a camera.

1. Run **Take picture and describe**. Access Tech Screen Reader says "Hold the phone steady" and takes the picture.
2. Read the description, and ask questions about the picture if you need to.
3. To take another, choose **Take another picture**.

Access Tech Screen Reader asks for the camera permission the first time.

#### Framing guidance {#descriptions-take-picture-framing}

With **Framing guidance** on, in **Image and screen descriptions** > **Take picture and describe**, Access Tech Screen Reader finds the text in the camera view before it takes the picture and says how to move the phone:

1. Run **Take picture and describe**. Access Tech Screen Reader says "Point the camera at the text".
2. Follow the instructions: "Move left", "Move right", "Move up", "Move down", "Move closer", "Move farther" or "Hold still". Up and down are towards the top and bottom of the screen. An instruction is spoken when it changes, at most every 1.5 seconds.
3. When the text is framed and the phone has been still for about a second, Access Tech Screen Reader plays a sound and takes the picture.

**Take picture** takes the picture at any time. When no text is found within 5 seconds, Access Tech Screen Reader says "No text found" once; the picture is then taken only with **Take picture**, or once text is found and framed.

The **Framing guidance** check box, under the button on the Take picture and describe screen, turns the setting on or off. When it changes before the picture is taken, the camera starts again with or without guidance, and Access Tech Screen Reader says "Point the camera at the text" or "Hold the phone steady".

The guidance uses the text that text recognition finds on the phone, a few frames each second; nothing is sent until the picture is described. It can't see the edges of a page, or text that is entirely out of view. When text recognition isn't available, Access Tech Screen Reader says "Hold the phone steady" and takes the picture as without guidance.

**Flashlight when dark** works with **Framing guidance** on: when the light sensor reads less than 10 lux, Access Tech Screen Reader turns on the torch. The torch turns off when the picture is taken or the screen is left.

### AI services {#descriptions-ai-services}

**AI services**, in the main Access Tech Screen Reader settings, chooses what describes images and screens and answers questions about them. The same service is used by Live recognition, by translation with the **AI service** option and by other features that use AI. Descriptions and translation can each use another service; see [](#descriptions-service-per-use).

The screen has these items:

- **AI service**: the service in use. It lists only the services that are set up, and **None**.
- A settings item for each service: **Gemini settings**, **Claude settings**, **OpenAI (ChatGPT) settings**, **Mistral settings**, **Groq settings**, **OpenRouter settings**, **Ollama Cloud settings**, **Qwen settings**, **Zhipu GLM settings**, **DeepSeek settings**, **Kimi settings**, **SiliconFlow settings** and **Other service settings**. The item of the service in use says **In use**; the item of a service that isn't set up says **Not set up**.
- **Remember AI answers**: see [](#descriptions-remembered).
- **Language of AI answers**: the language of descriptions, answers to questions, Live recognition results, replies to voice commands. **Device language** (the default); **Language of the question or text**, the language of the question, or for a description without a question, of the text on the screen or in the image, and the device language when there is no text; or a language from the list. Translation uses its own target language; see [](#translation).

#### Set up a service {#descriptions-set-up-service}

1. Go to **AI services** and open the settings of a service, such as **Claude settings**.
2. For **Other service**, choose **Address** and enter the address of a service with an OpenAI-compatible chat API and image input. The address must start with `https://`.
3. Choose the API key item, such as **Claude API key**. Choose **Get a key** to open the website of the service and create a key, where the service offers one. Paste the key and choose **Save**.
4. Choose the model item, such as **Claude model**. Access Tech Screen Reader gets the list of models for your key. Choose a model, or choose **Enter a model name** and type it. When the list can't be fetched, Access Tech Screen Reader shows why and opens a field for the model name.

The list shows only models that answer chat requests and, where the service says which models take images, those that take images. Models for speech, transcription, image generation, embeddings and moderation aren't listed. The model in use is always listed. To use a model that isn't listed, choose **Enter a model name**.

A service is set up once it has an address, an API key and a model. If no other service is in use, Access Tech Screen Reader uses a service as soon as it is set up. To remove a key, clear the field and choose **Save**. When the service in use loses its key or model, Access Tech Screen Reader uses the next service that is set up, or **None**.

API keys stay on the phone: exported settings don't include them. See [](#profiles).

#### Choose the AI service {#descriptions-choose-service}

1. Go to **AI services** > **AI service**.
2. Choose a service, or **None** to turn AI descriptions off.

When no service is set up, Access Tech Screen Reader says "No AI service is set up. Set one up in its settings below."

The **AI service** reading control, off by default, changes the same setting. Swipe up or down to switch between the services that are set up; Access Tech Screen Reader says the name of the service. **None** isn't in it. With fewer than two services set up, Access Tech Screen Reader says "Only one AI service set up" or "No AI service set up" and the setting stays. Add it in **Reading controls**; see [](#commands). The **AI service: next value** and **AI service: previous value** commands, in **Setting values**, do the same without selecting the reading control.

#### AI service for descriptions and translation {#descriptions-service-per-use}

Descriptions and translation can each use a service other than the one in **AI services** > **AI service**, such as Gemini for descriptions and DeepSeek for translation:

1. Go to **Image and screen descriptions** > **AI service for descriptions**, or **Translation** > **AI service for translation**. The translation setting is shown while **Translation service** is **AI service**.
2. Choose **Same as AI services** (the default), or a service that is set up.
3. For a service, choose its model: **Model in** _service_ **settings**, a model from the list of the service, or **Enter a model name**.

When the chosen service is no longer set up, the setting shows "not set up", and the service in **AI services** is used. Other features, such as voice commands with AI, use the service in **AI services**. The **AI service** reading control changes only the service in **AI services**.

#### Gemini settings {#descriptions-gemini}

**Gemini settings** has two items:

- **Gemini API key**: the key from Google AI Studio. **Get a key** opens the page that creates one.
- **Gemini model**: **Automatic** (the default) uses Gemini Flash, and Gemini Flash-Lite when Flash is busy. You can choose another model from the list Google gives for your key; Access Tech Screen Reader asks Flash-Lite when that model is busy or takes too long. The list shows only Gemini models that describe images, and the model in use.

On the free tier of the Gemini API, Google can keep what it receives and use it to improve its products.

#### Remembered answers {#descriptions-remembered}

**Remember AI answers**, on by default, in **AI services**, keeps the answer the service gave for a screen or an image, so that looking at the same thing again speaks that answer without sending anything. What makes two looks the same is their content: for a screen, the app, the items on it and their text, and for a question also the question and the conversation so far; for an image, the image itself, the crop, and for a question the question. The service, its model and the language of answers are part of it too, so an answer is never used for another service or another language.

A remembered answer is spoken exactly as a new one, with no sound while it is looked up and nothing sent over the network. Any change in the content is a new request, spoken as before. Nothing is remembered when the service gave no answer. Answers are kept in memory while Access Tech Screen Reader runs, and in the app's cache for up to 14 days, up to 300 of them and 8 MB; they are deleted when the cache is cleaned. **Read text in image** and **Read text on screen** read the screen again each time.

With **Remember AI answers** off, every look is sent to the service.

#### What is sent {#descriptions-privacy}

Images, screenshots and questions that you send are sent to the service in use, except when the answer is already remembered; see [](#descriptions-remembered). Before the first image goes to a service, Access Tech Screen Reader shows a dialog with the address of the service, such as api.anthropic.com; its own terms and privacy policy apply.

### Live recognition {#descriptions-live-recognition}

The **Live recognition** screen describes what the rear camera sees. Open it from **Image and screen descriptions** > **Live recognition**, or with the **Live recognition** reading control or commands. It isn't available on devices without a camera, on watches or on TVs.

Each mode turns on and off by itself, with a check box on the screen:

- **Scenes**: describes what the camera sees.
- **Text**: reads text in the camera view. Text is recognized on the phone.
- **Point and Speak**: reads the text at your fingertip in the camera view. Choose **Read above the fingertip** (the default) or **Read below the fingertip**.
- **People detection**: describes people in the camera view.
- **Door detection**: describes doors in the camera view.
- **Ask**: answers a question or request about each new camera view, such as "Is the light on?" or "Tell me when you see a bus stop sign". See [](#descriptions-live-recognition-ask).
- **Color detection**: names the colors in the centre of the camera view, such as "Dark blue", "Light gray" or "Red and white", or says "Mixed colors" when no color covers enough of it. A color is spoken when it changes and has held for about half a second. Light and dark depend on the light and on the automatic exposure of the camera. Colors are recognized on the phone.
- **Light level**: reads the light level from the light sensor: **Dark**, **Dim light**, **Normal light**, **Bright light** or **Very bright light**. It doesn't use the camera.
- **Light level tone**: plays a continuous tone whose pitch rises with the brightness of the rear camera view, from 200 Hz in the dark to 1600 Hz in sunlight. The tone plays at the volume of Access Tech Screen Reader sounds, and stops when the mode is turned off or the screen is left.

The status line says **Camera on** or **Camera off**. Access Tech Screen Reader asks for the camera permission the first time a mode needs it.

On devices with a camera flash, two check boxes follow the modes. See [](#descriptions-live-recognition-torch).

Descriptions can be wrong. Don't rely on them to move around safely. People and doors are described from the image only, without distances.

#### Use Live recognition {#descriptions-live-recognition-use}

1. Choose the **Live recognition** reading control. It needs Android 11 or later.
2. Swipe up or down to choose a mode. Access Tech Screen Reader says the mode and whether it is on.
3. Double-tap to turn the mode on or off. The Live recognition screen opens if it isn't open.

While the screen is open:

- Two-finger tap: stops speech and reads the next result.
- Two-finger scrub: turns off every mode and closes the screen.

Results are read with the Access Tech Screen Reader voice, also while other audio plays. The microphone is used only by **Dictate question**. Leaving the screen, locking the phone, pausing Access Tech Screen Reader or turning off every mode turns off the camera.

#### Torch {#descriptions-live-recognition-torch}

The Live recognition screen has two check boxes for the torch of the rear camera. They are only on devices with a camera flash.

- **Torch**: turns the torch on or off while the camera is on. It can't be checked while the camera is off. The torch stays as set until the camera turns off, or until **Light level** or **Light level tone** is turned on.
- **Flashlight when dark** (off by default): while the camera is on, Access Tech Screen Reader turns on the torch when the light sensor reads less than 10 lux, and turns it off when the reading reaches 50 lux. Access Tech Screen Reader says "Torch, on" or "Torch, off" when it does. Choosing **Torch** by hand stops this until the camera turns off. The torch doesn't turn on by itself while **Light level** or **Light level tone** is on, as the light of the torch changes what they measure, and turning on one of them turns the torch off.

The torch turns off with the camera: when the screen is left, the phone is locked, Access Tech Screen Reader is paused or stops, or every mode that uses the camera is turned off.

#### Ask {#descriptions-live-recognition-ask}

While **Ask** is on, the Live recognition screen shows a **Question** field under it, with two buttons:

- **Set question**: makes the text in the field the question. **Done** on the keyboard does the same.
- **Dictate question**: records the question with Access Tech Screen Reader dictation, which stops after a pause in speech, and sets it. **Stop dictation** stops recording. Access Tech Screen Reader asks for the microphone permission the first time.

The question is sent with each camera image, at the same rate as **Scenes**, and the answer is read. The same answer isn't read again for 30 seconds, and nothing is read when the view doesn't answer the question. Results aren't read while the question is recorded. A new question applies at once, and stays set until it is changed, also after the screen is closed. Clearing the field and choosing **Set question** removes the question.

When **Ask** is turned on, Access Tech Screen Reader says the question, or **No question set**. Without a question, **Ask** sends nothing.

#### What describes the camera view {#descriptions-live-recognition-ai}

**Scenes**, **Point and Speak**, **People detection**, **Door detection** and **Ask** use the same as **Describe image**:

- The AI service in use, such as Claude, which gets a camera image every few seconds.
- With Gemini as the AI service, the Gemini Live API, which gets a camera image every few seconds. Access Tech Screen Reader reads the text of the answer.

Before the first camera image goes to a service, Access Tech Screen Reader shows the dialog **Send camera images to Gemini?**, or for other services **Send camera images to** and the address of the service, such as api.anthropic.com. Choose **Send images**. A rejected API key, a used-up usage limit or repeated failures turn off the modes that use AI, and Access Tech Screen Reader says so.

### Error messages {#descriptions-errors}

When a description or answer fails, Access Tech Screen Reader says what failed, for example:

- The service didn't accept the API key. Check the key in **AI services**.
- The usage limit of the service or the API key has been reached.
- The service is busy, or took too long to answer.
- There is no internet connection.
- "No AI service is in use. Set one up or choose one in AI services settings."

For other errors, Access Tech Screen Reader says the error code and the first sentence of the message from the service, in English.
