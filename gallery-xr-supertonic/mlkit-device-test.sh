#!/usr/bin/env bash
set -euo pipefail
pkg=com.google.aiedge.gallery
# Observe the actual preinstalled service, never claim success if missing.
adb shell pm list packages -u | grep -E 'com.google.android.tts|com.google.android.googlequicksearchbox|com.google.android.gms' | tee evidence/mlkit-packages.txt || true
adb shell dumpsys package com.google.android.tts > evidence/mlkit-speech-service.txt || true
adb shell dumpsys connectivity > evidence/mlkit-network.txt || true
# Collect service resolution and device compatibility without changing the SDK or model.
{
  adb shell getprop ro.boot.verifiedbootstate
  adb shell getprop ro.boot.flash.locked
  adb shell getprop ro.product.cpu.abilist
  adb shell settings get secure voice_recognition_service
  adb shell cmd package query-services --brief -a android.speech.RecognitionService
  adb shell cmd package query-services --brief -a android.speech.RecognitionService -p com.google.android.tts
  adb shell dumpsys speech_recognition
  adb shell dumpsys activity services com.google.android.tts
} > evidence/mlkit-service-resolution.txt 2>&1 || true
cat evidence/mlkit-service-resolution.txt
# Compare host and guest connectivity; retain diagnostics even when probes fail.
{
  date -u
  curl -IL --connect-timeout 10 --max-time 20 https://gstatic.com/matchmaker/tclib_models/langid/v1/superpacks_manifest.zip || true
  adb shell date
  adb shell settings get global http_proxy
  adb shell settings get global private_dns_mode
  adb shell dumpsys netpolicy
  adb shell dumpsys jobscheduler com.google.android.tts
  adb shell 'toybox nc --help' || true
  adb shell 'ping -c 1 -W 3 gstatic.com' || true
  adb shell 'ping -c 1 -W 3 dl.google.com' || true
} > evidence/mlkit-network-probes.txt 2>&1
cat evidence/mlkit-network-probes.txt
# Use the existing regression's Korean synthesis as a known-transcript fixture.
ffmpeg -nostdin -y -i evidence/ko-KR.wav -ar 16000 -ac 1 -f s16le evidence/mlkit-ko-test.pcm
adb push evidence/mlkit-ko-test.pcm /data/local/tmp/mlkit-ko-test.pcm
adb shell "run-as $pkg cp /data/local/tmp/mlkit-ko-test.pcm files/mlkit-ko-test.pcm"

# Independent local CPU STT probe; preserve original ML Kit gate.
(
  set -euo pipefail
  model=sherpa-onnx-zipformer-korean-2024-06-24
  tmp=$(mktemp -d)
  trap 'rm -rf "$tmp"' EXIT
  curl -fL --retry 3 "https://github.com/k2-fsa/sherpa-onnx/releases/download/asr-models/$model.tar.bz2" -o "$tmp/model.tar.bz2"
  sha256sum "$tmp/model.tar.bz2" | tee evidence/sherpa-model-sha.txt
  tar -xjf "$tmp/model.tar.bz2" -C "$tmp"
  adb shell "run-as $pkg mkdir -p files/sherpa-ko"
  for kind in encoder decoder joiner tokens; do
    case "$kind" in
      encoder|joiner) pattern="$kind*.int8.onnx"; dest="$kind.onnx";;
      decoder) pattern="decoder*.onnx"; dest=decoder.onnx;;
      tokens) pattern=tokens.txt; dest=tokens.txt;;
    esac
    src=$(find "$tmp/$model" -maxdepth 1 -name "$pattern" ! -name 'decoder*.int8.onnx' -print -quit)
    test -s "$src"
    adb push "$src" "/data/local/tmp/sherpa-$dest"
    adb shell "run-as $pkg cp /data/local/tmp/sherpa-$dest files/sherpa-ko/$dest"
    adb shell rm "/data/local/tmp/sherpa-$dest"
  done
  timeout 300 adb shell am instrument -w -r -e class 'com.google.ai.edge.gallery.services.asr.ManagedMlKitDeviceTest#sherpaKoreanRecognition' "$pkg.test/androidx.test.runner.AndroidJUnitRunner" | tee evidence/sherpa-instrumentation.txt
  adb logcat -d -s HITEL_SHERPA_TEST:I > evidence/sherpa-logcat.txt
  grep -F 'OK (1 test)' evidence/sherpa-instrumentation.txt
  grep -F 'SHERPA_KOREAN_PCM_PASS' evidence/sherpa-logcat.txt
) && echo SHERPA_KOREAN_PCM=PASS > evidence/sherpa-result.txt || echo SHERPA_KOREAN_PCM=FAIL > evidence/sherpa-result.txt

