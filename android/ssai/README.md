# SSAI Native Android
Independent Kotlin / Jetpack Compose application, based on the SSAI Pages source at
`8971bccfc137aa9696fd72f5cc4012f330bbe6ab`.
The existing Pages source and deployment are not modified. No WebView or JavaScript runtime.

## Run
Open android/ssai in Android Studio or run JDK 21 + Gradle 9.8.2 with Android SDK 37.0:
`gradle :app:testDebugUnitTest :app:assembleDebug`.
The GitHub workflow builds a debug-signed prerelease APK and runs an Android emulator navigation test.
Not production-signed or Play-distributed. Native minSdk 26, targetSdk 36, compileSdk 37.
OpenUI runtime + Intelligent UI 1.3.1 are Maven dependencies; official source:
https://github.com/thesysdev/openui/tree/main/examples/app-frameworks/jetpack-compose

## Port
- Four bottom tabs (홈, 액션, 받기, AI 크루); original 24 task entries, 17 categories/102 prompts, 13 settings categories, 12 inbound sectors and 29 crew templates as static JSON; native photo cards using existing project images.
- Every request opens a local thread; chat history, attachments, Android voice input and TTS; optional HTTPS SSE backend and native OpenUI renderer, form/context handoff. No embedded API key. Local comparison results support selection and explicit approval/hold/cancel simulation, never real transactions. Local demo replies do not claim live results. Backend must return OpenUI (data: {"delta":"..."} followed by {"done":true}); multimodal input requires server support. Configure the user's own trusted service endpoint in Settings. No server connected by default.
- Receive: phone-only paths, missed/always/scheduled/overnight checks, exact normalized telephone-number exceptions, explicit 1–9 crew assignments, 0 self-connect/message receipt without crews, visual SMS success/failure simulation and call end only after success. No keyword classification of callers.
- Crew: guided crew creation from 29 templates or custom work, owner-created profiles separate from public sample contacts; draft, education rules, private/public document paragraphs, PDF/TXT/MD text extraction up to 10 MB/80 PDF pages/120k chars, rights, deterministic tests, explicit publish, previous version recovery, pinned conversation version; pause/offline/clone/delete/record management. No model fine-tuning.
- Individual record, human handoff/approval/registration/notification simulations, notes, local saved contacts and system dial intent.
- Store: app-private JSON with explicit synchronous commit, no browser storage, no migration of web data. Room migration is deferred before production data. Never enter actual confidential test data.
- Real call/SMS/DTMF/remote consultation, in-device Gallery inference and real third-party actions are deliberately NOT connected. `PhoneEngine` and `CrewEngine` are integration boundaries. Visual ARS operator-side preview is native; external browser consultation remains separately hosted and will require authenticated service/session links.
- Differences from exact web parity: platform-native Material layout, partial locale translation, local comparisons use deterministic sample data, crew creation uses guided native conversation instead of remote LLM-generated profile suggestions, settings detail previews retained but no Android system control, native gallery/camera/recognizer/TTS, QR/share and remote URLs not generated until a real server exists. Existing web source is retained as reference. The existing media and pinned source photos.py are reused at build time; unavailable assets use a native blue card background. Python 3 and curl are required for the original photo packaging script.
