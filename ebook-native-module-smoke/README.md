# Native ebook module smoke harness
Scope: independently validate complete, reusable PDF viewer library and its JNI dependency with a minimal Java adapter. The production app, commercial APK extraction/reuse, annotations editing, EPUB, comic, audiobook and TTS integration are NOT complete. No Millie, HITEL AI, podcast or education components.

PDF candidate: com.github.mhiew:android-pdf-viewer:3.2.0-beta.3 (Apache-2.0), backed by Pdfium. Candidate chosen for independently distributed AAR from Maven Central; not a version upgrade of Kyobo and not a final selection. The fixture is generated locally, no copyrighted books or proprietary APKs uploaded.

Acceptance: actual emulator opens two-page fixture via library, receives native rendering callback, calls existing jumpTo method and receives page-2 change callback. Workflow requires log markers, screenshots and APK archive. A successful smoke is not production integration or full annotation parity.
