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

## Structure
- Four tabs: 홈 (what to check, what was done, favors), 액션 (대화, 부탁, 스킬), 받기 (지금, 응대 세트, 기록), AI 크루 (우리 팀, 채용). `DeskPage` draws every header: tabs carry the menu button, everything inside them a back button. The menu, the settings and rehearsals hide the tabs.
- `Shop` is what the owner writes once about the shop; `PhoneLine` is a set: one `SetRule` for each `Situation` of the day, the menu of matters, and people. `Switchboard.decide` is used by real calls and by the rehearsal alike.
- Every call that was taken leaves a `Record` (the words) and a `WorkCard` (what is to be done). Rules fill the card at once; a cloud model improves it when one is chosen. Calendar and text messages are only prefilled, the owner saves and sends.
- A question a crew could not answer waits on the card. The owner's answer becomes a document of that crew (`Crew.learn`).
- `Favor` is a saved request with {blanks}; `Chat.dry` asks for a plan and can neither call nor tap. `SkillBook` keeps where a skill worked last and puts it aside after two failures instead of deleting it.
- `Packs` prepares a trade: a set, crews that pass their own tests, and favors. `Move` brings data of version 0.7 along; the old state stays in the preferences as `before-0.8`.
- `AiRoute`: the bundled default, or the owner's own key for OpenAI, Claude, Gemini or another address, stored by `DeviceKey` on the phone only. A chosen AI that fails is never replaced by another.
- Market, sharing, accounts and usage need the server and are not shown yet.

## Phone calls

The app answers and places calls through Samsung's text call on Galaxy phones with Android 12 or later.

- `app/src/main/java/com/aicallagent` is the call engine from [MKtalk/AICallAgent](https://github.com/MKtalk/AICallAgent) at `222a3c2`, with this repository's `compat/aicallagent` overlays (`2ab0451`) applied and then modified for SSAI: the word game is gone, and what is said comes from `CallHost`. License and notice: `third_party/AICallAgent`.
- `CallCenter` connects the engine to the switchboard, the crews and the chats. `CallTalk` and `CallDesk` hold the rules that need no phone and are unit tested.
- A chat answer may end with a `//CALL {...}` line. The app removes it, shows the proposal in the chat, and dials only after the owner's yes to that proposal, typed or tapped.
- Call model (Settings › AI): one on the internet, or a `.litertlm` model on the phone. With an on-phone model the call transcript is not sent anywhere.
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

## Signing

Every APK given to the owner since 0.5.1 is signed with one certificate, SHA-256 `e2f22bf2c76fcffb9aed3227a5b31cde22caa8f9eff4f3bde6f0f3361baf5e47`. Always sign with `sign.sh`, which refuses any other. Never create a new key: the phone would ask the owner to delete the app and its data. The key itself is not in this repository; the owner keeps the backup.

## Google sign-in

`GoogleSign.kt` uses the web client named in the owner's `google-services.json` (put into the APK when it is packed, like the push set-up). The Firebase project needs Google sign-in turned on and the SHA-1 of the signing certificate above. The server checks Google's signature, the project number and the time. The app uses the classic account list (`play-services-auth`), not Credential Manager, whose sheet refused to open on the owner's phone.
