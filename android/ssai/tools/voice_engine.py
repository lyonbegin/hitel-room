#!/usr/bin/env python3
"""Prepares the speech synthesis part of sherpa-onnx (Apache-2.0) for SSAI.

The owner's call-recording recogniser ships its own, different sherpa-onnx under the same file and
class names. To keep both working in one app, only the text-to-speech classes are taken and the
native files get names of the same length, so no offset inside them moves.
usage: voice_engine.py <cache dir> <output dir>
"""
import hashlib, io, sys, urllib.request, zipfile
from pathlib import Path
URL = "https://github.com/k2-fsa/sherpa-onnx/releases/download/v2.0.3/sherpa-onnx-2.0.3.aar"
SHA = "4c766e2e74c9d33d595338c21fe3b305c73ba45d47e96a235675c33142a2ec50"
NAMES = [(b"libonnxruntime.so", b"libhitel-onnxr.so"), (b"libsherpa-onnx-jni.so", b"libhitel-voice-jni.so")]
KEEP = ("OfflineTts", "GenerationConfig", "GeneratedAudio")
cache, out = Path(sys.argv[1]), Path(sys.argv[2])
cache.mkdir(parents=True, exist_ok=True)
aar = cache / "sherpa-onnx-2.0.3.aar"
if not aar.is_file() or hashlib.sha256(aar.read_bytes()).hexdigest() != SHA:
    data = urllib.request.urlopen(URL, timeout=120).read()
    assert hashlib.sha256(data).hexdigest() == SHA, "sherpa-onnx download does not match its checksum"
    aar.write_bytes(data)
stamp = out / "done.txt"
version = SHA + "-1"
if stamp.is_file() and stamp.read_text() == version:
    sys.exit(0)
with zipfile.ZipFile(aar) as z:
    for abi in ("arm64-v8a", "x86_64"):
        folder = out / "jni" / abi
        folder.mkdir(parents=True, exist_ok=True)
        for old, new in NAMES:
            assert len(old) == len(new)
            lib = z.read(f"jni/{abi}/{old.decode()}")
            for a, b in NAMES:
                lib = lib.replace(b"\0" + a + b"\0", b"\0" + b + b"\0")
            (folder / new.decode()).write_bytes(lib)
    out.mkdir(parents=True, exist_ok=True)
    with zipfile.ZipFile(io.BytesIO(z.read("classes.jar"))) as src, zipfile.ZipFile(out / "voice.jar", "w", zipfile.ZIP_DEFLATED) as dst:
        kept = 0
        for name in src.namelist():
            if name.startswith("com/k2fsa/sherpa/onnx/") and name.endswith(".class") and name.rsplit("/", 1)[1].startswith(KEEP):
                dst.writestr(zipfile.ZipInfo(name), src.read(name).replace(b"sherpa-onnx-jni", b"hitel-voice-jni"))
                kept += 1
        assert kept > 10, "speech classes not found"
stamp.write_text(version)
print("voice engine ready:", kept, "classes")
