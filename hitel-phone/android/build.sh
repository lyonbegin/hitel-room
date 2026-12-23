#!/bin/bash
# 구글 SDK 없이 우분투 패키지(aapt apksigner zipalign dalvik-exchange libandroid-23-java clang lld)만으로 APK 를 만든다.
set -e
cd "$(dirname "$0")"; O=../build/apk; rm -rf $O; mkdir -p $O/{gen,cls,apk/lib/arm64-v8a,apk/assets}
J=/usr/lib/android-sdk/platforms/android-23/android.jar
JH=$(dirname "$(dirname "$(readlink -f "$(which javac)")")")/include
clang --target=aarch64-linux-android24 -shared -fPIC -O2 -nostdlib -ffreestanding -nostdlibinc -Ijni/stub -fuse-ld=lld -I$JH -I$JH/linux -Wl,-soname,libnodebridge.so -Wl,-z,max-page-size=16384 -Wl,--allow-shlib-undefined -o $O/apk/lib/arm64-v8a/libnodebridge.so jni/node_bridge.c vendor/arm64-v8a/libnode.so
L=$O/apk/lib/arm64-v8a
cp vendor/arm64-v8a/libnode.so ../build/libhitelengine.so $L/
# libnode 는 __emutls_get_address 를 libc++_shared.so 에서 찾는데 거기에 없다.
# 진짜 C++ 라이브러리의 이름을 libc++_sharex.so 로 바꾸고, 그 앞에 빠진 함수를 가진 libc++_shared.so 를 둔다.
python3 - vendor/arm64-v8a/libc++_shared.so $L/libc++_sharex.so <<'P'
import sys
b=open(sys.argv[1],'rb').read(); a=b'libc++_shared.so\0'; assert b.count(a)==1
open(sys.argv[2],'wb').write(b.replace(a,b'libc++_sharex.so\0'))
P
clang --target=aarch64-linux-android24 -shared -fPIC -O2 -nostdlib -ffreestanding -nostdlibinc -mno-outline-atomics -D__BIONIC__ -Ijni/emutls/include -fuse-ld=lld -Wl,--no-as-needed -Wl,-soname,libc++_shared.so -Wl,-z,max-page-size=16384 -Wl,--allow-shlib-undefined -Wl,--unresolved-symbols=ignore-all -o $L/libc++_shared.so jni/emutls/emutls.c $L/libc++_sharex.so
cp ../server/out/server.js ../server/out/boot.js $O/apk/assets/
[ -d "${BIONIC:-}" ] && python3 check-symbols.py $L "$BIONIC" 24
aapt package -f -m -J $O/gen -M AndroidManifest.xml -S res -A $O/apk/assets -I $J -F $O/base.apk
javac -encoding UTF-8 -source 8 -target 8 -nowarn -bootclasspath $J -d $O/cls $O/gen/kr/hitel/phone/R.java src/kr/hitel/phone/*.java 2>&1 | grep -vE 'warning|Picked|^Note' || true
dalvik-exchange --dex --min-sdk-version=24 --output=$O/apk/classes.dex $O/cls
(cd $O/apk && zip -qr ../base.apk classes.dex lib)
zipalign -f 4 $O/base.apk $O/aligned.apk
[ -f hitel.keystore ] || keytool -genkeypair -keystore hitel.keystore -storepass hitelroom -keypass hitelroom -alias hitel -keyalg RSA -keysize 2048 -validity 10000 -dname "CN=Hitel Room" 2>/dev/null
apksigner sign --ks hitel.keystore --ks-pass pass:hitelroom --key-pass pass:hitelroom --min-sdk-version 24 --out ../build/HitelRoomServer.apk $O/aligned.apk
apksigner verify --min-sdk-version 24 -v ../build/HitelRoomServer.apk | head -4
