# Attached original input continuation — 2026-12-06

Previous [original source run](https://github.com/lyonbegin/hitel-room/actions/runs/47631014878) failed to obtain exact original binaries; [emulator preflight](https://github.com/lyonbegin/hitel-room/actions/runs/47623499862) passed. Preview runtime audit [131/131](https://github.com/lyonbegin/hitel-room/actions/runs/47629222574) validates mockups only.

New evidence: all 9 supplied ZIP archives and all 28 contained APKs matched SHA-256 from the earlier split inventory. XML/HTML/JS counts are ZIP-entry counts across all base and split APKs, not unique visible screens. Layout count here means literal res/layout* XML filenames only.

| Archive | Exact APKs | XML | Layout XML | HTML/HTM | JS/bundle | Original runtime |
|---|---:|---:|---:|---:|---:|---|
| 01-MathSolver.zip | 4 | 163 | 47 | 6 | 153 | NOT_RUN |
| 02-NotebookLM.zip | 3 | 796 | 0 | 0 | 0 | NOT_RUN |
| 03-Pulda.zip | 4 | 560 | 116 | 3 | 6 | NOT_RUN |
| 04-Qanda.zip | 3 | 3047 | 1519 | 3 | 5 | NOT_RUN |
| 05-Speak.zip | 1 | 2721 | 0 | 0 | 0 | NOT_RUN |
| 06-Classting.zip | 4 | 1130 | 291 | 1 | 4 | NOT_RUN |
| 07-Gauth.zip | 4 | 1662 | 704 | 26 | 230 | NOT_RUN |
| 08-GeoGebra.zip | 1 | 1172 | 0 | 0 | 1 | NOT_RUN |
| 09-Malhaeboca.zip | 4 | 458 | 152 | 0 | 5 | NOT_RUN |

The original APKs were not sent to the public repository. The current execution environment lacks ADB, Android SDK and KVM. Public downloads previously failed; the hosted runner cannot directly access private attached files. Do not report actual original runtime coverage until a verified private input path and suitable emulator are available.

## Implementation
- `attached_input.py`: validates archive and individual APK hashes before optionally staging exact APK sets, and emits resource counts.
- `run_attached.py`: runs the existing bounded screen explorer against an already booted isolated emulator; validates emulator identity, logs install/ABI, and preserves screenshots/hierarchy/logcat locally. It does not upload original assets.
- `attached_verification.json`: actual local SHA-256 verification report.
- Local validation: Python compile check; 9/9 archive and 28/28 APK exact; Math Solver staging test (4 APKs).
- The existing static 419-activity crosswalk remains provisional (37 candidate matches, 117 missing dedicated routes, 265 unclassified); no claim of observed original screens.

Prepare unique original-design pages and navigation only after runtime evidence is collected. Proprietary layouts and graphics are not reused in the integrated application.
