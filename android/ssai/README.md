# SSAI Native Android
Independent Kotlin / Jetpack Compose application, based on the SSAI Pages source at
`8971bccfc137aa9696fd72f5cc4012f330bbe6ab`.
The existing Pages source and deployment are not modified. No WebView or JavaScript runtime.

## Run
Open android/ssai in Android Studio or run JDK 21 + Gradle 9.8.2 with Android SDK 37.0:
`gradle :app:testDebugUnitTest :app:assembleDebug`.
Set `HITEL_PHOTO_OPENAI_API_KEY` in the private build environment for live replies. The debug package includes the supplied value, which is extractable. Keep that APK private. For offline tests use a dummy value. The app has no server address or credential fields. Never commit a credential, signed APK, or generated assets containing a credential.

GitHub Actions always builds with a placeholder. It checks the app signature, runs unit tests and four Android emulator scenarios and saves the reports and screenshots as run artifacts. The compile-only APK cannot answer live requests. There is no automatic public release. If the owner adds the repository secret `HITEL_PHOTO_OPENAI_API_KEY`, the build job also makes an APK with that key as its default. It is uploaded only as `SSAI-owner-apk`, encrypted to `owner-delivery.pem` and kept for 1 day; the holder of the matching private key decrypts it and hands it to the owner. The live two-turn instrumentation test is for private builds only. This is a development preview.

Native minSdk 26, targetSdk 36, compileSdk 37.
OpenUI runtime + Intelligent UI 1.3.1 are Maven dependencies; official source:
https://github.com/thesysdev/openui/tree/main/examples/app-frameworks/jetpack-compose

## Port
- Four bottom tabs (홈, 액션, 받기, AI 크루); original 24 task entries, 17 categories/102 prompts, 13 settings categories, 12 inbound sectors and 29 crew templates as static JSON; native photo cards using existing project images.
- Action opens the same Compose chat from the bottom tab and from home. The app verifies the SHA-256 of the original `ssam-v5.riv` asset at build time, then drives the bundled SSAM Reaction state machine from the composer.
- OpenAI streams directly into the native OpenUI renderer. Conversations retain text, form state, follow-ups and pending retries. Attach up to three images, change reasoning effort, dictate a message or read a reply aloud. Device permissions and installed voice services affect availability.
- Local example comparisons use the web demo's interaction pattern. Sorting, changes, selection, cancellation and simulated approval stay in the conversation. Links launch a browser or the system dialer. No purchase, booking, dispatch or third-party background search is performed.
- Receive: phone-only paths, missed/always/scheduled/overnight checks, exact normalized telephone-number exceptions, explicit 1–9 crew assignments, 0 self-connect/message receipt without crews, visual SMS success/failure simulation and call end only after success. No keyword classification of callers.
- Crew: 29 templates and custom work open Action. The model can revise an editable proposal. The owner confirms creation and can return to Receive with that crew selected. Features include owner-created profiles separate from public sample contacts; draft, education rules, private/public document paragraphs, PDF/TXT/MD text extraction up to 10 MB/80 PDF pages/120k chars, rights, deterministic tests, explicit publish, previous version recovery, pinned conversation version; pause/offline/clone/delete/record management. No model fine-tuning.
- Individual record, human handoff/approval/registration/notification simulations, notes, local saved contacts and system dial intent.
- Store: app-private JSON with explicit synchronous commit, no browser storage, no migration of web data. Room migration is deferred before production data. Never enter actual confidential test data.
- Real call/SMS/DTMF/remote consultation, in-device Gallery inference and real third-party actions are deliberately NOT connected. `PhoneEngine` and `CrewEngine` are integration boundaries. Visual ARS operator-side preview is native; external browser consultation remains separately hosted and will require authenticated service/session links.
- Differences from exact web parity: platform-native Material layout, partial locale translation, settings detail previews retained but no Android system control, native gallery/camera/recognizer/TTS, QR/share and remote URLs not generated until a real server exists. Existing web source is retained as reference. The existing media and pinned source photos.py are reused at build time; unavailable assets use a native blue card background. Python 3 and curl are required for the original photo packaging script.

## Phone calls

The app answers and places calls through Samsung's text call on Galaxy phones with Android 12 or later.

- `app/src/main/java/com/aicallagent` is the call engine from [MKtalk/AICallAgent](https://github.com/MKtalk/AICallAgent) at `222a3c2`, with this repository's `compat/aicallagent` overlays (`2ab0451`) applied and then modified for SSAI: the word game is gone, and what is said comes from `CallHost`. License and notice: `third_party/AICallAgent`.
- `CallCenter` connects the engine to the switchboard, the crews and the chats. `CallTalk` and `CallDesk` hold the rules that need no phone and are unit tested.
- A chat answer may end with a `//CALL {...}` line. The app removes it, shows the proposal in the chat, and dials only after the owner's yes to that proposal, typed or tapped.
- Call model (Settings › AI models): GPT, or a `.litertlm` model on the phone. With an on-phone model the call transcript is not sent to OpenAI.
- `app/src/main/java/app/hitel/speakeronly` is the owner's recording pipeline from `7fb7c68` with the mode-switch patches of `1f0f4c5`. On the owner's own voice calls `RecordButton` presses Samsung's record button, and the growing recording is turned into text in the `:recording_stt` process. Calls the AI holds never start it.
- The recogniser sits behind `PcmRecognizer`; return another implementation from `create` to replace it. The current engine's program files are taken from the owner's earlier release by the owner-APK build step only, and its model ZIP is imported on the phone.
- Nothing here has been verified against a real Samsung call in CI; the emulator only covers the app's own screens.

## Video consultation

The owner talks on the phone as usual and the other person sees the owner's face in a browser, without an app. Sound never goes through WebRTC.

- `face/engine` (Go, Pion) is the connection code of `hitel-phone/engine` (`feature/android-phone-server-20261223`) without the rooms. It runs as a child process (`libssaiface.so`), sends the page in `face/engine/web` over the data channel and forwards the encoded camera picture. The first contact goes through the unchanged `hitel-relay`; nothing else runs on Railway.
- `FaceCall` starts the engine with a new secret for every call, so the address is new each time and stops working when the call ends. Only the first browser that connects can watch.
- `FaceCamera` draws the camera for the preview and the encoder. The mask is the ARCore mesh of `4acc40c6`; without Google Play Services for AR the owner's own face stays on.
- A connection that starts over TURN keeps looking for a direct path and moves to it without a break.
- A menu number leads to an AI crew or to a video consultation. For the latter the address is sent by text message and the owner is asked to take over. `VoiceSwitch` then presses Samsung's own "switch to voice call"; if it is not found, the owner can hang up and call back while the picture and its address stay.
- `face/test/local.sh` and `face/test/nat.sh` check it with a real Chrome, also behind simulated routers. The `[face]` commit tag runs the app in an emulator against a Chrome.
- Captions for a foreign customer: Samsung's recording of the call is cut at pauses, recognised by OpenAI in any language (`CloudStt`), split by speaker through the two languages and translated (`FaceCaptions`). The customer's page says that the call is transcribed. Both sides can also write. None of this runs when the customer's language is Korean.
- With the `[quick]` commit tag CI skips the emulator run of all screens.
