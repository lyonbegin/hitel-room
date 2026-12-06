# HITEL native ebook app — release validation matrix

## Release rule
A successful Gradle build is build evidence only. It is not a functional pass. No APK is marked deliverable until the same APK SHA-256 is installed and tested on the Android emulator and all required checks below have evidence.

## Baseline and emulator
- Known-good source baseline: `4fd87782fde5a6200a3bd69219f3f4b78d07044b`
- Upstream reader source: Readium Kotlin Toolkit commit `d84e4f8faca256f3027965b5ec6aa7867f0bee62`
- Previously proven emulator: Ubuntu 24.04, Android API 34, Google APIs, x86_64, Pixel 2, KVM, SwiftShader; `reactivecircus/android-emulator-runner@v2`.
- Previously successful four-reader regression: Actions run `47258544496`, commit `4fd87782fde5a6200a3bd69219f3f4b78d07044b`.

## Historical evidence (not a substitute for rerunning on the new shell APK)
| Feature | Previous evidence | Historical status | Required new-shell test |
|---|---|---|---|
| EPUB open/render | run `47258544496` | PASS | Open from new bookshelf; inspect real body; page/TOC navigation |
| PDF open/render | run `47258544496` | PASS | Open from new bookshelf; verify rendered page pixels and page turn |
| CBZ open/render/navigation | runs `46829769736`, `47258544496` | PASS | Open from new bookshelf; verify both pages and navigation |
| Audiobook open/playback | runs `47055048656`, `47258544496` | PASS for player controls/position callbacks | Verify playback position advances, pause freezes, resume advances |
| Shared bookshelf persistence | run `47258544496` | PASS | Four books survive force-stop and relaunch from the new app shell |
| EPUB TOC navigation | run `46829769736` | PASS | Navigate to chapter 2 from original TOC |
| EPUB bookmark save/reopen | run `46829769736` | PASS | Save bookmark, reopen from bookmark list |
| EPUB search | run `46762029811` | PASS | Search phrase, tap result, navigate to matching passage |
| EPUB TTS controls/media session | run `47055048656` | PASS for controls/session; audible output not established by that test | Play/pause/resume/stop; record media session and playback callbacks; do not claim audible output without audio evidence |
| EPUB highlight | runs `47055048656`, `47102856263` | NOT VERIFIED; automation failed to find a selection menu that was visibly present in screenshot | Select text, tap actual in-WebView toolbar, apply color, verify persisted highlight and reopen |
| EPUB annotation/note | runs `47055048656`, `47102856263` | NOT VERIFIED; same selection-menu automation failure | Select text, create note, save, verify note text and reopen anchor |

## New native shell checks
| ID | Check | Required evidence |
|---|---|---|
| UI-01 | Clean install and app launch | `adb install` success, launcher activity resumed, home screenshot |
| UI-02 | Home/category shortcuts | EPUB/PDF/CBZ/audiobook chips each open a correctly filtered shelf |
| UI-03 | Search | Search title/format; matching result only; tap opens detail |
| UI-04 | Bookshelf | Four sample books, count, scrolling, empty state |
| UI-05 | Book detail | Title, cover, format, author/status; read button opens correct original engine |
| UI-06 | Local file import | Android document picker import adds one publication and survives relaunch |
| UI-07 | Delete | Delete one imported test item; count and list update; other books remain |
| UI-08 | Back navigation | Reader → detail → shelf → home, without exiting or stale screen |
| UI-09 | Persistence | Force-stop/relaunch; four seeded books and reading position remain |
| RD-01 | EPUB | Original EpubReaderInitData, body rendering, page/TOC navigation |
| RD-02 | PDF | Original PdfReaderInitData, rendered page and page navigation |
| RD-03 | CBZ | Original ImageReaderInitData, both image pages and navigation |
| RD-04 | Audiobook | Original MediaReaderInitData, playback/pause/resume and position progression |
| EP-01 | TOC | Chapter navigation from the reader's own TOC |
| EP-02 | Search | Search result opens the matched passage |
| EP-03 | Bookmark | Save, list, jump back to bookmarked location |
| EP-04 | TTS | Play/pause/resume/stop and media-session state |
| EP-05 | Highlight | Selection, color application, saved mark, reopen |
| EP-06 | Annotation | Note entry, saved text, reopen anchor |
| SYS-01 | Stability | No fatal exception, crash, ANR, or reader-engine source changes |
| SYS-02 | Repeatability | Clean-install run and upgrade/relaunch run both pass |

## Delivery package
Only after all required checks pass:
1. APK built from the final commit.
2. Exact SHA-256 recorded and checked against the installed APK.
3. Emulator screenshots, UI hierarchy XML, logcat, activity state, reader-engine dispatch logs, and test-result JSON.
4. Per-test PASS/FAIL table with the exact test case and evidence file.
5. APK download link and source commit link.
