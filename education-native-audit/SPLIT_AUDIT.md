# Installed-set verification — 2026-12-06

All nine user-supplied ZIP files now available; 28 APKs, 1,103,895,572 bytes uncompressed. All nine base hashes match the exact previous DEX scan. All seven sets with required ABI/density types contain both; all APKs pass ZIP CRC checks and matching package, versionCode and signing-certificate checks. Independently verified supported v2/v3 signer signatures and chunked APK content digests; a one-byte tampering test is rejected. This is not Android PackageManager or official apksigner validation.

| System | APK files | XML resources parsed | View/layout root classification | Runtime indicators |
|---|---:|---:|---:|---|
| Pulda | 4 | 556 | 109 | Flutter engine + AOT |
| Qanda | 3 | 3042 | 1508 | React Native + Hermes + JS bundle |
| Classting | 4 | 1126 | 281 | React Native + Hermes + JS bundle |
| GeoGebra Suite | 1 | 1170 | 165 | DEX / Android native + WebView markers |
| GeoGebra Math Solver | 4 | 159 | 45 | Flutter engine + AOT |
| Malhaeboca | 4 | 454 | 145 | DEX / Android native markers |
| Speak | 1 | 2720 | 1223 | DEX / Android native markers |
| Gauth | 4 | 1658 | 682 | DEX / Android native markers |
| NotebookLM | 3 | 793 | 101 | Flutter engine present, AOT not identified; mixed framework evidence |
| Total | 28 | 11678 | 4259 | 0 XML parse failures |

These are XML resource counts, not page counts. Obfuscated resource filenames are counted by actual parsed root rather than folder name. Library resources and variants are included; framework presence is not proof that a specific screen uses it. Actual navigation/state/functional behavior remains NOT_RUN. The split APKs contain no extra DEX, so the previous 40-DEX graph remains applicable.

## Reproduction (local)
```sh
python -m pip install cryptography
python education-native-audit/split_audit.py /path/to/user-zips education-native-audit/inventory.json education-native-audit/split_inventory.json --extract /private/path/installed-sets
python education-native-audit/ui_structure_audit.py /private/path/installed-sets education-native-audit/inventory.json education-native-audit/ui_structure.json
python education-native-audit/runtime_probe.py education-native-audit/inventory.json /private/path/installed-sets /private/path/evidence --serial emulator-5554 --split-inventory education-native-audit/split_inventory.json
```

GitHub Actions preflight [47623499862](https://github.com/lyonbegin/hitel-room/actions/runs/47623499862) succeeded; observed ABI list `x86_64,arm64-v8a`. All 9 supplied sets include arm64-v8a libraries. ABI reporting is not install/launch proof. Current scratch environment has no Android SDK/ADB or KVM and these project-source files are not directly accessible to the hosted runner. Transfer approved inputs via a private, access-controlled channel or dedicated emulator sharing the files. Do not commit original binaries or UI resources into the source repository. No app install, navigation, or functionality has been claimed as passed.
