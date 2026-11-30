# Static compatibility evidence, 2026-11-30
Pinned upstream: MKtalk/AICallAgent@222a3c2504767159260a55f34a9ca1e426732212.
Only source overlays and analysis scripts are committed. Original Samsung APKs are temporary.
Exact Call version matching, not inferred major/minor matching. Uninspected versions preserve upstream IDs only.
| One UI | Samsung Call | Layouts | Route |
|---|---|---:|---|
|5.0|14.0.00.70|401|legacy incoming screen call|
|5.1|14.1.00.45|405|legacy incoming screen call|
|5.1|14.1.01.62|406|legacy incoming screen call|
|6.0|15.0.00.86|438|direct upgrade|
|6.1|15.2.00.568|471|assist then upgrade; legacy composer|
|7.0|16.1.00.118|462|assist then upgrade; new composer|
|8.0|17.1.00.97|488|upstream route|
|8.5 candidate|17.5.00.110|493|upstream route|
|8.5 candidate|17.5.00.142|502|upstream route|
|8.5 candidate|17.5.00.154|507|upstream route|
Evidence runs: 46421129486, 46420804251, 46421612362, 46421839362.
Static resource presence is not runtime proof. Legacy CircleDragButton is accepted only if it exposes validated ACTION_CLICK; no guessed swipe. Popup handling and system-only answer are not changed here. Fold-specific 5.1.1/6.1.1 and exact 8.5 firmware property remain unverified.
Apply: python3 compat/aicallagent/apply_compat.py /path/to/pinned/upstream
