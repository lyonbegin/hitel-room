# Original vs preview comparison — 2026-12-06

Baseline UI preview commit: 85f5cbe5b19301bf58f00dbd016ac3706c134456. [Preview runtime audit: 131/131](https://github.com/lyonbegin/hitel-room/actions/runs/47629222574).

## Actual original-app runtime status

[9-app source-acquisition run](https://github.com/lyonbegin/hitel-room/actions/runs/47631014878): all nine source jobs executed; 0/28 APK hashes matched public downloads. Eight returned HTML rather than APK, Gauth returned HTTP 403. Install steps were skipped, not successful. Workflow summary green because source step was continue-on-error; no original screens captured. See source_results.json and each artifact. No exact source substitute was installed.

## Static provisional crosswalk (not actual screen coverage)

| Source | Manif. Activity or alias | Preview routes | Candidate match declarations | No dedicated route | App namespace unknown | Other/SDK namespace unknown | Original runtime |
|---|---:|---:|---:|---:|---:|---:|---|
| 클래스팅 | 38 | 20 | 1 | 3 | 0 | 34 | NOT_RUN |
| 풀다 | 16 | 19 | 1 | 0 | 0 | 15 | NOT_RUN |
| 콴다 | 160 | 17 | 13 | 60 | 6 | 81 | NOT_RUN |
| GeoGebra Suite | 15 | 13 | 7 | 0 | 2 | 6 | NOT_RUN |
| GeoGebra Solver | 14 | 7 | 1 | 0 | 0 | 13 | NOT_RUN |
| 말해보카 | 28 | 14 | 1 | 1 | 1 | 25 | NOT_RUN |
| 스픽 | 44 | 13 | 1 | 3 | 1 | 39 | NOT_RUN |
| Gauth | 88 | 12 | 11 | 49 | 8 | 20 | NOT_RUN |
| NotebookLM | 16 | 16 | 1 | 1 | 0 | 14 | NOT_RUN |
| Total | 419 | 131 | 37 | 117 | 18 | 247 | NOT_RUN |

419 rows reflect Activity/alias manifest declarations, not unique or reachable UI pages. 37 candidate declarations may map to the same preview route, and the 117 do not establish an exact missing-screen count. The single-activity Flutter/React Native apps contain many runtime screens not represented by Activity names. Every row remains NOT_RUN until original package is installed and navigated.

## Examples of missing dedicated preview routes

- Qanda: score, calculator input/result, image zoom, login / verification, settings / notification settings, video explanation, scrap note main/settings/memo/card/create card/section/study, school life, help, notices, membership UI (screen only, no transactions).
- Gauth: concurrent solving, source search, quiz detail, history selection, translation and photo translation, review, language study, study converter, calculator, reading list/library/search, writing result, exam, lesson player, onboarding and account UI.
- Classting: folder/media picker and image picker declarations; actual React Native main routes remain unknown.
- Speak: startup consent, incoming phone-practice call, streak countdown declarations; actual internal screen inventory remains unknown.
- Malhaeboca: login declaration. NotebookLM: share-intent handler, not established as a unique user screen.

## Required next gate
Install exact 28 APKs with verified SHA-256 in isolated emulator through an authorized private input path; record screenshot, UiAutomator XML, route, and screen state. Compare observed original screen types with existing preview routes individually. Log unreachable or login-gated states explicitly. No substitution or claim of complete coverage. No original proprietary code or layout assets included in preview.
