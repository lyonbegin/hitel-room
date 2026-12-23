#!/bin/bash
# 폰용(arm64)과 에뮬레이터용(x86_64) 엔진을 만든다. 사용법: build.sh <jni 폴더>
set -euo pipefail
cd "$(dirname "$0")/engine"
export CGO_ENABLED=0 GOFLAGS=-mod=mod
mkdir -p "$1/arm64-v8a" "$1/x86_64"
GOOS=android GOARCH=arm64 go build -trimpath -ldflags '-s -w -checklinkname=0' -o "$1/arm64-v8a/libssaiface.so" .
# 안드로이드용 x86_64 는 cgo 가 필요해, 에뮬레이터에서는 정적 리눅스 프로그램을 쓴다.
GOOS=linux GOARCH=amd64 go build -trimpath -ldflags '-s -w -checklinkname=0' -o "$1/x86_64/libssaiface.so" .