# Permit natural screen-off idle for download jobs; do not force Doze or unrelated jobs.
# Shorten only the test emulator's natural JobScheduler inactivity thresholds.
# Restore original values even when instrumentation fails.
idle_keys=(ic_dit_inactivity_idle_threshold_ms ic_dit_inactivity_idle_stable_power_threshold_ms)
idle_old=()
for key in "${idle_keys[@]}"; do
  idle_old+=("$(adb shell device_config get jobscheduler "$key" | tr -d '\r')")
done
restore_idle_config() {
  for i in "${!idle_keys[@]}"; do
    if [[ "${idle_old[$i]}" == null ]]; then
      adb shell device_config delete jobscheduler "${idle_keys[$i]}" || true
    else
      adb shell device_config put jobscheduler "${idle_keys[$i]}" "${idle_old[$i]}" || true
    fi
  done
}
trap restore_idle_config EXIT
for key in "${idle_keys[@]}"; do
  adb shell device_config put jobscheduler "$key" 10000 || true
done
adb shell dumpsys jobscheduler > evidence/mlkit-idle-config.txt 2>&1 || true
grep -E 'ic_dit_inactivity_idle' evidence/mlkit-idle-config.txt || true
# Start the public download request with the display awake, then allow natural idle.
adb shell input keyevent KEYCODE_WAKEUP
adb shell wm dismiss-keyguard || true
adb shell svc power stayon true
adb shell dumpsys power > evidence/mlkit-power-before.txt 2>&1 || true
adb shell cmd netpolicy set restrict-background false
adb shell dumpsys battery > evidence/mlkit-battery.txt
adb shell dumpsys deviceidle > evidence/mlkit-idle.txt
# Preserve service lifecycle logs from before instrumentation; package replacement
# or process death can invalidate the SDK's remote binding.
adb logcat -d -v threadtime > evidence/mlkit-logcat-before.txt
adb shell dumpsys package com.google.android.tts > evidence/mlkit-package-before-test.txt 2>&1 || true
adb shell dumpsys activity exit-info com.google.android.tts > evidence/mlkit-exit-before.txt 2>&1 || true
adb shell cmd package query-services --brief -a android.speech.RecognitionService -p com.google.android.tts > evidence/mlkit-recognition-before.txt 2>&1 || true
set +e
(
  set -o pipefail
  timeout 300 adb shell am instrument -w -r -e class 'com.google.ai.edge.gallery.services.asr.ManagedMlKitDeviceTest#platformKoreanRecognition' "$pkg.test/androidx.test.runner.AndroidJUnitRunner" | tee evidence/platform-instrumentation.txt
) &
platform_pid=$!
# Observe the request before sleeping; retain UI evidence for possible approval.
for attempt in $(seq 1 30); do
  adb logcat -d -s HITEL_MLKIT_TEST:I > evidence/mlkit-download-awake.txt
  if grep -Fq PLATFORM_KOREAN_DOWNLOAD_REQUESTED evidence/mlkit-download-awake.txt; then
    break
  fi
  if ! kill -0 "$platform_pid" 2>/dev/null; then break; fi
  sleep 1
done
adb shell uiautomator dump /data/local/tmp/mlkit-download-window.xml || true
adb pull /data/local/tmp/mlkit-download-window.xml evidence/mlkit-download-window.xml || true
adb shell svc power stayon false
adb shell input keyevent KEYCODE_SLEEP
# Wait for asynchronous display/power transition before triggering scheduler idle.
for attempt in $(seq 1 30); do
  adb shell dumpsys power > evidence/mlkit-power-transition.txt 2>&1 || true
  if grep -Eq 'mWakefulness=Asleep|mInteractive=false' evidence/mlkit-power-transition.txt; then
    break
  fi
  sleep 1
