#!/usr/bin/env bash
# Private, local Android SDK / emulator bootstrap for original APK evidence.
# No original APK or captured UI is uploaded anywhere.
set -euo pipefail
root="$(mkdir -p "${1:-.local-education-android}"; cd "${1:-.local-education-android}"; pwd -P)"
download() {
  local url="$1" file="$2" sha="$3"
  if [ ! -f "$file" ] || ! printf '%s  %s\n' "$sha" "$file" | sha1sum -c --status; then
    curl -fL --retry 1 "$url" -o "$file.part"
    printf '%s  %s\n' "$sha" "$file.part" | sha1sum -c
    mv "$file.part" "$file"
  fi
}
cd "$root"
if [ ! -x platform-tools/adb ]; then
  download https://dl.google.com/android/repository/platform-tools_r37.0.3-linux.zip platform-tools.zip e1579b288a7ae4e9bc28dedec6a154d78b3c04ed
  unzip -q platform-tools.zip
fi
if [ ! -x emulator/emulator ]; then
  download https://dl.google.com/android/repository/emulator-linux_x64-16982698.zip emulator.zip 68cef99afee0bdc875acb671082cb75a46a4ab79
  unzip -q emulator.zip
fi
if [ ! -f system-images/android-34/google_apis/x86_64/source.properties ]; then
  download https://dl.google.com/android/repository/sys-img/google_apis/x86_64-34_r14.zip system-image.zip e0f6c9a0691aa27bd597d0deb1bcfdc943ac8ca7
  mkdir -p system-images/android-34/google_apis
  unzip -q system-image.zip -d system-images/android-34/google_apis
fi
mkdir -p avd/Edu34.avd
if [ ! -f avd/Edu34.ini ]; then
  printf 'avd.ini.encoding=UTF-8\npath=%s/avd/Edu34.avd\npath.rel=avd/Edu34.avd\ntarget=android-34\n' "$root" > avd/Edu34.ini
fi
if [ ! -f avd/Edu34.avd/config.ini ]; then
  cat > avd/Edu34.avd/config.ini <<'CONFIG'
AvdId=Edu34
PlayStore.enabled=false
abi.type=x86_64
avd.ini.encoding=UTF-8
disk.dataPartition.size=4G
hw.cpu.arch=x86_64
hw.cpu.ncore=2
hw.ramSize=3072
hw.lcd.width=720
hw.lcd.height=1280
hw.lcd.density=320
hw.gpu.enabled=yes
hw.gpu.mode=swiftshader_indirect
hw.keyboard=yes
hw.audioInput=no
hw.audioOutput=no
hw.camera.back=none
hw.camera.front=none
hw.sdCard=no
image.sysdir.1=system-images/android-34/google_apis/x86_64/
tag.id=google_apis
tag.display=Google APIs
showDeviceFrame=no
fastboot.forceColdBoot=yes
CONFIG
fi
export ANDROID_HOME="$root" ANDROID_SDK_ROOT="$root" ANDROID_AVD_HOME="$root/avd"
export PATH="$root/platform-tools:$PATH"
adb start-server
if test -r /dev/kvm && test -w /dev/kvm; then
  accel=(-accel on)
else
  accel=(-accel off)
  # Documented emulator diagnostic override to use QEMU TCG, not hardware virtualization.
  export ANDROID_I_WANT_MY_TCG=yes
fi
exec ./emulator/emulator -avd Edu34 -no-window -noaudio -gpu swiftshader_indirect "${accel[@]}" -no-metrics -no-snapshot -no-boot-anim -memory 3072 -cores 2