done
adb shell dumpsys power > evidence/mlkit-power-before.txt 2>&1 || true
adb shell cmd netpolicy set restrict-background false
adb shell dumpsys battery > evidence/mlkit-battery.txt
adb shell dumpsys deviceidle > evidence/mlkit-idle.txt
# Wait for actual natural idle; no protected broadcast.
for attempt in $(seq 1 90); do
  adb shell dumpsys jobscheduler > evidence/mlkit-idle-trigger.txt 2>&1 || true
  if grep -A 12 'IdleController:' evidence/mlkit-idle-trigger.txt | grep -Eq 'mIdle: true|Currently idle: true'; then
    echo "JobScheduler natural idle observed"
    break
  fi
  sleep 2
done
adb shell dumpsys jobscheduler > evidence/mlkit-jobs-before-instrumentation.txt 2>&1 || true
grep -A 12 "IdleController:" evidence/mlkit-idle-trigger.txt || true
grep -A 12 "IdleController:" evidence/mlkit-jobs-before-instrumentation.txt || true
wait "$platform_pid"
platform_rc=$?
timeout 900 adb shell am instrument -w -r -e class 'com.google.ai.edge.gallery.services.asr.ManagedMlKitDeviceTest#koreanBasicRecognition' "$pkg.test/androidx.test.runner.AndroidJUnitRunner" | tee evidence/mlkit-instrumentation.txt
rc=${PIPESTATUS[0]}
set -e
adb shell dumpsys power > evidence/mlkit-power-after.txt 2>&1 || true
adb shell dumpsys deviceidle > evidence/mlkit-idle-after.txt 2>&1 || true
adb shell input keyevent KEYCODE_WAKEUP || true
adb logcat -d -v threadtime > evidence/mlkit-logcat.txt
adb shell dumpsys package com.google.android.tts > evidence/mlkit-package-after-test.txt 2>&1 || true
adb shell dumpsys activity exit-info com.google.android.tts > evidence/mlkit-exit-after.txt 2>&1 || true
adb shell dumpsys activity services com.google.android.tts > evidence/mlkit-binding-after.txt 2>&1 || true
grep -Ei 'GoogleAsrService|onBindingDied|FATAL EXCEPTION|Fatal signal|am_proc_died|am_kill|PACKAGE_REPLACED|UnsatisfiedLinkError' evidence/mlkit-logcat.txt | tail -150 | tee evidence/mlkit-binding-events.txt || true
cat evidence/mlkit-exit-after.txt
adb shell dumpsys download > evidence/mlkit-download-manager.txt 2>&1 || true
adb shell dumpsys activity services com.google.android.tts > evidence/mlkit-services-after.txt 2>&1 || true
adb shell dumpsys jobscheduler com.google.android.tts > evidence/mlkit-jobs-after.txt 2>&1 || true
adb shell dumpsys connectivity > evidence/mlkit-network-after.txt 2>&1 || true
grep -E 'HITEL_MLKIT_TEST|MddLanguagePackDownload|LPRequestState|ModelManagerImpl|NGSA.GoogleAsrService' evidence/mlkit-logcat.txt | tail -150 | tee evidence/mlkit-events.txt || true
# Record independent platform and ML Kit outcomes without weakening the ML Kit gate.
{
  if [[ "$platform_rc" = 0 ]] && grep -Fq 'OK (1 test)' evidence/platform-instrumentation.txt && grep -Fq 'PLATFORM_PCM_EXPECTED_WORDS=true' evidence/mlkit-logcat.txt; then
    echo 'PLATFORM_KOREAN_PCM=PASS'
  else
    echo 'PLATFORM_KOREAN_PCM=NOT_VERIFIED'
  fi
  if [[ "$rc" = 0 ]] && grep -Fq 'OK (1 test)' evidence/mlkit-instrumentation.txt && grep -Fq 'MLKIT_BASIC_KOREAN_PCM_PASS' evidence/mlkit-events.txt; then
    echo 'MLKIT_KOREAN_PCM=PASS'
  else
    echo 'MLKIT_KOREAN_PCM=FAIL'
  fi
} | tee evidence/mlkit-independent-results.txt
test "$rc" = 0
grep -F 'OK (1 test)' evidence/mlkit-instrumentation.txt
grep -F 'MLKIT_BASIC_KOREAN_PCM_PASS' evidence/mlkit-events.txt
